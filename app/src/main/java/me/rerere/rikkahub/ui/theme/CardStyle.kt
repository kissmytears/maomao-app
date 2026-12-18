package me.rerere.rikkahub.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButtonColors
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SegmentedButtonColors
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import android.os.Build
import me.rerere.rikkahub.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import android.content.Context
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 三套 UI 皮肤（念念定名，没有「默认」）× 材质三档。
 *
 * - 小猫邮票 KITTY_STAMP：照家里小猫屋 PWA（maomao-desktop/settings/index.html 环境感知/我的账号页）。
 *   页底 #f4f4f6、白卡圆角 28×0.8、柔影 0 6 20 rgba(0,0,0,.07)+0 1 4 rgba(0,0,0,.04)、
 *   黑色 ON 药丸/开关 #2b2b2e、灰色白话注释 #9a9a9f、页顶齿孔邮票 No.00X + 英文 + 线描小猫。
 *   PWA 整页 zoom .8，这里所有尺寸已按 0.8 折算成 dp/sp。卡面本身不画齿孔/内框/猫爪。
 * - 丁香信笺 LILAC_LETTER：Virgo 真实取值（PaperUi/DrawerPaper/MemPaper/PaperSheet 里的资源值，代码自写）。
 *   页底 #ECEAF2、白纸卡圆角 20（列表行 16、记忆纸 18）、影 r7dp dy2dp #14302838、0.8dp 发丝边 #0F000000、
 *   墨 #26252C / 次 #8E8C98 / 小标 #6F6D79 + 衬线斜体英文 #AAA8B3、线描图标 #5E5C68、柔和紫 #5C4E80、
 *   输入底 #F4F3F8 圆角 14、主按钮 #2E2D36。
 * - 茉莉旧信 JASMINE_LETTER：票夹小样（piao-jia-xiao-yang.html）CSS 原值。
 *   纸白 #ffffff、墨 #23272d / #8b9099 / #b9bec6、发丝 #e7e9ed / #dde3ea、圆角 6、
 *   冷色长影 0 28 48 -26 rgba(40,55,80,.28) + 0 2 6 rgba(40,55,80,.05)、墨水蓝 #27436e、邮戳 #b26a62、
 *   Pinyon Script 花体 + Cormorant Garamond 大写小字。
 */
enum class CardTexture(val id: String, val label: String, val english: String) {
    KITTY_STAMP("kitty_stamp", "小猫邮票", "KITTY STAMP"),
    LILAC_LETTER("lilac_letter", "丁香信笺", "LILAC LETTER"),
    JASMINE_LETTER("jasmine_letter", "茉莉旧信", "JASMINE LETTER");

    companion object {
        fun fromId(id: String): CardTexture = entries.find { it.id == id } ?: LILAC_LETTER
    }
}

enum class CardMaterial(val id: String, val label: String) {
    SOLID("solid", "纯色"),
    FROSTED("frosted", "磨砂玻璃"),
    LIQUID("liquid", "液态玻璃");

    companion object {
        fun fromId(id: String): CardMaterial = entries.find { it.id == id } ?: SOLID
    }
}

/**
 * 一层投影，照 CSS box-shadow：x 固定 0，dy 下移，blur 模糊半径（CSS 口径），spread 可为负（收进去）。
 */
data class SkinShadow(val dy: Dp, val blur: Dp, val spread: Dp, val color: Color)

