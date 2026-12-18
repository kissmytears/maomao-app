package me.rerere.rikkahub.ui.theme

import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import me.rerere.rikkahub.R

/*
 * 三套皮肤的「页面件」：页顶邮票/纸头、kc 卡、卡头、白话注释、ON 状态、小标题。
 * 取值来源见 CardStyle.kt 顶部注释；这里只按 spec.texture 分别画。
 */

// ---------------------------------------------------------------- 齿孔形状

/**
 * 邮票齿孔：矩形四边挖半圆孔，孔心正好落在边线上（照 CSS mask
 * radial-gradient … round，-step/2 偏移），每边孔距按 round 规则均分。
 */
class PerforatedShape(private val holeRadius: Dp, private val step: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { holeRadius.toPx() }
        val st = with(density) { step.toPx() }
        val rect = Path().apply { addRect(Rect(0f, 0f, size.width, size.height)) }
        val holes = Path()
        val nx = maxOf(1, Math.round(size.width / st))
        val ny = maxOf(1, Math.round(size.height / st))
        val sx = size.width / nx
        val sy = size.height / ny
        for (i in 0..nx) {
            holes.addOval(Rect(Offset(i * sx, 0f), r))
            holes.addOval(Rect(Offset(i * sx, size.height), r))
        }
        for (j in 1 until ny) {
            holes.addOval(Rect(Offset(0f, j * sy), r))
            holes.addOval(Rect(Offset(size.width, j * sy), r))
        }
        val result = Path()
        result.op(rect, holes, PathOperation.Difference)
        return Outline.Generic(result)
    }
}

// ---------------------------------------------------------------- 线描小猫

/** PWA 设置页那只坐着的线描小猫（viewBox 5 2 60 60，stroke #7d7d82 1.3） */
private val KittyCatPaths = listOf(
    "M21.5 25.5C19.6 22.4 19.2 18.2 20.4 13.6L21.6 8.2C24 10.4 25.6 11.9 26.8 13C28.6 12.2 30.8 11.9 32.6 12.3L36.2 8.9C37 12.4 37.2 15.6 36.8 18.6C36.4 22.6 34.6 25.6 32.2 27.3C37.6 29.4 42.6 34.4 43.9 41.2C45 47 42.4 52.6 37.4 54.6C34.6 55.6 30 55.8 26.2 55.6C22.8 55.4 21.4 54 21.6 51.4C22 46.6 23.6 41.8 24.8 37.6C25.4 35.2 25 32.8 23.8 30.6C23 29 22.2 27.4 21.5 25.5Z",
    "M30.4 55.4C30.2 50.6 29.8 46.8 28.6 43.6",
    "M42.6 50.6C47.4 51.6 51.8 50 53.4 46.4C54.6 43.6 53.4 40.8 50.8 40.6",
    "M25.4 19.6C26 20.2 26.8 20.2 27.4 19.6",
    "M31.2 19.4C31.8 20 32.6 20 33.2 19.4",
    "M28.8 22.6L29.4 23.2L30 22.6",
)

/** 票夹小样版头那只圆脸小猫（同 viewBox，外加 translate(3 0)，眼睛是实心小圆） */
private val JasmineCatPaths = listOf(
    "M20 26 17 12l11 7",
    "M44 26l3-14-11 7",
    "M20 26c-2 8 2 15 12 15s14-7 12-15c-1-5-6-8-12-8s-11 3-12 8z",
    "M30 34c1 1 3 1 4 0",
    "M14 32H6M15 37l-7 3M50 32h8M49 37l7 3",
    "M24 44c-3 4-2 8 3 8h10c5 0 6-4 3-8",
    "M40 50c6 1 9-2 8-7",
)

