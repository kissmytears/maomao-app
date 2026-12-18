package me.rerere.rikkahub.ui.pages.rooms

import me.rerere.rikkahub.ui.theme.materialContainer
import me.rerere.rikkahub.ui.theme.materialDialogShape
import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors
import me.rerere.rikkahub.ui.theme.materialSwitchColors
import me.rerere.rikkahub.ui.theme.materialTextButtonColors

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.files.FilesManager
import me.rerere.rikkahub.service.HimScheduleScheduler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.ai.backgroundTextGenerationParams
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.findModelById
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.rikkahub.data.model.DiaryEntry
import me.rerere.rikkahub.data.model.MomentComment
import me.rerere.rikkahub.data.model.MomentPost
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.cardSurface
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.uuid.Uuid

private fun fmtTime(ts: Long): String =
    SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(Date(ts))

/** 用现在陪你的是模型生成一段文字。没配模型/提供商时抛错，页面上明说。 */
internal suspend fun generateAsHim(
    settings: Settings,
    providerManager: ProviderManager,
    instruction: String,
): String {
    val assistant = settings.getCurrentAssistant()
    val model = settings.findModelById(assistant.chatModelId ?: settings.chatModelId)
        ?: throw IllegalStateException("还没选聊天模型，先去 API 里选一家")
    val provider = model.findProvider(settings.providers)
        ?: throw IllegalStateException("模型找不到提供商，检查 API 设置")
    val messages = buildList {
        if (assistant.systemPrompt.isNotBlank()) add(UIMessage.system(assistant.systemPrompt))
        add(UIMessage.user(instruction))
    }
    val result = providerManager.getProviderByType(provider).generateText(
        providerSetting = provider,
        messages = messages,
        params = backgroundTextGenerationParams(model, assistant.id),
    )
    return result.message.toText().trim()
}

/** 带一张图让他真看（查岗截图/电影当前帧）：缩到最长边 1280 转 JPEG data URI 走模型图片通道。
 * 模型不支持识图时提供商会报错/忽略，调用方明说，不假装看清。 */
internal suspend fun generateAsHimWithImage(
    settings: Settings,
    providerManager: ProviderManager,
    instruction: String,
    imageFile: java.io.File,
): String {
    val assistant = settings.getCurrentAssistant()
    val model = settings.findModelById(assistant.chatModelId ?: settings.chatModelId)
        ?: throw IllegalStateException("还没选聊天模型，先去 API 里选一家")
    val provider = model.findProvider(settings.providers)
        ?: throw IllegalStateException("模型找不到提供商，检查 API 设置")
    val bmp = android.graphics.BitmapFactory.decodeFile(imageFile.absolutePath)
        ?: throw IllegalStateException("这张图读不出来")
    val scale = 1280f / maxOf(bmp.width, bmp.height).coerceAtLeast(1)
    val scaled = if (scale < 1f) android.graphics.Bitmap.createScaledBitmap(
        bmp, (bmp.width * scale).toInt().coerceAtLeast(1), (bmp.height * scale).toInt().coerceAtLeast(1), true) else bmp
    val bytes = java.io.ByteArrayOutputStream().also {
        scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, it)
    }.toByteArray()
    val dataUri = "data:image/jpeg;base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
    val messages = buildList {
        if (assistant.systemPrompt.isNotBlank()) add(UIMessage.system(assistant.systemPrompt))
        add(UIMessage(role = MessageRole.USER, parts = listOf(
            UIMessagePart.Text(instruction), UIMessagePart.Image(dataUri))))
    }
    val result = providerManager.getProviderByType(provider).generateText(
        providerSetting = provider,
        messages = messages,
        params = backgroundTextGenerationParams(model, assistant.id),
    )
    return result.message.toText().trim()
}

@Composable
private fun RoomHeader(title: String, subtitle: String) {
    val nav = LocalNavController.current
    val spec = LocalCardStyle.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(colors = materialTextButtonColors(), onClick = { nav.popBackStack() }) { Text("‹ 返回") }
        Column {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = spec.titleFont)
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Spacer(Modifier.height(12.dp))
}

