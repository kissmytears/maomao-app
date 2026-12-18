package me.rerere.rikkahub.ui.pages.rooms

import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors

import me.rerere.rikkahub.ui.theme.materialContainer
import me.rerere.rikkahub.ui.theme.materialDialogShape
import me.rerere.rikkahub.ui.theme.materialTextButtonColors

import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.rerere.ai.provider.ProviderManager
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.rikkahub.data.files.FilesManager
import me.rerere.rikkahub.data.model.AlbumPhoto
import me.rerere.rikkahub.data.model.LetterEntry
import me.rerere.rikkahub.data.model.MusicTrack
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.pages.desktop.wallpaperBrush
import me.rerere.rikkahub.ui.theme.CardMaterial
import me.rerere.rikkahub.ui.theme.CardTexture
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.cardStyleSpec
import me.rerere.rikkahub.ui.theme.cardSurface
import org.koin.compose.koinInject
import java.net.URLDecoder
import kotlin.uuid.Uuid

/**
 * 小屋剩余房间拆成独立小应用：信箱 / 音乐（一起听）/ 相册 / 共读 / 书房 /
 * 心情 / 查岗各自一页，桌面图标和小屋页都能进，不全塞一个小屋页。
 * 卡片统一套三套质感带阴影（LocalCardStyle + cardSurface）。
 */

/** Virgo 式返回：白圆钮里粗一点的左尖括号「<」，不要细箭头。 */
@Composable
internal fun VirgoBackButton(onClick: () -> Unit) {
    Box(Modifier.size(40.dp).shadow(6.dp, CircleShape)
        .background(Color.White, CircleShape).clickable { onClick() },
        contentAlignment = Alignment.Center) {
        Text("<", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2F36))
    }
}

@Composable
internal fun RoomAppHeader(title: String, subtitle: String, badge: String,
                           virgoBack: Boolean = false) {
    val nav = LocalNavController.current
    val spec = LocalCardStyle.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (virgoBack) {
            VirgoBackButton { nav.popBackStack() }
            Spacer(Modifier.size(12.dp))
        } else {
            TextButton(colors = materialTextButtonColors(), onClick = { nav.popBackStack() }) { Text("‹", fontSize = 26.sp, fontWeight = FontWeight.Light) }
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = spec.titleFont)
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(badge, fontSize = 10.sp, color = spec.accent,
            modifier = Modifier.cardSurface(spec, RoundedCornerShape(50), shadowScale = 0.4f)
                .padding(horizontal = 10.dp, vertical = 4.dp))
    }
    Spacer(Modifier.height(14.dp))
}

@Composable
internal fun RoomScaffold(title: String, subtitle: String, badge: String,
                          background: androidx.compose.ui.graphics.Brush? = null,
                          content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()
        .then(if (background != null) Modifier.background(background) else Modifier)
        .statusBarsPadding().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(14.dp))
        RoomAppHeader(title, subtitle, badge)
        content()
    }
}

@Composable
internal fun RoomCard(
    spec: me.rerere.rikkahub.ui.theme.CardStyleSpec? = null,
    content: @Composable () -> Unit,
) {
    val spec = spec ?: LocalCardStyle.current
    Column(Modifier.fillMaxWidth().cardSurface(spec, RoundedCornerShape(spec.corner)).padding(16.dp)) {
        content()
    }
}

