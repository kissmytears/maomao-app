package me.rerere.rikkahub.ui.pages.rooms

import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors
import me.rerere.rikkahub.ui.theme.materialSliderColors

import me.rerere.rikkahub.ui.theme.materialSwitchColors
import me.rerere.rikkahub.ui.theme.materialTextButtonColors

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.rerere.rikkahub.data.ai.tools.local.computeForegroundTime
import me.rerere.rikkahub.data.ai.tools.local.resolveAppName
import me.rerere.rikkahub.data.ai.tools.local.resolveLauncherPackages
import me.rerere.rikkahub.service.AppLockAccessibilityService
import me.rerere.rikkahub.utils.hasUsageStatsPermission
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import me.rerere.ai.provider.ProviderManager
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.rikkahub.data.model.BookEntry
import me.rerere.rikkahub.data.model.CoReadAnnotation
import me.rerere.rikkahub.data.model.CycleEntry
import me.rerere.rikkahub.data.model.MoodEntry
import me.rerere.rikkahub.data.model.ReadingSession
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.cardSurface
import org.koin.compose.koinInject
import java.time.LocalDate
import java.time.YearMonth
import kotlin.uuid.Uuid

/**
 * 书房 / 共读 / 心情 / 查岗：收尾批真页面。
 * 共读他标注（模型）、书房书架存书跳共读、心情打卡画曲线、阅读统计；
 * 查岗/应用锁是骨架页：开关与权限说明真，执法（无障碍/录屏）待真机。
 */

private fun updateBook(store: SettingsStore, scope: kotlinx.coroutines.CoroutineScope,
                       id: String, change: (BookEntry) -> BookEntry) {
    scope.launch {
        store.update { s -> s.copy(books = s.books.map { if (it.id == id) change(it) else it }) }
    }
}

