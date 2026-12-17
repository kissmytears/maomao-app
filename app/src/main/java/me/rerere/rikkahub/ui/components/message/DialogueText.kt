package me.rerere.rikkahub.ui.components.message

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import me.rerere.rikkahub.data.datastore.DisplaySetting

/**
 * 对白样式自绘渲染（照 rikka-build 的样子重写，不搬它的代码）：
 * 引号内文字单独上色、行级底色、实线/虚线/点线下划线各自颜色可同时开、
 * 行首竖线（粗细/高度比例/左右位置）、外层「」『』（上色/缩放/系统字体/空隙）。
 * 只改显示，原文与复制内容不变。默认全关时与普通 Text 一致。
 *
 * Markdown 正文走 MarkdownBlock 的 quotedText（颜色/底色/下划线），
 * 剧本模式与设置预览走这里，三线虚实与竖线在这里真画。
 */

data class QuoteRange(val start: Int, val endExclusive: Int)

/** 找成对引号区间：“…” / 「…」 / 『…』 / "..."（同段内配对，不跨段）。 */
fun findQuoteRanges(text: String): List<QuoteRange> {
    val ranges = mutableListOf<QuoteRange>()
    var i = 0
    while (i < text.length) {
        val close = when (text[i]) {
            '“' -> '”'
            '「' -> '」'
            '『' -> '』'
            '"' -> '"'
            else -> null
        }
        if (close != null) {
            val end = text.indexOf(close, i + 1)
            if (end > i + 1) {
                ranges += QuoteRange(i, end + 1)
                i = end + 1
                continue
            }
        }
        i++
    }
    return ranges
}

/** 外层符号：给每段对白外面套「」或『』，只动显示字符串。 */
fun applyOuterDecor(text: String, ds: DisplaySetting): String {
    if (ds.quoteOuterDecor == "none") return text
    val (open, close) = if (ds.quoteOuterDecor == "double") "『" to "』" else "「" to "」"
    val space = "\u2009".repeat(ds.quoteOuterSpace.coerceIn(0, 3))
    val ranges = findQuoteRanges(text)
    if (ranges.isEmpty()) return text
    val sb = StringBuilder()
    var last = 0
    for (r in ranges) {
        sb.append(text, last, r.start)
        sb.append(open).append(space)
        sb.append(text, r.start, r.endExclusive)
        sb.append(space).append(close)
        last = r.endExclusive
    }
    sb.append(text, last, text.length)
    return sb.toString()
}

private fun argbColor(argb: Long, fallback: Color): Color =
    if (argb != 0L) Color(argb.toInt()) else fallback

