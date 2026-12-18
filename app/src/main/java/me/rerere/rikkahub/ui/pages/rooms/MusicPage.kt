package me.rerere.rikkahub.ui.pages.rooms

import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors

import me.rerere.rikkahub.ui.theme.materialContainer
import me.rerere.rikkahub.ui.theme.materialDialogShape
import me.rerere.rikkahub.ui.theme.materialSliderColors
import me.rerere.rikkahub.ui.theme.materialTextButtonColors

import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import me.rerere.ai.provider.ProviderManager
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.rikkahub.data.files.FilesManager
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.data.model.MusicBackground
import me.rerere.rikkahub.data.model.MusicSettings
import me.rerere.rikkahub.data.model.MusicTrack
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.pages.desktop.wallpaperBrush
import me.rerere.rikkahub.ui.theme.CardMaterial
import me.rerere.rikkahub.ui.theme.CardStyleSpec
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.CardTexture
import me.rerere.rikkahub.ui.theme.cardStyleSpec
import me.rerere.rikkahub.ui.theme.cardSurface
import org.koin.compose.koinInject
import java.net.URLDecoder
import kotlin.random.Random
import kotlin.uuid.Uuid

private fun fmtMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(totalSec / 60, totalSec % 60)
}

/**
 * 双人头像卡两种样式（宝宝定名）：
 * tietie「贴贴」原版：两个人头像贴在一起；xintiao「心跳」Virgo 版：
 * 左右头像，耳机线往下绕在中间连成一颗心。把两个人改成头像显示。
 */
