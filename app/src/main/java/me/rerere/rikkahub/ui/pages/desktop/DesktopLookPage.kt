package me.rerere.rikkahub.ui.pages.desktop

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.DesktopStyle
import me.rerere.rikkahub.data.datastore.DesktopThemeScheme
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.files.FilesManager
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.theme.CardMaterial
import me.rerere.rikkahub.ui.theme.CardStyleSpec
import me.rerere.rikkahub.ui.theme.CardTexture
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.LocalDarkMode
import me.rerere.rikkahub.ui.theme.ThemeColorSwatches
import me.rerere.rikkahub.ui.theme.cardStyleSpec
import me.rerere.rikkahub.ui.theme.cardSurface
import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors
import me.rerere.rikkahub.ui.theme.materialSliderColors
import me.rerere.rikkahub.ui.theme.materialSwitchColors
import me.rerere.rikkahub.ui.theme.materialTextButtonColors
import org.koin.compose.koinInject
import java.io.File
import java.time.LocalTime
import kotlin.uuid.Uuid

private val LookTabs = listOf(
    "theme" to "主题", "wall" to "壁纸", "icons" to "图标", "widgets" to "组件",
    "text" to "文字", "dock" to "Dock", "palette" to "颜色", "tune" to "微调",
)

private val schemeJson = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }

/** 当前整套（桌面美化 + 主题色 + 皮肤 + 材质 + 桌面布局）打成一个方案。 */
private fun currentScheme(s: Settings, name: String) = DesktopThemeScheme(
    id = Uuid.random().toString(), name = name,
    desktopStyle = s.desktopStyle, themeId = s.themeId,
    customThemeColorArgb = s.customThemeColorArgb,
    cardTexture = s.cardTexture, cardMaterial = s.cardMaterial,
    desktopLayout = s.desktopLayout,
)

private fun applyScheme(s: Settings, sc: DesktopThemeScheme) = s.copy(
    desktopStyle = sc.desktopStyle.copy(lookVersion = maxOf(2, sc.desktopStyle.lookVersion)),
    themeId = sc.themeId.ifBlank { s.themeId },
    customThemeColorArgb = sc.customThemeColorArgb,
    cardTexture = sc.cardTexture, cardMaterial = sc.cardMaterial,
    desktopLayout = sc.desktopLayout,
    activeDesktopSchemeId = sc.id,
)

/**
 * 装扮 / 主屏美化：照 PWA look 页分区——主题（整套主题、主题色/皮肤/材质、方案存取）、壁纸、图标、
 * 组件、文字、Dock、颜色、微调，下面是备份与迁移、恢复默认。全部真落库到 Settings.desktopStyle。
 */