@Composable
fun DialogueText(
    text: String,
    ds: DisplaySetting,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    actionItalic: Boolean = false,
    mutedColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val bodyColor = LocalContentColor.current
    val quoteColor = argbColor(ds.quoteColorArgb, bodyColor)
    val display = remember(text, ds.quoteOuterDecor, ds.quoteOuterSpace) {
        applyOuterDecor(text, ds)
    }
    val ranges = remember(display) { findQuoteRanges(display) }
    // 外层符号的位置（套在对白外侧的那两个字符）
    val outerRanges = remember(display, ds.quoteOuterDecor) {
        if (ds.quoteOuterDecor == "none") emptyList()
        else ranges.flatMap { r ->
            val space = ds.quoteOuterSpace.coerceIn(0, 3)
            listOf(
                QuoteRange(r.start - 1 - space, r.start - space),
                QuoteRange(r.endExclusive + space, r.endExclusive + space + 1),
            ).filter { it.start >= 0 && it.endExclusive <= display.length }
        }
    }

    val annotated: AnnotatedString = remember(display, ds, quoteColor, bodyColor, mutedColor) {
        buildAnnotatedString {
            var i = 0
            fun appendPlain(from: Int, to: Int) {
                if (to <= from) return
                if (!actionItalic) {
                    append(display.substring(from, to))
                    return
                }
                var j = from
                while (j < to) {
                    if (display[j] == '*') {
                        val end = display.indexOf('*', j + 1)
                        if (end in (j + 2) until to) {
                            withStyle(
                                SpanStyle(
                                    color = mutedColor,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 0.88.em,
                                )
                            ) { append(display.substring(j + 1, end)) }
                            j = end + 1
                            continue
                        }
                    }
                    append(display[j]); j++
                }
            }
            for (r in ranges) {
                appendPlain(i, r.start)
                if (ds.enableQuoteHighlight) {
                    withStyle(SpanStyle(color = quoteColor, fontWeight = FontWeight.Medium)) {
                        append(display.substring(r.start, r.endExclusive))
                    }
                } else {
                    append(display.substring(r.start, r.endExclusive))
                }
                i = r.endExclusive
            }
            appendPlain(i, display.length)
            // 外层符号单独上色/缩放/系统字体
            for (o in outerRanges) {
                addStyle(
                    SpanStyle(
                        color = if (ds.quoteOuterFollowColor && ds.enableQuoteHighlight) quoteColor else bodyColor,
                        fontSize = if (ds.quoteOuterScale != 1f) ds.quoteOuterScale.em else 1.em,
                        fontFamily = if (ds.quoteOuterSystemFont) FontFamily.Default else null,
                    ),
                    o.start, o.endExclusive,
                )
            }
        }
    }

    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val bgColor = argbColor(ds.quoteBgColorArgb, quoteColor)
        .copy(alpha = ds.quoteBgAlpha.coerceIn(0f, 1f))
    val solidColor = argbColor(ds.quoteUnderlineSolidColorArgb, quoteColor)
    val dashedColor = argbColor(ds.quoteUnderlineDashedColorArgb, quoteColor)
    val dottedColor = argbColor(ds.quoteUnderlineDottedColorArgb, quoteColor)
    val barColor = argbColor(ds.quoteBarColorArgb, quoteColor)
    val needDraw = ranges.isNotEmpty() && ds.enableQuoteHighlight && (
        ds.quoteBgEnabled || ds.quoteUnderlineSolid || ds.quoteUnderlineDashed ||
            ds.quoteUnderlineDotted || ds.quoteBarEnabled
        )

    Box(modifier = modifier) {
        if (needDraw) {
            val result = layout
            if (result != null) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val inset = ds.quoteUnderlineInsetDp.dp.toPx()
                    val offsetY = ds.quoteUnderlineOffsetDp.dp.toPx()
                    val densityScale = ds.quoteDashDensity.coerceIn(0.2f, 3f)
                    for (r in ranges) {
                        val startLine = result.getLineForOffset(r.start)
                        val endLine = result.getLineForOffset((r.endExclusive - 1).coerceAtLeast(r.start))
                        for (line in startLine..endLine) {
                            val lineStart = result.getLineStart(line)
                            val lineEnd = result.getLineEnd(line, visibleEnd = true)
                            val from = maxOf(r.start, lineStart)
                            val to = minOf(r.endExclusive, lineEnd)
                            if (to <= from) continue
                            val left = result.getHorizontalPosition(from, usePrimaryDirection = true)
                            val right = result.getHorizontalPosition(to, usePrimaryDirection = true)
                            val top = result.getLineTop(line)
                            val bottom = result.getLineBottom(line)
                            val baseline = result.getLineBaseline(line)
                            if (ds.quoteBgEnabled) {
                                val gap = ds.quoteBgGapDp.dp.toPx() / 2f
                                drawRoundRect(
                                    color = bgColor,
                                    topLeft = Offset(left, top + gap),
                                    size = Size(right - left, (bottom - top - gap * 2).coerceAtLeast(0f)),
                                    cornerRadius = CornerRadius(ds.quoteBgCornerDp.dp.toPx()),
                                )
                            }
                            val y = baseline + offsetY
                            val x1 = left + inset
                            val x2 = (right - inset).coerceAtLeast(x1)
                            if (ds.quoteUnderlineSolid) {
                                drawLine(solidColor, Offset(x1, y), Offset(x2, y), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
                            }
                            if (ds.quoteUnderlineDashed) {
                                drawLine(
                                    dashedColor, Offset(x1, y + 2.dp.toPx()), Offset(x2, y + 2.dp.toPx()),
                                    strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(
                                        floatArrayOf(6.dp.toPx() * densityScale, 4.dp.toPx() / densityScale)
                                    ),
                                )
                            }
                            if (ds.quoteUnderlineDotted) {
                                drawLine(
                                    dottedColor, Offset(x1, y + 4.dp.toPx()), Offset(x2, y + 4.dp.toPx()),
                                    strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(
                                        floatArrayOf(0.1f, 5.dp.toPx() / densityScale)
                                    ),
                                )
                            }
                        }
                        if (ds.quoteBarEnabled) {
                            val line = result.getLineForOffset(r.start)
                            val top = result.getLineTop(line)
                            val bottom = result.getLineBottom(line)
                            val height = (bottom - top) * ds.quoteBarHeightScale.coerceIn(0.3f, 1.2f)
                            val centerY = (top + bottom) / 2f
                            val x = result.getHorizontalPosition(r.start, usePrimaryDirection = true) +
                                ds.quoteBarOffsetDp.dp.toPx()
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(x, centerY - height / 2f),
                                size = Size(ds.quoteBarWidthDp.dp.toPx(), height),
                                cornerRadius = CornerRadius(1.dp.toPx()),
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = annotated,
            style = style,
            onTextLayout = { layout = it },
        )
    }
}
