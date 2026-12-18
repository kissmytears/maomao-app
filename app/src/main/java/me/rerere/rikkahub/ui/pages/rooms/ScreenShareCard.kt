package me.rerere.rikkahub.ui.pages.rooms

import android.app.Activity
import android.content.Context
import android.graphics.BitmapFactory
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlinx.coroutines.launch
import me.rerere.ai.provider.ProviderManager
import me.rerere.rikkahub.service.AppLockAccessibilityService
import me.rerere.rikkahub.service.ScreenShareService
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.theme.materialTextButtonColors
import org.koin.compose.koinInject

/** 查岗屏幕共享卡：系统授权后截一帧，截图真发给模型识图 + 无障碍屏幕文字，他说一句。 */
@Composable
internal fun ScreenShareCard(foregroundApp: String?) {
    val context = LocalContext.current
    val settings = LocalSettings.current
    val providerManager = koinInject<ProviderManager>()
    val scope = rememberCoroutineScope()
    val capturePath by ScreenShareService.lastCapture.collectAsState()
    val error by ScreenShareService.lastError.collectAsState()
    var hisLine by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            ScreenShareService.start(context, result.resultCode, data)
        }
    }
    RoomCard {
        Text("屏幕共享", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text("点一下系统会问你允不允许，截一帧给他看就停，不会一直录。截图只存这台手机。",
            fontSize = 12.sp, lineHeight = 19.sp)
        TextButton(colors = materialTextButtonColors(), onClick = {
            val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE)
                as MediaProjectionManager
            launcher.launch(manager.createScreenCaptureIntent())
        }) { Text("让他看一眼屏幕", fontSize = 13.sp) }
        error?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.error) }
        capturePath?.let { path ->
            val bitmap = remember(path, File(path).lastModified()) {
                runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
            }
            bitmap?.let {
                Image(it.asImageBitmap(), contentDescription = "刚截的屏幕",
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    contentScale = ContentScale.Fit)
            }
            Spacer(Modifier.height(6.dp))
            TextButton(colors = materialTextButtonColors(), enabled = !busy, onClick = {
                busy = true
                scope.launch {
                    hisLine = runCatching {
                        val screenText = AppLockAccessibilityService.screenText.value
                        generateAsHimWithImage(settings, providerManager,
                            "她刚把屏幕共享给你看了一眼，图就是她现在的屏幕。现在前台应用是：" +
                                (foregroundApp ?: "没读到") + "。" +
                                (if (screenText.isNotBlank()) "屏幕上的文字（无障碍读到的）：$screenText。" else "") +
                                "看清她在看什么，用你的口吻说一句查岗的话，简短、亲近；" +
                                "图里看不清的不要编。",
                            File(path))
                    }.getOrElse { "他没说成（模型可能不支持识图）：" + it.message }
                    busy = false
                }
            }) { Text(if (busy) "他正在看…" else "让他说一句", fontSize = 13.sp) }
        }
        hisLine?.let { Text(it, fontSize = 13.sp, lineHeight = 20.sp) }
    }
}
