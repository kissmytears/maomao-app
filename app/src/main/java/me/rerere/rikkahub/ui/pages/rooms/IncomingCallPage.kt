package me.rerere.rikkahub.ui.pages.rooms

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.rerere.ai.provider.ProviderManager
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import androidx.core.app.NotificationManagerCompat
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.service.IncomingCallController
import me.rerere.rikkahub.service.IncomingCallRinger
import me.rerere.rikkahub.service.IncomingCallScheduler
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.cardSurface
import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors
import me.rerere.rikkahub.ui.theme.materialSwitchColors
import me.rerere.rikkahub.ui.theme.materialTextButtonColors
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.uuid.Uuid

/**
 * 来电邀请（Virgo 式）：他打来邀请语音，她接听/拒绝。
 * 真：WorkManager 主动排期（随机间隔/每天固定时刻，免打扰顺延）、
 * fullScreenIntent 锁屏全屏来电、铃声振动（接听/拒绝/超时停）、
 * 接听进最近对话并自动启动语音模式、拒绝/45 秒未接落日志、
 * 邀请理由由他现生成。链路在 service/IncomingCall.kt。
 * 明说限制：排期是 WorkManager 不是精确闹钟，国产后台可能拖延到点；
 * Android 14+ 锁屏全屏还要系统「全屏通知」授权，本页有状态和跳转。
 */
