package me.rerere.rikkahub.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sin

/**
 * Virgo 四套气泡质感，独立于卡片质感三套（小猫邮票/丁香信笺/茉莉旧信）：
 * 卡片质感管设置/桌面等卡面，这里只管聊天气泡本身的底色、边线、影色与表面纹理。
 * NONE 是咱家原样（气泡色跟主题/自定义色，通透与边线跟卡片材质），选了四套之一才接管气泡面。
 */
enum class BubbleTexture(val id: String, val label: String, val desc: String) {
    NONE("none", "跟随材质", "原样：气泡色跟主题，边线影色跟卡片材质"),
    WATERCOLOR_GLASS("watercolor_glass", "水彩玻璃", "粉蓝绿水彩晕染，透着玻璃的亮边"),
    ICE_WHITE("ice_white", "冰透白", "近乎透明的冰白，冷冷的亮边"),
    DREAM_ACRYLIC_JELLY("dream_acrylic_jelly", "梦境亚克力果冻", "粉紫蓝果冻渐变，顶上有一层光泽"),
    WARM_PAPER("warm_paper", "半透明暖纸", "暖白纸面透一点底，带细细纸纹");

    companion object {
        fun fromId(id: String): BubbleTexture = entries.find { it.id == id } ?: NONE
    }
}

enum class BubbleTextureDecor { WATERCOLOR, ICE, JELLY, PAPER }

data class BubbleTextureSpec(
    val brush: Brush,
    val borderColor: Color,
    val borderWidth: Dp,
    /** 气泡影色（带质感色偏），alpha 已含浓淡 */
    val shadowColor: Color,
    /** 质感面上的正文字色：浅质感配深字、深色模式的深质感配浅字，不跟气泡原色猜 */
    val contentColor: Color,
    val decor: BubbleTextureDecor,
)

/**
 * 按质感算气泡面。base 是气泡原色（主题/自定义色，已乘不透明度）：
 * 调色板与 base 掺一部分，宝宝的气泡和他的气泡仍能分开，不透明度滑杆也继续管用。
 * NONE 返回 null，调用方走原材质逻辑。
 */
fun bubbleTextureSpec(texture: BubbleTexture, base: Color, dark: Boolean): BubbleTextureSpec? {
    if (texture == BubbleTexture.NONE) return null
    val palette: List<Color>
    val paletteAlpha: Float
    val blend: Float
    val border: Color
    val borderWidth: Dp
    val shadow: Color
    val content: Color
    val decor: BubbleTextureDecor
    when (texture) {
        BubbleTexture.WATERCOLOR_GLASS -> {
            palette = if (dark) listOf(Color(0xFF5A4258), Color(0xFF354A63), Color(0xFF33524A))
            else listOf(Color(0xFFF9DCE8), Color(0xFFDCEBF9), Color(0xFFDFF3E4))
            paletteAlpha = if (dark) 0.88f else 0.82f
            blend = 0.30f
            border = Color.White.copy(alpha = if (dark) 0.28f else 0.75f)
            borderWidth = 1.dp
            shadow = Color(0xFF9DB8D9).copy(alpha = if (dark) 0.35f else 0.30f)
            content = if (dark) Color(0xFFF3EEF5) else Color(0xFF3A3542)
            decor = BubbleTextureDecor.WATERCOLOR
        }
        BubbleTexture.ICE_WHITE -> {
            palette = if (dark) listOf(Color(0xFF46545F), Color(0xFF2C3947), Color(0xFF3A4652))
            else listOf(Color(0xFFFFFFFF), Color(0xFFEAF4FC), Color(0xFFF7FBFF))
            paletteAlpha = if (dark) 0.85f else 0.78f
            blend = 0.12f
            border = if (dark) Color.White.copy(alpha = 0.35f) else Color(0xFFD6EAF8)
            borderWidth = 1.dp
            shadow = Color(0xFFA8C8EC).copy(alpha = if (dark) 0.30f else 0.28f)
            content = if (dark) Color(0xFFEEF5FA) else Color(0xFF2F3A44)
            decor = BubbleTextureDecor.ICE
        }
        BubbleTexture.DREAM_ACRYLIC_JELLY -> {
            palette = if (dark) listOf(Color(0xFF6B4460), Color(0xFF4E4470), Color(0xFF38506B))
            else listOf(Color(0xFFFBD3E6), Color(0xFFE3D7FB), Color(0xFFCDE7FB))
            paletteAlpha = if (dark) 0.90f else 0.88f
            blend = 0.25f
            border = Color.White.copy(alpha = if (dark) 0.40f else 0.85f)
            borderWidth = 1.5.dp
            shadow = Color(0xFFF0A8C8).copy(alpha = if (dark) 0.38f else 0.42f)
            content = if (dark) Color(0xFFF6EEF8) else Color(0xFF40344A)
            decor = BubbleTextureDecor.JELLY
        }
        BubbleTexture.WARM_PAPER -> {
            palette = if (dark) listOf(Color(0xFF554A3A), Color(0xFF3E362C), Color(0xFF4A4034))
            else listOf(Color(0xFFFFF9EC), Color(0xFFF6EAD2), Color(0xFFFBF3E2))
            paletteAlpha = if (dark) 0.92f else 0.86f
            blend = 0.18f
            border = if (dark) Color(0xFF77694F) else Color(0xFFE2D2B4)
            borderWidth = 1.dp
            shadow = Color(0xFFC9A86A).copy(alpha = if (dark) 0.35f else 0.30f)
            content = if (dark) Color(0xFFF3EAD8) else Color(0xFF4A3F30)
            decor = BubbleTextureDecor.PAPER
        }
        BubbleTexture.NONE -> return null
    }
    val colors = palette.map { c ->
        lerp(c, base.copy(alpha = 1f), blend).copy(alpha = paletteAlpha * base.alpha)
    }
    return BubbleTextureSpec(
        brush = Brush.linearGradient(colors),
        borderColor = border.copy(alpha = border.alpha * base.alpha),
        borderWidth = borderWidth,
        shadowColor = shadow,
        contentColor = content,
        decor = decor,
    )
}