@Composable
fun DiaryPage() {
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val providerManager = koinInject<ProviderManager>()
    val scope = rememberCoroutineScope()
    val spec = LocalCardStyle.current
    val assistant = settings.getCurrentAssistant()
    var draft by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var openId by remember { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current

    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(14.dp))
        RoomHeader("日记", "你们的日记，他也会写 · 聊天里他也记得")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("允许他读日记（聊天里也看得见）", fontSize = 13.sp, modifier = Modifier.weight(1f))
            Switch(colors = materialSwitchColors(), checked = settings.diaryAiRead, onCheckedChange = { v ->
                scope.launch { store.update { it.copy(diaryAiRead = v) } }
            })
        }
        HimScheduleRow(
            label = "他每天主动写日记",
            schedule = settings.himDiarySchedule,
            onChange = { sch ->
                scope.launch { store.update { it.copy(himDiarySchedule = sch) } }
                HimScheduleScheduler.sync(context, HimScheduleScheduler.KIND_DIARY, sch)
            },
        )
        OutlinedTextField(colors = materialOutlinedTextFieldColors(), 
            value = draft, onValueChange = { draft = it },
            placeholder = { Text("写一篇今天的日记…") },
            modifier = Modifier.fillMaxWidth(), minLines = 2,
        )
        Row {
            TextButton(colors = materialTextButtonColors(), enabled = draft.isNotBlank() && !busy, onClick = {
                val entry = DiaryEntry(Uuid.random().toString(), "me", "", draft.trim(),
                    System.currentTimeMillis())
                draft = ""
                scope.launch { store.update { it.copy(diaryEntries = listOf(entry) + it.diaryEntries) } }
            }) { Text("存下") }
            TextButton(colors = materialTextButtonColors(), enabled = !busy, onClick = {
                busy = true; error = null
                scope.launch {
                    runCatching {
                        val recent = if (settings.diaryAiRead) settings.diaryEntries.take(3)
                            .joinToString("\n") { "- ${it.content.take(120)}" } else ""
                        val recentLetter = settings.letters.firstOrNull()?.content?.take(160) ?: ""
                        generateAsHim(settings, providerManager,
                            "你在写自己的私人日记，用第一人称、你的口吻，像真人写日记一样自然，" +
                            "可以写对她的心情和今天的小事。只输出日记正文，不要标题不要解释。" +
                            (if (recent.isNotBlank()) "\n最近的日记（参考，不要复述）：\n$recent" else "") +
                            if (recentLetter.isNotBlank()) "\n最近的信（参考，不要复述）：\n$recentLetter" else "")
                    }.onSuccess { text ->
                        val entry = DiaryEntry(Uuid.random().toString(), "him", "", text,
                            System.currentTimeMillis())
                        store.update { it.copy(diaryEntries = listOf(entry) + it.diaryEntries) }
                    }.onFailure { error = it.message ?: "生成失败" }
                    busy = false
                }
            }) { Text(if (busy) "他正在写…" else "让他写一篇") }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(settings.diaryEntries, key = { it.id }) { entry ->
                Column(
                    Modifier.fillMaxWidth()
                        .cardSurface(spec, RoundedCornerShape(spec.corner))
                        .clickable { openId = if (openId == entry.id) null else entry.id }
                        .padding(16.dp)
                ) {
                    Text(
                        (if (entry.author == "him") assistant.name.ifBlank { "他" } else "我") +
                            " · " + fmtTime(entry.createdAt),
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (openId == entry.id) entry.content else entry.content.take(90),
                        fontSize = 14.sp, lineHeight = 21.sp,
                    )
                    TextButton(colors = materialTextButtonColors(), onClick = {
                        scope.launch {
                            store.update { s -> s.copy(diaryEntries = s.diaryEntries.filter { it.id != entry.id }) }
                        }
                    }) { Text("删除", fontSize = 12.sp) }
                }
            }
        }
    }
}