data class CardStyleSpec(
    val container: Color,
    val border: Color,
    val borderWidth: Dp,
    val corner: Dp,
    val titleFont: FontFamily,
    val accent: Color,
    /** 旧接口：没走 cardSurface、自己 Modifier.shadow 的地方用的高度 */
    val shadowElevation: Dp,
    val shadowSpot: Color,
    val shadowAmbient: Color,
    /** 卡面顶部高光线，只有液态玻璃有 */
    val highlight: Color,
    val pageBackground: Color = Color(0xFFECEAF2),
    /** 装饰色（邮戳/小猫线条） */
    val decoration: Color = Color(0xFF7D7D82),
    val texture: CardTexture = CardTexture.LILAC_LETTER,
    val material: CardMaterial = CardMaterial.SOLID,
    /** 真投影：按 CSS 值逐层画（API 28+ 用画笔阴影，旧机退回 elevation） */
    val shadows: List<SkinShadow> = emptyList(),
    /** 正文墨色 / 次要灰 / 更淡的注释灰 */
    val ink: Color = Color(0xFF222222),
    val inkSub: Color = Color(0xFF9A9A9F),
    val inkFaint: Color = Color(0xFFB4B4B8),
    /** 行间分隔线 */
    val hair: Color = Color(0xFFEEEEEF),
    /** 输入框底 */
    val field: Color = Color(0xFFF5F5F7),
    val fieldCorner: Dp = 13.dp,
    /** 设置分组整卡圆角（单卡用 corner） */
    val groupCorner: Dp = 22.dp,
    /** 开关：开 / 关轨道 / 关边线 */
    val switchOn: Color = Color(0xFF2B2B2E),
    val switchOff: Color = Color(0xFFE3E4E8),
    val switchOffBorder: Color = Color.Transparent,
    /** 英文小字体（Helvetica 式无衬线 / Virgo 衬线斜体 / Cormorant） */
    val captionFont: FontFamily = FontFamily.SansSerif,
    val captionItalic: Boolean = false,
    /** 列表行字号：标题 / 白话注释 / 标题字距(em) */
    val itemTitleSize: Float = 13.5f,
    val itemNoteSize: Float = 11.5f,
    val itemTitleSpacing: Float = 0f,
    /** 分组小标题 */
    val groupLabelSize: Float = 12f,
    val groupLabelColor: Color = Color(0xFF222222),
    val groupLabelSpacing: Float = 0.06f,
    /** 设置图标：底块色（透明 = 只画线描图标）/ 图标色 / 底块边长 / 圆角 / 图标大小 */
    val iconTile: Color = Color(0xFFE9E9EC),
    val iconTint: Color = Color(0xFF5C5C62),
    val iconTileSize: Dp = 26.dp,
    val iconTileCorner: Dp = 8.dp,
    val iconSize: Dp = 16.dp,
    /** 主按钮（深色药丸） */
    val buttonDark: Color = Color(0xFF222222),
    val onButtonDark: Color = Color.White,
) {
    val accentAlpha: Float
        get() = when (material) {
            CardMaterial.SOLID -> 1f
            CardMaterial.FROSTED -> 0.86f
            CardMaterial.LIQUID -> 0.70f
        }

    fun tint(color: Color): Color = color.copy(alpha = color.alpha * accentAlpha)

    fun softContainer(strength: Float = 0.55f): Color =
        container.copy(alpha = container.alpha * strength)
}

