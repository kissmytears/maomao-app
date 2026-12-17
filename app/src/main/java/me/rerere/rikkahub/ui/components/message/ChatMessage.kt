package me.rerere.rikkahub.ui.components.message

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import me.rerere.rikkahub.data.datastore.BubbleShape
import me.rerere.rikkahub.data.datastore.ChatAvatarAnchor
import me.rerere.rikkahub.data.datastore.ChatAvatarPosition
import me.rerere.rikkahub.data.datastore.MessageTimePosition
import me.rerere.rikkahub.data.datastore.effectiveMessageTimePosition
import me.rerere.rikkahub.utils.toMessageTimeString
import kotlinx.datetime.toJavaLocalDateTime
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.BoxWithConstraints
import me.rerere.ui.components.RikkaConfirmDialog
import me.rerere.rikkahub.utils.copyMessageToClipboard
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.fastAll
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastForEachIndexed
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import me.rerere.ai.core.MessageRole
import me.rerere.ai.provider.Model
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessageAnnotation
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.isEmptyUIMessage
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.File02
import me.rerere.hugeicons.stroke.MusicNote03
import me.rerere.hugeicons.stroke.Video01
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.ChainOfThoughtStyle
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.AssistantAffectScope
import me.rerere.rikkahub.data.model.MessageNode
import me.rerere.rikkahub.data.model.replaceRegexes
import me.rerere.rikkahub.ui.components.richtext.MarkdownBlock
import me.rerere.rikkahub.ui.components.richtext.SelectableContent
import me.rerere.rikkahub.ui.components.richtext.ZoomableAsyncImage
import me.rerere.rikkahub.ui.components.richtext.buildMarkdownPreviewHtml
import me.rerere.rikkahub.ui.components.ui.ChainOfThought
import me.rerere.rikkahub.ui.components.ui.Favicon
import me.rerere.rikkahub.ui.components.ui.FaviconRow
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.modifier.shimmer
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.context.LocalWorkspaceId
import me.rerere.rikkahub.ui.theme.LocalChatFontFamily
import me.rerere.rikkahub.ui.theme.rememberChatFontFamily
import me.rerere.rikkahub.utils.JsonInstant
import me.rerere.rikkahub.utils.openUrl
import me.rerere.rikkahub.utils.urlDecode
import me.rerere.ui.charts.ChartCard
import me.rerere.ui.charts.ChartSpec
import me.rerere.ui.webview.WebViewContentCache
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun ChatMessage(
    node: MessageNode,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    model: Model? = null,
    assistant: Assistant? = null,
    lastMessage: Boolean = false,
    onFork: () -> Unit,
    onRegenerate: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onUpdate: (MessageNode) -> Unit,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onTranslate: ((UIMessage, Locale) -> Unit)? = null,
    onClearTranslation: (UIMessage) -> Unit = {},
    onToolApproval: ((toolCallId: String, approved: Boolean, reason: String) -> Unit)? = null,
    onToolAnswer: ((toolCallId: String, answer: String) -> Unit)? = null,
    /** 召回面板里删掉了一条：把历史留档里的同名条目一起清掉 */
    onRecallEntryForgotten: (String) -> Unit = {},
    /** 小猫屋：点压缩分界线打开这次压缩的存档详情；null 时分界线照旧折叠展开 */
    onOpenCheckpoint: (() -> Unit)? = null,
    /** 小猫屋：上一条 / 下一条是不是同一个人发的（头像「句首 / 句尾」用） */
    sameRoleBefore: Boolean = false,
    sameRoleAfter: Boolean = false,
) {
    val message = node.messages[node.selectIndex]
    if (message.isContextCheckpoint) {
        ChatMessageContextCheckpoint(
            message = message,
            onEdit = onEdit,
            onDelete = onDelete,
            modifier = modifier,
            onOpen = onOpenCheckpoint,
        )
        return
    }
    // 助手消息在第一个 token 之前也可能只有 Notice，那时要走下面的流程才有加载状态和操作栏
    if (message.role == MessageRole.USER && message.isNoticeOnly) {
        ChatMessageNotices(
            message = message,
            // 回复失败时这是最后一个节点，没有助手消息可以点重新生成
            onRetry = onRegenerate.takeIf { lastMessage && !loading },
            onDelete = onDelete,
            modifier = modifier,
        )
        return
    }
    val settings = LocalSettings.current.displaySetting
    val chatFontFamily = LocalChatFontFamily.current ?: rememberChatFontFamily(settings)
    val textStyle = LocalTextStyle.current.copy(
        fontSize = LocalTextStyle.current.fontSize * settings.fontSizeRatio,
        lineHeight = LocalTextStyle.current.lineHeight * settings.fontSizeRatio,
        fontFamily = chatFontFamily
    )
    var showActionsSheet by remember { mutableStateOf(false) }
    var showTranslateDialog by remember { mutableStateOf(false) }
    var showRegenerateConfirm by remember { mutableStateOf(false) }
    var showSelectCopySheet by remember { mutableStateOf(false) }
    val navController = LocalNavController.current
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    // 小猫屋：对话设置里的头像位置 / 时间位置
    val isUser = message.role == MessageRole.USER
    val showSideAvatar = canShowSideAvatar(message, settings, model, assistant)
    val sideInset = if (showSideAvatar) settings.chatAvatarSizeDp + 8.dp else 0.dp
    val insetModifier = if (isUser) Modifier.padding(end = sideInset) else Modifier.padding(start = sideInset)
    val hasBubble = message.parts.any { it is UIMessagePart.Text } && (isUser || settings.showAssistantBubble)
    val timePosition = settings.effectiveMessageTimePosition.let {
        // 没有气泡可放时，「气泡内」退回到气泡下方
        if (it == MessageTimePosition.INSIDE && !hasBubble) MessageTimePosition.BELOW else it
    }
    val timeText = remember(message.createdAt) { message.createdAt.toJavaLocalDateTime().toMessageTimeString() }
    // 小猫屋：头像跟哪一句。句首只画一组的第一条、句尾只画最后一条（其余留空位对齐）；
    // 每一句且有气泡时，头像画到每个气泡旁边
    val avatarAnchor = settings.chatAvatarAnchor
    val perBubbleAvatar = showSideAvatar && avatarAnchor == ChatAvatarAnchor.EVERY && hasBubble
    val drawSideAvatar = when (avatarAnchor) {
        ChatAvatarAnchor.TOP, ChatAvatarAnchor.EVERY -> true
        ChatAvatarAnchor.FIRST -> !sameRoleBefore
        ChatAvatarAnchor.LAST -> !sameRoleAfter
    }
    val sideAvatarAlignment = if (
        avatarAnchor == ChatAvatarAnchor.LAST ||
        (settings.chatAvatarPosition == ChatAvatarPosition.SIDE_BOTTOM && avatarAnchor == ChatAvatarAnchor.TOP)
    ) Alignment.Bottom else Alignment.Top
    val userNickname = assistant?.userRemark?.takeIf { it.isNotBlank() } ?: settings.userNickname
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = if (message.role == MessageRole.USER) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (!message.parts.isEmptyUIMessage()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(insetModifier),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                val showHeaderImage = settings.chatAvatarPosition == ChatAvatarPosition.HEADER
                ChatMessageAssistantAvatar(
                    message = message,
                    model = model,
                    assistant = assistant,
                    loading = loading,
                    modifier = Modifier.weight(1f),
                    showImage = showHeaderImage,
                )
                ChatMessageUserAvatar(
                    message = message,
                    avatar = settings.userAvatar,
                    nickname = userNickname,
                    modifier = Modifier.weight(1f),
                    showImage = showHeaderImage,
                )
            }
        }
        if (timePosition == MessageTimePosition.ABOVE && !message.parts.isEmptyUIMessage()) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                maxLines = 1,
                modifier = insetModifier.padding(horizontal = 4.dp),
            )
        }
        val canOpenSheet = if (lastMessage) !loading else message.parts.isEmptyUIMessage().not()
        val messageBody: @Composable () -> Unit = {
        CompositionLocalProvider(
            LocalTextStyle provides textStyle,
            LocalWorkspaceId provides assistant?.workspaceId?.toString(),
        ) {
          // 小猫屋：长按气泡弹出操作菜单
          Column(
            horizontalAlignment = if (message.role == MessageRole.USER) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.pointerInput(canOpenSheet) {
                detectTapGestures(onLongPress = { if (canOpenSheet) showActionsSheet = true })
            },
          ) {
            MessagePartsBlock(
                assistant = assistant,
                role = message.role,
                parts = message.parts,
                annotations = message.annotations,
                loading = loading,
                model = model,
                onToolApproval = onToolApproval,
                onToolAnswer = onToolAnswer,
                onUserMessageClick = if (message.role == MessageRole.USER) onEdit else null,
                insideTime = if (timePosition == MessageTimePosition.INSIDE) timeText else null,
            )

            message.translation?.let { translation ->
                CollapsibleTranslationText(
                    content = translation,
                    onClickCitation = {}
                )
            }
          }
        }
        }
        if (perBubbleAvatar) {
            // 小猫屋：每一句——整条往里缩一个头像位，每个气泡自己把头像画在缩进的空位里
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(insetModifier),
                contentAlignment = if (isUser) Alignment.TopEnd else Alignment.TopStart,
            ) {
                CompositionLocalProvider(
                    LocalBubbleAvatar provides BubbleAvatarSlot(
                        inset = sideInset,
                        isUser = isUser,
                        content = {
                            ChatMessageSideAvatar(
                                message = message,
                                loading = loading,
                                model = model,
                                assistant = assistant,
                                userAvatar = settings.userAvatar,
                                userNickname = userNickname,
                            )
                        },
                    )
                ) {
                    messageBody()
                }
            }
        } else if (showSideAvatar) {
            // 小猫屋：头像摆在气泡旁边，按设置和气泡顶部或底部对齐
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (isUser) Arrangement.spacedBy(8.dp, Alignment.End) else Arrangement.spacedBy(8.dp),
                verticalAlignment = sideAvatarAlignment,
            ) {
                if (!isUser && !drawSideAvatar) {
                    Spacer(Modifier.size(settings.chatAvatarSizeDp))
                } else if (!isUser) {
                    ChatMessageSideAvatar(
                        message = message,
                        loading = loading,
                        model = model,
                        assistant = assistant,
                        userAvatar = settings.userAvatar,
                        userNickname = userNickname,
                    )
                }
                Box(
                    modifier = Modifier.weight(1f, fill = false),
                    contentAlignment = if (isUser) Alignment.TopEnd else Alignment.TopStart,
                ) {
                    messageBody()
                }
                if (isUser && !drawSideAvatar) {
                    Spacer(Modifier.size(settings.chatAvatarSizeDp))
                } else if (isUser) {
                    ChatMessageSideAvatar(
                        message = message,
                        loading = loading,
                        model = model,
                        assistant = assistant,
                        userAvatar = settings.userAvatar,
                        userNickname = userNickname,
                    )
                }
            }
        } else {
            messageBody()
        }

        val showActions = if (lastMessage) {
            !loading
        } else {
            message.parts.isEmptyUIMessage().not()
        }

        val motionScheme = MaterialTheme.motionScheme
        AnimatedVisibility(
            visible = showActions,
            enter = slideInVertically(motionScheme.defaultSpatialSpec()) { it / 2 } +
                fadeIn(motionScheme.defaultEffectsSpec()),
            exit = slideOutVertically(motionScheme.fastSpatialSpec()) { it / 2 } +
                fadeOut(motionScheme.fastEffectsSpec())
        ) {
            Column(
                modifier = Modifier
                    .animateContentSize()
                    .then(insetModifier)
            ) {
                ChatMessageActionButtons(
                    message = message,
                    node = node,
                    onUpdate = onUpdate,
                    showTime = timePosition == MessageTimePosition.BELOW,
                )
            }
        }

        EditedFilesList(
            parts = message.parts,
            assistant = assistant,
        )

        ProvideTextStyle(textStyle) {
            // 召回入口和用量并排：都是"这一轮发生了什么"的补充信息，摆在一起不另占一行
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChatMessageRecallLine(
                    message = message,
                    assistant = assistant,
                    onEntryForgotten = onRecallEntryForgotten,
                )
                // 小猫屋：上下文/缓存/用量藏进长按弹窗
            }
        }

    }
    if (showActionsSheet) {
        ChatMessageActionsSheet(
            message = message,
            onEdit = onEdit,
            onDelete = onDelete,
            onShare = onShare,
            onFork = onFork,
            model = model,
            onSelectAndCopy = {
                showSelectCopySheet = true
            },
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite,
            onWebViewPreview = {
                val textContent = message.parts
                    .filterIsInstance<UIMessagePart.Text>()
                    .joinToString("\n\n") { it.text }
                    .trim()
                if (textContent.isNotBlank()) {
                    val htmlContent = buildMarkdownPreviewHtml(
                        context = context,
                        markdown = textContent,
                        colorScheme = colorScheme
                    )
                    val contentId = WebViewContentCache.store(context.cacheDir, htmlContent)
                    navController.navigate(Screen.WebView(contentId = contentId))
                }
            },
            onCopy = { context.copyMessageToClipboard(message) },
            // 主动消息没有对应的提问，不能重新生成
            onRegenerate = if (message.isProactive) null else ({
                if (message.role == MessageRole.USER) showRegenerateConfirm = true else onRegenerate()
            }),
            onTranslate = if (onTranslate != null) ({ showTranslateDialog = true }) else null,
            onDismissRequest = {
                showActionsSheet = false
            }
        )
    }

    if (showTranslateDialog && onTranslate != null) {
        LanguageSelectionDialog(
            onLanguageSelected = { language ->
                showTranslateDialog = false
                onTranslate(message, language)
            },
            onClearTranslation = {
                showTranslateDialog = false
                onClearTranslation(message)
            },
            onDismissRequest = { showTranslateDialog = false },
        )
    }

    RikkaConfirmDialog(
        show = showRegenerateConfirm,
        title = stringResource(R.string.regenerate),
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
            showRegenerateConfirm = false
            onRegenerate()
        },
        onDismiss = { showRegenerateConfirm = false },
        text = { Text(stringResource(R.string.regenerate_confirm_message)) }
    )

    if (showSelectCopySheet) {
        ChatMessageCopySheet(
            message = message,
            onDismissRequest = {
                showSelectCopySheet = false
            }
        )
    }
}

