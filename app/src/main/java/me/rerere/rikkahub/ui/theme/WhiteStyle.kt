package me.rerere.rikkahub.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 小猫屋「白色」主题（小猫邮票）是否生效：选了白色、没开动态取色、而且是浅色模式。
 * 设置页的公共组件（卡片分组、开关、图标块、顶栏、邮票头）看它换样子，只换颜色/形状/阴影/字号，
 * 动画和布局尺寸保持原样。
 */
val LocalWhiteTheme = staticCompositionLocalOf { false }

object WhiteTokens {
    val Ink = Color(0xFF2B2E35)
    val Note = Color(0xFF9A9DA6)
    val Page = Color(0xFFF4F4F6)
    val Pill = Color(0xFFF4F4F6)
    val SwitchOff = Color(0xFFE3E4E8)
    val Hairline = Color(0xFFE6E6EA)
    // 柔和扩散的卡片阴影
    val ShadowAmbient = Color(0x143C4048)
    val ShadowSpot = Color(0x1F3C4048)
}