/** Cormorant Garamond（OFL，licenses/fonts），茉莉旧信的大写小字和数字用 */
@OptIn(ExperimentalTextApi::class)
val CormorantFamily: FontFamily = FontFamily(
    Font(
        R.font.cormorant_garamond,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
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
)

fun cardStyleSpec(texture: CardTexture, material: CardMaterial, dark: Boolean, context: Context? = null): CardStyleSpec {
    val base = when (texture) {
        CardTexture.KITTY_STAMP -> CardStyleSpec(
            // PWA .kc：#fff、圆角 28×.8≈22、柔影
            container = if (dark) Color(0xFF232326) else Color(0xFFFFFFFF),
            border = Color.Transparent,
            borderWidth = 0.dp,
            corner = 22.dp,
            titleFont = FontFamily.Default,
            accent = if (dark) Color(0xFFE8E8EA) else Color(0xFF2B2B2E),
            pageBackground = if (dark) Color(0xFF17171A) else Color(0xFFF4F4F6),
            decoration = if (dark) Color(0xFF9A9AA0) else Color(0xFF7D7D82),
            shadowElevation = 6.dp,
            shadowSpot = Color.Black.copy(alpha = if (dark) 0.45f else 0.12f),
            shadowAmbient = Color.Black.copy(alpha = if (dark) 0.30f else 0.06f),
            highlight = Color.Transparent,
            shadows = listOf(
                SkinShadow(4.8.dp, 16.dp, 0.dp, Color.Black.copy(alpha = if (dark) 0.40f else 0.07f)),
                SkinShadow(0.8.dp, 3.2.dp, 0.dp, Color.Black.copy(alpha = if (dark) 0.25f else 0.04f)),
            ),
            ink = if (dark) Color(0xFFEDEDEF) else Color(0xFF222222),
            inkSub = if (dark) Color(0xFF8E8E93) else Color(0xFF9A9A9F),
            inkFaint = if (dark) Color(0xFF6E6E73) else Color(0xFFA2A2A6),
            hair = if (dark) Color(0xFF2E2E32) else Color(0xFFEEEEEF),
            field = if (dark) Color(0xFF2A2A2E) else Color(0xFFF5F5F7),
            fieldCorner = 13.dp,
            groupCorner = 22.dp,
            switchOn = if (dark) Color(0xFFE8E8EA) else Color(0xFF2B2B2E),
            switchOff = if (dark) Color(0xFF3A3A3E) else Color(0xFFE3E4E8),
            switchOffBorder = Color.Transparent,
            captionFont = FontFamily.SansSerif,
            itemTitleSize = 13.5f,
            itemNoteSize = 11.5f,
            groupLabelSize = 12f,
            groupLabelColor = if (dark) Color(0xFFEDEDEF) else Color(0xFF2E2D2B),
            groupLabelSpacing = 0.06f,
            // 念念定：图标用 dev c494c959 白色版——32dp 白色圆角小方块（圆角 10）+ 柔影，线描图标 18
            iconTile = if (dark) Color(0xFF2A2A2E) else Color(0xFFFFFFFF),
            iconTint = if (dark) Color(0xFFDCDCE0) else Color(0xFF3A3A3D),
            iconTileSize = 32.dp,
            iconTileCorner = 10.dp,
            iconSize = 18.dp,
            buttonDark = if (dark) Color(0xFFE8E8EA) else Color(0xFF222222),
            onButtonDark = if (dark) Color(0xFF17171A) else Color.White,
        )
        CardTexture.LILAC_LETTER -> CardStyleSpec(
            // Virgo PaperUi.drawPaper：白纸 r20，影 r7 dy2 #14302838，发丝 0.8dp #0F000000
            container = if (dark) Color(0xFF26252C) else Color(0xFFFFFFFF),
            border = if (dark) Color(0x1FFFFFFF) else Color(0x0F000000),
            borderWidth = 0.8.dp,
            corner = 20.dp,
            titleFont = FontFamily.Default,
            accent = if (dark) Color(0xFFC9C0E6) else Color(0xFF5C4E80),
            pageBackground = if (dark) Color(0xFF1E1D23) else Color(0xFFECEAF2),
            decoration = if (dark) Color(0xFF9E9BA8) else Color(0xFF8E8C98),
            shadowElevation = 6.dp,
            shadowSpot = if (dark) Color(0x50000000) else Color(0x22302838),
            shadowAmbient = if (dark) Color(0x30000000) else Color(0x14302838),
            highlight = Color.Transparent,
            // Android 阴影半径 7dp ≈ CSS blur 8dp
            shadows = listOf(
                SkinShadow(2.dp, 8.dp, 0.dp, if (dark) Color(0x50000000) else Color(0x14302838)),
            ),
            ink = if (dark) Color(0xFFECEAF2) else Color(0xFF26252C),
            inkSub = if (dark) Color(0xFF9E9BA8) else Color(0xFF8E8C98),
            inkFaint = if (dark) Color(0xFF8C8996) else Color(0xFFAAA8B3),
            hair = if (dark) Color(0x1FFFFFFF) else Color(0xFFE4E3EA),
            field = if (dark) Color(0xFF1E1D23) else Color(0xFFF4F3F8),
            fieldCorner = 14.dp,
            groupCorner = 20.dp,
            switchOn = if (dark) Color(0xFFE6E4EE) else Color(0xFF2E2D36),
            switchOff = if (dark) Color(0xFF35343C) else Color(0xFFE6E5EC),
            switchOffBorder = Color.Transparent,
            captionFont = FontFamily.Serif,
            captionItalic = true,
            itemTitleSize = 15f,
            itemNoteSize = 11.5f,
            groupLabelSize = 12.5f,
            groupLabelColor = if (dark) Color(0xFFB5B2BF) else Color(0xFF6F6D79),
            groupLabelSpacing = 0f,
            // Virgo APK 的 CardGroupIcon：28dp 底块、圆角 7、图标 17；
            // 底色 = 柔和紫 #5C4E80 往白混 86%（深色往 #2A2A30 混 70%），图标 = 柔和紫（深色往白混 45%）
            iconTile = if (dark) Color(0xFF393548) else Color(0xFFE8E6ED),
            iconTint = if (dark) Color(0xFFA59EB9) else Color(0xFF5C4E80),
            iconTileSize = 28.dp,
            iconTileCorner = 7.dp,
            iconSize = 17.dp,
            buttonDark = if (dark) Color(0xFFE6E4EE) else Color(0xFF2E2D36),
            onButtonDark = if (dark) Color(0xFF1E1D23) else Color.White,
        )
        CardTexture.JASMINE_LETTER -> CardStyleSpec(
            // 票夹小样 .config-paper：#fff、1px #dde3ea、圆角 6、冷色长影
            container = if (dark) Color(0xFF1F232A) else Color(0xFFFFFFFF),
            border = if (dark) Color(0xFF323944) else Color(0xFFDDE3EA),
            borderWidth = 1.dp,
            corner = 6.dp,
            titleFont = context?.let { pinyonFontFamily(it) } ?: FontFamily.Cursive,
            accent = if (dark) Color(0xFF9FB4D6) else Color(0xFF27436E),
            pageBackground = if (dark) Color(0xFF15181D) else Color(0xFFFFFFFF),
            decoration = Color(0xFFB26A62),
            shadowElevation = 10.dp,
            shadowSpot = if (dark) Color(0x66000000) else Color(0x47283750),
            shadowAmbient = if (dark) Color(0x30000000) else Color(0x0D283750),
            highlight = Color.Transparent,
            shadows = listOf(
                SkinShadow(28.dp, 48.dp, (-26).dp, if (dark) Color(0x80000000) else Color(0x47283750)),
                SkinShadow(2.dp, 6.dp, 0.dp, if (dark) Color(0x33000000) else Color(0x0D283750)),
            ),
            ink = if (dark) Color(0xFFE6E8EC) else Color(0xFF23272D),
            inkSub = if (dark) Color(0xFF9AA0A9) else Color(0xFF8B9099),
            inkFaint = if (dark) Color(0xFF6B717B) else Color(0xFFB9BEC6),
            hair = if (dark) Color(0xFF2C323B) else Color(0xFFE7E9ED),
            field = if (dark) Color(0xFF1B1F25) else Color(0xFFFBFCFD),
            fieldCorner = 6.dp,
            groupCorner = 6.dp,
            switchOn = if (dark) Color(0xFF6F8CBB) else Color(0xFF27436E),
            switchOff = if (dark) Color(0xFF2A3038) else Color(0xFFEDF0F3),
            switchOffBorder = if (dark) Color(0xFF3A424D) else Color(0xFFC9D1DA),
            captionFont = CormorantFamily,
            itemTitleSize = 13.5f,
            itemNoteSize = 11f,
            itemTitleSpacing = 0.1f,
            groupLabelSize = 12f,
            groupLabelColor = if (dark) Color(0xFF9AA0A9) else Color(0xFF8B9099),
            groupLabelSpacing = 0.42f,
            iconTile = Color.Transparent,
            iconTint = if (dark) Color(0xFF8A919B) else Color(0xFFB9BEC6),
            iconTileSize = 22.dp,
            iconTileCorner = 0.dp,
            iconSize = 18.dp,
            buttonDark = if (dark) Color(0xFFE6E8EC) else Color(0xFF23272D),
            onButtonDark = if (dark) Color(0xFF15181D) else Color(0xFFF7F8FA),
        )
    }
    // 材质：纯色实影，磨砂淡一层+半透，液态更透+白色高光边
    val styled = when (material) {
        CardMaterial.SOLID -> base
        CardMaterial.FROSTED -> base.copy(
            container = base.container.copy(alpha = 0.74f),
            border = if (base.borderWidth > 0.dp) base.border.copy(alpha = base.border.alpha * 0.75f)
                else Color.White.copy(alpha = if (dark) 0.10f else 0.45f),
            borderWidth = if (base.borderWidth > 0.dp) base.borderWidth else 0.8.dp,
            shadowElevation = base.shadowElevation * 0.55f,
            shadowSpot = base.shadowSpot.copy(alpha = base.shadowSpot.alpha * 0.55f),
            shadowAmbient = base.shadowAmbient.copy(alpha = base.shadowAmbient.alpha * 0.6f),
            shadows = base.shadows.map { it.copy(color = it.color.copy(alpha = it.color.alpha * 0.6f)) },
            field = base.field.copy(alpha = 0.7f),
        )
        CardMaterial.LIQUID -> base.copy(
            container = base.container.copy(alpha = 0.58f),
            border = Color.White.copy(alpha = if (dark) 0.35f else 0.75f),
            borderWidth = 1.2.dp,
            shadowElevation = base.shadowElevation * 0.85f,
            shadowSpot = base.shadowSpot.copy(alpha = base.shadowSpot.alpha * 0.85f),
            shadows = base.shadows.map { it.copy(color = it.color.copy(alpha = it.color.alpha * 0.85f)) },
            highlight = Color.White.copy(alpha = if (dark) 0.28f else 0.9f),
            field = base.field.copy(alpha = 0.6f),
        )
    }
    return styled.copy(texture = texture, material = material)
}

/** 当前皮肤，由 RikkahubTheme 按设置提供，全 app 统一读它。 */
val LocalCardStyle = compositionLocalOf {
    cardStyleSpec(CardTexture.LILAC_LETTER, CardMaterial.SOLID, dark = false)
}

/**
 * 按 spec.shadows 画真投影（CSS box-shadow 口径，含负 spread），只画在卡面外面，
 * 不压暗磨砂/液态的半透卡面。API 28 以下硬件画布不支持画笔阴影，退回 elevation。
 */
fun Modifier.skinShadow(spec: CardStyleSpec, shape: Shape, scale: Float = 1f): Modifier =
    shadowLayers(spec.shadows, shape, scale, spec.shadowElevation, spec.shadowAmbient, spec.shadowSpot)

/** 按一组 CSS 口径投影画影子（任意形状，含齿孔邮票这种凹形） */
fun Modifier.shadowLayers(
    shadows: List<SkinShadow>,
    shape: Shape,
    scale: Float = 1f,
    fallbackElevation: Dp = 6.dp,
    fallbackAmbient: Color = Color.Black.copy(alpha = 0.06f),
    fallbackSpot: Color = Color.Black.copy(alpha = 0.12f),
): Modifier {
    if (scale <= 0f || shadows.isEmpty()) return this
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        return this.shadow(
            elevation = fallbackElevation * scale,
            shape = shape,
            clip = false,
            ambientColor = fallbackAmbient,
            spotColor = fallbackSpot,
        )
    }
    return this.drawBehind {
        val cardPath = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawBehind)) }
        clipPath(cardPath, ClipOp.Difference) {
            drawIntoCanvas { canvas ->
                shadows.forEach { s ->
                    val spread = s.spread.toPx() * scale
                    val w = size.width + spread * 2f
                    val h = size.height + spread * 2f
                    if (w <= 0f || h <= 0f) return@forEach
                    val caster = Path().apply {
                        addOutline(shape.createOutline(Size(w, h), layoutDirection, this@drawBehind))
                        translate(Offset(-spread, -spread))
                    }
                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        style = android.graphics.Paint.Style.FILL
                        color = android.graphics.Color.WHITE
                        // CSS blur 半径 → Android 阴影半径（sigma 换算约 0.85 倍）
                        setShadowLayer(
                            (s.blur.toPx() * 0.85f * scale).coerceAtLeast(0.5f),
                            0f,
                            s.dy.toPx() * scale,
                            s.color.toArgb(),
                        )
                    }
                    canvas.nativeCanvas.drawPath(caster.asAndroidPath(), paint)
                }
            }
        }
    }
}

