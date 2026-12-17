package me.rerere.rikkahub.ui.pages.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.getCurrentAssistant

@Composable
fun AssistantBackground(setting: Settings, modifier: Modifier) {
    val assistant = setting.getCurrentAssistant()
    if (assistant.useGradientBackground) {
        MeshGradientBackground(modifier = modifier)
        return
    }
    // 背景图仓库选中的优先；没选才用他的设置里的背景
    val repoBackground = setting.displaySetting.chatBackgrounds
        .firstOrNull { it.id == setting.displaySetting.chatBackgroundSelectedId }?.uri
    val backgroundModel = repoBackground ?: assistant.background
    if (backgroundModel != null) {
        val backgroundColor = MaterialTheme.colorScheme.background
        val backgroundOpacity = assistant.backgroundOpacity.coerceIn(0f, 1f)
        Box(modifier = modifier) {
            AsyncImage(
                model = backgroundModel,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (setting.displaySetting.chatBackgroundBlurDp > 0f)
                            Modifier.blur(setting.displaySetting.chatBackgroundBlurDp.dp) else Modifier
                    )
                    .alpha(backgroundOpacity)
            )

            // 全屏渐变遮罩
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                backgroundColor.copy(alpha = 0.2f + setting.displaySetting.chatBackgroundDim.coerceIn(0f, 0.9f)),
                                backgroundColor.copy(alpha = 0.5f + setting.displaySetting.chatBackgroundDim.coerceIn(0f, 0.9f))
                            )
                        )
                    )
            )
        }
    }
}