@Composable
fun LineCat(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF7D7D82),
    jasmine: Boolean = false,
) {
    val paths = remember(jasmine) {
        (if (jasmine) JasmineCatPaths else KittyCatPaths).map { PathParser().parsePathString(it).toPath() }
    }
    Canvas(modifier) {
        val s = size.minDimension / 60f
        withTransform({
            scale(s, s, pivot = Offset.Zero)
            translate(if (jasmine) -2f else -5f, -2f)
        }) {
            val stroke = Stroke(width = 1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            paths.forEach { drawPath(it, color, style = stroke) }
            if (jasmine) {
                drawCircle(color, 1.1f, Offset(26f, 29f))
                drawCircle(color, 1.1f, Offset(38f, 29f))
            }
        }
    }
}

// ---------------------------------------------------------------- 邮戳（茉莉）

/** 票夹「已启用」邮戳：双圆 + 环形英文 + 中间中文 + 细线 + 罗马年份，陶红 #b26a62、斜 -13° */
@Composable
fun JasminePostmark(
    modifier: Modifier = Modifier,
    center: String = "已启用",
    ring: String = "· MAOMAO · IN THE ALBUM ",
    color: Color = Color(0xFFB26A62),
) {
    val context = LocalContext.current
    val serif = remember {
        runCatching { ResourcesCompat.getFont(context, R.font.cormorant_garamond) }.getOrNull() ?: Typeface.SERIF
    }
    Canvas(modifier.rotate(-13f)) {
        val k = size.minDimension / 90f
        val c = Offset(size.width / 2f, size.height / 2f)
        val ink = color.copy(alpha = 0.82f)
        drawCircle(ink, 42f * k, c, style = Stroke(1.6f * k))
        drawCircle(ink, 26.5f * k, c, style = Stroke(1f * k))
        drawLine(ink, Offset(c.x - 14f * k, c.y + 5.5f * k), Offset(c.x + 14f * k, c.y + 5.5f * k), 0.8f * k)
        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas
            val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                this.color = ink.toArgb()
                typeface = serif
                textSize = 9f * k
                letterSpacing = 3.4f / 9f
            }
            val arc = android.graphics.Path().apply {
                addCircle(c.x, c.y, 33f * k, android.graphics.Path.Direction.CW)
            }
            nc.drawTextOnPath(ring, arc, 0f, 0f, p)
            p.textAlign = android.graphics.Paint.Align.CENTER
            p.typeface = Typeface.DEFAULT
            p.textSize = 13.5f * k
            p.letterSpacing = 3f / 13.5f
            nc.drawText(center, c.x, c.y - 2f * k, p)
            p.typeface = serif
            p.textSize = 9.5f * k
            p.letterSpacing = 2.4f / 9.5f
            nc.drawText("MMXXVI", c.x, c.y + 16f * k, p)
        }
    }
}

// ---------------------------------------------------------------- 页顶

/**
 * 页顶头：
 * - 小猫邮票：PWA .stamp（齿孔 r5×.8、孔距 12×.8、白边 14×.8、内框 1px #dedee0、
 *   左上 No.00X / 右上英文 11×.8sp 字距 .16em、线描小猫 50×.8、标题 25×.8 600 字距 .1em、副行 13.5×.8 #a2a2a6）
 * - 丁香信笺：Virgo 纸头（白纸 r20 + 小标 12.5 粗 #6F6D79 + 衬线斜体英文 13 #AAA8B3，标题 20 粗，副行 11.5 #8E8C98）
 * - 茉莉旧信：票夹 masthead（齿孔 r6 孔距 18、内框 #e7e9ed、四角 Cormorant 9.5 №、圆脸小猫 58、
 *   Pinyon 英文大标题、中文字距 .55em #8b9099、冷色长影）
 */
@Composable
fun SkinPageHeader(
    no: String,
    english: String,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val spec = LocalCardStyle.current
    when (spec.texture) {
        CardTexture.KITTY_STAMP -> KittyStampHeader(spec, no, english, title, subtitle, modifier)
        CardTexture.LILAC_LETTER -> LilacPaperHeader(spec, no, english, title, subtitle, modifier)
        CardTexture.JASMINE_LETTER -> JasmineStampHeader(spec, no, english, title, subtitle, modifier)
    }
}

private val KittyStampShadows = listOf(
    SkinShadow(3.2.dp, 8.dp, 0.dp, Color.Black.copy(alpha = 0.10f)),
    SkinShadow(0.8.dp, 1.6.dp, 0.dp, Color.Black.copy(alpha = 0.05f)),
)

