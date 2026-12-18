package me.rerere.rikkahub.ui.theme

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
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
    content: @Composable () -> Unit
) {
    val settings by rememberUserSettingsState()

    val darkTheme = when (colorMode) {
        ColorMode.SYSTEM -> isSystemInDarkTheme()
        ColorMode.LIGHT -> false
        ColorMode.DARK -> true
    }
    val amoledDarkMode by rememberAmoledDarkMode()

    val colorScheme = when {
        settings.themeId == "custom_accent" && settings.customThemeColorArgb != 0L -> {
            CustomTheme(primaryColorArgb = settings.customThemeColorArgb).generateColorScheme(dark = darkTheme)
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

    // 材质三档作用到全 app：把 M3 默认取色的槽位全映射到当前质感 spec，
    // 这样没逐个写 colors 的卡片/按钮/顶栏底栏/弹窗/底部弹层/菜单/开关滑杆/
    // 搜索框/标签药丸也都跟着材质走；逐处写了 material*Colors 的地方再叠边线高光。
    // 页面底色 background 保持不透明，磨砂/液态的半透明容器透出的是它。
    val cardSpec = cardStyleSpec(
        CardTexture.fromId(settings.cardTexture),
        CardMaterial.fromId(settings.cardMaterial),
        darkTheme,
        LocalContext.current,
    )
    val materialColorScheme = remember(colorSchemeConverted, cardSpec, darkTheme, amoledDarkMode) {
        val c = cardSpec.container
        colorSchemeConverted.copy(
            // 整页底色跟皮肤走：邮票灰白底 / 丁香淡紫底 / 茉莉暖奶油底（AMOLED 纯黑优先）
            background = if (darkTheme && amoledDarkMode) AMOLED_DARK_BACKGROUND
                else cardSpec.pageBackground,
            primary = cardSpec.tint(colorSchemeConverted.primary),
            primaryContainer = cardSpec.tint(colorSchemeConverted.primaryContainer),
            secondaryContainer = cardSpec.tint(colorSchemeConverted.secondaryContainer),
            tertiaryContainer = cardSpec.tint(colorSchemeConverted.tertiaryContainer),
            errorContainer = cardSpec.tint(colorSchemeConverted.errorContainer),
            surface = c.copy(alpha = maxOf(c.alpha, 0.92f)),
            surfaceBright = c.copy(alpha = maxOf(c.alpha, 0.95f)),
            surfaceDim = c,
            surfaceVariant = c,
            surfaceContainerLowest = c,
            surfaceContainerLow = c,
            surfaceContainer = c,
            surfaceContainerHigh = c.copy(alpha = maxOf(c.alpha, 0.88f)),
            surfaceContainerHighest = c.copy(alpha = maxOf(c.alpha, 0.92f)),
            // 字色也跟皮肤：邮票 #222/#9a9a9f、丁香 Virgo #26252C/#8E8C98、茉莉票夹 #23272d/#8b9099
            onBackground = cardSpec.ink,
            onSurface = cardSpec.ink,
            onSurfaceVariant = cardSpec.inkSub,
            outline = cardSpec.inkFaint,
            outlineVariant = cardSpec.hair,
        )
    }
    // 圆角也跟皮肤：弹窗/菜单/标签/卡片不再是 M3 默认的大圆角
    val skinShapes = remember(cardSpec.texture) {
        when (cardSpec.texture) {
            CardTexture.KITTY_STAMP -> Shapes(
                extraSmall = RoundedCornerShape(6.dp), small = RoundedCornerShape(10.dp),
                medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(22.dp),
                extraLarge = RoundedCornerShape(22.dp),
            )
            CardTexture.LILAC_LETTER -> Shapes(
                extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
                medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(20.dp),
                extraLarge = RoundedCornerShape(24.dp),
            )
            CardTexture.JASMINE_LETTER -> Shapes(
                extraSmall = RoundedCornerShape(3.dp), small = RoundedCornerShape(4.dp),
                medium = RoundedCornerShape(6.dp), large = RoundedCornerShape(6.dp),
                extraLarge = RoundedCornerShape(10.dp),
            )
        }
    }

    CompositionLocalProvider(
        LocalDarkMode provides darkTheme,
        LocalCardStyle provides cardSpec,
        LocalExtendColors provides extendColors,
        LocalOverscrollFactory provides null,
    ) {
        MaterialExpressiveTheme(
            colorScheme = materialColorScheme,
            // 界面字体/字号与正文分开：这里只管界面，正文走 LocalChatFontFamily
            typography = typographyWith(
                rememberUiFontFamily(settings.displaySetting),
                settings.displaySetting.uiFontScale.coerceIn(0.85f, 1.15f),
                titleFont = cardSpec.titleFont,
            ),
            content = content,
            motionScheme = MotionScheme.expressive(),
            shapes = skinShapes,
        )
    }
}

val MaterialTheme.extendColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendColors.current
