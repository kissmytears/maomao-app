package me.rerere.rikkahub.ui.pages.desktop

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.AiBrain01
import me.rerere.hugeicons.stroke.Album02
import me.rerere.hugeicons.stroke.Archive02
import me.rerere.hugeicons.stroke.BookOpen01
import me.rerere.hugeicons.stroke.BubbleChat
import me.rerere.hugeicons.stroke.Cake
import me.rerere.hugeicons.stroke.Call
import me.rerere.hugeicons.stroke.Camera01
import me.rerere.hugeicons.stroke.Droplet
import me.rerere.hugeicons.stroke.Film02
import me.rerere.hugeicons.stroke.History
import me.rerere.hugeicons.stroke.HouseHeart
import me.rerere.hugeicons.stroke.Key01
import me.rerere.hugeicons.stroke.Library
import me.rerere.hugeicons.stroke.Mail01
import me.rerere.hugeicons.stroke.MusicNote03
import me.rerere.hugeicons.stroke.NotebookPen
import me.rerere.hugeicons.stroke.Palette
import me.rerere.hugeicons.stroke.Puzzle
import me.rerere.hugeicons.stroke.Radar01
import me.rerere.hugeicons.stroke.Settings02
import me.rerere.hugeicons.stroke.Star
import me.rerere.hugeicons.stroke.SunCloud01
import me.rerere.hugeicons.stroke.UserCircle
import me.rerere.rikkahub.data.datastore.DeskWidget
import me.rerere.rikkahub.data.datastore.DesktopStyle
import me.rerere.rikkahub.data.datastore.Settings
import kotlin.uuid.Uuid

/** 桌面入口：每个应用一个独立图标 + 名字，全部都在桌面上（小屋只是其中一个入口）。 */
data class DesktopEntry(val id: String, val label: String, val icon: ImageVector, val real: Boolean = true)

val DesktopEntries = listOf(
    DesktopEntry("chat", "聊天", HugeIcons.BubbleChat),
    DesktopEntry("memory", "记忆", HugeIcons.AiBrain01),
    DesktopEntry("diary", "日记", HugeIcons.NotebookPen),
    DesktopEntry("settings", "设置", HugeIcons.Settings02),
    DesktopEntry("assistant", "助手", HugeIcons.UserCircle),
    // 无尽夏只是他的存档页列表头装饰，不替换日记；桌面入口叫他的存档
    DesktopEntry("endless", "他的存档", HugeIcons.Archive02),
    DesktopEntry("moments", "朋友圈", HugeIcons.Camera01),
    DesktopEntry("letters", "信箱", HugeIcons.Mail01),
    DesktopEntry("music", "一起听", HugeIcons.MusicNote03),
    DesktopEntry("album", "共同相册", HugeIcons.Album02),
    DesktopEntry("calendar", "纪念日", HugeIcons.Cake),
    DesktopEntry("favorite", "收藏", HugeIcons.Star),
    DesktopEntry("history", "历史", HugeIcons.History),
    DesktopEntry("coread", "一起看书", HugeIcons.BookOpen01),
    DesktopEntry("study", "书房", HugeIcons.Library),
    DesktopEntry("mood", "生理期", HugeIcons.Droplet),
    DesktopEntry("guard", "查岗", HugeIcons.Radar01),
    DesktopEntry("movie", "一起看电影", HugeIcons.Film02),
    DesktopEntry("call", "来电", HugeIcons.Call),
    DesktopEntry("weather", "天气", HugeIcons.SunCloud01),
    DesktopEntry("miniapps", "小应用", HugeIcons.Puzzle),
    DesktopEntry("appearance", "主题", HugeIcons.Palette),
    DesktopEntry("api", "API", HugeIcons.Key01),
    DesktopEntry("cottage", "小屋", HugeIcons.HouseHeart),
)

fun desktopEntry(id: String): DesktopEntry? = DesktopEntries.firstOrNull { it.id == id }

/** 照 PWA：Dock 四格 聊天 / 记忆 / 日记 / 设置 */
val DefaultDock = listOf("chat", "memory", "diary", "settings")
private val OldDefaultDock = listOf("chat", "memory", "cottage", "settings")

