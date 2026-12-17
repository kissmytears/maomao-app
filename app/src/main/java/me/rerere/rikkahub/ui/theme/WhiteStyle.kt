package me.rerere.rikkahub.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.rerere.rikkahub.R

/**
 * 小猫屋「主题」页的两组独立选择：
 * - 配色方案：默认（兔子原来的）/ 白色 / 黑色（小猫邮票，白色固定浅色、黑色固定深色）
 * - 材质：默认 / 简约（平的，无阴影）/ 纸质（票夹小样：细边、小圆角、冷色长阴影、艺术体）
 * 只换颜色、形状、阴影、字号字体；兔子的动画和布局尺寸不动。
 */
enum class StampScheme { NONE, WHITE, BLACK }

enum class CardMaterial { DEFAULT, SIMPLE, PAPER }

/** 材质存在 rikkahub.preferences 里的 key */
const val CARD_MATERIAL_PREF_KEY = "maomao_card_material"

fun String?.toCardMaterial(): CardMaterial = CardMaterial.entries.firstOrNull { it.name == this } ?: CardMaterial.DEFAULT

/** 配色方案是白色或黑色（小猫邮票）时为 true，设置页的公共组件看它换样子 */
val LocalWhiteTheme = staticCompositionLocalOf { false }

/** 要不要显示邮票头：小猫邮票配色或纸质材质 */
val LocalStampHeader = staticCompositionLocalOf { false }

val LocalCardMaterial = staticCompositionLocalOf { CardMaterial.DEFAULT }

data class StampTokens(
    val ink: Color,
    val note: Color,
    val page: Color,
    val pill: Color,
    val switchOff: Color,
    val switchThumbOn: Color,
    val hairline: Color,
)

val LocalStampTokens = staticCompositionLocalOf { WhiteTokens.Light }

object WhiteTokens {
    val Light = StampTokens(
        ink = Color(0xFF2B2E35),
        note = Color(0xFF9A9DA6),
        page = Color(0xFFF4F4F6),
        pill = Color(0xFFF4F4F6),
        switchOff = Color(0xFFE3E4E8),
        switchThumbOn = Color.White,
        hairline = Color(0xFFE6E6EA),
    )

    // 黑色：白色的深色版，开关和 ON 胶囊反过来（白轨黑点 / 白底黑字）
    val Dark = StampTokens(
        ink = Color(0xFFF2F2F4),
        note = Color(0xFF8A8D96),
        page = Color(0xFF17181B),
        pill = Color(0xFF2C2D32),
        switchOff = Color(0xFF3A3B40),
        switchThumbOn = Color(0xFF17181B),
        hairline = Color(0xFF33343A),
    )

    // 柔和扩散的卡片阴影
    val ShadowAmbient = Color(0x143C4048)
    val ShadowSpot = Color(0x1F3C4048)
}

/**
 * 纸质材质的全部取值，照「票夹小样」调的第一版，之后只改这里。
 */
object PaperTokens {
    val Paper = Color(0xFFFFFFFF)
    val Ink = Color(0xFF23272D)
    val Ink2 = Color(0xFF8B9099)
    val Ink3 = Color(0xFFB9BEC6)
    val Hairline = Color(0xFFE7E9ED)
    val Hairline2 = Color(0xFFC9D1DA)
    val Seal = Color(0xFFB26A62)
    val Field = Color(0xFFFBFCFD)
    val Current = Color(0xFF27436E)

    val Radius = 6.dp
    val PillRadius = 999.dp

    // 0 12 24 -14 rgba(40,55,80,.16) + 0 1 3 rgba(40,55,80,.04)：长而淡的冷色阴影
    val ShadowElevation = 12.dp
    val ShadowSpot = Color(0x29283750)
    val ShadowAmbient = Color(0x0A283750)

    // 大卡（邮票头）：0 28 48 -26 rgba(40,55,80,.28)
    val BigShadowElevation = 20.dp
    val BigShadowSpot = Color(0x47283750)

    // 顶部 1px 白色高光
    val TopHighlight = Color(0xFFFFFFFF)

    // 只给纸质新加的小部件用；兔子原来的动画不换
    val Easing = CubicBezierEasing(0.26f, 0.68f, 0.18f, 1f)
}

/** 纸质下的艺术体：英文标题、小标用 Cormorant Garamond，装饰小字用 Pinyon Script；中文仍走系统字体 */
@OptIn(ExperimentalTextApi::class)
object PaperFonts {
    val Serif = FontFamily(
        Font(
            R.font.cormorant_garamond,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(500)),
        ),
        Font(
            R.font.cormorant_garamond,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(600)),
        ),
        Font(
            R.font.cormorant_garamond,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(700)),
        ),
    )
    val Script = FontFamily(Font(R.font.pinyon_script))
}