@Composable
internal fun MusicAvatarCard(
    style: String, spec: CardStyleSpec,
    himName: String, himAvatar: Avatar, himSignature: String,
    myName: String, myAvatar: Avatar, mySignature: String,
    playing: Boolean, compact: Boolean = false,
    // 设置页复用贴贴卡时点他进他的设置；音乐页不传、不可点
    onHimClick: (() -> Unit)? = null,
) {
    val himClick = if (onHimClick != null) Modifier.clickable { onHimClick() } else Modifier
    val avatarSize = if (compact) 40.dp else 52.dp
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (style == "xintiao") {
            Box(Modifier.fillMaxWidth().height(if (compact) 76.dp else 96.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val left = Offset(size.width * 0.28f, avatarSize.toPx() * 0.8f)
                    val right = Offset(size.width * 0.72f, avatarSize.toPx() * 0.8f)
                    val heart = Offset(size.width * 0.5f, size.height * 0.78f)
                    val line = Path().apply {
                        moveTo(left.x, left.y)
                        cubicTo(left.x, size.height * 0.95f, heart.x - 26.dp.toPx(), heart.y, heart.x, heart.y)
                        cubicTo(heart.x + 26.dp.toPx(), heart.y, right.x, size.height * 0.95f, right.x, right.y)
                    }
                    drawPath(line, spec.accent, style = Stroke(width = 1.5.dp.toPx()))
                    val s = if (compact) 7.dp.toPx() else 9.dp.toPx()
                    val heartPath = Path().apply {
                        moveTo(heart.x, heart.y + s)
                        cubicTo(heart.x - s * 1.6f, heart.y - s * 0.2f, heart.x - s * 0.7f, heart.y - s * 1.3f, heart.x, heart.y - s * 0.45f)
                        cubicTo(heart.x + s * 0.7f, heart.y - s * 1.3f, heart.x + s * 1.6f, heart.y - s * 0.2f, heart.x, heart.y + s)
                        close()
                    }
                    drawPath(heartPath, spec.accent)
                }
                UIAvatar(name = himName, value = himAvatar,
                    modifier = Modifier.size(avatarSize).align(Alignment.TopStart)
                        .offset(x = 52.dp).then(himClick))
                UIAvatar(name = myName, value = myAvatar,
                    modifier = Modifier.size(avatarSize).align(Alignment.TopEnd)
                        .offset(x = (-52).dp))
            }
        } else {
            // 贴贴：头像叠贴，中间小音符
            Box(contentAlignment = Alignment.Center) {
                Row(horizontalArrangement = Arrangement.Center) {
                    UIAvatar(name = himName, value = himAvatar,
                        modifier = Modifier.size(avatarSize).offset(x = 10.dp).then(himClick))
                    UIAvatar(name = myName, value = myAvatar,
                        modifier = Modifier.size(avatarSize).offset(x = (-10).dp))
                }
                Text(if (playing) "♪" else "·", fontSize = 16.sp, color = spec.accent,
                    modifier = Modifier.background(spec.container, CircleShape)
                        .padding(horizontal = 5.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f).then(himClick)) {
                Text(himName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                if (himSignature.isNotBlank())
                    Text(himSignature, fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(myName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                if (mySignature.isNotBlank())
                    Text(mySignature, fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MusicChip(label: String, selected: Boolean, spec: CardStyleSpec, onClick: () -> Unit) {
    Text(label, fontSize = 12.sp,
        color = if (selected) spec.accent else MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier.cardSurface(spec, RoundedCornerShape(50),
            shadowScale = if (selected) 0.9f else 0.35f)
            .clickable { onClick() }.padding(horizontal = 14.dp, vertical = 7.dp))
}

/**
 * 音乐 = 一起听（照 PWA music，默认液态玻璃）+ 音乐设置组：
 * 登录（网易云/QQ音乐骨架）→ 头像卡预览（贴贴/心跳卡片并排）→
 * 背景（导入相册命名弹窗、卡片左右滑动选、填充/模糊）→ 主题色/名字签名/
 * 歌词大小排布/播放模式。背景标题不带小字。
 */
@Composable
fun MusicPage() {
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val providerManager = koinInject<ProviderManager>()
    val filesManager = koinInject<FilesManager>()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ms = settings.musicSettings
    // 音乐控件跟全局材质三档走，不再写死液态玻璃
    val baseSpec = LocalCardStyle.current
    val spec = if (ms.themeColorArgb != 0L)
        baseSpec.copy(accent = Color(ms.themeColorArgb.toInt())) else baseSpec
    val assistant = settings.getCurrentAssistant()
    val tracks = settings.musicTracks
    val himName = ms.himName.ifBlank { assistant.name.ifBlank { "他" } }
    val myName = ms.myName.ifBlank { settings.displaySetting.userNickname.ifBlank { "我" } }

    fun updateMs(transform: (MusicSettings) -> MusicSettings) {
        scope.launch { store.update { it.copy(musicSettings = transform(it.musicSettings)) } }
    }

    val player = remember { MediaPlayer() }
    var currentId by remember { mutableStateOf<String?>(null) }
    var playing by remember { mutableStateOf(false) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(0) }
    var himNote by remember { mutableStateOf("") }
    var resolvingId by remember { mutableStateOf<String?>(null) }
    val msState = rememberUpdatedState(ms)
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var loginDialog by remember { mutableStateOf<MusicService?>(null) }
    var pendingBgUri by remember { mutableStateOf<String?>(null) }
    var pendingBgName by remember { mutableStateOf("") }
    val current = tracks.firstOrNull { it.id == currentId } ?: tracks.firstOrNull()
    val playModeState = rememberUpdatedState(ms.playMode)
    val tracksState = rememberUpdatedState(tracks)
    val currentState = rememberUpdatedState(current)

    DisposableEffect(Unit) { onDispose { runCatching { player.release() } } }

    fun playTrack(track: MusicTrack) {
        val isOnline = track.source != "local" || track.uri.startsWith("http")
        if (!isOnline) {
            runCatching {
                player.reset()
                player.setOnPreparedListener(null)
                player.setOnErrorListener(null)
                player.setDataSource(context, Uri.parse(track.uri))
                player.prepare()
                durationMs = player.duration.coerceAtLeast(0)
                positionMs = 0
                player.start()
                currentId = track.id
                playing = true
                error = null
            }.onFailure { error = "这首放不了：" + (it.message ?: "文件读不到") }
            return
        }
        // 在线歌：凭已登录 Cookie 现解析播放地址再 prepareAsync；
        // 解析不到（会员/版权/过期）把原话显示出来，不假装在播。
        if (resolvingId != null) return
        resolvingId = track.id
        currentId = track.id
        error = null
        scope.launch {
            runCatching {
                val url = if (track.uri.startsWith("http")) track.uri else {
                    val service = if (track.source == "qq") MusicService.QQ
                        else MusicService.NETEASE
                    val enc = if (service == MusicService.QQ)
                        msState.value.qqCookieEnc else msState.value.neteaseCookieEnc
                    val cookie = MusicCookieVault.decrypt(enc)
                        ?: error("这首是${service.label}的歌，还没登录或登录信息解不开了。" +
                            "去音乐设置里登录${service.label}再播。")
                    resolveOnlinePlayUrl(service, cookie, track.remoteId)
                }
                player.reset()
                player.setOnErrorListener { _, what, extra ->
                    error = "这首在线播放失败（$what/$extra），地址可能过期或网络不行，再点一次试试"
                    playing = false
                    true
                }
                player.setOnPreparedListener {
                    durationMs = player.duration.coerceAtLeast(0)
                    positionMs = 0
                    player.start()
                    playing = true
                }
                player.setDataSource(url)
                player.prepareAsync()
            }.onFailure {
                error = it.message ?: "这首拿不到播放地址，没假装播放"
                playing = false
            }
            resolvingId = null
        }
    }
    fun step(delta: Int) {
        if (tracks.isEmpty()) return
        val idx = tracks.indexOfFirst { it.id == current?.id }.coerceAtLeast(0)
        playTrack(tracks[(idx + delta + tracks.size) % tracks.size])
    }

    LaunchedEffect(playing) {
        while (playing) {
            positionMs = runCatching { player.currentPosition }.getOrDefault(0)
            if (durationMs > 0 && positionMs >= durationMs - 300) {
                val list = tracksState.value
                val cur = currentState.value
                when (playModeState.value) {
                    "single" -> cur?.let { playTrack(it) } ?: run { playing = false }
                    "shuffle" -> if (list.size > 1)
                        playTrack(list.filter { it.id != cur?.id }.random(Random))
                        else cur?.let { playTrack(it) }
                    else -> {
                        val idx = list.indexOfFirst { it.id == cur?.id }
                        if (idx in 0 until list.lastIndex) playTrack(list[idx + 1])
                        else playing = false
                    }
                }
            }
            delay(300)
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { picked ->
        if (picked.isNotEmpty()) scope.launch {
            val copied = runCatching { filesManager.createChatFilesByContents(picked) }
                .getOrDefault(picked)
            val added = copied.mapIndexed { index, uri ->
                val raw = picked.getOrNull(index)?.lastPathSegment ?: "未命名"
                val title = runCatching { URLDecoder.decode(raw, "UTF-8") }
                    .getOrDefault(raw).substringAfterLast('/')
                MusicTrack(Uuid.random().toString(), uri.toString(), title,
                    System.currentTimeMillis())
            }
            store.update { it.copy(musicTracks = it.musicTracks + added) }
        }
    }
    val bgPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { picked ->
        if (picked != null) scope.launch {
            val copied = runCatching { filesManager.createChatFilesByContents(listOf(picked)) }
                .getOrDefault(listOf(picked))
            pendingBgUri = copied.firstOrNull()?.toString() ?: picked.toString()
            pendingBgName = ""
        }
    }

    // 歌词：导入 .lrc/.txt 文件或粘贴，按歌曲存进 MusicTrack.lyrics
    var lyricPasteFor by remember { mutableStateOf<String?>(null) }
    var lyricDraft by remember { mutableStateOf("") }
    fun saveLyrics(trackId: String, raw: String) {
        scope.launch {
            store.update { s -> s.copy(musicTracks = s.musicTracks.map {
                if (it.id == trackId) it.copy(lyrics = raw) else it }) }
        }
    }
    val lyricPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { picked ->
        val trackId = current?.id
        if (picked != null && trackId != null) scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(picked)
                        ?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }
            if (raw.isNullOrBlank()) error = "这个歌词文件读不出来，换个 .lrc/.txt 试试"
            else saveLyrics(trackId, raw)
        }
    }
    if (lyricPasteFor != null) {
        AlertDialog(containerColor = materialContainer(), shape = materialDialogShape(), 
            onDismissRequest = { lyricPasteFor = null },
            title = { Text("粘贴歌词") },
            text = {
                Column {
                    Text("带 [00:12.34] 时间戳的 .lrc 会跟着唱同步滚动；" +
                        "纯文本就逐行显示。", fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(lyricDraft, { lyricDraft = it },
                        placeholder = { Text("把歌词贴进来…") },
                        modifier = Modifier.fillMaxWidth(), minLines = 6, maxLines = 10, colors = materialOutlinedTextFieldColors())
                }
            },
            confirmButton = {
                TextButton(colors = materialTextButtonColors(), enabled = lyricDraft.isNotBlank(), onClick = {
                    lyricPasteFor?.let { saveLyrics(it, lyricDraft) }
                    lyricPasteFor = null; lyricDraft = ""
                }) { Text("存下") }
            },
            dismissButton = {
                TextButton(colors = materialTextButtonColors(), onClick = { lyricPasteFor = null }) { Text("取消") }
            },
        )
    }

    // 导入背景图命名弹窗：输入居中，取消/确定两个按钮
    if (pendingBgUri != null) {
        AlertDialog(containerColor = materialContainer(), shape = materialDialogShape(), 
            onDismissRequest = { pendingBgUri = null },
            title = { Text("给这张背景起个名字", textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AsyncImage(pendingBgUri, "背景图预览",
                        Modifier.size(120.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(pendingBgName, { pendingBgName = it },
                        placeholder = { Text("背景名字", textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()) },
                        singleLine = true, modifier = Modifier.fillMaxWidth(), colors = materialOutlinedTextFieldColors())
                }
            },
            confirmButton = {
                TextButton(colors = materialTextButtonColors(), onClick = {
                    val bg = MusicBackground(Uuid.random().toString(), pendingBgUri!!,
                        pendingBgName.trim().ifBlank { "我的背景" }, System.currentTimeMillis())
                    updateMs { it.copy(backgrounds = it.backgrounds + bg,
                        selectedBackgroundId = bg.id) }
                    pendingBgUri = null
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(colors = materialTextButtonColors(), onClick = { pendingBgUri = null }) { Text("取消") }
            },
        )
    }
    // 登录：照 Virgo，WebView 打开官方登录页，Cookie 加密存本机（真机待验）
    loginDialog?.let { service ->
        MusicLoginDialog(
            service = service,
            spec = spec,
            cookieEnc = if (service == MusicService.QQ) ms.qqCookieEnc else ms.neteaseCookieEnc,
            onSaveCookie = { enc ->
                updateMs {
                    if (service == MusicService.QQ) it.copy(qqCookieEnc = enc)
                    else it.copy(neteaseCookieEnc = enc)
                }
            },
            onLogout = {
                updateMs {
                    if (service == MusicService.QQ) it.copy(qqCookieEnc = "")
                    else it.copy(neteaseCookieEnc = "")
                }
            },
            onDismiss = { loginDialog = null },
            onImportTracks = { incoming ->
                val existing = tracks.map { it.source + ":" + it.remoteId }.toSet()
                val fresh = incoming.filter {
                    (it.source + ":" + it.remoteId) !in existing
                }
                if (fresh.isNotEmpty()) scope.launch {
                    store.update { state ->
                        val have = state.musicTracks
                            .map { it.source + ":" + it.remoteId }.toSet()
                        state.copy(musicTracks = state.musicTracks + fresh.filter {
                            (it.source + ":" + it.remoteId) !in have
                        })
                    }
                }
                fresh.size
            },
        )
    }

    val selectedBg = ms.backgrounds.firstOrNull { it.id == ms.selectedBackgroundId }
    Box(Modifier.fillMaxSize()) {
        if (selectedBg != null) {
            AsyncImage(selectedBg.uri, "音乐背景",
                Modifier.fillMaxSize()
                    .then(if (ms.backgroundBlur > 0f) Modifier.blur(ms.backgroundBlur.dp)
                        else Modifier),
                contentScale = if (ms.backgroundFill == "fit")
                    ContentScale.Fit else ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.25f)))
        } else {
            Box(Modifier.fillMaxSize().background(
                wallpaperBrush(settings.desktopStyle.wallpaper, isSystemInDarkTheme())))
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(14.dp))
            RoomAppHeader("音乐", "一起听 · 跟着材质走", "真 · 一起听", virgoBack = true)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    RoomCard(spec) {
                        MusicAvatarCard(ms.avatarCardStyle, spec, himName, assistant.avatar,
                            ms.himSignature, myName, settings.displaySetting.userAvatar,
                            ms.mySignature, playing)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            when {
                                current == null -> "还没选歌，选本地音乐或导入在线歌单一起听"
                                resolvingId != null -> "正在拿播放地址…"
                                playing -> "正在一起听"
                                else -> "暂停中，他在等你"
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                        if (himNote.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text("他说：" + himNote, fontSize = 13.sp,
                                lineHeight = 20.sp, color = spec.accent)
                        }
                    }
                }
                item {
                    RoomCard(spec) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(56.dp)
                                .cardSurface(spec, RoundedCornerShape(spec.corner),
                                    shadowScale = 0.5f),
                                contentAlignment = Alignment.Center) {
                                if (!current?.coverUrl.isNullOrBlank())
                                    AsyncImage(current?.coverUrl, "封面",
                                        Modifier.fillMaxSize()
                                            .clip(RoundedCornerShape(spec.corner)),
                                        contentScale = ContentScale.Crop)
                                else Text("♪", fontSize = 24.sp, color = spec.accent)
                            }
                            Spacer(Modifier.size(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(current?.title ?: "还没有歌", fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = spec.titleFont, maxLines = 1)
                                Text(
                                    listOfNotNull(
                                        current?.artist?.takeIf { it.isNotBlank() },
                                        when (current?.source) {
                                            "qq" -> "QQ音乐"
                                            "netease" -> "网易云"
                                            else -> null
                                        },
                                        current?.playlistName?.takeIf { it.isNotBlank() },
                                    ).joinToString(" · ").ifBlank {
                                        if (current?.lyrics.isNullOrBlank())
                                            "这首还没歌词，导入或粘贴一份"
                                        else "歌词跟着一起唱"
                                    },
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        // 歌词区：有时间戳按进度同步滚动高亮，纯文本逐行显示
                        val lyricLines = remember(current?.id, current?.lyrics) {
                            parseLyrics(current?.lyrics.orEmpty())
                        }
                        if (lyricLines.isNotEmpty()) {
                            val timed = lyricLines.any { it.timeMs != null }
                            val activeIndex = if (timed)
                                currentLyricIndex(lyricLines, positionMs)
                            else if (durationMs > 0)
                                (positionMs.toFloat() / durationMs * lyricLines.size)
                                    .toInt().coerceIn(0, lyricLines.lastIndex)
                            else -1
                            val lyricListState = rememberLazyListState()
                            LaunchedEffect(activeIndex) {
                                if (activeIndex >= 0) runCatching {
                                    lyricListState.animateScrollToItem(
                                        (activeIndex - 2).coerceAtLeast(0))
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            LazyColumn(
                                state = lyricListState,
                                modifier = Modifier.fillMaxWidth().height(168.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                itemsIndexed(lyricLines) { index, line ->
                                    val active = index == activeIndex
                                    Text(line.text,
                                        fontSize = (if (active) ms.lyricSizeSp + 2f
                                            else ms.lyricSizeSp).sp,
                                        fontWeight = if (active) FontWeight.SemiBold
                                            else FontWeight.Normal,
                                        textAlign = when (ms.lyricAlign) {
                                            "start" -> TextAlign.Start
                                            "end" -> TextAlign.End
                                            else -> TextAlign.Center
                                        },
                                        color = if (active) spec.accent
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                            .clickable {
                                                line.timeMs?.let { target ->
                                                    runCatching { player.seekTo(target) }
                                                    positionMs = target
                                                }
                                            }
                                            .padding(vertical = 2.dp))
                                }
                            }
                        }
                        Row {
                            TextButton(colors = materialTextButtonColors(), enabled = current != null, onClick = {
                                lyricPicker.launch(arrayOf("*/*"))
                            }) { Text("导入歌词文件", fontSize = 12.sp) }
                            TextButton(colors = materialTextButtonColors(), enabled = current != null, onClick = {
                                lyricDraft = current?.lyrics.orEmpty()
                                lyricPasteFor = current?.id
                            }) { Text("粘贴歌词", fontSize = 12.sp) }
                            if (!current?.lyrics.isNullOrBlank()) {
                                TextButton(colors = materialTextButtonColors(), onClick = {
                                    current?.let { saveLyrics(it.id, "") }
                                }) { Text("删歌词", fontSize = 12.sp) }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Slider(colors = materialSliderColors(), 
                            value = if (durationMs > 0)
                                positionMs.toFloat() / durationMs else 0f,
                            onValueChange = { ratio ->
                                if (durationMs > 0) {
                                    val target = (ratio * durationMs).toInt()
                                    runCatching { player.seekTo(target) }
                                    positionMs = target
                                }
                            },
                            valueRange = 0f..1f,
                        )
                        Row(Modifier.fillMaxWidth()) {
                            Text(fmtMs(positionMs), fontSize = 11.sp)
                            Spacer(Modifier.weight(1f))
                            Text(fmtMs(durationMs), fontSize = 11.sp)
                        }
                        Row(Modifier.align(Alignment.CenterHorizontally)
                            .cardSurface(spec, RoundedCornerShape(50), shadowScale = 0.8f)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            TextButton(colors = materialTextButtonColors(), onClick = { step(-1) }) { Text("上一首") }
                            Box(Modifier.size(52.dp)
                                .cardSurface(spec, CircleShape, shadowScale = 0.7f)
                                .clickable {
                                    val track = current ?: return@clickable
                                    if (currentId != track.id) playTrack(track)
                                    else if (playing) {
                                        runCatching { player.pause() }; playing = false
                                    } else {
                                        runCatching { player.start() }; playing = true
                                    }
                                },
                                contentAlignment = Alignment.Center) {
                                Text(if (playing) "❚❚" else "▶",
                                    fontSize = 18.sp, color = spec.accent)
                            }
                            TextButton(colors = materialTextButtonColors(), onClick = { step(1) }) { Text("下一首") }
                        }
                        Row {
                            TextButton(colors = materialTextButtonColors(), onClick = { audioPicker.launch(arrayOf("audio/*")) }) {
                                Text("选本地音乐")
                            }
                            TextButton(colors = materialTextButtonColors(), enabled = !busy && current != null, onClick = {
                                busy = true; error = null
                                scope.launch {
                                    runCatching {
                                        generateAsHim(settings, providerManager,
                                            "你们正在一起听《${current?.title}》。" +
                                            "按你的人设说一句一起听歌时的话：口语、亲近、" +
                                            "简短（40字内）。只输出这句话。")
                                    }.onSuccess { himNote = it }
                                        .onFailure { error = it.message ?: "留言生成失败" }
                                    busy = false
                                }
                            }) { Text(if (busy) "他正在听…" else "让他说一句") }
                            Spacer(Modifier.weight(1f))
                            TextButton(colors = materialTextButtonColors(), onClick = { showSettings = !showSettings }) {
                                Text(if (showSettings) "收起设置" else "音乐设置")
                            }
                        }
                        error?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                    }
                }
                if (showSettings) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VirgoBackButton { showSettings = false }
                            Spacer(Modifier.size(12.dp))
                            Text("音乐设置", fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold, fontFamily = spec.titleFont)
                        }
                    }
                    // 登录：网易云在上，QQ 音乐在下（WebView 官方页 + Cookie 加密存本机，真机待验）
                    item {
                        RoomCard(spec) {
                            Text("登录", fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                fontFamily = spec.titleFont)
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth()
                                .cardSurface(spec, RoundedCornerShape(spec.corner),
                                    shadowScale = 0.5f)
                                .clickable { loginDialog = MusicService.NETEASE }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text("网易云登录", fontSize = 14.sp, modifier = Modifier.weight(1f))
                                Text(if (ms.neteaseCookieEnc.isNotBlank()) "已登录 ›" else "去登录 ›",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth()
                                .cardSurface(spec, RoundedCornerShape(spec.corner),
                                    shadowScale = 0.5f)
                                .clickable { loginDialog = MusicService.QQ }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text("QQ音乐登录", fontSize = 14.sp, modifier = Modifier.weight(1f))
                                Text(if (ms.qqCookieEnc.isNotBlank()) "已登录 ›" else "去登录 ›",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(14.dp))
                            // 头像卡预览放在登录下面：贴贴/心跳两张卡片并排预览可选
                            Text("头像卡", fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                fontFamily = spec.titleFont)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                listOf("tietie" to "贴贴", "xintiao" to "心跳").forEach {
                                    (styleId, label) ->
                                    Column(Modifier.weight(1f)
                                        .cardSurface(spec, RoundedCornerShape(spec.corner),
                                            shadowScale = if (ms.avatarCardStyle == styleId)
                                                1f else 0.4f)
                                        .clickable {
                                            updateMs { s -> s.copy(avatarCardStyle = styleId) }
                                        }
                                        .padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally) {
                                        MusicAvatarCard(styleId, spec, himName,
                                            assistant.avatar, ms.himSignature, myName,
                                            settings.displaySetting.userAvatar,
                                            ms.mySignature, playing, compact = true)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            (if (ms.avatarCardStyle == styleId) "✓ " else "") + label,
                                            fontSize = 12.sp,
                                            color = if (ms.avatarCardStyle == styleId)
                                                spec.accent
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (ms.avatarCardStyle == styleId)
                                                FontWeight.SemiBold else FontWeight.Normal)
                                    }
                                }
                            }
                        }
                    }
                    // 背景：卡片左右滑动选，导入相册命名；不带小字
                    item {
                        RoomCard(spec) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("背景", fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = spec.titleFont, modifier = Modifier.weight(1f))
                                TextButton(colors = materialTextButtonColors(), onClick = {
                                    bgPicker.launch(androidx.activity.result
                                        .PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }) { Text("导入相册背景图", fontSize = 12.sp) }
                            }
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                item {
                                    Column(Modifier.width(104.dp)
                                        .cardSurface(spec, RoundedCornerShape(spec.corner),
                                            shadowScale = if (selectedBg == null) 1f else 0.4f)
                                        .clickable {
                                            updateMs { it.copy(selectedBackgroundId = "") }
                                        }
                                        .padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(Modifier.size(72.dp, 96.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(wallpaperBrush(
                                                settings.desktopStyle.wallpaper,
                                                isSystemInDarkTheme())))
                                        Spacer(Modifier.height(6.dp))
                                        Text((if (selectedBg == null) "✓ " else "") + "默认",
                                            fontSize = 12.sp)
                                    }
                                }
                                items(ms.backgrounds, key = { it.id }) { bg ->
                                    val selected = bg.id == ms.selectedBackgroundId
                                    Column(Modifier.width(104.dp)
                                        .cardSurface(spec, RoundedCornerShape(spec.corner),
                                            shadowScale = if (selected) 1f else 0.4f)
                                        .clickable {
                                            updateMs { it.copy(selectedBackgroundId = bg.id) }
                                        }
                                        .padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally) {
                                        AsyncImage(bg.uri, bg.name,
                                            Modifier.size(72.dp, 96.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Crop)
                                        Spacer(Modifier.height(6.dp))
                                        Text((if (selected) "✓ " else "") + bg.name,
                                            fontSize = 12.sp, maxLines = 1)
                                        if (selected) TextButton(colors = materialTextButtonColors(), onClick = {
                                            updateMs { s -> s.copy(
                                                backgrounds = s.backgrounds
                                                    .filter { it.id != bg.id },
                                                selectedBackgroundId = "") }
                                        }) { Text("删除", fontSize = 11.sp) }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MusicChip("铺满", ms.backgroundFill == "crop", spec) {
                                    updateMs { it.copy(backgroundFill = "crop") }
                                }
                                MusicChip("完整", ms.backgroundFill == "fit", spec) {
                                    updateMs { it.copy(backgroundFill = "fit") }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("背景模糊 ${ms.backgroundBlur.toInt()}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Slider(ms.backgroundBlur,
                                { v -> updateMs { it.copy(backgroundBlur = v) } },
                                valueRange = 0f..24f, colors = materialSliderColors())
                        }
                    }
                    // 主题色 / 名字签名 / 歌词 / 播放模式
                    item {
                        var himNameDraft by remember(ms.himName) { mutableStateOf(ms.himName) }
                        var himSigDraft by remember(ms.himSignature) {
                            mutableStateOf(ms.himSignature) }
                        var myNameDraft by remember(ms.myName) { mutableStateOf(ms.myName) }
                        var mySigDraft by remember(ms.mySignature) {
                            mutableStateOf(ms.mySignature) }
                        RoomCard(spec) {
                            Text("主题色", fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                fontFamily = spec.titleFont)
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                val colors = listOf(
                                    0L to "跟随", 0xFFF2A7BB to "粉色", 0xFF8FB8DE to "蓝色",
                                    0xFFB39DDB to "紫色", 0xFF9E9E9E to "灰色",
                                    0xFFF2C48D to "奶油",
                                )
                                items(colors) { (argb, label) ->
                                    val selected = ms.themeColorArgb == argb
                                    Row(Modifier.cardSurface(spec,
                                        RoundedCornerShape(spec.corner),
                                        shadowScale = if (selected) 1f else 0.4f)
                                        .clickable {
                                            updateMs { it.copy(themeColorArgb = argb) }
                                        }
                                        .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(28.dp, 36.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (argb == 0L) baseSpec.accent
                                                else Color(argb.toInt())))
                                        Spacer(Modifier.width(8.dp))
                                        Text((if (selected) "✓ " else "") + label,
                                            fontSize = 12.sp)
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Text("名字与签名", fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold, fontFamily = spec.titleFont)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(himNameDraft, { himNameDraft = it },
                                label = { Text("他的名字（空就用他本来的名字）") }, singleLine = true,
                                modifier = Modifier.fillMaxWidth(), colors = materialOutlinedTextFieldColors())
                            OutlinedTextField(himSigDraft, { himSigDraft = it },
                                label = { Text("他的签名") }, singleLine = true,
                                modifier = Modifier.fillMaxWidth(), colors = materialOutlinedTextFieldColors())
                            OutlinedTextField(myNameDraft, { myNameDraft = it },
                                label = { Text("我的名字（空=昵称）") }, singleLine = true,
                                modifier = Modifier.fillMaxWidth(), colors = materialOutlinedTextFieldColors())
                            OutlinedTextField(mySigDraft, { mySigDraft = it },
                                label = { Text("我的签名") }, singleLine = true,
                                modifier = Modifier.fillMaxWidth(), colors = materialOutlinedTextFieldColors())
                            TextButton(colors = materialTextButtonColors(), onClick = {
                                updateMs { it.copy(himName = himNameDraft.trim(),
                                    himSignature = himSigDraft.trim(),
                                    myName = myNameDraft.trim(),
                                    mySignature = mySigDraft.trim()) }
                            }) { Text("保存名字签名") }
                            Spacer(Modifier.height(10.dp))
                            Text("歌词大小 ${ms.lyricSizeSp.toInt()}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Slider(ms.lyricSizeSp,
                                { v -> updateMs { it.copy(lyricSizeSp = v) } },
                                valueRange = 11f..20f, colors = materialSliderColors())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MusicChip("靠左", ms.lyricAlign == "start", spec) {
                                    updateMs { it.copy(lyricAlign = "start") }
                                }
                                MusicChip("居中", ms.lyricAlign == "center", spec) {
                                    updateMs { it.copy(lyricAlign = "center") }
                                }
                                MusicChip("靠右", ms.lyricAlign == "end", spec) {
                                    updateMs { it.copy(lyricAlign = "end") }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("播放模式", fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold, fontFamily = spec.titleFont)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MusicChip("顺序", ms.playMode == "order", spec) {
                                    updateMs { it.copy(playMode = "order") }
                                }
                                MusicChip("单曲循环", ms.playMode == "single", spec) {
                                    updateMs { it.copy(playMode = "single") }
                                }
                                MusicChip("随机", ms.playMode == "shuffle", spec) {
                                    updateMs { it.copy(playMode = "shuffle") }
                                }
                            }
                        }
                    }
                }
                items(tracks, key = { it.id }) { track ->
                    Row(Modifier.fillMaxWidth()
                        .cardSurface(spec, RoundedCornerShape(spec.corner),
                            shadowScale = if (track.id == current?.id) 1f else 0.5f)
                        .clickable { playTrack(track) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(if (track.id == current?.id && playing) "♪ " else "",
                            color = spec.accent, fontSize = 13.sp)
                        Column(Modifier.weight(1f)) {
                            Text(track.title, fontSize = 14.sp, maxLines = 1)
                            val sub = listOfNotNull(
                                track.artist.takeIf { it.isNotBlank() },
                                when (track.source) {
                                    "qq" -> "QQ音乐"
                                    "netease" -> "网易云"
                                    else -> null
                                },
                                track.playlistName.takeIf { it.isNotBlank() },
                            ).joinToString(" · ")
                            if (sub.isNotBlank()) Text(sub, fontSize = 11.sp,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(colors = materialTextButtonColors(), onClick = {
                            if (track.id == currentId) {
                                runCatching { player.stop() }
                                playing = false; currentId = null
                            }
                            scope.launch {
                                store.update { s -> s.copy(musicTracks =
                                    s.musicTracks.filter { it.id != track.id }) }
                            }
                        }) { Text("删除", fontSize = 12.sp) }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}
