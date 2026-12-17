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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import android.content.Context
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 卡片质感三套（念念定名）+ 材质三档。
 * 她要的是有卡片感和柔和阴影的层次，不是只有细线的平卡：
 * 阴影按质感分色（邮票灰柔影 / 丁香紫纸淡影 / 茉莉暖纸影），
 * 材质再调阴影实淡与通透（纯色实影 / 磨砂淡影 / 液态高光边+影）。
 * 不要 RikkaHub 大圆角土气图标风：圆角压到 6~12dp。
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

data class CardStyleSpec(
    val container: Color,
    val border: Color,
    val borderWidth: Dp,
    val corner: Dp,
    val titleFont: FontFamily,
    val accent: Color,
    /** 阴影高度，越大影子越散越柔 */
    val shadowElevation: Dp,
    /** 主阴影色（带质感色偏，alpha 决定实淡） */
    val shadowSpot: Color,
    /** 环境阴影色，比主影更淡一层 */
    val shadowAmbient: Color,
    /** 卡面顶部高光线颜色，液态玻璃最明显，纯色近乎没有 */
    val highlight: Color,
    /** 页面底色：三套皮肤连整页底一起换，不只是卡片换个影子色 */
    val pageBackground: Color = Color(0xFFEFEBF7),
    /** 装饰线色（齿孔/信纸横线/双框/邮戳），三套各画各的 */
    val decoration: Color = Color(0xFF8B7BC7),
    /** 这份 spec 是哪套质感、哪档材质，逐处套用时靠它调通透 */
    val texture: CardTexture = CardTexture.LILAC_LETTER,
    val material: CardMaterial = CardMaterial.SOLID,
) {
    /** 有色容器（主按钮/开关/滑杆等）套材质后的不透明度：纯色实、磨砂透一点、液态更透 */
    val accentAlpha: Float
        get() = when (material) {
            CardMaterial.SOLID -> 1f
            CardMaterial.FROSTED -> 0.86f
            CardMaterial.LIQUID -> 0.70f
        }

    /** 把任意语义色染上当前材质的通透，不改色相 */
    fun tint(color: Color): Color = color.copy(alpha = color.alpha * accentAlpha)

    /** 弱容器（文字钮/图标钮/标签药丸底）：卡面色再淡一层 */
    fun softContainer(strength: Float = 0.55f): Color =
        container.copy(alpha = container.alpha * strength)
}

