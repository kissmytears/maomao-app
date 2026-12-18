package me.rerere.rikkahub.ui.pages.desktop

import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors
import me.rerere.rikkahub.ui.theme.materialSliderColors
import me.rerere.rikkahub.ui.theme.materialSwitchColors

import me.rerere.rikkahub.ui.theme.materialTextButtonColors

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import kotlinx.serialization.json.Json
import me.rerere.rikkahub.data.datastore.DesktopThemeScheme
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.AiBrain01
import me.rerere.hugeicons.stroke.Bookshelf01
import me.rerere.hugeicons.stroke.BubbleChat
import me.rerere.hugeicons.stroke.Calendar03
import me.rerere.hugeicons.stroke.Clock01
import me.rerere.hugeicons.stroke.Favourite
import me.rerere.hugeicons.stroke.GridView
import me.rerere.hugeicons.stroke.Image01
import me.rerere.hugeicons.stroke.Key01
import me.rerere.hugeicons.stroke.Message01
import me.rerere.hugeicons.stroke.MusicNote03
import me.rerere.hugeicons.stroke.PaintBoard
import me.rerere.hugeicons.stroke.Settings02
import me.rerere.hugeicons.stroke.Video01
import me.rerere.hugeicons.stroke.Mic01
import me.rerere.hugeicons.stroke.Sun01
import me.rerere.hugeicons.stroke.Sparkles
import me.rerere.hugeicons.stroke.Book02
import me.rerere.hugeicons.stroke.UserCircle
import me.rerere.rikkahub.AppScope
import me.rerere.rikkahub.Screen
import coil3.compose.AsyncImage
import me.rerere.rikkahub.data.datastore.DesktopStyle
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.ai.provider.ProviderManager
import me.rerere.rikkahub.ui.pages.rooms.refreshHimGreeting
import me.rerere.rikkahub.ui.pages.rooms.WeatherWidgetCard
import me.rerere.rikkahub.ui.pages.rooms.CottageAppLibrarySheet
import me.rerere.rikkahub.ui.theme.CardMaterial
import me.rerere.rikkahub.ui.theme.CardTexture
import me.rerere.rikkahub.ui.theme.CardStyleSpec
import me.rerere.rikkahub.ui.theme.cardStyleSpec
import me.rerere.rikkahub.ui.theme.ThemeColorSwatches
import me.rerere.rikkahub.ui.theme.cardSurface
import org.koin.compose.koinInject
import kotlin.math.roundToInt
import kotlin.uuid.Uuid

/** 桌面入口。real=false 的是占位页，标「还没做」，不假装有功能。 */
data class DesktopEntry(val id: String, val label: String, val icon: ImageVector, val real: Boolean)

val DesktopEntries = listOf(
    DesktopEntry("chat", "聊天", HugeIcons.BubbleChat, true),
    DesktopEntry("assistant", "助手", HugeIcons.UserCircle, true),
    DesktopEntry("memory", "记忆", HugeIcons.AiBrain01, true),
    DesktopEntry("cottage", "小屋", HugeIcons.GridView, true),
    DesktopEntry("diary", "日记", HugeIcons.Book02, true),
    // 无尽夏只是他的存档页列表头装饰，不替换日记；桌面入口叫他的存档
    DesktopEntry("endless", "他的存档", HugeIcons.Sparkles, true),
    DesktopEntry("moments", "朋友圈", HugeIcons.Sparkles, true),
    DesktopEntry("letters", "信箱", HugeIcons.Message01, true),
    DesktopEntry("music", "音乐", HugeIcons.MusicNote03, true),
    DesktopEntry("album", "相册", HugeIcons.Image01, true),
    DesktopEntry("calendar", "纪念日", HugeIcons.Calendar03, true),
    DesktopEntry("favorite", "收藏", HugeIcons.Favourite, true),
    DesktopEntry("history", "历史", HugeIcons.Clock01, true),
    DesktopEntry("coread", "共读", HugeIcons.Bookshelf01, true),
    DesktopEntry("study", "书房", HugeIcons.Book02, true),
    DesktopEntry("mood", "经期", HugeIcons.Favourite, true),
    DesktopEntry("guard", "查岗", HugeIcons.Sparkles, true),
    DesktopEntry("movie", "电影", HugeIcons.Video01, true),
    DesktopEntry("call", "来电", HugeIcons.Mic01, true),
    DesktopEntry("weather", "天气", HugeIcons.Sun01, true),
    DesktopEntry("api", "API", HugeIcons.Key01, true),
    DesktopEntry("appearance", "桌面美化", HugeIcons.PaintBoard, true),
    DesktopEntry("settings", "设置", HugeIcons.Settings02, true),
)

