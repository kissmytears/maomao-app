package me.rerere.rikkahub.ui.pages.rooms

import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.rerere.rikkahub.data.model.MusicTrack
import org.json.JSONArray
import org.json.JSONObject
import kotlin.uuid.Uuid

/**
 * QQ音乐 / 网易云在线歌单：用已登录 Cookie（MusicLogin 加密存本机）真请求。
 *
 * 真接的接口（网页端公开接口，没在真机验过，失败一律抛明话不假装成功）：
 * - 网易云：/api/nuser/account/get 拿 uid → /api/user/playlist 歌单列表 →
 *   /api/playlist/detail 歌曲（不够时按 trackIds 走 /api/song/detail 补）→
 *   /api/song/enhance/player/url 解析播放地址（VIP/无版权时 url 为空，明说）。
 * - QQ：fcg_user_created_diss 歌单列表（失败退回资料页 mydiss）→
 *   fcg_ucc_getcdinfo_byids_cp 歌曲 → musicu.fcg vkey 解析播放地址
 *   （purl 为空 = 要会员/无版权/登录过期，明说）。
 * 导入只存歌曲 id/songmid 等元数据，不存会过期的播放直链；
 * 每次播放现解析，解析不到就在页面报错，不静默跳过、不假装在播。
 */

internal data class RemotePlaylist(
    val id: String,
    val name: String,
    val trackCount: Int,
    val coverUrl: String = "",
)

internal data class RemoteSong(
    val remoteId: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val coverUrl: String = "",
)

private const val ONLINE_UA =
    "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) " +
        "Chrome/120.0 Mobile Safari/537.36"

private fun onlineCookieValue(cookie: String, name: String): String? =
    cookie.split(";").map { it.trim() }
        .firstOrNull { it.startsWith("$name=") }?.substringAfter("=")
        ?.takeIf { it.isNotBlank() }

private fun onlineQqGtk(pSkey: String): Long {
    var hash = 5381L
    pSkey.forEach { hash += (hash shl 5) + it.code }
    return hash and 0x7fffffffL
}

private fun onlineHttp(
    url: String,
    cookie: String,
    referer: String,
    postBody: String? = null,
): String {
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = 12_000
    connection.readTimeout = 12_000
    connection.setRequestProperty("Cookie", cookie)
    connection.setRequestProperty("Referer", referer)
    connection.setRequestProperty("User-Agent", ONLINE_UA)
    if (postBody != null) {
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json;charset=utf-8")
        OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { it.write(postBody) }
    }
    val code = connection.responseCode
    val stream = if (code in 200..299) connection.inputStream else connection.errorStream
    val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
    check(code in 200..299) { "接口返回 $code，登录可能过期了，退出后重新登录试试" }
    // QQ 有些接口无视 format=json 仍包一层 callback(...)，剥掉再解析
    val trimmed = body.trim()
    return if (trimmed.startsWith("{")) trimmed
    else trimmed.substringAfter('(', trimmed).substringBeforeLast(')', trimmed)
}

private fun neteaseGet(path: String, cookie: String): JSONObject =
    JSONObject(onlineHttp("https://music.163.com$path", cookie, "https://music.163.com/"))

private fun qqGet(url: String, cookie: String): JSONObject =
    JSONObject(onlineHttp(url, cookie, "https://y.qq.com/"))

private fun neteaseSong(item: JSONObject): RemoteSong {
    val artists = item.optJSONArray("artists") ?: item.optJSONArray("ar")
    val artist = artists?.let { array ->
        (0 until array.length()).joinToString(" / ") {
            array.getJSONObject(it).optString("name")
        }
    }.orEmpty()
    val albumObj = item.optJSONObject("album") ?: item.optJSONObject("al")
    return RemoteSong(
        remoteId = item.optLong("id").toString(),
        title = item.optString("name").ifBlank { "未命名" },
        artist = artist,
        album = albumObj?.optString("name").orEmpty(),
        coverUrl = albumObj?.optString("picUrl").orEmpty(),
    )
}

