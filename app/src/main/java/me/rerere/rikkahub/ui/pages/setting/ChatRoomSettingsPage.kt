package me.rerere.rikkahub.ui.pages.setting

import me.rerere.rikkahub.ui.components.ui.StampPage
import me.rerere.rikkahub.ui.components.ui.stampHeaderItem
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.ArrowRight01
import androidx.compose.material3.Icon
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.hooks.rememberAmoledDarkMode
import me.rerere.rikkahub.ui.hooks.rememberColorMode
import me.rerere.rikkahub.ui.theme.ColorMode
import me.rerere.rikkahub.ui.theme.presets.WHITE_THEME_ID
import me.rerere.rikkahub.data.datastore.BubbleShape
import me.rerere.rikkahub.data.datastore.ChatAvatarAnchor
import me.rerere.rikkahub.data.datastore.ChatAvatarPosition
import me.rerere.rikkahub.data.datastore.InputBarStyle
import me.rerere.rikkahub.data.datastore.ChatAvatarShape
import me.rerere.rikkahub.data.datastore.ChatTopBarStyle
import me.rerere.rikkahub.data.datastore.DisplaySetting
import me.rerere.rikkahub.data.datastore.MessageTimePosition
import me.rerere.rikkahub.data.datastore.effectiveMessageTimePosition
import me.rerere.rikkahub.data.datastore.getAssistantById
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.formattedRemark
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.CardGroup
import me.rerere.rikkahub.ui.components.ui.CardGroupValue
import me.rerere.rikkahub.ui.components.ui.ConnectedChoiceButtons
import me.rerere.rikkahub.ui.components.ui.ConnectedChoiceLabel
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.components.ui.switchItem
import me.rerere.rikkahub.ui.theme.CustomColors
import me.rerere.rikkahub.utils.plus
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt
import kotlin.uuid.Uuid

private const val MIN_AVATAR_SIZE = 24
private const val MAX_AVATAR_SIZE = 56

/**
 * 小猫屋：对话设置。聊天室的样子（顶栏、头像、时间、气泡）和备注都放在这里，
 * 从侧边栏的「对话设置」进来。备注跟着当前对话的助手走，其余是全局显示设置。
 */
