package me.rerere.rikkahub.ui.pages.extensions

import android.net.Uri
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import me.rerere.rikkahub.data.model.MiniAppEntry
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.CardGroup
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.theme.CustomColors
import org.koin.compose.koinInject

/** 小应用库（Virgo 创造模式）：他写的小应用都在这里，点开运行，默认不联网。 */
@Composable
fun MiniAppsPage() {
    val store: SettingsStore = koinInject()
    val settings by store.settingsFlow.collectAsStateWithLifecycle()
    val nav = LocalNavController.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        topBar = { LargeFlexibleTopAppBar(title = { Text("小应用") }, navigationIcon = { BackButton() }, scrollBehavior = scrollBehavior, colors = CustomColors.topBarColors) },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = CustomColors.topBarColors.containerColor,
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text("他做的小应用都在这里，默认不联网。让他做一个，说「帮我做一个小应用」就行。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            // 插件 zip：导入（zip 里 index.html，可带 manifest.json 写名字）/ 导出全部小应用为 zip
            val context = LocalContext.current
            var zipNote by remember { mutableStateOf<String?>(null) }
            val importZip = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()) { uri: Uri? ->
                if (uri == null) return@rememberLauncherForActivityResult
                scope.launch {
                    zipNote = runCatching {
                        val entry = readMiniAppZip(context, uri)
                        store.update { st -> st.copy(miniApps = listOf(entry) + st.miniApps) }
                        "导入了「${entry.name}」"
                    }.getOrElse { "导入失败：${it.message}" }
                }
            }
            val exportZip = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
                if (uri == null) return@rememberLauncherForActivityResult
                scope.launch {
                    zipNote = runCatching {
                        writeMiniAppsZip(context, uri, settings.miniApps)
                        "导出了 ${settings.miniApps.size} 个小应用"
                    }.getOrElse { "导出失败：${it.message}" }
                }
            }
            Row {
                TextButton(onClick = { importZip.launch(arrayOf("application/zip", "application/octet-stream")) }) {
                    Text("导入插件 zip")
                }
                TextButton(enabled = settings.miniApps.isNotEmpty(),
                    onClick = { exportZip.launch("mini-apps.zip") }) { Text("导出插件 zip") }
            }
            zipNote?.let { Text(it, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Spacer(Modifier.height(14.dp))
            if (settings.miniApps.isEmpty()) Text("还没有小应用", style = MaterialTheme.typography.bodyLarge)
            settings.miniApps.forEach { app ->
                CardGroup {
                    item(
                        onClick = { nav.navigate(Screen.MiniApp(app.id)) },
                        headlineContent = { Text(app.name.ifBlank { "小应用" }) },
                        supportingContent = { Text("点开运行 · 长按下面删除") },
                    )
                }
                Text("删除这个小应用", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth().clickable { scope.launch { store.update { s -> s.copy(miniApps = s.miniApps.filterNot { it.id == app.id }) } } }.padding(vertical = 8.dp))
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
fun MiniAppPage(id: String) {
    val store: SettingsStore = koinInject()
    val settings by store.settingsFlow.collectAsStateWithLifecycle()
    val app = settings.miniApps.firstOrNull { it.id == id }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        topBar = { LargeFlexibleTopAppBar(title = { Text(app?.name?.ifBlank { "小应用" } ?: "小应用") }, navigationIcon = { BackButton() }, scrollBehavior = scrollBehavior, colors = CustomColors.topBarColors) },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = CustomColors.topBarColors.containerColor,
    ) { pad ->
        if (app == null) {
            Text("这个小应用不见了", Modifier.padding(pad).padding(16.dp))
        } else {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        this.settings.javaScriptEnabled = true
                        this.settings.domStorageEnabled = true
                        // 默认不联网：拦掉 http/https 加载
                        webViewClient = object : android.webkit.WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: android.webkit.WebResourceRequest?): Boolean {
                                val u = request?.url?.toString().orEmpty()
                                return u.startsWith("http://") || u.startsWith("https://")
                            }
                        }
                        loadDataWithBaseURL(null, app.html, "text/html", "utf-8", null)
                    }
                },
                modifier = Modifier.fillMaxSize().padding(pad),
            )
        }
    }
}

/** 读插件 zip：取 index.html（没有就取第一个 .html），名字优先 manifest.json 的 name，其次 zip 文件名。 */
private fun readMiniAppZip(context: android.content.Context, uri: Uri): MiniAppEntry {
    var html: String? = null
    var fallbackHtml: String? = null
    var name = ""
    context.contentResolver.openInputStream(uri)?.use { input ->
        ZipInputStream(input).use { zip ->
            var e = zip.nextEntry
            while (e != null) {
                val base = e.name.substringAfterLast('/').lowercase()
                if (!e.isDirectory && (base.endsWith(".html") || base == "manifest.json")) {
                    val text = zip.readBytes().toString(Charsets.UTF_8)
                    when {
                        base == "index.html" -> html = text
                        base == "manifest.json" ->
                            name = Regex("\"name\"\\s*:\\s*\"([^\"]+)\"").find(text)?.groupValues?.get(1).orEmpty()
                        fallbackHtml == null -> fallbackHtml = text
                    }
                }
                e = zip.nextEntry
            }
        }
    } ?: error("打不开这个 zip")
    val content = html ?: fallbackHtml ?: error("zip 里没有 index.html")
    return MiniAppEntry(UUID.randomUUID().toString(),
        name.ifBlank { "导入的小应用" }, content, System.currentTimeMillis())
}

/** 导出全部小应用：每个一个文件夹，index.html + manifest.json。 */
private fun writeMiniAppsZip(
    context: android.content.Context, uri: Uri, apps: List<MiniAppEntry>,
) {
    context.contentResolver.openOutputStream(uri)?.use { output ->
        ZipOutputStream(output).use { zip ->
            apps.forEachIndexed { i, app ->
                val folder = (app.name.ifBlank { "mini-app" }
                    .replace(Regex("[^\\p{L}\\p{N}_-]+"), "-")) + "-" + (i + 1)
                zip.putNextEntry(ZipEntry("$folder/index.html"))
                zip.write(app.html.toByteArray(Charsets.UTF_8)); zip.closeEntry()
                zip.putNextEntry(ZipEntry("$folder/manifest.json"))
                zip.write(("{\"name\":\"" + app.name.replace("\"", "") + "\"}")
                    .toByteArray(Charsets.UTF_8)); zip.closeEntry()
            }
        }
    } ?: error("写不了这个文件")
}
