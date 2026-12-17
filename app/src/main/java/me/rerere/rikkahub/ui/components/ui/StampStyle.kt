package me.rerere.rikkahub.ui.components.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.rerere.rikkahub.ui.pages.desktop.DesktopIcons
import me.rerere.rikkahub.ui.theme.LocalWhiteTheme
import me.rerere.rikkahub.ui.theme.WhiteTokens
import me.rerere.rikkahub.ui.theme.CardMaterial
import me.rerere.rikkahub.ui.theme.LocalCardMaterial
import me.rerere.rikkahub.ui.theme.LocalDarkMode
import me.rerere.rikkahub.ui.theme.LocalStampHeader
import me.rerere.rikkahub.ui.theme.LocalStampTokens
import me.rerere.rikkahub.ui.theme.PaperFonts
import me.rerere.rikkahub.ui.theme.PaperTokens

/**
 * 小猫屋「小猫邮票」样式的公共小件：浅灰说明、浅灰预览胶囊、黑色 ON 胶囊、邮票头。
 * 说明和预览在任何主题下都能用（颜色跟主题走）；邮票头只在「白色」主题下出现。
 */

/** 浅灰色的白话说明，写清楚这一项替我做什么（用「他」的口吻） */
@Composable
fun SettingsNote(
    text: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = textAlign,
    )
}

/** 浅灰圆角胶囊：实时预览他会收到什么，比如「现在是 2026年12月17日 周四 晚上 22:46」 */
@Composable
fun PreviewPill(
    text: String,
    modifier: Modifier = Modifier,
) {
    val white = LocalWhiteTheme.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = if (white) LocalStampTokens.current.pill else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = if (white) LocalStampTokens.current.ink.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 黑底白字的 ON / OFF 小胶囊（关时浅灰底灰字） */
@Composable
fun StatusPill(
    on: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(
                color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = CircleShape,
            )
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Text(
            text = if (on) "ON" else "OFF",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
            color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 各页的邮票编号和英文小标，集中在这里，保证编号前后一致。
 */
enum class StampPage(val no: Int, val label: String) {
    SETTINGS(1, "SETTINGS"),
    THEME(2, "THEME"),
    LOOK(3, "LOOK"),
    DISPLAY(4, "TOUCH"),
    TOOLS(5, "TOOLS"),
    FONT(6, "FONT"),
}

/**
 * 小猫邮票头：白色邮票（四周锯齿齿孔）+ 细内框，左上 No.00X，右上英文小标，中间线稿小猫，粗体标题，灰色小字。
 * 只在「白色」主题下显示，其他主题什么都不画。高约 130dp。
 */
@Composable
fun StampHeader(
    page: StampPage,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector = DesktopIcons.Cat,
) {
    if (!LocalStampHeader.current) return
    // 纸质（浅色）用票夹小样的纸色和墨色、冷色长阴影和艺术体；其余跟着当前配色
    val paper = LocalCardMaterial.current == CardMaterial.PAPER && !LocalDarkMode.current
    val ink = if (paper) PaperTokens.Ink else MaterialTheme.colorScheme.onSurface
    val note = if (paper) PaperTokens.Ink2 else MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = if (paper) PaperTokens.Hairline2 else MaterialTheme.colorScheme.outlineVariant
    val shadowSpot = if (paper) PaperTokens.BigShadowSpot else WhiteTokens.ShadowSpot
    val shadowAmbient = if (paper) PaperTokens.ShadowAmbient else WhiteTokens.ShadowAmbient
    val labelFont = if (paper) PaperFonts.Script else null
    val pageColor = MaterialTheme.colorScheme.background
    val stampColor = if (paper) PaperTokens.Paper else MaterialTheme.colorScheme.surface
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .shadow(
                elevation = if (paper) PaperTokens.BigShadowElevation else 6.dp,
                shape = RectangleShape,
                clip = false,
                ambientColor = shadowAmbient,
                spotColor = shadowSpot,
            )
            .background(stampColor)
            // 齿孔：沿四边挖一排小半圆，颜色和页面底色一样
            .stampPerforation(pageColor)
            .padding(10.dp)
            .border(0.8.dp, hairline)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No.%03d".format(page.no),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (paper) 14.sp else 10.sp,
                        letterSpacing = if (paper) 0.5.sp else 1.5.sp,
                        fontFamily = labelFont,
                    ),
                    color = note,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = page.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (paper) 14.sp else 10.sp,
                        letterSpacing = if (paper) 0.5.sp else 2.sp,
                        fontFamily = labelFont,
                    ),
                    color = if (paper) PaperTokens.Seal else note,
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ink.copy(alpha = 0.8f),
                modifier = Modifier.size(30.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                ),
                color = ink,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = note,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** 在内容上层沿四边画一排页面底色的小圆，看起来像邮票的齿孔 */
private fun Modifier.stampPerforation(holeColor: Color): Modifier =
    this.then(
        Modifier.drawWithContent {
            drawContent()
            val r = 3.dp.toPx()
            val step = 9.dp.toPx()
            var x = step / 2
            while (x < size.width) {
                drawCircle(holeColor, r, Offset(x, 0f))
                drawCircle(holeColor, r, Offset(x, size.height))
                x += step
            }
            var y = step / 2
            while (y < size.height) {
                drawCircle(holeColor, r, Offset(0f, y))
                drawCircle(holeColor, r, Offset(size.width, y))
                y += step
            }
        }
    )

/** 列表页用：只在「白色」主题下加一条邮票头（其他主题不占位，原来的间距不变） */
fun androidx.compose.foundation.lazy.LazyListScope.stampHeaderItem(
    white: Boolean,
    page: StampPage,
    title: String,
    subtitle: String? = null,
) {
    if (!white) return
    item(key = "stamp_header", contentType = "stamp_header") {
        StampHeader(page = page, title = title, subtitle = subtitle)
    }
}

/** 预览胶囊用：「现在是 2026年12月17日 周四 晚上 22:46」，每分钟刷新一次 */
@Composable
fun rememberTimePreviewText(): String {
    var now by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(java.time.LocalDateTime.now()) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(30_000)
            now = java.time.LocalDateTime.now()
        }
    }
    val week = arrayOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")[now.dayOfWeek.value - 1]
    val period = when (now.hour) {
        in 0..4 -> "凌晨"
        in 5..7 -> "早上"
        in 8..10 -> "上午"
        in 11..12 -> "中午"
        in 13..17 -> "下午"
        in 18..22 -> "晚上"
        else -> "深夜"
    }
    return "现在是 %d年%d月%d日 %s %s %02d:%02d".format(
        now.year, now.monthValue, now.dayOfMonth, week, period, now.hour, now.minute,
    )
}