fun cardStyleSpec(texture: CardTexture, material: CardMaterial, dark: Boolean, context: Context? = null): CardStyleSpec {
    val base = when (texture) {
        // 小猫邮票：PWA「我的账号/环境感知」那套，干净白卡、细灰线、灰色柔影
        CardTexture.KITTY_STAMP -> CardStyleSpec(
            container = if (dark) Color(0xFF232326) else Color(0xFFFFFFFF),
            border = if (dark) Color(0xFF3A3A3C) else Color(0xFFE7E7EB),
            borderWidth = 1.dp,
            corner = 3.dp,
            titleFont = FontFamily.Default,
            accent = Color(0xFF3A3A3C),
            pageBackground = if (dark) Color(0xFF17171A) else Color(0xFFF4F4F6),
            decoration = if (dark) Color(0xFF6E6E78) else Color(0xFFC9CDD6),
            shadowElevation = 7.dp,
            shadowSpot = Color(0xFF3C3C46).copy(alpha = if (dark) 0.45f else 0.20f),
            shadowAmbient = Color(0xFF3C3C46).copy(alpha = if (dark) 0.30f else 0.10f),
            highlight = Color.White.copy(alpha = if (dark) 0.06f else 0.5f),
        )
        // 丁香信笺：Virgo 紫色纸质，紫调淡影，影子比邮票更散
        CardTexture.LILAC_LETTER -> CardStyleSpec(
            container = if (dark) Color(0xFF2E2742) else Color(0xFFF5F1FC),
            border = if (dark) Color(0xFF524670) else Color(0xFFDDD2F2),
            borderWidth = 1.dp,
            corner = 16.dp,
            titleFont = FontFamily.Serif,
            accent = Color(0xFF7A63B8),
            pageBackground = if (dark) Color(0xFF1D1830) else Color(0xFFEEE8FA),
            decoration = if (dark) Color(0xFF7A63B8) else Color(0xFFC4B2E8),
            shadowElevation = 9.dp,
            shadowSpot = Color(0xFF6E5AA8).copy(alpha = if (dark) 0.50f else 0.30f),
            shadowAmbient = Color(0xFF8B7BC7).copy(alpha = if (dark) 0.32f else 0.16f),
            highlight = Color.White.copy(alpha = if (dark) 0.08f else 0.55f),
        )
        // 茉莉旧信：票夹小样花体纸质，暖白纸面、暖棕纸影
        CardTexture.JASMINE_LETTER -> CardStyleSpec(
            container = if (dark) Color(0xFF322C24) else Color(0xFFFCF8EF),
            border = if (dark) Color(0xFF574E3E) else Color(0xFFE8DFC9),
            borderWidth = 1.dp,
            corner = 6.dp,
            // 茉莉旧信真花体：票夹小样里的 Pinyon Script 抽出转 TTF 打包，不再用系统 Cursive
            titleFont = context?.let { pinyonFontFamily(it) } ?: FontFamily.Cursive,
            accent = Color(0xFF9A7B45),
            pageBackground = if (dark) Color(0xFF211C14) else Color(0xFFF6EFE0),
            decoration = if (dark) Color(0xFF8A7440) else Color(0xFFD8C69A),
            shadowElevation = 8.dp,
            shadowSpot = Color(0xFF8A7440).copy(alpha = if (dark) 0.48f else 0.30f),
            shadowAmbient = Color(0xFFA08C5B).copy(alpha = if (dark) 0.30f else 0.16f),
            highlight = Color(0xFFFFFBF0).copy(alpha = if (dark) 0.07f else 0.6f),
        )
    }
    // 材质调阴影实淡、通透与高光：纯色实影，磨砂淡影，液态高光边+影
    val styled = when (material) {
        CardMaterial.SOLID -> base
        CardMaterial.FROSTED -> base.copy(
            container = base.container.copy(alpha = 0.74f),
            border = base.border.copy(alpha = 0.75f),
            shadowElevation = base.shadowElevation * 0.55f,
            shadowSpot = base.shadowSpot.copy(alpha = base.shadowSpot.alpha * 0.55f),
            shadowAmbient = base.shadowAmbient.copy(alpha = base.shadowAmbient.alpha * 0.6f),
            highlight = base.highlight.copy(alpha = base.highlight.alpha * 0.8f),
        )
        CardMaterial.LIQUID -> base.copy(
            container = base.container.copy(alpha = 0.58f),
            border = Color.White.copy(alpha = if (dark) 0.35f else 0.75f),
            borderWidth = 1.2.dp,
            corner = 12.dp,
            shadowElevation = base.shadowElevation * 0.85f,
            shadowSpot = base.shadowSpot.copy(alpha = base.shadowSpot.alpha * 0.85f),
            highlight = Color.White.copy(alpha = if (dark) 0.28f else 0.9f),
        )
    }
    return styled.copy(texture = texture, material = material)
}

/** 当前卡片质感，由 RikkahubTheme 按设置提供，桌面/设置/分组卡统一读它。 */
val LocalCardStyle = compositionLocalOf {
    cardStyleSpec(CardTexture.LILAC_LETTER, CardMaterial.SOLID, dark = false)
}

/**
 * 带阴影的卡面：柔影 + 卡面底色 + 细线边 + 顶部高光线。
 * shadowScale 给小元素（图标盒、色卡）把影子收小，大卡用 1f。
 */