@Composable
fun DesktopLookPage(initialTab: String = "") {
    val nav = LocalNavController.current
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val filesManager = koinInject<FilesManager>()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val spec = LocalCardStyle.current
    val style = settings.desktopStyle
    var tab by rememberSaveable { mutableStateOf(LookTabs.firstOrNull { it.first == initialTab }?.first ?: "theme") }
    var toast by remember { mutableStateOf<String?>(null) }
    var confirmReset by remember { mutableStateOf(false) }

    fun update(f: (Settings) -> Settings) { scope.launch { store.update(f) } }
    fun updateStyle(f: (DesktopStyle) -> DesktopStyle) = update { it.copy(desktopStyle = f(it.desktopStyle)) }
    suspend fun copyImages(uris: List<Uri>): List<String> = withContext(Dispatchers.IO) {
        runCatching { filesManager.createChatFilesByContents(uris) }.getOrDefault(emptyList()).map { it.toString() }
    }

    LaunchedEffect(style.lookVersion) {
        if (style.lookVersion < 2) store.update { s ->
            val (ns, lay) = migrateLook(s); s.copy(desktopStyle = ns, desktopLayout = lay)
        }
    }
    LaunchedEffect(toast) { if (toast != null) { kotlinx.coroutines.delay(2600); toast = null } }

    // ---- 各种选文件 ----
    val wallPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val copied = copyImages(uris)
            if (copied.isNotEmpty()) {
                store.update { s -> s.copy(desktopStyle = s.desktopStyle.copy(
                    wallpaperLibrary = s.desktopStyle.wallpaperLibrary + copied, wallpaper = copied.first())) }
                toast = "壁纸已换上，也放进壁纸库了"
            }
        }
    }
    var iconTarget by remember { mutableStateOf<String?>(null) }
    val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = iconTarget; iconTarget = null
        if (uri == null || target == null) return@rememberLauncherForActivityResult
        scope.launch {
            copyImages(listOf(uri)).firstOrNull()?.let { u ->
                store.update { s -> s.copy(desktopStyle = s.desktopStyle.copy(
                    customIcons = s.desktopStyle.customIcons + (target to u))) }
            }
        }
    }
    var photoTarget by remember { mutableStateOf<String?>(null) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = photoTarget; photoTarget = null
        if (uri == null || target == null) return@rememberLauncherForActivityResult
        scope.launch {
            copyImages(listOf(uri)).firstOrNull()?.let { u ->
                store.update { s -> s.copy(desktopStyle = s.desktopStyle.copy(
                    deskWidgets = s.desktopStyle.deskWidgets.map { if (it.id == target) it.copy(uri = u) else it })) }
            }
        }
    }
    val dockPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            copyImages(listOf(uri)).firstOrNull()?.let { u ->
                store.update { s -> s.copy(desktopStyle = s.desktopStyle.copy(dockBg = u)) }
            }
        }
    }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "字体"
                    val ext = name.substringAfterLast('.', "ttf").lowercase().take(5)
                    val dir = File(context.filesDir, "desk_fonts").apply { mkdirs() }
                    val f = File(dir, Uuid.random().toString() + "." + ext)
                    context.contentResolver.openInputStream(uri)!!.use { input -> f.outputStream().use { input.copyTo(it) } }
                    android.graphics.Typeface.createFromFile(f) // 读不了的字体文件这里就报错
                    "desk_fonts/" + f.name to name.substringBeforeLast('.')
                }.getOrNull()
            }
            if (result == null) toast = "这个字体文件读不了，换一个 .ttf / .otf 试试"
            else {
                store.update { s -> s.copy(desktopStyle = s.desktopStyle.copy(fontPath = result.first, fontName = result.second)) }
                toast = "字体换好了"
            }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val json = schemeJson.encodeToString(DesktopThemeScheme.serializer(), currentScheme(settings, "我的桌面"))
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri)!!.use { it.write(json.toByteArray()) } }.isSuccess
            }
            toast = if (ok) "已导出整套装扮" else "导出没成功"
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val sc = withContext(Dispatchers.IO) {
                runCatching {
                    val text = context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
                    schemeJson.decodeFromString(DesktopThemeScheme.serializer(), text)
                }.getOrNull()
            }
            if (sc == null) toast = "这个文件读不懂，是不是装扮导出的 JSON？"
            else {
                val imported = sc.copy(id = Uuid.random().toString())
                store.update { s -> applyScheme(s, imported).copy(desktopSchemes = s.desktopSchemes + imported) }
                toast = "已导入并换上「${imported.name}」"
            }
        }
    }

    Box(Modifier.fillMaxSize().background(spec.pageBackground.copy(alpha = 1f))) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp).navigationBarsPadding()
        ) {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("‹ 返回", fontSize = 14.sp, color = spec.ink,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { nav.popBackStack() }
                        .padding(horizontal = 6.dp, vertical = 6.dp))
                Spacer(Modifier.weight(1f))
                Text("装扮", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = spec.ink)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(56.dp))
            }
            Text("BEAUTIFY", fontSize = 10.sp, letterSpacing = 3.sp, color = spec.inkSub)
            Text("主屏美化", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = spec.ink, fontFamily = spec.titleFont)
            Text("先换一套主题，再在下面慢慢改细节。", fontSize = 12.sp, color = spec.inkSub)
            Spacer(Modifier.height(14.dp))
            LookPreview(settings, spec)
            Spacer(Modifier.height(16.dp))

            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LookTabs.forEachIndexed { i, (id, label) ->
                    val on = tab == id
                    Column(
                        Modifier.clip(RoundedCornerShape(16.dp))
                            .background(if (on) spec.ink else spec.container.copy(alpha = maxOf(0.85f, spec.container.alpha)))
                            .clickable { tab = id }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("PAGE %02d".format(i + 1), fontSize = 7.sp, letterSpacing = 1.sp,
                            color = if (on) spec.container.copy(alpha = 0.7f) else spec.inkFaint)
                        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            color = if (on) spec.container.copy(alpha = 1f) else spec.ink)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            when (tab) {
                "theme" -> ThemeSection(settings, spec, ::update, onOpenColor = { nav.navigate(Screen.SettingTheme) }) { toast = it }
                "wall" -> WallSection(style, spec, ::updateStyle) {
                    wallPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                "icons" -> IconsSection(settings, spec, ::updateStyle) { id ->
                    iconTarget = id
                    iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                "widgets" -> WidgetsSection(style, spec, ::updateStyle) { id ->
                    photoTarget = id
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                "text" -> TextSection(style, spec, ::updateStyle) {
                    fontPicker.launch(arrayOf("font/*", "application/x-font-ttf", "application/x-font-otf",
                        "application/vnd.ms-opentype", "application/octet-stream"))
                }
                "dock" -> DockSection(settings, spec, ::updateStyle, ::update) {
                    dockPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                "palette" -> PaletteSection(style, spec, ::updateStyle)
                else -> TuneSection(settings, spec, ::updateStyle, ::update)
            }

            Spacer(Modifier.height(20.dp))
            Head("更多", "More", spec)
            LookCard(spec) {
                RowLink("导出整套装扮到文件", "主题色、皮肤、材质、壁纸设置、图标、组件、字体设置、布局一起", spec) {
                    exportLauncher.launch("小猫屋装扮.json")
                }
                RowLink("从文件导入", "导入后直接换上，也存进我的方案", spec) {
                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
                RowLink("恢复默认", "壁纸库、自定义图标、字体、组件都会清掉（主题色/皮肤/材质不动）", spec) {
                    confirmReset = true
                }
                Text("备份里存的是图片在这台手机上的位置，换手机后自己的壁纸/图标图要重新选一下。",
                    fontSize = 10.sp, color = spec.inkFaint, modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(40.dp))
        }

        toast?.let {
            Text(it, fontSize = 12.sp, color = Color.White,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 24.dp)
                    .clip(RoundedCornerShape(50)).background(Color(0xE0303034))
                    .padding(horizontal = 16.dp, vertical = 9.dp))
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("恢复默认？") },
            text = { Text("桌面装扮回到默认样子：壁纸跟皮肤、图标跟皮肤、组件只留最近对话、字体和自定义图标清掉、图标位置回默认。主题色/皮肤/材质不动。") },
            confirmButton = {
                TextButton(colors = materialTextButtonColors(), onClick = {
                    update { s -> s.copy(
                        desktopStyle = DesktopStyle(lookVersion = 2, wallpaper = "skin", gridRows = 6,
                            deskWidgets = listOf(newWidget("recent"))),
                        desktopLayout = "",
                    ) }
                    confirmReset = false; toast = "已恢复默认"
                }) { Text("恢复") }
            },
            dismissButton = { TextButton(colors = materialTextButtonColors(), onClick = { confirmReset = false }) { Text("算了") } },
        )
    }
}

// ---------------------------------------------------------------------------
// 小零件
// ---------------------------------------------------------------------------

@Composable
private fun Head(title: String, en: String, spec: CardStyleSpec) {
    Row(Modifier.padding(start = 4.dp, top = 6.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = spec.ink)
        Spacer(Modifier.width(6.dp))
        Text(en, fontSize = 10.sp, color = spec.inkFaint, fontFamily = spec.titleFont)
    }
}

@Composable
private fun LookCard(spec: CardStyleSpec, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).cardSurface(spec, RoundedCornerShape(spec.groupCorner)).padding(16.dp)) {
        content()
    }
}