@Composable
private fun KittyStampHeader(
    spec: CardStyleSpec, no: String, english: String, title: String, subtitle: String?, modifier: Modifier,
) {
    val shape = remember { PerforatedShape(4.dp, 9.6.dp) }
    Box(
        modifier.fillMaxWidth().padding(horizontal = 5.dp)
            .shadowLayers(KittyStampShadows, shape)
            .clip(shape)
            .background(spec.container.copy(alpha = maxOf(spec.container.alpha, 0.9f)))
            .padding(11.dp)
    ) {
        Box(Modifier.fillMaxWidth().border(1.dp, if (spec.ink.red > 0.5f) Color(0xFF3A3A3E) else Color(0xFFDEDEE0))) {
            Row(Modifier.fillMaxWidth().padding(start = 11.dp, end = 11.dp, top = 8.dp)) {
                Text(no, style = kittyCorner, color = Color(0xFFA8A8AC), modifier = Modifier.weight(1f))
                Text(english.uppercase(), style = kittyCorner, color = Color(0xFFA8A8AC))
            }
            Column(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 19.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LineCat(Modifier.size(40.dp), spec.decoration)
                Spacer(Modifier.height(6.dp))
                Text(
                    title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.1.em, color = spec.ink, textAlign = TextAlign.Center,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        subtitle, fontSize = 10.8.sp, letterSpacing = 0.06.em,
                        color = Color(0xFFA2A2A6), textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

private val kittyCorner = TextStyle(
    fontSize = 8.8.sp, letterSpacing = 0.16.em, fontFamily = FontFamily.SansSerif,
)

@Composable
private fun LilacPaperHeader(
    spec: CardStyleSpec, no: String, english: String, title: String, subtitle: String?, modifier: Modifier,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 6.dp)
            .cardSurface(spec, RoundedCornerShape(20.dp))
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                english.lowercase(), fontSize = 13.sp, fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic, color = spec.inkFaint, modifier = Modifier.weight(1f),
            )
            Text(no, fontSize = 13.sp, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, color = spec.inkFaint)
        }
        Spacer(Modifier.height(10.dp))
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = spec.ink)
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(subtitle, fontSize = 11.5.sp, color = spec.inkSub, lineHeight = 17.sp)
        }
    }
}

private val JasmineStampShadows = listOf(
    SkinShadow(18.dp, 28.dp, 0.dp, Color(0x21283750)),
    SkinShadow(2.dp, 5.dp, 0.dp, Color(0x0F283750)),
)

