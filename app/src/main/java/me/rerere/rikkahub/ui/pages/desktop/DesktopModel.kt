package me.rerere.rikkahub.ui.pages.desktop

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.AiBrain01
import me.rerere.hugeicons.stroke.MessageAdd01
import me.rerere.hugeicons.stroke.Book03
import me.rerere.hugeicons.stroke.Text
import me.rerere.hugeicons.stroke.ChartLineData01
import me.rerere.hugeicons.stroke.Zap
import me.rerere.hugeicons.stroke.Notification01
import me.rerere.hugeicons.stroke.Refresh01
import me.rerere.hugeicons.stroke.Message01
import me.rerere.hugeicons.stroke.PaintBoard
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

/** 小屋桌面应用（Virgo 规格 4.1 顺序）+ 快捷项；规格没有的入口不放。 */
data class DesktopEntry(val id: String, val label: String, val icon: ImageVector, val real: Boolean = true)

val DesktopEntries = listOf(
    DesktopEntry("diary", "日记", HugeIcons.NotebookPen),
    DesktopEntry("moments", "朋友圈", HugeIcons.Camera01),
    DesktopEntry("music", "一起听", HugeIcons.MusicNote03),
    DesktopEntry("coread", "一起看书", HugeIcons.BookOpen01),
    DesktopEntry("movie", "一起看电影", HugeIcons.Film02),
    DesktopEntry("album", "共同相册", HugeIcons.Album02),
    DesktopEntry("sketch", "草图", HugeIcons.PaintBoard, real = false),
    DesktopEntry("wechat", "微信", HugeIcons.Message01, real = false),
    DesktopEntry("mood", "生理期", HugeIcons.Droplet),
    DesktopEntry("review", "回顾", HugeIcons.Refresh01, real = false),
    DesktopEntry("reminders", "提醒事项", HugeIcons.Notification01, real = false),
    DesktopEntry("calendar", "纪念日", HugeIcons.Cake),
    DesktopEntry("miniapps", "小应用", HugeIcons.Puzzle),
    // 快捷项（规格 4.1）：主动 / 主题 / 状态 / 最近对话 / 提示词 / 记忆 / 世界书 / 新对话 / 收藏
    DesktopEntry("proactive", "主动", HugeIcons.Zap),
    DesktopEntry("appearance", "主题", HugeIcons.Palette),
    DesktopEntry("status", "状态", HugeIcons.ChartLineData01),
    DesktopEntry("recent", "最近对话", HugeIcons.History),
    DesktopEntry("prompt", "提示词", HugeIcons.Text),
    DesktopEntry("memory", "记忆", HugeIcons.AiBrain01),
    DesktopEntry("lore", "世界书", HugeIcons.Book03),
    DesktopEntry("newchat", "新对话", HugeIcons.MessageAdd01),
    DesktopEntry("favorite", "收藏", HugeIcons.Star),
)

fun desktopEntry(id: String): DesktopEntry? = DesktopEntries.firstOrNull { it.id == id }

/** Dock 四格：聊天 / 记忆 / 日记 / 设置 */
val DefaultDock = listOf("newchat", "memory", "diary", "appearance")
private val OldDefaultDock = listOf("chat", "memory", "diary", "settings")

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
    DeskWidgetDef("say", "问候", "按时段的问候语", listOf("4x2", "2x2")),
    DeskWidgetDef("photo", "照片", "放一张照片", listOf("2x2", "4x2")),
    DeskWidgetDef("recent", "最近对话", "最近聊过的", listOf("4x2")),
    DeskWidgetDef("day", "纪念日", "下一个纪念日还有几天", listOf("2x2")),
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
                "weather" -> list += newWidget("weather")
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