@Composable
fun MomentsPage() {
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val providerManager = koinInject<ProviderManager>()
    val scope = rememberCoroutineScope()
    val spec = LocalCardStyle.current
    val assistant = settings.getCurrentAssistant()
    var draft by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val nav = LocalNavController.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val filesManager = koinInject<FilesManager>()
    // 发动态选的图：先复制进 app 文件存 uri，发布时跟动态一起落库
    var pendingImages by remember { mutableStateOf<List<String>>(emptyList()) }
    var bigImage by remember { mutableStateOf<String?>(null) }
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(9)
    ) { picked ->
        if (picked.isNotEmpty()) scope.launch {
            val copied = runCatching { filesManager.createChatFilesByContents(picked) }
                .getOrDefault(picked)
            pendingImages = (pendingImages + copied.map { it.toString() }).take(9)
        }
    }

    fun updatePost(id: String, change: (MomentPost) -> MomentPost) {
        scope.launch {
            store.update { s -> s.copy(momentPosts = s.momentPosts.map { if (it.id == id) change(it) else it }) }
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(14.dp))
        RoomHeader("朋友圈", "他会发，也会评论你的 · 聊天里他也记得")
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(colors = materialTextButtonColors(), onClick = { nav.navigate(Screen.Album) }) {
                Text("朋友圈相簿 ›", fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("动态里的图都在相簿里", fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HimScheduleRow(
            label = "他每天主动发朋友圈",
            schedule = settings.himMomentSchedule,
            onChange = { sch ->
                scope.launch { store.update { it.copy(himMomentSchedule = sch) } }
                HimScheduleScheduler.sync(context, HimScheduleScheduler.KIND_MOMENT, sch)
            },
        )
        OutlinedTextField(colors = materialOutlinedTextFieldColors(), 
            value = draft, onValueChange = { draft = it },
            placeholder = { Text("发一条动态…") },
            modifier = Modifier.fillMaxWidth(), minLines = 2,
        )
        if (pendingImages.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pendingImages.forEach { uri ->
                    Box {
                        AsyncImage(uri, "要发的图",
                            Modifier.size(64.dp)
                                .cardSurface(spec, RoundedCornerShape(spec.corner),
                                    shadowScale = 0.4f),
                            contentScale = ContentScale.Crop)
                        Text("✕", fontSize = 11.sp, color = spec.accent,
                            modifier = Modifier.align(Alignment.TopEnd)
                                .clickable { pendingImages = pendingImages - uri }
                                .padding(4.dp))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        Row {
            TextButton(colors = materialTextButtonColors(), onClick = {
                imagePicker.launch(androidx.activity.result.PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) { Text("配图") }
            TextButton(colors = materialTextButtonColors(), enabled = (draft.isNotBlank() || pendingImages.isNotEmpty()) && !busy,
                onClick = {
                val post = MomentPost(Uuid.random().toString(), "me", draft.trim(),
                    System.currentTimeMillis(), images = pendingImages)
                draft = ""; pendingImages = emptyList()
                scope.launch { store.update { it.copy(momentPosts = listOf(post) + it.momentPosts) } }
            }) { Text("发布") }
            TextButton(colors = materialTextButtonColors(), enabled = !busy, onClick = {
                busy = true; error = null
                scope.launch {
                    runCatching {
                        generateAsHim(settings, providerManager,
                            "你想发一条自己的朋友圈：分享此刻的心情、身边的小事或者想对她说又不想直说的话。" +
                            "按你的人设写，口语、简短，不要加引号、不要 markdown、不要话题标签。只输出朋友圈正文。")
                    }.onSuccess { text ->
                        val post = MomentPost(Uuid.random().toString(), "him", text,
                            System.currentTimeMillis())
                        store.update { it.copy(momentPosts = listOf(post) + it.momentPosts) }
                    }.onFailure { error = it.message ?: "生成失败" }
                    busy = false
                }
            }) { Text(if (busy) "他正在想…" else "让他发一条") }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(settings.momentPosts, key = { it.id }) { post ->
                var commentDraft by remember(post.id) { mutableStateOf("") }
                Column(
                    Modifier.fillMaxWidth()
                        .cardSurface(spec, RoundedCornerShape(spec.corner))
                        .padding(16.dp)
                ) {
                    Text(
                        (if (post.author == "him") assistant.name.ifBlank { "他" } else "我") +
                            " · " + fmtTime(post.createdAt),
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    if (post.content.isNotBlank())
                        Text(post.content, fontSize = 14.sp, lineHeight = 21.sp)
                    if (post.images.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        MomentImageGrid(post.images) { bigImage = it }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(colors = materialTextButtonColors(), onClick = { updatePost(post.id) { it.copy(likedByMe = !it.likedByMe) } }) {
                            Text(if (post.likedByMe) "♥ 已赞" else "♡ 点赞", fontSize = 12.sp)
                        }
                        if (post.likedByHim) Text("他赞了", fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(colors = materialTextButtonColors(), enabled = !busy, onClick = {
                            busy = true; error = null
                            scope.launch {
                                runCatching {
                                    generateAsHim(settings, providerManager,
                                        "你在刷朋友圈，看到了她刚发的一条：「${post.content.take(200)}」。" +
                                        "按你的人设给她评论一句：口语、简短（30字内）。只输出评论正文。")
                                }.onSuccess { text ->
                                    updatePost(post.id) { p ->
                                        p.copy(
                                            likedByHim = true,
                                            comments = p.comments + MomentComment(
                                                Uuid.random().toString(), "him", text,
                                                System.currentTimeMillis()),
                                        )
                                    }
                                }.onFailure { error = it.message ?: "生成失败" }
                                busy = false
                            }
                        }) { Text("让他评论", fontSize = 12.sp) }
                    }
                    post.comments.forEach { c ->
                        Text(
                            (if (c.author == "him") assistant.name.ifBlank { "他" } else "我") +
                                "：" + c.content,
                            fontSize = 13.sp, lineHeight = 19.sp,
                            modifier = Modifier.padding(start = 8.dp, top = 4.dp),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(colors = materialOutlinedTextFieldColors(), 
                            value = commentDraft, onValueChange = { commentDraft = it },
                            placeholder = { Text("评论…", fontSize = 12.sp) },
                            modifier = Modifier.weight(1f), singleLine = true,
                        )
                        TextButton(colors = materialTextButtonColors(), enabled = commentDraft.isNotBlank(), onClick = {
                            val c = MomentComment(Uuid.random().toString(), "me",
                                commentDraft.trim(), System.currentTimeMillis())
                            commentDraft = ""
                            updatePost(post.id) { it.copy(comments = it.comments + c) }
                        }) { Text("发", fontSize = 12.sp) }
                    }
                }
            }
        }
    }
    bigImage?.let { uri ->
        AlertDialog(containerColor = materialContainer(), shape = materialDialogShape(), 
            onDismissRequest = { bigImage = null },
            title = { Text("朋友圈的图") },
            text = {
                AsyncImage(uri, "大图", Modifier.fillMaxWidth().aspectRatio(1f),
                    contentScale = ContentScale.Fit)
            },
            confirmButton = {
                TextButton(colors = materialTextButtonColors(), onClick = { bigImage = null }) { Text("关掉") }
            },
        )
    }
}

/** 动态配图网格：1 张大图，2~4 张两列，更多三列；点开看大图。 */
@Composable
internal fun MomentImageGrid(images: List<String>, onOpen: (String) -> Unit) {
    val spec = LocalCardStyle.current
    val columns = when {
        images.size == 1 -> 1
        images.size <= 4 -> 2
        else -> 3
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        images.chunked(columns).forEach { rowImages ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rowImages.forEach { uri ->
                    AsyncImage(uri, "动态配图",
                        Modifier.weight(1f)
                            .aspectRatio(if (columns == 1) 4f / 3f else 1f)
                            .cardSurface(spec, RoundedCornerShape(spec.corner),
                                shadowScale = 0.4f)
                            .clickable { onOpen(uri) },
                        contentScale = ContentScale.Crop)
                }
                repeat(columns - rowImages.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** 他主动定时的开关 + 时间（时:分步进）：改完立刻重排 WorkManager 周期任务。 */
@Composable
internal fun HimScheduleRow(
    label: String,
    schedule: me.rerere.rikkahub.data.model.HimSchedule,
    onChange: (me.rerere.rikkahub.data.model.HimSchedule) -> Unit,
) {
    val spec = LocalCardStyle.current
    Column(Modifier.fillMaxWidth()
        .cardSurface(spec, RoundedCornerShape(spec.corner), shadowScale = 0.5f)
        .padding(horizontal = 14.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, fontSize = 13.sp)
                Text("到点他自己写，不用你催；系统调度真机待验", fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(colors = materialSwitchColors(), checked = schedule.enabled,
                onCheckedChange = { onChange(schedule.copy(enabled = it)) })
        }
        if (schedule.enabled) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("每天", fontSize = 12.sp)
                TextButton(colors = materialTextButtonColors(), onClick = {
                    onChange(schedule.copy(hour = (schedule.hour + 23) % 24)) }) {
                    Text("−", fontSize = 14.sp) }
                Text("%02d".format(schedule.hour), fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold)
                TextButton(colors = materialTextButtonColors(), onClick = {
                    onChange(schedule.copy(hour = (schedule.hour + 1) % 24)) }) {
                    Text("＋", fontSize = 14.sp) }
                Text(":", fontSize = 14.sp)
                TextButton(colors = materialTextButtonColors(), onClick = {
                    onChange(schedule.copy(minute = (schedule.minute + 55) % 60)) }) {
                    Text("−", fontSize = 14.sp) }
                Text("%02d".format(schedule.minute), fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold)
                TextButton(colors = materialTextButtonColors(), onClick = {
                    onChange(schedule.copy(minute = (schedule.minute + 5) % 60)) }) {
                    Text("＋", fontSize = 14.sp) }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
}