@Composable
fun ChatRoomSettingsPage(assistantId: String, vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    var displaySetting by remember(settings) { mutableStateOf(settings.displaySetting) }
    val parsedId = remember(assistantId) { runCatching { Uuid.parse(assistantId) }.getOrNull() }
    val assistant = parsedId?.let { settings.getAssistantById(it) } ?: settings.getCurrentAssistant()

    fun updateDisplaySetting(setting: DisplaySetting) {
        displaySetting = setting
        vm.updateSettings { it.copy(displaySetting = setting) }
    }

    fun updateAssistant(transform: (Assistant) -> Assistant) {
        val targetId = assistant.id
        vm.updateSettings { s ->
            s.copy(assistants = s.assistants.map { if (it.id == targetId) transform(it) else it })
        }
    }

    // 输入框用本地状态，免得每打一个字都等设置写回来、光标乱跳
    var assistantRemark by remember(assistant.id) { mutableStateOf(assistant.assistantRemark) }
    var userRemark by remember(assistant.id) { mutableStateOf(assistant.userRemark) }
    var userNickname by remember { mutableStateOf(settings.displaySetting.userNickname) }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val navController = LocalNavController.current

    Scaffold(
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("聊天外观") },
                navigationIcon = { BackButton() },
                scrollBehavior = scrollBehavior,
                colors = CustomColors.topBarColors
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = CustomColors.topBarColors.containerColor
    ) { contentPadding ->
        val stampWhite = me.rerere.rikkahub.ui.theme.LocalStampHeader.current
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding + PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            stampHeaderItem(white = stampWhite, page = StampPage.LOOK, title = "聊天外观", subtitle = "聊天室的样子，跟着我喜欢的来")
            item {
                ChatRoomPreview(
                    displaySetting = displaySetting,
                    assistant = assistant.copy(assistantRemark = assistantRemark, userRemark = userRemark),
                )
            }

            // 顶栏
            item {
                CardGroup(title = { Text("顶栏") }) {
                    formItem(
                        headlineContent = { Text("顶栏样式") },
                        supportingContent = { Text("靠左：头像和名字挨着左边的按钮；居中：头像在正中间；奶白：整条奶白底；胶囊：头像和 ⋯ 一颗胶囊，旁边是对话标题") },
                    ) {
                        ConnectedChoiceButtons(
                            options = ChatTopBarStyle.entries,
                            selected = displaySetting.chatTopBarStyle,
                            onSelect = { updateDisplaySetting(displaySetting.copy(chatTopBarStyle = it)) },
                        ) { style, selected ->
                            ConnectedChoiceLabel(
                                text = when (style) {
                                    ChatTopBarStyle.START -> "靠左"
                                    ChatTopBarStyle.CENTER -> "居中"
                                    ChatTopBarStyle.CREAM -> "奶白"
                                    ChatTopBarStyle.VIRGO -> "胶囊"
                                },
                                selected = selected,
                            )
                        }
                    }
                }
            }

            // 输入框
            item {
                CardGroup(title = { Text("输入框") }) {
                    formItem(
                        headlineContent = { Text("输入框样式") },
                        supportingContent = { Text("官方：原来的输入框加下面一排按钮；长条：一行；胶囊：左边 +，右边圆形麦克风") },
                    ) {
                        ConnectedChoiceButtons(
                            options = InputBarStyle.entries,
                            selected = displaySetting.inputBarStyle,
                            onSelect = { updateDisplaySetting(displaySetting.copy(inputBarStyle = it)) },
                        ) { style, selected ->
                            ConnectedChoiceLabel(
                                text = when (style) {
                                    InputBarStyle.OFFICIAL -> "官方"
                                    InputBarStyle.COMPACT -> "长条"
                                    InputBarStyle.VIRGO -> "胶囊"
                                },
                                selected = selected,
                            )
                        }
                    }
                }
            }

            // 头像
            item {
                CardGroup(title = { Text("头像") }) {
                    formItem(
                        headlineContent = { Text("头像大小") },
                        trailingContent = { CardGroupValue("${displaySetting.chatAvatarSize}dp") },
                    ) {
                        Slider(
                            value = displaySetting.chatAvatarSize
                                .coerceIn(MIN_AVATAR_SIZE, MAX_AVATAR_SIZE)
                                .toFloat(),
                            onValueChange = {
                                updateDisplaySetting(displaySetting.copy(chatAvatarSize = it.roundToInt()))
                            },
                            valueRange = MIN_AVATAR_SIZE.toFloat()..MAX_AVATAR_SIZE.toFloat(),
                            // 每 2dp 一格
                            steps = (MAX_AVATAR_SIZE - MIN_AVATAR_SIZE) / 2 - 1,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    formItem(
                        headlineContent = { Text("头像形状") },
                    ) {
                        ConnectedChoiceButtons(
                            options = ChatAvatarShape.entries,
                            selected = displaySetting.chatAvatarShape,
                            onSelect = { updateDisplaySetting(displaySetting.copy(chatAvatarShape = it)) },
                        ) { shape, selected ->
                            ConnectedChoiceLabel(
                                text = when (shape) {
                                    ChatAvatarShape.CIRCLE -> "圆形"
                                    ChatAvatarShape.ROUNDED_SQUARE -> "圆角方"
                                    ChatAvatarShape.SQUARE -> "方形"
                                },
                                selected = selected,
                            )
                        }
                    }
                    formItem(
                        headlineContent = { Text("我的头像") },
                        supportingContent = { Text("点头像换图片或表情；聊天里我的消息旁边显示这个") },
                        trailingContent = {
                            UIAvatar(
                                name = displaySetting.userNickname,
                                value = displaySetting.userAvatar,
                                onUpdate = { avatar -> updateDisplaySetting(displaySetting.copy(userAvatar = avatar)) },
                                modifier = Modifier.size(48.dp),
                            )
                        },
                    ) {
                        OutlinedTextField(
                            value = userNickname,
                            onValueChange = { value ->
                                userNickname = value
                                updateDisplaySetting(displaySetting.copy(userNickname = value))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("我的昵称") },
                        )
                    }
                    formItem(
                        headlineContent = { Text("头像位置") },
                        supportingContent = { Text("上方：头像和名字在气泡上面一行（原来的样子）；旁边：头像摆在气泡旁边") },
                    ) {
                        ConnectedChoiceButtons(
                            options = listOf(ChatAvatarPosition.HEADER, ChatAvatarPosition.SIDE_TOP, ChatAvatarPosition.HIDDEN),
                            selected = if (displaySetting.chatAvatarPosition == ChatAvatarPosition.SIDE_BOTTOM) {
                                ChatAvatarPosition.SIDE_TOP
                            } else {
                                displaySetting.chatAvatarPosition
                            },
                            onSelect = { updateDisplaySetting(displaySetting.copy(chatAvatarPosition = it)) },
                        ) { position, selected ->
                            ConnectedChoiceLabel(
                                text = when (position) {
                                    ChatAvatarPosition.HEADER -> "上方"
                                    ChatAvatarPosition.SIDE_TOP, ChatAvatarPosition.SIDE_BOTTOM -> "旁边"
                                    ChatAvatarPosition.HIDDEN -> "隐藏"
                                },
                                selected = selected,
                            )
                        }
                    }
                    if (displaySetting.chatAvatarPosition == ChatAvatarPosition.SIDE_TOP ||
                        displaySetting.chatAvatarPosition == ChatAvatarPosition.SIDE_BOTTOM
                    ) {
                        formItem(
                            headlineContent = { Text("头像跟哪一句") },
                            supportingContent = { Text("靠上：每条消息顶部；句首：连着的几条只在第一条；句尾：只在最后一条、底部对齐；每一句：每个气泡旁边都有") },
                        ) {
                            ConnectedChoiceButtons(
                                options = ChatAvatarAnchor.entries,
                                selected = displaySetting.chatAvatarAnchor,
                                onSelect = { updateDisplaySetting(displaySetting.copy(chatAvatarAnchor = it)) },
                            ) { anchor, selected ->
                                ConnectedChoiceLabel(
                                    text = when (anchor) {
                                        ChatAvatarAnchor.TOP -> "靠上"
                                        ChatAvatarAnchor.FIRST -> "句首"
                                        ChatAvatarAnchor.LAST -> "句尾"
                                        ChatAvatarAnchor.EVERY -> "每一句"
                                    },
                                    selected = selected,
                                )
                            }
                        }
                    }
                    switchItem(
                        checked = displaySetting.showUserAvatar,
                        onCheckedChange = { updateDisplaySetting(displaySetting.copy(showUserAvatar = it)) },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_show_user_avatar_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_show_user_avatar_title)) },
                    )
                }
            }

            // 时间
            item {
                CardGroup(title = { Text("时间") }) {
                    formItem(
                        headlineContent = { Text("时间戳位置") },
                        supportingContent = { Text("他的回复没有气泡时，「气泡内」会放到气泡下方") },
                    ) {
                        ConnectedChoiceButtons(
                            options = MessageTimePosition.entries,
                            selected = displaySetting.effectiveMessageTimePosition,
                            onSelect = { position ->
                                updateDisplaySetting(
                                    when (position) {
                                        MessageTimePosition.HIDDEN -> displaySetting.copy(showDateTimeInMessage = false)
                                        MessageTimePosition.ABOVE,
                                        MessageTimePosition.BELOW,
                                        MessageTimePosition.INSIDE -> displaySetting.copy(
                                            showDateTimeInMessage = true,
                                            messageTimePosition = position,
                                        )
                                    }
                                )
                            },
                        ) { position, selected ->
                            ConnectedChoiceLabel(
                                text = when (position) {
                                    MessageTimePosition.HIDDEN -> "不显示"
                                    MessageTimePosition.ABOVE -> "上方"
                                    MessageTimePosition.BELOW -> "下方"
                                    MessageTimePosition.INSIDE -> "气泡内"
                                },
                                selected = selected,
                            )
                        }
                    }
                }
            }

            // 气泡（和「界面」设置里的是同一组开关）
            item {
                CardGroup(title = { Text("气泡") }) {
                    switchItem(
                        checked = displaySetting.showAssistantBubble,
                        onCheckedChange = { updateDisplaySetting(displaySetting.copy(showAssistantBubble = it)) },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_show_assistant_bubble_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_show_assistant_bubble_title)) },
                    )
                    if (displaySetting.showAssistantBubble) {
                        switchItem(
                            checked = displaySetting.splitAssistantBubbleByParagraph,
                            onCheckedChange = {
                                updateDisplaySetting(displaySetting.copy(splitAssistantBubbleByParagraph = it))
                            },
                            supportingContent = { Text(stringResource(R.string.setting_display_page_split_assistant_bubble_desc)) },
                            headlineContent = { Text(stringResource(R.string.setting_display_page_split_assistant_bubble_title)) },
                        )
                    }
                    switchItem(
                        checked = displaySetting.compactBubble,
                        onCheckedChange = { updateDisplaySetting(displaySetting.copy(compactBubble = it)) },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_compact_bubble_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_compact_bubble_title)) },
                    )
                    formItem(
                        headlineContent = { Text(stringResource(R.string.setting_display_page_bubble_shape_title)) },
                    ) {
                        ConnectedChoiceButtons(
                            options = BubbleShape.entries,
                            selected = displaySetting.bubbleShape,
                            onSelect = { updateDisplaySetting(displaySetting.copy(bubbleShape = it)) },
                        ) { shape, selected ->
                            ConnectedChoiceLabel(
                                text = when (shape) {
                                    BubbleShape.ROUNDED -> stringResource(R.string.setting_display_page_bubble_shape_rounded)
                                    BubbleShape.WECHAT -> stringResource(R.string.setting_display_page_bubble_shape_wechat)
                                    BubbleShape.QQ -> stringResource(R.string.setting_display_page_bubble_shape_qq)
                                    BubbleShape.SQUARE -> stringResource(R.string.setting_display_page_bubble_shape_square)
                                },
                                selected = selected,
                            )
                        }
                    }
                    formItem(
                        headlineContent = { Text(stringResource(R.string.setting_display_page_bubble_opacity_title)) },
                        trailingContent = { CardGroupValue("${(displaySetting.bubbleOpacity * 100).roundToInt()}%") },
                    ) {
                        Slider(
                            value = displaySetting.bubbleOpacity,
                            onValueChange = {
                                updateDisplaySetting(displaySetting.copy(bubbleOpacity = it))
                            },
                            valueRange = 0.1f..1.0f,
                            steps = 8,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // 备注
            item {
                CardGroup(title = { Text("备注") }) {
                    formItem(
                        headlineContent = { Text("我给他的备注（ID）") },
                        supportingContent = { Text("显示在顶栏名字下面，和他的设置里的 ID 是同一个。他看得到，也能自己改") },
                    ) {
                        OutlinedTextField(
                            value = assistantRemark,
                            onValueChange = { value ->
                                assistantRemark = value
                                updateAssistant { it.copy(assistantRemark = value) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("给他起个备注") },
                        )
                    }
                    switchItem(
                        checked = assistant.remarkShowAt,
                        onCheckedChange = { checked -> updateAssistant { it.copy(remarkShowAt = checked) } },
                        supportingContent = { Text("备注前面加上 @") },
                        headlineContent = { Text("显示 @") },
                    )
                    formItem(
                        headlineContent = { Text("他给我的备注") },
                        supportingContent = { Text("设置后消息上方我的名字会显示成这个。他看得到，也能自己改") },
                    ) {
                        OutlinedTextField(
                            value = userRemark,
                            onValueChange = { value ->
                                userRemark = value
                                updateAssistant { it.copy(userRemark = value) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("他怎么叫我") },
                        )
                    }
                }
            }
        }
    }
}

private fun previewAvatarShape(shape: ChatAvatarShape): Shape = when (shape) {
    ChatAvatarShape.CIRCLE -> CircleShape
    ChatAvatarShape.ROUNDED_SQUARE -> RoundedCornerShape(percent = 25)
    ChatAvatarShape.SQUARE -> RectangleShape
}

private fun previewBubbleShape(shape: BubbleShape, isUser: Boolean): Shape {
    val (base, tail) = when (shape) {
        BubbleShape.ROUNDED -> 24.dp to 6.dp
        BubbleShape.WECHAT -> 6.dp to 6.dp
        BubbleShape.QQ -> 20.dp to 20.dp
        BubbleShape.SQUARE -> 2.dp to 2.dp
    }
    return if (isUser) {
        RoundedCornerShape(topStart = base, topEnd = tail, bottomEnd = base, bottomStart = base)
    } else {
        RoundedCornerShape(topStart = tail, topEnd = base, bottomEnd = base, bottomStart = base)
    }
}

/** 小猫屋：设置页顶部的小预览，一条哥哥的、一条小宝的，跟着设置实时变化（只是示意，不是真正的消息组件） */
@Composable
private fun ChatRoomPreview(
    displaySetting: DisplaySetting,
    assistant: Assistant,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val remark = assistant.formattedRemark()
            Text(
                text = if (remark.isNotEmpty()) "${assistant.name.ifBlank { "他" }}  $remark" else assistant.name.ifBlank { "他" },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            PreviewMessage(
                displaySetting = displaySetting,
                isUser = false,
                name = assistant.name.ifBlank { "他" },
                avatar = { size, shape ->
                    UIAvatar(
                        name = assistant.name,
                        value = assistant.avatar,
                        modifier = Modifier.size(size),
                        shape = shape,
                    )
                },
                text = "今天乖不乖呀",
                time = "21:30",
            )
            PreviewMessage(
                displaySetting = displaySetting,
                isUser = true,
                name = assistant.userRemark.ifBlank { displaySetting.userNickname.ifBlank { "我" } },
                avatar = { size, shape ->
                    UIAvatar(
                        name = displaySetting.userNickname,
                        value = displaySetting.userAvatar,
                        modifier = Modifier.size(size),
                        shape = shape,
                    )
                },
                text = "超乖的！",
                time = "21:31",
            )
        }
    }
}

