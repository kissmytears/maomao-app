package me.rerere.rikkahub.ui.pages.desktop

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.rerere.ai.provider.ProviderManager
import me.rerere.rikkahub.AppScope
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.DeskWidget
import me.rerere.rikkahub.data.datastore.DesktopStyle
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.rikkahub.data.files.FilesManager
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.pages.rooms.refreshHimGreeting
import me.rerere.rikkahub.ui.theme.CardStyleSpec
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.LocalDarkMode
import me.rerere.rikkahub.ui.theme.ThemeColorSwatches
import me.rerere.rikkahub.ui.theme.cardSurface
import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors
import me.rerere.rikkahub.ui.theme.materialTextButtonColors
import org.koin.compose.koinInject
import java.io.File
import kotlin.uuid.Uuid

// ---------------------------------------------------------------------------
// 共用：主题色、字体、壁纸、图标块（桌面和装扮页预览都用）
// ---------------------------------------------------------------------------

/** 主题色的淡色（色卡那一格）：用来铺壁纸柔光、主题色底图标。 */
@Composable
fun themeTint(settings: Settings): Color {
    if (settings.themeId == "custom_accent" && settings.customThemeColorArgb != 0L)
        return Color(settings.customThemeColorArgb.toInt())
    return ThemeColorSwatches.firstOrNull { it.themeId == settings.themeId }?.color
        ?: MaterialTheme.colorScheme.primaryContainer
}

/** 主题色的深色（字、小点、强调）：主题色太浅就退回皮肤强调色。 */
@Composable
fun themeAccent(spec: CardStyleSpec): Color {
    val p = MaterialTheme.colorScheme.primary
    return if (p.luminance() > 0.72f) spec.accent else p
}

fun loadDeskFont(context: Context, path: String): FontFamily? {
    if (path.isBlank()) return null
    val f = File(context.filesDir, path)
    if (!f.isFile) return null
    return runCatching {
        android.graphics.Typeface.createFromFile(f)
        FontFamily(Font(f))
    }.getOrNull()
}

@Composable
fun deskColors(style: DesktopStyle, spec: CardStyleSpec, font: FontFamily?): DeskColors {
    val accent = themeAccent(spec)
    val scale = style.fontScale.coerceIn(0.75f, 1.5f)
    return if (style.followSkin) DeskColors(spec.ink, spec.inkSub, accent, spec.field, font, scale)
    else DeskColors(
        hexColor(style.widgetTextColor, style.widgetTextAlpha),
        hexColor(style.widgetSubColor, style.widgetSubAlpha),
        hexColor(style.widgetAccentColor, style.widgetAccentAlpha),
        hexColor(style.widgetAuxColor, style.widgetAuxAlpha),
        font, scale,
    )
}

/** 壁纸：跟皮肤（皮肤页底 + 主题色两团柔光）/ 预设渐变 / 自己的图（可模糊、变暗）。 */
@Composable
fun DeskWallpaper(style: DesktopStyle, spec: CardStyleSpec, tint: Color, modifier: Modifier = Modifier) {
    val dark = LocalDarkMode.current
    Box(modifier) {
        val w = style.wallpaper
        when {
            isImageWallpaper(w) -> AsyncImage(
                w, "壁纸",
                Modifier.fillMaxSize().then(
                    if (style.wallpaperBlur > 0) Modifier.blur(style.wallpaperBlur.dp) else Modifier),
                contentScale = ContentScale.Crop,
            )
            w == "skin" || w.isBlank() -> Box(
                Modifier.fillMaxSize().background(spec.pageBackground.copy(alpha = 1f))
                    .background(Brush.radialGradient(
                        listOf(tint.copy(alpha = if (dark) 0.16f else 0.34f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(160f, 260f), radius = 900f))
                    .background(Brush.radialGradient(
                        listOf(tint.copy(alpha = if (dark) 0.12f else 0.26f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(1000f, 1900f), radius = 1000f))
            )
            else -> Box(Modifier.fillMaxSize().background(wallpaperBrush(w, dark)))
        }
        if (style.wallpaperDim > 0) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = style.wallpaperDim / 100f)))
        }
    }
}