/**
 * 卡面：真投影 + 卡面底色 + 发丝边（+ 液态高光线）。三套都不再画齿孔/信纸横线/花——
 * 邮票只出现在页顶的 SkinPageHeader 里。
 * shadowScale 给小元素（图标盒、药丸）把影子收小，大卡用 1f。
 */
fun Modifier.cardSurface(
    spec: CardStyleSpec,
    shape: Shape = RoundedCornerShape(spec.corner),
    shadowScale: Float = 1f,
): Modifier = this
    .skinShadow(spec, shape, shadowScale)
    .clip(shape)
    .background(spec.container)
    .then(
        if (spec.borderWidth > 0.dp && spec.border.alpha > 0f)
            Modifier.border(spec.borderWidth, spec.border, shape)
        else Modifier
    )
    .then(
        if (spec.highlight.alpha > 0f) Modifier.drawWithContent {
            drawContent()
            val y = 1.dp.toPx()
            drawLine(
                color = spec.highlight,
                start = Offset(12.dp.toPx(), y),
                end = Offset(size.width - 12.dp.toPx(), y),
                strokeWidth = 1.dp.toPx(),
            )
        } else Modifier
    )


/** 材质面别名：卡片/按钮/导航栏/弹窗逐处套用时读起来是同一件事。 */
fun Modifier.materialSurface(
    spec: CardStyleSpec,
    shape: Shape = RoundedCornerShape(spec.corner),
    shadowScale: Float = 1f,
): Modifier = cardSurface(spec, shape, shadowScale)