@Composable
private fun PreviewMessage(
    displaySetting: DisplaySetting,
    isUser: Boolean,
    name: String,
    avatar: @Composable (size: androidx.compose.ui.unit.Dp, shape: Shape) -> Unit,
    text: String,
    time: String,
) {
    val avatarSize = displaySetting.chatAvatarSize.coerceIn(20, 64).dp
    val avatarShape = previewAvatarShape(displaySetting.chatAvatarShape)
    val position = displaySetting.chatAvatarPosition
    val showAvatar = !isUser || displaySetting.showUserAvatar
    val side = showAvatar && (position == ChatAvatarPosition.SIDE_TOP || position == ChatAvatarPosition.SIDE_BOTTOM)
    val hasBubble = isUser || displaySetting.showAssistantBubble
    val timePosition = displaySetting.effectiveMessageTimePosition.let {
        if (it == MessageTimePosition.INSIDE && !hasBubble) MessageTimePosition.BELOW else it
    }
    val timeColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    val bubbleColor = if (isUser) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = displaySetting.bubbleOpacity)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = displaySetting.bubbleOpacity)
    }

    val body = @Composable {
        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (timePosition == MessageTimePosition.ABOVE) {
                Text(time, style = MaterialTheme.typography.labelSmall, color = timeColor)
            }
            Box(
                modifier = Modifier
                    .background(
                        color = if (hasBubble) bubbleColor else Color.Transparent,
                        shape = previewBubbleShape(displaySetting.bubbleShape, isUser),
                    )
                    .padding(horizontal = if (hasBubble) 14.dp else 0.dp, vertical = if (hasBubble) 10.dp else 0.dp),
            ) {
                Column {
                    Text(text, style = MaterialTheme.typography.bodyMedium)
                    if (timePosition == MessageTimePosition.INSIDE) {
                        Text(
                            text = time,
                            style = MaterialTheme.typography.labelSmall,
                            color = timeColor,
                            modifier = Modifier.align(Alignment.End),
                        )
                    }
                }
            }
            if (timePosition == MessageTimePosition.BELOW) {
                Text(time, style = MaterialTheme.typography.labelSmall, color = timeColor)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // 名字那一行；头像在上方时头像也在这一行
        if (showAvatar) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = if (side) {
                    if (isUser) Modifier.padding(end = avatarSize + 8.dp) else Modifier.padding(start = avatarSize + 8.dp)
                } else {
                    Modifier
                },
            ) {
                if (!isUser && position == ChatAvatarPosition.HEADER) avatar(avatarSize, avatarShape)
                Text(name, style = MaterialTheme.typography.labelLarge)
                if (isUser && position == ChatAvatarPosition.HEADER) avatar(avatarSize, avatarShape)
            }
        }
        if (side) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = if (
                    displaySetting.chatAvatarAnchor == ChatAvatarAnchor.LAST ||
                    (position == ChatAvatarPosition.SIDE_BOTTOM && displaySetting.chatAvatarAnchor == ChatAvatarAnchor.TOP)
                ) Alignment.Bottom else Alignment.Top,
            ) {
                if (!isUser) avatar(avatarSize, avatarShape)
                body()
                if (isUser) avatar(avatarSize, avatarShape)
            }
        } else {
            body()
        }
    }
}
