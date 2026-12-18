package me.rerere.rikkahub.ui.components.ai

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import me.rerere.rikkahub.data.datastore.DisplaySetting
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.cardSurface
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider

// 顶部栏按钮的浮动胶囊容器，背景效果与底部输入框保持一致；
// 背景单独一层，按 [showBackground] 淡入淡出，按钮本身始终显示
@Composable
fun ChatTopBarCapsule(
    hazeState: HazeState,
    displaySetting: DisplaySetting,
    showBackground: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val spec = LocalCardStyle.current
    val containerColor = spec.container
    val barShape: RoundedCornerShape = when (displaySetting.topBarStyle) {
        "rounded" -> RoundedCornerShape(16.dp)
        "plain" -> RoundedCornerShape(0.dp)
        else -> CircleShape
    }
    val backgroundAlpha by animateFloatAsState(
        targetValue = if (showBackground && displaySetting.topBarStyle != "plain")
            displaySetting.topBarOpacity.coerceIn(0.2f, 1f) else 0f,
        label = "ChatTopBarCapsuleBackground",
    )
    // 胶囊底：皮肤卡面色按「顶栏不透明度」淡入，不再叠 haze 玻璃白雾（那层白 tint 正是按钮发白的来源），
    // 也不再对整块 Surface 做 graphicsLayer 透明（会把影子一起洗成灰白）
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (backgroundAlpha > 0f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .cardSurface(
                        spec.copy(
                            container = containerColor.copy(
                                alpha = maxOf(containerColor.alpha, 0.94f) * backgroundAlpha,
                            ),
                        ),
                        barShape,
                        shadowScale = 0.5f * backgroundAlpha,
                    )
            )
        }
        CompositionLocalProvider(LocalContentColor provides spec.ink) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

/** 顶栏图标钮：透明底 + 皮肤墨色，不再套 softContainer 的半透明白圆 */
@Composable
fun topBarIconButtonColors(): IconButtonColors {
    val spec = LocalCardStyle.current
    return IconButtonDefaults.iconButtonColors(
        containerColor = Color.Transparent,
        contentColor = spec.ink,
    )
}

/** 顶栏两侧的圆钮底：皮肤卡面实色（磨砂/液态也压到 0.94 不透明）+ 皮肤投影，深浅色都不发白 */
@Composable
fun Modifier.topBarButtonSurface(): Modifier {
    val spec = LocalCardStyle.current
    return this.cardSurface(
        spec.copy(container = spec.container.copy(alpha = maxOf(spec.container.alpha, 0.94f))),
        CircleShape,
        shadowScale = 0.6f,
    )
}
