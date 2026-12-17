package me.rerere.rikkahub.ui.theme.presets

import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import me.rerere.rikkahub.ui.theme.PresetTheme

/**
 * 小猫屋「白色」：照旧网页版小猫屋设置页的白底柔阴影：
 * 照网页版「环境感知」页：页面 #f4f4f6、卡片纯白柔阴影、字和强调色都是近黑 #2b2e35、次要字 #9a9da6。
 * 只做浅色；深色模式沿用「极简」的深色。圆角由 [WhiteThemeShapes] 配合（见 Theme.kt）。
 */
const val WHITE_THEME_ID = "white"

val WhiteThemePreset by lazy {
    PresetTheme(
        id = WHITE_THEME_ID,
        name = {
            Text("白色")
        },
        standardLight = whiteLightScheme,
        standardDark = MinimalThemePreset.standardDark,
    )
}

private val whiteLightScheme = lightColorScheme(
    primary = Color(0xFF2B2E35),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF0F0F3),
    onPrimaryContainer = Color(0xFF2B2E35),
    secondary = Color(0xFF9A9DA6),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF0F0F2),
    onSecondaryContainer = Color(0xFF2B2E35),
    tertiary = Color(0xFF2B2E35),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF0F0F3),
    onTertiaryContainer = Color(0xFF2B2E35),
    error = Color(0xFFE5484D),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Color(0xFFA3191E),
    background = Color(0xFFF4F4F6),
    onBackground = Color(0xFF2B2E35),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF2B2E35),
    surfaceVariant = Color(0xFFF4F4F6),
    onSurfaceVariant = Color(0xFF9A9DA6),
    outline = Color(0xFFD9DADF),
    outlineVariant = Color(0xFFECECEF),
    // 底部弹层的遮罩：rgba(60,64,72,.28)，Material 自己会再叠一层透明度
    scrim = Color(0xFF3C4048),
    inverseSurface = Color(0xFF2B2E35),
    inverseOnSurface = Color(0xFFF4F4F6),
    inversePrimary = Color(0xFFC9CBD2),
    surfaceDim = Color(0xFFEDEDEF),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    // 卡片：纯白浮在 #f7f7f8 上
    surfaceContainerLow = Color(0xFFFFFFFF),
    // 输入框底 #f4f4f6
    surfaceContainer = Color(0xFFF4F4F6),
    // 搜索胶囊底 #efeff1
    surfaceContainerHigh = Color(0xFFEFEFF1),
    // 开关关闭的轨道色 #e3e4e8
    surfaceContainerHighest = Color(0xFFE3E4E8),
)
