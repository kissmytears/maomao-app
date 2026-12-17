package me.rerere.rikkahub.ui.components.ai

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 漂浮特效（fanfan 那种漂浮物，结合家里重写）：雪花/星尘/花瓣/猫爪/爱心可叠加，
 * 密度与速度各 1-5。纯 Canvas 覆盖层，不挡触摸（Canvas 本身不消费点击）。
 */
object FloatingEffect {
    // 照家里漂浮物那十种的语汇收的：下雪/下雨/爱心/树叶/蝴蝶/星屑/萤火/泡泡/猫爪（不飘=全关）
    val options = listOf(
        "snow" to "下雪", "rain" to "下雨", "heart" to "爱心", "leaf" to "树叶",
        "butterfly" to "蝴蝶", "stardust" to "星屑", "firefly" to "萤火",
        "bubble" to "泡泡", "paw" to "猫爪",
    )
    fun parse(raw: String): Set<String> = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}

private data class Particle(val kind: String, val x: Float, val phase: Float, val scale: Float, val sway: Float)

@Composable
fun FloatingEffectsOverlay(effects: Set<String>, density: Int, speed: Int, modifier: Modifier = Modifier) {
    if (effects.isEmpty()) return
    val count = density.coerceIn(1, 5) * 10
    val particles = remember(effects, count) {
        val rnd = Random(effects.hashCode() * 31 + count)
        val kinds = effects.toList()
        List(count) { i ->
            Particle(kinds[i % kinds.size], rnd.nextFloat(), rnd.nextFloat(), 0.6f + rnd.nextFloat() * 0.9f, 0.5f + rnd.nextFloat())
        }
    }
    val duration = (26000 / speed.coerceIn(1, 5)).coerceAtLeast(4000)
    val transition = rememberInfiniteTransition(label = "floating")
    val progress by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(duration, easing = LinearEasing), RepeatMode.Restart),
        label = "floatingProgress",
    )
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Canvas(modifier.fillMaxSize()) {
        particles.forEach { p ->
            val t = (progress + p.phase) % 1f
            val falls = p.kind in setOf("snow", "rain", "leaf", "paw", "heart")
            val y = if (falls) (-0.05f + t * 1.15f) * size.height else (1.05f - t * 1.15f) * size.height
            val x = p.x * size.width + sin((t * 2 * PI * p.sway).toFloat()) * 18f
            val alpha = (sin(t * PI).toFloat()).coerceIn(0f, 1f) * 0.55f
            val color = (if (p.kind == "snow" || p.kind == "stardust") secondary else primary).copy(alpha = alpha)
            val r = 7f * p.scale
            rotate(degrees = t * 160f * p.sway, pivot = Offset(x, y)) {
                when (p.kind) {
                    "snow" -> for (i in 0 until 6) {
                        val a = i * PI / 3
                        drawLine(color, Offset(x, y), Offset(x + (cos(a) * r).toFloat(), y + (sin(a) * r).toFloat()), 1.6f)
                    }
                    "stardust" -> {
                        val path = Path().apply {
                            moveTo(x, y - r); lineTo(x + r * .22f, y - r * .22f); lineTo(x + r, y)
                            lineTo(x + r * .22f, y + r * .22f); lineTo(x, y + r); lineTo(x - r * .22f, y + r * .22f)
                            lineTo(x - r, y); lineTo(x - r * .22f, y - r * .22f); close()
                        }
                        drawPath(path, color)
                    }
                    "leaf" -> drawOval(color, Offset(x - r * .45f, y - r), Size(r * .9f, r * 2f))
                    "rain" -> drawLine(color, Offset(x, y - r), Offset(x - r * .35f, y + r), 1.8f)
                    "bubble" -> drawCircle(color, r * .8f, Offset(x, y), style = Stroke(1.5f))
                    "firefly" -> {
                        drawCircle(color.copy(alpha = alpha * .35f), r * 1.5f, Offset(x, y))
                        drawCircle(color, r * .35f, Offset(x, y))
                    }
                    "butterfly" -> {
                        drawOval(color, Offset(x - r * 1.1f, y - r * .7f), Size(r * 1.05f, r * 1.4f))
                        drawOval(color, Offset(x + r * .05f, y - r * .7f), Size(r * 1.05f, r * 1.4f))
                        drawLine(color, Offset(x, y - r * .6f), Offset(x, y + r * .8f), 1.8f)
                    }
                    "paw" -> {
                        drawOval(color, Offset(x - r * .55f, y - r * .1f), Size(r * 1.1f, r * .9f))
                        listOf(-.75f, -.25f, .25f, .75f).forEach { dx ->
                            drawOval(color, Offset(x + dx * r - r * .22f, y - r * .95f), Size(r * .44f, r * .6f))
                        }
                    }
                    "heart" -> {
                        val path = Path().apply {
                            moveTo(x, y + r * .85f)
                            cubicTo(x - r * 1.4f, y, x - r * .7f, y - r * 1.1f, x, y - r * .35f)
                            cubicTo(x + r * .7f, y - r * 1.1f, x + r * 1.4f, y, x, y + r * .85f)
                            close()
                        }
                        drawPath(path, color)
                    }
                    else -> drawCircle(color, r * .4f, Offset(x, y), style = Stroke(1.4f))
                }
            }
        }
    }
}