@Composable
private fun Note(text: String, spec: CardStyleSpec) =
    Text(text, fontSize = 11.sp, color = spec.inkSub, modifier = Modifier.padding(bottom = 8.dp))

@Composable
private fun Pill(label: String, spec: CardStyleSpec, on: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        label, fontSize = 12.sp, fontWeight = FontWeight.Medium,
        color = if (on) spec.container.copy(alpha = 1f) else spec.ink,
        modifier = modifier.clip(RoundedCornerShape(50))
            .background(if (on) spec.ink else spec.field)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

@Composable
private fun RowLink(title: String, sub: String, spec: CardStyleSpec, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = spec.ink)
            Text(sub, fontSize = 10.5.sp, color = spec.inkSub)
        }
        Text("›", fontSize = 18.sp, color = spec.inkFaint)
    }
}

@Composable
private fun SliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, shown: String, spec: CardStyleSpec, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 12.sp, color = spec.ink, modifier = Modifier.width(76.dp))
        me.rerere.rikkahub.ui.components.ui.SkinSlider(value, onChange, modifier = Modifier.weight(1f), valueRange = range)
        Text(shown, fontSize = 11.sp, color = spec.inkSub, modifier = Modifier.width(44.dp).padding(start = 6.dp))
    }
}

@Composable
private fun SwitchRow(title: String, sub: String, value: Boolean, spec: CardStyleSpec, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, color = spec.ink)
            if (sub.isNotBlank()) Text(sub, fontSize = 10.5.sp, color = spec.inkSub)
        }
        Switch(value, onChange, colors = materialSwitchColors())
    }
}