@Composable
private fun JasmineStampHeader(
    spec: CardStyleSpec, no: String, english: String, title: String, subtitle: String?, modifier: Modifier,
) {
    val shape = remember { PerforatedShape(6.dp, 18.dp) }
    val corner = TextStyle(fontFamily = CormorantFamily, fontSize = 9.5.sp, letterSpacing = 0.12.em)
    Box(
        modifier.fillMaxWidth().padding(horizontal = 8.dp)
            .shadowLayers(JasmineStampShadows, shape)
            .clip(shape)
            .background(spec.container.copy(alpha = maxOf(spec.container.alpha, 0.9f)))
            .padding(12.dp)
    ) {
        Box(Modifier.fillMaxWidth().border(1.dp, spec.hair)) {
            Text(
                "№ " + no.removePrefix("No.").removePrefix("No"), style = corner, color = spec.inkFaint,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 9.dp, top = 7.dp),
            )
            Text(
                english.uppercase(), style = corner, color = spec.inkFaint,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 9.dp, top = 7.dp),
            )
            Column(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 26.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LineCat(Modifier.size(58.dp), Color(0xFF7D7D82), jasmine = true)
                Spacer(Modifier.height(2.dp))
                Text(
                    english.lowercase().replaceFirstChar { it.uppercase() },
                    fontFamily = spec.titleFont, fontSize = 44.sp, lineHeight = 48.sp,
                    color = spec.ink, maxLines = 1,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    title + (subtitle?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                    fontSize = 13.5.sp, letterSpacing = 0.55.em, color = spec.inkSub,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** 页顶下面那句白话说明（PWA .api-note / 票夹 .album-line 的位置） */
@Composable
fun SkinPageNote(text: String, modifier: Modifier = Modifier) {
    val spec = LocalCardStyle.current
    when (spec.texture) {
        CardTexture.KITTY_STAMP -> Text(
            text, fontSize = 10.8.sp, lineHeight = 19.sp, color = Color(0xFFA2A2A6),
            textAlign = TextAlign.Center, modifier = modifier.fillMaxWidth().padding(horizontal = 11.dp),
        )
        CardTexture.LILAC_LETTER -> Text(
            text, fontSize = 12.sp, lineHeight = 18.sp, color = spec.inkSub,
            modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
        )
        CardTexture.JASMINE_LETTER -> Text(
            text, fontSize = 11.sp, lineHeight = 19.sp, letterSpacing = 0.14.em, color = spec.inkFaint,
            textAlign = TextAlign.Center, modifier = modifier.fillMaxWidth().padding(horizontal = 6.dp),
        )
    }
}

// ---------------------------------------------------------------- 卡片

/** kc 卡：邮票 PWA .kc（圆角 22、内边 18）/ Virgo 纸（r20、18×16）/ 票夹纸（r6、22×20） */
@Composable
fun SkinCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val spec = LocalCardStyle.current
    val pad = when (spec.texture) {
        CardTexture.KITTY_STAMP -> Modifier.padding(18.dp)
        CardTexture.LILAC_LETTER -> Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 14.dp)
        CardTexture.JASMINE_LETTER -> Modifier.padding(horizontal = 22.dp, vertical = 20.dp)
    }
    Column(modifier.fillMaxWidth().cardSurface(spec).then(pad), content = content)
}

/** 卡头：图标 + 标题 + 英文小字 + 开关状态 */
@Composable
fun SkinCardHeader(icon: ImageVector?, title: String, english: String?, on: Boolean?) {
    val spec = LocalCardStyle.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            when (spec.texture) {
                CardTexture.KITTY_STAMP -> Box(
                    // .kc-ic：46×.8 白方块圆角 15×.8，影 0 2 10 rgba(0,0,0,.08)
                    Modifier.size(37.dp)
                        .shadowLayers(listOf(SkinShadow(1.6.dp, 8.dp, 0.dp, Color.Black.copy(alpha = 0.08f))), RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp)).background(spec.container.copy(alpha = 1f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(icon, null, Modifier.size(19.dp), tint = Color(0xFF3A3A3D).takeIf { spec.ink.red < 0.5f } ?: spec.ink) }
                else -> Icon(icon, null, Modifier.size(spec.iconSize), tint = spec.iconTint)
            }
            Spacer(Modifier.width(if (spec.texture == CardTexture.KITTY_STAMP) 11.dp else 12.dp))
        }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
            when (spec.texture) {
                CardTexture.KITTY_STAMP -> {
                    Text(title, fontSize = 13.6.sp, fontWeight = FontWeight.Bold, color = spec.ink)
                    if (english != null) {
                        Spacer(Modifier.width(5.dp))
                        Text(english, fontSize = 9.sp, letterSpacing = 0.04.em, color = Color(0xFFA2A2A6))
                    }
                }
                CardTexture.LILAC_LETTER -> {
                    Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = spec.ink)
                    if (english != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            english.lowercase(), fontSize = 13.sp, fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic, color = spec.inkFaint,
                        )
                    }
                }
                CardTexture.JASMINE_LETTER -> {
                    Text(title, fontSize = 13.5.sp, letterSpacing = 0.1.em, color = spec.ink)
                    if (english != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            english.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                            fontFamily = CormorantFamily, letterSpacing = 0.3.em, color = spec.inkFaint,
                        )
                    }
                }
            }
        }
        if (on != null) SkinStatePill(on)
    }
}