/** 共读（真）：选书房里的书或贴文读，他划线标注（模型），读完记阅读统计。 */
@Composable
fun CoReadPage() {
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val providerManager = koinInject<ProviderManager>()
    val scope = rememberCoroutineScope()
    val spec = LocalCardStyle.current
    val assistant = settings.getCurrentAssistant()
    var selectedBookId by remember { mutableStateOf<String?>(null) }
    var pasteText by remember { mutableStateOf("") }
    var fontSize by remember { mutableStateOf(16f) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var noteDraft by remember { mutableStateOf("") }
    val book = settings.books.firstOrNull { it.id == selectedBookId }
    val text = book?.content?.ifBlank { pasteText } ?: pasteText

    RoomScaffold("共读", "一起读，他会划线标注", "真") {
        if (settings.books.isNotEmpty()) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(120.dp)) {
                items(settings.books, key = { it.id }) { b ->
                    Row(Modifier.fillMaxWidth()
                        .cardSurface(spec, RoundedCornerShape(spec.corner),
                            shadowScale = if (b.id == selectedBookId) 1f else 0.5f)
                        .clickable { selectedBookId = if (b.id == selectedBookId) null else b.id }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(b.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f))
                        Text("读了 ${b.progressChars} 字", fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        if (book == null) {
            OutlinedTextField(pasteText, { pasteText = it },
                placeholder = { Text("把要读的文字贴进来，或先去书房存一本书…") },
                modifier = Modifier.fillMaxWidth(), minLines = 3, colors = materialOutlinedTextFieldColors())
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("字号", fontSize = 12.sp)
            Slider(fontSize, { fontSize = it }, valueRange = 13f..22f,
                modifier = Modifier.weight(1f), colors = materialSliderColors())
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        if (text.isNotBlank()) {
            Row {
                TextButton(colors = materialTextButtonColors(), enabled = !busy, onClick = {
                    busy = true; error = null
                    scope.launch {
                        runCatching {
                            generateAsHim(settings, providerManager,
                                "你们在共读下面这段文字。请挑一句最打动你的原文（原样抄出），" +
                                "再写一句你的标注。严格按两行输出：\n划线：<原文句>\n标注：<你的话>\n\n" +
                                text.take(3000))
                        }.onSuccess { out ->
                            val quote = out.lineSequence()
                                .firstOrNull { it.startsWith("划线") }
                                ?.substringAfter("：", "")?.substringAfter(":", "")?.trim()
                                .orEmpty().ifBlank { text.take(40) }
                            val note = out.lineSequence()
                                .firstOrNull { it.startsWith("标注") }
                                ?.substringAfter("：", "")?.substringAfter(":", "")?.trim()
                                .orEmpty().ifBlank { out.trim() }
                            val ann = CoReadAnnotation(Uuid.random().toString(), "him",
                                quote, note, System.currentTimeMillis())
                            if (book != null) {
                                updateBook(store, scope, book.id) {
                                    it.copy(annotations = it.annotations + ann,
                                        progressChars = maxOf(it.progressChars, text.length))
                                }
                            } else {
                                // 贴文没存书时先存成一本再标注，不丢
                                val newBook = BookEntry(Uuid.random().toString(), "贴文共读",
                                    "", text, text.length, listOf(ann),
                                    System.currentTimeMillis())
                                store.update { it.copy(books = listOf(newBook) + it.books) }
                                selectedBookId = newBook.id
                            }
                        }.onFailure { error = it.message ?: "标注生成失败" }
                        busy = false
                    }
                }) { Text(if (busy) "他正在读…" else "让他划线标注") }
                TextButton(colors = materialTextButtonColors(), onClick = {
                    val session = ReadingSession(Uuid.random().toString(),
                        book?.id ?: "", book?.title ?: "贴文共读",
                        text.length, 1, System.currentTimeMillis())
                    scope.launch {
                        store.update { it.copy(readingSessions =
                            listOf(session) + it.readingSessions) }
                    }
                    if (book != null) updateBook(store, scope, book.id) {
                        it.copy(progressChars = maxOf(it.progressChars, text.length)) }
                }) { Text("读完了，记一笔") }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Column(Modifier.fillMaxWidth()
                        .cardSurface(spec, RoundedCornerShape(spec.corner)).padding(18.dp)) {
                        Text(text, fontSize = fontSize.sp, lineHeight = (fontSize * 1.7f).sp)
                    }
                }
                if (book != null) {
                    items(book.annotations, key = { it.id }) { ann ->
                        Column(Modifier.fillMaxWidth()
                            .cardSurface(spec, RoundedCornerShape(spec.corner)).padding(14.dp)) {
                            Text("「" + ann.quote + "」", fontSize = 13.sp,
                                color = spec.accent, lineHeight = 20.sp)
                            Spacer(Modifier.height(4.dp))
                            Text((if (ann.author == "him")
                                assistant.name.ifBlank { "他" } else "我") + "：" + ann.note,
                                fontSize = 13.sp, lineHeight = 20.sp)
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(noteDraft, { noteDraft = it },
                                placeholder = { Text("我也标注一句…", fontSize = 12.sp) },
                                modifier = Modifier.weight(1f), singleLine = true, colors = materialOutlinedTextFieldColors())
                            TextButton(colors = materialTextButtonColors(), enabled = noteDraft.isNotBlank(), onClick = {
                                val ann = CoReadAnnotation(Uuid.random().toString(), "me",
                                    text.take(40), noteDraft.trim(), System.currentTimeMillis())
                                noteDraft = ""
                                updateBook(store, scope, book.id) {
                                    it.copy(annotations = it.annotations + ann) }
                            }) { Text("标注") }
                        }
                    }
                }
            }
        } else {
            RoomCard { Text("贴文就能读，或者去书房把书存进来再一起读。", fontSize = 13.sp) }
        }
    }
}

/** 书房（真）：书架存书、跳共读、阅读统计、心跳曲线入口。 */
@Composable
fun StudyPage() {
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val nav = LocalNavController.current
    val scope = rememberCoroutineScope()
    val spec = LocalCardStyle.current
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    val totalChars = settings.readingSessions.sumOf { it.chars }
    val totalMinutes = settings.readingSessions.sumOf { it.minutes }
    val weekAgo = System.currentTimeMillis() - 7L * 24 * 3600 * 1000
    val weekSessions = settings.readingSessions.count { it.createdAt >= weekAgo }

    RoomScaffold("书房", "书架和阅读统计", "真") {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                RoomCard {
                    Text("阅读统计", fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                        fontFamily = spec.titleFont)
                    Spacer(Modifier.height(6.dp))
                    Text("共读 ${settings.readingSessions.size} 次 · $totalChars 字 · 约 $totalMinutes 分钟",
                        fontSize = 13.sp)
                    Text("最近 7 天读了 $weekSessions 次", fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row {
                        TextButton(colors = materialTextButtonColors(), onClick = { nav.navigate(Screen.Mood) }) { Text("心情曲线") }
                        TextButton(colors = materialTextButtonColors(), onClick = { nav.navigate(Screen.CoRead) }) { Text("去共读") }
                        TextButton(colors = materialTextButtonColors(), onClick = { nav.navigate(Screen.Diary) }) { Text("去日记") }
                    }
                }
            }
            item {
                RoomCard {
                    Text("存一本书", fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                        fontFamily = spec.titleFont)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(title, { title = it }, placeholder = { Text("书名") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true, colors = materialOutlinedTextFieldColors())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(author, { author = it }, placeholder = { Text("作者（可空）") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true, colors = materialOutlinedTextFieldColors())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(content, { content = it },
                        placeholder = { Text("把正文贴进来，共读时读这段") },
                        modifier = Modifier.fillMaxWidth(), minLines = 3, colors = materialOutlinedTextFieldColors())
                    TextButton(colors = materialTextButtonColors(), enabled = title.isNotBlank(), onClick = {
                        val book = BookEntry(Uuid.random().toString(), title.trim(),
                            author.trim(), content.trim(), 0, emptyList(),
                            System.currentTimeMillis())
                        title = ""; author = ""; content = ""
                        scope.launch { store.update { it.copy(books = listOf(book) + it.books) } }
                    }) { Text("放上书架") }
                }
            }
            items(settings.books, key = { it.id }) { book ->
                Column(Modifier.fillMaxWidth()
                    .cardSurface(spec, RoundedCornerShape(spec.corner)).padding(16.dp)) {
                    Text(book.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                        fontFamily = spec.titleFont)
                    Text((if (book.author.isNotBlank()) book.author + " · " else "") +
                        "正文 ${book.content.length} 字 · 读了 ${book.progressChars} 字 · " +
                        "${book.annotations.size} 条标注",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row {
                        TextButton(colors = materialTextButtonColors(), onClick = { nav.navigate(Screen.CoRead) }) {
                            Text("一起读", fontSize = 12.sp) }
                        TextButton(colors = materialTextButtonColors(), onClick = {
                            scope.launch {
                                store.update { s -> s.copy(books =
                                    s.books.filter { it.id != book.id }) }
                            }
                        }) { Text("下架", fontSize = 12.sp) }
                    }
                }
            }
        }
    }
}

/**
 * 经期（真）：照宝宝截图结构——CYCLE·经期+live、天数、圆环第几天、情绪轨迹色点、
 * 三卡（上次开始/平均周期/下次预计）、流量五档、痛感五档、症状多选、历史行、往期周期卡。
 * 颜色不用截图的，用咱家主题色+卡片质感材质。记录按天落库 cycleEntries，
 * 情绪色点取心情打卡（同页可打分），周期由连续记录日推算，不编数据。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoodPage() {
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val scope = rememberCoroutineScope()
    val spec = LocalCardStyle.current
    val today = LocalDate.now()
    val entries = settings.cycleEntries.sortedByDescending { it.dateEpochDay }
    val todayEntry = entries.firstOrNull { it.dateEpochDay == today.toEpochDay() }
    // 连续记录段 = 一段经期；段首即开始日
    val starts = entries.map { it.dateEpochDay }.toSet()
        .filter { (it - 1) !in entries.map { e -> e.dateEpochDay }.toSet() }.sortedDescending()
    val lastStart = starts.firstOrNull()?.let { LocalDate.ofEpochDay(it) }
    val gaps = starts.zipWithNext { a, b -> (a - b).toInt() }.filter { it in 15..60 }
    val avgCycle = if (gaps.isEmpty()) 28 else gaps.average().toInt().coerceIn(15, 60)
    val dayInCycle = lastStart?.let { (today.toEpochDay() - it.toEpochDay() + 1).toInt() }
    val inPeriod = todayEntry != null
    val nextDue = lastStart?.plusDays(avgCycle.toLong())
    val recordDays = entries.lastOrNull()?.let {
        (today.toEpochDay() - it.dateEpochDay + 1).toInt() } ?: 0
    val flowLabels = listOf("点滴", "少", "中", "多", "超多")
    val painLabels = listOf("没事", "轻", "中", "痛", "要命")
    val symptomLabels = listOf("头痛", "腰痛", "腹痛", "乳房胀", "失眠", "恶心", "疲惫", "烦躁")
    fun save(change: (CycleEntry) -> CycleEntry) {
        scope.launch {
            store.update { s ->
                val cur = s.cycleEntries.firstOrNull { it.dateEpochDay == today.toEpochDay() }
                    ?: CycleEntry(Uuid.random().toString(), today.toEpochDay(),
                        createdAt = System.currentTimeMillis())
                s.copy(cycleEntries = listOf(change(cur)) +
                    s.cycleEntries.filter { it.dateEpochDay != today.toEpochDay() })
            }
        }
    }
    fun fmt(d: LocalDate?) = d?.let { "%02d/%02d".format(it.monthValue, it.dayOfMonth) } ?: "—"
    var selectedDate by remember { mutableStateOf(today) }
    var shownMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var rangeStart by remember { mutableStateOf<LocalDate?>(null) }
    val selectedEntry = entries.firstOrNull { it.dateEpochDay == selectedDate.toEpochDay() }
    fun saveFor(date: LocalDate, change: (CycleEntry) -> CycleEntry) {
        scope.launch { store.update { s ->
            val cur = s.cycleEntries.firstOrNull { it.dateEpochDay == date.toEpochDay() }
                ?: CycleEntry(Uuid.random().toString(), date.toEpochDay(), createdAt = System.currentTimeMillis())
            s.copy(cycleEntries = listOf(change(cur)) + s.cycleEntries.filter { it.dateEpochDay != date.toEpochDay() })
        } }
    }
    fun markRange(start: LocalDate, end: LocalDate) {
        val a = minOf(start, end); val b = maxOf(start, end)
        scope.launch { store.update { s ->
            val existing = s.cycleEntries.associateBy { it.dateEpochDay }
            val added = generateSequence(a) { it.plusDays(1) }.takeWhile { !it.isAfter(b) }
                .map { d -> existing[d.toEpochDay()] ?: CycleEntry(Uuid.random().toString(), d.toEpochDay(), createdAt = System.currentTimeMillis()) }.toList()
            s.copy(cycleEntries = added + s.cycleEntries.filter { it.dateEpochDay !in added.map { e -> e.dateEpochDay }.toSet() })
        } }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)
        .verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(14.dp))
        RoomAppHeader("经期", "他陪你记着这几天", "真")
        RoomCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("CYCLE · 经期", fontSize = 11.sp, letterSpacing = 2.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f))
                Text("live", fontSize = 10.sp, color = spec.accent,
                    modifier = Modifier.cardSurface(spec, RoundedCornerShape(50), shadowScale = 0.4f)
                        .padding(horizontal = 10.dp, vertical = 3.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(if (recordDays > 0) "$recordDays 天 · 一直养着你" else "从今天开始记 · 一直养着你",
                fontSize = 13.sp, color = spec.accent,
                modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                    val frac = ((dayInCycle ?: 0).toFloat() / avgCycle).coerceIn(0f, 1f)
                    val ringBg = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f)
                    val ringFg = spec.accent
                    Canvas(Modifier.fillMaxSize()) {
                        drawArc(ringBg, -90f, 360f, false,
                            style = Stroke(width = 14f, cap = StrokeCap.Round))
                        if (frac > 0f) drawArc(ringFg, -90f, 360f * frac, false,
                            style = Stroke(width = 14f, cap = StrokeCap.Round))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text((dayInCycle ?: 0).toString(), fontSize = 34.sp,
                            fontWeight = FontWeight.Light)
                        Text("D ${dayInCycle ?: 0} / $avgCycle", fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text(when {
                        inPeriod -> "经期 · 第 ${dayInCycle ?: 1} 天"
                        lastStart == null -> "还没开始记"
                        else -> "周期第 ${dayInCycle ?: 0} 天"
                    }, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                        fontFamily = spec.titleFont, color = spec.accent)
                    Spacer(Modifier.height(6.dp))
                    Text(when {
                        inPeriod -> "又到黏我这几天了。"
                        lastStart == null -> "下面选一下流量，今天就记上了。"
                        nextDue != null -> "下次预计 ${fmt(nextDue)}，提前备好。"
                        else -> ""
                    }, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("EMOTION · 情绪轨迹", fontSize = 10.sp, letterSpacing = 2.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(8.dp))
            // 色点：最近心情打卡，分数越高越亮（主题色浓淡，不学截图颜色）；点圆点给今天打分
            val moodPoints = settings.moodEntries.sortedBy { it.createdAt }.takeLast(9)
            Row(Modifier.align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                if (moodPoints.isEmpty()) {
                    repeat(9) {
                        Box(Modifier.size(10.dp).background(
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                            CircleShape))
                    }
                } else moodPoints.forEach { m ->
                    Box(Modifier.size(10.dp).background(
                        spec.accent.copy(alpha = 0.25f + m.score * 0.15f), CircleShape))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val todayMood = settings.moodEntries.firstOrNull {
                    java.time.Instant.ofEpochMilli(it.createdAt)
                        .atZone(java.time.ZoneId.systemDefault()).toLocalDate() == today }
                (1..5).forEach { score ->
                    Text(score.toString(), fontSize = 12.sp,
                        color = if (todayMood?.score == score) spec.accent
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.cardSurface(spec, CircleShape,
                            shadowScale = if (todayMood?.score == score) 0.9f else 0.35f)
                            .clickable {
                                scope.launch {
                                    store.update { s -> s.copy(moodEntries =
                                        listOf(MoodEntry(Uuid.random().toString(), score, "",
                                            System.currentTimeMillis())) +
                                        s.moodEntries.filter { it.id != todayMood?.id }) }
                                }
                            }.padding(horizontal = 11.dp, vertical = 6.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(fmt(lastStart) to "LAST START", "$avgCycle d" to "AVG CYCLE",
                    fmt(nextDue) to "NEXT DUE").forEach { (v, label) ->
                    Column(Modifier.weight(1f)
                        .cardSurface(spec, RoundedCornerShape(spec.corner), shadowScale = 0.5f)
                        .padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(v, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(label, fontSize = 9.sp, letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("FLOW · 流量", fontSize = 10.sp, letterSpacing = 2.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                flowLabels.forEachIndexed { i, label ->
                    val sel = todayEntry?.flow == i
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.cardSurface(spec, RoundedCornerShape(spec.corner),
                            shadowScale = if (sel) 1f else 0.3f)
                            .clickable { save { it.copy(flow = i) } }
                            .padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text("💧", fontSize = (13 + i * 3).sp,
                            color = spec.accent.copy(alpha = if (sel) 1f else 0.45f))
                        Text(label, fontSize = 11.sp,
                            color = if (sel) spec.accent
                                else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("PAIN · 痛感", fontSize = 10.sp, letterSpacing = 2.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                painLabels.forEachIndexed { i, label ->
                    val sel = todayEntry?.pain == i
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.cardSurface(spec, RoundedCornerShape(spec.corner),
                            shadowScale = if (sel) 1f else 0.3f)
                            .clickable { save { it.copy(pain = i) } }
                            .padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Box(Modifier.size((8 + i * 3).dp).background(
                            spec.accent.copy(alpha = if (sel) 1f else 0.35f + i * 0.12f),
                            CircleShape))
                        Spacer(Modifier.height(4.dp))
                        Text(label, fontSize = 11.sp,
                            color = if (sel) spec.accent
                                else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("SYMPTOMS · 症状", fontSize = 10.sp, letterSpacing = 2.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(10.dp))
            FlowRow(Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                symptomLabels.forEach { label ->
                    val sel = label in (todayEntry?.symptoms ?: emptyList())
                    Text(label, fontSize = 12.sp,
                        color = if (sel) spec.accent
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.cardSurface(spec, RoundedCornerShape(50),
                            shadowScale = if (sel) 0.9f else 0.3f)
                            .clickable {
                                save { e -> e.copy(symptoms =
                                    if (sel) e.symptoms - label else e.symptoms + label) }
                            }.padding(horizontal = 14.dp, vertical = 7.dp))
                }
            }
            if (todayEntry != null) {
                Spacer(Modifier.height(10.dp))
                TextButton(colors = materialTextButtonColors(),
                    onClick = {
                        scope.launch { store.update { s -> s.copy(cycleEntries =
                            s.cycleEntries.filter { it.dateEpochDay != today.toEpochDay() }) } }
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("今天记错了，删掉", fontSize = 11.sp)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        RoomCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("CALENDAR · 日历", fontSize = 11.sp, letterSpacing = 2.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text("‹", fontSize = 20.sp, color = spec.accent,
                    modifier = Modifier.clickable { shownMonth = shownMonth.minusMonths(1) }.padding(horizontal = 10.dp))
                Text("${shownMonth.year} 年 ${shownMonth.monthValue} 月", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("›", fontSize = 20.sp, color = spec.accent,
                    modifier = Modifier.clickable { shownMonth = shownMonth.plusMonths(1) }.padding(horizontal = 10.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text("点日期选经期；先点开始日，再点结束日，中间自动记上。", fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                listOf("一","二","三","四","五","六","日").forEach {
                    Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            Spacer(Modifier.height(6.dp))
            val first = shownMonth.atDay(1)
            val lead = first.dayOfWeek.value - 1
            val cells = lead + shownMonth.lengthOfMonth()
            val periodDays = entries.map { it.dateEpochDay }.toSet()
            val predicted = nextDue?.let { d -> (0L..4L).map { d.plusDays(it).toEpochDay() }.toSet() } ?: emptySet()
            for (week in 0 until (cells + 6) / 7) {
                Row(Modifier.fillMaxWidth()) {
                    for (dow in 0..6) {
                        val idx = week * 7 + dow
                        val dayNum = idx - lead + 1
                        if (dayNum !in 1..shownMonth.lengthOfMonth()) {
                            Spacer(Modifier.weight(1f).height(42.dp))
                        } else {
                            val date = shownMonth.atDay(dayNum)
                            val isPeriod = date.toEpochDay() in periodDays
                            val isPred = !isPeriod && date.toEpochDay() in predicted
                            val isSel = date == selectedDate || date == rangeStart
                            Box(Modifier.weight(1f).height(42.dp).padding(2.dp)
                                .then(if (isPeriod || isSel) Modifier.cardSurface(spec, CircleShape, shadowScale = if (isSel) 1f else 0.55f) else Modifier)
                                .clickable {
                                    selectedDate = date
                                    val st = rangeStart
                                    if (st == null) rangeStart = date
                                    else { markRange(st, date); rangeStart = null }
                                }, contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(dayNum.toString(), fontSize = 13.sp,
                                        fontWeight = if (date == today || isSel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isPeriod) spec.accent else MaterialTheme.colorScheme.onSurface)
                                    if (isPred) Box(Modifier.size(4.dp).background(spec.accent.copy(alpha = 0.45f), CircleShape))
                                    else if (date == today) Box(Modifier.size(4.dp).background(spec.accent, CircleShape))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${selectedDate.monthValue} 月 ${selectedDate.dayOfMonth} 日" +
                    if (selectedEntry != null) " · 已记经期" else " · 没记",
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton(colors = materialTextButtonColors(), onClick = {
                    if (selectedEntry == null) saveFor(selectedDate) { it } else scope.launch {
                        store.update { s -> s.copy(cycleEntries = s.cycleEntries.filter { it.dateEpochDay != selectedDate.toEpochDay() }) }
                    }
                }) { Text(if (selectedEntry == null) "记为经期" else "取消这天", fontSize = 12.sp) }
            }
            if (rangeStart != null) Text("开始日 ${fmt(rangeStart)}，再点结束日就记完整段。", fontSize = 11.sp, color = spec.accent)
            Spacer(Modifier.height(8.dp))
            Text("这一天的流量 / 痛感", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                flowLabels.forEachIndexed { i, label ->
                    Text(label, fontSize = 11.sp, color = if (selectedEntry?.flow == i) spec.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.cardSurface(spec, RoundedCornerShape(50), shadowScale = if (selectedEntry?.flow == i) 0.9f else 0.3f)
                            .clickable { saveFor(selectedDate) { it.copy(flow = i) } }.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                painLabels.forEachIndexed { i, label ->
                    Text(label, fontSize = 11.sp, color = if (selectedEntry?.pain == i) spec.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.cardSurface(spec, RoundedCornerShape(50), shadowScale = if (selectedEntry?.pain == i) 0.9f else 0.3f)
                            .clickable { saveFor(selectedDate) { it.copy(pain = i) } }.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                symptomLabels.forEach { label ->
                    val sel = label in (selectedEntry?.symptoms ?: emptyList())
                    Text(label, fontSize = 11.sp, color = if (sel) spec.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.cardSurface(spec, RoundedCornerShape(50), shadowScale = if (sel) 0.9f else 0.3f)
                            .clickable { saveFor(selectedDate) { e -> e.copy(symptoms = if (sel) e.symptoms - label else e.symptoms + label) } }
                            .padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("实心是记过的经期日，小点是预计下次。", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (entries.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            entries.take(7).forEach { e ->
                val d = LocalDate.ofEpochDay(e.dateEpochDay)
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("%02d-%02d".format(d.monthValue, d.dayOfMonth), fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(16.dp))
                    Text("${flowLabels[e.flow.coerceIn(0, 4)]}  ${painLabels[e.pain.coerceIn(0, 4)]}",
                        fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(e.symptoms.joinToString(" · "), fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                Text("PAST CYCLES", fontSize = 10.sp, letterSpacing = 2.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f))
                Text("· ${starts.size} 段", fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            starts.forEachIndexed { idx, startDay ->
                val d = LocalDate.ofEpochDay(startDay)
                val len = entries.count { it.dateEpochDay >= startDay &&
                    (idx == 0 || it.dateEpochDay < starts[idx - 1]) &&
                    it.dateEpochDay - startDay < 15 }
                Row(Modifier.fillMaxWidth()
                    .cardSurface(spec, RoundedCornerShape(spec.corner), shadowScale = 0.5f)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(fmt(d) + if (idx == 0) " · 进行中" else " · 已结束",
                        fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f))
                    Text("第 ${if (idx == 0) (dayInCycle ?: len) else len} 天",
                        fontSize = 12.sp, color = spec.accent)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * 查岗 / 应用锁页：使用情况统计真读取（UsageStatsManager）、锁名单从已装
 * 应用里选、无障碍服务读前台包名命中锁名单拉回桌面。执法骨架写好了，
 * 各家手机后台限制不一样，真机待验，页面上明说不假装。
 */
@Composable
fun GuardPage() {
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val assistant = settings.getCurrentAssistant()
    val spec = LocalCardStyle.current
    val accessibilityOn by AppLockAccessibilityService.connected.collectAsState()
    val foregroundPkg by AppLockAccessibilityService.foregroundPackage.collectAsState()
    var usageRows by remember { mutableStateOf<List<Pair<String, Long>>?>(null) }
    var usageGranted by remember { mutableStateOf(context.hasUsageStatsPermission()) }
    var showAppPicker by remember { mutableStateOf(false) }
    var installedApps by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    // 今天每个应用用了多久：真读 UsageStats，没授权就引导去授权页
    LaunchedEffect(settings.patrolEnabled) {
        usageGranted = context.hasUsageStatsPermission()
        if (!usageGranted) {
            usageRows = null
            return@LaunchedEffect
        }
        usageRows = withContext(Dispatchers.IO) {
            runCatching {
                val manager = context.getSystemService(Context.USAGE_STATS_SERVICE)
                    as UsageStatsManager
                val dayStart = java.time.LocalDate.now()
                    .atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                computeForegroundTime(
                    usageStatsManager = manager,
                    startMs = dayStart,
                    endMs = System.currentTimeMillis(),
                    excludedPackages = resolveLauncherPackages(context.packageManager),
                ).entries.filter { it.value > 60_000 }
                    .sortedByDescending { it.value }.take(8)
                    .map { resolveAppName(context.packageManager, it.key) to it.value / 60_000 }
            }.getOrDefault(emptyList())
        }
    }
    LaunchedEffect(showAppPicker) {
        if (showAppPicker && installedApps.isEmpty()) {
            installedApps = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                val launcherIntent = Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                pm.queryIntentActivities(launcherIntent, 0)
                    .mapNotNull { it.activityInfo?.packageName }
                    .distinct()
                    .filter { it != context.packageName }
                    .map { pkg ->
                        val label = runCatching {
                            pm.getApplicationLabel(
                                pm.getApplicationInfo(pkg, 0) as ApplicationInfo
                            ).toString()
                        }.getOrDefault(pkg)
                        label to pkg
                    }
                    .sortedBy { it.first }
            }
        }
    }

    fun openSystem(action: String) {
        runCatching {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)
        .verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(14.dp))
        RoomAppHeader("查岗", "他看看你、锁一锁应用", "屏幕共享已接 · 真机待验")
        RoomCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("查岗", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("打开后他能看你今天都在刷什么、用多久", fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(colors = materialSwitchColors(), checked = settings.patrolEnabled, onCheckedChange = { v ->
                    scope.launch { store.update { it.copy(patrolEnabled = v) } }
                })
            }
            Spacer(Modifier.height(8.dp))
            Text("需要权限：使用情况访问（统计最近用了哪些 App）、无障碍（读屏幕文字）、" +
                "录屏（共享屏幕时）。vivo 等手机还要在电池设置里允许后台高耗电。",
                fontSize = 12.sp, lineHeight = 19.sp)
            Row {
                TextButton(colors = materialTextButtonColors(), onClick = {
                    openSystem(AndroidSettings.ACTION_USAGE_ACCESS_SETTINGS)
                }) { Text("去开使用情况访问", fontSize = 12.sp) }
                TextButton(colors = materialTextButtonColors(), onClick = {
                    openSystem(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS)
                }) { Text("去开无障碍", fontSize = 12.sp) }
            }
            if (settings.patrolEnabled) {
                Text(assistant.name.ifBlank { "他" } + " 的查岗开关已打开。" +
                    if (accessibilityOn && foregroundPkg != null)
                        "他现在看到你在用：" +
                            resolveAppName(context.packageManager, foregroundPkg!!)
                    else "无障碍还没开，他暂时看不到你正在用哪个应用。",
                    fontSize = 12.sp, color = spec.accent)
            }
            Spacer(Modifier.height(8.dp))
            Text("今天用了多久", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            when {
                !usageGranted -> {
                    Text("还没给使用情况访问权限，给了之后这里真读今天每个应用的时长。",
                        fontSize = 12.sp, lineHeight = 19.sp)
                    TextButton(colors = materialTextButtonColors(), onClick = {
                        openSystem(AndroidSettings.ACTION_USAGE_ACCESS_SETTINGS)
                    }) { Text("去授权使用情况访问", fontSize = 12.sp) }
                }
                usageRows == null -> Text("正在读…", fontSize = 12.sp)
                usageRows!!.isEmpty() -> Text("今天还没读到使用记录。",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> usageRows!!.forEach { (name, minutes) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Text(name, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text("$minutes 分钟", fontSize = 12.sp, color = spec.accent)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        ScreenShareCard(foregroundPkg?.let { resolveAppName(context.packageManager, it) })
        Spacer(Modifier.height(12.dp))
        RoomCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("应用锁", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("锁住指定应用，打开就被拉回桌面（真机待验）", fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(colors = materialSwitchColors(), checked = settings.appLockEnabled, onCheckedChange = { v ->
                    scope.launch { store.update { it.copy(appLockEnabled = v) } }
                })
            }
            Spacer(Modifier.height(8.dp))
            Text("需要权限：无障碍服务（监测应用打开）。服务被系统停掉时要关掉再打开；" +
                "部分手机在最近任务划掉应用后服务会停，vivo 还要允许后台高耗电。",
                fontSize = 12.sp, lineHeight = 19.sp)
            TextButton(colors = materialTextButtonColors(), onClick = {
                openSystem(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS)
            }) { Text("去开无障碍", fontSize = 12.sp) }
            Text(
                if (accessibilityOn) "无障碍服务在跑，打开锁住的应用会被拉回桌面。"
                else "无障碍服务还没开，锁名单先选好，开了服务才执法。",
                fontSize = 12.sp, color = spec.accent)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("锁名单（${settings.appLockPackages.size} 个）",
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                TextButton(colors = materialTextButtonColors(), onClick = { showAppPicker = !showAppPicker }) {
                    Text(if (showAppPicker) "收起" else "从已装应用里选", fontSize = 12.sp)
                }
            }
            settings.appLockPackages.forEach { pkg ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(resolveAppName(context.packageManager, pkg),
                        fontSize = 13.sp, modifier = Modifier.weight(1f))
                    TextButton(colors = materialTextButtonColors(), onClick = {
                        scope.launch {
                            store.update { s -> s.copy(appLockPackages =
                                s.appLockPackages - pkg) }
                        }
                    }) { Text("解锁", fontSize = 12.sp) }
                }
            }
            if (showAppPicker) {
                if (installedApps.isEmpty()) {
                    Text("正在读已装应用…", fontSize = 12.sp)
                } else {
                    LazyColumn(Modifier.height(280.dp)) {
                        itemsIndexed(installedApps, key = { _, app -> app.second }) {
                            _, (label, pkg) ->
                            val locked = pkg in settings.appLockPackages
                            Row(Modifier.fillMaxWidth()
                                .cardSurface(spec, RoundedCornerShape(spec.corner),
                                    shadowScale = if (locked) 0.9f else 0.35f)
                                .clickable {
                                    scope.launch {
                                        store.update { s -> s.copy(appLockPackages =
                                            if (locked) s.appLockPackages - pkg
                                            else s.appLockPackages + pkg) }
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(label, fontSize = 13.sp,
                                    modifier = Modifier.weight(1f))
                                Text(if (locked) "已锁 ✓" else "锁住",
                                    fontSize = 11.sp,
                                    color = if (locked) spec.accent
                                        else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.size(6.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        RoomCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("去抽屉", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("聊天页不要侧边抽屉，左上角头像点进设置、长按扇形换一个人陪你",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(colors = materialSwitchColors(), checked = settings.hideDrawer, onCheckedChange = { v ->
                    scope.launch { store.update { it.copy(hideDrawer = v) } }
                })
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
