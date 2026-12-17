package me.rerere.rikkahub.ui.pages.setting

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.rerere.rikkahub.data.datastore.ChatFontFamily
import me.rerere.rikkahub.data.datastore.DisplaySetting
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.CardGroup
import me.rerere.rikkahub.ui.theme.CustomColors
import me.rerere.rikkahub.ui.theme.FontImportMimeTypes
import me.rerere.rikkahub.ui.theme.deleteLibraryFontFile
import me.rerere.rikkahub.ui.theme.importFontToLibrary
import me.rerere.rikkahub.utils.plus
import org.koin.androidx.compose.koinViewModel

/** 字体与排版子页面（宝宝定）：从气泡页搬出来，字体选择和排版都在这里。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingFontPage(vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    var ds by remember(settings) { mutableStateOf(settings.displaySetting) }
    fun update(setting: DisplaySetting) {
        ds = setting
        vm.updateSettings { it.copy(displaySetting = setting) }
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fontImportError by remember { mutableStateOf("") }
    val fontPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) { importFontToLibrary(context, uri) }
            }.onSuccess { font ->
                fontImportError = ""
                update(
                    ds.copy(
                        importedFonts = ds.importedFonts + font,
                        chatFontFamily = ChatFontFamily.CUSTOM,
                        chatCustomFontId = font.id,
                        chatCustomFontPath = font.relativePath,
                        chatCustomFontName = font.name,
                    )
                )
            }.onFailure { fontImportError = "导入失败：${it.message.orEmpty()}" }
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("字体与排版") },
                navigationIcon = { BackButton() },
                colors = CustomColors.topBarColors,
            )
        },
        containerColor = CustomColors.topBarColors.containerColor,
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding + PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                CardGroup(title = { Text("字体") }) {
                    formItem(headlineContent = { Text("正文字体") }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                ChatFontFamily.DEFAULT to "系统",
                                ChatFontFamily.SERIF to "衬线",
                                ChatFontFamily.MONOSPACE to "等宽",
                                ChatFontFamily.SCRIPT to "花体（占位）",
                                ChatFontFamily.CUSTOM to "字体库",
                            ).forEach { (family, label) ->
                                ChoiceCard(label, ds.chatFontFamily == family) {
                                    update(ds.copy(chatFontFamily = family))
                                }
                            }
                        }
                    }
                    formItem(headlineContent = { Text("界面字体") }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                ChatFontFamily.DEFAULT to "系统",
                                ChatFontFamily.SERIF to "衬线",
                                ChatFontFamily.MONOSPACE to "等宽",
                                ChatFontFamily.SCRIPT to "花体（占位）",
                                ChatFontFamily.CUSTOM to "字体库",
                            ).forEach { (family, label) ->
                                ChoiceCard(label, ds.uiFontFamily == family) {
                                    update(ds.copy(uiFontFamily = family))
                                }
                            }
                        }
                        Text(
                            "界面字体管标题/按钮/设置项，正文字体只管聊天正文，分开选。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    formItem(headlineContent = { Text("字体库") }) {
                        if (ds.importedFonts.isEmpty() && ds.chatCustomFontPath.isBlank()) {
                            Text(
                                "还没导入字体。导入的字体存进库里，可以存多款随时换。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        ds.importedFonts.forEach { font ->
                            val isBody = ds.chatFontFamily == ChatFontFamily.CUSTOM &&
                                ds.chatCustomFontId == font.id
                            val isUi = ds.uiFontFamily == ChatFontFamily.CUSTOM &&
                                ds.uiCustomFontId == font.id
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    font.name + when {
                                        isBody && isUi -> "（正文+界面）"
                                        isBody -> "（正文）"
                                        isUi -> "（界面）"
                                        else -> ""
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ChoiceCard("用作正文", isBody) {
                                        update(
                                            ds.copy(
                                                chatFontFamily = ChatFontFamily.CUSTOM,
                                                chatCustomFontId = font.id,
                                                chatCustomFontPath = font.relativePath,
                                                chatCustomFontName = font.name,
                                            )
                                        )
                                    }
                                    ChoiceCard("用作界面", isUi) {
                                        update(
                                            ds.copy(
                                                uiFontFamily = ChatFontFamily.CUSTOM,
                                                uiCustomFontId = font.id,
                                            )
                                        )
                                    }
                                    ChoiceCard("删除", false) {
                                        deleteLibraryFontFile(context, font.relativePath)
                                        update(
                                            ds.copy(
                                                importedFonts = ds.importedFonts.filter { it.id != font.id },
                                                chatFontFamily = if (isBody) ChatFontFamily.DEFAULT else ds.chatFontFamily,
                                                chatCustomFontId = if (isBody) "" else ds.chatCustomFontId,
                                                uiFontFamily = if (isUi) ChatFontFamily.DEFAULT else ds.uiFontFamily,
                                                uiCustomFontId = if (isUi) "" else ds.uiCustomFontId,
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        if (ds.chatCustomFontPath.isNotBlank() &&
                            ds.importedFonts.none { it.relativePath == ds.chatCustomFontPath }
                        ) {
                            Text(
                                "旧版导入的字体：${ds.chatCustomFontName.ifBlank { "自定义" }}（正文在用）",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        ChoiceCard("导入字体文件", false) { fontPicker.launch(FontImportMimeTypes) }
                        if (fontImportError.isNotBlank()) {
                            Text(
                                fontImportError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
            item {
                CardGroup(title = { Text("排版") }) {
                    sliderItem("正文字号", "${(ds.fontSizeRatio * 100).roundToInt()}%", ds.fontSizeRatio, 0.1f..2f) {
                        update(ds.copy(fontSizeRatio = it))
                    }
                    sliderItem("界面字号", "${(ds.uiFontScale * 100).roundToInt()}%", ds.uiFontScale, 0.85f..1.15f) {
                        update(ds.copy(uiFontScale = it))
                    }
                    sliderItem("行距", "${(ds.lineHeightRatio * 100).roundToInt()}%", ds.lineHeightRatio, 0.8f..2f) {
                        update(ds.copy(lineHeightRatio = it))
                    }
                    sliderItem("段距", "${ds.paragraphSpacingDp.roundToInt()}dp", ds.paragraphSpacingDp, 0f..24f) {
                        update(ds.copy(paragraphSpacingDp = it))
                    }
                    sliderItem(
                        "字间距", "${(ds.letterSpacingEm * 100).roundToInt()}",
                        ds.letterSpacingEm, -0.05f..0.2f,
                    ) { update(ds.copy(letterSpacingEm = it)) }
                    sliderItem(
                        "首行缩进", "${ds.firstLineIndentChars}格",
                        ds.firstLineIndentChars.toFloat(), 0f..4f,
                    ) { update(ds.copy(firstLineIndentChars = it.roundToInt().coerceIn(0, 4))) }
                }
            }

        }
    }
}
