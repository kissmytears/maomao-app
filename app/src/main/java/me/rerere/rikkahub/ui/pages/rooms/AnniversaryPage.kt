package me.rerere.rikkahub.ui.pages.rooms

import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors
import me.rerere.rikkahub.ui.theme.materialSwitchColors

import me.rerere.rikkahub.ui.theme.materialTextButtonColors

import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.Anniversary
import me.rerere.rikkahub.service.AnniversaryScheduler
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.cardSurface
import org.koin.compose.koinInject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.uuid.Uuid

/** 纪念日天数文案：每年重复的算下一次还有几天，不重复的过去算已经几天。 */
fun anniversaryDaysText(item: Anniversary, today: LocalDate = LocalDate.now()): String {
    val date = LocalDate.ofEpochDay(item.dateEpochDay)
    if (item.repeatYearly) {
        var next = date.withYear(today.year)
        if (next.isBefore(today)) next = next.plusYears(1)
        val days = ChronoUnit.DAYS.between(today, next)
        val years = next.year - date.year
        return when {
            days == 0L && years > 0 -> "就是今天 · ${years}周年"
            days == 0L -> "就是今天"
            years > 0 -> "还有 $days 天 · ${years}周年"
            else -> "还有 $days 天"
        }
    }
    val days = ChronoUnit.DAYS.between(date, today)
    return when {
        days > 0 -> "已经 $days 天"
        days == 0L -> "就是今天"
        else -> "还有 ${-days} 天"
    }
}

@Composable
fun AnniversaryPage() {
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val scope = rememberCoroutineScope()
    val spec = LocalCardStyle.current
    val nav = LocalNavController.current
    var name by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var repeatYearly by remember { mutableStateOf(true) }
    var remind by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<Anniversary?>(null) }
    val context = LocalContext.current
    LaunchedEffect(settings.anniversaries) {
        AnniversaryScheduler.sync(context, settings.anniversaries)
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(colors = materialTextButtonColors(), onClick = { nav.popBackStack() }) { Text("‹ 返回") }
            Column {
                Text("纪念日", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = spec.titleFont)
                Text("已经几天、还有几天，都记在这里", fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(12.dp))
        // 新增
        Column(
            Modifier.fillMaxWidth().cardSurface(spec, RoundedCornerShape(spec.corner)).padding(16.dp)
        ) {
            OutlinedTextField(name, { name = it }, label = { Text("名字，如「在一起纪念日」") },
                modifier = Modifier.fillMaxWidth(), singleLine = true, colors = materialOutlinedTextFieldColors())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(dateText, { dateText = it }, label = { Text("日期，如 2025-03-28") },
                modifier = Modifier.fillMaxWidth(), singleLine = true, colors = materialOutlinedTextFieldColors())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("每年重复", fontSize = 13.sp, modifier = Modifier.weight(1f))
                Switch(repeatYearly, { repeatYearly = it }, colors = materialSwitchColors())
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("到点提醒（当天和前一天早上九点通知）", fontSize = 13.sp, modifier = Modifier.weight(1f))
                Switch(remind, { remind = it }, colors = materialSwitchColors())
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
            TextButton(colors = materialTextButtonColors(), onClick = {
                val date = runCatching {
                    LocalDate.parse(dateText.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
                }.getOrNull()
                if (name.isBlank() || date == null) {
                    error = "名字和日期都要填对，日期像 2025-03-28 这样"
                } else {
                    error = null
                    val item = Anniversary(Uuid.random().toString(), name.trim(),
                        date.toEpochDay(), repeatYearly, remind)
                    name = ""; dateText = ""
                    scope.launch {
                        store.update { it.copy(anniversaries = it.anniversaries + item) }
                    }
                }
            }) { Text("记下这一天") }
        }
        Spacer(Modifier.height(14.dp))
        if (settings.anniversaries.isEmpty()) {
            Text("还没有纪念日，把你们的日子记下来吧。", fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(settings.anniversaries, key = { it.id }) { item ->
                Column(
                    Modifier.fillMaxWidth()
                        .cardSurface(spec, RoundedCornerShape(spec.corner))
                        .combinedClickable(onClick = {}, onLongClick = { pendingDelete = item })
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                fontFamily = spec.titleFont)
                            Text(
                                LocalDate.ofEpochDay(item.dateEpochDay)
                                    .format(DateTimeFormatter.ofPattern("yyyy年M月d日")) +
                                    if (item.repeatYearly) " · 每年" else "",
                                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(anniversaryDaysText(item), fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold, color = spec.accent)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("提醒", fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Switch(item.remind, { v ->
                            scope.launch {
                                store.update { s ->
                                    s.copy(anniversaries = s.anniversaries.map {
                                        if (it.id == item.id) it.copy(remind = v) else it
                                    })
                                }
                            }
                        }, colors = materialSwitchColors())
                        TextButton(colors = materialTextButtonColors(), onClick = { pendingDelete = item }) {
                            Text("删除", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
    pendingDelete?.let { item ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("删掉「${item.name}」？") },
            confirmButton = {
                TextButton(colors = materialTextButtonColors(), onClick = {
                    scope.launch {
                        store.update { s ->
                            s.copy(anniversaries = s.anniversaries.filter { it.id != item.id })
                        }
                    }
                    pendingDelete = null
                }) { Text("删除") }
            },
            dismissButton = { TextButton(colors = materialTextButtonColors(), onClick = { pendingDelete = null }) { Text("取消") } },
        )
    }
}