/** 小手机预览：壁纸 + 时钟 + 两排图标 + Dock，跟着设置实时变。 */
@Composable
private fun LookPreview(settings: Settings, spec: CardStyleSpec) {
    val style = settings.desktopStyle
    val tint = themeTint(settings)
    val accent = themeAccent(spec)
    val (desk, dock) = parseLayout(settings.desktopLayout)
    val now = LocalTime.now()
    Box(Modifier.fillMaxWidth().height(250.dp).cardSurface(spec, RoundedCornerShape(26.dp))) {
        DeskWallpaper(style, spec, tint, Modifier.matchParentSize().clip(RoundedCornerShape(26.dp)))
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            Text("%02d:%02d".format(now.hour, now.minute), fontSize = 30.sp, fontWeight = FontWeight.SemiBold,
                color = spec.ink)
            Text(style.fontName.ifBlank { "系统字体" } + " · " + (IconPacks.firstOrNull { it.first == style.iconPack }?.second ?: ""),
                fontSize = 10.sp, color = spec.inkSub)
            Spacer(Modifier.weight(1f))
            desk.take(8).chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.mapNotNull { desktopEntry(it) }.forEach { e ->
                        AppTile(e, 34.dp, style, spec, tint, accent, 0.3f)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth().cardSurface(spec, RoundedCornerShape(spec.corner + 4.dp), 0.4f).padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                dock.mapNotNull { desktopEntry(it) }.forEach { e -> AppTile(e, 30.dp, style, spec, tint, accent, 0.2f) }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 主题：整套主题 / 主题色 / 皮肤 / 材质 / 我的方案
// ---------------------------------------------------------------------------

@Composable
private fun ThemeSection(
    settings: Settings, spec: CardStyleSpec, update: ((Settings) -> Settings) -> Unit,
    onOpenColor: () -> Unit, toast: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val dark = LocalDarkMode.current
    val context = LocalContext.current
    Head("全部主题", "Theme Store", spec)
    Note("点一下整套换上：主题色、皮肤、材质、壁纸、图标方案一起变。", spec)
    FlowRow(Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), maxItemsInEachRow = 2) {
        LookThemePacks.forEach { p ->
            val on = settings.themeId == p.themeId && settings.cardTexture == p.texture &&
                settings.cardMaterial == p.material && settings.desktopStyle.wallpaper == p.wallpaper &&
                settings.desktopStyle.iconPack == p.iconPack
            val mini = cardStyleSpec(CardTexture.fromId(p.texture), CardMaterial.fromId(p.material), dark, context)
            Column(
                Modifier.weight(1f).cardSurface(mini, RoundedCornerShape(18.dp), if (on) 1f else 0.5f)
                    .border(if (on) 2.dp else 0.dp, if (on) spec.ink else Color.Transparent, RoundedCornerShape(18.dp))
                    .clickable {
                        update { s -> s.copy(themeId = p.themeId, cardTexture = p.texture, cardMaterial = p.material,
                            desktopStyle = s.desktopStyle.copy(wallpaper = p.wallpaper, iconPack = p.iconPack)) }
                        toast("换上「${p.name}」")
                    }
            ) {
                Box(Modifier.fillMaxWidth().height(62.dp).background(wallpaperBrush(p.wallpaper, dark))
                    .background(p.preview.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(3) { Box(Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).background(mini.container.copy(alpha = 1f))) }
                    }
                }
                Column(Modifier.padding(10.dp)) {
                    Text(p.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = mini.accent, fontFamily = mini.titleFont)
                    Text(if (on) "正在用" else p.sub, fontSize = 10.sp, color = mini.inkSub)
                }
            }
        }
    }

    // 主题色 / 皮肤 / 材质：三样各管各的，换一样不动另外两样
    Head("主题色", "Color", spec)
    LookCard(spec) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ThemeColorSwatches.forEach { sw ->
                val on = settings.themeId == sw.themeId
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { update { it.copy(themeId = sw.themeId) } }) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(sw.color)
                        .border(if (on) 2.dp else 0.5.dp, if (on) spec.ink else spec.hair, RoundedCornerShape(12.dp)))
                    Text(sw.label, fontSize = 10.sp, color = spec.inkSub, modifier = Modifier.padding(top = 3.dp))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onOpenColor() }) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (settings.customThemeColorArgb != 0L) Color(settings.customThemeColorArgb.toInt()) else spec.field)
                    .border(if (settings.themeId == "custom_accent") 2.dp else 0.5.dp,
                        if (settings.themeId == "custom_accent") spec.ink else spec.hair, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center) { Text("＋", color = spec.inkSub) }
                Text("选色", fontSize = 10.sp, color = spec.inkSub, modifier = Modifier.padding(top = 3.dp))
            }
        }
        Text("选色 · 自订主题 ›", fontSize = 12.sp, color = spec.accent,
            modifier = Modifier.padding(top = 10.dp).clickable { onOpenColor() })
    }
    Head("皮肤", "Skin", spec)
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CardTexture.entries.forEach { t ->
            val mini = cardStyleSpec(t, CardMaterial.fromId(settings.cardMaterial), dark, context)
            val on = settings.cardTexture == t.id
            Column(
                Modifier.weight(1f).cardSurface(mini, shadowScale = if (on) 0.9f else 0.4f)
                    .border(if (on) 1.8.dp else 0.dp, if (on) mini.accent else Color.Transparent, RoundedCornerShape(mini.corner))
                    .clickable { update { it.copy(cardTexture = t.id) } }
                    .padding(horizontal = 10.dp, vertical = 14.dp)
            ) {
                Text(t.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = mini.accent, fontFamily = mini.titleFont)
                Text(t.english, fontSize = 7.sp, letterSpacing = 1.sp, color = mini.inkSub)
                Spacer(Modifier.height(6.dp))
                Text(if (on) "正在用" else "点我换上", fontSize = 10.sp, color = mini.inkSub)
            }
        }
    }
    Head("材质", "Material", spec)
    LookCard(spec) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CardMaterial.entries.forEach { m ->
                Pill(m.label, spec, on = settings.cardMaterial == m.id) { update { it.copy(cardMaterial = m.id) } }
            }
        }
        Text("主题色、皮肤、材质三样各管各的，换一样不会动另外两样。", fontSize = 10.5.sp, color = spec.inkSub,
            modifier = Modifier.padding(top = 10.dp))
    }

    // 我的方案
    Head("我的方案", "Schemes", spec)
    LookCard(spec) {
        var name by remember { mutableStateOf("") }
        var paste by remember { mutableStateOf("") }
        if (settings.desktopSchemes.isEmpty()) Note("还没存方案。调好样子，起个名字存下来，随时换回。", spec)
        settings.desktopSchemes.forEach { sc ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(sc.name + if (sc.id == settings.activeDesktopSchemeId) " · 用着" else "", fontSize = 13.sp,
                        color = spec.ink, fontWeight = if (sc.id == settings.activeDesktopSchemeId) FontWeight.SemiBold else FontWeight.Normal)
                    Text("${CardTexture.fromId(sc.cardTexture).label} · ${CardMaterial.fromId(sc.cardMaterial).label}",
                        fontSize = 10.sp, color = spec.inkSub)
                }
                TextButton(colors = materialTextButtonColors(), onClick = { update { applyScheme(it, sc) }; toast("已换上「${sc.name}」") }) { Text("换上", fontSize = 12.sp) }
                TextButton(colors = materialTextButtonColors(), onClick = {
                    clipboard.setText(AnnotatedString(schemeJson.encodeToString(DesktopThemeScheme.serializer(), sc)))
                    toast("「${sc.name}」已复制，粘贴就能导入")
                }) { Text("导出", fontSize = 12.sp) }
                TextButton(colors = materialTextButtonColors(), onClick = {
                    update { s -> s.copy(desktopSchemes = s.desktopSchemes.filter { it.id != sc.id },
                        activeDesktopSchemeId = if (s.activeDesktopSchemeId == sc.id) "" else s.activeDesktopSchemeId) }
                }) { Text("删", fontSize = 12.sp) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(name, { name = it }, singleLine = true, placeholder = { Text("方案名字", fontSize = 12.sp) },
                modifier = Modifier.weight(1f), colors = materialOutlinedTextFieldColors())
            Spacer(Modifier.width(8.dp))
            Pill("把现在这套存成方案", spec, on = true) {
                val n = name.trim().ifBlank { "方案 ${settings.desktopSchemes.size + 1}" }
                update { s -> val sc = currentScheme(s, n); s.copy(desktopSchemes = s.desktopSchemes + sc, activeDesktopSchemeId = sc.id) }
                name = ""; toast("已存「$n」")
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(paste, { paste = it }, singleLine = true, placeholder = { Text("粘贴方案 JSON 导入", fontSize = 12.sp) },
                modifier = Modifier.weight(1f), colors = materialOutlinedTextFieldColors())
            Spacer(Modifier.width(8.dp))
            Pill("导入", spec) {
                runCatching { schemeJson.decodeFromString(DesktopThemeScheme.serializer(), paste.trim()) }
                    .onSuccess { sc ->
                        val imported = sc.copy(id = Uuid.random().toString())
                        update { s -> applyScheme(s, imported).copy(desktopSchemes = s.desktopSchemes + imported) }
                        paste = ""; toast("已导入并换上「${imported.name}」")
                    }
                    .onFailure { toast("这段 JSON 读不懂，检查一下复制全了没") }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 壁纸
// ---------------------------------------------------------------------------

@Composable
private fun WallSection(style: DesktopStyle, spec: CardStyleSpec, updateStyle: ((DesktopStyle) -> DesktopStyle) -> Unit, onAdd: () -> Unit) {
    val dark = LocalDarkMode.current
    Head("壁纸", "Wallpaper", spec)
    LookCard(spec) {
        Note("上传桌面背景，调模糊和变暗。", spec)
        Pill("＋ 添加壁纸", spec, on = true, modifier = Modifier.align(Alignment.CenterHorizontally)) { onAdd() }
        Spacer(Modifier.height(12.dp))
        SliderRow("模糊", style.wallpaperBlur.toFloat(), 0f..30f, "${style.wallpaperBlur}", spec) {
            v -> updateStyle { it.copy(wallpaperBlur = v.toInt()) } }
        SliderRow("变暗", style.wallpaperDim.toFloat(), 0f..70f, "${style.wallpaperDim}%", spec) {
            v -> updateStyle { it.copy(wallpaperDim = v.toInt()) } }
        Text("模糊只对自己上传的图有效（Android 12 以上）。", fontSize = 10.sp, color = spec.inkFaint)
    }
    Head("壁纸库", "Library", spec)
    LookCard(spec) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            WallpaperPresets.forEach { (id, label) ->
                val on = style.wallpaper == id || (id == "skin" && style.wallpaper.isBlank())
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(width = 54.dp, height = 84.dp).clip(RoundedCornerShape(12.dp))
                        .then(if (id == "skin") Modifier.background(spec.pageBackground.copy(alpha = 1f)) else Modifier.background(wallpaperBrush(id, dark)))
                        .border(if (on) 2.dp else 0.5.dp, if (on) spec.ink else spec.hair, RoundedCornerShape(12.dp))
                        .clickable { updateStyle { it.copy(wallpaper = id) } })
                    Text(label, fontSize = 10.sp, color = spec.inkSub, modifier = Modifier.padding(top = 3.dp))
                }
            }
            style.wallpaperLibrary.forEachIndexed { i, uri ->
                val on = style.wallpaper == uri
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(width = 54.dp, height = 84.dp)) {
                        AsyncImage(uri, "壁纸", Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                            .border(if (on) 2.dp else 0.5.dp, if (on) spec.ink else spec.hair, RoundedCornerShape(12.dp))
                            .clickable { updateStyle { it.copy(wallpaper = uri) } }, contentScale = ContentScale.Crop)
                        Box(Modifier.align(Alignment.TopEnd).padding(3.dp).size(18.dp).clip(CircleShape)
                            .background(Color(0xCC3A3A3C))
                            .clickable { updateStyle { s -> s.copy(wallpaperLibrary = s.wallpaperLibrary - uri,
                                wallpaper = if (s.wallpaper == uri) "skin" else s.wallpaper) } },
                            contentAlignment = Alignment.Center) { Text("×", color = Color.White, fontSize = 11.sp) }
                    }
                    Text("我的 ${i + 1}", fontSize = 10.sp, color = spec.inkSub, modifier = Modifier.padding(top = 3.dp))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(width = 54.dp, height = 84.dp).clip(RoundedCornerShape(12.dp)).background(spec.field)
                    .clickable { onAdd() }, contentAlignment = Alignment.Center) { Text("＋", color = spec.inkSub, fontSize = 20.sp) }
                Text("上传", fontSize = 10.sp, color = spec.inkSub, modifier = Modifier.padding(top = 3.dp))
            }
        }
        Text("「跟皮肤」= 皮肤的页底色 + 主题色两团柔光，换皮肤、换主题色时跟着变。", fontSize = 10.sp,
            color = spec.inkFaint, modifier = Modifier.padding(top = 8.dp))
    }
}

