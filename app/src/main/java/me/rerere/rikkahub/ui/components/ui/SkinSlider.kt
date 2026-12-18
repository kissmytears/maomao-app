package me.rerere.rikkahub.ui.components.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.rerere.rikkahub.ui.theme.CardTexture
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.materialSliderColors
import me.rerere.rikkahub.ui.theme.skinShadow

/**
 * 皮肤滑条：小猫邮票照 PWA input[type=range]——4dp 细轨（已划过墨色、没划过浅灰）+ 18dp 白圆钮柔影，
 * 不要 M3 表现力那种粗黑条带缺口；其他皮肤仍用各自的 Slider 配色。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkinSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
) {
    val spec = LocalCardStyle.current
    if (spec.texture != CardTexture.KITTY_STAMP) {
        Slider(value = value, onValueChange = onValueChange, modifier = modifier,
            valueRange = valueRange, steps = steps, colors = materialSliderColors())
        return
    }
    Slider(
        value = value, onValueChange = onValueChange, modifier = modifier,
        valueRange = valueRange, steps = steps, colors = materialSliderColors(),
        thumb = {
            Box(
                Modifier.size(18.dp)
                    .skinShadow(spec, CircleShape, 1f)
                    .background(androidx.compose.ui.graphics.Color.White, CircleShape)
            )
        },
        track = { state ->
            val span = (state.valueRange.endInclusive - state.valueRange.start).takeIf { it != 0f } ?: 1f
            val frac = ((state.value - state.valueRange.start) / span).coerceIn(0f, 1f)
            Canvas(Modifier.fillMaxWidth().height(4.dp)) {
                val r = CornerRadius(size.height / 2, size.height / 2)
                drawRoundRect(spec.switchOff, cornerRadius = r)
                drawRoundRect(spec.switchOn, topLeft = Offset.Zero, size = Size(size.width * frac, size.height), cornerRadius = r)
            }
        },
    )
}

/** 黑底 ON 胶囊（PWA 环境感知的开关胶囊），选中项右侧用。 */
@Composable
fun OnPill(text: String = "ON") {
    val spec = LocalCardStyle.current
    Text(
        text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = spec.container.copy(alpha = 1f),
        modifier = Modifier.background(spec.tint(spec.switchOn), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}
