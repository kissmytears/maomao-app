package me.rerere.rikkahub.ui.components.message

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.ArrowRight01
import me.rerere.hugeicons.stroke.Idea01
import me.rerere.hugeicons.stroke.Moon02
import me.rerere.hugeicons.stroke.Sparkles
import me.rerere.rikkahub.ui.modifier.shimmer
import me.rerere.rikkahub.ui.theme.materialBorder

/**
 * 他想的时候长什么样（宝宝定的六个图标 + 三种模式）。
 *
 * 图标 id 存 DisplaySetting.thinkingIconStyle，模式 id 存 thinkingDisplayMode。
 * 设置页预览和真聊天共用这一份画法，预览什么样聊天里就是什么样。
 * 全部原生 Compose 画，不引新图标包，免得原生 app 出 bug：
 * 心跳是 Canvas 画的脉搏线，星星/月亮/折叠/灯泡用仓库已有的 HugeIcons，
 * 竖线就是一根圆头竖条（无图标，贴在标题左边）。
 */
object ThinkingIconStyle {
    const val HEARTBEAT = "heartbeat" // 小猫屋的心跳
    const val STAR = "star"           // 星星，药丸做成 Cleos 那种效果
    const val MOON = "moon"           // 月亮
    const val CHEVRON = "chevron"     // > 折叠图标，展开时转朝下
    const val BAR = "bar"             // 竖线，无图标贴左侧
    const val BULB = "bulb"           // 灯泡（原来的样子）

    val entries = listOf(
        HEARTBEAT to "心跳",
        STAR to "星星",
        MOON to "月亮",
        CHEVRON to "折叠",
        BAR to "竖线",
        BULB to "灯泡",
    )

    fun normalize(id: String): String =
        if (entries.any { it.first == id }) id else BULB
}

object ThinkingDisplayMode {
    const val PILL = "pill"   // 小药丸：一颗胶囊，点开看他想的
    const val CARD = "card"   // 卡片：整组步骤装进卡片时间线
    const val PLAIN = "plain" // 平铺：没有容器，图标加文字直接在消息流里

    val entries = listOf(
        PILL to "小药丸",
        CARD to "卡片",
        PLAIN to "平铺",
    )

    fun normalize(id: String): String =
        if (entries.any { it.first == id }) id else CARD
}

/** 居中提示两种样子：胶囊有底，没有底就是一行干净小字（不要斜体）。 */
object CenteredHintStyle {
    const val CAPSULE = "capsule"
    const val PLAIN = "plain"

    val entries = listOf(
        CAPSULE to "胶囊",
        PLAIN to "没有底",
    )

    fun normalize(id: String): String =
        if (entries.any { it.first == id }) id else CAPSULE
}

/**
 * 思考链图标本体。loading 时心跳会跳、星星会呼吸，其余安安静静；
 * chevron 随 expanded 旋转，bar 不管状态都是一根竖线。
 */
@Composable
fun ThinkingChainIcon(
    styleId: String,
    loading: Boolean,
    expanded: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        when (ThinkingIconStyle.normalize(styleId)) {
            ThinkingIconStyle.HEARTBEAT -> HeartbeatIcon(loading = loading, tint = tint, size = size)
            ThinkingIconStyle.STAR -> {
                val alpha = if (loading) {
                    val transition = rememberInfiniteTransition(label = "thinking-star")
                    val value by transition.animateFloat(
                        initialValue = 0.45f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(700, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse,
                        ),
                        label = "thinking-star-alpha",
                    )
                    value
                } else {
                    1f
                }
                Icon(
                    imageVector = HugeIcons.Sparkles,
                    contentDescription = null,
                    modifier = Modifier.size(size),
                    tint = tint.copy(alpha = alpha),
                )
            }
            ThinkingIconStyle.MOON -> Icon(
                imageVector = HugeIcons.Moon02,
                contentDescription = null,
                modifier = Modifier.size(size),
                tint = tint,
            )
            ThinkingIconStyle.CHEVRON -> {
                val rotation by animateFloatAsState(
                    targetValue = if (expanded) 90f else 0f,
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    label = "thinking-chevron",
                )
                Icon(
                    imageVector = HugeIcons.ArrowRight01,
                    contentDescription = null,
                    modifier = Modifier.size(size).rotate(rotation),
                    tint = tint,
                )
            }
            ThinkingIconStyle.BAR -> Box(
                modifier = Modifier
                    .size(width = 2.5.dp, height = size)
                    .clip(RoundedCornerShape(2.dp))
                    .background(tint),
            )
            else -> Icon(
                imageVector = HugeIcons.Idea01,
                contentDescription = null,
                modifier = Modifier.size(size),
                tint = tint,
            )
        }
    }
}

