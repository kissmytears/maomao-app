package me.rerere.rikkahub.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/*
 * Virgo 页面件（规格 3.1/3.2/4.5）：灰紫基底、卡片圆角 20/16、设置图标 28dp 圆角 7。
 * 三档质感只换卡面（冰透白/梦境亚克力果冻/纸质），版式统一照 Virgo，不带自创装饰。
 */

/** 页顶头：白纸卡 r20 + 衬线斜体英文小字 + 标题 + 副行 */
@Composable
fun SkinPageHeader(
    no: String,
    english: String,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    val spec = LocalCardStyle.current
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

@Composable
fun SkinPageNote(text: String, modifier: Modifier = Modifier) {
    val spec = LocalCardStyle.current
    Text(
        text, fontSize = 12.sp, lineHeight = 18.sp, color = spec.inkSub,
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
    )
}

/** 卡片：圆角 20、内边 18×16 */
@Composable
fun SkinCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val spec = LocalCardStyle.current
    Column(
        modifier.fillMaxWidth().cardSurface(spec)
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 14.dp),
        content = content,
    )
}

/** 卡头：28dp 圆角 7 图标块 + 标题 + 英文小字 + 开关状态 */
@Composable
fun SkinCardHeader(icon: ImageVector?, title: String, english: String?, on: Boolean?) {
    val spec = LocalCardStyle.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Box(
                Modifier.size(spec.iconTileSize)
                    .clip(RoundedCornerShape(spec.iconTileCorner))
                    .background(spec.iconTile),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, Modifier.size(spec.iconSize), tint = spec.iconTint) }
            Spacer(Modifier.width(12.dp))
        }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = spec.ink)
            if (english != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    english.lowercase(), fontSize = 13.sp, fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic, color = spec.inkFaint,
                )
            }
        }
        if (on != null) SkinStatePill(on)
    }
}

@Composable
fun SkinStatePill(on: Boolean) {
    val spec = LocalCardStyle.current
    Box(
        Modifier.clip(CircleShape)
            .background(if (on) spec.buttonDark else spec.ink.copy(alpha = 0.05f))
            .padding(horizontal = 11.dp, vertical = 4.dp),
    ) {
        Text(
            if (on) "ON" else "OFF", fontSize = 10.sp, fontFamily = FontFamily.Serif,
            fontStyle = FontStyle.Italic, color = if (on) spec.onButtonDark else spec.inkSub,
        )
    }
}

@Composable
fun SkinNote(text: String, modifier: Modifier = Modifier) {
    val spec = LocalCardStyle.current
    Text(text, fontSize = 12.sp, lineHeight = 18.sp, color = spec.inkSub, modifier = modifier)
}

/** 卡内浅底小块：面 #ECEAF2 / 输入底 #F4F3F8，圆角 12 */
@Composable
fun SkinInset(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val spec = LocalCardStyle.current
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier.clip(shape).background(spec.field)
            .border(0.8.dp, spec.hair, shape)
            .padding(horizontal = 13.dp, vertical = 10.dp),
        content = content,
    )
}

/** 分组小标题：12.5 粗 #6F6D79 + 衬线斜体英文 */
@Composable
fun SkinSectionLabel(title: String, english: String? = null, modifier: Modifier = Modifier) {
    val spec = LocalCardStyle.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title, fontSize = spec.groupLabelSize.sp, fontWeight = FontWeight.Bold,
            letterSpacing = spec.groupLabelSpacing.em, color = spec.groupLabelColor,
        )
        if (english != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                english.lowercase(), fontSize = 13.sp, fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic, color = spec.inkFaint,
            )
        }
    }
}
