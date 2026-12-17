package me.rerere.rikkahub.ui.activity

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import me.rerere.rikkahub.service.CALL_ACTION_ANSWER
import me.rerere.rikkahub.service.EXTRA_CALL_ACTION
import me.rerere.rikkahub.service.EXTRA_CALL_HIM_NAME
import me.rerere.rikkahub.service.EXTRA_CALL_REASON
import me.rerere.rikkahub.service.IncomingCallController
import me.rerere.rikkahub.service.IncomingCallRinger
import me.rerere.rikkahub.service.INCOMING_CALL_RING_TIMEOUT_MS as RING_TIMEOUT_MS
import me.rerere.rikkahub.service.answeredCallIntent
import me.rerere.rikkahub.ui.pages.rooms.RoomsExtraStore
import me.rerere.rikkahub.ui.theme.RikkahubTheme

/**
 * 锁屏全屏来电页：由 fullScreenIntent 通知拉起（见 service/IncomingCall.kt）。
 * showWhenLocked + turnScreenOn 让它在锁屏上亮屏显示；接听时请求解开锁屏，
 * 再进聊天页自动开麦。拒绝/返回/超时都停铃落日志。
 */
class IncomingCallActivity : ComponentActivity() {

    private var handled = false
    private var answeredConversationId: String? = null

    // 接听先要录音权限：给了直接开麦，没给先弹系统授权，答完照样进聊天
    // （聊天页语音模式还会再兜底请求一次）
    private val recordAudioLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { proceedToChat() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()
        val himName = intent.getStringExtra(EXTRA_CALL_HIM_NAME)?.ifBlank { null } ?: "他"
        val reason = intent.getStringExtra(EXTRA_CALL_REASON)?.ifBlank { null }
            ?: "想听听你的声音"
        // 返回键当拒绝：铃不能一直响着没人管（预测性返回下 onBackPressed 不可靠）
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = decline()
        })
        // 铃声振动幂等补启：Worker 已启过就重走一遍，超时按这通的剩余时长对齐
        val startedAt = IncomingCallController.ringStartedAt(this)
            .takeIf { it > 0 } ?: System.currentTimeMillis()
        val elapsed = System.currentTimeMillis() - startedAt
        IncomingCallRinger.start(
            this, RoomsExtraStore.loadCallSettings(this),
            timeoutMs = RING_TIMEOUT_MS - elapsed,
        ) {
            if (!handled) {
                handled = true
                IncomingCallController.missed(this)
                finish()
            }
        }
        setContent {
            RikkahubTheme {
                IncomingCallScreen(
                    himName = himName,
                    reason = reason,
                    onAnswer = { answer() },
                    onDecline = { decline() },
                    onTimeout = {
                        if (!handled) {
                            handled = true
                            IncomingCallController.missed(this@IncomingCallActivity)
                            finish()
                        }
                    },
                )
            }
        }
        // 通知上直接点了「接听」：不用再点一次
        if (intent.getStringExtra(EXTRA_CALL_ACTION) == CALL_ACTION_ANSWER) {
            answer()
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getStringExtra(EXTRA_CALL_ACTION) == CALL_ACTION_ANSWER && !handled) {
            answer()
        }
    }

    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun answer() {
        if (handled) return
        handled = true
        // 先停铃撤通知落日志，再谈权限和跳转；已被超时抢先处理就直接收页
        answeredConversationId = IncomingCallController.answer(this)
        if (answeredConversationId == null) {
            finish()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            proceedToChat()
        } else {
            runCatching { recordAudioLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                .onFailure { proceedToChat() }
        }
    }

    private fun proceedToChat() {
        val conversationId = answeredConversationId
            ?: intent.getStringExtra("conversationId").orEmpty()
        val chatIntent = answeredCallIntent(this, conversationId)
        val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (keyguard?.isKeyguardLocked == true &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
        ) {
            // 安全锁屏要她先解锁，解开再进聊天；取消解锁也照样发意图，
            // 系统会把聊天页压在锁屏后，解锁后直接看到
            keyguard.requestDismissKeyguard(
                this,
                object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() {
                        startActivity(chatIntent)
                        finish()
                    }

                    override fun onDismissCancelled() {
                        startActivity(chatIntent)
                        finish()
                    }

                    override fun onDismissError() {
                        startActivity(chatIntent)
                        finish()
                    }
                },
            )
        } else {
            startActivity(chatIntent)
            finish()
        }
    }

    private fun decline() {
        if (handled) return
        handled = true
        IncomingCallController.decline(this)
        finish()
    }

    override fun onDestroy() {
        // 还没处理就被系统收掉：停铃，状态留给超时/下次对账清
        if (!handled) IncomingCallRinger.stop()
        super.onDestroy()
    }
}

@Composable
private fun IncomingCallScreen(
    himName: String,
    reason: String,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onTimeout: () -> Unit,
) {
    // 兜底超时：铃声回调万一没跑到，页面自己也收（记未接，不记拒绝）
    LaunchedEffect(Unit) {
        delay(RING_TIMEOUT_MS + 5_000)
        onTimeout()
    }
    Column(
        Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(96.dp).shadow(8.dp, CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                himName.take(1),
                fontSize = 36.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(himName, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "邀请你语音通话", fontSize = 12.sp,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(10.dp))
        Text("「$reason」", fontSize = 14.sp, lineHeight = 22.sp)
        Spacer(Modifier.height(36.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            CallButton("拒绝", Color(0xFFE5534B), onDecline)
            CallButton("接听", Color(0xFF3FA46A), onAnswer)
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "接听后进你们最近的对话，自动开麦",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CallButton(label: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(64.dp).shadow(8.dp, CircleShape)
            .background(color, CircleShape).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}
