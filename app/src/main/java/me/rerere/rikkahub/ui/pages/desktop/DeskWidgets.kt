package me.rerere.rikkahub.ui.pages.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import me.rerere.rikkahub.data.datastore.DeskWidget
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.ui.pages.rooms.RoomsExtraStore
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** 桌面文字/组件用色：跟皮肤时取皮肤墨色与主题色，关掉跟皮肤取装扮里的自定色。 */
data class DeskColors(
    val ink: Color,
    val sub: Color,
    val accent: Color,
    val aux: Color,
    val font: FontFamily?,
    val scale: Float,
)

private val WEEK = listOf("星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日")

@Composable
private fun T(
    text: String, size: TextUnit, color: Color, c: DeskColors,
    weight: FontWeight = FontWeight.Normal, maxLines: Int = 1,
    modifier: Modifier = Modifier, align: TextAlign? = null,
) = Text(
    text, fontSize = size * c.scale, color = color, fontWeight = weight,
    fontFamily = c.font, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
    modifier = modifier, textAlign = align, lineHeight = size * c.scale * 1.3f,
)

/** 一个组件的内容（卡面由外层按皮肤×材质画）。w/h 是占几列几行。 */
@Composable
fun DeskWidgetContent(
    widget: DeskWidget,
    w: Int, h: Int,
    c: DeskColors,
    settings: Settings,
    assistantName: String,
    recent: List<Conversation>,
    onOpenChat: (Conversation?) -> Unit,
    onOpenAnniversary: () -> Unit,
    onOpenWeather: () -> Unit,
    onPickPhoto: () -> Unit,
    onEditNote: () -> Unit,
    onSetMet: () -> Unit,
) {
    when (widget.type) {
        "clock" -> ClockWidget(w, c)
        "calendar" -> CalendarWidget(w, c, settings)
        "photo" -> PhotoWidget(widget, c, onPickPhoto)
        "recent" -> RecentWidget(c, settings, assistantName, recent, onOpenChat)
        "say" -> SayWidget(c, settings, assistantName) { onOpenChat(null) }
        "day" -> DayWidget(c, settings, onOpenAnniversary)
        "met" -> MetWidget(c, settings, onSetMet)
        "note" -> NoteWidget(widget, c, settings, onEditNote)
        "weather" -> WeatherWidget(c, onOpenWeather)
        else -> Box(Modifier.fillMaxSize())
    }
}

@Composable
private fun ClockWidget(w: Int, c: DeskColors) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(((60 - now.second).coerceAtLeast(1)) * 1000L)
        }
    }
    val wide = w >= 3
    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = if (wide) Alignment.Start else Alignment.CenterHorizontally,
    ) {
        T("%02d:%02d".format(now.hour, now.minute), if (wide) 46.sp else 34.sp, c.ink, c, FontWeight.SemiBold)
        T("${now.monthValue}月${now.dayOfMonth}日 · ${WEEK[now.dayOfWeek.value - 1]}",
            if (wide) 13.sp else 11.sp, c.sub, c)
    }
}

@Composable
private fun CalendarWidget(w: Int, c: DeskColors, settings: Settings) {
    val today = LocalDate.now()
    val ym = YearMonth.from(today)
    val firstDow = ym.atDay(1).dayOfWeek.value
    val marked = settings.anniversaries.mapNotNull {
        runCatching { LocalDate.ofEpochDay(it.dateEpochDay).withYear(today.year) }.getOrNull()
    }.filter { YearMonth.from(it) == ym }.map { it.dayOfMonth }.toSet()
    val small = w < 3
    val fs = if (small) 8.5.sp else 11.sp
    Column(Modifier.fillMaxSize().padding(if (small) 8.dp else 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            T("${ym.year}年${ym.monthValue}月", if (small) 10.sp else 13.sp, c.accent, c, FontWeight.Bold,
                modifier = Modifier.weight(1f))
            if (!small) T("今天 ${today.dayOfMonth} 日", 11.sp, c.sub, c)
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth()) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach {
                T(it, fs, c.sub, c, modifier = Modifier.weight(1f), align = TextAlign.Center)
            }
        }
        val cells = List(firstDow - 1) { 0 } + (1..ym.lengthOfMonth()).toList()
        val weeks = cells.chunked(7)
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.SpaceEvenly) {
            weeks.forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    (week + List(7 - week.size) { 0 }).forEach { d ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            if (d > 0) {
                                val on = d == today.dayOfMonth
                                T(
                                    d.toString(), fs,
                                    if (on) Color.White else if (d in marked) c.accent else c.ink, c,
                                    if (on || d in marked) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.clip(CircleShape)
                                        .background(if (on) c.accent else Color.Transparent)
                                        .padding(horizontal = 4.dp),
                                    align = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoWidget(widget: DeskWidget, c: DeskColors, onPick: () -> Unit) {
    if (widget.uri.isBlank()) {
        Box(
            Modifier.fillMaxSize().padding(8.dp).clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(c.aux, c.accent.copy(alpha = 0.28f))))
                .clickable { onPick() },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                T("＋", 26.sp, c.accent, c, FontWeight.Light)
                T("放一张照片", 11.sp, c.sub, c)
            }
        }
    } else {
        Box(Modifier.fillMaxSize().padding(6.dp).clip(RoundedCornerShape(14.dp))) {
            AsyncImage(widget.uri, widget.text.ifBlank { "相框" }, Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop)
            if (widget.text.isNotBlank()) {
                T(widget.text, 11.sp, Color.White, c,
                    modifier = Modifier.align(Alignment.BottomStart)
                        .background(Color.Black.copy(alpha = 0.25f))
                        .fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp))
            }
        }
    }
}