// 思考链折叠时默认保留的尾部步骤数
private const val COLLAPSED_VISIBLE_STEPS = 2

@OptIn(FlowPreview::class)
@Composable
private fun MessagePartsBlock(
    assistant: Assistant?,
    role: MessageRole,
    model: Model?,
    parts: List<UIMessagePart>,
    annotations: List<UIMessageAnnotation>,
    loading: Boolean,
    onToolApproval: ((toolCallId: String, approved: Boolean, reason: String) -> Unit)? = null,
    onToolAnswer: ((toolCallId: String, answer: String) -> Unit)? = null,
    onUserMessageClick: (() -> Unit)? = null,
    /** 小猫屋：时间放在气泡内右下角时的文字，只放进最后一个文字气泡 */
    insideTime: String? = null,
) {
    val lastTextIndex = remember(parts) { parts.indexOfLast { it is UIMessagePart.Text } }
    val context = LocalContext.current
    // 消息输出HapticFeedback
    val hapticFeedback = LocalHapticFeedback.current
    val settings = LocalSettings.current
    val partsState by rememberUpdatedState(parts)

    val handleClickCitation: (String) -> Unit = remember {
        handler@{ citationId ->
            partsState.forEach { part ->
                if (part is UIMessagePart.Tool && part.toolName == "search_web" && part.isExecuted) {
                    val outputText = part.output.filterIsInstance<UIMessagePart.Text>().joinToString("\n") { it.text }
                    val items =
                        runCatching { JsonInstant.parseToJsonElement(outputText).jsonObject["items"]?.jsonArray }.getOrNull()
                            ?: return@forEach
                    items.forEach { item ->
                        val id = item.jsonObject["id"]?.jsonPrimitive?.content ?: return@forEach
                        val url = item.jsonObject["url"]?.jsonPrimitive?.content ?: return@forEach
                        if (citationId == id) {
                            context.openUrl(url)
                            return@handler
                        }
                    }
                }
            }
        }
    }
    LaunchedEffect(settings.displaySetting) {
        snapshotFlow { partsState }
            .debounce(50.milliseconds)
            .collect { parts ->
                if (parts.isNotEmpty() && loading && settings.displaySetting.enableMessageGenerationHapticEffect) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                }
            }
    }

    // Render parts in original order (group thinking/tool as chain-of-thought)
    val groupedParts = remember(parts) { parts.groupMessageParts() }
    groupedParts.fastForEach { block ->
        when (block) {
            is MessagePartBlock.ThinkingBlock -> {
                if (block.steps.isNotEmpty()) {
                    val isReasoningOnlyBlock = block.steps.fastAll { it is ThinkingStep.ReasoningStep }
                    // 等待审批的工具不能折叠起来，否则用户看不到审批按钮，这一轮会一直卡在等待审批
                    val firstPendingIndex = block.steps.indexOfFirst { it is ThinkingStep.ToolStep && it.tool.isPending }
                    val pendingStepCount = if (firstPendingIndex == -1) 0 else block.steps.size - firstPendingIndex
                    val chainOfThoughtStyle = settings.displaySetting.chainOfThoughtStyle
                    // 只有一个步骤时摘要和步骤本身说的是同一件事，直接显示步骤，省得点两次
                    val isSingleStep = block.steps.size == 1
                    // 文本样式默认整组收成一行摘要，只露出等待审批的步骤
                    val collapsedVisibleCount = when (chainOfThoughtStyle) {
                        ChainOfThoughtStyle.CARD -> maxOf(COLLAPSED_VISIBLE_STEPS, pendingStepCount)
                        ChainOfThoughtStyle.TEXT -> if (isSingleStep) 1 else pendingStepCount
                    }
                    ChainOfThought(
                        modifier = Modifier.animateContentSize(),
                        steps = block.steps,
                        collapsedVisibleCount = collapsedVisibleCount,
                        collapsedAdaptiveWidth = isReasoningOnlyBlock,
                        style = chainOfThoughtStyle,
                        collapsedSummary = if (isSingleStep) {
                            null
                        } else {
                            { ThinkingStepsSummary(steps = block.steps, loading = loading) }
                        },
                        cardColors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = settings.displaySetting.bubbleOpacity),
                        ),
                    ) { step ->
                        when (step) {
                            is ThinkingStep.ReasoningStep -> {
                                key(step.reasoning.createdAt) {
                                    ChatMessageReasoningStep(
                                        reasoning = step.reasoning,
                                        model = model,
                                        assistant = assistant,
                                        collapsedAdaptiveWidth = isReasoningOnlyBlock,
                                    )
                                }
                            }

                            is ThinkingStep.ToolStep -> {
                                key(step.tool.toolCallId.ifBlank { step.hashCode().toString() }) {
                                    ChatMessageToolStep(
                                        tool = step.tool,
                                        loading = loading && !step.tool.isExecuted,
                                        assistant = assistant,
                                        onToolApproval = onToolApproval,
                                        onToolAnswer = onToolAnswer,
                                    )
                                }
                            }

                            is ThinkingStep.ServerToolStep -> {
                                key(step.tool.toolCallId.ifBlank { step.hashCode().toString() }) {
                                    ChatMessageServerToolStep(tool = step.tool)
                                }
                            }

                            is ThinkingStep.NoticeStep -> ChatMessageNoticeStep(notice = step.notice)
                        }
                    }
                }
            }

            is MessagePartBlock.ChartBlock -> key(block.index) {
                val spec = remember(block.tool.input) { ChartSpec.fromJson(block.tool.inputAsJson()) }
                spec?.let { ChartCard(spec = it) }
            }

            is MessagePartBlock.ContentBlock -> key(block.index) {
                when (val part = block.part) {
                    is UIMessagePart.Text -> {
                        // 只有正在生成的最后一段文字可能停在没写完的语法上
                        val streamingText = loading && block.index == parts.lastIndex
                        val textContent = @Composable {
                            if (role == MessageRole.USER) {
                                WithBubbleAvatar {
                                ChatMessageBubble(
                                    role = role,
                                    text = part.text,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = settings.displaySetting.bubbleOpacity),
                                    onClick = { onUserMessageClick?.invoke() },
                                    trailingTime = insideTime.takeIf { block.index == lastTextIndex },
                                    // 用户气泡不占满整行，和助手的回复错开
                                    modifier = Modifier
                                        .padding(start = 24.dp)
                                        .animateContentSize(),
                                ) {
                                    MarkdownBlock(
                                        content = part.text.replaceRegexes(
                                            assistant = assistant,
                                            scope = AssistantAffectScope.USER,
                                            visual = true,
                                        ),
                                        onClickCitation = handleClickCitation
                                    )
                                }
                                }
                            } else {
                                if (settings.displaySetting.showAssistantBubble) {
                                    val content = part.text.replaceRegexes(
                                        assistant = assistant,
                                        scope = AssistantAffectScope.ASSISTANT,
                                        visual = true,
                                    )
                                    val splitByParagraph = settings.displaySetting.splitAssistantBubbleByParagraph
                                    // 拆成多个气泡只影响显示，消息本身还是一条
                                    val paragraphs = remember(content, splitByParagraph) {
                                        if (splitByParagraph) {
                                            splitMarkdownParagraphs(content).ifEmpty { listOf(content) }
                                        } else {
                                            listOf(content)
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        paragraphs.fastForEachIndexed { index, paragraph ->
                                            key(index) {
                                                WithBubbleAvatar {
                                                ChatMessageBubble(
                                                    role = role,
                                                    text = paragraph,
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = settings.displaySetting.bubbleOpacity),
                                                    modifier = Modifier.animateContentSize(),
                                                    trailingTime = insideTime.takeIf {
                                                        block.index == lastTextIndex && index == paragraphs.lastIndex
                                                    },
                                                ) {
                                                    MarkdownBlock(
                                                        content = paragraph,
                                                        streaming = streamingText && index == paragraphs.lastIndex,
                                                        onClickCitation = handleClickCitation,
                                                    )
                                                }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    MarkdownBlock(
                                        content = part.text.replaceRegexes(
                                            assistant = assistant,
                                            scope = AssistantAffectScope.ASSISTANT,
                                            visual = true,
                                        ),
                                        streaming = streamingText,
                                        onClickCitation = handleClickCitation,
                                        modifier = Modifier
                                            .animateContentSize()
                                    )
                                }
                            }
                        }

                        // Markdown 由 BetterText 渲染，要用它自己的选择容器；生成中也可以选择
                        SelectableContent {
                            textContent()
                        }
                    }

                    is UIMessagePart.Video -> {
                        ChatMessageMediaTile(
                            icon = HugeIcons.Video01,
                            onClick = { context.openLocalFile(part.url) },
                        )
                    }

                    is UIMessagePart.Audio -> {
                        ChatMessageMediaTile(
                            icon = HugeIcons.MusicNote03,
                            onClick = { context.openLocalFile(part.url) },
                        )
                    }

                    is UIMessagePart.Image -> {
                        val isImageLoading =
                            part.url.isBlank() || part.url.matches(Regex("^data:image/[^;]*;base64,\\s*$"))
                        if (isImageLoading) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(MaterialTheme.shapes.large)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .shimmer(isLoading = true)
                            )
                        } else {
                            ZoomableAsyncImage(
                                model = part.url,
                                contentDescription = null,
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.large)
                                    .height(72.dp)
                            )
                        }
                    }

                    is UIMessagePart.Document -> {
                        ChatMessageFileChip(
                            text = part.fileName,
                            onClick = { context.openLocalFile(part.url) },
                            icon = {
                                when (part.mime) {
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> {
                                        Icon(
                                            painter = painterResource(R.drawable.docx),
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    "application/pdf" -> {
                                        Icon(
                                            painter = painterResource(R.drawable.pdf),
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    else -> {
                                        Icon(
                                            imageVector = HugeIcons.File02,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            },
                        )
                    }

                    else -> {
                        // Skip unknown part types (e.g., deprecated ToolCall, ToolResult, Search)
                    }
                }
            }
        }
    }

    // Annotations (always rendered at the end)
    if (annotations.isNotEmpty()) {
        ChatMessageCitations(annotations = annotations)
    }
}

private val BubbleCorner = 24.dp
private val BubbleTailCorner = 6.dp
private val BubblePressedCorner = 12.dp

/**
 * 消息气泡：大圆角，靠头像一侧的顶角收紧；可点击时按下其余圆角也跟着收紧
 */
@Composable
private fun ChatMessageBubble(
    role: MessageRole,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    text: String? = null,
    trailingTime: String? = null,
    content: @Composable () -> Unit,
) {
    val displaySetting = LocalSettings.current.displaySetting
    val interactionSource = remember { MutableInteractionSource() }
    val pressProgress by animatePressProgress(interactionSource)
    val (baseCorner, tailCorner) = when (displaySetting.bubbleShape) {
        BubbleShape.ROUNDED -> BubbleCorner to BubbleTailCorner
        BubbleShape.WECHAT -> 6.dp to 6.dp
        BubbleShape.QQ -> 20.dp to 20.dp
        BubbleShape.SQUARE -> 2.dp to 2.dp
    }
    val corner = lerp(baseCorner, minOf(baseCorner, BubblePressedCorner), pressProgress)
    val shape = if (role == MessageRole.USER) {
        RoundedCornerShape(topStart = corner, topEnd = tailCorner, bottomEnd = corner, bottomStart = corner)
    } else {
        RoundedCornerShape(topStart = tailCorner, topEnd = corner, bottomEnd = corner, bottomStart = corner)
    }
    val contentColor = contentColorFor(color)
    BoxWithConstraints {
        // 小猫屋：纯文字的气泡按最长一行收窄，最宽到 78%，像微信 QQ；含代码、表格、公式、图片的保持原宽
        val textStyle = LocalTextStyle.current
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val compactWidth = if (displaySetting.compactBubble && text != null && text.isSimpleBubbleText()) {
            val plain = remember(text) { text.toBubbleMeasureText() }
            val timeStyle = MaterialTheme.typography.labelSmall
            val measured = remember(plain, textStyle, density, trailingTime, timeStyle) {
                with(density) {
                    val textWidth = measurer.measure(plain, textStyle).size.width.toDp()
                    // 时间在气泡里时，气泡至少要放得下时间
                    val timeWidth = if (trailingTime != null) {
                        measurer.measure(trailingTime, timeStyle).size.width.toDp() + 8.dp
                    } else {
                        0.dp
                    }
                    maxOf(textWidth, timeWidth)
                }
            }
            // 左右内边距 10dp + Markdown 自带 4dp，再留一点余量给加粗等
            (measured + 28.dp + 6.dp).coerceAtMost(maxWidth * 0.78f)
        } else {
            null
        }
        Box(
            modifier = modifier
                .then(if (compactWidth != null) Modifier.width(compactWidth) else Modifier)
                .clipDrawing(shape)
                .background(color)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(interactionSource = interactionSource, indication = ripple(), onClick = onClick)
                    } else {
                        Modifier
                    },
                )
                // MarkdownBlock 自带 4dp 的水平内边距
                .padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                if (trailingTime != null) {
                    Column {
                        content()
                        Text(
                            text = trailingTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.6f),
                            maxLines = 1,
                            modifier = Modifier
                                .align(Alignment.End)
                                .padding(horizontal = 4.dp),
                        )
                    }
                } else {
                    content()
                }
            }
        }
    }
}