/** 小猫屋的心跳：一条脉搏线，想的时候轻轻跳，想完停住。 */
@Composable
private fun HeartbeatIcon(loading: Boolean, tint: Color, size: Dp) {
    val beat = if (loading) {
        val transition = rememberInfiniteTransition(label = "thinking-heartbeat")
        val value by transition.animateFloat(
            initialValue = 0.82f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(520, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "thinking-heartbeat-scale",
        )
        value
    } else {
        1f
    }
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val midY = h / 2f
        val peak = h * 0.38f * beat
        val path = Path().apply {
            moveTo(w * 0.02f, midY)
            lineTo(w * 0.28f, midY)
            lineTo(w * 0.40f, midY - peak)
            lineTo(w * 0.54f, midY + peak * 0.72f)
            lineTo(w * 0.64f, midY)
            lineTo(w * 0.98f, midY)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = (size.toPx() * 0.11f).coerceAtLeast(1.2f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
        // 脉搏线右端一颗小点，像心跳监测的光点
        drawCircle(
            color = tint,
            radius = (size.toPx() * 0.07f).coerceAtLeast(1f),
            center = Offset(w * 0.98f, midY),
        )
    }
}

/**
 * 小药丸标题行（Cleos 那种效果，结合家里材质）：
 * 一颗自适应宽度的胶囊，里面图标 + 标题 + 秒数 + 折叠箭头，
 * 想的时候标题带 shimmer，整颗可点开合。星星图标在这里最搭，
 * 换别的图标也一样是这颗药丸。
 */
@Composable
fun ThinkingPillHeader(
    iconStyleId: String,
    title: String,
    secondsText: String?,
    loading: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = MaterialTheme.typography.labelMedium,
    extra: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = modifier
            .shadow(2.dp, shape, spotColor = Color.Black.copy(alpha = 0.12f))
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f))
            .border(materialBorder(), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        ThinkingChainIcon(
            styleId = iconStyleId,
            loading = loading,
            expanded = expanded,
            tint = MaterialTheme.colorScheme.secondary,
            size = 15.dp,
        )
        Text(
            text = title,
            style = titleStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.shimmer(isLoading = loading),
        )
        if (secondsText != null) {
            Text(
                text = secondsText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.shimmer(isLoading = loading),
            )
        }
        if (extra != null) {
            extra()
        }
        // 竖线/折叠图标本身已经在表达开合，药丸尾巴就不再叠一个箭头
        val normalized = ThinkingIconStyle.normalize(iconStyleId)
        if (normalized != ThinkingIconStyle.CHEVRON && normalized != ThinkingIconStyle.BAR) {
            val rotation by animateFloatAsState(
                targetValue = if (expanded) 90f else 0f,
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                label = "thinking-pill-chevron",
            )
            Icon(
                imageVector = HugeIcons.ArrowRight01,
                contentDescription = null,
                modifier = Modifier.size(13.dp).rotate(rotation),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
    }
}

/**
 * 聊天中间那行提示（压缩分隔、运行时通知这类）：
 * 胶囊 = 有底一颗；没有底 = 一行干净小字，正体，不要斜体。
 */
@Composable
fun CenteredHint(
    text: String,
    styleId: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val capsule = CenteredHintStyle.normalize(styleId) == CenteredHintStyle.CAPSULE
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = modifier
            .then(
                if (capsule) {
                    Modifier
                        .shadow(1.dp, shape, spotColor = Color.Black.copy(alpha = 0.10f))
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f))
                        .border(materialBorder(), shape)
                } else {
                    Modifier.clip(shape)
                }
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = if (capsule) 12.dp else 4.dp, vertical = if (capsule) 6.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (leading != null) leading()
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
        )
        if (trailing != null) trailing()
    }
}

/** 居中提示预览/真用共用的小圆点分隔，避免各处自己画。 */
@Composable
fun CenteredHintDot() {
    Box(
        modifier = Modifier
            .size(4.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)),
    )
}