// ---------------------------------------------------------------------------
// 图标：图标方案 + 每个应用自己换图
// ---------------------------------------------------------------------------

@Composable
private fun IconsSection(settings: Settings, spec: CardStyleSpec, updateStyle: ((DesktopStyle) -> DesktopStyle) -> Unit, onPick: (String) -> Unit) {
    val style = settings.desktopStyle
    val tint = themeTint(settings)
    val accent = themeAccent(spec)
    Head("图标方案", "Icon Pack", spec)
    LookCard(spec) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            IconPacks.forEach { (id, label) ->
                val on = style.iconPack == id
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp))
                        .background(if (on) spec.field else Color.Transparent)
                        .clickable { updateStyle { it.copy(iconPack = id, followSkin = true) } }
                        .padding(8.dp)) {
                    AppTile(DesktopEntries[0], 42.dp, style.copy(iconPack = id, followSkin = true, customIcons = emptyMap()),
                        spec, tint, accent, 0.4f)
                    Spacer(Modifier.height(4.dp))
                    Text(label, fontSize = 10.5.sp, color = if (on) spec.ink else spec.inkSub,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
        Text("图标块跟着皮肤和材质走；「主题色底」用你选的主题色。", fontSize = 10.sp, color = spec.inkFaint,
            modifier = Modifier.padding(top = 8.dp))
    }
    Head("图标", "Icons", spec)
    LookCard(spec) {
        Note("点图标换成自己的图片，换过的右上角有 × 可以还原。", spec)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(10.dp), maxItemsInEachRow = 5) {
            DesktopEntries.forEach { e ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box {
                        AppTile(e, 46.dp, style, spec, tint, accent, 0.4f, Modifier.clickable { onPick(e.id) })
                        if (style.customIcons.containsKey(e.id)) {
                            Box(Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape).background(Color(0xCC3A3A3C))
                                .clickable { updateStyle { it.copy(customIcons = it.customIcons - e.id) } },
                                contentAlignment = Alignment.Center) { Text("×", color = Color.White, fontSize = 11.sp) }
                        }
                    }
                    Text(e.label, fontSize = 10.sp, color = spec.inkSub, maxLines = 1, modifier = Modifier.padding(top = 3.dp))
                }
            }
        }
        if (style.customIcons.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Pill("全部还原", spec) { updateStyle { it.copy(customIcons = emptyMap()) } }
        }
    }
}

