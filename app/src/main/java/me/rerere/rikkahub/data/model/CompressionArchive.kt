package me.rerere.rikkahub.data.model

import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import kotlin.uuid.Uuid

/**
 * 压缩存档里的一条：一次压缩 = 一个检查点 + 它覆盖的那段原文。
 *
 * 不单独存：压缩从来不删原消息，检查点只是插在原文后面的一个节点，
 * 所以「上一个检查点之后、这个检查点之前」的节点就是这次压缩吃进去的原文，直接从会话里推出来。
 */
data class CompressionArchiveEntry(
    /** 第几次压缩，从 1 开始，按时间先后 */
    val number: Int,
    val checkpointNodeId: Uuid,
    val checkpoint: UIMessage,
    /** 能直接拿到的摘要全文；开了记忆的老检查点只有块名占位、也没另存时为 null，要去块文件里找 */
    val summary: String?,
    /** 检查点正文是块名占位时的块名，用来回记忆块文件里取摘要 */
    val blockName: String?,
    /** 这次压缩覆盖的原文（各节点当前选中的那条），不含检查点 */
    val messages: List<UIMessage>,
)

/** ChatService.compressedPlaceholder 写下的那一行：「[此处之前的对话已压缩｜块 xxx]」 */
private val CompressedPlaceholder = Regex("""^\[此处之前的对话已压缩｜块 (.+)]$""")

/** 检查点正文是块名占位时返回块名 */
fun compressedBlockNameOf(checkpointText: String): String? =
    CompressedPlaceholder.find(checkpointText.trim())?.groupValues?.get(1)?.trim()

/** 会话里的全部压缩，按时间先后；没压缩过时是空列表 */
fun Conversation.compressionArchives(): List<CompressionArchiveEntry> {
    val result = mutableListOf<CompressionArchiveEntry>()
    var segment = mutableListOf<UIMessage>()
    messageNodes.forEach { node ->
        val message = node.messages.getOrNull(node.selectIndex) ?: return@forEach
        if (message.isContextCheckpoint) {
            val text = message.toText().trim()
            val blockName = compressedBlockNameOf(text)
            val summary = when {
                // 占位的检查点：摘要在块文件里，另存过就用另存的
                blockName != null -> message.archivedSummary?.takeIf { it.isNotBlank() }
                // 普通检查点：用检查点正文，这样手动改过的摘要也看得到
                text.isNotEmpty() -> text
                else -> message.archivedSummary?.takeIf { it.isNotBlank() }
            }
            result += CompressionArchiveEntry(
                number = result.size + 1,
                checkpointNodeId = node.id,
                checkpoint = message,
                summary = summary,
                blockName = blockName,
                messages = segment,
            )
            segment = mutableListOf()
        } else if (!message.isNoticeOnly) {
            segment += message
        }
    }
    return result
}

/** 存档页里一条原文显示的文字：没有文字的消息用 [图片]、[工具：xxx] 这样的标记代替 */
fun UIMessage.archiveText(): String {
    val text = toText().trim()
    if (text.isNotEmpty()) return text
    return parts.mapNotNull { part ->
        when (part) {
            is UIMessagePart.Image -> "[图片]"
            is UIMessagePart.Video -> "[视频]"
            is UIMessagePart.Audio -> "[语音]"
            is UIMessagePart.Document -> "[文件]"
            is UIMessagePart.Tool -> "[工具：${part.toolName}]"
            else -> null
        }
    }.distinct().joinToString(" ").ifEmpty { "（空消息）" }
}
