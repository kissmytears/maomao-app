package me.rerere.rikkahub.ui.components.ai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Add01
import me.rerere.hugeicons.stroke.ArrowUp02
import me.rerere.hugeicons.stroke.Attachment01
import me.rerere.hugeicons.stroke.MoreVertical
import me.rerere.hugeicons.stroke.PencilEdit01

/** 顶栏/输入框可选图标（宝宝定）：参考图那排 + 铅笔/心跳/三个点/附件扣，结合家里自己画。 */
object ChatChromeIcon {
    val options = listOf(
        "clip" to "纸夹子", "bow" to "蝴蝶结", "cloud" to "云朵", "rain" to "雨滴",
        "leaf" to "叶子", "sun" to "太阳", "pencil" to "铅笔", "heartbeat" to "心跳",
        "dots" to "三个点", "attachment" to "附件扣", "plus" to "加号", "smile" to "笑脸",
    )
    val sendOptions = listOf(
        "arrow" to "箭头", "wave" to "声波", "plane" to "飞机", "cloud" to "云朵", "paw" to "猫爪",
    )
}

@Composable
fun ChatChromeIconView(id: String, modifier: Modifier = Modifier, size: Dp = 20.dp, tint: Color = LocalContentColor.current) {
    when (id) {
        "pencil" -> Icon(HugeIcons.PencilEdit01, null, modifier.size(size), tint = tint)
        "dots" -> Icon(HugeIcons.MoreVertical, null, modifier.size(size), tint = tint)
        "attachment" -> Icon(HugeIcons.Attachment01, null, modifier.size(size), tint = tint)
        "plus" -> Icon(HugeIcons.Add01, null, modifier.size(size), tint = tint)
        "arrow" -> Icon(HugeIcons.ArrowUp02, null, modifier.size(size), tint = tint)
        else -> Canvas(modifier.size(size)) {
            val w = this.size.width; val h = this.size.height
            val stroke = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
            fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
                drawLine(tint, Offset(w * x1, h * y1), Offset(w * x2, h * y2), stroke.width, StrokeCap.Round)
            when (id) {
                "clip" -> {
                    val p = Path().apply {
                        moveTo(w * .68f, h * .18f); lineTo(w * .34f, h * .52f)
                        cubicTo(w * .18f, h * .68f, w * .34f, h * .88f, w * .52f, h * .72f)
                        lineTo(w * .78f, h * .46f)
                        cubicTo(w * .9f, h * .34f, w * .74f, h * .2f, w * .62f, h * .32f)
                        lineTo(w * .4f, h * .56f)
                    }
                    drawPath(p, tint, style = stroke)
                }
                "bow" -> {
                    drawPath(Path().apply {
                        moveTo(w * .5f, h * .5f); cubicTo(w * .2f, h * .15f, w * .08f, h * .3f, w * .14f, h * .5f)
                        cubicTo(w * .08f, h * .7f, w * .2f, h * .85f, w * .5f, h * .5f); close()
                    }, tint, style = stroke)
                    drawPath(Path().apply {
                        moveTo(w * .5f, h * .5f); cubicTo(w * .8f, h * .15f, w * .92f, h * .3f, w * .86f, h * .5f)
                        cubicTo(w * .92f, h * .7f, w * .8f, h * .85f, w * .5f, h * .5f); close()
                    }, tint, style = stroke)
                    drawCircle(tint, w * .07f, Offset(w * .5f, h * .5f))
                    line(.42f, .58f, .34f, .84f); line(.58f, .58f, .66f, .84f)
                }
                "cloud" -> {
                    drawArc(tint, 180f, 180f, false, Offset(w * .12f, h * .34f), Size(w * .42f, h * .42f), style = stroke)
                    drawArc(tint, 180f, 180f, false, Offset(w * .4f, h * .2f), Size(w * .46f, h * .5f), style = stroke)
                    line(.14f, .72f, .84f, .72f)
                }
                "rain" -> {
                    drawArc(tint, 180f, 180f, false, Offset(w * .14f, h * .12f), Size(w * .4f, h * .4f), style = stroke)
                    drawArc(tint, 180f, 180f, false, Offset(w * .42f, h * .02f), Size(w * .44f, h * .46f), style = stroke)
                    line(.16f, .5f, .84f, .5f)
                    listOf(.3f, .5f, .7f).forEach { x -> line(x, .64f, x - .06f, .84f) }
                }
                "leaf" -> {
                    drawPath(Path().apply {
                        moveTo(w * .82f, h * .16f)
                        cubicTo(w * .4f, h * .14f, w * .16f, h * .4f, w * .2f, h * .82f)
                        cubicTo(w * .62f, h * .86f, w * .86f, h * .58f, w * .82f, h * .16f); close()
                    }, tint, style = stroke)
                    line(.24f, .8f, .78f, .22f)
                }
                "sun" -> {
                    drawCircle(tint, w * .2f, Offset(w * .5f, h * .5f), style = stroke)
                    for (i in 0 until 8) {
                        val a = i * Math.PI / 4
                        line(
                            .5f + (Math.cos(a) * .32).toFloat(), .5f + (Math.sin(a) * .32).toFloat(),
                            .5f + (Math.cos(a) * .44).toFloat(), .5f + (Math.sin(a) * .44).toFloat(),
                        )
                    }
                }
                "heartbeat" -> {
                    val p = Path().apply {
                        moveTo(w * .04f, h * .55f); lineTo(w * .3f, h * .55f); lineTo(w * .42f, h * .3f)
                        lineTo(w * .54f, h * .78f); lineTo(w * .64f, h * .55f); lineTo(w * .96f, h * .55f)
                    }
                    drawPath(p, tint, style = Stroke(width = w * .09f, cap = StrokeCap.Round))
                }
                "smile" -> {
                    drawCircle(tint, w * .4f, Offset(w * .5f, h * .5f), style = stroke)
                    drawCircle(tint, w * .045f, Offset(w * .36f, h * .42f))
                    drawCircle(tint, w * .045f, Offset(w * .64f, h * .42f))
                    drawArc(tint, 20f, 140f, false, Offset(w * .28f, h * .3f), Size(w * .44f, h * .44f), style = stroke)
                }
                "wave" -> {
                    listOf(.18f, .36f, .54f, .72f, .88f).zip(listOf(.28f, .52f, .78f, .52f, .28f))
                        .forEach { (x, len) -> line(x, .5f - len / 2, x, .5f + len / 2) }
                }
                "plane" -> {
                    drawPath(Path().apply {
                        moveTo(w * .88f, h * .14f); lineTo(w * .14f, h * .46f); lineTo(w * .42f, h * .58f)
                        lineTo(w * .5f, h * .86f); lineTo(w * .64f, h * .62f); close()
                    }, tint, style = stroke)
                    line(.42f, .58f, .88f, .14f)
                }
                "paw" -> {
                    drawOval(tint, Offset(w * .28f, h * .48f), Size(w * .44f, h * .36f))
                    listOf(.16f to .34f, .38f to .18f, .62f to .18f, .82f to .34f).forEach { (x, y) ->
                        drawOval(tint, Offset(w * (x - .08f), h * (y - .1f)), Size(w * .16f, h * .22f))
                    }
                }
                else -> drawCircle(tint, w * .12f, Offset(w * .5f, h * .5f))
            }
        }
    }
}
