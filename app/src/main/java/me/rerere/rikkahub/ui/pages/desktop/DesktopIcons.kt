package me.rerere.rikkahub.ui.pages.desktop

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 小猫屋桌面的线性图标，24×24 画布、圆头圆角描边，自己画的，不用 emoji。
 * 描边色写死黑色，[androidx.compose.material3.Icon] 的 tint 会整体换色。
 */
object DesktopIcons {
    private const val STROKE = 1.7f

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    private fun ImageVector.Builder.line(width: Float = STROKE, pathBuilder: PathBuilder.() -> Unit) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = pathBuilder,
        )
    }

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcTo(r, r, 0f, false, true, cx + r, cy)
        arcTo(r, r, 0f, false, true, cx - r, cy)
        close()
    }

    /** 坐着的小猫：线稿，邮票头上用 */
    val Cat: ImageVector by lazy {
        icon("DesktopCat") {
            line {
                moveTo(8f, 9f)
                lineTo(8.6f, 4.5f)
                lineTo(10.8f, 6.6f)
                curveTo(11.6f, 6.4f, 12.4f, 6.4f, 13.2f, 6.6f)
                lineTo(15.4f, 4.5f)
                lineTo(16f, 9f)
                curveTo(16f, 11.4f, 14.2f, 13f, 12f, 13f)
                curveTo(9.8f, 13f, 8f, 11.4f, 8f, 9f)
            }
            line {
                moveTo(9.4f, 12.4f)
                curveTo(7.6f, 14f, 7f, 16.6f, 7.4f, 19.2f)
                curveTo(7.5f, 19.7f, 7.9f, 20f, 8.4f, 20f)
                lineTo(15.6f, 20f)
                curveTo(16.1f, 20f, 16.5f, 19.7f, 16.6f, 19.2f)
                curveTo(17f, 16.6f, 16.4f, 14f, 14.6f, 12.4f)
            }
            line {
                moveTo(16.4f, 18.6f)
                curveTo(18.6f, 18.6f, 19.8f, 17.4f, 19.6f, 15.6f)
            }
            line(width = 1.3f) {
                moveTo(10.2f, 9.4f)
                lineTo(10.9f, 9.4f)
                moveTo(13.1f, 9.4f)
                lineTo(13.8f, 9.4f)
            }
        }
    }

    /** 小房子：回桌面 */
    val House: ImageVector by lazy {
        icon("DesktopHouse") {
            line {
                moveTo(3.5f, 11f)
                lineTo(12f, 4f)
                lineTo(20.5f, 11f)
            }
            line {
                moveTo(5.8f, 9.4f)
                lineTo(5.8f, 19f)
                curveTo(5.8f, 19.6f, 6.2f, 20f, 6.8f, 20f)
                lineTo(17.2f, 20f)
                curveTo(17.8f, 20f, 18.2f, 19.6f, 18.2f, 19f)
                lineTo(18.2f, 9.4f)
            }
            line {
                moveTo(10f, 20f)
                lineTo(10f, 15f)
                lineTo(14f, 15f)
                lineTo(14f, 20f)
            }
        }
    }

    /** 聊天：一个气泡，里面三个小点 */
    val Chat: ImageVector by lazy {
        icon("DesktopChat") {
            line {
                moveTo(12f, 4.5f)
                curveTo(7.3f, 4.5f, 3.5f, 7.6f, 3.5f, 11.5f)
                curveTo(3.5f, 13.5f, 4.5f, 15.3f, 6.2f, 16.6f)
                lineTo(5.6f, 20f)
                lineTo(9.1f, 18.1f)
                curveTo(10f, 18.4f, 11f, 18.5f, 12f, 18.5f)
                curveTo(16.7f, 18.5f, 20.5f, 15.4f, 20.5f, 11.5f)
                curveTo(20.5f, 7.6f, 16.7f, 4.5f, 12f, 4.5f)
                close()
            }
            line(width = 2.2f) {
                moveTo(8.5f, 11.6f)
                lineTo(8.55f, 11.6f)
                moveTo(12f, 11.6f)
                lineTo(12.05f, 11.6f)
                moveTo(15.5f, 11.6f)
                lineTo(15.55f, 11.6f)
            }
        }
    }

    /** 设置：齿轮（一圈齿 + 外圈 + 中间小圆） */
    val Gear: ImageVector by lazy {
        icon("DesktopGear") {
            line {
                circle(12f, 12f, 6.2f)
            }
            line {
                circle(12f, 12f, 2.4f)
            }
            line(width = 2.4f) {
                for (i in 0 until 8) {
                    val a = (i * PI / 4).toFloat()
                    moveTo(12f + 6.6f * cos(a), 12f + 6.6f * sin(a))
                    lineTo(12f + 8.6f * cos(a), 12f + 8.6f * sin(a))
                }
            }
        }
    }

    /** 统计：三根柱子 + 底线 */
    val Chart: ImageVector by lazy {
        icon("DesktopChart") {
            line {
                moveTo(4f, 20f)
                lineTo(20f, 20f)
            }
            line(width = 2.4f) {
                moveTo(7.5f, 16.5f)
                lineTo(7.5f, 12.5f)
                moveTo(12f, 16.5f)
                lineTo(12f, 6.5f)
                moveTo(16.5f, 16.5f)
                lineTo(16.5f, 10f)
            }
        }
    }

    /** 收藏：五角星 */
    val Star: ImageVector by lazy {
        icon("DesktopStar") {
            line {
                val cx = 12f
                val cy = 12.6f
                val outer = 8.6f
                val inner = 3.7f
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) outer else inner
                    val a = (-PI / 2 + i * PI / 5).toFloat()
                    val x = cx + r * cos(a)
                    val y = cy + r * sin(a)
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
        }
    }

    /** MCP：插头（两根插脚 + 插头身 + 线） */
    val Plug: ImageVector by lazy {
        icon("DesktopPlug") {
            line {
                moveTo(9f, 3.5f)
                lineTo(9f, 7.5f)
                moveTo(15f, 3.5f)
                lineTo(15f, 7.5f)
            }
            line {
                moveTo(6.5f, 7.5f)
                lineTo(17.5f, 7.5f)
                lineTo(17.5f, 11f)
                curveTo(17.5f, 14f, 15f, 16.5f, 12f, 16.5f)
                curveTo(9f, 16.5f, 6.5f, 14f, 6.5f, 11f)
                close()
            }
            line {
                moveTo(12f, 16.5f)
                lineTo(12f, 20.5f)
            }
        }
    }
}