/** 歌单列表（结构化，带 id 才能导入）。读不到抛错，页面照实显示。 */
internal suspend fun fetchRemotePlaylists(
    service: MusicService,
    cookie: String,
): List<RemotePlaylist> = withContext(Dispatchers.IO) {
    when (service) {
        MusicService.NETEASE -> {
            val uid = neteaseGet("/api/nuser/account/get", cookie)
                .optJSONObject("account")?.optLong("id", 0L) ?: 0L
            check(uid != 0L) { "没读到歌单。登录可能过期了，退出后重新登录试试" }
            val array = neteaseGet("/api/user/playlist/?offset=0&limit=100&uid=$uid", cookie)
                .optJSONArray("playlist")
                ?: error("没读到歌单。登录可能过期了，退出后重新登录试试")
            (0 until array.length()).map { i ->
                val item = array.getJSONObject(i)
                RemotePlaylist(
                    id = item.optLong("id").toString(),
                    name = item.optString("name").ifBlank { "未命名歌单" },
                    trackCount = item.optInt("trackCount"),
                    coverUrl = item.optString("coverImgUrl"),
                )
            }.filter { it.id != "0" }
        }
        MusicService.QQ -> {
            val uin = onlineCookieValue(cookie, "uin")?.filter { it.isDigit() }.orEmpty()
            check(uin.isNotBlank()) { "没读到歌单。登录可能过期了，退出后重新登录试试" }
            val gtk = onlineQqGtk(onlineCookieValue(cookie, "p_skey").orEmpty())
            val created = runCatching {
                val url = "https://c.y.qq.com/rsc/fcgi-bin/fcg_user_created_diss" +
                    "?format=json&inCharset=utf8&outCharset=utf-8&notice=0" +
                    "&platform=yqq.json&needNewCode=0&g_tk=$gtk" +
                    "&hostuin=" + URLEncoder.encode(uin, "UTF-8") +
                    "&sin=0&size=100"
                val diss = qqGet(url, cookie).optJSONObject("data")
                    ?.optJSONArray("disslist")
                diss?.let { array ->
                    (0 until array.length()).map { i ->
                        val item = array.getJSONObject(i)
                        RemotePlaylist(
                            id = item.optString("dissid")
                                .ifBlank { item.optLong("dissid").toString() },
                            name = item.optString("diss_name")
                                .ifBlank { item.optString("title") }
                                .ifBlank { "未命名歌单" },
                            trackCount = item.optInt("song_cnt"),
                            coverUrl = item.optString("diss_cover"),
                        )
                    }.filter { it.id.isNotBlank() && it.id != "0" }
                }
            }.getOrNull()
            if (!created.isNullOrEmpty()) return@withContext created
            // 退回资料页 mydiss（旧 fetchPlaylists 同款接口）
            val url = "https://c.y.qq.com/rsc/fcgi-bin/fcg_get_profile_homepage.fcg" +
                "?format=json&inCharset=utf8&outCharset=utf-8&notice=0&platform=yqq.json" +
                "&needNewCode=0&g_tk=$gtk&cid=205360838&reqfrom=1" +
                "&userid=" + URLEncoder.encode(uin, "UTF-8")
            val data = qqGet(url, cookie).optJSONObject("data")
                ?: error("没读到歌单。登录可能过期了，退出后重新登录试试")
            val diss = data.optJSONArray("mydiss")
                ?: error("没读到歌单。登录可能过期了，退出后重新登录试试")
            (0 until diss.length()).map { i ->
                val item = diss.getJSONObject(i)
                RemotePlaylist(
                    id = item.optString("dissid")
                        .ifBlank { item.optLong("dissid").toString() },
                    name = item.optString("title").ifBlank { "未命名歌单" },
                    trackCount = item.optInt("song_cnt"),
                    coverUrl = item.optString("picurl"),
                )
            }.filter { it.id.isNotBlank() && it.id != "0" }
        }
    }
}

/** 一个歌单里的全部歌曲（元数据）。读不到/为空抛错，不导入空歌单假装成功。 */
internal suspend fun fetchRemoteSongs(
    service: MusicService,
    cookie: String,
    playlist: RemotePlaylist,
): List<RemoteSong> = withContext(Dispatchers.IO) {
    val songs = when (service) {
        MusicService.NETEASE -> {
            val detail = neteaseGet("/api/playlist/detail?id=${playlist.id}", cookie)
                .optJSONObject("playlist")
                ?: error("这个歌单读不出来，登录可能过期了，退出后重新登录试试")
            val tracks = detail.optJSONArray("tracks")
            val fromTracks = tracks?.let { array ->
                (0 until array.length()).map { neteaseSong(array.getJSONObject(it)) }
            }.orEmpty()
            val trackIds = detail.optJSONArray("trackIds")?.let { array ->
                (0 until array.length()).map { array.getJSONObject(it).optLong("id") }
                    .filter { it != 0L }
            }.orEmpty()
            if (trackIds.size <= fromTracks.size) fromTracks
            else {
                // tracks 被截断时按 trackIds 分批补全
                val known = fromTracks.associateBy { it.remoteId }
                trackIds.chunked(100).flatMap { chunk ->
                    val missing = chunk.filter { it.toString() !in known }
                    val fetched = if (missing.isEmpty()) emptyList() else {
                        val ids = missing.joinToString(",", "[", "]")
                        val array = neteaseGet(
                            "/api/song/detail/?ids=" + URLEncoder.encode(ids, "UTF-8"), cookie,
                        ).optJSONArray("songs")
                        array?.let { songsArray ->
                            (0 until songsArray.length())
                                .map { neteaseSong(songsArray.getJSONObject(it)) }
                        }.orEmpty()
                    }
                    val byId = (fetched + fromTracks).associateBy { it.remoteId }
                    chunk.mapNotNull { byId[it.toString()] }
                }
            }
        }
        MusicService.QQ -> {
            val gtk = onlineQqGtk(onlineCookieValue(cookie, "p_skey").orEmpty())
            val uin = onlineCookieValue(cookie, "uin")?.filter { it.isDigit() }.orEmpty()
            val url = "https://c.y.qq.com/qzone/fcgi-bin/fcg_ucc_getcdinfo_byids_cp.fcg" +
                "?type=1&json=1&utf8=1&onlysong=0&disstid=${playlist.id}" +
                "&format=json&g_tk=$gtk&loginUin=$uin&hostUin=0" +
                "&inCharset=utf8&outCharset=utf-8&notice=0&platform=yqq.json&needNewCode=0"
            val cd = qqGet(url, cookie).optJSONArray("cdlist")?.optJSONObject(0)
                ?: error("这个歌单读不出来，登录可能过期了，退出后重新登录试试")
            val array = cd.optJSONArray("songlist")
                ?: error("这个歌单读不出来，登录可能过期了，退出后重新登录试试")
            (0 until array.length()).map { i ->
                val item = array.getJSONObject(i)
                val singers = item.optJSONArray("singer")
                val albumMid = item.optString("albummid")
                RemoteSong(
                    remoteId = item.optString("songmid"),
                    title = item.optString("songname").ifBlank { "未命名" },
                    artist = singers?.let { singersArray ->
                        (0 until singersArray.length()).joinToString(" / ") {
                            singersArray.getJSONObject(it).optString("name")
                        }
                    }.orEmpty(),
                    album = item.optString("albumname"),
                    coverUrl = if (albumMid.isNotBlank())
                        "https://y.gtimg.cn/music/photo_new/T002R300x300M000$albumMid.jpg"
                    else "",
                )
            }.filter { it.remoteId.isNotBlank() }
        }
    }
    check(songs.isNotEmpty()) { "「${playlist.name}」里没读到歌，没导入。登录可能过期了，重新登录试试" }
    songs
}

