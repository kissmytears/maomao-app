package me.rerere.rikkahub.ui.pages.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.datetime.toJavaLocalDateTime
import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.ai.MemoryBlock
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.CompressionArchiveEntry
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.MemoryFile
import me.rerere.rikkahub.data.model.archiveText
import me.rerere.rikkahub.data.model.compressionArchives
import me.rerere.rikkahub.data.model.getAssistantOf
import me.rerere.rikkahub.data.repository.MemoryRepository
import me.rerere.rikkahub.data.repository.memoryId
import me.rerere.rikkahub.service.ChatService
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.richtext.MarkdownBlock
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.ui.toast.ToastType
import org.koin.compose.koinInject
import java.time.format.DateTimeFormatter
import kotlin.uuid.Uuid

/*
 * 小猫屋：压缩存档。
 *
 * 压缩从来不删原消息：检查点只是插在原文后面的一个节点。所以存档不另外存，
 * 直接从会话里按检查点切段（见 Conversation.compressionArchives）。
 * 这里只读原文；摘要可以改，改的是检查点本身。
 */

private val ArchiveDateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy年M月d日 HH:mm")
private val ArchiveMessageTimeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("M月d日 HH:mm")

private const val SUMMARY_MISSING = "这次的摘要已经整理进记忆、找不到全文了。被压缩的原文都还在下面。"

/** 读一次会话；[reloadKey] 变了就重读（改完摘要之后） */
@Composable
private fun rememberArchiveConversation(conversationId: String, reloadKey: Int): Conversation? {
    val chatService: ChatService = koinInject()
    val id = remember(conversationId) { runCatching { Uuid.parse(conversationId) }.getOrNull() }
    val conversation by produceState<Conversation?>(initialValue = null, id, reloadKey) {
        value = id?.let { runCatching { chatService.getConversation(it) }.getOrNull() }
    }
    return conversation
}

/** 摘要全文：检查点上有就直接用；开了记忆的老检查点只有块名，去块文件里找，找不到返回 null */
@Composable
private fun rememberArchiveSummary(conversation: Conversation, entry: CompressionArchiveEntry): String? {
    val memoryRepository: MemoryRepository = koinInject()
    val settingsStore: SettingsStore = koinInject()
    val summary by produceState(initialValue = entry.summary, entry.summary, entry.blockName) {
        if (entry.summary != null) {
            value = entry.summary
            return@produceState
        }
        val name = entry.blockName ?: return@produceState
        value = runCatching {
            val memoryId = settingsStore.settingsFlow.value.getAssistantOf(conversation).memoryId
            memoryRepository.getFile(memoryId, MemoryFile.blockPathOf(name))
                ?.let { MemoryBlock.parse(it) }
                ?.summary
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }
    return summary
}

private fun UIMessage.archiveTime(): String = createdAt.toJavaLocalDateTime().format(ArchiveMessageTimeFormat)

private fun CompressionArchiveEntry.dateText(): String =
    checkpoint.createdAt.toJavaLocalDateTime().format(ArchiveDateFormat)

@Composable
fun CompressionArchivePage(conversationId: String) {
    val navController = LocalNavController.current
    val conversation = rememberArchiveConversation(conversationId, reloadKey = 0)
    val entries = remember(conversation) { conversation?.compressionArchives()?.asReversed().orEmpty() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("压缩存档") },
                navigationIcon = { BackButton() },
            )
        },
    ) { contentPadding ->
        when {
            conversation == null -> Unit
            entries.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "这个对话还没有压缩过",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text(
                        text = "压缩不会删掉原来的聊天，每一次压缩的原文都在这里，点开就能看。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                items(entries, key = { it.checkpointNodeId.toString() }) { entry ->
                    ArchiveRow(
                        conversation = conversation,
                        entry = entry,
                        onClick = {
                            navController.navigate(
                                Screen.CompressionArchiveDetail(
                                    conversationId = conversationId,
                                    checkpointNodeId = entry.checkpointNodeId.toString(),
                                )
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchiveRow(conversation: Conversation, entry: CompressionArchiveEntry, onClick: () -> Unit) {
    val summary = rememberArchiveSummary(conversation, entry)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.dateText(),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "第 ${entry.number} 次 · ${entry.messages.size} 条原文",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = summary?.replace(Regex("""\s+"""), " ")?.trim() ?: SUMMARY_MISSING,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun CompressionArchiveDetailPage(conversationId: String, checkpointNodeId: String) {
    val chatService: ChatService = koinInject()
    val toaster = LocalToaster.current
    val scope = rememberCoroutineScope()
    var reloadKey by remember { mutableIntStateOf(0) }
    val conversation = rememberArchiveConversation(conversationId, reloadKey)
    val entry = remember(conversation, checkpointNodeId) {
        conversation?.compressionArchives()?.firstOrNull { it.checkpointNodeId.toString() == checkpointNodeId }
    }
    var editing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(entry?.let { "前情提要 · ${it.dateText()}" } ?: "前情提要") },
                navigationIcon = { BackButton() },
            )
        },
    ) { contentPadding ->
        if (conversation == null) return@Scaffold
        if (entry == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "找不到这次压缩了，可能摘要已经被删掉",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }
        val summary = rememberArchiveSummary(conversation, entry)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 摘要：唯一能改的地方
            item(key = "summary") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "前情提要（哥哥之后看到的就是这段）",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                        if (editing) {
                            OutlinedTextField(
                                value = draft,
                                onValueChange = { draft = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 160.dp)
                                    .padding(end = 8.dp),
                                enabled = !saving,
                            )
                        } else {
                            Box(modifier = Modifier.padding(end = 8.dp)) {
                                if (summary != null) {
                                    MarkdownBlock(content = summary)
                                } else {
                                    Text(SUMMARY_MISSING, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            if (editing) {
                                TextButton(onClick = { editing = false }, enabled = !saving) {
                                    Text("取消")
                                }
                                TextButton(
                                    enabled = !saving && draft.isNotBlank(),
                                    onClick = {
                                        saving = true
                                        scope.launch {
                                            runCatching {
                                                chatService.updateCheckpointSummary(
                                                    conversationId = conversation.id,
                                                    checkpointNodeId = entry.checkpointNodeId,
                                                    summary = draft,
                                                )
                                            }.onSuccess {
                                                editing = false
                                                reloadKey++
                                                toaster.show("前情提要改好啦")
                                            }.onFailure {
                                                toaster.show("保存失败：${it.message}", type = ToastType.Error)
                                            }
                                            saving = false
                                        }
                                    },
                                ) {
                                    Text("保存")
                                }
                            } else {
                                TextButton(onClick = {
                                    draft = summary.orEmpty()
                                    editing = true
                                }) {
                                    Text("编辑摘要")
                                }
                            }
                        }
                    }
                }
            }

            item(key = "originals-title") {
                Text(
                    text = "这次压缩的原文（${entry.messages.size} 条，只读）",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            if (entry.messages.isEmpty()) {
                item(key = "originals-empty") {
                    Text(
                        text = "这一段没有留下原文（可能之前被手动删掉了）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            items(entry.messages, key = { it.id.toString() }) { message ->
                ArchiveMessageBlock(message)
            }
        }
    }
}

@Composable
private fun ArchiveMessageBlock(message: UIMessage) {
    val isUser = message.role == MessageRole.USER
    val label = when (message.role) {
        MessageRole.USER -> "小宝"
        MessageRole.ASSISTANT -> "哥哥"
        else -> message.role.name.lowercase()
    }
    val text = remember(message) { message.archiveText() }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isUser) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = message.archiveTime(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
