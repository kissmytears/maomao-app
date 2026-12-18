package me.rerere.rikkahub.ui.pages.desktop

// 学 IB 桌面挂件思路重写（月历/便笺/日程/相遇卡），不搬 IB 代码与素材；
// 样子走家里卡片质感×材质，数据用家里真数据。

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.ui.theme.CardStyleSpec
import me.rerere.rikkahub.ui.theme.cardSurface
import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun IbCalendarWidget(spec: CardStyleSpec, settings: Settings) {
    val today = LocalDate.now()
    val ym = YearMonth.from(today)
    val firstDow = ym.atDay(1).dayOfWeek.value // 1=周一
    val marked = settings.anniversaries.map {
        LocalDate.ofEpochDay(it.dateEpochDay).withYear(today.year)
    }.filter { YearMonth.from(it) == ym }.map { it.dayOfMonth }.toSet()
    Column(Modifier.fillMaxWidth().cardSurface(spec).padding(14.dp)) {
        Text("${today.year} 年 ${today.monthValue} 月", fontSize = 13.sp,
            fontFamily = spec.titleFont, fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach {
                Text(it, fontSize = 10.sp, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f))
            }
        }
        val cells = (1 until firstDow).map { 0 } + (1..ym.lengthOfMonth()).toList()
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { d ->
                    Text(
                        if (d == 0) "" else d.toString(),
                        fontSize = 11.sp, textAlign = TextAlign.Center,
                        fontWeight = if (d == today.dayOfMonth) FontWeight.Bold else FontWeight.Normal,
                        color = when {
                            d == today.dayOfMonth -> spec.accent
                            d in marked -> spec.accent
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f).padding(vertical = 2.dp),
                    )
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun IbNoteWidget(spec: CardStyleSpec, settings: Settings, onSave: (String) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    var draft by remember(settings.deskNote) { mutableStateOf(settings.deskNote) }
    Column(Modifier.fillMaxWidth().cardSurface(spec).padding(14.dp)
        .clickable { editing = !editing }) {
        Text("便笺", fontSize = 13.sp, fontFamily = spec.titleFont,
            fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
        if (editing) {
            OutlinedTextField(
                value = draft, onValueChange = { draft = it },
                placeholder = { Text("写一句放在桌面上", fontSize = 12.sp) },
                colors = materialOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            Text("点这里收起并存下", fontSize = 11.sp, color = spec.accent,
                modifier = Modifier.clickable { onSave(draft); editing = false }
                    .padding(top = 6.dp))
        } else {
            Text(settings.deskNote.ifBlank { "点一下写便笺" }, fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun IbScheduleWidget(spec: CardStyleSpec, settings: Settings) {
    val today = LocalDate.now()
    val near = settings.anniversaries.map { a ->
        var d = LocalDate.ofEpochDay(a.dateEpochDay)
        if (a.repeatYearly) {
            d = d.withYear(today.year)
            if (d.isBefore(today)) d = d.plusYears(1)
        }
        a.name to java.time.temporal.ChronoUnit.DAYS.between(today, d)
    }.filter { it.second in 0..30 }.sortedBy { it.second }.take(3)
    Column(Modifier.fillMaxWidth().cardSurface(spec).padding(14.dp)) {
        Text("日程", fontSize = 13.sp, fontFamily = spec.titleFont,
            fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
        if (near.isEmpty()) Text("近三十天没有纪念日", fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        else near.forEach { (name, days) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(name, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(if (days == 0L) "今天" else "还有 $days 天",
                    fontSize = 11.sp, color = spec.accent)
            }
        }
    }
}

@Composable
fun IbMetWidget(spec: CardStyleSpec, settings: Settings, onSetToday: () -> Unit) {
    val days = if (settings.metEpochDay > 0)
        LocalDate.now().toEpochDay() - settings.metEpochDay else -1
    Row(Modifier.fillMaxWidth().cardSurface(spec).padding(14.dp)
        .clickable { if (days < 0) onSetToday() }) {
        Column {
            Text("相遇", fontSize = 13.sp, fontFamily = spec.titleFont,
                fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
            Text(if (days >= 0) "已经 ${days + 1} 天" else "点一下，把今天记成相遇日",
                fontSize = 12.sp, color = spec.accent)
        }
        Spacer(Modifier.width(8.dp))
    }
}