/** 布局存 Settings.desktopLayout：桌面顺序|Dock 顺序，逗号分隔 id。没列到的应用自动补到桌面末尾。 */
fun parseLayout(raw: String): Pair<List<String>, List<String>> {
    val all = DesktopEntries.map { it.id }
    if (raw.isBlank()) return all.filter { it !in DefaultDock } to DefaultDock
    val parts = raw.split("|")
    val dock = parts.getOrNull(1)?.split(",")?.filter { it in all }?.distinct()?.take(4)
        ?.ifEmpty { DefaultDock } ?: DefaultDock
    val desk = (parts.getOrNull(0)?.split(",")?.filter { it in all && it !in dock }?.distinct() ?: emptyList())
    return (desk + all.filter { it !in desk && it !in dock }) to dock
}

fun layoutString(desk: List<String>, dock: List<String>) =
    desk.joinToString(",") + "|" + dock.joinToString(",")

/** 组件仓库：type、名字、说明、可选尺寸（列x行，第一个是默认）。 */
data class DeskWidgetDef(val type: String, val name: String, val desc: String, val sizes: List<String>)

val DeskWidgetCatalog = listOf(
    DeskWidgetDef("clock", "时钟 + 日期", "大号时间 + 日期星期", listOf("4x2", "2x2")),
    DeskWidgetDef("calendar", "月历", "这个月，纪念日标出来", listOf("4x3", "2x2")),
    DeskWidgetDef("photo", "相框", "放一张照片", listOf("2x2", "4x2", "4x4")),
    DeskWidgetDef("recent", "最近对话", "他的名字 + 最近聊过的", listOf("4x2")),
    DeskWidgetDef("say", "他的一句话", "他换的问候", listOf("4x1")),
    DeskWidgetDef("day", "纪念日倒数", "下一个纪念日还有几天", listOf("2x2")),
    DeskWidgetDef("met", "相遇天数", "在一起第几天", listOf("2x2")),
    DeskWidgetDef("note", "便笺", "写一句放桌面", listOf("2x2", "4x2")),
    DeskWidgetDef("weather", "天气", "今天的天气", listOf("4x2")),
)

fun widgetDef(type: String) = DeskWidgetCatalog.firstOrNull { it.type == type }

fun parseSize(size: String, cols: Int, rows: Int): Pair<Int, Int> {
    val a = size.split("x")
    val w = a.getOrNull(0)?.toIntOrNull() ?: 2
    val h = a.getOrNull(1)?.toIntOrNull() ?: 2
    return w.coerceIn(1, cols) to h.coerceIn(1, rows)
}

fun newWidget(type: String, size: String? = null, uri: String = "") = DeskWidget(
    id = Uuid.random().toString(), type = type,
    size = size ?: widgetDef(type)?.sizes?.first() ?: "2x2", uri = uri,
)

/** 旧桌面（一列组件 + 滚动网格）迁到新桌面：组件转成格子组件，Dock 换成 PWA 默认。 */
fun migrateLook(settings: Settings): Pair<DesktopStyle, String> {
    val style = settings.desktopStyle
    val old = style.widgets.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val list = mutableListOf<DeskWidget>()
    if (style.deskWidgets.isEmpty()) {
        if ("identity" in old || "recent" in old) list += newWidget("recent")
        else if ("greeting" in old) list += newWidget("say")
        old.forEach { id ->
            when (id) {
                "photo" -> if (settings.desktopPhotoWidgets.isEmpty()) list += newWidget("photo")
                    else settings.desktopPhotoWidgets.forEach { list += newWidget("photo", uri = it.uri) }
                "calendar" -> list += newWidget("calendar")
                "weather" -> list += newWidget("weather")
                "note" -> list += newWidget("note")
                "schedule" -> list += newWidget("day")
                "met" -> list += newWidget("met")
            }
        }
    }
    val (desk, dock) = parseLayout(settings.desktopLayout)
    val newDock = if (settings.desktopLayout.isBlank() || dock == OldDefaultDock) DefaultDock else dock
    val newDesk = desk.filter { it !in newDock } + dock.filter { it !in newDock }
    val wall = if (style.wallpaper == "grey_white" || style.wallpaper.isBlank()) "skin" else style.wallpaper
    return style.copy(
        lookVersion = 2,
        deskWidgets = if (style.deskWidgets.isEmpty()) list else style.deskWidgets,
        wallpaper = wall,
        gridRows = if (style.gridRows == 0) 6 else style.gridRows,
    ) to layoutString(newDesk, newDock)
}