/** 导入成播放列表条目（去重在调用方按 source+remoteId 做）。 */
internal fun remoteSongsToTracks(
    service: MusicService,
    playlistName: String,
    songs: List<RemoteSong>,
): List<MusicTrack> = songs.map { song ->
    MusicTrack(
        id = Uuid.random().toString(),
        uri = "",
        title = song.title,
        addedAt = System.currentTimeMillis(),
        source = if (service == MusicService.QQ) "qq" else "netease",
        remoteId = song.remoteId,
        artist = song.artist,
        album = song.album,
        coverUrl = song.coverUrl,
        playlistName = playlistName,
    )
}

/**
 * 现解析在线播放地址。拿不到（VIP/无版权/登录过期/接口变了）抛明话，
 * 调用方把原话显示在页面上，不假装能播。
 */
internal suspend fun resolveOnlinePlayUrl(
    service: MusicService,
    cookie: String,
    remoteId: String,
): String = withContext(Dispatchers.IO) {
    when (service) {
        MusicService.NETEASE -> {
            val ids = URLEncoder.encode("[$remoteId]", "UTF-8")
            val data = neteaseGet(
                "/api/song/enhance/player/url?id=$remoteId&ids=$ids&br=320000", cookie,
            ).optJSONArray("data")?.optJSONObject(0)
            val url = data?.optString("url").orEmpty()
            check(url.isNotBlank()) {
                "这首拿不到播放地址：可能要网易云会员、没版权，或登录过期了。没假装播放，换一首或重新登录试试"
            }
            url
        }
        MusicService.QQ -> {
            val uin = onlineCookieValue(cookie, "uin")?.filter { it.isDigit() }
                ?.ifBlank { "0" } ?: "0"
            val body = JSONObject()
                .put("comm", JSONObject()
                    .put("uin", uin.toLongOrNull() ?: 0L)
                    .put("format", "json").put("ct", 24).put("cv", 0))
                .put("req_0", JSONObject()
                    .put("module", "vkey.GetVkeyServer")
                    .put("method", "CgiGetVkey")
                    .put("param", JSONObject()
                        .put("guid", "1234567890")
                        .put("songmid", JSONArray().put(remoteId))
                        .put("songtype", JSONArray().put(0))
                        .put("uin", uin)
                        .put("loginflag", 1)
                        .put("platform", "20")))
                .toString()
            val data = JSONObject(
                onlineHttp("https://u.y.qq.com/cgi-bin/musicu.fcg", cookie,
                    "https://y.qq.com/", postBody = body)
            ).optJSONObject("req_0")?.optJSONObject("data")
            val purl = data?.optJSONArray("midurlinfo")?.optJSONObject(0)
                ?.optString("purl").orEmpty()
            check(purl.isNotBlank()) {
                "这首拿不到播放地址：可能要 QQ 音乐会员、没版权，或登录过期了。没假装播放，换一首或重新登录试试"
            }
            if (purl.startsWith("http")) purl
            else (data?.optJSONArray("sip")?.optString(0)
                ?.ifBlank { "https://isure.stream.qqmusic.qq.com/" }
                ?: "https://isure.stream.qqmusic.qq.com/") + purl
        }
    }
}
