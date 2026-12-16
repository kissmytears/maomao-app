package me.rerere.rikkahub.ui.pages.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/*
 * 小猫屋：悬浮卡片菜单，替代聊天页「更多」的 Material 下拉菜单。
 *
 * 圆角 20dp 的卡片，浅色下 92% 白、深色下 92% 深灰，柔和阴影，内边距 6dp；
 * 每行 44dp：左边 20dp 线性图标，右边 15sp 文字，行圆角 14dp，按下浅灰高亮。
 * 从按钮右上角缩放 + 淡入展开。
 */

/** 卡片四周留给阴影的透明边，弹窗窗口比卡片大这么一圈，阴影才不会被窗口裁掉 */
private val ShadowRoom = 16.dp
private val MenuGap = 6.dp
private val ScreenMargin = 8.dp

/**
 * 放在按钮所在的 Box 里：弹窗右边和按钮右边对齐、出现在按钮下方。
 * [expanded] 变 false 后会先播完收起动画再移除弹窗。
 */
@Composable
fun FloatingCardMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val visibleState = remember { MutableTransitionState(false) }
    visibleState.targetState = expanded
    if (!visibleState.currentState && !visibleState.targetState) return

    val density = LocalDensity.current
    val positionProvider = remember(density) {
        with(density) {
            FloatingCardMenuPositionProvider(
                shadowRoomPx = ShadowRoom.roundToPx(),
                gapPx = MenuGap.roundToPx(),
                marginPx = ScreenMargin.roundToPx(),
            )
        }
    }
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val cardColor = if (dark) Color(0xFF2B2B2F).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f)

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        Box(modifier = Modifier.padding(ShadowRoom)) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(150)) + scaleIn(
                    animationSpec = tween(180),
                    initialScale = 0.85f,
                    transformOrigin = TransformOrigin(1f, 0f),
                ),
                exit = fadeOut(tween(120)) + scaleOut(
                    animationSpec = tween(120),
                    targetScale = 0.9f,
                    transformOrigin = TransformOrigin(1f, 0f),
                ),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cardColor,
                    shadowElevation = 10.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .width(IntrinsicSize.Max)
                            .widthIn(min = 176.dp, max = 280.dp)
                            .padding(6.dp),
                        content = content,
                    )
                }
            }
        }
    }
}

/** 菜单里的一行 */
@Composable
fun FloatingCardMenuItem(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val baseColor = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    val contentColor = if (enabled) baseColor else baseColor.copy(alpha = 0.38f)
    val highlight = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (pressed && enabled) highlight else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            color = contentColor,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 分组之间的细分隔线 */
@Composable
fun FloatingCardMenuDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .height(0.5.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    )
}

/** 卡片右边对齐按钮右边、顶在按钮下方；放不下时往屏幕里挪。坐标包含四周留给阴影的透明边 */
private class FloatingCardMenuPositionProvider(
    private val shadowRoomPx: Int,
    private val gapPx: Int,
    private val marginPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val minX = marginPx - shadowRoomPx
        val maxX = windowSize.width - popupContentSize.width - marginPx + shadowRoomPx
        val x = (anchorBounds.right + shadowRoomPx - popupContentSize.width).coerceIn(minX, maxOf(minX, maxX))
        val maxY = windowSize.height - popupContentSize.height
        val y = (anchorBounds.bottom + gapPx - shadowRoomPx).coerceAtMost(maxOf(0, maxY))
        return IntOffset(x, y)
    }
}
