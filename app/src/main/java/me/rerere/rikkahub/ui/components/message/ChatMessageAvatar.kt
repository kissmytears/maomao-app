package me.rerere.rikkahub.ui.components.message

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import me.rerere.rikkahub.data.datastore.DisplaySetting
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import me.rerere.ai.core.MessageRole
import me.rerere.ai.provider.Model
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.isEmptyUIMessage
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.ui.components.ui.AutoAIIcon
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.context.LocalSettings

@Composable
private fun avatarShapeFromSetting(): Shape = when (LocalSettings.current.displaySetting.avatarShape) {
    "rounded" -> RoundedCornerShape(10.dp)
    "square" -> RectangleShape
    else -> CircleShape
}

/** 头像框一边的有效配置：我的/他的分开存，没分开时沿用旧版共用值。 */
data class AvatarFrameConfig(
    val style: String,
    val colorArgb: Long,
    val widthDp: Float,
    val image: String,
    val sizeRatio: Float,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 0f,
)

fun DisplaySetting.avatarFrameConfig(isMine: Boolean): AvatarFrameConfig {
    val style = (if (isMine) avatarFrameMine else avatarFrameHis).ifBlank { avatarFrame }
    val color = if (isMine) avatarFrameMineColorArgb else avatarFrameHisColorArgb
    val width = if (isMine) avatarFrameMineWidthDp else avatarFrameHisWidthDp
    val size = if (isMine) avatarFrameMineSize else avatarFrameHisSize
    return AvatarFrameConfig(
        style = style.ifBlank { "none" },
        colorArgb = if (color == -1L) avatarFrameColorArgb else color,
        widthDp = if (width <= 0f) avatarFrameWidthDp else width,
        image = if (isMine) avatarFrameMineImage else avatarFrameHisImage,
        sizeRatio = if (size <= 0f) 1f else size.coerceIn(0.5f, 1.6f),
        offsetXDp = (if (isMine) avatarFrameMineOffsetXDp else avatarFrameHisOffsetXDp).coerceIn(-24f, 24f),
        offsetYDp = (if (isMine) avatarFrameMineOffsetYDp else avatarFrameHisOffsetYDp).coerceIn(-24f, 24f),
    )
}

fun avatarFrameLabel(style: String): String = when (style) {
    "ring" -> "单环"
    "double" -> "双环"
    "pearl" -> "珍珠"
    "dashed" -> "虚线"
    "image" -> "选图"
    else -> "无"
}

/**
 * 头像 + 头像框。框按 sizeRatio 相对头像大小居中叠上去；
 * 框比头像大时预留布局空间，不压到旁边气泡。选图用透明图叠加（Fit，不裁）。
 */
@Composable
fun FramedChatAvatar(
    isMine: Boolean,
    modifier: Modifier = Modifier,
    cfgOverride: AvatarFrameConfig? = null,
    avatarDpOverride: Float? = null,
    content: @Composable () -> Unit,
) {
    val ds = LocalSettings.current.displaySetting
    val cfg = cfgOverride ?: ds.avatarFrameConfig(isMine)
    if (cfg.style == "none" || (cfg.style == "image" && cfg.image.isBlank())) {
        Box(modifier) { content() }
        return
    }
    val frameColor = if (cfg.colorArgb != 0L) Color(cfg.colorArgb.toInt())
        else MaterialTheme.colorScheme.primary
    val shape = avatarShapeFromSetting()
    val avatarDp = avatarDpOverride ?: ds.avatarSizeDp
    val frameDp = avatarDp * cfg.sizeRatio
    val reservedDp = maxOf(avatarDp, frameDp)
    Box(
        modifier = modifier.size(reservedDp.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
        when (cfg.style) {
            "image" -> AsyncImage(
                model = cfg.image,
                contentDescription = null,
                modifier = Modifier.offset(x = cfg.offsetXDp.dp, y = cfg.offsetYDp.dp).size(frameDp.dp),
                contentScale = ContentScale.Fit,
            )
            "pearl" -> Box(
                Modifier.offset(x = cfg.offsetXDp.dp, y = cfg.offsetYDp.dp).size(frameDp.dp).drawBehind {
                    val r = (size.minDimension / 2f) - cfg.widthDp.dp.toPx()
                    val dot = (cfg.widthDp + 1f).dp.toPx() / 2f
                    val count = 18
                    for (i in 0 until count) {
                        val a = 2.0 * PI * i / count
                        drawCircle(
                            color = frameColor.copy(alpha = 0.75f),
                            radius = dot,
                            center = Offset(
                                center.x + (r * cos(a)).toFloat(),
                                center.y + (r * sin(a)).toFloat(),
                            ),
                        )
                    }
                }
            )
            "dashed" -> Box(
                Modifier.offset(x = cfg.offsetXDp.dp, y = cfg.offsetYDp.dp).size(frameDp.dp).drawBehind {
                    val w = cfg.widthDp.dp.toPx()
                    val inset = w / 2f
                    val corner = when (ds.avatarShape) {
                        "rounded" -> 10.dp.toPx()
                        "square" -> 0f
                        else -> size.minDimension / 2f
                    }
                    drawRoundRect(
                        color = frameColor.copy(alpha = 0.85f),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - w, size.height - w),
                        cornerRadius = CornerRadius(corner, corner),
                        style = Stroke(
                            width = w,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                        ),
                    )
                }
            )
            "double" -> Box(
                Modifier.offset(x = cfg.offsetXDp.dp, y = cfg.offsetYDp.dp).size(frameDp.dp)
                    .border(BorderStroke(cfg.widthDp.dp, frameColor), shape)
                    .padding((cfg.widthDp + 2f).dp)
                    .border(BorderStroke(1.dp, frameColor.copy(alpha = 0.6f)), shape)
            )
            else -> Box(
                Modifier.offset(x = cfg.offsetXDp.dp, y = cfg.offsetYDp.dp).size(frameDp.dp)
                    .border(BorderStroke(cfg.widthDp.dp, frameColor), shape)
            )
        }
    }
}