/**
 * 质感表面纹理，画在气泡底色之上、正文之下（调用方把本 modifier 放在 background 之后）。
 * 水彩是几团晕开的色、冰透是一道斜亮、果冻是顶部光泽带、暖纸是细纸纹点。
 */
fun Modifier.bubbleTextureDecor(spec: BubbleTextureSpec): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    when (spec.decor) {
        BubbleTextureDecor.WATERCOLOR -> {
            drawCircle(Color(0xFFF4A9C4).copy(alpha = 0.20f), radius = w * 0.34f,
                center = Offset(w * 0.12f, h * 0.08f))
            drawCircle(Color(0xFF8FBCE8).copy(alpha = 0.18f), radius = w * 0.38f,
                center = Offset(w * 0.88f, h * 0.30f))
            drawCircle(Color(0xFF9AD8B4).copy(alpha = 0.15f), radius = w * 0.30f,
                center = Offset(w * 0.55f, h * 1.02f))
            drawLine(Color.White.copy(alpha = 0.55f),
                Offset(14.dp.toPx(), 1.5.dp.toPx()), Offset(w - 14.dp.toPx(), 1.5.dp.toPx()),
                strokeWidth = 1.dp.toPx())
        }
        BubbleTextureDecor.ICE -> {
            // 一道斜着的冰亮，从左上滑到右下
            drawLine(Color.White.copy(alpha = 0.50f),
                Offset(w * 0.08f, h), Offset(w * 0.42f, 0f), strokeWidth = 14.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.35f),
                Offset(w * 0.52f, h), Offset(w * 0.78f, 0f), strokeWidth = 6.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.70f),
                Offset(14.dp.toPx(), 1.5.dp.toPx()), Offset(w - 14.dp.toPx(), 1.5.dp.toPx()),
                strokeWidth = 1.dp.toPx())
        }
        BubbleTextureDecor.JELLY -> {
            // 果冻光泽：顶部一条圆润的高光带 + 两颗小亮点
            drawRoundRect(Color.White.copy(alpha = 0.38f),
                topLeft = Offset(10.dp.toPx(), 5.dp.toPx()),
                size = Size(w - 20.dp.toPx(), h * 0.34f),
                cornerRadius = CornerRadius(h * 0.17f))
            drawCircle(Color.White.copy(alpha = 0.55f), radius = 2.5.dp.toPx(),
                center = Offset(w * 0.20f, h * 0.22f))
            drawCircle(Color.White.copy(alpha = 0.40f), radius = 1.8.dp.toPx(),
                center = Offset(w * 0.80f, h * 0.16f))
        }
        BubbleTextureDecor.PAPER -> {
            // 纸纹：确定性散点（同一气泡每次画都一样，不闪），暖棕细点
            val step = 13.dp.toPx()
            var row = 0
            var y = step * 0.6f
            while (y < h) {
                var col = 0
                var x = step * 0.6f + if (row % 2 == 0) 0f else step * 0.5f
                while (x < w) {
                    val jitter = sin((row * 31 + col * 17).toDouble()).toFloat() * 2.5.dp.toPx()
                    drawCircle(Color(0xFFB89B62).copy(alpha = 0.13f),
                        radius = 0.8.dp.toPx(), center = Offset(x + jitter, y - jitter))
                    x += step
                    col++
                }
                y += step
                row++
            }
        }
    }
}