// ---------------------------------------------------------------------------
// 组件
// ---------------------------------------------------------------------------

@Composable
private fun WidgetsSection(style: DesktopStyle, spec: CardStyleSpec, updateStyle: ((DesktopStyle) -> DesktopStyle) -> Unit, onPickPhoto: (String) -> Unit) {
    Head("已添加", "On Desktop", spec)
    LookCard(spec) {
        if (style.deskWidgets.isEmpty()) Note("桌面上还没有组件，从下面的仓库加一个。", spec)
        style.deskWidgets.forEachIndexed { i, w ->
            val def = widgetDef(w.type)
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(def?.name ?: w.type, fontSize = 13.sp, color = spec.ink, fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f))
                    Text("↑", fontSize = 15.sp, color = if (i > 0) spec.ink else spec.inkFaint,
                        modifier = Modifier.clickable(enabled = i > 0) {
                            updateStyle { s -> val l = s.deskWidgets.toMutableList(); val t = l[i]; l[i] = l[i - 1]; l[i - 1] = t; s.copy(deskWidgets = l) }
                        }.padding(horizontal = 8.dp))
                    Text("↓", fontSize = 15.sp, color = if (i < style.deskWidgets.lastIndex) spec.ink else spec.inkFaint,
                        modifier = Modifier.clickable(enabled = i < style.deskWidgets.lastIndex) {
                            updateStyle { s -> val l = s.deskWidgets.toMutableList(); val t = l[i]; l[i] = l[i + 1]; l[i + 1] = t; s.copy(deskWidgets = l) }
                        }.padding(horizontal = 8.dp))
                    Pill("移除", spec) { updateStyle { s -> s.copy(deskWidgets = s.deskWidgets.filter { it.id != w.id }) } }
                }
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    (def?.sizes ?: listOf(w.size)).forEach { sz ->
                        Pill(sz.replace("x", "×"), spec, on = w.size == sz) {
                            updateStyle { s -> s.copy(deskWidgets = s.deskWidgets.map { if (it.id == w.id) it.copy(size = sz) else it }) }
                        }
                    }
                    if (w.type == "photo") Pill(if (w.uri.isBlank()) "选照片" else "换照片", spec) { onPickPhoto(w.id) }
                }
            }
        }
        Text("组件排在桌面最前面，图标接在后面；放不下会自动翻到下一页。尺寸是「列×行」。",
            fontSize = 10.sp, color = spec.inkFaint, modifier = Modifier.padding(top = 6.dp))
    }
    Head("组件仓库", "Widgets", spec)
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), maxItemsInEachRow = 2) {
        DeskWidgetCatalog.forEach { def ->
            val n = style.deskWidgets.count { it.type == def.type }
            Column(Modifier.weight(1f).cardSurface(spec, RoundedCornerShape(20.dp), 0.5f).padding(14.dp)) {
                Text(def.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = spec.ink)
                Text(def.desc, fontSize = 10.5.sp, color = spec.inkSub, maxLines = 2)
                Text(def.sizes.joinToString(" / ") { it.replace("x", "×") }, fontSize = 9.5.sp, color = spec.inkFaint,
                    modifier = Modifier.padding(vertical = 4.dp))
                Pill(if (n > 0) "已添加 $n · 再加一个" else "添加", spec, on = n == 0) {
                    updateStyle { s -> s.copy(deskWidgets = s.deskWidgets + newWidget(def.type)) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 文字
// ---------------------------------------------------------------------------

@Composable
private fun TextSection(style: DesktopStyle, spec: CardStyleSpec, updateStyle: ((DesktopStyle) -> DesktopStyle) -> Unit, onUpload: () -> Unit) {
    val context = LocalContext.current
    val font = remember(style.fontPath) { loadDeskFont(context, style.fontPath) }
    Head("文字", "Type", spec)
    LookCard(spec) {
        Note("换桌面字体、调字号，决定图标下面要不要名字。", spec)
        Text("小猫屋 TuTooth 0123", fontSize = 22.sp * style.fontScale.coerceIn(0.75f, 1.5f), fontFamily = font,
            color = spec.ink, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(spec.field)
                .padding(horizontal = 14.dp, vertical = 16.dp))
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("字体", fontSize = 13.sp, color = spec.ink)
                Text(style.fontName.ifBlank { "系统字体" }, fontSize = 10.5.sp, color = spec.inkSub)
            }
            Pill("上传字体", spec, on = true) { onUpload() }
            if (style.fontPath.isNotBlank()) {
                Spacer(Modifier.width(6.dp))
                Pill("清除", spec) { updateStyle { it.copy(fontPath = "", fontName = "") } }
            }
        }
        Spacer(Modifier.height(8.dp))
        SliderRow("字号", style.fontScale * 100f, 75f..150f, "${(style.fontScale * 100).toInt()}%", spec) { v ->
            updateStyle { it.copy(fontScale = ((v / 5f).toInt() * 5) / 100f) }
        }
        SwitchRow("显示图标名字", "桌面图标下面的小字", style.showLabels, spec) { v -> updateStyle { it.copy(showLabels = v) } }
        Text("字体支持 .ttf / .otf；只用在桌面图标名字和小组件上。", fontSize = 10.sp, color = spec.inkFaint)
    }
}

// ---------------------------------------------------------------------------
// Dock
// ---------------------------------------------------------------------------

@Composable
private fun DockSection(
    settings: Settings, spec: CardStyleSpec,
    updateStyle: ((DesktopStyle) -> DesktopStyle) -> Unit,
    update: ((Settings) -> Settings) -> Unit,
    onPickBg: () -> Unit,
) {
    val style = settings.desktopStyle
    val tint = themeTint(settings)
    val accent = themeAccent(spec)
    val (desk, dock) = parseLayout(settings.desktopLayout)
    var slot by remember { mutableStateOf(-1) }
    Head("Dock", "Dock", spec)
    LookCard(spec) {
        Box(Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(spec.corner + 6.dp)).background(spec.field)
            .clickable { onPickBg() }, contentAlignment = Alignment.Center) {
            if (style.dockBg.isNotBlank()) AsyncImage(style.dockBg, "Dock 背景", Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop, alpha = style.dockOpacity.coerceIn(0.1f, 1f))
            else Text("点击上传 DOCK 栏背景", fontSize = 12.sp, color = spec.inkSub)
        }
        Spacer(Modifier.height(8.dp))
        SliderRow("透明度", style.dockOpacity * 100f, 10f..100f, "${(style.dockOpacity * 100).toInt()}%", spec) { v ->
            updateStyle { it.copy(dockOpacity = v / 100f) }
        }
        if (style.dockBg.isNotBlank()) Pill("还原 Dock 栏背景", spec) { updateStyle { it.copy(dockBg = "") } }
    }
    Head("Dock 里放什么", "Apps", spec)
    LookCard(spec) {
        Note("点一格，再从下面挑一个应用放进去；换下来的回到桌面。", spec)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            dock.forEachIndexed { i, id ->
                val e = desktopEntry(id)
                if (e != null) Column(horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                        .background(if (slot == i) spec.field else Color.Transparent)
                        .clickable { slot = if (slot == i) -1 else i }.padding(6.dp)) {
                    AppTile(e, 42.dp, style, spec, tint, accent, 0.4f)
                    Text(e.label, fontSize = 10.sp, color = spec.inkSub, modifier = Modifier.padding(top = 3.dp))
                }
            }
        }
        if (slot >= 0) {
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                desk.mapNotNull { desktopEntry(it) }.forEach { e ->
                    Pill(e.label, spec) {
                        val k = dock.toMutableList(); val d = desk.toMutableList()
                        val old = k[slot]; k[slot] = e.id
                        val at = d.indexOf(e.id); if (at >= 0) d[at] = old else d += old
                        update { it.copy(desktopLayout = layoutString(d, k)) }
                        slot = -1
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 颜色（每块透明度）
// ---------------------------------------------------------------------------

@Composable
private fun PaletteSection(style: DesktopStyle, spec: CardStyleSpec, updateStyle: ((DesktopStyle) -> DesktopStyle) -> Unit) {
    Head("颜色", "Color", spec)
    LookCard(spec) {
        SwitchRow("跟皮肤走", "开着=图标、组件、文字颜色都随皮肤/材质/主题色；关掉才用下面的透明度", style.followSkin, spec) { v ->
            updateStyle { it.copy(followSkin = v) }
        }
        if (!style.followSkin) {
            Spacer(Modifier.height(6.dp))
            fun pct(v: Float) = "${(v * 100).toInt()}%"
            SliderRow("图标底色", style.iconBaseAlpha, 0f..1f, pct(style.iconBaseAlpha), spec) { v -> updateStyle { it.copy(iconBaseAlpha = v) } }
            SliderRow("图标主色", style.iconMainAlpha, 0f..1f, pct(style.iconMainAlpha), spec) { v -> updateStyle { it.copy(iconMainAlpha = v) } }
            SliderRow("图标名字", style.iconTitleAlpha, 0f..1f, pct(style.iconTitleAlpha), spec) { v -> updateStyle { it.copy(iconTitleAlpha = v) } }
            SliderRow("面板底色", style.widgetBaseAlpha, 0f..1f, pct(style.widgetBaseAlpha), spec) { v -> updateStyle { it.copy(widgetBaseAlpha = v) } }
            SliderRow("面板辅助", style.widgetAuxAlpha, 0f..1f, pct(style.widgetAuxAlpha), spec) { v -> updateStyle { it.copy(widgetAuxAlpha = v) } }
            SliderRow("文字主色", style.widgetTextAlpha, 0f..1f, pct(style.widgetTextAlpha), spec) { v -> updateStyle { it.copy(widgetTextAlpha = v) } }
            SliderRow("文字辅色", style.widgetSubAlpha, 0f..1f, pct(style.widgetSubAlpha), spec) { v -> updateStyle { it.copy(widgetSubAlpha = v) } }
            SliderRow("强调色", style.widgetAccentAlpha, 0f..1f, pct(style.widgetAccentAlpha), spec) { v -> updateStyle { it.copy(widgetAccentAlpha = v) } }
            Spacer(Modifier.height(6.dp))
            Pill("重置透明度", spec) {
                updateStyle { s -> val d = DesktopStyle(); s.copy(iconBaseAlpha = d.iconBaseAlpha, iconMainAlpha = d.iconMainAlpha,
                    iconTitleAlpha = d.iconTitleAlpha, widgetBaseAlpha = d.widgetBaseAlpha, widgetAuxAlpha = d.widgetAuxAlpha,
                    widgetTextAlpha = d.widgetTextAlpha, widgetSubAlpha = d.widgetSubAlpha, widgetAccentAlpha = d.widgetAccentAlpha) }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 微调（相当于 PWA 的 CSS 变量，不用写代码）
// ---------------------------------------------------------------------------

@Composable
private fun TuneSection(
    settings: Settings, spec: CardStyleSpec,
    updateStyle: ((DesktopStyle) -> DesktopStyle) -> Unit,
    update: ((Settings) -> Settings) -> Unit,
) {
    val style = settings.desktopStyle
    Head("微调", "Fine Tune", spec)
    LookCard(spec) {
        Note("PWA 里写 CSS 变量调的那些，这里直接拖。", spec)
        SliderRow("图标大小", style.iconSize.toFloat(), 40f..72f, "${style.iconSize}dp", spec) { v -> updateStyle { it.copy(iconSize = v.toInt()) } }
        SliderRow("图标圆角", style.iconCorner.toFloat(), 8f..50f, "${style.iconCorner}%", spec) { v -> updateStyle { it.copy(iconCorner = v.toInt()) } }
        SliderRow("阴影", style.shadow.toFloat(), 0f..100f, "${style.shadow}", spec) { v -> updateStyle { it.copy(shadow = v.toInt()) } }
        GridDensityRow(style) { next -> updateStyle { next } }
    }
    LookCard(spec) {
        SwitchRow("图标描边", "关掉「跟皮肤走」后生效", style.strokeEnabled, spec) { v -> updateStyle { it.copy(strokeEnabled = v) } }
        SliderRow("描边粗细", style.outlineWidth, 0.5f..4f, "%.1f".format(style.outlineWidth), spec) { v -> updateStyle { it.copy(outlineWidth = v) } }
        SliderRow("描边透明", style.strokeAlpha, 0f..1f, "${(style.strokeAlpha * 100).toInt()}%", spec) { v -> updateStyle { it.copy(strokeAlpha = v) } }
    }
    LookCard(spec) {
        SwitchRow("开屏", "打开 App 先看开屏，点一下进桌面", settings.splashEnabled, spec) { v -> update { it.copy(splashEnabled = v) } }
    }
}