fun Modifier.cardSurface(
    spec: CardStyleSpec,
    shape: Shape = RoundedCornerShape(spec.corner),
    shadowScale: Float = 1f,
): Modifier = this
    .shadow(
        elevation = spec.shadowElevation * shadowScale,
        shape = shape,
        clip = false,
        ambientColor = spec.shadowAmbient,
        spotColor = spec.shadowSpot,
    )
    .clip(shape)
    .background(spec.container)
    .border(spec.borderWidth, spec.border, shape)
    .drawWithContent {
        // 三套皮肤的真样子画在内容底下（齿孔/信纸线/双框邮戳），不挡字：
        // 小元素（药丸、图标盒）只留边框圆角差，大卡才画满装饰。
        val big = size.width > 110.dp.toPx() && size.height > 52.dp.toPx()
        if (big) {
            val deco = spec.decoration
            when (spec.texture) {
                CardTexture.KITTY_STAMP -> {
                    // 小猫邮票（PWA/票夹版头那张）：四边齿孔 + 内细框 + 右上小猫爪
                    val r = 2.6.dp.toPx(); val step = 11.dp.toPx(); val inset = 5.dp.toPx()
                    var x = inset + step / 2
                    while (x < size.width - inset) {
                        drawCircle(deco.copy(alpha = 0.55f), r, Offset(x, inset))
                        drawCircle(deco.copy(alpha = 0.55f), r, Offset(x, size.height - inset))
                        x += step
                    }
                    var y = inset + step / 2
                    while (y < size.height - inset) {
                        drawCircle(deco.copy(alpha = 0.55f), r, Offset(inset, y))
                        drawCircle(deco.copy(alpha = 0.55f), r, Offset(size.width - inset, y))
                        y += step
                    }
                    val f = 10.dp.toPx()
                    drawRect(deco.copy(alpha = 0.7f), Offset(f, f),
                        Size(size.width - 2 * f, size.height - 2 * f), style = Stroke(0.8.dp.toPx()))
                    // 小猫爪：一个掌垫 + 四个趾垫，右上角
                    val cx = size.width - 24.dp.toPx(); val cy = 20.dp.toPx()
                    val paw = spec.accent.copy(alpha = 0.35f)
                    drawOval(paw, Offset(cx - 5.dp.toPx(), cy), Size(10.dp.toPx(), 8.dp.toPx()))
                    listOf(-8f, -3f, 3f, 8f).forEach { dx ->
                        drawOval(paw, Offset(cx + dx.dp.toPx() - 2.dp.toPx(), cy - 6.dp.toPx()),
                            Size(4.dp.toPx(), 5.5.dp.toPx()))
                    }
                }
                CardTexture.LILAC_LETTER -> {
                    // 丁香信笺（Virgo 紫纸）：信纸横线 + 左侧装订竖线 + 右上丁香花串
                    val line = deco.copy(alpha = 0.35f)
                    var y = 26.dp.toPx()
                    while (y < size.height - 8.dp.toPx()) {
                        drawLine(line, Offset(14.dp.toPx(), y),
                            Offset(size.width - 14.dp.toPx(), y), 0.8.dp.toPx())
                        y += 22.dp.toPx()
                    }
                    drawLine(deco.copy(alpha = 0.55f), Offset(14.dp.toPx(), 10.dp.toPx()),
                        Offset(14.dp.toPx(), size.height - 10.dp.toPx()), 1.dp.toPx())
                    // 丁香：一串由大到小的紫圆点，右上角垂下来
                    val cx = size.width - 22.dp.toPx()
                    listOf(0f to 5.5f, -6f to 4.5f, 6f to 4.5f, -3f to 3.8f, 3f to 3.8f, 0f to 3f)
                        .forEachIndexed { i, (dx, r) ->
                            drawCircle(
                                Color(0xFF9B83D6).copy(alpha = 0.5f - i * 0.05f),
                                r.dp.toPx(),
                                Offset(cx + dx.dp.toPx(), (14 + i * 6).dp.toPx()),
                            )
                        }
                }
                CardTexture.JASMINE_LETTER -> {
                    // 茉莉旧信（票夹花体纸）：双细框 + 右上邮戳圆 + 左下茉莉五瓣
                    val f1 = 6.dp.toPx(); val f2 = 9.5.dp.toPx()
                    drawRect(deco.copy(alpha = 0.8f), Offset(f1, f1),
                        Size(size.width - 2 * f1, size.height - 2 * f1), style = Stroke(0.9.dp.toPx()))
                    drawRect(deco.copy(alpha = 0.55f), Offset(f2, f2),
                        Size(size.width - 2 * f2, size.height - 2 * f2), style = Stroke(0.7.dp.toPx()))
                    // 邮戳：票夹那枚 --seal 陶红双圆 + 波浪线
                    val seal = Color(0xFFB26A62).copy(alpha = 0.38f)
                    val pc = Offset(size.width - 30.dp.toPx(), 30.dp.toPx())
                    drawCircle(seal, 17.dp.toPx(), pc, style = Stroke(1.4.dp.toPx()))
                    drawCircle(seal, 12.5.dp.toPx(), pc, style = Stroke(0.9.dp.toPx()))
                    repeat(3) { i ->
                        val wy = pc.y - 6.dp.toPx() + i * 6.dp.toPx()
                        drawLine(seal, Offset(pc.x - 26.dp.toPx(), wy),
                            Offset(pc.x - 12.dp.toPx(), wy), 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f)))
                    }
                    // 茉莉：五瓣小白花带金心，左下角
                    val fc = Offset(22.dp.toPx(), size.height - 20.dp.toPx())
                    repeat(5) { i ->
                        val a = Math.toRadians((i * 72 - 90).toDouble())
                        drawCircle(Color.White.copy(alpha = 0.85f), 4.2.dp.toPx(),
                            Offset(fc.x + (kotlin.math.cos(a) * 5.dp.toPx()).toFloat(),
                                fc.y + (kotlin.math.sin(a) * 5.dp.toPx()).toFloat()))
                    }
                    drawCircle(Color(0xFFD9B45B).copy(alpha = 0.9f), 2.4.dp.toPx(), fc)
                }
            }
        }
        drawContent()
        // 顶部一条高光线，液态玻璃最亮，给卡面玻璃/纸的层次
        val y = 1.dp.toPx()
        drawLine(
            color = spec.highlight,
            start = Offset(12.dp.toPx(), y),
            end = Offset(size.width - 12.dp.toPx(), y),
            strokeWidth = 1.dp.toPx(),
        )
    }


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
    return RoundedCornerShape(
        topStart = spec.corner + 10.dp, topEnd = spec.corner + 10.dp,
    )
}

