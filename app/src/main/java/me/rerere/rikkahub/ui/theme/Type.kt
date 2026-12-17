package me.rerere.rikkahub.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.isSp
import androidx.compose.ui.unit.sp
import me.rerere.rikkahub.R

val base = Typography()
val Typography = Typography()

// Set of Material typography styles to start with
//val Typography = Typography(
//    displayLargeEmphasized = base.displayLargeEmphasized.copy(
//        fontFamily = GoogleSansFlex.Display.Emphasized.Large,
//        fontWeight = FontWeight.Bold
//    ),
//    displayMediumEmphasized = base.displayMediumEmphasized.copy(
//        fontFamily = GoogleSansFlex.Display.Emphasized.Medium,
//        fontWeight = FontWeight.Bold
//    ),
//    displaySmallEmphasized = base.displaySmallEmphasized.copy(
//        fontFamily = GoogleSansFlex.Display.Emphasized.Large,
//        fontWeight = FontWeight.Bold
//    ),
//    headlineLargeEmphasized = base.headlineLargeEmphasized.copy(
//        fontFamily = GoogleSansFlex.Headline.Emphasized.Large,
//        fontWeight = FontWeight.Bold
//    ),
//    headlineMediumEmphasized = base.headlineMediumEmphasized.copy(
//        fontFamily = GoogleSansFlex.Headline.Emphasized.Medium,
//        fontWeight = FontWeight.Bold
//    ),
//    headlineSmallEmphasized = base.headlineSmallEmphasized.copy(
//        fontFamily = GoogleSansFlex.Headline.Emphasized.Large,
//        fontWeight = FontWeight.Bold
//    ),
//    titleLargeEmphasized = base.titleLargeEmphasized.copy(
//        fontFamily = GoogleSansFlex.Title.Emphasized.Large,
//        fontWeight = FontWeight.Bold
//    ),
//    titleMediumEmphasized = base.titleMediumEmphasized.copy(
//        fontFamily = GoogleSansFlex.Title.Emphasized.Medium,
//        fontWeight = FontWeight.Bold
//    ),
//    titleSmallEmphasized = base.titleSmallEmphasized.copy(
//        fontFamily = GoogleSansFlex.Title.Emphasized.Small,
//        fontWeight = FontWeight.Bold
//    ),
//    bodyLargeEmphasized = base.bodyLargeEmphasized.copy(
//        fontFamily = GoogleSansFlex.Body.Emphasized.Large,
//        fontWeight = FontWeight.Bold
//    ),
//    bodyMediumEmphasized = base.bodyMediumEmphasized.copy(
//        fontFamily = GoogleSansFlex.Body.Emphasized.Medium,
//        fontWeight = FontWeight.Bold
//    ),
//    bodySmallEmphasized = base.bodySmallEmphasized.copy(
//        fontFamily = GoogleSansFlex.Body.Emphasized.Small,
//        fontWeight = FontWeight.Bold
//    ),
//    labelLargeEmphasized = base.labelLargeEmphasized.copy(
//        fontFamily = GoogleSansFlex.Label.Emphasized.Large,
//        fontWeight = FontWeight.Bold
//    ),
//    labelMediumEmphasized = base.labelMediumEmphasized.copy(
//        fontFamily = GoogleSansFlex.Label.Emphasized.Medium,
//        fontWeight = FontWeight.Bold
//    ),
//    labelSmallEmphasized = base.labelSmallEmphasized.copy(
//        fontFamily = GoogleSansFlex.Label.Emphasized.Small,
//        fontWeight = FontWeight.Bold
//    ),
//)


/** 界面字体 + 界面字号：整份 Typography 一起换，正文不走这里。 */
fun typographyWith(
    fontFamily: FontFamily,
    scale: Float,
    titleFont: FontFamily = FontFamily.Default,
): Typography {
    if (fontFamily == FontFamily.Default && scale == 1f && titleFont == FontFamily.Default) return Typography
    // 皮肤标题字体：她没自选界面字体时，标题跟皮肤走（丁香衬线/茉莉花体），正文不动
    val title = if (fontFamily == FontFamily.Default) titleFont else fontFamily
    return Typography(
    displayLarge = base.displayLarge.withUiFont(title, scale),
    displayMedium = base.displayMedium.withUiFont(title, scale),
    displaySmall = base.displaySmall.withUiFont(title, scale),
    headlineLarge = base.headlineLarge.withUiFont(title, scale),
    headlineMedium = base.headlineMedium.withUiFont(title, scale),
    headlineSmall = base.headlineSmall.withUiFont(title, scale),
    titleLarge = base.titleLarge.withUiFont(title, scale),
    titleMedium = base.titleMedium.withUiFont(title, scale),
    titleSmall = base.titleSmall.withUiFont(title, scale),
    bodyLarge = base.bodyLarge.withUiFont(fontFamily, scale),
    bodyMedium = base.bodyMedium.withUiFont(fontFamily, scale),
    bodySmall = base.bodySmall.withUiFont(fontFamily, scale),
    labelLarge = base.labelLarge.withUiFont(fontFamily, scale),
    labelMedium = base.labelMedium.withUiFont(fontFamily, scale),
    labelSmall = base.labelSmall.withUiFont(fontFamily, scale),
    displayLargeEmphasized = base.displayLargeEmphasized.withUiFont(title, scale),
    displayMediumEmphasized = base.displayMediumEmphasized.withUiFont(title, scale),
    displaySmallEmphasized = base.displaySmallEmphasized.withUiFont(title, scale),
    headlineLargeEmphasized = base.headlineLargeEmphasized.withUiFont(title, scale),
    headlineMediumEmphasized = base.headlineMediumEmphasized.withUiFont(title, scale),
    headlineSmallEmphasized = base.headlineSmallEmphasized.withUiFont(title, scale),
    titleLargeEmphasized = base.titleLargeEmphasized.withUiFont(title, scale),
    titleMediumEmphasized = base.titleMediumEmphasized.withUiFont(title, scale),
    titleSmallEmphasized = base.titleSmallEmphasized.withUiFont(title, scale),
    bodyLargeEmphasized = base.bodyLargeEmphasized.withUiFont(fontFamily, scale),
    bodyMediumEmphasized = base.bodyMediumEmphasized.withUiFont(fontFamily, scale),
    bodySmallEmphasized = base.bodySmallEmphasized.withUiFont(fontFamily, scale),
    labelLargeEmphasized = base.labelLargeEmphasized.withUiFont(fontFamily, scale),
    labelMediumEmphasized = base.labelMediumEmphasized.withUiFont(fontFamily, scale),
    labelSmallEmphasized = base.labelSmallEmphasized.withUiFont(fontFamily, scale),
    )
}

private fun TextStyle.withUiFont(fontFamily: FontFamily, scale: Float): TextStyle = copy(
    fontFamily = fontFamily,
    fontSize = if (fontSize.isSp) fontSize * scale else fontSize,
    lineHeight = if (lineHeight.isSp) lineHeight * scale else lineHeight,
)

@OptIn(ExperimentalTextApi::class)
val JetbrainsMono = FontFamily(
    Font(
        resId = R.font.jetbrains_mono,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Normal.weight),
        )
    )
)
