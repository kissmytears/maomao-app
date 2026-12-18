package me.rerere.rikkahub.ui.pages.desktop

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.rerere.rikkahub.data.datastore.DesktopStyle
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.files.FilesManager
import me.rerere.rikkahub.data.model.DesktopPhotoWidget
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.theme.CardStyleSpec
import me.rerere.rikkahub.ui.theme.cardSurface
import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors
import me.rerere.rikkahub.ui.theme.materialTextButtonColors
import org.koin.compose.koinInject
import kotlin.uuid.Uuid

/**
 * 桌面图片小组件（真）：编辑模式选图添加，图复制进 app 文件目录落库，重启还在；
 * 可多张、写一句小字、换图、上下排序、删除。卡面套家里质感×材质。
 * onRemoveWidget=把「照片」组件从桌面收起（图还留着，再添加就回来）。
 */
@Composable
fun DesktopPhotoSection(
    spec: CardStyleSpec,
    editing: Boolean,
    onRemoveWidget: () -> Unit,
) {
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val filesManager = koinInject<FilesManager>()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var replaceId by remember { mutableStateOf<String?>(null) }
    val photos = settings.desktopPhotoWidgets

    fun save(next: List<DesktopPhotoWidget>) {
        scope.launch { store.update { it.copy(desktopPhotoWidgets = next) } }
    }

    val addPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { picked ->
        if (picked.isEmpty() || busy) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val copied = withContext(Dispatchers.IO) {
                runCatching { filesManager.createChatFilesByContents(picked) }
                    .getOrDefault(emptyList())
            }
            if (copied.isNotEmpty()) {
                val now = System.currentTimeMillis()
                save(photos + copied.map {
                    DesktopPhotoWidget(Uuid.random().toString(), it.toString(), "", now)
                })
            }
            busy = false
        }
    }
    val replacePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val id = replaceId; replaceId = null
        if (uri == null || id == null || busy) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val copied = withContext(Dispatchers.IO) {
                runCatching { filesManager.createChatFilesByContents(listOf(uri)) }
                    .getOrDefault(emptyList())
            }
            copied.firstOrNull()?.let { newUri ->
                save(photos.map { if (it.id == id) it.copy(uri = newUri.toString()) else it })
            }
            busy = false
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (photos.isEmpty()) {
            Column(Modifier.fillMaxWidth().cardSurface(spec).padding(14.dp)) {
                Text(
                    "照片", fontSize = 13.sp, fontFamily = spec.titleFont,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "选一张照片放桌面，存进小屋里重启还在。",
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    colors = materialTextButtonColors(), enabled = !busy,
                    onClick = {
                        addPicker.launch(
                            androidx.activity.result.PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly,
                            )
                        )
                    },
                ) { Text(if (busy) "放进来中…" else "选图放上桌面", fontSize = 12.sp) }
            }
        }
        photos.forEachIndexed { index, photo ->
            Column(Modifier.fillMaxWidth().cardSurface(spec).padding(10.dp)) {
                AsyncImage(
                    photo.uri, photo.caption.ifBlank { "桌面照片" },
                    Modifier.fillMaxWidth().height(180.dp)
                        .clip(RoundedCornerShape(spec.corner)),
                    contentScale = ContentScale.Crop,
                )
                if (photo.caption.isNotBlank() && !editing) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        photo.caption, fontSize = 12.sp, color = spec.accent,
                        fontFamily = spec.titleFont,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                if (editing) {
                    var caption by remember(photo.id, photo.caption) {
                        mutableStateOf(photo.caption)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        caption, { caption = it },
                        placeholder = { Text("给这张照片写一句小字", fontSize = 11.sp) },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                        colors = materialOutlinedTextFieldColors(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        TextButton(colors = materialTextButtonColors(), onClick = {
                            save(photos.map {
                                if (it.id == photo.id) it.copy(caption = caption.trim()) else it
                            })
                        }) { Text("存小字", fontSize = 11.sp) }
                        TextButton(colors = materialTextButtonColors(), enabled = !busy, onClick = {
                            replaceId = photo.id
                            replacePicker.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly,
                                )
                            )
                        }) { Text("换图", fontSize = 11.sp) }
                        TextButton(
                            colors = materialTextButtonColors(), enabled = index > 0,
                            onClick = {
                                save(photos.toMutableList().apply {
                                    val tmp = this[index]; this[index] = this[index - 1]
                                    this[index - 1] = tmp
                                })
                            },
                        ) { Text("上移", fontSize = 11.sp) }
                        TextButton(
                            colors = materialTextButtonColors(), enabled = index < photos.lastIndex,
                            onClick = {
                                save(photos.toMutableList().apply {
                                    val tmp = this[index]; this[index] = this[index + 1]
                                    this[index + 1] = tmp
                                })
                            },
                        ) { Text("下移", fontSize = 11.sp) }
                        TextButton(colors = materialTextButtonColors(), onClick = {
                            save(photos.filter { it.id != photo.id })
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    runCatching {
                                        filesManager.deleteChatFiles(listOf(Uri.parse(photo.uri)))
                                    }
                                }
                            }
                        }) { Text("删除", fontSize = 11.sp) }
                    }
                }
            }
        }
        if (editing) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (busy) "放进来中…" else "+ 添加照片",
                    fontSize = 11.sp, color = spec.accent,
                    modifier = Modifier.cardSurface(spec, RoundedCornerShape(8.dp), 0.35f)
                        .clickable(enabled = !busy) {
                            addPicker.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly,
                                )
                            )
                        }.padding(horizontal = 10.dp, vertical = 6.dp),
                )
                Text(
                    "收起照片组件", fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.cardSurface(spec, RoundedCornerShape(8.dp), 0.35f)
                        .clickable { onRemoveWidget() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

/** 桌面网格密度：列数 3-6、行数 0（不限）-8，步进器调，存 DesktopStyle 真落库。 */
@Composable
fun GridDensityRow(style: DesktopStyle, update: (DesktopStyle) -> Unit) {
    Column {
        DensityStepper(
            label = "每页列数", value = style.gridColumns.coerceIn(3, 6),
            range = 3..6, suffix = "列",
        ) { update(style.copy(gridColumns = it)) }
        DensityStepper(
            label = "每页行数", value = (if (style.gridRows <= 0) 6 else style.gridRows).coerceIn(3, 8),
            range = 3..8, suffix = "行",
        ) { update(style.copy(gridRows = it)) }
        Text(
            "列越多图标越密；一页放不下自动翻到下一页（照 PWA 4 列 × 6 行）。",
            fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DensityStepper(
    label: String,
    value: Int,
    range: IntRange,
    suffix: String,
    zeroLabel: String? = null,
    onChange: (Int) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    ) {
        Text(label, fontSize = 12.sp, modifier = Modifier.weight(1f))
        TextButton(
            colors = materialTextButtonColors(), enabled = value > range.first,
            onClick = { onChange(value - 1) },
        ) { Text("−", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        Text(
            if (value == 0 && zeroLabel != null) zeroLabel else "$value $suffix",
            fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        )
        TextButton(
            colors = materialTextButtonColors(), enabled = value < range.last,
            onClick = { onChange(value + 1) },
        ) { Text("+", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
    }
}