/** 标签药丸 / 胶囊按钮的材质面：选中影实一点，未选中收影。 */
fun Modifier.materialPill(spec: CardStyleSpec, selected: Boolean = false): Modifier =
    cardSurface(spec, RoundedCornerShape(50), shadowScale = if (selected) 0.8f else 0.35f)

// ---- 逐处套材质的颜色工厂：全 app 的卡/钮/栏/弹窗/弹层/开关滑杆/输入框共用 ----
// 语义色相不动，只把容器换成当前质感的卡面色、按材质档调通透，边线用 spec.border。

@Composable
fun materialContainer(): Color = LocalCardStyle.current.container

@Composable
fun materialSoftContainer(strength: Float = 0.55f): Color =
    LocalCardStyle.current.softContainer(strength)

@Composable
fun materialBorder(): BorderStroke {
    val spec = LocalCardStyle.current
    return BorderStroke(spec.borderWidth, spec.border)
}

@Composable
fun materialSheetShape(): Shape {
    val spec = LocalCardStyle.current
    // Virgo PaperSheet 顶角 24；邮票 PWA .sheet 24×.8；茉莉纸 6+4
    val r = when (spec.texture) {
        CardTexture.KITTY_STAMP -> 20.dp
        CardTexture.LILAC_LETTER -> 24.dp
        CardTexture.JASMINE_LETTER -> 10.dp
    }
    return RoundedCornerShape(topStart = r, topEnd = r)
}