/** 一格一格排：先组件后应用，每样找最靠前能放下的空位，放不下就翻到下一页。 */
data class Placed(val key: String, val page: Int, val col: Int, val row: Int, val w: Int, val h: Int)

fun packDesktop(widgets: List<DeskWidget>, apps: List<String>, cols: Int, rows: Int): List<Placed> {
    val occ = mutableListOf<BooleanArray>()
    fun pageOcc(p: Int): BooleanArray {
        while (occ.size <= p) occ += BooleanArray(cols * rows)
        return occ[p]
    }
    fun fits(p: Int, r: Int, c: Int, w: Int, h: Int): Boolean {
        if (c + w > cols || r + h > rows) return false
        val o = pageOcc(p)
        for (i in r until r + h) for (j in c until c + w) if (o[i * cols + j]) return false
        return true
    }
    val out = mutableListOf<Placed>()
    fun put(key: String, w: Int, h: Int) {
        var p = 0
        while (p < 50) {
            for (r in 0 until rows) for (c in 0 until cols) {
                if (fits(p, r, c, w, h)) {
                    val o = pageOcc(p)
                    for (i in r until r + h) for (j in c until c + w) o[i * cols + j] = true
                    out += Placed(key, p, c, r, w, h)
                    return
                }
            }
            p++
        }
    }
    widgets.forEach { wg -> val (w, h) = parseSize(wg.size, cols, rows); put("w:" + wg.id, w, h) }
    apps.forEach { put("a:$it", 1, 1) }
    return out
}

/** 壁纸预设（skin=跟皮肤：皮肤页底色 + 主题色两团柔光，照 PWA 蕾丝白底两团粉光）。 */
val WallpaperPresets = listOf(
    "skin" to "跟皮肤", "white" to "纯白", "pink" to "淡粉",
    "blue" to "淡蓝", "lilac" to "丁香", "cream" to "奶油", "grey_white" to "灰白",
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

fun isImageWallpaper(id: String) =
    id.startsWith("content://") || id.startsWith("file://") || id.startsWith("/")

fun hexColor(hex: String, alpha: Float): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)).copy(alpha = alpha) }
        .getOrDefault(Color.White.copy(alpha = alpha))

/** 图标方案 */
val IconPacks = listOf(
    "skin" to "跟皮肤",
    "tint" to "主题色底",
    "bare" to "无底线描",
    "ink" to "深色块",
)

/** 整套主题（主题商城「全部主题」）：一次换主题色 + 皮肤 + 材质 + 壁纸 + 图标方案。 */
data class LookThemePack(
    val id: String, val name: String, val sub: String,
    val themeId: String, val texture: String, val material: String,
    val wallpaper: String, val iconPack: String, val preview: Color,
)

val LookThemePacks = listOf(
    LookThemePack("cat_house", "小猫屋", "蕾丝白 · 粉光 · 邮票", "sakura", "kitty_stamp", "frosted", "pink", "skin", Color(0xFFF6C6D8)),
    LookThemePack("lilac", "梦境亚克力果冻", "丁香紫 · 白纸", "minimal", "lilac_letter", "solid", "lilac", "skin", Color(0xFFE6DCF5)),
    LookThemePack("jasmine", "纸质", "墨水蓝 · 旧信纸", "ocean", "jasmine_letter", "solid", "cream", "skin", Color(0xFFA8C8EC)),
    LookThemePack("grey", "简约灰白", "灰白 · 纯色", "black", "kitty_stamp", "solid", "grey_white", "bare", Color(0xFFDADADF)),
    LookThemePack("glass", "液态玻璃", "淡蓝 · 液态", "ocean", "kitty_stamp", "liquid", "blue", "tint", Color(0xFFDCE9F7)),
    LookThemePack("cream", "奶油午后", "米色 · 磨砂", "claude", "jasmine_letter", "frosted", "cream", "tint", Color(0xFFE8DCC8)),
    LookThemePack("mint", "薄荷", "绿色 · 主题色底", "spring", "lilac_letter", "solid", "white", "tint", Color(0xFFB7DFC0)),
    LookThemePack("ink", "墨色", "深色块图标", "black", "lilac_letter", "solid", "white", "ink", Color(0xFF3A3A3C)),
)