@Composable
private fun AvatarWithLabels(name: String, topText: String, showNameBelow: Boolean, isMine: Boolean, content: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (topText.isNotBlank()) {
            Text(topText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        FramedChatAvatar(isMine = isMine) { content() }
        if (showNameBelow) {
            Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
fun ChatMessageUserAvatar(
    message: UIMessage,
    avatar: Avatar,
    nickname: String,
    modifier: Modifier = Modifier,
) {
    val settings = LocalSettings.current
    if (message.role == MessageRole.USER && !message.parts.isEmptyUIMessage() && settings.displaySetting.showUserAvatar) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = nickname.ifEmpty { stringResource(R.string.user_default_name) },
                style = MaterialTheme.typography.labelLargeEmphasized,
                maxLines = 1,
            )
            AvatarWithLabels(nickname.ifEmpty { "你" }, settings.displaySetting.avatarTopText, settings.displaySetting.avatarShowNameBelow, isMine = true) {
                UIAvatar(
                    name = nickname,
                    modifier = Modifier.size(settings.displaySetting.avatarSizeDp.dp),
                    value = avatar,
                    loading = false,
                    shape = avatarShapeFromSetting(),
                )
            }
        }
    }
}

@Composable
fun ChatMessageAssistantAvatar(
    message: UIMessage,
    loading: Boolean,
    model: Model?,
    assistant: Assistant?,
    modifier: Modifier = Modifier,
) {
    val settings = LocalSettings.current
    val showIcon = settings.displaySetting.showModelIcon
    val useAssistantAvatar = assistant?.useAssistantAvatar == true
    if (message.role == MessageRole.ASSISTANT && (model != null || useAssistantAvatar)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
        ) {
            if (useAssistantAvatar) {
                if (showIcon) {
                    AvatarWithLabels(assistant.name, settings.displaySetting.avatarTopText, settings.displaySetting.avatarShowNameBelow, isMine = false) {
                        UIAvatar(
                            name = assistant.name,
                            modifier = Modifier.size(settings.displaySetting.avatarSizeDp.dp),
                            value = assistant.avatar,
                            loading = loading,
                            shape = avatarShapeFromSetting(),
                        )
                    }
                }
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (settings.displaySetting.showModelName) {
                        Text(
                            text = assistant.name.ifEmpty { stringResource(R.string.assistant_page_default_assistant) },
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            maxLines = 1,
                        )
                    }
                }
            } else if (model != null) {
                if (showIcon) {
                    AvatarWithLabels(model.displayName, settings.displaySetting.avatarTopText, settings.displaySetting.avatarShowNameBelow, isMine = false) {
                        AutoAIIcon(
                            name = model.modelId,
                            modifier = Modifier.size(settings.displaySetting.avatarSizeDp.dp),
                            loading = loading
                        )
                    }
                }
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (settings.displaySetting.showModelName) {
                        Text(
                            text = model.displayName,
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