private val DefaultDock = listOf("chat", "memory", "cottage", "settings")

/** 布局存 Settings.desktopLayout：桌面顺序|Dock 顺序，逗号分隔 id。 */
private fun parseLayout(raw: String): Pair<List<String>, List<String>> {
    val all = DesktopEntries.map { it.id }
    if (raw.isBlank()) return all.filter { it !in DefaultDock } to DefaultDock
    val parts = raw.split("|")
    val dock = parts.getOrNull(1)?.split(",")?.filter { it in all }?.ifEmpty { DefaultDock } ?: DefaultDock
    val desk = parts.getOrNull(0)?.split(",")?.filter { it in all && it !in dock }
        ?.let { it + all.filter { id -> id !in it && id !in dock } }
        ?: all.filter { it !in dock }
    return desk to dock
}

/** 壁纸预设：简约灰白默认，其余淡淡的纯色/渐变（照 PWA 灰白）。 */
val WallpaperPresets = listOf(
    "grey_white" to "简约灰白", "white" to "纯白", "pink" to "淡粉",
    "blue" to "淡蓝", "lilac" to "丁香", "cream" to "奶油",
)
fun wallpaperBrush(id: String, dark: Boolean): Brush = when (id) {
    "white" -> Brush.verticalGradient(listOf(Color.White, Color(0xFFF7F7F8)))
    "pink" -> Brush.verticalGradient(listOf(Color(0xFFFFF4F7), Color(0xFFFDE7EE)))
    "blue" -> Brush.verticalGradient(listOf(Color(0xFFF0F5FC), Color(0xFFDCE9F7)))
    "lilac" -> Brush.verticalGradient(listOf(Color(0xFFF5F1FC), Color(0xFFE6DCF5)))
    "cream" -> Brush.verticalGradient(listOf(Color(0xFFFCF8EF), Color(0xFFF3EAD3)))
    else -> Brush.verticalGradient(
        if (dark) listOf(Color(0xFF1C1C1E), Color(0xFF242426))
        else listOf(Color(0xFFF7F7F8), Color(0xFFECECF0)))
}
fun hexColor(hex: String, alpha: Float): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)).copy(alpha = alpha) }
        .getOrDefault(Color.White.copy(alpha = alpha))

val DesktopWidgets = listOf(
    "identity" to "身份卡", "greeting" to "问候", "recent" to "最近对话",
    "photo" to "照片", "sticker" to "文字贴纸", "weather" to "天气",
    "calendar" to "月历", "note" to "便笺", "schedule" to "日程", "met" to "相遇卡",
)

