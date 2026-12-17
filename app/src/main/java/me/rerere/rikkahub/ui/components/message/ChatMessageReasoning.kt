package me.rerere.rikkahub.ui.components.message

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import me.rerere.ai.provider.Model
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.AssistantAffectScope
import me.rerere.rikkahub.data.model.replaceRegexes
import me.rerere.rikkahub.ui.components.richtext.MarkdownBlock
import me.rerere.rikkahub.ui.components.richtext.SelectableContent
import me.rerere.rikkahub.data.datastore.ChainOfThoughtStyle
import me.rerere.rikkahub.ui.components.ui.ChainOfThoughtScope
import me.rerere.rikkahub.ui.components.ui.stepIconTint
import me.rerere.rikkahub.ui.components.ui.stepLabelColor
import me.rerere.rikkahub.ui.components.ui.stepLabelTextStyle
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.modifier.shimmer
import me.rerere.rikkahub.ui.theme.materialBorder
import me.rerere.rikkahub.ui.theme.materialCardElevation
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import me.rerere.rikkahub.utils.extractThinkingTitle
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

enum class ReasoningCardState(val expanded: Boolean) {
    Collapsed(false),
    Preview(true),
    Expanded(true),
}

@Stable
private class ReasoningState(
    val scrollState: ScrollState,
    initialDuration: Duration,
) {
    var expandState by mutableStateOf(ReasoningCardState.Collapsed)
    var duration by mutableStateOf(initialDuration)

    fun onExpandedChange(nextExpanded: Boolean, loading: Boolean) {
        expandState = if (loading) {
            if (nextExpanded) ReasoningCardState.Expanded else ReasoningCardState.Preview
        } else {
            if (nextExpanded) ReasoningCardState.Expanded else ReasoningCardState.Collapsed
        }
    }
}

@Composable
private fun rememberReasoningState(
    reasoning: UIMessagePart.Reasoning,
    previewWhileLoading: Boolean,
): Pair<ReasoningState, Boolean> {
    val settings = LocalSettings.current
    val loading = reasoning.finishedAt == null
    val scrollState = rememberScrollState()

    val state = remember(reasoning.createdAt) {
        ReasoningState(
            scrollState = scrollState,
            initialDuration = reasoning.finishedAt?.let { it - reasoning.createdAt }
                ?: (Clock.System.now() - reasoning.createdAt)
        )
    }

    LaunchedEffect(reasoning.reasoning, loading) {
        if (loading) {
            if (!state.expandState.expanded && settings.displaySetting.showThinkingContent && previewWhileLoading)
                state.expandState = ReasoningCardState.Preview
            scrollState.animateScrollTo(scrollState.maxValue)
        } else {
            if (state.expandState.expanded) {
                state.expandState = if (settings.displaySetting.autoCloseThinking)
                    ReasoningCardState.Collapsed
                else
                    ReasoningCardState.Expanded
            }
        }
    }

    LaunchedEffect(loading) {
        if (loading) {
            while (isActive) {
                state.duration = (reasoning.finishedAt ?: Clock.System.now()) - reasoning.createdAt
                delay(50)
            }
        }
    }

    return state to loading
}