@Composable
fun CallInvitePage() {
    val settings = LocalSettings.current
    val providerManager = koinInject<ProviderManager>()
    val repo = koinInject<ConversationRepository>()
    val nav = LocalNavController.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val spec = LocalCardStyle.current
    val assistant = settings.getCurrentAssistant()
    val himName = assistant.name.ifBlank { "他" }

    var callSettings by remember { mutableStateOf(RoomsExtraStore.loadCallSettings(context)) }
    var log by remember { mutableStateOf(RoomsExtraStore.loadCallLog(context)) }
    var ringingReason by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    // 改设置立刻重排：开关/方式/间隔用 REPLACE 重算下一次；
    // 时间文本逐字输入时用 KEEP（链还在不重置，链断了顺手补上）
    fun persistSettings(next: CallInviteSettings, replace: Boolean = true) {
        callSettings = next
        RoomsExtraStore.saveCallSettings(context, next)
        IncomingCallScheduler.sync(context, next, replace = replace)
    }

    // 打开页面对账一次：排期链被强杀/清掉时补上，还在就不动倒计时
    LaunchedEffect(Unit) {
        IncomingCallScheduler.sync(context, callSettings, replace = false)
    }

    var permissionTick by remember { mutableStateOf(0) }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { permissionTick++ }

    fun addLog(state: String, reason: String) {
        val next = listOf(
            CallLogEntry(Uuid.random().toString(), state, reason, System.currentTimeMillis()),
        ) + log
        log = next
        RoomsExtraStore.saveCallLog(context, next)
    }

    // 手动预览也真响铃振动；45 秒没接 = 未接，落日志
    LaunchedEffect(ringingReason) {
        val reason = ringingReason ?: return@LaunchedEffect
        IncomingCallRinger.start(context, callSettings)
        delay(45_000)
        if (ringingReason == reason) {
            IncomingCallRinger.stop()
            ringingReason = null
            addLog("missed", reason)
            notice = "没接上，这通记成未接了。"
        }
    }
    DisposableEffect(Unit) {
        onDispose { if (ringingReason != null) IncomingCallRinger.stop() }
    }

    if (ringingReason != null) {
        // 来电邀请页：头像、名字、他打来的理由，接听/拒绝
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Column(
                Modifier.fillMaxWidth()
                    .cardSurface(spec, RoundedCornerShape(spec.corner + 8.dp))
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                UIAvatar(
                    name = himName, value = assistant.avatar,
                    modifier = Modifier.size(96.dp),
                )
                Spacer(Modifier.height(16.dp))
                Text(himName, fontSize = 22.sp, fontWeight = FontWeight.SemiBold,
                    fontFamily = spec.titleFont)
                Text("邀请你语音通话", fontSize = 12.sp, color = spec.accent)
                Spacer(Modifier.height(10.dp))
                Text("「$ringingReason」", fontSize = 14.sp, lineHeight = 22.sp)
                Spacer(Modifier.height(28.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CallRoundButton("拒绝", Color(0xFFE5534B)) {
                        val reason = ringingReason.orEmpty()
                        IncomingCallRinger.stop()
                        ringingReason = null
                        addLog("declined", reason)
                        notice = "拒绝了。拒绝回执还没接进他的主动消息，他暂时不会因此追问。"
                    }
                    CallRoundButton("接听", Color(0xFF3FA46A)) {
                        val reason = ringingReason.orEmpty()
                        IncomingCallRinger.stop()
                        ringingReason = null
                        addLog("answered", reason)
                        scope.launch {
                            val recent = runCatching {
                                repo.getRecentConversations(assistant.id, 1)
                            }.getOrDefault(emptyList())
                            val target = recent.firstOrNull()?.id?.toString()
                                ?: Uuid.random().toString()
                            // 自动开麦：聊天页就绪后启动现有语音模式
                            nav.navigate(Screen.Chat(target, autoVoice = true))
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("接听进你们最近的对话，自动开麦。",
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    RoomScaffold("来电", "$himName 打来邀请你语音", "排期响铃 · 真") {
        LazyColumn(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                RoomCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("他可以主动打来", fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold)
                            Text("打开后他能在合适的时候邀请你语音",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            colors = materialSwitchColors(),
                            checked = callSettings.enabled,
                            onCheckedChange = { persistSettings(callSettings.copy(enabled = it)) },
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("免打扰", fontSize = 12.sp)
                        OutlinedTextField(
                            callSettings.quietStart,
                            { persistSettings(callSettings.copy(quietStart = it), replace = false) },
                            modifier = Modifier.weight(1f), singleLine = true,
                            colors = materialOutlinedTextFieldColors(),
                        )
                        Text("到", fontSize = 12.sp)
                        OutlinedTextField(
                            callSettings.quietEnd,
                            { persistSettings(callSettings.copy(quietEnd = it), replace = false) },
                            modifier = Modifier.weight(1f), singleLine = true,
                            colors = materialOutlinedTextFieldColors(),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    // 排期方式：随机间隔 / 每天固定时刻
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("排期", fontSize = 12.sp)
                        TextButton(
                            colors = materialTextButtonColors(),
                            onClick = {
                                persistSettings(callSettings.copy(scheduleMode = "random"))
                            },
                        ) {
                            Text(
                                "随机间隔",
                                color = if (callSettings.scheduleMode == "random") spec.accent
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            colors = materialTextButtonColors(),
                            onClick = {
                                persistSettings(callSettings.copy(scheduleMode = "fixed"))
                            },
                        ) {
                            Text(
                                "固定时间",
                                color = if (callSettings.scheduleMode == "fixed") spec.accent
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (callSettings.scheduleMode == "fixed") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("每天", fontSize = 12.sp)
                            OutlinedTextField(
                                callSettings.fixedTime,
                                {
                                    persistSettings(
                                        callSettings.copy(fixedTime = it), replace = false,
                                    )
                                },
                                modifier = Modifier.weight(1f), singleLine = true,
                                colors = materialOutlinedTextFieldColors(),
                            )
                            Text("打来", fontSize = 12.sp)
                        }
                    } else {
                        IntervalStepper(
                            label = "最短间隔",
                            minutes = callSettings.minIntervalMinutes,
                        ) { value ->
                            persistSettings(
                                callSettings.copy(
                                    minIntervalMinutes = value,
                                    maxIntervalMinutes =
                                        maxOf(callSettings.maxIntervalMinutes, value),
                                ),
                            )
                        }
                        IntervalStepper(
                            label = "最长间隔",
                            minutes = callSettings.maxIntervalMinutes,
                        ) { value ->
                            persistSettings(
                                callSettings.copy(
                                    maxIntervalMinutes = value,
                                    minIntervalMinutes =
                                        minOf(callSettings.minIntervalMinutes, value),
                                ),
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("铃声", fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Switch(
                            colors = materialSwitchColors(),
                            checked = callSettings.ringtoneEnabled,
                            onCheckedChange = {
                                persistSettings(
                                    callSettings.copy(ringtoneEnabled = it), replace = false,
                                )
                            },
                        )
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("振动", fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Switch(
                            colors = materialSwitchColors(),
                            checked = callSettings.vibrateEnabled,
                            onCheckedChange = {
                                persistSettings(
                                    callSettings.copy(vibrateEnabled = it), replace = false,
                                )
                            },
                        )
                    }
                    // 权限状态：没通知权限拉不起全屏页；Android 14+ 全屏通知要单独授权
                    val notificationsOn = remember(permissionTick) {
                        NotificationManagerCompat.from(context).areNotificationsEnabled()
                    }
                    val fullScreenOn = remember(permissionTick) {
                        IncomingCallController.canUseFullScreenIntent(context)
                    }
                    if (!notificationsOn) {
                        TextButton(
                            colors = materialTextButtonColors(),
                            onClick = {
                                if (Build.VERSION.SDK_INT >=
                                    Build.VERSION_CODES.TIRAMISU
                                ) {
                                    notificationLauncher.launch(
                                        Manifest.permission.POST_NOTIFICATIONS,
                                    )
                                }
                            },
                        ) { Text("通知没开，锁屏来电拉不起来，点这里开") }
                    } else if (!fullScreenOn) {
                        TextButton(
                            colors = materialTextButtonColors(),
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            AndroidSettings
                                                .ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                            Uri.parse("package:" + context.packageName),
                                        )
                                    )
                                }
                                permissionTick++
                            },
                        ) { Text("全屏通知没授权，锁屏只会弹横幅，点这里去开") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "排期是真的：到点他会打来，锁屏全屏响铃，接听自动开麦。" +
                            "到点时间可能被系统后台限制往后拖一点，免打扰时段顺延到结束。",
                        fontSize = 11.sp, lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    notice?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, fontSize = 12.sp, color = spec.accent, lineHeight = 19.sp)
                    }
                    TextButton(
                        colors = materialTextButtonColors(),
                        enabled = !busy,
                        onClick = {
                            busy = true; notice = null
                            scope.launch {
                                val reason = runCatching {
                                    generateAsHim(
                                        settings, providerManager,
                                        "你现在想给她打语音电话。写一句打来邀请的理由：" +
                                            "口语、亲近、简短（30字内），像来电页上显示的那句。" +
                                            "只输出这句，不要引号。",
                                    )
                                }.getOrElse {
                                    notice = "他那句没生成出来（${it.message ?: "模型没配好"}），" +
                                        "先用默认理由预览。"
                                    "想听听你的声音"
                                }
                                busy = false
                                ringingReason = reason.ifBlank { "想听听你的声音" }
                            }
                        },
                    ) { Text(if (busy) "$himName 正在拨…" else "让$himName 现在打来") }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("通话记录", fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        fontFamily = spec.titleFont, modifier = Modifier.weight(1f))
                    if (log.isNotEmpty()) {
                        TextButton(
                            colors = materialTextButtonColors(),
                            onClick = {
                                log = emptyList()
                                RoomsExtraStore.saveCallLog(context, emptyList())
                            },
                        ) { Text("清空", fontSize = 12.sp) }
                    }
                }
            }
            if (log.isEmpty()) {
                item { RoomCard { Text("还没通过话。让他打来一次试试。", fontSize = 13.sp) } }
            }
            items(log, key = { it.id }) { entry ->
                Column(
                    Modifier.fillMaxWidth()
                        .cardSurface(spec, RoundedCornerShape(spec.corner), shadowScale = 0.55f)
                        .padding(14.dp),
                ) {
                    Text(
                        when (entry.state) {
                            "answered" -> "接听了"
                            "declined" -> "拒绝了"
                            else -> "未接"
                        } + " · " + SimpleDateFormat("M月d日 HH:mm", Locale.CHINA)
                            .format(Date(entry.createdAt)),
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    )
                    if (entry.reason.isNotBlank()) {
                        Text("他说：「${entry.reason}」", fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun CallRoundButton(label: String, color: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(64.dp).shadow(8.dp, CircleShape)
                .background(color, CircleShape).clickable { onClick() },
            contentAlignment = Alignment.Center,
        ) {
            Text(label, color = Color.White, fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun IntervalStepper(label: String, minutes: Int, onChange: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, fontSize = 12.sp, modifier = Modifier.weight(1f))
        TextButton(
            colors = materialTextButtonColors(),
            onClick = { onChange((minutes - 30).coerceAtLeast(15)) },
        ) { Text("-30分") }
        Text(
            if (minutes % 60 == 0) "${minutes / 60}小时"
            else "${minutes / 60}小时${minutes % 60}分",
            fontSize = 12.sp,
        )
        TextButton(
            colors = materialTextButtonColors(),
            onClick = { onChange((minutes + 30).coerceAtMost(7 * 24 * 60)) },
        ) { Text("+30分") }
    }
}