@Composable
fun materialDialogShape(): Shape {
    val spec = LocalCardStyle.current
    return RoundedCornerShape(
        when (spec.texture) {
            CardTexture.KITTY_STAMP -> 22.dp
            CardTexture.LILAC_LETTER -> 24.dp
            CardTexture.JASMINE_LETTER -> 6.dp
        }
    )
}

@Composable
fun materialMenuShape(): Shape =
    RoundedCornerShape(LocalCardStyle.current.corner)

@Composable
fun materialFabShape(): Shape =
    RoundedCornerShape(LocalCardStyle.current.corner + 6.dp)

@Composable
fun materialCardColors(): CardColors = CardDefaults.cardColors(
    containerColor = LocalCardStyle.current.container,
    contentColor = MaterialTheme.colorScheme.onSurface,
)

@Composable
fun materialOutlinedCardColors(): CardColors = CardDefaults.outlinedCardColors(
    containerColor = LocalCardStyle.current.container,
    contentColor = MaterialTheme.colorScheme.onSurface,
)

@Composable
fun materialCardElevation(scale: Float = 0.6f): CardElevation {
    val spec = LocalCardStyle.current
    // 小猫邮票不要 Material 投影（又黑又厚），卡面靠底色和细边分层
    if (spec.texture == CardTexture.KITTY_STAMP) return CardDefaults.cardElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp)
    return CardDefaults.cardElevation(
        defaultElevation = spec.shadowElevation * scale,
        pressedElevation = spec.shadowElevation * scale * 0.5f,
    )
}

