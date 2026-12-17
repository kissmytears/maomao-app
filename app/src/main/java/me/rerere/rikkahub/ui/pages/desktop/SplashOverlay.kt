package me.rerere.rikkahub.ui.pages.desktop

import me.rerere.rikkahub.ui.theme.materialSwitchColors

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * 开屏骨架：照她旋转木马参考的语气——深蓝夜空、花体字逐字带星尘、
 * TOUCH TO AWAKEN，点一下灯亮转粉蓝晨光、字变 There was you，再进桌面。
 * 不搬原素材，星尘和字都是代码画的；可开关（设置 splashEnabled）。
 */
@Composable
fun SplashOverlay(enabled: Boolean, onToggleEnabled: (Boolean) -> Unit, onEnter: () -> Unit) {
    var awakened by remember { mutableStateOf(false) }
    var shown by remember { mutableIntStateOf(0) }
    val title = if (awakened) "There was you" else "Once upon a dream"
    LaunchedEffect(awakened) {
        shown = 0
        while (shown < title.length) {
            delay(70)
            shown++
        }
    }
    val dawn by animateFloatAsState(if (awakened) 1f else 0f, tween(900), label = "dawn")
    val stars = remember {
        val rnd = Random(20261218)
        List(90) { Triple(rnd.nextFloat(), rnd.nextFloat(), rnd.nextFloat()) }
    }
    Box(
        Modifier.fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0B1026).copy(alpha = 1f - dawn * 0.0f),
                        if (awakened) Color(0xFFF6D9E8) else Color(0xFF1B2450),
                        if (awakened) Color(0xFFD9E8F6) else Color(0xFF0B1026),
                    )
                )
            )
            .clickable {
                if (!awakened) awakened = true else onEnter()
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            stars.forEach { (x, y, s) ->
                drawCircle(
                    color = Color.White.copy(alpha = (0.25f + s * 0.7f) * (1f - dawn * 0.6f)),
                    radius = 1f + s * 2.2f,
                    center = Offset(x * size.width, y * size.height * 0.85f),
                )
            }
            // 木马灯的光晕（骨架占位，不搬素材）
            drawCircle(
                color = Color(0xFFFFD9E8).copy(alpha = 0.10f + dawn * 0.25f),
                radius = size.minDimension * (0.22f + dawn * 0.10f),
                center = Offset(size.width / 2f, size.height * 0.42f),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                title.take(shown),
                fontSize = 34.sp,
                fontFamily = me.rerere.rikkahub.ui.theme.pinyonFontFamily(androidx.compose.ui.platform.LocalContext.current),
                fontStyle = FontStyle.Italic,
                color = if (awakened) Color(0xFF5A4A6A) else Color(0xFFF3E9F7),
            )
            Spacer(Modifier.height(18.dp))
            Text(
                if (awakened) "点一下，进小屋" else "TOUCH TO AWAKEN",
                fontSize = 11.sp, letterSpacing = 3.sp,
                color = if (awakened) Color(0xFF8A7A9A) else Color(0xFFB9C4E8),
            )
            Spacer(Modifier.height(42.dp))
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                Text("下次还看开屏", fontSize = 11.sp,
                    color = if (awakened) Color(0xFF8A7A9A) else Color(0xFF8E9AC4))
                Switch(colors = materialSwitchColors(), checked = enabled, onCheckedChange = onToggleEnabled)
            }
        }
    }
}