private val ComplexBubbleMarkers = listOf("```", "|", "$$", "![", "<", "\\[", "~~~")

private fun String.isSimpleBubbleText(): Boolean =
    ComplexBubbleMarkers.none { contains(it) } && lines().none { it.trimStart().startsWith("#") }

// 去掉常见的行内 Markdown 记号，只留看得见的字，用来量宽度
private fun String.toBubbleMeasureText(): String =
    replace(Regex("\\[([^\\]]*)\\]\\([^)]*\\)"), "$1")
        .replace(Regex("[*_`]"), "")
        .lines()
        .joinToString("\n") { it.trimEnd() }

/**
 * 只裁剪绘制内容，不像 [clip] 那样把形状设成图层轮廓。
 *
 * 四个角半径不同时图层轮廓是 Path，Compose 判断触摸点是否落在轮廓内时用 Path 求交，
 * 坐标超过 8192px 后 float 精度不够，求交结果为空，长消息下半部分（例如展开的长代码块）就收不到触摸了。
 */
private fun Modifier.clipDrawing(shape: Shape): Modifier = drawWithCache {
    val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    onDrawWithContent {
        clipPath(path) { this@onDrawWithContent.drawContent() }
    }
}

@Composable
private fun ChatMessageCitations(annotations: List<UIMessageAnnotation>) {
    var expand by remember { mutableStateOf(false) }
    val urls = remember(annotations) {
        annotations.map { annotation ->
            when (annotation) {
                is UIMessageAnnotation.UrlCitation -> annotation.url
            }
        }
    }
    Column(
        modifier = Modifier.animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ChatMessageFileChip(
            text = stringResource(R.string.citations_count, annotations.size),
            onClick = { expand = !expand },
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            icon = { FaviconRow(urls = urls, size = 18.dp) },
        )
        if (expand) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                ProvideTextStyle(
                    MaterialTheme.typography.labelMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        annotations.fastForEachIndexed { index, annotation ->
                            when (annotation) {
                                is UIMessageAnnotation.UrlCitation -> {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Favicon(annotation.url, modifier = Modifier.size(20.dp))
                                        Text(
                                            text = buildAnnotatedString {
                                                append("${index + 1}. ")
                                                withLink(LinkAnnotation.Url(annotation.url)) {
                                                    append(annotation.title.urlDecode())
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
