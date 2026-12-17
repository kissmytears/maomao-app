package me.rerere.rikkahub.ui.components.message

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.rerere.ai.core.MessageRole
import me.rerere.ai.provider.Model
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.isEmptyUIMessage
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.ChatAvatarPosition
import me.rerere.rikkahub.data.datastore.ChatAvatarShape
import me.rerere.rikkahub.data.datastore.DisplaySetting
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.ui.components.ui.AutoAIIcon
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.hooks.rememberAvatarShape

/** 小猫屋：对话设置里的头像大小，限制在合理范围内 */
internal val DisplaySetting.chatAvatarSizeDp: Dp
    get() = chatAvatarSize.coerceIn(20, 64).dp

/** 小猫屋：头像「每一句」时，每个气泡旁边画头像用的槽 */
internal class BubbleAvatarSlot(
    val inset: Dp,
    val isUser: Boolean,
    val content: @Composable () -> Unit,
)

internal val LocalBubbleAvatar = staticCompositionLocalOf<BubbleAvatarSlot?> { null }

/**
 * 小猫屋：把头像画在气泡外侧（外层已经缩进了一个头像位），不占气泡自己的宽度。
 * 没有槽时原样画气泡。
 */
@Composable
internal fun WithBubbleAvatar(bubble: @Composable () -> Unit) {
    val slot = LocalBubbleAvatar.current
    if (slot == null) {
        bubble()
        return
    }
    Box {
        bubble()
        Box(
            modifier = Modifier
                .align(if (slot.isUser) Alignment.TopEnd else Alignment.TopStart)
                .offset(x = if (slot.isUser) slot.inset else -slot.inset)
        ) {
            slot.content()
        }
    }
}

/** 小猫屋：头像在气泡旁边（而不是上面一行） */
internal val DisplaySetting.isSideAvatar: Boolean
    get() = chatAvatarPosition == ChatAvatarPosition.SIDE_TOP || chatAvatarPosition == ChatAvatarPosition.SIDE_BOTTOM

/** 小猫屋：聊天头像形状；生成中仍然用原来转圈的饼干形 */
@Composable
internal fun rememberChatAvatarShape(loading: Boolean): Shape {
    val base = rememberAvatarShape(loading)
    if (loading) return base
    return when (LocalSettings.current.displaySetting.chatAvatarShape) {
        ChatAvatarShape.CIRCLE -> base
        ChatAvatarShape.ROUNDED_SQUARE -> RoundedCornerShape(percent = 25)
        ChatAvatarShape.SQUARE -> RectangleShape
    }
}

/**
 * 气泡上方那一行：名字，以及（头像在上方时）头像。
 * [showImage] 为 false 时只留名字：头像挪到气泡旁边或者被隐藏了。
 */
@Composable
fun ChatMessageUserAvatar(
    message: UIMessage,
    avatar: Avatar,
    nickname: String,
    modifier: Modifier = Modifier,
    showImage: Boolean = true,
) {
    val settings = LocalSettings.current
    if (message.role == MessageRole.USER && !message.parts.isEmptyUIMessage() && settings.displaySetting.showUserAvatar) {
        val avatarSize = settings.displaySetting.chatAvatarSizeDp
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
            if (showImage) {
                UIAvatar(
                    name = nickname,
                    modifier = Modifier.size(avatarSize),
                    value = avatar,
                    loading = false,
                    shape = rememberChatAvatarShape(false),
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
    showImage: Boolean = true,
) {
    val settings = LocalSettings.current
    val showIcon = settings.displaySetting.showModelIcon && showImage
    val avatarSize = settings.displaySetting.chatAvatarSizeDp
    val useAssistantAvatar = assistant?.useAssistantAvatar == true
    if (message.role == MessageRole.ASSISTANT && (model != null || useAssistantAvatar)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
        ) {
            if (useAssistantAvatar) {
                if (showIcon) {
                    UIAvatar(
                        name = assistant.name,
                        modifier = Modifier.size(avatarSize),
                        value = assistant.avatar,
                        loading = loading,
                        shape = rememberChatAvatarShape(loading),
                    )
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
                    AutoAIIcon(
                        name = model.modelId,
                        modifier = Modifier.size(avatarSize),
                        loading = loading
                    )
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

/** 小猫屋：这条消息在气泡旁边能不能放头像 */
internal fun canShowSideAvatar(
    message: UIMessage,
    displaySetting: DisplaySetting,
    model: Model?,
    assistant: Assistant?,
): Boolean {
    if (!displaySetting.isSideAvatar || message.parts.isEmptyUIMessage()) return false
    return when (message.role) {
        MessageRole.USER -> displaySetting.showUserAvatar
        MessageRole.ASSISTANT -> assistant?.useAssistantAvatar == true || model != null
        else -> false
    }
}

/** 小猫屋：摆在气泡旁边的头像（像微信）。选了放旁边就一定显示，不看「显示模型图标」 */
@Composable
internal fun ChatMessageSideAvatar(
    message: UIMessage,
    loading: Boolean,
    model: Model?,
    assistant: Assistant?,
    userAvatar: Avatar,
    userNickname: String,
) {
    val displaySetting = LocalSettings.current.displaySetting
    val avatarSize = displaySetting.chatAvatarSizeDp
    if (message.role == MessageRole.USER) {
        UIAvatar(
            name = userNickname,
            modifier = Modifier.size(avatarSize),
            value = userAvatar,
            loading = false,
            shape = rememberChatAvatarShape(false),
        )
    } else if (assistant?.useAssistantAvatar == true) {
        UIAvatar(
            name = assistant.name,
            modifier = Modifier.size(avatarSize),
            value = assistant.avatar,
            loading = loading,
            shape = rememberChatAvatarShape(loading),
        )
    } else if (model != null) {
        AutoAIIcon(
            name = model.modelId,
            modifier = Modifier.size(avatarSize),
            loading = loading,
        )
    }
}