/** 主按钮：主题主色按材质通透，纯色实、磨砂/液态透出底下 */
@Composable
fun materialButtonColors(): ButtonColors {
    val spec = LocalCardStyle.current
    // 三套参考稿的主按钮都是深墨药丸（PWA #222 / Virgo #2E2D36 / 票夹 #23272d）
    return ButtonDefaults.buttonColors(
        containerColor = spec.tint(spec.buttonDark),
        contentColor = spec.onButtonDark,
    )
}

/** 胶囊/色调按钮：卡面色打底 */
@Composable
fun materialTonalButtonColors(): ButtonColors {
    val spec = LocalCardStyle.current
    return ButtonDefaults.filledTonalButtonColors(
        containerColor = spec.container,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
fun materialOutlinedButtonColors(): ButtonColors {
    val spec = LocalCardStyle.current
    return ButtonDefaults.outlinedButtonColors(
        containerColor = spec.softContainer(0.6f),
        contentColor = MaterialTheme.colorScheme.primary,
    )
}

/** 文字钮也带一层淡淡的材质药丸底，不再是光秃秃的字 */
@Composable
fun materialTextButtonColors(): ButtonColors {
    val spec = LocalCardStyle.current
    return ButtonDefaults.buttonColors(
        containerColor = spec.softContainer(0.45f),
        contentColor = MaterialTheme.colorScheme.primary,
        disabledContainerColor = spec.softContainer(0.25f),
        disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
    )
}

/** 图标钮：淡淡的材质圆底 */
@Composable
fun materialIconButtonColors(): IconButtonColors {
    val spec = LocalCardStyle.current
    return IconButtonDefaults.iconButtonColors(
        containerColor = spec.softContainer(0.5f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
fun materialFilledIconButtonColors(): IconButtonColors {
    val spec = LocalCardStyle.current
    return IconButtonDefaults.filledIconButtonColors(
        containerColor = spec.tint(MaterialTheme.colorScheme.primary),
        contentColor = MaterialTheme.colorScheme.onPrimary,
    )
}

@Composable
fun materialTonalIconButtonColors(): IconButtonColors {
    val spec = LocalCardStyle.current
    return IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = spec.container,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
fun materialTopBarColors(): TopAppBarColors {
    val spec = LocalCardStyle.current
    return TopAppBarDefaults.topAppBarColors(
        containerColor = spec.container,
        scrolledContainerColor = spec.container,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
        actionIconContentColor = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
fun materialNavItemColors(): NavigationBarItemColors {
    val spec = LocalCardStyle.current
    return NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.onSurface,
        selectedTextColor = MaterialTheme.colorScheme.onSurface,
        indicatorColor = spec.container,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun materialFabContainer(): Color =
    LocalCardStyle.current.tint(MaterialTheme.colorScheme.primaryContainer)

@Composable
fun materialSwitchColors(): SwitchColors {
    val spec = LocalCardStyle.current
    // 开关按皮肤：邮票黑轨白钮、丁香深墨、茉莉墨水蓝；关着是浅灰轨白钮
    return SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = spec.tint(spec.switchOn),
        checkedBorderColor = Color.Transparent,
        checkedIconColor = spec.switchOn,
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = spec.switchOff,
        uncheckedBorderColor = spec.switchOffBorder,
        uncheckedIconColor = spec.switchOff,
    )
}

@Composable
fun materialSliderColors(): SliderColors {
    val spec = LocalCardStyle.current
    return SliderDefaults.colors(
        thumbColor = spec.tint(spec.switchOn),
        activeTrackColor = spec.tint(spec.switchOn),
        inactiveTrackColor = spec.switchOff,
        activeTickColor = MaterialTheme.colorScheme.onPrimary,
        inactiveTickColor = spec.border,
    )
}

@Composable
fun materialCheckboxColors(): CheckboxColors {
    val spec = LocalCardStyle.current
    return CheckboxDefaults.colors(
        checkedColor = spec.tint(spec.switchOn),
        uncheckedColor = spec.inkFaint,
        checkmarkColor = Color.White,
    )
}

@Composable
fun materialRadioColors(): RadioButtonColors {
    val spec = LocalCardStyle.current
    return RadioButtonDefaults.colors(
        selectedColor = spec.tint(spec.switchOn),
        unselectedColor = spec.inkFaint,
    )
}

@Composable
fun materialSegmentedColors(): SegmentedButtonColors {
    val spec = LocalCardStyle.current
    return SegmentedButtonDefaults.colors(
        activeContainerColor = spec.container,
        activeContentColor = MaterialTheme.colorScheme.onSurface,
        activeBorderColor = spec.border,
        inactiveContainerColor = spec.softContainer(0.5f),
        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        inactiveBorderColor = spec.border,
    )
}

/** 标签药丸（Filter/Input chip）：选中卡面实底，未选中淡底，边线 spec */
@Composable
fun materialChipColors(): SelectableChipColors {
    val spec = LocalCardStyle.current
    return FilterChipDefaults.filterChipColors(
        containerColor = spec.softContainer(0.55f),
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = spec.container,
        selectedLabelColor = MaterialTheme.colorScheme.onSurface,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onSurface,
    )
}

/** 输入框 / 搜索框（填充式） */
@Composable
fun materialTextFieldColors(): TextFieldColors {
    val spec = LocalCardStyle.current
    // 邮票/丁香：浅灰圆角底（PWA #f5f5f7 / Virgo #F4F3F8）；茉莉：透明底只留一条发丝下划线
    val jasmine = spec.texture == CardTexture.JASMINE_LETTER
    return TextFieldDefaults.colors(
        focusedContainerColor = if (jasmine) Color.Transparent else spec.field,
        unfocusedContainerColor = if (jasmine) Color.Transparent else spec.field,
        disabledContainerColor = if (jasmine) Color.Transparent else spec.field.copy(alpha = spec.field.alpha * 0.6f),
        focusedIndicatorColor = if (jasmine) spec.accent else Color.Transparent,
        unfocusedIndicatorColor = if (jasmine) spec.hair else Color.Transparent,
        cursorColor = spec.ink,
    )
}

/** 输入框 / 搜索框（描边式） */
@Composable
fun materialOutlinedTextFieldColors(): TextFieldColors {
    val spec = LocalCardStyle.current
    val jasmine = spec.texture == CardTexture.JASMINE_LETTER
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = if (jasmine) spec.container else spec.field,
        unfocusedContainerColor = if (jasmine) spec.container else spec.field,
        disabledContainerColor = spec.field.copy(alpha = spec.field.alpha * 0.6f),
        focusedBorderColor = if (jasmine) spec.accent else spec.inkFaint,
        unfocusedBorderColor = if (jasmine) spec.hair else Color.Transparent,
        cursorColor = spec.ink,
    )
}

/** 连接式/切换胶囊按钮：未选中淡材质底，选中卡面实底 */
@Composable
fun materialToggleButtonColors(): ToggleButtonColors {
    val spec = LocalCardStyle.current
    return ToggleButtonDefaults.colors(
        containerColor = spec.softContainer(0.55f),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = spec.container,
        checkedContentColor = MaterialTheme.colorScheme.onSurface,
    )
}

/** 底栏/导航栏的材质影高 */
@Composable
fun materialBarElevation(): Dp = LocalCardStyle.current.shadowElevation * 0.5f

/** 主题色色卡：现有预设映射成她说的白/灰/粉/蓝等，顺序即展示顺序。 */
data class ThemeColorSwatch(val themeId: String, val label: String, val color: Color)

val ThemeColorSwatches = listOf(
    ThemeColorSwatch("minimal", "白色", Color(0xFFF5F5F5)),
    ThemeColorSwatch("black", "灰色", Color(0xFF8E8E93)),
    ThemeColorSwatch("sakura", "粉色", Color(0xFFF6C6D8)),
    ThemeColorSwatch("ocean", "蓝色", Color(0xFFA8C8EC)),
    ThemeColorSwatch("spring", "绿色", Color(0xFFB7DFC0)),
    ThemeColorSwatch("autumn", "橙色", Color(0xFFF2C49B)),
    ThemeColorSwatch("claude", "米色", Color(0xFFE8DCC8)),
)
