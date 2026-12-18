package me.rerere.rikkahub.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import kotlin.uuid.Uuid
import me.rerere.ai.provider.ProviderManager
import me.rerere.rikkahub.R
import me.rerere.rikkahub.RouteActivity
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.ui.activity.IncomingCallActivity
import me.rerere.rikkahub.ui.pages.rooms.CallInviteSettings
import me.rerere.rikkahub.ui.pages.rooms.CallLogEntry
import me.rerere.rikkahub.ui.pages.rooms.RoomsExtraStore
import me.rerere.rikkahub.ui.pages.rooms.generateAsHim
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/**
 * 来电真链路：主动排期 → 全屏来电通知 → 铃声振动 → 接听进聊天自动开麦。
 *
 * 排期用 WorkManager 一次性任务自续链（同主动消息的路子）：进程被杀、重启后
 * 任务还在；但国产后台限制可能把到点时间往后拖，精确到分钟不保证——不用
 * AlarmManager 精确闹钟，是因为那要 SCHEDULE_EXACT_ALARM 授权且每家 ROM
 * 行为不一，WorkManager 至少链不断。锁屏全屏靠 fullScreenIntent 通知 +
 * [IncomingCallActivity] 的 showWhenLocked/turnScreenOn；Android 14+ 还需要
 * 用户在系统设置里给「全屏通知」权限（来电页里有状态和跳转按钮），没给时
 * 系统只会弹横幅通知，铃声振动照常。
 */

const val INCOMING_CALL_CHANNEL_ID = "incoming_call"
const val INCOMING_CALL_NOTIFICATION_ID = 4201
const val EXTRA_AUTO_VOICE = "autoVoice"
const val EXTRA_CALL_REASON = "callReason"
const val EXTRA_CALL_HIM_NAME = "callHimName"
const val EXTRA_CALL_ACTION = "callAction"
const val CALL_ACTION_ANSWER = "answer"

/** 响铃多久没人接算未接 */
const val INCOMING_CALL_RING_TIMEOUT_MS = 45_000L

private const val PENDING_PREFS = "incoming_call_pending"
private const val ACTION_DECLINE = "me.rerere.rikkahub.action.CALL_DECLINE"

// ---------------------------------------------------------------- 排期

object IncomingCallScheduler {
    private const val UNIQUE_NAME = "incoming_call"

    /**
     * 开关/方式/间隔变了就重排（[replace] = true）；只是打开来电页对账时用
     * KEEP，链还在就不重置倒计时，链断了（被强杀清掉等）就补上。
     */
    fun sync(context: Context, settings: CallInviteSettings, replace: Boolean = true) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!settings.enabled) {
            workManager.cancelUniqueWork(UNIQUE_NAME)
            return
        }
        val delay = nextDelay(settings, LocalDateTime.now())
        val request = OneTimeWorkRequestBuilder<IncomingCallWorker>()
            .setInitialDelay(delay.toMillis().coerceAtLeast(60_000L), TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniqueWork(
            UNIQUE_NAME,
            if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
            request,
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_NAME)
    }

    /**
     * 下一次打来的延迟。fixed：下一个固定时刻（今天过了就明天）；
     * random：在 [min, max] 分钟里均匀抽。落点掉进免打扰就推到免打扰结束
     * （随机方式再错开 0~30 分钟，免得天天卡在结束那一分钟）。
     */
    internal fun nextDelay(
        settings: CallInviteSettings,
        now: LocalDateTime,
        random: Random = Random.Default,
    ): Duration {
        var candidate = if (settings.scheduleMode == "fixed") {
            val target = parseTime(settings.fixedTime) ?: LocalTime.of(20, 0)
            var next = now.toLocalDate().atTime(target)
            if (!next.isAfter(now.plusSeconds(30))) next = next.plusDays(1)
            next
        } else {
            val low = settings.minIntervalMinutes.coerceIn(15, 7 * 24 * 60)
            val high = settings.maxIntervalMinutes.coerceIn(low, 7 * 24 * 60)
            val minutes = if (low == high) low.toLong()
            else random.nextLong(low.toLong(), high + 1L)
            now.plusMinutes(minutes)
        }
        val quietStart = parseTime(settings.quietStart)
        val quietEnd = parseTime(settings.quietEnd)
        if (quietStart != null && quietEnd != null && quietStart != quietEnd &&
            isInQuiet(candidate.toLocalTime(), quietStart, quietEnd)
        ) {
            var end = candidate.toLocalDate().atTime(quietEnd)
            if (!end.isAfter(candidate)) end = end.plusDays(1)
            candidate = if (settings.scheduleMode == "fixed") end
            else end.plusMinutes(random.nextLong(0, 31))
        }
        return Duration.between(now, candidate).let {
            if (it.isNegative || it.isZero) Duration.ofMinutes(15) else it
        }
    }

    internal fun parseTime(text: String): LocalTime? {
        val parts = text.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].trim().toIntOrNull() ?: return null
        val minute = parts[1].trim().toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return LocalTime.of(hour, minute)
    }

    /** 免打扰判定，支持跨零点（23:00 到 08:00） */
    internal fun isInQuiet(now: LocalTime, start: LocalTime, end: LocalTime): Boolean = when {
        start == end -> false
        start < end -> now >= start && now < end
        else -> now >= start || now < end
    }

    internal fun isInQuietNow(settings: CallInviteSettings, now: LocalTime = LocalTime.now()): Boolean {
        val start = parseTime(settings.quietStart) ?: return false
        val end = parseTime(settings.quietEnd) ?: return false
        return isInQuiet(now, start, end)
    }
}