/** 小屋页：小应用入口架子，增删排序走小应用库（真落库），点哪个进哪个独立页。 */
@Composable
fun CottagePage() {
    val nav = LocalNavController.current
    val spec = LocalCardStyle.current
    val settings = LocalSettings.current
    var showLibrary by remember { mutableStateOf(false) }
    val apps = visibleCottageApps(settings)
    fun screenOf(id: String): Screen = when (id) {
        "diary" -> Screen.Diary
        "moments" -> Screen.Moments
        "anniversary" -> Screen.Anniversary
        "letters" -> Screen.Letters
        "music" -> Screen.Music
        "album" -> Screen.Album
        "coread" -> Screen.CoRead
        "study" -> Screen.Study
        "mood" -> Screen.Mood
        "guard" -> Screen.Guard
        "movie" -> Screen.Movie
        "call" -> Screen.CallInvite
        "weather" -> Screen.Weather
        else -> Screen.Favorite
    }
    RoomScaffold("小屋", "每个房间都是独立小应用", "入口架") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text("小应用库", fontSize = 11.sp, color = spec.accent,
                modifier = Modifier.cardSurface(spec, RoundedCornerShape(50), shadowScale = 0.4f)
                    .clickable { showLibrary = true }
                    .padding(horizontal = 12.dp, vertical = 6.dp))
        }
        Spacer(Modifier.height(10.dp))
        if (apps.isEmpty()) {
            RoomCard {
                Text("架子空了，点右上角小应用库把应用加回来。", fontSize = 13.sp)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(apps, key = { it.id }) { app ->
                    Column(
                        Modifier.cardSurface(spec, RoundedCornerShape(spec.corner))
                            .clickable { nav.navigate(screenOf(app.id)) }
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(app.label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            fontFamily = spec.titleFont)
                        Spacer(Modifier.height(4.dp))
                        Text(app.sub, fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    if (showLibrary) {
        CottageAppLibrarySheet(onDismiss = { showLibrary = false })
    }
}

/** 信箱（真）：她写信存本地，他用当前模型回信，往来都落库。 */
@Composable
fun LettersPage() {
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val providerManager = koinInject<ProviderManager>()
    val scope = rememberCoroutineScope()
    val spec = LocalCardStyle.current
    val assistant = settings.getCurrentAssistant()
    var draft by remember { mutableStateOf("") }
    var busyId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    RoomScaffold("信箱", "写给他的信，他会回 · 聊天里他也记得", "互通") {
        OutlinedTextField(draft, { draft = it }, placeholder = { Text("写一封信…") },
            modifier = Modifier.fillMaxWidth(), minLines = 3, colors = materialOutlinedTextFieldColors())
        Row {
            TextButton(colors = materialTextButtonColors(), enabled = draft.isNotBlank(), onClick = {
                val letter = LetterEntry(Uuid.random().toString(), draft.trim(),
                    System.currentTimeMillis(), author = "me")
                draft = ""
                scope.launch { store.update { it.copy(letters = listOf(letter) + it.letters) } }
            }) { Text("寄出") }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(settings.letters, key = { it.id }) { letter ->
                val fromHim = letter.author == "him"
                Column(Modifier.fillMaxWidth()
                    .padding(start = if (fromHim) 0.dp else 28.dp, end = if (fromHim) 28.dp else 0.dp)
                    .cardSurface(spec, RoundedCornerShape(spec.corner)).padding(16.dp)) {
                    Text(if (fromHim) assistant.name.ifBlank { "他" } + " 的回信" else "我写的",
                        fontSize = 11.sp, color = spec.accent)
                    Spacer(Modifier.height(6.dp))
                    Text(letter.content, fontSize = 14.sp, lineHeight = 22.sp)
                    Row {
                        if (!fromHim) {
                            TextButton(colors = materialTextButtonColors(), enabled = busyId == null, onClick = {
                                busyId = letter.id; error = null
                                scope.launch {
                                    runCatching {
                                        generateAsHim(settings, providerManager,
                                            "她给你写了一封信：「${letter.content.take(800)}」\n" +
                                            (if (settings.diaryAiRead && settings.diaryEntries.isNotEmpty())
                                                "你们最近的日记你也看得见（参考，不要复述）：${settings.diaryEntries.take(2).joinToString("；") { it.content.take(100) }}\n" else "") +
                                            "请按你的人设给她回一封信：像真人写信一样自然亲近，" +
                                            "回应她信里说的事，不要复述原文，不要加标题和落款格式说明，只输出信的正文。")
                                    }.onSuccess { text ->
                                        val reply = LetterEntry(Uuid.random().toString(), text,
                                            System.currentTimeMillis(), author = "him",
                                            replyToId = letter.id)
                                        store.update { it.copy(letters = listOf(reply) + it.letters) }
                                    }.onFailure { error = it.message ?: "回信生成失败" }
                                    busyId = null
                                }
                            }) { Text(if (busyId == letter.id) "他正在回信…" else "让他回信", fontSize = 12.sp) }
                        }
                        TextButton(colors = materialTextButtonColors(), onClick = {
                            scope.launch {
                                store.update { s ->
                                    s.copy(letters = s.letters.filter { it.id != letter.id })
                                }
                            }
                        }) { Text("删除", fontSize = 12.sp) }
                    }
                }
            }
        }
    }
}

/** 相册（真落库）：选图复制进 app 文件存 uri，重启还在；可写说明、他留言。 */
@Composable
fun AlbumPage() {
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val providerManager = koinInject<ProviderManager>()
    val filesManager = koinInject<FilesManager>()
    val scope = rememberCoroutineScope()
    val spec = LocalCardStyle.current
    var selectedId by remember { mutableStateOf<String?>(null) }
    // 相册 / 朋友圈相簿两个页签：后者汇总所有动态配图
    var showMoments by remember { mutableStateOf(false) }
    var bigImage by remember { mutableStateOf<String?>(null) }
    val momentImages = settings.momentPosts.flatMap { post ->
        post.images.map { uri -> uri to post }
    }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { picked ->
        if (picked.isNotEmpty()) {
            scope.launch {
                val copied = runCatching { filesManager.createChatFilesByContents(picked) }
                    .getOrDefault(picked)
                val photos = copied.map {
                    AlbumPhoto(Uuid.random().toString(), it.toString(), "",
                        "", System.currentTimeMillis())
                }
                store.update { it.copy(albumPhotos = photos + it.albumPhotos) }
            }
        }
    }
    RoomScaffold("相册", "照片存进小屋，重启还在", "真 · 落库") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(false to "相册", true to "朋友圈相簿").forEach { (moments, label) ->
                Text(label, fontSize = 12.sp,
                    color = if (showMoments == moments) spec.accent
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (showMoments == moments) FontWeight.SemiBold
                        else FontWeight.Normal,
                    modifier = Modifier.cardSurface(spec, RoundedCornerShape(50),
                        shadowScale = if (showMoments == moments) 0.9f else 0.35f)
                        .clickable { showMoments = moments }
                        .padding(horizontal = 14.dp, vertical = 7.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        if (showMoments) {
            if (momentImages.isEmpty()) {
                RoomCard {
                    Text("朋友圈还没发过带图的动态，发了图就都收在这里。", fontSize = 13.sp)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(momentImages, key = { it.first + it.second.id }) { (uri, post) ->
                        Column {
                            AsyncImage(uri, "朋友圈的图",
                                Modifier.size(104.dp)
                                    .cardSurface(spec, RoundedCornerShape(spec.corner),
                                        shadowScale = 0.4f)
                                    .clickable { bigImage = uri },
                                contentScale = ContentScale.Crop)
                            Text(
                                (if (post.author == "him") "他发的" else "我发的") +
                                    if (post.content.isNotBlank())
                                        " · " + post.content.take(10) else "",
                                fontSize = 10.sp, maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            bigImage?.let { uri ->
                AlertDialog(containerColor = materialContainer(), shape = materialDialogShape(), 
                    onDismissRequest = { bigImage = null },
                    title = { Text("朋友圈的图") },
                    text = {
                        AsyncImage(uri, "大图", Modifier.fillMaxWidth().height(320.dp),
                            contentScale = ContentScale.Fit)
                    },
                    confirmButton = {
                        TextButton(colors = materialTextButtonColors(), onClick = { bigImage = null }) { Text("关掉") }
                    },
                )
            }
            return@RoomScaffold
        }
        TextButton(colors = materialTextButtonColors(), onClick = {
            picker.launch(androidx.activity.result.PickVisualMediaRequest(
                ActivityResultContracts.PickVisualMedia.ImageOnly))
        }) { Text("选照片") }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        val selected = settings.albumPhotos.firstOrNull { it.id == selectedId }
        if (selected != null) {
            var caption by remember(selected.id) { mutableStateOf(selected.caption) }
            RoomCard {
                AsyncImage(selected.uri, "照片",
                    Modifier.fillMaxWidth().height(240.dp), contentScale = ContentScale.Crop)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(caption, { caption = it },
                    placeholder = { Text("给这张照片写一句说明，他照着留言") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, colors = materialOutlinedTextFieldColors())
                if (selected.himComment.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text("他说：" + selected.himComment, fontSize = 13.sp, lineHeight = 20.sp,
                        color = spec.accent)
                }
                Row {
                    TextButton(colors = materialTextButtonColors(), onClick = {
                        scope.launch {
                            store.update { s -> s.copy(albumPhotos = s.albumPhotos.map {
                                if (it.id == selected.id) it.copy(caption = caption.trim()) else it }) }
                        }
                    }) { Text("存说明", fontSize = 12.sp) }
                    TextButton(colors = materialTextButtonColors(), enabled = !busy, onClick = {
                        busy = true; error = null
                        scope.launch {
                            runCatching {
                                generateAsHim(settings, providerManager,
                                    "她把一张照片放进了你们的相册" +
                                    (if (caption.isNotBlank()) "，说明是：「${caption.trim()}」" else "") +
                                    "。按你的人设给这张照片留一句言：口语、亲近、简短（40字内）。只输出留言正文。")
                            }.onSuccess { text ->
                                store.update { s -> s.copy(albumPhotos = s.albumPhotos.map {
                                    if (it.id == selected.id)
                                        it.copy(caption = caption.trim(), himComment = text) else it }) }
                            }.onFailure { error = it.message ?: "留言生成失败" }
                            busy = false
                        }
                    }) { Text(if (busy) "他正在看…" else "让他留言", fontSize = 12.sp) }
                    TextButton(colors = materialTextButtonColors(), onClick = {
                        selectedId = null
                        scope.launch {
                            store.update { s -> s.copy(albumPhotos =
                                s.albumPhotos.filter { it.id != selected.id }) }
                        }
                    }) { Text("删除", fontSize = 12.sp) }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        if (settings.albumPhotos.isEmpty()) {
            RoomCard { Text("选几张照片进来，就存成你们的相册了。", fontSize = 13.sp) }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(settings.albumPhotos, key = { it.id }) { photo ->
                    AsyncImage(photo.uri, "照片",
                        Modifier.size(104.dp).clickable { selectedId = photo.id },
                        contentScale = ContentScale.Crop)
                }
            }
        }
    }
}
