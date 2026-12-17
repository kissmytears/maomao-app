package me.rerere.rikkahub.ui.pages.rooms

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.cardSurface
import me.rerere.rikkahub.ui.theme.materialTextButtonColors
import org.koin.compose.koinInject

/** 小屋小应用一条：id 稳定存进设置，label/sub 是架子上显示的。 */
data class CottageAppDef(val id: String, val label: String, val sub: String)

/** 小应用库全集（增删=从小屋架子上加/收起，应用本身不删；顺序可排）。 */
val CottageApps = listOf(
    CottageAppDef("diary", "日记", "他写的日记 · 真"),
    CottageAppDef("moments", "朋友圈", "他会发会评论 · 真"),
    CottageAppDef("anniversary", "纪念日", "已经/还有几天 · 真"),
    CottageAppDef("letters", "信箱", "他会回信 · 真"),
    CottageAppDef("music", "音乐", "一起听 · 真"),
    CottageAppDef("album", "相册", "落库成册 · 真"),
    CottageAppDef("coread", "共读", "他划线标注 · 真"),
    CottageAppDef("study", "书房", "书架与统计 · 真"),
    CottageAppDef("mood", "经期", "他陪你记着 · 真"),
    CottageAppDef("guard", "查岗", "权限骨架"),
    CottageAppDef("movie", "电影", "一起看 · 真"),
    CottageAppDef("call", "来电", "他邀请语音"),
    CottageAppDef("weather", "天气", "免密钥 · 真"),
    CottageAppDef("favorite", "收藏", "收藏的消息 · 真"),
)

/** 按存的顺序排全集：存过的在前（过滤掉不认识的 id），没存过的按默认序补在后面。 */
fun orderedCottageApps(settings: Settings): List<CottageAppDef> {
    val byId = CottageApps.associateBy { it.id }
    val ordered = settings.cottageAppOrder.mapNotNull { byId[it] }.distinctBy { it.id }
    return ordered + CottageApps.filter { app -> ordered.none { it.id == app.id } }
}

/** 小屋架子上真正显示的：排好序再去掉隐藏的。 */
fun visibleCottageApps(settings: Settings): List<CottageAppDef> =
    orderedCottageApps(settings).filter { it.id !in settings.cottageHiddenApps }

/**
 * 小应用库管理（真落库）：每个小屋应用可加回/收起（增删）、上移下移排序、一键恢复默认。
 * 桌面编辑模式和小屋页都能打开；卡面套家里质感×材质。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CottageAppLibrarySheet(onDismiss: () -> Unit) {
    val spec = LocalCardStyle.current
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val scope = rememberCoroutineScope()
    val ordered = orderedCottageApps(settings)
    val hidden = settings.cottageHiddenApps.toSet()

    fun save(order: List<String>, hiddenIds: List<String>) {
        scope.launch {
            store.update { it.copy(cottageAppOrder = order, cottageHiddenApps = hiddenIds) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = spec.container,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "小应用库", style = MaterialTheme.typography.titleMedium,
                        fontFamily = spec.titleFont,
                    )
                    Text(
                        "收起的不上小屋架子，数据都还在；顺序照这里排。",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(colors = materialTextButtonColors(), onClick = { save(emptyList(), emptyList()) }) {
                    Text("恢复默认", fontSize = 11.sp)
                }
            }
            Spacer(Modifier.padding(top = 8.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 460.dp),
            ) {
                itemsIndexed(ordered, key = { _, app -> app.id }) { index, app ->
                    val shown = app.id !in hidden
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                            .cardSurface(spec, RoundedCornerShape(spec.corner), shadowScale = 0.45f)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                app.label, fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold, fontFamily = spec.titleFont,
                                color = if (shown) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                app.sub, fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            colors = materialTextButtonColors(), enabled = index > 0,
                            onClick = {
                                val ids = ordered.map { it.id }.toMutableList()
                                val tmp = ids[index]; ids[index] = ids[index - 1]
                                ids[index - 1] = tmp
                                save(ids, settings.cottageHiddenApps)
                            },
                        ) { Text("↑", fontSize = 14.sp) }
                        TextButton(
                            colors = materialTextButtonColors(), enabled = index < ordered.lastIndex,
                            onClick = {
                                val ids = ordered.map { it.id }.toMutableList()
                                val tmp = ids[index]; ids[index] = ids[index + 1]
                                ids[index + 1] = tmp
                                save(ids, settings.cottageHiddenApps)
                            },
                        ) { Text("↓", fontSize = 14.sp) }
                        Text(
                            if (shown) "在架子上" else "已收起", fontSize = 11.sp,
                            fontWeight = if (shown) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (shown) spec.accent
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .cardSurface(spec, RoundedCornerShape(50), shadowScale = 0.35f)
                                .clickable {
                                    save(
                                        ordered.map { it.id },
                                        if (shown) settings.cottageHiddenApps + app.id
                                        else settings.cottageHiddenApps - app.id,
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}