/** 一个应用图标块：按图标方案画底，换过图就显示自己的图。 */
@Composable
fun AppTile(
    entry: DesktopEntry,
    size: Dp,
    style: DesktopStyle,
    spec: CardStyleSpec,
    tint: Color,
    accent: Color,
    shadowScale: Float = 0.45f,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(size * (style.iconCorner.coerceIn(8, 50) / 100f))
    val custom = style.customIcons[entry.id]
    val pack = style.iconPack
    val (container, glyph) = when {
        !style.followSkin -> hexColor(style.iconBaseColor, style.iconBaseAlpha * spec.container.alpha) to
            hexColor(style.iconMainColor, style.iconMainAlpha)
        pack == "tint" -> lerp(spec.container, tint, 0.55f).copy(alpha = spec.container.alpha) to accent
        pack == "ink" -> spec.ink.copy(alpha = maxOf(0.85f, spec.container.alpha)) to
            spec.container.copy(alpha = 1f)
        pack == "bare" -> Color.Transparent to spec.ink
        else -> spec.container to spec.accent
    }
    val iconSpec = spec.copy(
        container = container,
        border = if (!style.followSkin && style.strokeEnabled) hexColor(style.strokeColor, style.strokeAlpha)
            else if (pack == "bare") Color.Transparent else spec.border,
        borderWidth = if (!style.followSkin) style.outlineWidth.dp else spec.borderWidth,
    )
    val surface = if (pack == "bare" && custom == null && style.followSkin) Modifier
        else Modifier.cardSurface(iconSpec, shape, shadowScale * (style.shadow / 50f).coerceIn(0f, 2f))
    Box(modifier.size(size).then(surface), contentAlignment = Alignment.Center) {
        if (custom != null) {
            AsyncImage(custom, entry.label, Modifier.fillMaxSize().clip(shape), contentScale = ContentScale.Crop)
        } else {
            Icon(entry.icon, entry.label,
                Modifier.size(size * if (pack == "bare") 0.62f else 0.46f), tint = glyph)
        }
    }
}

/** 先于子控件看长按：长按进整理（组件里有自己的点击也能长按）。 */
fun Modifier.longPressFirst(enabled: Boolean, timeout: Long, onLongPress: () -> Unit): Modifier =
    if (!enabled) this else pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val up = withTimeoutOrNull(timeout) { waitForUpOrCancellation(PointerEventPass.Initial) }
            if (up == null) {
                onLongPress()
                // 吃掉这一下剩下的事件，免得松手又算点击
                while (true) {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    ev.changes.forEach { it.consume() }
                    if (ev.changes.all { !it.pressed }) break
                }
            }
        }
    }

