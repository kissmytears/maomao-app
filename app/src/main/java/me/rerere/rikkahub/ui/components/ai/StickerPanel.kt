package me.rerere.rikkahub.ui.components.ai

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.files.FilesManager
import me.rerere.rikkahub.data.files.saveUploadFromBytes
import me.rerere.rikkahub.data.model.StickerItem
import me.rerere.rikkahub.data.model.StickerPack
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.theme.cardSurface
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.materialContainer
import me.rerere.rikkahub.ui.theme.materialDialogShape
import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors
import me.rerere.rikkahub.ui.theme.materialTextButtonColors
import org.koin.compose.koinInject
import java.util.zip.ZipInputStream
import kotlin.uuid.Uuid

/**
 * 表情包面板（发送按钮左边 ☺ 打开）：顶部药丸切换 表情 / 贴纸 / 收藏 / 颜文字。
 * 图片贴纸可多选图片导入成包，也可导入 zip 图片包；图本体复制进 app 文件目录真落库，
 * 点一张即选发（发送时再复制一份进消息，删贴纸不影响已发消息），♥ 收藏，长按删图。
 * 卡面统一套家里卡片质感×材质（LocalCardStyle + cardSurface）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerPanelSheet(
    onPickEmoji: (String) -> Unit,
    onSendSticker: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val spec = LocalCardStyle.current
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val filesManager = koinInject<FilesManager>()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tab by remember { mutableStateOf(1) } // 0 表情 1 贴纸 2 收藏 3 颜文字
    var kaomojiCategory by remember { mutableStateOf(0) }
    var packFilter by remember { mutableStateOf("") } // ""=全部
    var packName by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<StickerItem?>(null) }
    var deletePack by remember { mutableStateOf<StickerPack?>(null) }

    fun importImages(uris: List<Uri>, sourceLabel: String) {
        if (uris.isEmpty() || busy) return
        busy = true; msg = null
        scope.launch {
            runCatching {
                val copied = withContext(Dispatchers.IO) {
                    filesManager.createChatFilesByContents(uris)
                }
                check(copied.isNotEmpty()) { "图片没复制进来" }
                val now = System.currentTimeMillis()
                val pack = StickerPack(
                    id = Uuid.random().toString(),
                    name = packName.trim().ifBlank {
                        "表情包 ${settings.stickerPacks.size + 1}"
                    },
                    createdAt = now,
                )
                val items = copied.map { uri ->
                    StickerItem(
                        id = Uuid.random().toString(), uri = uri.toString(),
                        name = filesManager.getFileNameFromUri(uri).orEmpty(),
                        packId = pack.id, createdAt = now,
                    )
                }
                store.update {
                    it.copy(
                        stickerPacks = it.stickerPacks + pack,
                        stickers = it.stickers + items,
                    )
                }
                pack.id to items.size
            }.onSuccess { (packId, count) ->
                packFilter = packId; tab = 1; packName = ""
                msg = "$sourceLabel 已导入 $count 张"
            }.onFailure { msg = it.message ?: "导入失败" }
            busy = false
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { picked -> importImages(picked, "图片") }

    // zip 图片包：解出里面的图片逐张落盘成一包（限 200 张、单张 20MB，防误选大文件）
    val zipPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null || busy) return@rememberLauncherForActivityResult
        busy = true; msg = null
        scope.launch {
            runCatching {
                val now = System.currentTimeMillis()
                val pack = StickerPack(
                    id = Uuid.random().toString(),
                    name = packName.trim().ifBlank {
                        filesManager.getFileNameFromUri(uri)
                            ?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                            ?: "表情包 ${settings.stickerPacks.size + 1}"
                    },
                    createdAt = now,
                )
                val items = mutableListOf<StickerItem>()
                withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: error("这个文件打不开")
                    ZipInputStream(input).use { zip ->
                        var entry = zip.nextEntry
                        while (entry != null && items.size < 200) {
                            val name = entry.name.substringAfterLast('/')
                            val ext = name.substringAfterLast('.', "").lowercase()
                            if (!entry.isDirectory && ext in setOf("png", "jpg", "jpeg", "gif", "webp")) {
                                val bytes = zip.readBytes()
                                if (bytes.isNotEmpty() && bytes.size <= 20 * 1024 * 1024) {
                                    val mime = when (ext) {
                                        "jpg", "jpeg" -> "image/jpeg"
                                        "gif" -> "image/gif"
                                        "webp" -> "image/webp"
                                        else -> "image/png"
                                    }
                                    val saved = filesManager.saveUploadFromBytes(bytes, name, mime)
                                    items += StickerItem(
                                        id = Uuid.random().toString(),
                                        uri = Uri.fromFile(filesManager.getFile(saved)).toString(),
                                        name = name, packId = pack.id, createdAt = now,
                                    )
                                }
                            }
                            zip.closeEntry()
                            entry = zip.nextEntry
                        }
                    }
                }
                check(items.isNotEmpty()) { "这个包里没找到图片" }
                store.update {
                    it.copy(
                        stickerPacks = it.stickerPacks + pack,
                        stickers = it.stickers + items,
                    )
                }
                pack.id to items.size
            }.onSuccess { (packId, count) ->
                packFilter = packId; tab = 1; packName = ""
                msg = "图片包已导入 $count 张"
            }.onFailure { msg = it.message ?: "图片包导入失败" }
            busy = false
        }
    }

    fun send(item: StickerItem) {
        if (busy) return
        busy = true
        scope.launch {
            // 复制一份进消息：之后删贴纸/删包不会把已发消息的图一起删掉
            val copied = withContext(Dispatchers.IO) {
                runCatching {
                    filesManager.createChatFilesByContents(listOf(Uri.parse(item.uri)))
                        .firstOrNull()?.toString()
                }.getOrNull()
            }
            busy = false
            onSendSticker(copied ?: item.uri)
        }
    }

    val shown = when (tab) {
        2 -> settings.stickers.filter { it.favorite }
        else -> settings.stickers.filter { packFilter.isBlank() || it.packId == packFilter }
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
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "表情包", style = MaterialTheme.typography.titleMedium,
                    fontFamily = spec.titleFont, modifier = Modifier.weight(1f),
                )
                listOf("表情", "贴纸", "收藏", "颜文字").forEachIndexed { i, label ->
                    Text(
                        label, fontSize = 12.sp,
                        fontWeight = if (tab == i) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (tab == i) spec.accent
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .cardSurface(
                                spec, RoundedCornerShape(50),
                                shadowScale = if (tab == i) 0.8f else 0.3f,
                            )
                            .clickable { tab = i }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                }
            }

            if (tab == 0) {
                val emojis = listOf(
                    "🥺", "😌", "😼", "😚", "😽", "✨", "🌙", "🌸", "💗", "🫶", "🥰", "😴",
                    "(˶ᵔᵕᵔ˶)", "(≧▽≦)", "(๑˃ᴗ˂)ﻭ", "(つ≧▽≦)つ", "(づ￣ ³￣)づ", "(♡˙︶˙♡)",
                    "(=^･ω･^=)", "(ฅ^•ﻌ•^ฅ)", "(´；ω；`)", "(╥﹏╥)", "(¬_¬)", "(눈_눈)",
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(6),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 12.dp).heightIn(max = 320.dp),
                ) {
                    items(emojis) { emoji ->
                        Box(
                            Modifier.cardSurface(spec, RoundedCornerShape(spec.corner), shadowScale = 0.4f)
                                .clickable { onPickEmoji(emoji) }
                                .padding(vertical = 10.dp, horizontal = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(emoji, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                        }
                    }
                }
            } else if (tab == 3) {
                // 颜文字（从加号菜单挪进来）：分类小字切换，点一下插入输入框不关面板，可连点
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                ) {
                    KaomojiCategories.forEachIndexed { i, (label, _) ->
                        Text(
                            label, fontSize = 12.sp,
                            fontWeight = if (kaomojiCategory == i) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (kaomojiCategory == i) spec.accent
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable { kaomojiCategory = i }
                                .padding(vertical = 4.dp),
                        )
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(max = 320.dp),
                ) {
                    items(KaomojiCategories[kaomojiCategory].second) { kaomoji ->
                        Box(
                            Modifier.cardSurface(spec, RoundedCornerShape(spec.corner), shadowScale = 0.4f)
                                .clickable { onPickEmoji(kaomoji) }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(kaomoji, fontSize = 13.sp, maxLines = 1)
                        }
                    }
                }
            } else {
                // 包筛选：全部 + 每一包；选中的包可删整包
                if (settings.stickerPacks.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 10.dp),
                    ) {
                        item {
                            PackChip("全部", packFilter.isBlank()) { packFilter = "" }
                        }
                        items(settings.stickerPacks, key = { it.id }) { pack ->
                            PackChip(
                                "${pack.name} ${settings.stickers.count { it.packId == pack.id }}",
                                packFilter == pack.id,
                            ) { packFilter = pack.id }
                        }
                    }
                }
                val currentPack = settings.stickerPacks.firstOrNull { it.id == packFilter }
                if (currentPack != null && tab == 1) {
                    TextButton(
                        colors = materialTextButtonColors(),
                        onClick = { deletePack = currentPack },
                    ) { Text("删除「${currentPack.name}」整包", fontSize = 11.sp) }
                }

                if (shown.isEmpty()) {
                    Text(
                        if (tab == 2) "还没收藏贴纸，点贴纸右下角的 ♡ 就收进这里。"
                        else "还没导入贴纸，下面选几张图进来成一包，点一张就发出去。",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 10.dp).heightIn(max = 340.dp),
                    ) {
                        items(shown, key = { it.id }) { item ->
                            Box(
                                Modifier.cardSurface(
                                    spec, RoundedCornerShape(spec.corner), shadowScale = 0.4f,
                                ).combinedClickable(
                                    onClick = { send(item) },
                                    onLongClick = { deleteTarget = item },
                                ).padding(4.dp),
                            ) {
                                AsyncImage(
                                    item.uri, item.name.ifBlank { "贴纸" },
                                    Modifier.fillMaxWidth().height(72.dp),
                                    contentScale = ContentScale.Fit,
                                )
                                Text(
                                    if (item.favorite) "♥" else "♡", fontSize = 15.sp,
                                    color = spec.accent,
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                        .clickable {
                                            scope.launch {
                                                store.update { s ->
                                                    s.copy(stickers = s.stickers.map {
                                                        if (it.id == item.id)
                                                            it.copy(favorite = !it.favorite) else it
                                                    })
                                                }
                                            }
                                        }.padding(horizontal = 4.dp),
                                )
                            }
                        }
                    }
                    Text(
                        "点一张就发 · ♡ 收藏 · 长按删除",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }

                // 导入区：起包名 + 多选图片 / zip 图片包
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 10.dp),
                ) {
                    OutlinedTextField(
                        packName, { packName = it },
                        placeholder = { Text("新包名字（可不填）", fontSize = 11.sp) },
                        singleLine = true, modifier = Modifier.weight(1f),
                        colors = materialOutlinedTextFieldColors(),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        colors = materialTextButtonColors(), enabled = !busy,
                        onClick = {
                            imagePicker.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly,
                                )
                            )
                        },
                    ) { Text(if (busy) "导入中…" else "选图导入成包", fontSize = 12.sp) }
                    TextButton(
                        colors = materialTextButtonColors(), enabled = !busy,
                        onClick = {
                            zipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed"))
                        },
                    ) { Text("导入 zip 图片包", fontSize = 12.sp) }
                }
                msg?.let {
                    Text(
                        it, fontSize = 11.sp, color = spec.accent,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }

    deleteTarget?.let { item ->
        AlertDialog(
            containerColor = materialContainer(), shape = materialDialogShape(),
            onDismissRequest = { deleteTarget = null },
            title = { Text("删掉这张贴纸？") },
            text = {
                Text(
                    item.name.ifBlank { "这张图" } + " 会从贴纸和收藏里一起删掉，已发出去的不受影响。",
                    maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
            },
            confirmButton = {
                TextButton(colors = materialTextButtonColors(), onClick = {
                    deleteTarget = null
                    scope.launch {
                        store.update { s -> s.copy(stickers = s.stickers.filter { it.id != item.id }) }
                        withContext(Dispatchers.IO) {
                            runCatching { filesManager.deleteChatFiles(listOf(Uri.parse(item.uri))) }
                        }
                    }
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(colors = materialTextButtonColors(), onClick = { deleteTarget = null }) {
                    Text("留着")
                }
            },
        )
    }
    deletePack?.let { pack ->
        AlertDialog(
            containerColor = materialContainer(), shape = materialDialogShape(),
            onDismissRequest = { deletePack = null },
            title = { Text("删掉「${pack.name}」整包？") },
            text = { Text("包里 ${settings.stickers.count { it.packId == pack.id }} 张一起删，收藏里的也删，已发出去的不受影响。") },
            confirmButton = {
                TextButton(colors = materialTextButtonColors(), onClick = {
                    deletePack = null; packFilter = ""
                    val uris = settings.stickers.filter { it.packId == pack.id }.map { Uri.parse(it.uri) }
                    scope.launch {
                        store.update { s ->
                            s.copy(
                                stickerPacks = s.stickerPacks.filter { it.id != pack.id },
                                stickers = s.stickers.filter { it.packId != pack.id },
                            )
                        }
                        withContext(Dispatchers.IO) {
                            runCatching { filesManager.deleteChatFiles(uris) }
                        }
                    }
                }) { Text("删除整包") }
            },
            dismissButton = {
                TextButton(colors = materialTextButtonColors(), onClick = { deletePack = null }) {
                    Text("留着")
                }
            },
        )
    }
}

@Composable
private fun PackChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val spec = LocalCardStyle.current
    Text(
        label, fontSize = 11.sp, maxLines = 1,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        color = if (selected) spec.accent else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .cardSurface(spec, RoundedCornerShape(50), shadowScale = if (selected) 0.8f else 0.3f)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}
