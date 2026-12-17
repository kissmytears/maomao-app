package me.rerere.rikkahub.ui.pages.rooms

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.rerere.ai.provider.ProviderManager
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.cardSurface
import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors
import me.rerere.rikkahub.ui.theme.materialTextButtonColors
import org.koin.compose.koinInject
import kotlin.uuid.Uuid

/**
 * 电影房间（一起看）：本地视频 + 在线直链真播放（ExoPlayer）+ 片单 + 他评论。
 * 片单/评论/播放进度真落库（RoomsExtraStore）；本地视频存持久授权 uri，不复制大文件。
 * 在线片源：粘贴 http/https 视频直链（mp4/webm/mov 等渐进式文件）真播；
 * .m3u8 需要 media3-exoplayer-hls 依赖、本次没加构建依赖，播不了会明说报错，
 * 网页链接（视频站页面）也不是直链、同样播不了。投屏还没接。
 * 进度同步陪看：每 10 秒落库 lastPositionSec、重开续播，他评论时带上
 * 当前进度/总时长/播放状态。他评论时抽当前帧真发模型识图（本地/在线直链用
 * MediaMetadataRetriever 抽帧）；抽不到帧或模型不支持识图时明说、退回按片名陪看。
 */
@Composable
fun MoviePage() {
    val settings = LocalSettings.current
    val providerManager = koinInject<ProviderManager>()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val spec = LocalCardStyle.current
    val assistant = settings.getCurrentAssistant()
    val himName = assistant.name.ifBlank { "他" }

    var movies by remember { mutableStateOf(RoomsExtraStore.loadMovies(context)) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var wishTitle by remember { mutableStateOf("") }
    var onlineUrl by remember { mutableStateOf("") }
    var onlineTitle by remember { mutableStateOf("") }
    var draftComment by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var positionSec by remember { mutableIntStateOf(0) }
    var durationSec by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    val moviesState = rememberUpdatedState(movies)

    fun persist(next: List<MovieEntry>) {
        movies = next
        RoomsExtraStore.saveMovies(context, next)
    }

    fun updateMovie(id: String, transform: (MovieEntry) -> MovieEntry) =
        persist(movies.map { if (it.id == id) transform(it) else it })

    // 进度落库：播放器每秒回调，这里节流到变化 >=10 秒或暂停/离开时才写，
    // 用 moviesState 读最新片单，避免播放器回调闭包拿到旧列表覆盖新评论。
    var lastSavedSec by remember { mutableIntStateOf(-1) }
    fun persistProgress(id: String, posSec: Int, durSec: Int, force: Boolean) {
        if (posSec == lastSavedSec) return
        if (!force && kotlin.math.abs(posSec - lastSavedSec) < 10) return
        lastSavedSec = posSec
        val next = moviesState.value.map {
            if (it.id == id) it.copy(
                lastPositionSec = posSec,
                durationSec = if (durSec > 0) durSec else it.durationSec,
            ) else it
        }
        movies = next
        RoomsExtraStore.saveMovies(context, next)
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            // 持久授权：重启后还能播原文件，不把大视频复制进 app
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val name = runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
                }
            }.getOrNull() ?: uri.lastPathSegment ?: "本地视频"
            val entry = MovieEntry(
                id = Uuid.random().toString(),
                title = name.substringBeforeLast('.', name),
                uri = uri.toString(),
                addedAt = System.currentTimeMillis(),
            )
            persist(listOf(entry) + movies)
            selectedId = entry.id
        }
    }

    val selected = movies.firstOrNull { it.id == selectedId }
    LaunchedEffect(selectedId) {
        positionSec = selected?.lastPositionSec ?: 0
        durationSec = selected?.durationSec ?: 0
        isPlaying = false
        lastSavedSec = -1
    }

    RoomScaffold("电影", "一起看，$himName 在旁边评论", "真 · 本地/在线播放") {
        LazyColumn(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                RoomCard {
                    Text("选本地视频，或粘贴在线视频直链进来一起看；只想记着的片子写进片单。",
                        fontSize = 13.sp, lineHeight = 20.sp)
                    Text("$himName 看不到画面，他按片名、进度和你说的话陪你评论。",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            colors = materialTextButtonColors(),
                            onClick = { picker.launch(arrayOf("video/*")) },
                        ) { Text("选本地视频") }
                    }
                    OutlinedTextField(
                        onlineUrl, { onlineUrl = it },
                        placeholder = { Text("粘贴在线视频直链 https://…/xxx.mp4") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        colors = materialOutlinedTextFieldColors(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            onlineTitle, { onlineTitle = it },
                            placeholder = { Text("片名（可空）") },
                            modifier = Modifier.weight(1f), singleLine = true,
                            colors = materialOutlinedTextFieldColors(),
                        )
                        TextButton(
                            colors = materialTextButtonColors(),
                            enabled = onlineUrl.isNotBlank(),
                            onClick = {
                                val url = onlineUrl.trim()
                                val lower = url.lowercase()
                                when {
                                    !lower.startsWith("http://") &&
                                        !lower.startsWith("https://") ->
                                        error = "这不是 http/https 链接。在线片源要粘视频直链，" +
                                            "视频站的网页链接播不了。"
                                    lower.contains(".m3u8") ->
                                        error = "这是 .m3u8 流媒体链接，现在还没加 HLS 播放依赖，" +
                                            "暂时播不了；先用 mp4/webm 直链。"
                                    else -> {
                                        error = null
                                        val entry = MovieEntry(
                                            id = Uuid.random().toString(),
                                            title = onlineTitle.trim().ifBlank {
                                                url.substringBefore('?')
                                                    .substringAfterLast('/')
                                                    .ifBlank { "在线视频" }
                                            },
                                            sourceUrl = url,
                                            addedAt = System.currentTimeMillis(),
                                        )
                                        onlineUrl = ""; onlineTitle = ""
                                        persist(listOf(entry) + movies)
                                        selectedId = entry.id
                                    }
                                }
                            },
                        ) { Text("加在线片源") }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            wishTitle, { wishTitle = it },
                            placeholder = { Text("想看的片名…") },
                            modifier = Modifier.weight(1f), singleLine = true,
                            colors = materialOutlinedTextFieldColors(),
                        )
                        TextButton(
                            colors = materialTextButtonColors(),
                            enabled = wishTitle.isNotBlank(),
                            onClick = {
                                val entry = MovieEntry(
                                    id = Uuid.random().toString(),
                                    title = wishTitle.trim(),
                                    addedAt = System.currentTimeMillis(),
                                )
                                wishTitle = ""
                                persist(listOf(entry) + movies)
                                selectedId = entry.id
                            },
                        ) { Text("加进片单") }
                    }
                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            }

            if (selected != null) {
                item {
                    Column(
                        Modifier.fillMaxWidth()
                            .cardSurface(spec, RoundedCornerShape(spec.corner))
                            .padding(16.dp),
                    ) {
                        Text(selected.title, fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold, fontFamily = spec.titleFont)
                        Text(
                            when {
                                selected.sourceUrl.isNotBlank() && selected.watched ->
                                    "看过了 · 在线片源"
                                selected.sourceUrl.isNotBlank() -> "在线片源 · 一起看"
                                selected.uri.isBlank() -> "片单里想看的，还没选本地视频"
                                selected.watched -> "看过了 · 本地视频"
                                else -> "本地视频 · 一起看"
                            },
                            fontSize = 11.sp, color = spec.accent,
                        )
                        Spacer(Modifier.height(10.dp))
                        val playUri = selected.sourceUrl.ifBlank { selected.uri }
                        if (playUri.isNotBlank()) {
                            if (selected.lastPositionSec > 5)
                                Text("上次播到 ${formatSec(selected.lastPositionSec)}" +
                                    (if (selected.durationSec > 0)
                                        " / ${formatSec(selected.durationSec)}" else "") +
                                    "，打开会从这里续播",
                                    fontSize = 11.sp, color = spec.accent)
                            MoviePlayer(
                                uri = playUri,
                                startSec = selected.lastPositionSec,
                                onProgress = { pos, dur, playingNow ->
                                    positionSec = pos
                                    if (dur > 0) durationSec = dur
                                    isPlaying = playingNow
                                    persistProgress(selected.id, pos, dur,
                                        force = !playingNow && pos > 0)
                                },
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "播到 ${formatSec(positionSec)}" +
                                    (if (durationSec > 0)
                                        " / ${formatSec(durationSec)}" else "") +
                                    (if (isPlaying) " · 播放中" else " · 已暂停") +
                                    "，进度会自动存下、评论会带上",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            TextButton(
                                colors = materialTextButtonColors(),
                                onClick = { picker.launch(arrayOf("video/*")) },
                            ) { Text("给它选本地视频", fontSize = 12.sp) }
                        }
                        Row {
                            TextButton(
                                colors = materialTextButtonColors(),
                                onClick = {
                                    updateMovie(selected.id) { it.copy(watched = !it.watched) }
                                },
                            ) { Text(if (selected.watched) "标回没看完" else "标看过了", fontSize = 12.sp) }
                            TextButton(
                                colors = materialTextButtonColors(),
                                onClick = {
                                    if (selected.uri.isNotBlank() &&
                                        selected.sourceUrl.isBlank()) {
                                        runCatching {
                                            context.contentResolver
                                                .releasePersistableUriPermission(
                                                    Uri.parse(selected.uri),
                                                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                                                )
                                        }
                                    }
                                    selectedId = null
                                    persist(movies.filter { it.id != selected.id })
                                },
                            ) { Text("移出片单", fontSize = 12.sp) }
                        }
                    }
                }
                item {
                    RoomCard {
                        Text("一起看评论", fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            fontFamily = spec.titleFont)
                        Spacer(Modifier.height(8.dp))
                        if (selected.comments.isEmpty()) {
                            Text("还没评论。播着的时候说一句，或者让他先开口。",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        selected.comments.forEach { comment ->
                            Column(Modifier.padding(vertical = 5.dp)) {
                                Text(
                                    (if (comment.author == "him") himName else "我") +
                                        if (comment.atSec > 0) " · ${formatSec(comment.atSec)}" else "",
                                    fontSize = 11.sp, color = spec.accent,
                                )
                                Text(comment.content, fontSize = 13.sp, lineHeight = 20.sp)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            draftComment, { draftComment = it },
                            placeholder = { Text("边看边说一句…") },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            colors = materialOutlinedTextFieldColors(),
                        )
                        Row {
                            TextButton(
                                colors = materialTextButtonColors(),
                                enabled = draftComment.isNotBlank(),
                                onClick = {
                                    val comment = MovieComment(
                                        id = Uuid.random().toString(), author = "me",
                                        content = draftComment.trim(),
                                        atSec = positionSec,
                                        createdAt = System.currentTimeMillis(),
                                    )
                                    draftComment = ""
                                    updateMovie(selected.id) {
                                        it.copy(comments = it.comments + comment)
                                    }
                                },
                            ) { Text("我说", fontSize = 12.sp) }
                            TextButton(
                                colors = materialTextButtonColors(),
                                enabled = !busy,
                                onClick = {
                                    busy = true; error = null
                                    val recent = selected.comments.takeLast(6)
                                        .joinToString("\n") {
                                            (if (it.author == "him") himName else "她") +
                                                "：" + it.content
                                        }
                                    scope.launch {
                                        runCatching {
                                            val frameFile = captureMovieFrame(
                                                context, selected, positionSec)
                                            val instruction =
                                                "你们在电影房间一起看《${selected.title}》" +
                                                    (if (positionSec > 0)
                                                        "，播到 ${formatSec(positionSec)}" +
                                                            (if (durationSec > 0)
                                                                " / ${formatSec(durationSec)}" +
                                                                    "（约 ${positionSec * 100 / durationSec}%）"
                                                                else "") +
                                                            (if (isPlaying) "，正在播放"
                                                                else "，她刚暂停了")
                                                        else "") +
                                                    (if (frameFile != null)
                                                        "。图是当前这一帧，看清画面里的人和场景，" +
                                                            "像坐在她旁边一起看一样评论一句；看不清的不要编。"
                                                        else "。这次没抽到画面帧，不要假装看到了具体镜头；" +
                                                            "按片名和她的话，像坐在她旁边一起看一样评论一句。") +
                                                    "口语、亲近、简短（60字内）。" +
                                                    (if (recent.isNotBlank())
                                                        "\n刚才的评论：\n$recent" else "") +
                                                    "\n只输出评论正文。"
                                            if (frameFile != null) {
                                                runCatching {
                                                    generateAsHimWithImage(settings, providerManager,
                                                        instruction, frameFile)
                                                }.getOrElse {
                                                    generateAsHim(settings, providerManager,
                                                        instruction + "（识图没成：" + it.message + "，按片名说）")
                                                }
                                            } else {
                                                generateAsHim(settings, providerManager, instruction)
                                            }
                                        }.onSuccess { text ->
                                            val comment = MovieComment(
                                                id = Uuid.random().toString(), author = "him",
                                                content = text, atSec = positionSec,
                                                createdAt = System.currentTimeMillis(),
                                            )
                                            updateMovie(selected.id) {
                                                it.copy(comments = it.comments + comment)
                                            }
                                        }.onFailure {
                                            error = it.message ?: "他评论生成失败"
                                        }
                                        busy = false
                                    }
                                },
                            ) {
                                Text(if (busy) "$himName 正在看…" else "让$himName 评论",
                                    fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            item {
                Text("片单", fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    fontFamily = spec.titleFont)
            }
            if (movies.isEmpty()) {
                item {
                    RoomCard {
                        Text("片单还空着。选本地视频、粘在线直链，或者先写一部想看的。",
                            fontSize = 13.sp)
                    }
                }
            }
            items(movies, key = { it.id }) { movie ->
                Column(
                    Modifier.fillMaxWidth()
                        .cardSurface(spec, RoundedCornerShape(spec.corner),
                            shadowScale = if (movie.id == selectedId) 1f else 0.55f)
                        .clickable { selectedId = movie.id }
                        .padding(14.dp),
                ) {
                    Text(movie.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        fontFamily = spec.titleFont)
                    Text(
                        buildString {
                            append(when {
                                movie.sourceUrl.isNotBlank() -> "在线可播"
                                movie.uri.isBlank() -> "想看"
                                else -> "本地可播"
                            })
                            if (movie.lastPositionSec > 5 && !movie.watched)
                                append(" · 播到 ${formatSec(movie.lastPositionSec)}")
                            if (movie.watched) append(" · 看过了")
                            if (movie.comments.isNotEmpty())
                                append(" · ${movie.comments.size} 条评论")
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}


/** 抽当前帧：本地 uri / 在线直链都走 MediaMetadataRetriever，存 cache 给识图用；抽不到返回 null。 */
private fun captureMovieFrame(
    context: android.content.Context, movie: MovieEntry, atSec: Int,
): java.io.File? = runCatching {
    val retriever = android.media.MediaMetadataRetriever()
    try {
        when {
            movie.sourceUrl.isNotBlank() -> retriever.setDataSource(movie.sourceUrl, HashMap())
            movie.uri.isNotBlank() -> retriever.setDataSource(context, Uri.parse(movie.uri))
            else -> return null
        }
        val bmp = retriever.getFrameAtTime(
            atSec.coerceAtLeast(0) * 1_000_000L,
            android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: return null
        val file = java.io.File(context.cacheDir, "movie-frame.jpg")
        java.io.FileOutputStream(file).use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, it) }
        file
    } finally { runCatching { retriever.release() } }
}.getOrNull()

private fun formatSec(sec: Int): String =
    "%d:%02d".format(sec / 60, sec % 60)

/** 内嵌播放器：真 ExoPlayer，带系统控制条；离开页面释放。 */
@Composable
private fun MoviePlayer(
    uri: String,
    startSec: Int = 0,
    onProgress: (posSec: Int, durSec: Int, playing: Boolean) -> Unit,
) {
    val context = LocalContext.current
    var playError by remember(uri) { mutableStateOf<String?>(null) }
    val progressCallback = rememberUpdatedState(onProgress)
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(uri)))
            playWhenReady = false
            prepare()
            // 续播：跳回上次落库的进度（在线直链同理，服务器不支持 seek 时会从头播）
            if (startSec > 5) seekTo(startSec * 1000L)
        }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playError = error.errorCodeName
            }
        }
        player.addListener(listener)
        onDispose {
            // 离开页面前把最终进度同步出去落库
            runCatching {
                progressCallback.value(
                    (player.currentPosition / 1000).toInt().coerceAtLeast(0),
                    (player.duration / 1000).toInt().coerceAtLeast(0),
                    false,
                )
            }
            player.removeListener(listener)
            player.release()
        }
    }
    LaunchedEffect(player) {
        while (true) {
            progressCallback.value(
                (player.currentPosition / 1000).toInt().coerceAtLeast(0),
                (player.duration / 1000).toInt().coerceAtLeast(0),
                player.isPlaying,
            )
            delay(1000)
        }
    }
    if (playError != null) {
        Text("这个视频播不了：$playError。本地文件换个格式；在线链接确认是视频直链" +
            "（不是网页、不是 .m3u8）、链接没过期再试。",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
    }
    Box(
        Modifier.fillMaxWidth().aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(8.dp)),
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = true
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