// ---------------------------------------------------------------------------
// 桌面（照 PWA 小猫屋：没有标题，组件和图标一格一格排在 4 列网格里，左右翻页，页点，Dock）
// ---------------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DesktopPage() {
    val nav = LocalNavController.current
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val repo = koinInject<ConversationRepository>()
    val providerManager = koinInject<ProviderManager>()
    val filesManager = koinInject<FilesManager>()
    val appScope = koinInject<AppScope>()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val spec = LocalCardStyle.current
    val assistant = settings.getCurrentAssistant()
    val style = settings.desktopStyle

    // 旧桌面迁过来：组件转格子组件、Dock 换 PWA 默认（聊天/记忆/日记/设置）
    LaunchedEffect(style.lookVersion) {
        if (style.lookVersion < 2) {
            store.update { s ->
                val (ns, lay) = migrateLook(s)
                s.copy(desktopStyle = ns, desktopLayout = lay)
            }
        }
    }
    // 每次打开桌面自动让他换一句问候；生成中显示上一句，失败保留旧句。
    LaunchedEffect(Unit) { appScope.launch { refreshHimGreeting(settings, store, providerManager) } }

    var recent by remember { mutableStateOf<List<Conversation>>(emptyList()) }
    LaunchedEffect(assistant.id) {
        recent = runCatching { repo.getRecentConversations(assistant.id, 3) }.getOrDefault(emptyList())
    }

    val (desk, dock) = remember(settings.desktopLayout) { parseLayout(settings.desktopLayout) }
    var editing by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<String?>(null) }
    var splashDone by rememberSaveable { mutableStateOf(false) }
    var noteEditing by remember { mutableStateOf<DeskWidget?>(null) }
    var photoTarget by remember { mutableStateOf<String?>(null) }

    fun updateStyle(f: (DesktopStyle) -> DesktopStyle) {
        scope.launch { store.update { it.copy(desktopStyle = f(it.desktopStyle)) } }
    }
    fun saveLayout(d: List<String>, k: List<String>) {
        scope.launch { store.update { it.copy(desktopLayout = layoutString(d, k)) } }
    }

    /** 整理：点一个再点另一个就换位置（桌面↔桌面、桌面↔Dock、组件↔组件）。 */
    fun tapInEdit(key: String) {
        val first = selected
        if (first == null || first == key) { selected = if (first == key) null else key; return }
        val aIsApp = !first.startsWith("w:"); val bIsApp = !key.startsWith("w:")
        if (aIsApp && bIsApp) {
            val d = desk.toMutableList(); val k = dock.toMutableList()
            val a = first.substringAfter(":"); val b = key.substringAfter(":")
            fun setAt(id: String, value: String) {
                val i = d.indexOf(id); if (i >= 0) { d[i] = value; return }
                val j = k.indexOf(id); if (j >= 0) k[j] = value
            }
            setAt(a, "\u0000"); setAt(b, a); setAt("\u0000", b)
            saveLayout(d, k)
            selected = null
        } else if (!aIsApp && !bIsApp) {
            val a = first.removePrefix("w:"); val b = key.removePrefix("w:")
            updateStyle { s ->
                val l = s.deskWidgets.toMutableList()
                val i = l.indexOfFirst { it.id == a }; val j = l.indexOfFirst { it.id == b }
                if (i >= 0 && j >= 0) { val t = l[i]; l[i] = l[j]; l[j] = t }
                s.copy(deskWidgets = l)
            }
            selected = null
        } else selected = key
    }

    fun open(id: String) {
        when (id) {
            "chat" -> nav.navigate(Screen.Chat(Uuid.random().toString()))
            "assistant" -> nav.navigate(Screen.Assistant)
            "memory" -> nav.navigate(Screen.AssistantMemory(assistant.id.toString()))
            "favorite" -> nav.navigate(Screen.Favorite)
            "history" -> nav.navigate(Screen.History)
            "api" -> nav.navigate(Screen.SettingProvider)
            "appearance" -> nav.navigate(Screen.DesktopLook())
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
            "miniapps" -> nav.navigate(Screen.MiniApps)
            else -> desktopEntry(id)?.let { nav.navigate(Screen.DesktopPlaceholder(it.id, it.label)) }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = photoTarget; photoTarget = null
        if (uri == null || target == null) return@rememberLauncherForActivityResult
        scope.launch {
            val copied = withContext(Dispatchers.IO) {
                runCatching { filesManager.createChatFilesByContents(listOf(uri)) }.getOrDefault(emptyList())
            }
            copied.firstOrNull()?.let { u ->
                updateStyle { s -> s.copy(deskWidgets = s.deskWidgets.map { if (it.id == target) it.copy(uri = u.toString()) else it }) }
            }
        }
    }

    val font = remember(style.fontPath) { loadDeskFont(context, style.fontPath) }
    val colors = deskColors(style, spec, font)
    val tint = themeTint(settings)
    val accent = themeAccent(spec)
    val labelColor = if (style.followSkin) {
        if (isImageWallpaper(style.wallpaper) && style.wallpaperDim >= 25) Color.White.copy(alpha = 0.92f) else spec.ink.copy(alpha = 0.78f)
    } else hexColor(style.iconTitleColor, style.iconTitleAlpha)
    val widgetSpec = if (style.followSkin) spec
        else spec.copy(container = hexColor(style.widgetBaseColor, style.widgetBaseAlpha * spec.container.alpha))
    val longPress = LocalViewConfiguration.current.longPressTimeoutMillis
    val wiggle = rememberInfiniteTransition(label = "wiggle")
    val angle by wiggle.animateFloat(-1.4f, 1.4f,
        infiniteRepeatable(tween(150), RepeatMode.Reverse), label = "angle")

    Box(Modifier.fillMaxSize()) {
        DeskWallpaper(style, spec, tint, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            if (editing) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (selected == null) "点一个，再点另一个就换位置" else "再点一个和它换位置",
                        fontSize = 11.sp, color = labelColor, modifier = Modifier.weight(1f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    EditPill("添加", spec) { nav.navigate(Screen.DesktopLook("widgets")) }
                    Spacer(Modifier.width(6.dp))
                    EditPill("主题", spec) { nav.navigate(Screen.DesktopLook()) }
                    Spacer(Modifier.width(6.dp))
                    EditPill("完成", spec, strong = true) { editing = false; selected = null }
                }
            } else Spacer(Modifier.height(18.dp))

            val cols = style.gridColumns.coerceIn(3, 6)
            val rows = (if (style.gridRows <= 0) 6 else style.gridRows).coerceIn(3, 8)
            val placed = remember(style.deskWidgets, desk, cols, rows) {
                packDesktop(style.deskWidgets, desk, cols, rows)
            }
            val pageCount = maxOf(1, (placed.maxOfOrNull { it.page } ?: 0) + 1)
            val pager = rememberPagerState { pageCount }

            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp)) {
                val cellW = maxWidth / cols
                val cellH = maxHeight / rows
                val labelH = if (style.showLabels) (16f * style.fontScale.coerceIn(0.75f, 1.5f)).dp else 0.dp
                val iconSize = min(min(style.iconSize.coerceIn(40, 72).dp, cellW * 0.8f), cellH - labelH - 8.dp)
                HorizontalPager(pager, Modifier.fillMaxSize(), key = { it }) { p ->
                    Box(
                        Modifier.fillMaxSize().pointerInput(Unit) {
                            detectTapGestures(onLongPress = { editing = true }, onTap = { selected = null })
                        }
                    ) {
                        placed.filter { it.page == p }.forEach { pl ->
                            Box(
                                Modifier.offset(x = cellW * pl.col, y = cellH * pl.row)
                                    .size(cellW * pl.w, cellH * pl.h),
                                contentAlignment = Alignment.Center,
                            ) {
                                val wg = if (pl.key.startsWith("w:")) style.deskWidgets.firstOrNull { "w:" + it.id == pl.key } else null
                                val appEntry = if (pl.key.startsWith("a:")) desktopEntry(pl.key.removePrefix("a:")) else null
                                if (wg != null) {
                                    val isSel = selected == pl.key
                                    Box(
                                        Modifier.fillMaxSize().padding(6.dp)
                                            .graphicsLayer { rotationZ = if (editing) angle * 0.35f else 0f }
                                            .longPressFirst(!editing, longPress) { editing = true }
                                            .cardSurface(widgetSpec, RoundedCornerShape(spec.corner), 0.8f)
                                            .then(if (isSel) Modifier.border(2.dp, accent, RoundedCornerShape(spec.corner)) else Modifier)
                                    ) {
                                        DeskWidgetContent(
                                            wg, pl.w, pl.h, colors, settings,
                                            assistant.name.ifBlank { "哥哥" }, recent,
                                            onOpenChat = { conv ->
                                                nav.navigate(Screen.Chat((conv?.id ?: Uuid.random()).toString()))
                                            },
                                            onOpenAnniversary = { nav.navigate(Screen.Anniversary) },
                                            onOpenWeather = { nav.navigate(Screen.Weather) },
                                            onPickPhoto = {
                                                photoTarget = wg.id
                                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            },
                                            onEditNote = { noteEditing = wg },
                                            onSetMet = {
                                                scope.launch { store.update { it.copy(metEpochDay = java.time.LocalDate.now().toEpochDay()) } }
                                            },
                                        )
                                        if (editing) {
                                            // 整理时盖一层：点=选中/换位，组件里的按钮不响应
                                            Box(Modifier.fillMaxSize().clickable { tapInEdit(pl.key) })
                                            RemoveBadge(Modifier.align(Alignment.TopStart)) {
                                                updateStyle { s -> s.copy(deskWidgets = s.deskWidgets.filter { it.id != wg.id }) }
                                                selected = null
                                            }
                                        }
                                    }
                                } else if (appEntry != null) {
                                    val entry = appEntry
                                    AppCell(
                                        entry, iconSize, style, spec, tint, accent, labelColor, colors,
                                        selected = selected == "a:" + entry.id,
                                        rotation = if (editing) angle else 0f,
                                        onClick = { if (editing) tapInEdit("a:" + entry.id) else open(entry.id) },
                                        onLongClick = { editing = true },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 页点
            Row(
                Modifier.fillMaxWidth().height(22.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (pageCount > 1) repeat(pageCount) { i ->
                    val on = pager.currentPage == i
                    Box(
                        Modifier.padding(horizontal = 3.dp)
                            .size(width = if (on) 18.dp else 7.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(if (on) accent else accent.copy(alpha = 0.3f))
                    )
                }
            }

            // Dock：一条宽圆角条，四格均分，图标下有小字（照 PWA）
            val dockIcon = minOf(style.iconSize.coerceIn(40, 72), 60).dp * 0.86f
            val dockSpec = spec.copy(container = spec.container.copy(alpha = spec.container.alpha * style.dockOpacity.coerceIn(0.1f, 1f)))
            val dockShape = RoundedCornerShape(spec.corner + 8.dp)
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp)
                    .padding(bottom = 12.dp)
                    .cardSurface(if (style.dockBg.isNotBlank()) spec else dockSpec, dockShape, 0.8f)
            ) {
                if (style.dockBg.isNotBlank()) {
                    AsyncImage(style.dockBg, "Dock 背景", Modifier.matchParentSize()
                        .alpha(style.dockOpacity.coerceIn(0.1f, 1f)), contentScale = ContentScale.Crop)
                }
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    dock.mapNotNull { desktopEntry(it) }.forEach { entry ->
                        AppCell(
                            entry, dockIcon, style, spec, tint, accent, spec.ink.copy(alpha = 0.78f), colors,
                            selected = selected == "d:" + entry.id,
                            rotation = if (editing) angle else 0f,
                            shadowScale = 0.3f,
                            onClick = { if (editing) tapInEdit("d:" + entry.id) else open(entry.id) },
                            onLongClick = { editing = true },
                        )
                    }
                }
            }
        }

        if (settings.splashEnabled && !splashDone) {
            SplashOverlay(
                enabled = settings.splashEnabled,
                onToggleEnabled = { v -> scope.launch { store.update { it.copy(splashEnabled = v) } } },
                onEnter = { splashDone = true },
            )
        }
    }

    noteEditing?.let { wg ->
        var text by remember(wg.id) { mutableStateOf(wg.text.ifBlank { settings.deskNote }) }
        AlertDialog(
            onDismissRequest = { noteEditing = null },
            title = { Text("便笺") },
            text = {
                OutlinedTextField(text, { text = it }, placeholder = { Text("写一句放在桌面上") },
                    modifier = Modifier.fillMaxWidth(), colors = materialOutlinedTextFieldColors())
            },
            confirmButton = {
                TextButton(colors = materialTextButtonColors(), onClick = {
                    val v = text.trim()
                    updateStyle { s -> s.copy(deskWidgets = s.deskWidgets.map { if (it.id == wg.id) it.copy(text = v) else it }) }
                    noteEditing = null
                }) { Text("存下") }
            },
            dismissButton = {
                TextButton(colors = materialTextButtonColors(), onClick = { noteEditing = null }) { Text("算了") }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppCell(
    entry: DesktopEntry,
    iconSize: Dp,
    style: DesktopStyle,
    spec: CardStyleSpec,
    tint: Color,
    accent: Color,
    labelColor: Color,
    colors: DeskColors,
    selected: Boolean,
    rotation: Float,
    shadowScale: Float = 0.45f,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .graphicsLayer { rotationZ = rotation }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() }, indication = null,
                onClick = onClick, onLongClick = onLongClick,
            ),
    ) {
        AppTile(
            entry, iconSize, style, spec, tint, accent, shadowScale,
            modifier = if (selected) Modifier.border(2.dp, accent,
                RoundedCornerShape(iconSize * (style.iconCorner.coerceIn(8, 50) / 100f))) else Modifier,
        )
        if (style.showLabels) {
            Spacer(Modifier.height(4.dp))
            Text(
                entry.label, fontSize = 10.5.sp * colors.scale, color = labelColor,
                fontFamily = colors.font, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EditPill(label: String, spec: CardStyleSpec, strong: Boolean = false, onClick: () -> Unit) {
    Text(
        label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        color = if (strong) spec.container.copy(alpha = 1f) else spec.ink,
        modifier = Modifier.clip(RoundedCornerShape(50))
            .background(if (strong) spec.ink else spec.container.copy(alpha = maxOf(0.8f, spec.container.alpha)))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

@Composable
private fun RemoveBadge(modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.padding(4.dp).size(22.dp).clip(CircleShape)
            .background(Color(0xCC3A3A3C)).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) { Text("−", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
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
