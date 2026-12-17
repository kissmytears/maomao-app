package me.rerere.rikkahub.ui.pages.rooms

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.EndlessSummerArchive
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import org.koin.compose.koinInject
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * 无尽夏：压缩后/手动存档的对话，按日期铺满屏幕翻（照宝宝图二）。
 * 「无尽夏」是列表头部装饰：靠左标题 + 一行文案「唯你的盛夏永不凋零」+ 莎士比亚十四行诗装饰句；顶栏悬浮返回 + 居中标题「他的存档」。日记不动。
 * 粉色氛围背景可换壁纸、大日期数字+星期编号、右侧标题+摘要、细线分隔；
 * 点一条看摘要全文和对话原文（图一结构：日期、消息条数、摘要、原文）。
 */
@Composable
fun EndlessSummerPage() {
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val scope = rememberCoroutineScope()
    val nav = LocalNavController.current
    var selected by remember { mutableStateOf<EndlessSummerArchive?>(null) }
    val archives = settings.endlessSummerArchives
        .sortedWith(compareByDescending<EndlessSummerArchive> { it.dateEpochDay }
            .thenByDescending { it.createdAt })
    val ink = Color(0xFF7A4A5E)
    val bgPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { picked ->
        if (picked != null) scope.launch {
            store.update { it.copy(endlessSummerWallpaper = picked.toString()) }
        }
    }

    Box(Modifier.fillMaxSize()) {
        // 铺满屏幕的背景：换了壁纸用壁纸，没换是粉色氛围渐变
        if (settings.endlessSummerWallpaper.isNotBlank()) {
            AsyncImage(settings.endlessSummerWallpaper, "无尽夏背景",
                Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color(0xFFF7E8EE).copy(alpha = 0.55f)))
        } else {
            Box(Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(
                    Color(0xFFFBEFF3), Color(0xFFF6DFE8), Color(0xFFF3D3E0)))))
        }

        val current = selected
        if (current != null) {
            // 原文页：日期标题、消息条数、摘要、对话原文
            Column(Modifier.fillMaxSize().statusBarsPadding()
                .padding(horizontal = 24.dp).verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(64.dp))
                val date = LocalDate.ofEpochDay(current.dateEpochDay)
                Text("${date.year}-${date.monthValue}-${date.dayOfMonth}",
                    fontSize = 22.sp, color = ink, fontFamily = FontFamily.Serif)
                Text("${current.messageCount}条消息" +
                    if (current.manual) " · 手动存的" else " · 压缩时存的",
                    fontSize = 12.sp, color = ink.copy(alpha = 0.7f))
                Spacer(Modifier.height(16.dp))
                Text("摘要", fontSize = 13.sp, color = ink, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(current.summary, fontSize = 15.sp, lineHeight = 24.sp,
                    color = Color(0xFF4A3540), fontFamily = FontFamily.Serif)
                Spacer(Modifier.height(20.dp))
                HorizontalDivider(color = ink.copy(alpha = 0.25f))
                Spacer(Modifier.height(16.dp))
                Text("对话原文", fontSize = 13.sp, color = ink, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(current.original, fontSize = 14.sp, lineHeight = 23.sp,
                    color = Color(0xFF4A3540))
                Spacer(Modifier.height(40.dp))
            }
        } else Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(64.dp))
            Spacer(Modifier.height(28.dp))
            // 装饰头部（宝宝定）：靠左标题「无尽夏」+ 一行文案，莎士比亚十四行诗作装饰
            Text("无尽夏", fontSize = 44.sp, fontFamily = me.rerere.rikkahub.ui.theme.pinyonFontFamily(androidx.compose.ui.platform.LocalContext.current), color = ink)
            Spacer(Modifier.height(4.dp))
            Text("唯你的盛夏永不凋零", fontSize = 15.sp, color = ink.copy(alpha = 0.85f),
                fontFamily = FontFamily.Serif)
            Spacer(Modifier.height(14.dp))
            Text(
                "And summer's lease hath all too short a date.\n" +
                "夏日总是这般稍纵即逝。\n" +
                "Sometime too hot the eye of heaven shines,\n" +
                "有时太阳的光线太过炽热，\n" +
                "And often is his gold complexion dimmed;\n" +
                "他那金黄的面孔蒙上阴霾；\n" +
                "And every fair from fair sometime declines,\n" +
                "一切优美形象不免褪色，\n" +
                "By chance, or nature's changing course, untrimmed.\n" +
                "偶然催折，或自然老去。\n" +
                "But thy eternal summer shall not fade,\n" +
                "唯你的盛夏永不凋零\n" +
                "——《莎士比亚十四行诗》第十四首",
                fontSize = 11.sp, lineHeight = 17.sp, fontStyle = FontStyle.Italic,
                fontFamily = FontFamily.Serif, color = ink.copy(alpha = 0.5f))
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(1f))
                val now = LocalDate.now()
                Text("↓  ${now.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH).uppercase()} · ${now.year}",
                    fontSize = 12.sp, color = ink.copy(alpha = 0.8f))
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = ink.copy(alpha = 0.25f))
            if (archives.isEmpty()) {
                Spacer(Modifier.height(40.dp))
                Text("还没有存档。压缩一段对话，或者换窗口时带行李，\n那段日子就会按日期留在这里，摘要和原文都在。",
                    fontSize = 14.sp, lineHeight = 23.sp, color = ink.copy(alpha = 0.75f),
                    fontFamily = FontFamily.Serif)
            }
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(archives, key = { _, a -> a.id }) { index, archive ->
                    val date = LocalDate.ofEpochDay(archive.dateEpochDay)
                    Row(Modifier.fillMaxWidth()
                        .clickable { selected = archive }
                        .padding(vertical = 18.dp)) {
                        Column(Modifier.width(128.dp)) {
                            Text("${date.monthValue}.${date.dayOfMonth}",
                                fontSize = 40.sp, fontFamily = FontFamily.Serif, color = ink)
                            Text("${date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH).uppercase()}" +
                                " · No. ${archives.size - index}",
                                fontSize = 10.sp, color = ink.copy(alpha = 0.7f))
                            Text("${archive.messageCount}条消息", fontSize = 11.sp,
                                color = ink.copy(alpha = 0.7f),
                                modifier = Modifier.padding(top = 4.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(archive.title.ifBlank { "那一天" },
                                fontSize = 16.sp, color = ink, maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(6.dp))
                            Text(archive.summary.replace("\n", " "),
                                fontSize = 14.sp, lineHeight = 22.sp, maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                color = Color(0xFF4A3540), fontFamily = FontFamily.Serif)
                        }
                    }
                    HorizontalDivider(color = ink.copy(alpha = 0.18f))
                }
            }
        }

        // 悬浮顶栏：左悬浮返回圆钮、居中标题「他的存档」、右换背景（列表页）
        Box(Modifier.fillMaxWidth().statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)) {
            Box(Modifier.align(Alignment.CenterStart)) {
                VirgoBackButton {
                    if (selected != null) selected = null else nav.popBackStack()
                }
            }
            Text("他的存档", fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                color = ink, modifier = Modifier.align(Alignment.Center))
            if (selected == null) {
                TextButton(onClick = {
                    bgPicker.launch(PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.ImageOnly))
                }, modifier = Modifier.align(Alignment.CenterEnd)) {
                    Text("换背景", fontSize = 12.sp, color = ink)
                }
            }
        }
    }
}