@Composable
fun materialDialogShape(): Shape =
    RoundedCornerShape(LocalCardStyle.current.corner + 8.dp)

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
    return CardDefaults.cardElevation(
        defaultElevation = spec.shadowElevation * scale,
        pressedElevation = spec.shadowElevation * scale * 0.5f,
    )
}

/** 主按钮：主题主色按材质通透，纯色实、磨砂/液态透出底下 */
@Composable
fun materialButtonColors(): ButtonColors {
    val spec = LocalCardStyle.current
    return ButtonDefaults.buttonColors(
        containerColor = spec.tint(MaterialTheme.colorScheme.primary),
        contentColor = MaterialTheme.colorScheme.onPrimary,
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
    return SwitchDefaults.colors(
        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
        checkedTrackColor = spec.tint(MaterialTheme.colorScheme.primary),
        checkedBorderColor = spec.border,
        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
        uncheckedTrackColor = spec.container,
        uncheckedBorderColor = spec.border,
    )
}

@Composable
fun materialSliderColors(): SliderColors {
    val spec = LocalCardStyle.current
    return SliderDefaults.colors(
        thumbColor = spec.tint(MaterialTheme.colorScheme.primary),
        activeTrackColor = spec.tint(MaterialTheme.colorScheme.primary),
        inactiveTrackColor = spec.container,
        activeTickColor = MaterialTheme.colorScheme.onPrimary,
        inactiveTickColor = spec.border,
    )
}

@Composable
fun materialCheckboxColors(): CheckboxColors {
    val spec = LocalCardStyle.current
    return CheckboxDefaults.colors(
        checkedColor = spec.tint(MaterialTheme.colorScheme.primary),
        uncheckedColor = spec.border,
        checkmarkColor = MaterialTheme.colorScheme.onPrimary,
    )
}

@Composable
fun materialRadioColors(): RadioButtonColors {
    val spec = LocalCardStyle.current
    return RadioButtonDefaults.colors(
        selectedColor = spec.tint(MaterialTheme.colorScheme.primary),
        unselectedColor = spec.border,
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
    return TextFieldDefaults.colors(
        focusedContainerColor = spec.container,
        unfocusedContainerColor = spec.softContainer(0.75f),
        disabledContainerColor = spec.softContainer(0.4f),
        focusedIndicatorColor = spec.accent,
        unfocusedIndicatorColor = spec.border,
    )
}

/** 输入框 / 搜索框（描边式） */
@Composable
fun materialOutlinedTextFieldColors(): TextFieldColors {
    val spec = LocalCardStyle.current
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = spec.container,
        unfocusedContainerColor = spec.softContainer(0.75f),
        disabledContainerColor = spec.softContainer(0.4f),
        focusedBorderColor = spec.accent,
        unfocusedBorderColor = spec.border,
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
