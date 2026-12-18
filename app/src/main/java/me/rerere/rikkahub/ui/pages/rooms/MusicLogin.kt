package me.rerere.rikkahub.ui.pages.rooms

import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors

import me.rerere.rikkahub.ui.theme.materialTextButtonColors

import android.annotation.SuppressLint
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.rerere.rikkahub.data.model.MusicTrack
import me.rerere.rikkahub.ui.theme.CardStyleSpec
import org.json.JSONObject

/**
 * QQ音乐 / 网易云登录，照 Virgo 的真做法复刻（不是骨架）：
 * WebView 打开官方登录页（网易云 y.music.163.com/m/login、QQ y.qq.com），
 * 登录后从 CookieManager 读 Cookie，加密存本机（Virgo 的
 * qq_music_cookie_enc / netease_cookie_enc），另有粘贴 Cookie 备选；
 * 歌单走 c.y.qq.com / music.163.com 接口读（MusicOnline）：读歌单列表、
 * 点导入把歌曲元数据进播放列表、播放时现解析地址。接口调用写好了，
 * 但没在真机上验过真登录成功，页面上也这么明说；接口失败原话显示。
 */
internal enum class MusicService(
    val label: String,
    val loginUrl: String,
    val cookieUrls: List<String>,
    val loginKeys: List<String>,
    val hint: String,
) {
    NETEASE(
        label = "网易云",
        loginUrl = "https://y.music.163.com/m/login",
        cookieUrls = listOf("https://music.163.com", "https://y.music.163.com"),
        loginKeys = listOf("MUSIC_U"),
        hint = "在页面里登录你的网易云账号（网页里微信登录可能用不了，可改用粘贴 Cookie）。" +
            "登录信息只加密保存在本机，用来读你的歌单和播放地址。",
    ),
    QQ(
        label = "QQ音乐",
        loginUrl = "https://y.qq.com/",
        cookieUrls = listOf("https://y.qq.com", "https://c.y.qq.com", "https://qq.com"),
        loginKeys = listOf("qqmusic_key", "qm_keyst", "p_skey"),
        hint = "点页面右上角登录，用 QQ 账号密码或扫码登录（网页里微信登录可能用不了，可改用粘贴 Cookie）。" +
            "登录信息只加密保存在本机，用来读你的歌单和播放地址。",
    ),
}

/** Cookie 加密存本机：AES-GCM，密钥在 AndroidKeyStore 里不落盘明文。 */
internal object MusicCookieVault {
    private const val ALIAS = "maomao_music_cookie"

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return generator.generateKey()
    }

    /** 存成 Base64(iv):Base64(密文)。 */
    fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val body = Base64.encodeToString(cipher.doFinal(plain.toByteArray()), Base64.NO_WRAP)
        return "$iv:$body"
    }

    fun decrypt(enc: String): String? = runCatching {
        val (iv, body) = enc.split(":", limit = 2)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE, key(),
            GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)),
        )
        String(cipher.doFinal(Base64.decode(body, Base64.NO_WRAP)))
    }.getOrNull()
}

/** 从 WebView 的 Cookie 仓库里把这个服务的 Cookie 拼出来；没登录键返回 null。 */
private fun readWebViewCookie(service: MusicService): String? {
    val manager = CookieManager.getInstance()
    val merged = linkedMapOf<String, String>()
    service.cookieUrls.forEach { url ->
        manager.getCookie(url)?.split(";")?.forEach { part ->
            val kv = part.trim().split("=", limit = 2)
            if (kv.size == 2 && kv[0].isNotBlank()) merged[kv[0]] = kv[1]
        }
    }
    if (service.loginKeys.none { merged[it]?.isNotBlank() == true }) return null
    return merged.entries.joinToString("; ") { "${it.key}=${it.value}" }
}

private fun cookieValue(cookie: String, name: String): String? =
    cookie.split(";").map { it.trim() }
        .firstOrNull { it.startsWith("$name=") }?.substringAfter("=")?.takeIf { it.isNotBlank() }

/** QQ 接口要的 g_tk：p_skey 的经典哈希。 */
private fun qqGtk(pSkey: String): Long {
    var hash = 5381L
    pSkey.forEach { hash += (hash shl 5) + it.code }
    return hash and 0x7fffffffL
}

private fun httpGet(url: String, cookie: String, referer: String): String {
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = 10_000
    connection.readTimeout = 10_000
    connection.setRequestProperty("Cookie", cookie)
    connection.setRequestProperty("Referer", referer)
    connection.setRequestProperty(
        "User-Agent",
        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/120.0 Mobile Safari/537.36",
    )
    return connection.inputStream.bufferedReader().use { it.readText() }
}