@Composable
private fun ReasoningContent(
    reasoning: UIMessagePart.Reasoning,
    showTranslation: Boolean,
    assistant: Assistant?,
    expandState: ReasoningCardState,
    scrollState: ScrollState,
    fadeHeight: Float,
    loading: Boolean,
) {
    val isPreview = expandState == ReasoningCardState.Preview
    val fontSizeRatio = LocalSettings.current.displaySetting.fontSizeRatio
    val bodySmall = MaterialTheme.typography.bodySmall
    val reasoningTextStyle = bodySmall.copy(
        fontSize = bodySmall.fontSize * fontSizeRatio,
        lineHeight = bodySmall.lineHeight * fontSizeRatio,
        fontFamily = LocalTextStyle.current.fontFamily,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .let { contentModifier ->
                if (isPreview) {
                    contentModifier
                        .graphicsLayer { alpha = 0.99f }
                        .drawWithCache {
                            val brush = Brush.verticalGradient(
                                startY = 0f,
                                endY = size.height,
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    (fadeHeight / size.height) to Color.Black,
                                    (1 - fadeHeight / size.height) to Color.Black,
                                    1.0f to Color.Transparent
                                )
                            )
                            onDrawWithContent {
                                drawContent()
                                drawRect(
                                    brush = brush,
                                    size = Size(size.width, size.height),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                        }
                        .heightIn(max = 100.dp)
                        .verticalScroll(scrollState)
                } else {
                    contentModifier
                }
            }
    ) {
        val displayed = if (showTranslation) reasoning.translation ?: reasoning.reasoning else reasoning.reasoning
        val reasoningContent = @Composable {
            MarkdownBlock(
                content = displayed.replaceRegexes(
                    assistant = assistant,
                    scope = AssistantAffectScope.ASSISTANT,
                    visual = true,
                ),
                style = reasoningTextStyle,
                streaming = loading,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // Markdown 由 BetterText 渲染，要用它自己的选择容器；生成中也可以选择
        SelectableContent {
            reasoningContent()
        }
    }
}

@Composable
fun ChainOfThoughtScope.ChatMessageReasoningStep(
    reasoning: UIMessagePart.Reasoning,
    model: Model?,
    assistant: Assistant?,
    fadeHeight: Float = 64f,
    collapsedAdaptiveWidth: Boolean = false,
) {
    val displaySetting = LocalSettings.current.displaySetting
    val iconStyleId = ThinkingIconStyle.normalize(displaySetting.thinkingIconStyle)
    val displayMode = ThinkingDisplayMode.normalize(displaySetting.thinkingDisplayMode)
    val titleCard = displaySetting.thinkingTitleCard
    val showTimer = displaySetting.thinkingShowTimer
    // 卡片模式生成中自动预览；药丸/平铺默认收起，生成中也不自动展开
    val previewWhileLoading = displayMode == ThinkingDisplayMode.CARD
    val (state, loading) = rememberReasoningState(
        reasoning = reasoning,
        previewWhileLoading = previewWhileLoading,
    )
    val thinkingTitle = reasoning.reasoning.extractThinkingTitle()
    val showThinkingTitle = loading && thinkingTitle != null
    val chatFontFamily = LocalTextStyle.current.fontFamily
    // 默认看译文；只有翻译成功过才给切换入口
    var showTranslation by remember(reasoning.createdAt) { mutableStateOf(true) }
    val expanded = state.expandState == ReasoningCardState.Expanded
    val contentVisible = state.expandState != ReasoningCardState.Collapsed
    // 标题用家里的话，不照抄参考图的英文标题
    val headerTitle = when {
        showThinkingTitle -> thinkingTitle!!
        loading -> "他正在想"
        else -> "他想好了"
    }
    val secondsText = if (showTimer && state.duration > 0.seconds) {
        state.duration.toString(DurationUnit.SECONDS, 1)
    } else {
        null
    }
    val toggleTranslation: (@Composable () -> Unit)? =
        if (!loading && reasoning.translation != null) {
            {
                Text(
                    text = stringResource(
                        if (showTranslation) {
                            R.string.reasoning_translation_show_original
                        } else {
                            R.string.reasoning_translation_show_translation
                        }
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = chatFontFamily),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable { showTranslation = !showTranslation }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        } else {
            null
        }
    val content: @Composable () -> Unit = {
        ReasoningContent(
            reasoning = reasoning,
            showTranslation = showTranslation,
            assistant = assistant,
            expandState = state.expandState,
            scrollState = state.scrollState,
            fadeHeight = fadeHeight,
            loading = loading,
        )
    }

    if (displayMode == ThinkingDisplayMode.PILL) {
        // 小药丸：整颗胶囊点开合，内容在药丸下面展开；
        // 标题卡片开关打开时，药丸和内容一起套进一层卡片，展开跟着长
        val pillBody: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ThinkingPillHeader(
                    iconStyleId = iconStyleId,
                    title = headerTitle,
                    secondsText = secondsText,
                    loading = loading,
                    expanded = expanded,
                    onClick = { state.onExpandedChange(!expanded, loading && previewWhileLoading) },
                    titleStyle = stepLabelTextStyle.copy(fontFamily = chatFontFamily),
                    extra = toggleTranslation,
                )
                AnimatedVisibility(
                    visible = contentVisible,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        content()
                    }
                }
            }
        }
        if (titleCard) {
            Card(
                border = materialBorder(),
                elevation = materialCardElevation(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        .copy(alpha = displaySetting.bubbleOpacity),
                ),
                shape = RoundedCornerShape(20.dp),
            ) {
                Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    pillBody()
                }
            }
        } else {
            pillBody()
        }
        return
    }

    // 卡片 / 平铺：走原来的时间线步骤，只换图标和标题；
    // 标题卡片开关打开时，这一整步再套一层卡片（卡片模式里是卡中卡，宝宝选的才套）
    val stepBody: @Composable () -> Unit = {
        ControlledChainOfThoughtStep(
            expanded = expanded,
            // 不预览时，生成中收起就直接收起，而不是退回预览
            onExpandedChange = { state.onExpandedChange(it, loading && previewWhileLoading) },
            icon = {
                ThinkingChainIcon(
                    styleId = iconStyleId,
                    loading = loading,
                    expanded = expanded,
                    tint = stepIconTint(cardTint = MaterialTheme.colorScheme.secondary),
                    size = 16.dp,
                )
            },
            label = {
                if (showThinkingTitle) {
                    ReasoningTitle(
                        title = headerTitle,
                        style = stepLabelTextStyle.copy(fontFamily = chatFontFamily),
                        color = stepLabelColor(),
                    )
                } else {
                    Text(
                        text = headerTitle,
                        style = stepLabelTextStyle.copy(fontFamily = chatFontFamily),
                        color = stepLabelColor(),
                        modifier = Modifier.shimmer(isLoading = loading),
                    )
                }
            },
            extra = {
                if (secondsText != null || toggleTranslation != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (secondsText != null) {
                            Text(
                                text = secondsText,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = chatFontFamily),
                                color = stepLabelColor(),
                                modifier = Modifier.shimmer(isLoading = loading),
                            )
                        }
                        toggleTranslation?.invoke()
                    }
                }
            },
            collapsedAdaptiveWidth = collapsedAdaptiveWidth,
            contentVisible = contentVisible,
            content = content,
        )
    }
    if (titleCard) {
        Card(
            border = materialBorder(),
            elevation = materialCardElevation(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    .copy(alpha = displaySetting.bubbleOpacity),
            ),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.padding(vertical = 4.dp),
        ) {
            Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) {
                stepBody()
            }
        }
    } else {
        stepBody()
    }
}


@Composable
private fun ReasoningTitle(title: String, style: TextStyle, color: Color) {
    AnimatedContent(
        targetState = title,
        transitionSpec = {
            (slideInVertically { height -> height } + fadeIn()).togetherWith(
                slideOutVertically { height -> -height } + fadeOut()
            )
        }
    ) {
        Text(
            text = it,
            style = style,
            color = color,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .shimmer(true),
        )
    }
}
