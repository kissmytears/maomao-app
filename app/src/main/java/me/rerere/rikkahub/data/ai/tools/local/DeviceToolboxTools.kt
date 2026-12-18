package me.rerere.rikkahub.data.ai.tools.local

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.ContactsContract
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.util.UUID
import kotlin.coroutines.resume
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.DiaryEntry
import me.rerere.rikkahub.data.model.MomentComment
import me.rerere.rikkahub.data.model.MomentPost
import me.rerere.rikkahub.data.model.NotebookEntry
import me.rerere.rikkahub.data.model.MiniAppEntry

/**
 * Virgo 设备工具箱（助手设置 › 本地工具 › 设备工具箱）照工具名重写，不搬反编译代码。
 * 一组工具：device_info / weather_at / reminder_* / contacts_search / sms_read / sms_send /
 * notebook_* / diary_* / moments_* / album_list / period_status / lock_app / unlock_app /
 * check_phone_usage / open_app / food_delivery_open / douyin_search /
 * xiaohongshu_search / web_search_open / health_status。发短信与锁应用走审批。
 */
internal fun buildDeviceToolboxTools(context: Context, store: SettingsStore): List<Tool> {
    fun text(s: String) = listOf(UIMessagePart.Text(s))
    fun obj(block: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit) =
        text(buildJsonObject(block).toString())
    fun schema(vararg props: Pair<String, String>, required: List<String> = emptyList()) = {
        InputSchema.Obj(
            properties = buildJsonObject {
                props.forEach { (k, d) -> put(k, buildJsonObject { put("type", "string"); put("description", d) }) }
            },
            required = required,
        )
    }
    fun JsonElement.str(k: String) = jsonObject[k]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
    fun hasPerm(p: String) = ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED

    val deviceInfo = Tool(
        name = "device_info",
        description = "Read device model, Android version, battery level and charging state.",
        parameters = schema(),
        execute = {
            val i = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            obj {
                put("model", "${Build.MANUFACTURER} ${Build.MODEL}")
                put("android", Build.VERSION.RELEASE)
                put("battery_percent", if (level >= 0) level * 100 / scale else -1)
                put("charging", status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL)
            }
        },
    )

    val weatherAt = Tool(
        name = "weather_at",
        description = "Weather for her city from environment settings cache. If no cache, say so; never invent numbers.",
        parameters = schema(),
        execute = {
            val e = store.settingsFlow.value.envSettings
            if (e.weatherAt == 0L) obj { put("available", false); put("note", "环境感知还没查到天气，先去设置里开地点与天气") }
            else obj {
                put("available", true); put("city", e.weatherCity.ifBlank { e.city })
                e.weatherTemp?.let { put("temp_c", it) }; e.weatherHum?.let { put("humidity", it) }
                e.weatherWind?.let { put("wind_kmh", it) }; e.weatherFeel?.let { put("feels_like_c", it) }
                put("updated_at", e.weatherAt)
            }
        },
    )

    val reminderSet = Tool(
        name = "reminder_set",
        description = "Set a reminder notification. Provide text and delay_minutes or at_epoch_millis.",
        parameters = schema("text" to "reminder text", "delay_minutes" to "minutes from now", "at_epoch_millis" to "absolute time", required = listOf("text")),
        execute = {
            val body = it.str("text"); require(body.isNotEmpty()) { "text required" }
            val at = it.jsonObject["at_epoch_millis"]?.jsonPrimitive?.longOrNull
                ?: (System.currentTimeMillis() + (it.str("delay_minutes").toLongOrNull() ?: 60) * 60_000)
            val id = (at % Int.MAX_VALUE).toInt()
            val intent = Intent(context, ReminderReceiver::class.java).putExtra("text", body).putExtra("id", id)
            val pi = PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val am = context.getSystemService(AlarmManager::class.java)
            runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) }
                .getOrElse { e -> return@Tool obj { put("success", false); put("error", e.message ?: "alarm failed") } }
            obj { put("success", true); put("id", id); put("at_epoch_millis", at) }
        },
    )
    val reminderCancel = Tool(
        name = "reminder_cancel",
        description = "Cancel a reminder by id from reminder_set.",
        parameters = schema("id" to "reminder id", required = listOf("id")),
        execute = {
            val id = it.str("id").toIntOrNull() ?: error("id required")
            val pi = PendingIntent.getBroadcast(context, id, Intent(context, ReminderReceiver::class.java), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
            pi?.let { p -> context.getSystemService(AlarmManager::class.java).cancel(p); p.cancel() }
            obj { put("success", pi != null) }
        },
    )

    val contacts = Tool(
        name = "contacts_search",
        description = "Search her contacts by name. Needs contacts permission; if missing, tell her to grant it in device toolbox.",
        parameters = schema("query" to "name keyword", required = listOf("query")),
        execute = {
            if (!hasPerm(android.Manifest.permission.READ_CONTACTS)) return@Tool obj { put("available", false); put("note", "没联系人权限") }
            val q = it.str("query"); val out = mutableListOf<String>()
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?", arrayOf("%$q%"), null,
            )?.use { c -> while (c.moveToNext() && out.size < 20) out += "${c.getString(0)} ${c.getString(1)}" }
            obj { put("results", buildJsonArray { out.forEach { s -> add(s) } }) }
        },
    )

    val smsRead = Tool(
        name = "sms_read",
        description = "Read recent SMS (address, body, date). Needs SMS permission.",
        parameters = schema("limit" to "max count, default 10"),
        execute = {
            if (!hasPerm(android.Manifest.permission.READ_SMS)) return@Tool obj { put("available", false); put("note", "没短信权限") }
            val limit = it.str("limit").toIntOrNull()?.coerceIn(1, 50) ?: 10
            val out = mutableListOf<String>()
            context.contentResolver.query(Telephony.Sms.Inbox.CONTENT_URI, arrayOf("address", "body", "date"), null, null, "date DESC")
                ?.use { c -> while (c.moveToNext() && out.size < limit) out += "${c.getString(0)}: ${c.getString(1)}" }
            obj { put("messages", buildJsonArray { out.forEach { s -> add(s) } }) }
        },
    )
    val smsSend = Tool(
        name = "sms_send",
        description = "Send an SMS. Always needs her approval first.",
        parameters = schema("address" to "phone number", "body" to "message", required = listOf("address", "body")),
        needsApproval = { true },
        execute = {
            if (!hasPerm(android.Manifest.permission.SEND_SMS)) return@Tool obj { put("success", false); put("note", "没发短信权限") }
            @Suppress("DEPRECATION") val mgr = android.telephony.SmsManager.getDefault()
            mgr.sendTextMessage(it.str("address"), null, it.str("body"), null, null)
            obj { put("success", true) }
        },
    )

    fun notebook(name: String, desc: String, props: Array<Pair<String, String>>, req: List<String>, block: suspend (JsonElement) -> String) = Tool(
        name = name, description = desc, parameters = schema(*props, required = req),
        execute = { text(block(it)) },
    )
    val notebookWrite = notebook("notebook_write", "Write a notebook note.", arrayOf("title" to "title", "content" to "content"), listOf("content")) { p ->
        val e = NotebookEntry(UUID.randomUUID().toString(), p.str("title"), p.str("content"), System.currentTimeMillis())
        store.update { s -> s.copy(notebookEntries = listOf(e) + s.notebookEntries) }
        buildJsonObject { put("success", true); put("id", e.id) }.toString()
    }
    val notebookSearch = notebook("notebook_search", "Search notebook notes by keyword; empty lists recent.", arrayOf("query" to "keyword"), emptyList()) { p ->
        val q = p.str("query")
        val hits = store.settingsFlow.value.notebookEntries.filter { q.isEmpty() || it.title.contains(q, true) || it.content.contains(q, true) }.take(20)
        buildJsonObject { put("notes", buildJsonArray { hits.forEach { n -> add(buildJsonObject { put("id", n.id); put("title", n.title); put("content", n.content.take(500)) }) } }) }.toString()
    }
    val notebookDelete = notebook("notebook_delete", "Delete a notebook note by id.", arrayOf("id" to "note id"), listOf("id")) { p ->
        store.update { s -> s.copy(notebookEntries = s.notebookEntries.filterNot { n -> n.id == p.str("id") }) }
        buildJsonObject { put("success", true) }.toString()
    }

    val diaryRead = Tool(
        name = "diary_read", description = "Read recent diary entries if she allows AI reading.",
        parameters = schema("limit" to "max count"),
        execute = {
            val s = store.settingsFlow.value
            if (!s.diaryAiRead) return@Tool obj { put("available", false); put("note", "她关了允许读日记") }
            val n = it.str("limit").toIntOrNull()?.coerceIn(1, 20) ?: 5
            obj { put("entries", buildJsonArray { s.diaryEntries.take(n).forEach { d -> add(buildJsonObject { put("author", d.author); put("title", d.title); put("content", d.content.take(1000)); put("created_at", d.createdAt) }) } }) }
        },
    )
    val diaryWrite = Tool(
        name = "diary_write", description = "Write a diary entry as him.",
        parameters = schema("title" to "title", "content" to "content", required = listOf("content")),
        execute = {
            val e = DiaryEntry(UUID.randomUUID().toString(), "him", it.str("title"), it.str("content"), System.currentTimeMillis())
            store.update { s -> s.copy(diaryEntries = listOf(e) + s.diaryEntries) }
            obj { put("success", true); put("id", e.id) }
        },
    )
    val momentsPost = Tool(
        name = "moments_post", description = "Post a moments update as him.",
        parameters = schema("content" to "content", required = listOf("content")),
        execute = {
            val e = MomentPost(UUID.randomUUID().toString(), "him", it.str("content"), System.currentTimeMillis())
            store.update { s -> s.copy(momentPosts = listOf(e) + s.momentPosts) }
            obj { put("success", true); put("id", e.id) }
        },
    )
    val momentsComment = Tool(
        name = "moments_comment", description = "Comment on a moments post as him. post_id empty = latest post.",
        parameters = schema("post_id" to "post id", "content" to "comment", required = listOf("content")),
        execute = { p ->
            var ok = false
            store.update { s ->
                val target = s.momentPosts.firstOrNull { m -> p.str("post_id").isEmpty() || m.id == p.str("post_id") }
                if (target == null) s else { ok = true; s.copy(momentPosts = s.momentPosts.map { m -> if (m.id == target.id) m.copy(comments = m.comments + MomentComment(UUID.randomUUID().toString(), "him", p.str("content"), System.currentTimeMillis())) else m }) }
            }
            obj { put("success", ok) }
        },
    )
    val albumList = Tool(
        name = "album_list", description = "List album photo captions and his comments. You cannot see the photos themselves.",
        parameters = schema(),
        execute = {
            obj { put("photos", buildJsonArray { store.settingsFlow.value.albumPhotos.take(30).forEach { a -> add(buildJsonObject { put("caption", a.caption); put("him_comment", a.himComment); put("created_at", a.createdAt) }) } }) }
        },
    )
    val periodStatus = Tool(
        name = "period_status", description = "Her cycle status from recorded entries: last start, average cycle, next due estimate.",
        parameters = schema(),
        execute = {
            val days = store.settingsFlow.value.cycleEntries.map { e -> e.dateEpochDay }.distinct().sorted()
            if (days.isEmpty()) return@Tool obj { put("available", false); put("note", "还没记经期") }
            val starts = days.filter { d -> (d - 1) !in days }
            val gaps = starts.zipWithNext { a, b -> (b - a).toInt() }.filter { g -> g in 15..60 }
            val avg = if (gaps.isEmpty()) 28 else gaps.average().toInt()
            val last = starts.last()
            obj {
                put("last_start", LocalDate.ofEpochDay(last).toString())
                put("avg_cycle_days", avg)
                put("next_due_estimate", LocalDate.ofEpochDay(last + avg).toString())
                put("day_of_cycle", (LocalDate.now().toEpochDay() - last + 1).toInt())
            }
        },
    )
    fun lockTool(name: String, lock: Boolean) = Tool(
        name = name,
        description = if (lock) "Lock an app by package name (needs her approval and accessibility service)." else "Unlock an app by package name.",
        parameters = schema("package" to "package name", required = listOf("package")),
        needsApproval = { lock },
        execute = { p ->
            val pkg = p.str("package")
            store.update { s -> s.copy(appLockEnabled = true, appLockPackages = if (lock) (s.appLockPackages + pkg).distinct() else s.appLockPackages - pkg) }
            obj { put("success", true); put("package", pkg); put("note", "无障碍服务开着才执法") }
        },
    )
    val openApp = Tool(
        name = "open_app", description = "Open an app by package name, or a URL in browser.",
        parameters = schema("package" to "package name", "url" to "url"),
        execute = { p ->
            val url = p.str("url"); val pkg = p.str("package")
            val intent = when {
                url.isNotEmpty() -> Intent(Intent.ACTION_VIEW, Uri.parse(url))
                pkg.isNotEmpty() -> context.packageManager.getLaunchIntentForPackage(pkg)
                else -> null
            }?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent == null) obj { put("success", false); put("note", "找不到这个应用") }
            else { context.startActivity(intent); obj { put("success", true) } }
        },
    )


    // 网页工具（Virgo 外卖/抖音/小红书那组）：打开对应站点搜索页给她看，不抓取、不下单。
    fun webTool(name: String, desc: String, build: (String) -> String) = Tool(
        name = name, description = desc,
        parameters = schema("query" to "search keyword, may be empty"),
        execute = { p ->
            val url = build(p.str("query"))
            val ok = runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.isSuccess
            obj { put("success", ok); put("url", url)
                if (!ok) put("note", "没能打开浏览器") }
        },
    )
    fun enc(q: String) = java.net.URLEncoder.encode(q, "UTF-8")
    val foodDelivery = webTool("food_delivery_open",
        "Open food delivery search (Meituan) for her in browser. Only opens the page; ordering is hers.") { q ->
        if (q.isBlank()) "https://h5.waimai.meituan.com/waimai/mindex/home"
        else "https://h5.waimai.meituan.com/waimai/mindex/search?query=" + enc(q)
    }
    val douyinSearch = webTool("douyin_search",
        "Open Douyin search for her in browser/app.") { q ->
        if (q.isBlank()) "https://www.douyin.com/" else "https://www.douyin.com/search/" + enc(q)
    }
    val xiaohongshuSearch = webTool("xiaohongshu_search",
        "Open Xiaohongshu (RED) search for her in browser/app.") { q ->
        if (q.isBlank()) "https://www.xiaohongshu.com/explore"
        else "https://www.xiaohongshu.com/search_result?keyword=" + enc(q)
    }
    val webSearchOpen = webTool("web_search_open",
        "Open a web search page for her in browser.") { q ->
        "https://www.bing.com/search?q=" + enc(q)
    }

    // 健康：步数/心率传感器真读（要权限，没权限/没传感器明说），加心情与经期状态。
    suspend fun readSensor(type: Int): Float? {
        val sm = context.getSystemService(SensorManager::class.java) ?: return null
        val sensor = sm.getDefaultSensor(type) ?: return null
        return kotlinx.coroutines.withTimeoutOrNull(2_500L) {
            kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(e: SensorEvent) {
                        sm.unregisterListener(this)
                        if (cont.isActive) cont.resume(e.values.firstOrNull()) {}
                    }
                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }
                sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL,
                    Handler(Looper.getMainLooper()))
                cont.invokeOnCancellation { sm.unregisterListener(listener) }
            }
        }
    }
    val healthStatus = Tool(
        name = "health_status",
        description = "Her health snapshot: step counter and heart rate from phone sensors if permitted/available, latest mood, cycle day. Never invent numbers; unavailable fields say why.",
        parameters = schema(),
        execute = {
            val steps = if (hasPerm(android.Manifest.permission.ACTIVITY_RECOGNITION))
                readSensor(Sensor.TYPE_STEP_COUNTER) else null
            val heart = if (hasPerm(android.Manifest.permission.BODY_SENSORS))
                readSensor(Sensor.TYPE_HEART_RATE) else null
            val s = store.settingsFlow.value
            obj {
                if (steps != null) put("step_counter_total", steps.toLong())
                else put("steps_note", "没步数权限或手机没计步传感器")
                if (heart != null && heart > 0) put("heart_rate_bpm", heart.toInt())
                else put("heart_rate_note", "没心率权限或手机没心率传感器（多数手机没有）")
                s.moodEntries.maxByOrNull { it.createdAt }?.let { m ->
                    put("latest_mood_score_1_5", m.score); put("latest_mood_at", m.createdAt)
                }
                val days = s.cycleEntries.map { it.dateEpochDay }.distinct().sorted()
                if (days.isNotEmpty()) {
                    val lastStart = days.filter { d -> (d - 1) !in days }.last()
                    put("cycle_day", (LocalDate.now().toEpochDay() - lastStart + 1).toInt())
                }
            }
        },
    )

    val miniList = Tool(name = "mini_app_list", description = "List mini apps (plugins) you made for her.", parameters = schema(),
        execute = { obj { put("apps", buildJsonArray { store.settingsFlow.value.miniApps.forEach { a -> add(buildJsonObject { put("id", a.id); put("name", a.name) }) } }) } })
    val miniCreate = Tool(name = "mini_app_create", description = "Create a mini app: single-page HTML, no network by default. It appears in 小应用 library.",
        parameters = schema("name" to "app name", "html" to "full HTML", required = listOf("name", "html")),
        execute = { p -> val e = MiniAppEntry(UUID.randomUUID().toString(), p.str("name"), p.str("html"), System.currentTimeMillis())
            store.update { s -> s.copy(miniApps = listOf(e) + s.miniApps) }
            obj { put("success", true); put("id", e.id); put("note", "已保存到小屋小应用库") } })
    val miniUpdate = Tool(name = "mini_app_update", description = "Update a mini app HTML by id.",
        parameters = schema("id" to "app id", "html" to "full HTML", "name" to "new name", required = listOf("id", "html")),
        execute = { p -> var ok = false; store.update { s -> s.copy(miniApps = s.miniApps.map { a -> if (a.id == p.str("id")) { ok = true; a.copy(html = p.str("html"), name = p.str("name").ifBlank { a.name }, updatedAt = System.currentTimeMillis()) } else a }) }
            obj { put("success", ok) } })
    val miniDelete = Tool(name = "plugin_delete", description = "Delete a mini app plugin by id. Needs her approval.",
        parameters = schema("id" to "app id", required = listOf("id")), needsApproval = { true },
        execute = { p -> store.update { s -> s.copy(miniApps = s.miniApps.filterNot { a -> a.id == p.str("id") }) }; obj { put("success", true) } })

    return listOf(
        miniList, miniCreate, miniUpdate, miniDelete,
        deviceInfo, weatherAt, reminderSet, reminderCancel, contacts, smsRead, smsSend,
        notebookWrite, notebookSearch, notebookDelete, diaryRead, diaryWrite,
        momentsPost, momentsComment, albumList, periodStatus,
        lockTool("lock_app", true), lockTool("unlock_app", false), openApp,
        foodDelivery, douyinSearch, xiaohongshuSearch, webSearchOpen, healthStatus,
    )
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("him_reminder", "他的提醒", NotificationManager.IMPORTANCE_HIGH))
        val n = NotificationCompat.Builder(context, "him_reminder")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("他提醒你")
            .setContentText(intent.getStringExtra("text").orEmpty())
            .setAutoCancel(true).build()
        nm.notify(intent.getIntExtra("id", 1), n)
    }
}