/**
 * 到点打一次：生成他打来的理由（失败用默认句，照样响铃），发全屏来电通知，
 * 然后排下一次。免打扰里被唤醒（系统延迟投递）就不打，推到结束后再排。
 */
class IncomingCallWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val callSettings = RoomsExtraStore.loadCallSettings(context)
        if (!callSettings.enabled) return Result.success()
        if (IncomingCallScheduler.isInQuietNow(callSettings)) {
            IncomingCallScheduler.sync(context, callSettings, replace = true)
            return Result.success()
        }
        // 已经有一通在响就别叠第二通
        if (IncomingCallController.isRinging(context)) {
            IncomingCallScheduler.sync(context, callSettings, replace = true)
            return Result.success()
        }
        try {
            val settings = get<SettingsStore>().awaitLoaded()
            val assistant = settings.getCurrentAssistant()
            val himName = assistant.name.ifBlank { "他" }
            val reason = runCatching {
                generateAsHim(
                    settings, get<ProviderManager>(),
                    "你现在想给她打语音电话。写一句打来邀请的理由：" +
                        "口语、亲近、简短（30字内），像来电页上显示的那句。" +
                        "只输出这句，不要引号。",
                )
            }.getOrNull()?.ifBlank { null } ?: "想听听你的声音"
            val conversationId = runCatching {
                get<ConversationRepository>()
                    .getRecentConversations(assistant.id, 1)
                    .firstOrNull()?.id?.toString()
            }.getOrNull() ?: Uuid.random().toString()
            IncomingCallController.startRinging(context, himName, reason, conversationId)
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            // 生成/读库出岔子也别断链：用默认理由照样打一通
            runCatching {
                IncomingCallController.startRinging(
                    context, "他", "想听听你的声音", Uuid.random().toString(),
                )
            }
        } finally {
            // 链不断：不管这通接没接，下一次都排上
            IncomingCallScheduler.sync(context, callSettings, replace = true)
        }
        return Result.success()
    }
}

// ---------------------------------------------------------------- 铃声振动

/**
 * 铃声 + 振动单例。Worker 发通知时启动（横幅场景也响），全屏来电页打开时
 * 幂等补启；接听/拒绝/超时/页面销毁都走 [stop]，重复停无害。
 */
object IncomingCallRinger {
    private val handler = Handler(Looper.getMainLooper())
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var timeoutRunnable: Runnable? = null

    @Synchronized
    fun start(
        context: Context,
        settings: CallInviteSettings,
        timeoutMs: Long = INCOMING_CALL_RING_TIMEOUT_MS,
        onTimeout: (() -> Unit)? = null,
    ) {
        val appContext = context.applicationContext
        stopLocked()
        if (settings.ringtoneEnabled) {
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ringtone = RingtoneManager.getRingtone(appContext, uri)?.apply {
                    audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) isLooping = true
                    play()
                }
            }
        }
        if (settings.vibrateEnabled) {
            runCatching {
                vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE)
                        as? VibratorManager)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                // 响-停-响-长停，循环到接听/拒绝/超时
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(
                        longArrayOf(0, 600, 400, 600, 1200), 0,
                    )
                )
            }
        }
        if (onTimeout != null) {
            val runnable = Runnable { onTimeout() }
            timeoutRunnable = runnable
            handler.postDelayed(runnable, timeoutMs.coerceAtLeast(1_000L))
        }
    }

    @Synchronized
    fun stop() = stopLocked()

    private fun stopLocked() {
        timeoutRunnable?.let { handler.removeCallbacks(it) }
        timeoutRunnable = null
        runCatching { ringtone?.stop() }
        ringtone = null
        runCatching { vibrator?.cancel() }
        vibrator = null
    }
}

// ---------------------------------------------------------------- 通话状态机

/**
 * 一通来电的落点：待接状态存 prefs（进程被杀也认得），接听/拒绝/未接
 * 三条路都先抢占状态再落日志，通知按钮、来电页、超时回调谁先到谁算数，
 * 不会重复记。
 */