@Composable
private fun RecentWidget(
    c: DeskColors, settings: Settings, name: String,
    recent: List<Conversation>, onOpen: (Conversation?) -> Unit,
) {
    Column(Modifier.fillMaxSize().clickable { onOpen(null) }.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center) {
                T(name.take(1), 12.sp, c.accent, c, FontWeight.Bold)
            }
            Spacer(Modifier.width(8.dp))
            T(name, 15.sp, c.ink, c, FontWeight.SemiBold)
        }
        if (settings.himGreeting.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            T(settings.himGreeting, 11.5.sp, c.accent, c, maxLines = 1)
        }
        Spacer(Modifier.weight(1f))
        if (recent.isEmpty()) {
            T("还没有最近对话，点这里说第一句吧。", 12.sp, c.sub, c, maxLines = 2)
        } else recent.take(2).forEach { conv ->
            T("· " + conv.title.ifBlank { "未命名对话" }, 12.sp, c.ink, c,
                modifier = Modifier.fillMaxWidth().clickable { onOpen(conv) }.padding(vertical = 2.dp))
        }
    }
}

@Composable
private fun SayWidget(c: DeskColors, settings: Settings, name: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxSize().clickable { onClick() }.padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center) {
            T(name.take(1), 14.sp, c.accent, c, FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Column(
            Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(c.aux)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            T(name, 9.sp, c.accent, c)
            T(settings.himGreeting.ifBlank { "点这里去找他说话" }, 12.5.sp, c.ink, c, maxLines = 2)
        }
    }
}

@Composable
private fun DayWidget(c: DeskColors, settings: Settings, onClick: () -> Unit) {
    val today = LocalDate.now()
    val next = settings.anniversaries.mapNotNull { a ->
        runCatching {
            var d = LocalDate.ofEpochDay(a.dateEpochDay)
            if (a.repeatYearly) {
                d = d.withYear(today.year)
                if (d.isBefore(today)) d = d.plusYears(1)
            }
            if (d.isBefore(today)) null else a.name to ChronoUnit.DAYS.between(today, d)
        }.getOrNull()
    }.minByOrNull { it.second }
    Column(
        Modifier.fillMaxSize().clickable { onClick() }.padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (next == null) {
            T("纪念日", 12.sp, c.sub, c)
            T("还没记", 18.sp, c.accent, c, FontWeight.Bold)
            T("点一下去加", 10.sp, c.sub, c)
        } else {
            T(next.first, 11.sp, c.sub, c)
            T(if (next.second == 0L) "就是今天" else next.second.toString(),
                if (next.second == 0L) 20.sp else 34.sp, c.accent, c, FontWeight.Bold)
            if (next.second > 0) T("天后", 10.sp, c.sub, c)
        }
    }
}

@Composable
private fun MetWidget(c: DeskColors, settings: Settings, onSet: () -> Unit) {
    val days = if (settings.metEpochDay > 0) LocalDate.now().toEpochDay() - settings.metEpochDay + 1 else -1
    Column(
        Modifier.fillMaxSize().clickable(enabled = days < 0) { onSet() }.padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (days < 0) {
            T("相遇", 12.sp, c.sub, c)
            T("从今天算", 15.sp, c.accent, c, FontWeight.Bold)
            T("点一下记下", 10.sp, c.sub, c)
        } else {
            T("在一起", 11.sp, c.sub, c)
            T(days.toString(), 34.sp, c.accent, c, FontWeight.Bold)
            T("天", 10.sp, c.sub, c)
        }
    }
}

@Composable
private fun NoteWidget(widget: DeskWidget, c: DeskColors, settings: Settings, onEdit: () -> Unit) {
    val text = widget.text.ifBlank { settings.deskNote }
    Column(Modifier.fillMaxSize().clickable { onEdit() }.padding(12.dp)) {
        T("NOTE", 9.sp, c.accent, c, FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        T(text.ifBlank { "点一下写一句放桌面" }, 13.sp, if (text.isBlank()) c.sub else c.ink, c, maxLines = 6)
    }
}

@Composable
private fun WeatherWidget(c: DeskColors, onClick: () -> Unit) {
    val context = LocalContext.current
    val weather = remember { RoomsExtraStore.loadWeather(context) }
    Column(Modifier.fillMaxSize().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 12.dp)) {
        T(weather.cityName.ifBlank { "天气" }, 14.sp, c.ink, c, FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        T(
            when {
                weather.cachedSummary.isNotBlank() -> weather.cachedSummary
                weather.hasPlace -> "点开刷新天气"
                else -> "还没设地方，点开设一下就能看"
            }, 12.sp, c.sub, c, maxLines = 2,
        )
        Spacer(Modifier.weight(1f))
        if (weather.himLine.isNotBlank()) T(weather.himLine, 11.sp, c.accent, c, maxLines = 2)
    }
}