/** ON/OFF：邮票黑药丸、丁香深墨小药丸、茉莉开着盖邮戳/关着一枚「未贴」细边标签 */
@Composable
fun SkinStatePill(on: Boolean) {
    val spec = LocalCardStyle.current
    when (spec.texture) {
        CardTexture.KITTY_STAMP -> Box(
            Modifier.defaultMinSize(minWidth = 42.dp).clip(CircleShape)
                .background(if (on) spec.switchOn else spec.switchOff.copy(alpha = 0.8f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (on) "ON" else "OFF", fontSize = 9.6.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 0.08.em,
                color = if (on) spec.onButtonDark else Color(0xFFA2A2A6),
            )
        }
        CardTexture.LILAC_LETTER -> Box(
            Modifier.clip(CircleShape)
                .background(if (on) spec.buttonDark else spec.ink.copy(alpha = 0.05f))
                .padding(horizontal = 11.dp, vertical = 4.dp),
        ) {
            Text(
                if (on) "ON" else "OFF", fontSize = 10.sp, fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic, color = if (on) spec.onButtonDark else spec.inkSub,
            )
        }
        CardTexture.JASMINE_LETTER -> if (on) {
            JasminePostmark(Modifier.size(44.dp))
        } else Box(
            Modifier.clip(CircleShape).border(1.dp, spec.switchOffBorder, CircleShape)
                .padding(start = 12.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
        ) {
            Text("未启用", fontSize = 10.5.sp, letterSpacing = 0.2.em, color = spec.inkSub)
        }
    }
}

/** 灰色白话注释（PWA .kc-d / Virgo 次行 / 票夹 .small） */
@Composable
fun SkinNote(text: String, modifier: Modifier = Modifier) {
    val spec = LocalCardStyle.current
    when (spec.texture) {
        CardTexture.KITTY_STAMP -> Text(
            text, fontSize = 11.2.sp, lineHeight = 19.sp, color = spec.inkSub, modifier = modifier,
        )
        CardTexture.LILAC_LETTER -> Text(
            text, fontSize = 12.sp, lineHeight = 18.sp, color = spec.inkSub, modifier = modifier,
        )
        CardTexture.JASMINE_LETTER -> Text(
            text, fontSize = 11.sp, lineHeight = 18.sp, letterSpacing = 0.06.em, color = spec.inkSub,
            modifier = modifier,
        )
    }
}

/** 卡内浅底小块（PWA .kc-now/.kc-s 的 #f5f5f7、Virgo 输入底 #F4F3F8、票夹 field 细边） */
@Composable
fun SkinInset(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val spec = LocalCardStyle.current
    val shape = RoundedCornerShape(
        when (spec.texture) {
            CardTexture.KITTY_STAMP -> 13.dp
            CardTexture.LILAC_LETTER -> 14.dp
            CardTexture.JASMINE_LETTER -> 4.dp
        }
    )
    Column(
        modifier.clip(shape).background(spec.field)
            .then(if (spec.texture == CardTexture.JASMINE_LETTER) Modifier.border(1.dp, spec.hair, shape) else Modifier)
            .padding(horizontal = 13.dp, vertical = 10.dp),
        content = content,
    )
}

/** 分组小标题：邮票粗黑 / Virgo 小标+衬线斜体英文 / 票夹宽字距+Cormorant+发丝线 */
@Composable
fun SkinSectionLabel(title: String, english: String? = null, modifier: Modifier = Modifier) {
    val spec = LocalCardStyle.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title, fontSize = spec.groupLabelSize.sp,
            fontWeight = if (spec.texture == CardTexture.JASMINE_LETTER) FontWeight.Normal else FontWeight.Bold,
            letterSpacing = spec.groupLabelSpacing.em, color = spec.groupLabelColor,
        )
        if (english != null) {
            Spacer(Modifier.width(8.dp))
            when (spec.texture) {
                CardTexture.KITTY_STAMP -> Text(english, fontSize = 9.sp, color = Color(0xFFA2A2A6))
                CardTexture.LILAC_LETTER -> Text(
                    english.lowercase(), fontSize = 13.sp, fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic, color = spec.inkFaint,
                )
                CardTexture.JASMINE_LETTER -> Text(
                    english.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                    fontFamily = CormorantFamily, letterSpacing = 0.3.em, color = spec.inkFaint,
                )
            }
        }
        if (spec.texture == CardTexture.JASMINE_LETTER) {
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f).height(1.dp).background(spec.hair))
        }
    }
}
