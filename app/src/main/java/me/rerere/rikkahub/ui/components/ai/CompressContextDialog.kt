package me.rerere.rikkahub.ui.components.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Add01
import me.rerere.hugeicons.stroke.Package01
import me.rerere.hugeicons.stroke.Remove01
import me.rerere.rikkahub.R
import me.rerere.rikkahub.ui.theme.materialContainer
import me.rerere.rikkahub.ui.theme.materialDialogShape
import me.rerere.rikkahub.ui.theme.materialTextButtonColors
import me.rerere.rikkahub.ui.theme.materialTonalIconButtonColors
import kotlin.math.ceil

/**
 * 行李箱弹窗（Nox/Echo 那种）：压缩或换窗口时自己选带走多少条。
 * 一整块小卡、无分割线；首尾片段、tokens 现算、哪些不带都摊开给宝宝看。
 * [switchWindow] 为真时是换窗口：确认后摘要+带走的条数进新窗口，
 * 还多一个「不带，直接开」。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompressContextDialog(
    messages: List<UIMessage> = emptyList(),
    switchWindow: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (additionalPrompt: String, carryCount: Int) -> Unit,
    onSkipCarry: (() -> Unit)? = null,
) {
    var additionalPrompt by remember { mutableStateOf("") }
    // 上一个检查点之后才是这次要处理的一段
    val segment = remember(messages) {
        val checkpoint = messages.indexOfLast { it.isContextCheckpoint }
        messages.drop(checkpoint + 1).filterNot { it.isContextCheckpoint }
    }
    var carryText by remember(segment.size) {
        mutableStateOf(minOf(25, segment.size).toString())
    }
    val carryCount = (carryText.toIntOrNull() ?: 0).coerceIn(0, segment.size)
    val carried = segment.takeLast(carryCount)
    val toCompress = segment.dropLast(carryCount)

    // 哪些不带：在要压的那段里数，thinking/工具/提醒都不进摘要原文和新窗口
    val thinkingCount = toCompress.sumOf { msg ->
        msg.parts.count { it is UIMessagePart.Reasoning }
    }
    val toolCount = toCompress.sumOf { msg ->
        msg.parts.count {
            it is UIMessagePart.Tool || it is UIMessagePart.ToolCall ||
                it is UIMessagePart.ToolResult || it is UIMessagePart.ServerTool
        }
    }
    val reminderCount = toCompress.sumOf { msg ->
        msg.parts.count { it is UIMessagePart.Notice } +
            msg.parts.filterIsInstance<UIMessagePart.Text>()
                .sumOf { Regex("<time_reminder>").findAll(it.text).count() }
    }
    val fileCount = toCompress.sumOf { msg ->
        msg.parts.count {
            it is UIMessagePart.Image || it is UIMessagePart.Video ||
                it is UIMessagePart.Audio || it is UIMessagePart.Document
        }
    }
    val carriedTokens = carried.sumOf { estimateTokens(it.plainText()) }
    val compressTokens = toCompress.sumOf { estimateTokens(it.plainText()) }
    val dateRange = if (segment.isEmpty()) "" else {
        val first = segment.first().createdAt.date
        val last = segment.last().createdAt.date
        if (first == last) "$first" else "$first ～ $last"
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = materialContainer(),
            shape = materialDialogShape(),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(HugeIcons.Package01, contentDescription = null)
                    Text(
                        text = "他的行李箱",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                Text(
                    text = buildString {
                        append("全部 ${segment.size} 条")
                        if (dateRange.isNotEmpty()) append(" · $dateRange")
                        append(
                            if (switchWindow) {
                                "\n装进箱子的原样带去新窗口，剩下的压成摘要；摘要和原文按日期存进他的存档。"
                            } else {
                                "\n装进箱子的原样留在摘要之后，剩下的压成摘要；摘要和原文按日期存进他的存档。"
                            }
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.chat_page_compress_keep_recent),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    FilledTonalIconButton(
                        colors = materialTonalIconButtonColors(),
                        onClick = { carryText = (carryCount - 5).coerceAtLeast(0).toString() },
                        enabled = carryCount > 0,
                    ) {
                        Icon(HugeIcons.Remove01, contentDescription = stringResource(R.string.compress_context_decrease))
                    }
                    BasicTextField(
                        value = carryText,
                        onValueChange = { input ->
                            val digits = input.filter { it.isDigit() }.take(4)
                            carryText = digits.trimStart('0').ifEmpty { digits.take(1) }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MaterialTheme.typography.titleMediumEmphasized.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .width(56.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .padding(vertical = 8.dp),
                    )
                    FilledTonalIconButton(
                        colors = materialTonalIconButtonColors(),
                        onClick = { carryText = (carryCount + 5).coerceAtMost(segment.size).toString() },
                        enabled = carryCount < segment.size,
                    ) {
                        Icon(HugeIcons.Add01, contentDescription = stringResource(R.string.compress_context_increase))
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 10, 25, 50, 100).filter { it <= segment.size }.forEach { n ->
                        CarryChip(label = if (n == 0) "只带摘要" else "$n 条", selected = carryCount == n) {
                            carryText = n.toString()
                        }
                    }
                    if (segment.isNotEmpty()) {
                        CarryChip(label = "全部 ${segment.size} 条", selected = carryCount == segment.size) {
                            carryText = segment.size.toString()
                        }
                    }
                }

                // 首尾片段：带走的第一条和最后一条长什么样
                val head = carried.firstOrNull() ?: toCompress.firstOrNull()
                val tail = carried.lastOrNull() ?: toCompress.lastOrNull()
                if (head != null) {
                    ExcerptLine(
                        label = "首",
                        message = head,
                    )
                }
                if (tail != null && tail !== head) {
                    ExcerptLine(
                        label = "尾",
                        message = tail,
                    )
                }

                Text(
                    text = "首尾片段就是箱子里的头和尾，确认前先看一眼。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "约 tokens：带走 $carriedTokens · 压掉 $compressTokens（现算的，估个大概）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "不会装入：thinking $thinkingCount · 工具 $toolCount · " +
                        "提醒 $reminderCount · 图片文件 $fileCount",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                BasicTextField(
                    value = additionalPrompt,
                    onValueChange = { additionalPrompt = it },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    decorationBox = { inner ->
                        Box {
                            if (additionalPrompt.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.chat_page_compress_additional_prompt_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            inner()
                        }
                    },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (switchWindow && onSkipCarry != null) {
                        TextButton(colors = materialTextButtonColors(), onClick = {
                            onSkipCarry()
                            onDismiss()
                        }) {
                            Text("什么都不带，直接开")
                        }
                    }
                    TextButton(colors = materialTextButtonColors(), onClick = onDismiss) {
                        Text(if (switchWindow) "查看旧窗口" else "先不压")
                    }
                    TextButton(colors = materialTextButtonColors(), onClick = {
                        onConfirm(additionalPrompt, carryCount)
                        onDismiss()
                    }) {
                        Text(if (switchWindow) "确认换窗" else "确认压缩")
                    }
                }
            }
        }
    }
}

@Composable
private fun CarryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                shape = RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ExcerptLine(label: String, message: UIMessage) {
    val who = if (message.role == MessageRole.USER) "宝宝" else "他"
    Text(
        text = "$label · $who：${message.plainText().replace("\n", " ").take(60)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

/** 只算说的话：thinking/工具/提醒不算进带走的 tokens。 */
private fun UIMessage.plainText(): String =
    parts.filterIsInstance<UIMessagePart.Text>()
        .joinToString("\n") { it.text }
        .replace(Regex("<time_reminder>.*?</time_reminder>", RegexOption.DOT_MATCHES_ALL), "")
        .trim()

/** 粗估 tokens：中文约 0.7 字一个，其余约 4 字一个。 */
private fun estimateTokens(text: String): Int {
    if (text.isEmpty()) return 0
    val cjk = text.count { it.code in 0x4E00..0x9FFF }
    val rest = text.length - cjk
    return ceil(cjk * 0.7 + rest / 4.0).toInt().coerceAtLeast(1)
}