object IncomingCallController {

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PENDING_PREFS, Context.MODE_PRIVATE)

    fun isRinging(context: Context): Boolean {
        val p = prefs(context)
        if (!p.getBoolean("active", false)) return false
        val startedAt = p.getLong("startedAt", 0L)
        // 超过响铃时长还没清掉的是残留，不算在响
        return System.currentTimeMillis() - startedAt < INCOMING_CALL_RING_TIMEOUT_MS + 15_000
    }

    /** 这通开始响的时刻；来电页补启铃声时按剩余时长对齐超时 */
    fun ringStartedAt(context: Context): Long = prefs(context).getLong("startedAt", 0L)

    fun startRinging(context: Context, himName: String, reason: String, conversationId: String) {
        val appContext = context.applicationContext
        prefs(appContext).edit()
            .putBoolean("active", true)
            .putString("himName", himName)
            .putString("reason", reason)
            .putString("conversationId", conversationId)
            .putLong("startedAt", System.currentTimeMillis())
            .apply()
        postFullScreenNotification(appContext, himName, reason, conversationId)
        IncomingCallRinger.start(
            appContext, RoomsExtraStore.loadCallSettings(appContext),
        ) { missed(appContext) }
    }

    /** 接听：停铃、撤通知、落日志，返回要进的会话 id；已经处理过返回 null */
    @Synchronized
    fun answer(context: Context): String? {
        val pending = claim(context) ?: return null
        finishRinging(context, "answered", pending.reason)
        return pending.conversationId
    }

    @Synchronized
    fun decline(context: Context) {
        val pending = claim(context) ?: return
        finishRinging(context, "declined", pending.reason)
    }

    @Synchronized
    fun missed(context: Context) {
        val pending = claim(context) ?: return
        finishRinging(context, "missed", pending.reason)
    }

    private data class Pending(val reason: String, val conversationId: String)

    private fun claim(context: Context): Pending? {
        val p = prefs(context)
        if (!p.getBoolean("active", false)) return null
        val pending = Pending(
            reason = p.getString("reason", "").orEmpty(),
            conversationId = p.getString("conversationId", "").orEmpty()
                .ifBlank { Uuid.random().toString() },
        )
        p.edit().putBoolean("active", false).apply()
        return pending
    }

    private fun finishRinging(context: Context, state: String, reason: String) {
        IncomingCallRinger.stop()
        NotificationManagerCompat.from(context.applicationContext)
            .cancel(INCOMING_CALL_NOTIFICATION_ID)
        val log = RoomsExtraStore.loadCallLog(context)
        RoomsExtraStore.saveCallLog(
            context,
            listOf(
                CallLogEntry(Uuid.random().toString(), state, reason, System.currentTimeMillis())
            ) + log,
        )
    }

    private fun postFullScreenNotification(
        context: Context,
        himName: String,
        reason: String,
        conversationId: String,
    ) {
        ensureChannel(context)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        fun callActivityIntent(action: String?): Intent =
            Intent(context, IncomingCallActivity::class.java).apply {
                putExtra(EXTRA_CALL_HIM_NAME, himName)
                putExtra(EXTRA_CALL_REASON, reason)
                putExtra("conversationId", conversationId)
                if (action != null) putExtra(EXTRA_CALL_ACTION, action)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        val fullScreen = PendingIntent.getActivity(context, 1, callActivityIntent(null), flags)
        // 接听走 Activity（通知按钮的 PendingIntent 有后台启动豁免，
        // 广播接收器里 startActivity 没有）；拒绝不需要界面，走广播
        val answer = PendingIntent.getActivity(
            context, 2, callActivityIntent(CALL_ACTION_ANSWER), flags,
        )
        val decline = PendingIntent.getBroadcast(
            context, 3,
            Intent(context, IncomingCallActionReceiver::class.java).setAction(ACTION_DECLINE),
            flags,
        )
        val notification = NotificationCompat.Builder(context, INCOMING_CALL_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$himName 邀请你语音通话")
            .setContentText("「$reason」")
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setTimeoutAfter(INCOMING_CALL_RING_TIMEOUT_MS)
            .setFullScreenIntent(fullScreen, true)
            .setContentIntent(fullScreen)
            .addAction(0, "拒绝", decline)
            .addAction(0, "接听", answer)
            .build()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(context)
                .notify(INCOMING_CALL_NOTIFICATION_ID, notification)
        }
        // 没通知权限时铃声振动照响，但锁屏全屏页拉不起来——来电页里明说了要开
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(INCOMING_CALL_CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            INCOMING_CALL_CHANNEL_ID, "来电邀请", NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "他打来邀请语音时全屏响铃"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            // 铃声振动由 IncomingCallRinger 自己管（要能接听即停），渠道不重复响
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    /** Android 14+ 全屏通知要单独授权；低版本默认可用 */
    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.canUseFullScreenIntent()
    }
}

/** 通知上的「拒绝」：停铃、落日志，不拉界面 */
class IncomingCallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_DECLINE) {
            IncomingCallController.decline(context)
        }
    }
}

/** 接听后进聊天页并自动开麦的意图（RouteActivity 认这两个 extra） */
fun answeredCallIntent(context: Context, conversationId: String): Intent =
    Intent(context, RouteActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra("conversationId", conversationId)
        putExtra(EXTRA_AUTO_VOICE, true)
    }
