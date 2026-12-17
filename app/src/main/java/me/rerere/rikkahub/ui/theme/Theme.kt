package me.rerere.rikkahub.ui.theme

import android.os.Build
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import me.rerere.rikkahub.ui.theme.presets.WHITE_THEME_ID
import me.rerere.rikkahub.ui.theme.presets.BLACK_STAMP_THEME_ID
import me.rerere.rikkahub.ui.hooks.rememberSharedPreferenceString
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import kotlinx.serialization.Serializable
import me.rerere.rikkahub.ui.hooks.rememberAmoledDarkMode
import me.rerere.rikkahub.ui.hooks.rememberCurrentColorMode
import me.rerere.rikkahub.ui.hooks.rememberUserSettingsState
import me.rerere.rikkahub.utils.getActivity

private val ExtendLightColors = lightExtendColors()
private val ExtendDarkColors = darkExtendColors()
val LocalExtendColors = compositionLocalOf { ExtendLightColors }

val LocalDarkMode = compositionLocalOf { false }

private val AMOLED_DARK_BACKGROUND = Color(0xFF000000)

@Serializable
enum class ColorMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Composable
fun RikkahubTheme(
    colorMode: ColorMode = rememberCurrentColorMode(),
    /** 小猫屋：白色/黑色配色固定亮暗；终端这种强制深色的页面传 false */
    allowSchemeOverride: Boolean = true,
    content: @Composable () -> Unit
) {
    val settings by rememberUserSettingsState()
    val materialPref by rememberSharedPreferenceString(CARD_MATERIAL_PREF_KEY, CardMaterial.DEFAULT.name)
    val cardMaterial = materialPref.toCardMaterial()
    val stampScheme = when {
        settings.dynamicColor -> StampScheme.NONE
        settings.themeId == WHITE_THEME_ID -> StampScheme.WHITE
        settings.themeId == BLACK_STAMP_THEME_ID -> StampScheme.BLACK
        else -> StampScheme.NONE
    }

    val darkTheme = when {
        allowSchemeOverride && stampScheme == StampScheme.WHITE -> false
        allowSchemeOverride && stampScheme == StampScheme.BLACK -> true
        colorMode == ColorMode.SYSTEM -> isSystemInDarkTheme()
        colorMode == ColorMode.LIGHT -> false
        else -> true
    }
    val amoledDarkMode by rememberAmoledDarkMode()

    val colorScheme = when {
        settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> {
            val theme = findThemeById(settings.themeId, settings.customThemes)
                ?: findPresetTheme(settings.themeId)
            theme.getColorScheme(dark = darkTheme)
        }
    }
    val colorSchemeConverted = remember(darkTheme, amoledDarkMode, colorScheme) {
        if (darkTheme && amoledDarkMode) {
            colorScheme.copy(
                background = AMOLED_DARK_BACKGROUND,
                surface = AMOLED_DARK_BACKGROUND,
            )
        } else {
            colorScheme
        }
    }
    val extendColors = if (darkTheme) ExtendDarkColors else ExtendLightColors
    // 小猫屋「白色」：卡片圆角 18、大卡 / 底部弹层 24，其余照默认
    // 小猫屋：白色/黑色是小猫邮票（只在它固定的亮暗下生效），纸质是小圆角
    val stampActive = (stampScheme == StampScheme.WHITE && !darkTheme) || (stampScheme == StampScheme.BLACK && darkTheme)
    val shapes = when {
        cardMaterial == CardMaterial.PAPER -> PaperShapes
        stampActive -> WhiteThemeShapes
        else -> null
    }

    // 更新状态栏图标颜色
    val view = LocalView.current
    val activity = view.context.getActivity()
    // 浮窗可能使用 Application Context，没有可更新系统栏的 Activity。
    if (!view.isInEditMode && activity != null) {
        DisposableEffect(view, activity, darkTheme) {
            val window = activity.window
            val controller = WindowCompat.getInsetsController(window, view)
            val previousLightStatusBars = controller.isAppearanceLightStatusBars
            val previousLightNavigationBars = controller.isAppearanceLightNavigationBars
            controller.apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
            onDispose {
                // 嵌套主题（如终端的深色主题）退出时恢复原有系统栏图标颜色。
                controller.isAppearanceLightStatusBars = previousLightStatusBars
                controller.isAppearanceLightNavigationBars = previousLightNavigationBars
            }
        }
    }

    CompositionLocalProvider(
        LocalDarkMode provides darkTheme,
        LocalExtendColors provides extendColors,
        LocalOverscrollFactory provides null,
        LocalWhiteTheme provides stampActive,
        LocalStampHeader provides (stampActive || cardMaterial == CardMaterial.PAPER),
        LocalCardMaterial provides cardMaterial,
        LocalStampTokens provides if (stampScheme == StampScheme.BLACK) WhiteTokens.Dark else WhiteTokens.Light,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorSchemeConverted,
            shapes = shapes,
            typography = Typography,
            content = content,
            motionScheme = MotionScheme.expressive()
        )
    }
}

private val WhiteThemeShapes = Shapes(
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

private val PaperShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(PaperTokens.Radius),
    medium = RoundedCornerShape(PaperTokens.Radius),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

val MaterialTheme.extendColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendColors.current