/**
 * 读歌单列表（只要名字和首数，播放地址等真机验过登录再接
 * isure.stream.qqmusic.qq.com / 网易云 weapi）。
 * 读不到就抛错，页面上照 Virgo 的话说：登录可能过期了。
 */
internal suspend fun fetchPlaylists(service: MusicService, cookie: String): List<String> =
    withContext(Dispatchers.IO) {
        when (service) {
            MusicService.NETEASE -> {
                val account = JSONObject(
                    httpGet("https://music.163.com/api/nuser/account/get", cookie,
                        "https://music.163.com/")
                )
                val uid = account.optJSONObject("account")?.optLong("id", 0L) ?: 0L
                check(uid != 0L) { "没读到歌单。登录可能过期了，退出后重新登录试试" }
                val json = JSONObject(
                    httpGet(
                        "https://music.163.com/api/user/playlist/?offset=0&limit=100&uid=$uid",
                        cookie, "https://music.163.com/",
                    )
                )
                val array = json.optJSONArray("playlist")
                    ?: error("没读到歌单。登录可能过期了，退出后重新登录试试")
                (0 until array.length()).map { i ->
                    val item = array.getJSONObject(i)
                    item.optString("name") + " · " + item.optInt("trackCount") + " 首"
                }
            }
            MusicService.QQ -> {
                val pSkey = cookieValue(cookie, "p_skey").orEmpty()
                val uin = cookieValue(cookie, "uin")?.filter { it.isDigit() }.orEmpty()
                check(uin.isNotBlank()) { "没读到歌单。登录可能过期了，退出后重新登录试试" }
                val url = "https://c.y.qq.com/rsc/fcgi-bin/fcg_get_profile_homepage.fcg" +
                    "?format=json&inCharset=utf8&outCharset=utf-8&notice=0&platform=yqq.json" +
                    "&needNewCode=0&g_tk=${qqGtk(pSkey)}&cid=205360838&reqfrom=1" +
                    "&userid=" + URLEncoder.encode(uin, "UTF-8")
                val json = JSONObject(httpGet(url, cookie, "https://y.qq.com/"))
                val data = json.optJSONObject("data")
                    ?: error("没读到歌单。登录可能过期了，退出后重新登录试试")
                val lists = data.optJSONArray("mydiss")?.let { diss ->
                    (0 until diss.length()).map { i ->
                        val item = diss.getJSONObject(i)
                        item.optString("title") + " · " + item.optInt("song_cnt") + " 首"
                    }
                }.orEmpty()
                val liked = data.optJSONObject("mymusic")?.let { "我喜欢的音乐" }
                listOfNotNull(liked) + lists
            }
        }
    }

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun MusicLoginDialog(
    service: MusicService,
    spec: CardStyleSpec,
    cookieEnc: String,
    onSaveCookie: (String) -> Unit,
    onLogout: () -> Unit,
    onDismiss: () -> Unit,
    // 导入歌单进播放列表，返回实际新增首数（重复的调用方跳过）
    onImportTracks: (List<MusicTrack>) -> Int = { 0 },
) {
    val scope = rememberCoroutineScope()
    var status by remember {
        mutableStateOf(
            if (cookieEnc.isNotBlank()) "已经登录，登录信息加密存在本机。真机还没验过，歌单读不出来就退出重登。"
            else "还没登录。登录后可以导入我喜欢的音乐和你的歌单。"
        )
    }
    var pasteDraft by remember { mutableStateOf("") }
    var playlists by remember { mutableStateOf<List<RemotePlaylist>>(emptyList()) }
    var importingId by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    fun tryReadCookie(fromPage: Boolean) {
        val cookie = readWebViewCookie(service)
        if (cookie != null) {
            onSaveCookie(MusicCookieVault.encrypt(cookie))
            status = "读到登录了，已经加密存在本机。点「读我的歌单」看看能不能读出来（真机待验）。"
        } else if (!fromPage) {
            status = "还没读到登录。先在页面里把账号登上，再点这个；或者粘贴 Cookie。"
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(service.label + "登录", fontSize = 17.sp, fontFamily = spec.titleFont)
                    Text(service.hint, fontSize = 11.sp, lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(colors = materialTextButtonColors(), onClick = onDismiss) { Text("关掉") }
            }
            Text(status, fontSize = 12.sp, color = spec.accent, lineHeight = 18.sp)
            Row {
                TextButton(colors = materialTextButtonColors(), onClick = { webView?.loadUrl(service.loginUrl) }) { Text("刷新登录页", fontSize = 12.sp) }
                TextButton(colors = materialTextButtonColors(), onClick = { tryReadCookie(fromPage = false) }) {
                    Text("我登录好了，读取", fontSize = 12.sp)
                }
                if (cookieEnc.isNotBlank()) {
                    TextButton(colors = materialTextButtonColors(), enabled = !busy, onClick = {
                        val cookie = MusicCookieVault.decrypt(cookieEnc)
                        if (cookie == null) {
                            status = "本机存的登录信息解不开了，退出后重新登录试试。"
                            return@TextButton
                        }
                        busy = true
                        scope.launch {
                            runCatching { fetchRemotePlaylists(service, cookie) }
                                .onSuccess {
                                    playlists = it
                                    status = if (it.isEmpty())
                                        "没读到歌单。登录可能过期了，退出后重新登录试试"
                                    else "读到 ${it.size} 个歌单，点「导入」进播放列表" +
                                        "（真机待验；播放时现解析地址，拿不到会明说）。"
                                }
                                .onFailure {
                                    status = it.message
                                        ?: "没读到歌单。登录可能过期了，退出后重新登录试试"
                                }
                            busy = false
                        }
                    }) { Text(if (busy) "正在读…" else "读我的歌单", fontSize = 12.sp) }
                    TextButton(colors = materialTextButtonColors(), onClick = {
                        onLogout()
                        playlists = emptyList()
                        status = "已经退出，本机存的登录信息删掉了。"
                    }) { Text("退出登录", fontSize = 12.sp) }
                }
            }
            if (playlists.isNotEmpty()) {
                LazyColumn(Modifier.height(180.dp)) {
                    items(playlists, key = { it.id }) { playlist ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                            Text("♪ ${playlist.name} · ${playlist.trackCount} 首",
                                fontSize = 13.sp, modifier = Modifier.weight(1f))
                            TextButton(
                                colors = materialTextButtonColors(),
                                enabled = importingId == null,
                                onClick = {
                                    val cookie = MusicCookieVault.decrypt(cookieEnc)
                                    if (cookie == null) {
                                        status = "本机存的登录信息解不开了，退出后重新登录试试。"
                                        return@TextButton
                                    }
                                    importingId = playlist.id
                                    status = "正在导入「${playlist.name}」…"
                                    scope.launch {
                                        runCatching {
                                            val songs = fetchRemoteSongs(
                                                service, cookie, playlist)
                                            val added = onImportTracks(
                                                remoteSongsToTracks(
                                                    service, playlist.name, songs))
                                            songs.size to added
                                        }.onSuccess { (total, added) ->
                                            status = "「${playlist.name}」读到 $total 首，" +
                                                "新导入 $added 首进播放列表" +
                                                (if (added < total)
                                                    "（${total - added} 首已在列表里，跳过了）"
                                                 else "") +
                                                "。关掉这里就能播，播放地址现解析、" +
                                                "拿不到会明说。"
                                        }.onFailure {
                                            status = it.message
                                                ?: "导入失败。登录可能过期了，重新登录试试"
                                        }
                                        importingId = null
                                    }
                                },
                            ) {
                                Text(if (importingId == playlist.id) "导入中…" else "导入",
                                    fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            // 官方登录页本体：扫码/账号密码都在网页里完成，我们只读 Cookie
            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                tryReadCookie(fromPage = true)
                            }
                        }
                        loadUrl(service.loginUrl)
                        webView = this
                    }
                },
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
            Spacer(Modifier.height(2.dp))
            Row(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    pasteDraft, { pasteDraft = it },
                    placeholder = { Text("或者把 Cookie 粘贴到这里", fontSize = 12.sp) },
                    singleLine = true, modifier = Modifier.weight(1f),
                colors = materialOutlinedTextFieldColors())
                TextButton(colors = materialTextButtonColors(), enabled = pasteDraft.isNotBlank(), onClick = {
                    val cookie = pasteDraft.trim()
                    onSaveCookie(MusicCookieVault.encrypt(cookie))
                    pasteDraft = ""
                    status = if (service.loginKeys.any { cookieValue(cookie, it) != null })
                        "Cookie 已经加密存在本机。点「读我的歌单」看看能不能读出来（真机待验）。"
                    else
                        "Cookie 存下了，但里面没看到登录键，可能读不到歌单，真机待验。"
                }) { Text("存 Cookie") }
            }
            Text("登录信息只加密保存在本机，不往别处发。",
                fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