@Composable
fun DesktopPage() {
    val nav = LocalNavController.current
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val repo = koinInject<ConversationRepository>()
    val providerManager = koinInject<ProviderManager>()
    val appScope = koinInject<AppScope>()
    val scope = rememberCoroutineScope()
    val dark = isSystemInDarkTheme()
    val spec = cardStyleSpec(
        CardTexture.fromId(settings.cardTexture),
        CardMaterial.fromId(settings.cardMaterial), dark, LocalContext.current,
    )
    val assistant = settings.getCurrentAssistant()

    val (initialDesk, initialDock) = remember(settings.desktopLayout) { parseLayout(settings.desktopLayout) }
    val desk = remember { mutableStateListOf<String>().apply { addAll(initialDesk) } }
    val dock = remember { mutableStateListOf<String>().apply { addAll(initialDock) } }
    var editing by remember { mutableStateOf(false) }
    var splashDone by rememberSaveable { mutableStateOf(false) }

    // 每次打开桌面自动让他换一句问候，不用点；生成中显示上一句，失败保留旧句。
    LaunchedEffect(Unit) { appScope.launch { refreshHimGreeting(settings, store, providerManager) } }

    var recent by remember { mutableStateOf<List<Conversation>>(emptyList()) }
    LaunchedEffect(assistant.id) {
        recent = runCatching { repo.getRecentConversations(assistant.id, 3) }.getOrDefault(emptyList())
    }

    fun persist() {
        val raw = desk.joinToString(",") + "|" + dock.joinToString(",")
        scope.launch { store.update { it.copy(desktopLayout = raw) } }
    }

    val style = settings.desktopStyle
    fun updateStyle(next: DesktopStyle) {
        scope.launch { store.update { it.copy(desktopStyle = next) } }
    }
    var panelTab by remember { mutableStateOf(0) } // 0 图标 1 组件 2 效果
    var showPanel by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var showLibrary by remember { mutableStateOf(false) }
    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) updateStyle(style.copy(wallpaper = uri.toString())) }
    val widgetIds = style.widgets.split(",").filter { id -> DesktopWidgets.any { it.first == id } }

    fun open(entry: DesktopEntry) {
        if (editing) return
        when (entry.id) {
            "chat" -> nav.navigate(Screen.Chat(Uuid.random().toString()))
            "assistant" -> nav.navigate(Screen.Assistant)
            "memory" -> nav.navigate(Screen.AssistantMemory(assistant.id.toString()))
            "favorite" -> nav.navigate(Screen.Favorite)
            "history" -> nav.navigate(Screen.History)
            "api" -> nav.navigate(Screen.SettingProvider)
            "appearance" -> nav.navigate(Screen.SettingTheme)
            "settings" -> nav.navigate(Screen.Setting)
            "diary" -> nav.navigate(Screen.Diary)
            "endless" -> nav.navigate(Screen.EndlessSummer)
            "moments" -> nav.navigate(Screen.Moments)
            "calendar" -> nav.navigate(Screen.Anniversary)
            "cottage" -> nav.navigate(Screen.Cottage)
            "letters" -> nav.navigate(Screen.Letters)
            "music" -> nav.navigate(Screen.Music)
            "album" -> nav.navigate(Screen.Album)
            "coread" -> nav.navigate(Screen.CoRead)
            "study" -> nav.navigate(Screen.Study)
            "mood" -> nav.navigate(Screen.Mood)
            "guard" -> nav.navigate(Screen.Guard)
            "movie" -> nav.navigate(Screen.Movie)
            "call" -> nav.navigate(Screen.CallInvite)
            "weather" -> nav.navigate(Screen.Weather)
            else -> nav.navigate(Screen.DesktopPlaceholder(entry.id, entry.label))
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (style.wallpaper.startsWith("content://") || style.wallpaper.startsWith("file://")) {
            AsyncImage(style.wallpaper, "壁纸", Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop)
        } else {
            Box(Modifier.fillMaxSize().background(wallpaperBrush(style.wallpaper, dark)))
        }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("测试版", fontSize = 22.sp, fontWeight = FontWeight.SemiBold,
                    fontFamily = spec.titleFont, color = MaterialTheme.colorScheme.onBackground)
                Text("长按图标整理桌面", fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (editing) {
                TextButton(colors = materialTextButtonColors(), onClick = { showAdd = !showAdd }) { Text("添加") }
                TextButton(colors = materialTextButtonColors(), onClick = { showPanel = !showPanel }) { Text("装扮") }
                TextButton(colors = materialTextButtonColors(), onClick = { editing = false; showPanel = false; showAdd = false; persist() }) { Text("完成") }
            }
        }
        Spacer(Modifier.height(14.dp))

        if (editing && showAdd) {
            // 添加小组件：已放的点掉移除，没放的点上添加
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DesktopWidgets.forEach { (id, label) ->
                    val on = id in widgetIds
                    Text(if (on) "−$label" else "+$label", fontSize = 11.sp,
                        color = if (on) spec.accent else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.cardSurface(spec, RoundedCornerShape(8.dp), 0.35f)
                            .clickable {
                                // 照片组件只在这里加，收起在照片卡的编辑行里
                                val next = when {
                                    id == "photo" -> if (on) widgetIds else widgetIds + id
                                    on -> widgetIds - id
                                    else -> widgetIds + id
                                }
                                updateStyle(style.copy(widgets = next.joinToString(",")))
                            }.padding(horizontal = 8.dp, vertical = 5.dp))
                }
                Text("小应用库", fontSize = 11.sp, color = spec.accent,
                    modifier = Modifier.cardSurface(spec, RoundedCornerShape(8.dp), 0.35f)
                        .clickable { showLibrary = true }
                        .padding(horizontal = 8.dp, vertical = 5.dp))
            }
            Spacer(Modifier.height(10.dp))
        }
        // 小组件：身份/问候/最近对话/照片真数据；文字贴纸占位
        widgetIds.forEach { wid ->
            when (wid) {
                "photo" -> DesktopPhotoSection(spec, editing, onRemoveWidget = {
                    updateStyle(style.copy(
                        widgets = (widgetIds - "photo").joinToString(",")))
                })
                "sticker" -> Column(
                    Modifier.fillMaxWidth().cardSurface(spec).padding(14.dp)) {
                    Text("文字贴纸", fontSize = 13.sp,
                        fontFamily = spec.titleFont, color = MaterialTheme.colorScheme.onSurface)
                    Text("还没做，之后放你的贴纸。", fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                "weather" -> WeatherWidgetCard(spec) { nav.navigate(Screen.Weather) }
                "calendar" -> IbCalendarWidget(spec, settings)
                "note" -> IbNoteWidget(spec, settings) { v ->
                    scope.launch { store.update { it.copy(deskNote = v) } } }
                "schedule" -> IbScheduleWidget(spec, settings)
                "met" -> IbMetWidget(spec, settings) {
                    scope.launch { store.update {
                        it.copy(metEpochDay = java.time.LocalDate.now().toEpochDay()) } } }
                "greeting" -> Text(settings.himGreeting.ifBlank { " " }, fontSize = 12.sp, color = spec.accent,
                    modifier = Modifier.cardSurface(spec, RoundedCornerShape(50), shadowScale = 0.4f)
                        .padding(horizontal = 14.dp, vertical = 7.dp))
                else -> {}
            }
            if (wid in listOf("photo","sticker","greeting","weather","calendar","note","schedule","met")) Spacer(Modifier.height(10.dp))
        }
        // 身份/最近对话小组件：最近对话是真数据，点开进会话
        if ("identity" in widgetIds || "recent" in widgetIds) Column(
            Modifier.fillMaxWidth().cardSurface(spec).padding(14.dp)
        ) {
            Text(assistant.name.ifBlank { "哥哥" }, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                fontFamily = spec.titleFont, color = MaterialTheme.colorScheme.onSurface)
            Text(settings.himGreeting.ifBlank { " " }, fontSize = 11.sp, color = spec.accent)
            Spacer(Modifier.height(8.dp))
            if (recent.isEmpty()) {
                Text("还没有最近对话，去聊天里说第一句吧。", fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else recent.forEach { conv ->
                Text(
                    conv.title.ifBlank { "未命名对话" }, fontSize = 12.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                        .combinedClickable { nav.navigate(Screen.Chat(conv.id.toString())) }
                        .padding(vertical = 3.dp),
                )
            }
        }
        Spacer(Modifier.height(18.dp))

        val gridColumns = style.gridColumns.coerceIn(3, 6)
        val gridRows = style.gridRows.coerceIn(0, 8)
        LazyVerticalGrid(
            columns = GridCells.Fixed(gridColumns),
            // 行数定了只占这么多行高（每行约 92dp）内滚；0=不限占满
            modifier = if (gridRows > 0) Modifier.height((gridRows * 92).dp)
                       else Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(if (gridColumns >= 5) 4.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (gridColumns >= 5) 10.dp else 16.dp),
        ) {
            itemsIndexed(desk, key = { _, id -> id }) { index, id ->
                val entry = DesktopEntries.first { it.id == id }
                DesktopIcon(entry, spec, style, flat = false, editing = editing,
                    onClick = { open(entry) },
                    onLongPress = { editing = true },
                    onDragSwap = { dx, dy ->
                        // 按格子宽高估算落点，与目标换位（编辑模式骨架）
                        val colDelta = (dx / 90f).roundToInt()
                        val rowDelta = (dy / 110f).roundToInt()
                        val target = (index + rowDelta * gridColumns + colDelta).coerceIn(0, desk.lastIndex)
                        if (target != index) {
                            val tmp = desk[index]; desk[index] = desk[target]; desk[target] = tmp
                            persist()
                        }
                    })
            }
        }

        if (gridRows > 0) Spacer(Modifier.weight(1f))
        // Dock 透明条（照 PWA Mio 透明条）：编辑模式下点按与桌面首个互换的简化换序，
        // 长按 Dock 图标进编辑；拖动换序与桌面共用 persist。
        Row(
            Modifier.fillMaxWidth().padding(bottom = 18.dp)
                .cardSurface(
                    spec,
                    shape = RoundedCornerShape(spec.corner + 8.dp),
                    shadowScale = 0.8f,
                )
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            dock.forEachIndexed { index, id ->
                val entry = DesktopEntries.first { it.id == id }
                DesktopIcon(entry, spec, style, flat = true, editing = editing,
                    onClick = {
                        if (editing) {
                            // 编辑模式点 Dock 图标：与下一个换序，骨架先行
                            val next = (index + 1) % dock.size
                            val tmp = dock[index]; dock[index] = dock[next]; dock[next] = tmp
                            persist()
                        } else open(entry)
                    },
                    onLongPress = { editing = true },
                    onDragSwap = { dx, _ ->
                        val target = (index + (dx / 80f).roundToInt()).coerceIn(0, dock.lastIndex)
                        if (target != index) {
                            val tmp = dock[index]; dock[index] = dock[target]; dock[target] = tmp
                            persist()
                        }
                    })
            }
        }
        if (editing && showPanel) {
            DesktopStylePanel(spec, style, panelTab, { panelTab = it }, ::updateStyle,
                onPickWallpaper = {
                    wallpaperPicker.launch(
                        androidx.activity.result.PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                schemes = settings.desktopSchemes,
                activeSchemeId = settings.activeDesktopSchemeId,
                splashEnabled = settings.splashEnabled,
                onToggleSplash = { v -> scope.launch { store.update { it.copy(splashEnabled = v) } } },
                themeId = settings.themeId,
                cardTexture = settings.cardTexture,
                cardMaterial = settings.cardMaterial,
                onPickTheme = { id -> scope.launch { store.update { it.copy(themeId = id) } } },
                onPickTexture = { id -> scope.launch { store.update { it.copy(cardTexture = id) } } },
                onPickMaterial = { id -> scope.launch { store.update { it.copy(cardMaterial = id) } } },
                onOpenThemePage = { nav.navigate(Screen.SettingTheme) },
                onSaveScheme = { name ->
                    val scheme = DesktopThemeScheme(
                        id = Uuid.random().toString(), name = name,
                        desktopStyle = settings.desktopStyle,
                        themeId = settings.themeId,
                        customThemeColorArgb = settings.customThemeColorArgb,
                        cardTexture = settings.cardTexture,
                        cardMaterial = settings.cardMaterial,
                        desktopLayout = settings.desktopLayout,
                    )
                    scope.launch {
                        store.update {
                            it.copy(desktopSchemes = it.desktopSchemes + scheme,
                                activeDesktopSchemeId = scheme.id)
                        }
                    }
                },
                onApplyScheme = { scheme ->
                    scope.launch {
                        store.update {
                            it.copy(
                                desktopStyle = scheme.desktopStyle,
                                themeId = scheme.themeId.ifBlank { it.themeId },
                                customThemeColorArgb = scheme.customThemeColorArgb,
                                cardTexture = scheme.cardTexture,
                                cardMaterial = scheme.cardMaterial,
                                desktopLayout = scheme.desktopLayout,
                                activeDesktopSchemeId = scheme.id,
                            )
                        }
                    }
                },
                onDeleteScheme = { scheme ->
                    scope.launch {
                        store.update {
                            it.copy(
                                desktopSchemes = it.desktopSchemes.filter { s -> s.id != scheme.id },
                                activeDesktopSchemeId =
                                    if (it.activeDesktopSchemeId == scheme.id) "" else it.activeDesktopSchemeId,
                            )
                        }
                    }
                },
                onImportScheme = { scheme ->
                    val imported = scheme.copy(id = Uuid.random().toString())
                    scope.launch {
                        store.update {
                            it.copy(desktopSchemes = it.desktopSchemes + imported,
                                activeDesktopSchemeId = imported.id,
                                desktopStyle = imported.desktopStyle,
                                themeId = imported.themeId.ifBlank { it.themeId },
                                customThemeColorArgb = imported.customThemeColorArgb,
                                cardTexture = imported.cardTexture,
                                cardMaterial = imported.cardMaterial,
                                desktopLayout = imported.desktopLayout)
                        }
                    }
                })
        }
    }
    if (showLibrary) {
        CottageAppLibrarySheet(onDismiss = { showLibrary = false })
    }
    if (settings.splashEnabled && !splashDone) {
        SplashOverlay(
            enabled = settings.splashEnabled,
            onToggleEnabled = { v -> scope.launch { store.update { it.copy(splashEnabled = v) } } },
            onEnter = { splashDone = true },
        )
    }
    }
}

@Composable
private fun DesktopIcon(
    entry: DesktopEntry,
    spec: CardStyleSpec,
    style: DesktopStyle,
    flat: Boolean,
    editing: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onDragSwap: (Float, Float) -> Unit,
) {
    var dragX by remember { mutableStateOf(0f) }
    var dragY by remember { mutableStateOf(0f) }
    // Cleos 底栏 Q 弹思路重写：Dock 按下透镜式放大变透、松手弹簧回弹；桌面图标轻一点
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) (if (flat) 1.16f else 1.07f) else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow),
        label = "dockPress",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
            .graphicsLayer {
                scaleX = pressScale
                scaleY = if (flat) 1f - (pressScale - 1f) * 0.45f else pressScale
                alpha = if (pressed && flat) 0.82f else 1f
            }
            .combinedClickable(interactionSource = interaction, indication = null,
                onClick = onClick, onLongClick = onLongPress)
            .pointerInput(editing) {
                if (!editing) return@pointerInput
                detectDragGesturesAfterLongPress(
                    onDragEnd = { onDragSwap(dragX, dragY); dragX = 0f; dragY = 0f },
                    onDragCancel = { dragX = 0f; dragY = 0f },
                ) { change, amount ->
                    change.consume(); dragX += amount.x; dragY += amount.y
                }
            }
            .padding(vertical = 2.dp),
    ) {
        val iconSpec = spec.copy(
            // 图标盒跟全局材质三档走：纯色实、磨砂/液态按 spec 通透，再叠桌面自己的磨砂开关
            container = hexColor(style.iconBaseColor,
                style.iconBaseAlpha * spec.container.alpha *
                    if (style.iconMaterial == "frosted") 0.55f else 1f),
            border = if (style.strokeEnabled) hexColor(style.strokeColor, style.strokeAlpha)
                     else Color.Transparent,
            borderWidth = style.outlineWidth.dp,
            shadowElevation = spec.shadowElevation * (style.shadow / 50f),
            shadowSpot = spec.shadowSpot.copy(alpha = spec.shadowSpot.alpha * style.outlineAlpha * 1.6f),
        )
        Box(
            Modifier.size(52.dp).cardSurface(
                iconSpec,
                RoundedCornerShape(12.dp),
                shadowScale = if (flat) 0.3f else 0.45f,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(entry.icon, entry.label, Modifier.size(24.dp),
                tint = hexColor(style.iconMainColor, style.iconMainAlpha))
        }
        Spacer(Modifier.height(4.dp))
        Text(entry.label, fontSize = 9.5.sp,
            color = hexColor(style.iconTitleColor, style.iconTitleAlpha))
        if (!entry.real) Text("还没做", fontSize = 8.sp, color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
fun DesktopPlaceholderPage(label: String) {
    val nav = LocalNavController.current
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(label, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Text("这一间还没做，哥哥之后一批一批装进来。", fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(18.dp))
        TextButton(colors = materialTextButtonColors(), onClick = { nav.popBackStack() }) { Text("回桌面") }
    }
}

/** 个性化装扮面板（照 Float/PWA 三页）：图标设定 / 组件设定 / 效果调节。
 *  选色只调透明度，不要调色盘和一键配色。 */
@Composable
private fun DesktopStylePanel(
    spec: CardStyleSpec,
    style: DesktopStyle, tab: Int, onTab: (Int) -> Unit,
    update: (DesktopStyle) -> Unit, onPickWallpaper: () -> Unit,
    schemes: List<DesktopThemeScheme> = emptyList(),
    activeSchemeId: String = "",
    splashEnabled: Boolean = true,
    onToggleSplash: (Boolean) -> Unit = {},
    onSaveScheme: (String) -> Unit = {},
    onApplyScheme: (DesktopThemeScheme) -> Unit = {},
    onDeleteScheme: (DesktopThemeScheme) -> Unit = {},
    onImportScheme: (DesktopThemeScheme) -> Unit = {},
    // 主题色/卡片质感/材质挪进桌面美化（宝宝定），系统设置不再放
    themeId: String = "",
    cardTexture: String = "",
    cardMaterial: String = "",
    onPickTheme: (String) -> Unit = {},
    onPickTexture: (String) -> Unit = {},
    onPickMaterial: (String) -> Unit = {},
    onOpenThemePage: () -> Unit = {},
) {
    val clipboard = LocalClipboardManager.current
    var schemeName by remember { mutableStateOf("") }
    var importText by remember { mutableStateOf("") }
    var schemeMsg by remember { mutableStateOf<String?>(null) }
    val schemeJson = remember { Json { ignoreUnknownKeys = true; prettyPrint = true } }
    Column(
        Modifier.fillMaxWidth().padding(bottom = 12.dp)
            .cardSurface(spec, RoundedCornerShape(spec.corner + 6.dp))
            .padding(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf("图标设定", "组件设定", "效果调节", "主题", "方案").forEachIndexed { i, label ->
                Text(label, fontSize = 12.sp,
                    fontWeight = if (tab == i) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (tab == i) Color(0xFF1C1C1E) else Color(0xFF8E8E93),
                    modifier = Modifier.clickable { onTab(i) }.padding(vertical = 4.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        when (tab) {
            0 -> {
                // 壁纸
                Text("壁纸", fontSize = 11.sp, color = Color(0xFF8E8E93))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 6.dp)) {
                    WallpaperPresets.forEach { (id, label) ->
                        Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
                            .background(wallpaperBrush(id, false))
                            .border(if (style.wallpaper == id) 1.5.dp else 0.5.dp,
                                if (style.wallpaper == id) Color(0xFF3A3A3C) else Color(0xFFE7E7EB),
                                RoundedCornerShape(8.dp))
                            .clickable { update(style.copy(wallpaper = id)) },
                            contentAlignment = Alignment.BottomCenter) {
                            Text(label, fontSize = 7.sp, color = Color(0xFF6E6E73))
                        }
                    }
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFF2F2F4))
                        .border(0.5.dp, Color(0xFFE7E7EB), RoundedCornerShape(8.dp))
                        .clickable { onPickWallpaper() },
                        contentAlignment = Alignment.Center) {
                        Text("选图", fontSize = 9.sp, color = Color(0xFF6E6E73))
                    }
                }
                MaterialRow(style.iconMaterial) { update(style.copy(iconMaterial = it)) }
                AlphaRow("图标底色", style.iconBaseAlpha) { update(style.copy(iconBaseAlpha = it)) }
                AlphaRow("图标主色", style.iconMainAlpha) { update(style.copy(iconMainAlpha = it)) }
                AlphaRow("标题字色", style.iconTitleAlpha) { update(style.copy(iconTitleAlpha = it)) }
            }
            1 -> {
                MaterialRow(style.widgetMaterial) { update(style.copy(widgetMaterial = it)) }
                AlphaRow("组件底色", style.widgetBaseAlpha) { update(style.copy(widgetBaseAlpha = it)) }
                AlphaRow("辅助色", style.widgetAuxAlpha) { update(style.copy(widgetAuxAlpha = it)) }
                AlphaRow("文字主色", style.widgetTextAlpha) { update(style.copy(widgetTextAlpha = it)) }
                AlphaRow("文字次色", style.widgetSubAlpha) { update(style.copy(widgetSubAlpha = it)) }
                AlphaRow("强调色", style.widgetAccentAlpha) { update(style.copy(widgetAccentAlpha = it)) }
            }
            4 -> {
                // 桌面美化方案：存多套整套切换，导入导出 JSON（复制/粘贴）
                Text("我的方案（壁纸+图标/组件/效果+主题色+质感+材质整套）",
                    fontSize = 11.sp, color = Color(0xFF8E8E93))
                if (schemes.isEmpty()) {
                    Text("还没存方案，调好样子起个名字存下来。", fontSize = 11.sp,
                        color = Color(0xFF8E8E93), modifier = Modifier.padding(vertical = 6.dp))
                }
                schemes.forEach { scheme ->
                    Row(verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(scheme.name + if (scheme.id == activeSchemeId) " · 用着" else "",
                                fontSize = 12.sp,
                                fontWeight = if (scheme.id == activeSchemeId)
                                    FontWeight.SemiBold else FontWeight.Normal)
                            Text("${scheme.cardTexture} / ${scheme.cardMaterial}",
                                fontSize = 9.sp, color = Color(0xFF8E8E93))
                        }
                        TextButton(colors = materialTextButtonColors(), onClick = { onApplyScheme(scheme); schemeMsg = "已换上「${scheme.name}」" }) {
                            Text("换上", fontSize = 11.sp)
                        }
                        TextButton(colors = materialTextButtonColors(), onClick = {
                            clipboard.setText(AnnotatedString(
                                schemeJson.encodeToString(DesktopThemeScheme.serializer(), scheme)))
                            schemeMsg = "「${scheme.name}」的 JSON 已复制，发给谁都能导入"
                        }) { Text("导出", fontSize = 11.sp) }
                        TextButton(colors = materialTextButtonColors(), onClick = { onDeleteScheme(scheme) }) {
                            Text("删", fontSize = 11.sp)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(schemeName, { schemeName = it },
                        label = { Text("新方案名字", fontSize = 11.sp) },
                        singleLine = true, modifier = Modifier.weight(1f), colors = materialOutlinedTextFieldColors())
                    TextButton(colors = materialTextButtonColors(), enabled = schemeName.isNotBlank(), onClick = {
                        onSaveScheme(schemeName.trim()); schemeMsg = "已存「${schemeName.trim()}」"
                        schemeName = ""
                    }) { Text("存当前", fontSize = 11.sp) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(importText, { importText = it },
                        label = { Text("粘贴方案 JSON 导入", fontSize = 11.sp) },
                        singleLine = true, modifier = Modifier.weight(1f), colors = materialOutlinedTextFieldColors())
                    TextButton(colors = materialTextButtonColors(), enabled = importText.isNotBlank(), onClick = {
                        runCatching {
                            schemeJson.decodeFromString(DesktopThemeScheme.serializer(), importText.trim())
                        }.onSuccess { onImportScheme(it); schemeMsg = "已导入并换上「${it.name}」"; importText = "" }
                            .onFailure { schemeMsg = "这段 JSON 读不懂，检查一下复制全了没" }
                    }) { Text("导入", fontSize = 11.sp) }
                }
                schemeMsg?.let {
                    Text(it, fontSize = 11.sp, color = Color(0xFF6E6E73),
                        modifier = Modifier.padding(vertical = 4.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("开屏", fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Switch(splashEnabled, onToggleSplash, colors = materialSwitchColors())
                }
            }
            3 -> {
                // 主题：主题色大色块+名字 / 卡片质感 / 材质，和方案一起存整套
                Text("主题色", fontSize = 11.sp, color = Color(0xFF8E8E93))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 6.dp)) {
                    ThemeColorSwatches.forEach { swatch ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onPickTheme(swatch.themeId) }) {
                            Box(Modifier.size(width = 44.dp, height = 30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(swatch.color)
                                .border(if (themeId == swatch.themeId) 1.5.dp else 0.5.dp,
                                    if (themeId == swatch.themeId) Color(0xFF3A3A3C) else Color(0xFFE7E7EB),
                                    RoundedCornerShape(8.dp)))
                            Text(swatch.label, fontSize = 9.sp, color = Color(0xFF6E6E73),
                                modifier = Modifier.padding(top = 3.dp))
                        }
                    }
                }
                Text("皮肤", fontSize = 11.sp, color = Color(0xFF8E8E93))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 6.dp)) {
                    // 三套皮肤真预览小卡：齿孔邮票 / 丁香信纸 / 茉莉双框邮戳
                    CardTexture.entries.forEach { texture ->
                        val mini = cardStyleSpec(
                            texture,
                            me.rerere.rikkahub.ui.theme.CardMaterial.fromId(cardMaterial),
                            me.rerere.rikkahub.ui.theme.LocalDarkMode.current,
                            LocalContext.current,
                        )
                        val selected = cardTexture == texture.id
                        Column(
                            modifier = Modifier.weight(1f)
                                .cardSurface(mini, shadowScale = if (selected) 0.9f else 0.4f)
                                .border(
                                    if (selected) 1.6.dp else 0.dp,
                                    if (selected) mini.accent else Color.Transparent,
                                    RoundedCornerShape(mini.corner),
                                )
                                .clickable { onPickTexture(texture.id) }
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                        ) {
                            Text(texture.label, fontSize = 12.sp,
                                fontFamily = mini.titleFont,
                                fontWeight = FontWeight.SemiBold, color = mini.accent)
                            Text(texture.english, fontSize = 7.sp, letterSpacing = 1.sp,
                                color = Color(0xFF8E8E93))
                        }
                    }
                }
                Text("材质", fontSize = 11.sp, color = Color(0xFF8E8E93))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 6.dp)) {
                    CardMaterial.entries.forEach { material ->
                        Text(material.label, fontSize = 11.sp,
                            color = if (cardMaterial == material.id) Color.White else Color(0xFF6E6E73),
                            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                .background(if (cardMaterial == material.id) Color(0xFF3A3A3C) else Color(0xFFF2F2F4))
                                .clickable { onPickMaterial(material.id) }
                                .padding(horizontal = 12.dp, vertical = 5.dp))
                    }
                }
                Text("选色和自定义主题 ›", fontSize = 11.sp, color = spec.accent,
                    modifier = Modifier.clickable { onOpenThemePage() }.padding(vertical = 4.dp))
            }
            else -> {
                GridDensityRow(style, update)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("描边", fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Switch(style.strokeEnabled, { update(style.copy(strokeEnabled = it)) }, colors = materialSwitchColors())
                }
                AlphaRow("描边透明度", style.strokeAlpha) { update(style.copy(strokeAlpha = it)) }
                Text("阴影 ${style.shadow}", fontSize = 11.sp, color = Color(0xFF8E8E93))
                Slider(style.shadow.toFloat(), { update(style.copy(shadow = it.toInt())) },
                    valueRange = 0f..100f, colors = materialSliderColors())
                Text("外轮廓宽度 ${"%.1f".format(style.outlineWidth)}", fontSize = 11.sp,
                    color = Color(0xFF8E8E93))
                Slider(style.outlineWidth, { update(style.copy(outlineWidth = it)) },
                    valueRange = 0.5f..4f, colors = materialSliderColors())
                AlphaRow("外轮廓透明度", style.outlineAlpha) { update(style.copy(outlineAlpha = it)) }
            }
        }
    }
}

@Composable
private fun MaterialRow(current: String, onPick: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 4.dp)) {
        listOf("flat" to "扁平", "frosted" to "磨砂").forEach { (id, label) ->
            Text(label, fontSize = 11.sp,
                color = if (current == id) Color.White else Color(0xFF6E6E73),
                modifier = Modifier.clip(RoundedCornerShape(8.dp))
                    .background(if (current == id) Color(0xFF3A3A3C) else Color(0xFFF2F2F4))
                    .clickable { onPick(id) }
                    .padding(horizontal = 12.dp, vertical = 5.dp))
        }
    }
}

@Composable
private fun AlphaRow(label: String, value: Float, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 11.sp, color = Color(0xFF6E6E73),
            modifier = Modifier.weight(1f))
        Slider(value, onChange, valueRange = 0f..1f, modifier = Modifier.weight(2f), colors = materialSliderColors())
    }
}
