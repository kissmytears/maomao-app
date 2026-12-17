package me.rerere.rikkahub.ui.pages.setting

import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors
import me.rerere.rikkahub.ui.theme.materialSliderColors
import me.rerere.rikkahub.ui.theme.materialContainer
import me.rerere.rikkahub.ui.theme.materialDialogShape
import me.rerere.rikkahub.ui.theme.materialTextButtonColors

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import me.rerere.rikkahub.data.datastore.ChatAppearancePack
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.theme.applyCustomCss
import me.rerere.rikkahub.ui.theme.mergedWithAppearancePack
import me.rerere.rikkahub.ui.theme.appearancePackCopy
import me.rerere.rikkahub.ui.theme.exportCustomCss
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt
import me.rerere.rikkahub.data.datastore.ChatFontFamily
import me.rerere.rikkahub.data.datastore.ChainOfThoughtStyle
import me.rerere.rikkahub.data.datastore.DisplaySetting
import me.rerere.rikkahub.ui.components.message.CenteredHint
import me.rerere.rikkahub.ui.components.message.CenteredHintStyle
import me.rerere.rikkahub.ui.components.message.ThinkingChainIcon
import me.rerere.rikkahub.ui.components.message.ThinkingDisplayMode
import me.rerere.rikkahub.ui.components.message.ThinkingIconStyle
import me.rerere.rikkahub.ui.components.message.ThinkingPillHeader
import me.rerere.rikkahub.ui.components.message.DialogueText
import me.rerere.rikkahub.ui.components.message.AvatarFrameConfig
import me.rerere.rikkahub.ui.components.message.FramedChatAvatar
import me.rerere.rikkahub.ui.components.message.avatarFrameConfig
import me.rerere.rikkahub.ui.components.message.avatarFrameLabel
import coil3.compose.AsyncImage
import me.rerere.rikkahub.data.datastore.ChatBackgroundEntry
import me.rerere.rikkahub.data.files.FilesManager
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.components.ai.ChatChromeIcon
import me.rerere.rikkahub.ui.components.ai.ChatChromeIconView
import me.rerere.rikkahub.ui.components.ai.FloatingEffect
import me.rerere.rikkahub.ui.components.ui.CardGroup
import me.rerere.rikkahub.ui.components.ui.CardGroupValue
import me.rerere.rikkahub.ui.components.ui.switchItem
import me.rerere.rikkahub.ui.theme.BubbleTexture
import me.rerere.rikkahub.ui.theme.CustomColors
import me.rerere.rikkahub.ui.theme.bubbleTextureDecor
import me.rerere.rikkahub.ui.theme.bubbleTextureSpec
import me.rerere.rikkahub.ui.theme.FontImportMimeTypes
import me.rerere.rikkahub.ui.theme.deleteLibraryFontFile
import me.rerere.rikkahub.ui.theme.importFontToLibrary
import me.rerere.rikkahub.ui.theme.rememberChatFontFamily
import me.rerere.rikkahub.ui.theme.rememberUiFontFamily
import me.rerere.rikkahub.utils.plus
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/** 气泡独立页（Virgo 复刻）：气泡细调 + 头像 + 字体字号，实时预览。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingBubblePage(section: String = "avatar", vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    var ds by remember(settings) { mutableStateOf(settings.displaySetting) }
    fun update(setting: DisplaySetting) {
        ds = setting
        vm.updateSettings { it.copy(displaySetting = setting) }
    }
    val context = LocalContext.current
    val navController = LocalNavController.current
    val scope = rememberCoroutineScope()
    var fontImportError by remember { mutableStateOf("") }
    val clipboard = LocalClipboard.current
    val toaster = LocalToaster.current
    var cssText by remember(settings.displaySetting.customCss) { mutableStateOf(settings.displaySetting.customCss) }
    var packName by remember { mutableStateOf("") }
    var importText by remember { mutableStateOf("") }
    val packJson = remember { Json { ignoreUnknownKeys = true; prettyPrint = true } }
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

    // 头像框弹窗：我的/他的分开选，点设置行打开
    var showFrameDialog by remember { mutableStateOf(false) }
    var frameSideMine by remember { mutableStateOf(false) }
    val filesManager: FilesManager = koinInject()
    fun updateFrame(isMine: Boolean, cfg: AvatarFrameConfig) {
        update(
            if (isMine) ds.copy(
                avatarFrameMine = cfg.style,
                avatarFrameMineColorArgb = cfg.colorArgb,
                avatarFrameMineWidthDp = cfg.widthDp,
                avatarFrameMineImage = cfg.image,
                avatarFrameMineSize = cfg.sizeRatio,
                avatarFrameMineOffsetXDp = cfg.offsetXDp,
                avatarFrameMineOffsetYDp = cfg.offsetYDp,
            ) else ds.copy(
                avatarFrameHis = cfg.style,
                avatarFrameHisColorArgb = cfg.colorArgb,
                avatarFrameHisWidthDp = cfg.widthDp,
                avatarFrameHisImage = cfg.image,
                avatarFrameHisSize = cfg.sizeRatio,
                avatarFrameHisOffsetXDp = cfg.offsetXDp,
                avatarFrameHisOffsetYDp = cfg.offsetYDp,
            )
        )
    }
    val frameImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val side = frameSideMine
        scope.launch {
            val local = withContext(Dispatchers.IO) {
                filesManager.createChatFilesByContents(listOf(uri)).firstOrNull()
            }
            if (local != null) {
                updateFrame(side, ds.avatarFrameConfig(side).copy(style = "image", image = local.toString()))
            } else {
                toaster.show("这张图没选上，换一张试试")
            }
        }
    }

    // 聊天背景图仓库（宝宝定：多存上传的背景图，随时切换）
    val backgroundPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val locals = withContext(Dispatchers.IO) { filesManager.createChatFilesByContents(uris) }
            if (locals.isEmpty()) {
                toaster.show("这几张图没选上，换几张试试")
            } else {
                val now = System.currentTimeMillis()
                val entries = locals.mapIndexed { i, local ->
                    ChatBackgroundEntry(
                        id = "bg_${now}_$i",
                        uri = local.toString(),
                        name = "背景 ${ds.chatBackgrounds.size + i + 1}",
                        addedAt = now,
                    )
                }
                update(ds.copy(
                    chatBackgrounds = ds.chatBackgrounds + entries,
                    chatBackgroundSelectedId = entries.last().id,
                ))
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(when (section) { "beauty" -> "美化"; "font" -> "字体与排版"; "dialogue" -> "对白样式"; "page" -> "页面显示"; "background" -> "聊天背景"; else -> "头像与气泡" }) },
                navigationIcon = { BackButton() },
                colors = CustomColors.topBarColors,
            )
        },
        containerColor = CustomColors.topBarColors.containerColor,
    ) { contentPadding ->
        if (showFrameDialog) {
            AvatarFrameDialog(
                ds = ds,
                isMine = frameSideMine,
                onSideChange = { frameSideMine = it },
                onUpdate = { cfg -> updateFrame(frameSideMine, cfg) },
                onPickImage = { frameImagePicker.launch("image/*") },
                onDismiss = { showFrameDialog = false },
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding + PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (section == "avatar" || section == "font" || section == "dialogue" || section == "page") item { BubblePreview(ds) }

            if (section == "avatar") item {
                CardGroup(title = { Text("气泡") }) {
                    switchItem(
                        checked = ds.showAssistantBubble,
                        onCheckedChange = { update(ds.copy(showAssistantBubble = it)) },
                        headlineContent = { Text("助手气泡") },
                        supportingContent = { Text("关掉就是纯文字段落") },
                    )
                    if (ds.showAssistantBubble) {
                        switchItem(
                            checked = ds.splitAssistantBubbleByParagraph,
                            onCheckedChange = { update(ds.copy(splitAssistantBubbleByParagraph = it)) },
                            headlineContent = { Text("按段落拆气泡") },
                        )
                    }
                    formItem(
                        headlineContent = { Text("气泡质感") },
                        supportingContent = {
                            Text("四套质感真作用在聊天气泡上；他的消息要先开上面的助手气泡")
                        },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BubbleTexture.entries.forEach { texture ->
                                BubbleTextureOption(
                                    texture = texture,
                                    selected = BubbleTexture.fromId(ds.bubbleTexture) == texture,
                                    baseColor = if (ds.bubbleUserColorArgb != 0L)
                                        Color(ds.bubbleUserColorArgb.toInt())
                                    else MaterialTheme.colorScheme.primaryContainer,
                                ) { update(ds.copy(bubbleTexture = texture.id)) }
                            }
                        }
                    }
                    sliderItem("圆角", "${ds.bubbleCornerDp.roundToInt()}dp", ds.bubbleCornerDp, 0f..32f) {
                        update(ds.copy(bubbleCornerDp = it))
                    }
                    sliderItem("尖角", "${ds.bubbleTailCornerDp.roundToInt()}dp", ds.bubbleTailCornerDp, 0f..24f) {
                        update(ds.copy(bubbleTailCornerDp = it))
                    }
                    sliderItem("宽度", "${(ds.bubbleWidthRatio * 100).roundToInt()}%", ds.bubbleWidthRatio, 0.5f..1f) {
                        update(ds.copy(bubbleWidthRatio = it))
                    }
                    sliderItem("不透明度", "${(ds.bubbleOpacity * 100).roundToInt()}%", ds.bubbleOpacity, 0.1f..1f) {
                        update(ds.copy(bubbleOpacity = it))
                    }
                    sliderItem("阴影", "${ds.bubbleShadowDp.roundToInt()}dp", ds.bubbleShadowDp, 0f..12f) {
                        update(ds.copy(bubbleShadowDp = it))
                    }
                    sliderItem("发光", "${(ds.bubbleGlow * 100).roundToInt()}%", ds.bubbleGlow, 0f..1f) {
                        update(ds.copy(bubbleGlow = it))
                    }
                    switchItem(
                        checked = ds.bubbleGradient,
                        onCheckedChange = { update(ds.copy(bubbleGradient = it)) },
                        headlineContent = { Text("颜色渐变") },
                        supportingContent = { Text("气泡色由上往下变淡") },
                    )
                    formItem(headlineContent = { Text("我的气泡色") }) {
                        ColorCardRow(ds.bubbleUserColorArgb) { update(ds.copy(bubbleUserColorArgb = it)) }
                    }
                    formItem(headlineContent = { Text("他的气泡色") }) {
                        ColorCardRow(ds.bubbleAssistantColorArgb) { update(ds.copy(bubbleAssistantColorArgb = it)) }
                    }
                }
            }

            if (section == "avatar") item {
                CardGroup(title = { Text("头像") }) {
                    sliderItem("头像大小", "${ds.avatarSizeDp.roundToInt()}dp", ds.avatarSizeDp, 20f..48f) {
                        update(ds.copy(avatarSizeDp = it))
                    }
                    formItem(headlineContent = { Text("头像形状") }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("circle" to "圆形", "rounded" to "圆角", "square" to "方形").forEach { (id, label) ->
                                ChoiceCard(label, ds.avatarShape == id) { update(ds.copy(avatarShape = id)) }
                            }
                        }
                    }
                    // 他的/我的头像框分行：点行或「选择」开弹窗网格选框，「清除」直接去掉
                    listOf(false to "他的头像框", true to "我的头像框").forEach { (isMine, label) ->
                        val cfg = ds.avatarFrameConfig(isMine)
                        item(
                            onClick = {
                                frameSideMine = isMine
                                showFrameDialog = true
                            },
                            headlineContent = { Text(label) },
                            supportingContent = {
                                Text(
                                    if (cfg.style == "none") "还没戴框，点开选一个"
                                    else "正在用「${avatarFrameLabel(cfg.style)}」· 大小 ${(cfg.sizeRatio * 100).roundToInt()}%"
                                )
                            },
                            trailingContent = {
                                Row {
                                    TextButton(
                                        colors = materialTextButtonColors(),
                                        onClick = {
                                            frameSideMine = isMine
                                            showFrameDialog = true
                                        },
                                    ) { Text("选择") }
                                    if (cfg.style != "none") {
                                        TextButton(
                                            colors = materialTextButtonColors(),
                                            onClick = {
                                                updateFrame(isMine, cfg.copy(style = "none", image = ""))
                                            },
                                        ) { Text("清除") }
                                    }
                                }
                            },
                        )
                        if (cfg.style != "none") {
                            sliderItem(
                                "$label大小",
                                "${(cfg.sizeRatio * 100).roundToInt()}%",
                                cfg.sizeRatio,
                                0.5f..1.6f,
                            ) { updateFrame(isMine, cfg.copy(sizeRatio = it)) }
                        }
                    }
                    formItem(headlineContent = { Text("头像上方小字") }) {
                        OutlinedTextField(colors = materialOutlinedTextFieldColors(), 
                            value = ds.avatarTopText,
                            onValueChange = { update(ds.copy(avatarTopText = it)) },
                            placeholder = { Text("留空不显示") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (section == "font") item {
                CardGroup(title = { Text("字体与排版") }) {
                    formItem(
                        headlineContent = { Text("字体选择与排版") },
                        supportingContent = { Text("正文/界面字体、字体库、字号行距段距都在子页面里调") },
                    ) {
                        ChoiceCard("打开字体与排版", false) { navController.navigate(me.rerere.rikkahub.Screen.SettingFont) }
                    }
                }
            }

            if (section == "dialogue") item {
                CardGroup(title = { Text("对白样式") }) {
                    switchItem(
                        checked = ds.enableQuoteHighlight,
                        onCheckedChange = { update(ds.copy(enableQuoteHighlight = it)) },
                        headlineContent = { Text("对白上色") },
                        supportingContent = { Text("引号里的对白单独上色，只给他的消息；默认关，照 rikka-build 原版") },
                    )
                    if (ds.enableQuoteHighlight) {
                        formItem(headlineContent = { Text("对白颜色") }) {
                            ColorCardRow(ds.quoteColorArgb) { update(ds.copy(quoteColorArgb = it)) }
                        }
                        switchItem(
                            checked = ds.quoteBgEnabled,
                            onCheckedChange = { update(ds.copy(quoteBgEnabled = it)) },
                            headlineContent = { Text("对白底色") },
                        )
                        if (ds.quoteBgEnabled) {
                            formItem(headlineContent = { Text("底色颜色") }) {
                                ColorCardRow(ds.quoteBgColorArgb) { update(ds.copy(quoteBgColorArgb = it)) }
                            }
                            sliderItem("底色浓淡", "${(ds.quoteBgAlpha * 100).roundToInt()}%", ds.quoteBgAlpha, 0f..1f) {
                                update(ds.copy(quoteBgAlpha = it))
                            }
                            sliderItem("底色圆角", "${ds.quoteBgCornerDp.roundToInt()}dp", ds.quoteBgCornerDp, 0f..12f) {
                                update(ds.copy(quoteBgCornerDp = it))
                            }
                            sliderItem("底色行间空隙", "${ds.quoteBgGapDp.roundToInt()}dp", ds.quoteBgGapDp, 0f..8f) {
                                update(ds.copy(quoteBgGapDp = it))
                            }
                        }
                        switchItem(
                            checked = ds.quoteUnderlineSolid,
                            onCheckedChange = { update(ds.copy(quoteUnderlineSolid = it)) },
                            headlineContent = { Text("实线下划线") },
                            supportingContent = { Text("三条线互不影响，可以同时开，各自设颜色") },
                        )
                        if (ds.quoteUnderlineSolid) {
                            formItem(headlineContent = { Text("实线颜色") }) {
                                ColorCardRow(ds.quoteUnderlineSolidColorArgb) {
                                    update(ds.copy(quoteUnderlineSolidColorArgb = it))
                                }
                            }
                        }
                        switchItem(
                            checked = ds.quoteUnderlineDashed,
                            onCheckedChange = { update(ds.copy(quoteUnderlineDashed = it)) },
                            headlineContent = { Text("虚线下划线") },
                        )
                        if (ds.quoteUnderlineDashed) {
                            formItem(headlineContent = { Text("虚线颜色") }) {
                                ColorCardRow(ds.quoteUnderlineDashedColorArgb) {
                                    update(ds.copy(quoteUnderlineDashedColorArgb = it))
                                }
                            }
                        }
                        switchItem(
                            checked = ds.quoteUnderlineDotted,
                            onCheckedChange = { update(ds.copy(quoteUnderlineDotted = it)) },
                            headlineContent = { Text("点线下划线") },
                        )
                        if (ds.quoteUnderlineDotted) {
                            formItem(headlineContent = { Text("点线颜色") }) {
                                ColorCardRow(ds.quoteUnderlineDottedColorArgb) {
                                    update(ds.copy(quoteUnderlineDottedColorArgb = it))
                                }
                            }
                        }
                        if (ds.quoteUnderlineSolid || ds.quoteUnderlineDashed || ds.quoteUnderlineDotted) {
                            sliderItem("下划线距字", "${ds.quoteUnderlineOffsetDp.roundToInt()}dp", ds.quoteUnderlineOffsetDp, 0f..10f) {
                                update(ds.copy(quoteUnderlineOffsetDp = it))
                            }
                            sliderItem("虚线点线疏密", "${(ds.quoteDashDensity * 10).roundToInt() / 10f}", ds.quoteDashDensity, 0.2f..3f) {
                                update(ds.copy(quoteDashDensity = it))
                            }
                            sliderItem("下划线两端内收", "${ds.quoteUnderlineInsetDp.roundToInt()}dp", ds.quoteUnderlineInsetDp, 0f..8f) {
                                update(ds.copy(quoteUnderlineInsetDp = it))
                            }
                        }
                        switchItem(
                            checked = ds.quoteBarEnabled,
                            onCheckedChange = { update(ds.copy(quoteBarEnabled = it)) },
                            headlineContent = { Text("行首竖线") },
                            supportingContent = { Text("每段对白开引号左边一根短竖线") },
                        )
                        if (ds.quoteBarEnabled) {
                            formItem(headlineContent = { Text("竖线颜色") }) {
                                ColorCardRow(ds.quoteBarColorArgb) { update(ds.copy(quoteBarColorArgb = it)) }
                            }
                            sliderItem("竖线粗细", "${ds.quoteBarWidthDp}dp", ds.quoteBarWidthDp, 0.5f..8f) {
                                update(ds.copy(quoteBarWidthDp = it))
                            }
                            sliderItem("竖线高度", "${(ds.quoteBarHeightScale * 100).roundToInt()}%", ds.quoteBarHeightScale, 0.3f..1.2f) {
                                update(ds.copy(quoteBarHeightScale = it))
                            }
                            sliderItem("竖线左右位置", "${ds.quoteBarOffsetDp.roundToInt()}dp", ds.quoteBarOffsetDp, -8f..4f) {
                                update(ds.copy(quoteBarOffsetDp = it))
                            }
                        }
                        formItem(headlineContent = { Text("外层符号") }) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("none" to "无", "corner" to "「」", "double" to "『』").forEach { (id, label) ->
                                    ChoiceCard(label, ds.quoteOuterDecor == id) {
                                        update(ds.copy(quoteOuterDecor = id))
                                    }
                                }
                            }
                        }
                        if (ds.quoteOuterDecor != "none") {
                            sliderItem("符号与内容空隙", "${ds.quoteOuterSpace}", ds.quoteOuterSpace.toFloat(), 0f..3f) {
                                update(ds.copy(quoteOuterSpace = it.roundToInt().coerceIn(0, 3)))
                            }
                            sliderItem("符号大小", "${(ds.quoteOuterScale * 100).roundToInt()}%", ds.quoteOuterScale, 0.7f..1.5f) {
                                update(ds.copy(quoteOuterScale = it))
                            }
                            switchItem(
                                checked = ds.quoteOuterFollowColor,
                                onCheckedChange = { update(ds.copy(quoteOuterFollowColor = it)) },
                                headlineContent = { Text("符号跟随对白颜色") },
                            )
                            switchItem(
                                checked = ds.quoteOuterSystemFont,
                                onCheckedChange = { update(ds.copy(quoteOuterSystemFont = it)) },
                                headlineContent = { Text("符号用系统字体") },
                                supportingContent = { Text("正文字体缺「」字形时开这个") },
                            )
                        }
                    }
                }
            }

            if (section == "page") item {
                CardGroup(title = { Text("思考链") }) {
                    formItem(
                        headlineContent = { Text("预览") },
                        supportingContent = { Text("点一下预览能开合，聊天里就是这个样子") },
                    ) {
                        ThinkingPreview(ds)
                    }
                    formItem(
                        headlineContent = { Text("图标") },
                        supportingContent = { Text("心跳是小猫屋的，星星配小药丸最好看，竖线没有图标贴在左边") },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThinkingIconStyle.entries.chunked(3).forEach { rowEntries ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowEntries.forEach { (id, label) ->
                                        ThinkingIconOptionCard(
                                            styleId = id,
                                            label = label,
                                            selected = ThinkingIconStyle.normalize(ds.thinkingIconStyle) == id,
                                            modifier = Modifier.weight(1f),
                                        ) { update(ds.copy(thinkingIconStyle = id)) }
                                    }
                                }
                            }
                        }
                    }
                    formItem(
                        headlineContent = { Text("模式") },
                        supportingContent = {
                            Text("小药丸一颗胶囊点开看，卡片整组装进卡片，平铺没有容器直接在消息流里")
                        },
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThinkingDisplayMode.entries.forEach { (id, label) ->
                                ChoiceCard(label, ThinkingDisplayMode.normalize(ds.thinkingDisplayMode) == id) {
                                    update(
                                        ds.copy(
                                            thinkingDisplayMode = id,
                                            chainOfThoughtStyle = if (id == ThinkingDisplayMode.CARD) {
                                                ChainOfThoughtStyle.CARD
                                            } else {
                                                ChainOfThoughtStyle.TEXT
                                            },
                                        )
                                    )
                                }
                            }
                        }
                    }
                    switchItem(
                        checked = ds.thinkingTitleCard,
                        onCheckedChange = { update(ds.copy(thinkingTitleCard = it)) },
                        headlineContent = { Text("标题卡片") },
                        supportingContent = { Text("大标题外面套一层卡片，展开时跟着一起长") },
                    )
                    switchItem(
                        checked = ds.thinkingShowTimer,
                        onCheckedChange = { update(ds.copy(thinkingShowTimer = it)) },
                        headlineContent = { Text("计时") },
                        supportingContent = { Text("关掉标题只留他正在想 / 他想好了，不再算秒") },
                    )
                    switchItem(
                        checked = ds.showThinkingContent,
                        onCheckedChange = { update(ds.copy(showThinkingContent = it)) },
                        headlineContent = { Text("想的时候先露一点") },
                        supportingContent = { Text("卡片模式生成中自动预览他想的内容") },
                    )
                    switchItem(
                        checked = ds.autoCloseThinking,
                        onCheckedChange = { update(ds.copy(autoCloseThinking = it)) },
                        headlineContent = { Text("想完自动收起") },
                    )
                    formItem(
                        headlineContent = { Text("居中提示") },
                        supportingContent = { Text("聊天中间那行提示，胶囊有底，没有底就是一行干净小字") },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CenteredHintStyle.entries.forEach { (id, label) ->
                                    ChoiceCard(label, CenteredHintStyle.normalize(ds.centeredHintStyle) == id) {
                                        update(ds.copy(centeredHintStyle = id))
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CenteredHint(
                                    text = "前面的聊到这里，他都记着",
                                    styleId = ds.centeredHintStyle,
                                )
                            }
                        }
                    }
                }
            }

            if (section == "page") item {
                CardGroup(title = { Text("排布与显示") }) {
                    formItem(
                        headlineContent = { Text("排布") },
                        supportingContent = { Text("逐句一句话一个气泡，段落整段一个，短信带小尾巴") },
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("sentence" to "逐句", "paragraph" to "段落", "sms" to "短信").forEach { (id, label) ->
                                ChoiceCard(label, ds.messageLayout == id) {
                                    update(
                                        when (id) {
                                            "sentence" -> ds.copy(messageLayout = id, scriptMode = false, showAssistantBubble = true, splitAssistantBubbleByParagraph = true)
                                            "sms" -> ds.copy(messageLayout = id, scriptMode = false, showAssistantBubble = true, splitAssistantBubbleByParagraph = true, bubbleTailCornerDp = 2f, avatarPosition = "last")
                                            else -> ds.copy(messageLayout = id, scriptMode = false, showAssistantBubble = true, splitAssistantBubbleByParagraph = false)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    formItem(headlineContent = { Text("头像位置") }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("first" to "首句旁", "every" to "每句旁", "last" to "尾句旁", "top" to "头像在上").forEach { (id, label) ->
                                ChoiceCard(label, ds.avatarPosition == id) {
                                    update(ds.copy(avatarPosition = id, avatarOnlyFirst = id == "first"))
                                }
                            }
                        }
                    }
                    switchItem(
                        checked = ds.showUserAvatar,
                        onCheckedChange = { update(ds.copy(showUserAvatar = it)) },
                        headlineContent = { Text("显示我的头像") },
                    )
                    switchItem(
                        checked = ds.showModelIcon,
                        onCheckedChange = { update(ds.copy(showModelIcon = it)) },
                        headlineContent = { Text("显示他的头像") },
                    )
                    formItem(headlineContent = { Text("他的名字") }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("group" to "组首", "below" to "头像下方", "hidden" to "不显示").forEach { (id, label) ->
                                ChoiceCard(label, ds.hisNamePosition == id) {
                                    update(
                                        ds.copy(
                                            hisNamePosition = id,
                                            showModelName = id == "group",
                                            avatarShowNameBelow = id == "below",
                                        )
                                    )
                                }
                            }
                        }
                    }
                    formItem(headlineContent = { Text("消息时间") }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("below" to "下方", "inside" to "气泡内侧", "side" to "侧边", "center" to "居中", "hidden" to "不显示").forEach { (id, label) ->
                                ChoiceCard(label, ds.timestampPosition == id) {
                                    update(ds.copy(timestampPosition = id, showDateTimeInMessage = id != "hidden"))
                                }
                            }
                        }
                    }
                    formItem(
                        headlineContent = { Text("Token 显示") },
                        supportingContent = { Text("光数字就是一个数，不带模型名和单位") },
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("plain" to "光数字", "full" to "全统计", "hidden" to "不显示").forEach { (id, label) ->
                                ChoiceCard(label, ds.tokenStyle == id) {
                                    update(ds.copy(tokenStyle = id, showTokenUsage = id != "hidden"))
                                }
                            }
                        }
                    }
                    sliderItem("我的气泡圆角", if (ds.bubbleCornerUserDp == 0f) "跟共享" else "${ds.bubbleCornerUserDp.roundToInt()}dp", ds.bubbleCornerUserDp, 0f..32f) {
                        update(ds.copy(bubbleCornerUserDp = it))
                    }
                    sliderItem("他的气泡圆角", if (ds.bubbleCornerHisDp == 0f) "跟共享" else "${ds.bubbleCornerHisDp.roundToInt()}dp", ds.bubbleCornerHisDp, 0f..32f) {
                        update(ds.copy(bubbleCornerHisDp = it))
                    }
                    sliderItem("消息间距", "${ds.messageSpacingDp.roundToInt()}dp", ds.messageSpacingDp, 2f..32f) {
                        update(ds.copy(messageSpacingDp = it))
                    }
                    formItem(headlineContent = { Text("收口位置") }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("top" to "在上", "bottom" to "在下").forEach { (id, label) ->
                                ChoiceCard(label, ds.bubbleTailPosition == id) {
                                    update(ds.copy(bubbleTailPosition = id))
                                }
                            }
                        }
                    }
                }
            }

            if (section == "page") item {
                CardGroup(title = { Text("顶栏与底栏") }) {
                    formItem(
                        headlineContent = { Text("顶栏显示谁") },
                        supportingContent = { Text("两种：只显示他的头像，或双人头像；右边只有一个按钮") },
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChoiceCard("显示他的头像", ds.topBarMode == "his") { update(ds.copy(topBarMode = "his")) }
                            ChoiceCard("显示双人头像", ds.topBarMode == "double") { update(ds.copy(topBarMode = "double")) }
                        }
                    }
                    if (ds.topBarMode == "his") {
                        formItem(headlineContent = { Text("他的头像位置") }) {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("show" to "显示", "hidden" to "隐藏", "left" to "靠左", "center" to "居中").forEach { (id, label) ->
                                    ChoiceCard(label, ds.topBarHisPosition == id) { update(ds.copy(topBarHisPosition = id)) }
                                }
                            }
                            Text("靠左是头像在左备注在右，居中是头像在上备注在下",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        formItem(headlineContent = { Text("他的备注") }) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ChoiceCard("他的名字", ds.topBarHisRemarkMode == "name") { update(ds.copy(topBarHisRemarkMode = "name")) }
                                ChoiceCard("自定义", ds.topBarHisRemarkMode == "custom") { update(ds.copy(topBarHisRemarkMode = "custom")) }
                                if (ds.topBarHimRemark.isNotBlank())
                                    ChoiceCard("他改的：${ds.topBarHimRemark}", ds.topBarHisRemarkMode == "him") {
                                        update(ds.copy(topBarHisRemarkMode = "him"))
                                    }
                            }
                            if (ds.topBarHisRemarkMode == "custom") OutlinedTextField(
                                colors = materialOutlinedTextFieldColors(),
                                value = ds.topBarHisRemarkCustom,
                                onValueChange = { update(ds.copy(topBarHisRemarkCustom = it.take(24))) },
                                placeholder = { Text("写一句备注") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        switchItem(
                            checked = ds.topBarHimCanEditRemark,
                            onCheckedChange = { update(ds.copy(topBarHimCanEditRemark = it)) },
                            headlineContent = { Text("让他自己改备注") },
                            supportingContent = { Text("开了他能在聊天里自己换顶栏备注，关了就不给他这个本事") },
                        )
                    } else {
                        formItem(headlineContent = { Text("双人头像样子") }) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ChoiceCard("贴贴", ds.topBarDoubleStyle == "tietie") { update(ds.copy(topBarDoubleStyle = "tietie")) }
                                ChoiceCard("心跳", ds.topBarDoubleStyle == "xintiao") { update(ds.copy(topBarDoubleStyle = "xintiao")) }
                            }
                            Text("贴贴是两个头像叠一起，心跳是分开、中间一条心跳线",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        formItem(headlineContent = { Text("双人备注") }) {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("names" to "名字", "tietie" to "贴贴", "date" to "约会", "custom" to "自定义", "hidden" to "隐藏")
                                    .forEach { (id, label) ->
                                        ChoiceCard(label, ds.topBarDoubleRemarkMode == id) {
                                            update(ds.copy(topBarDoubleRemarkMode = id))
                                        }
                                    }
                            }
                            if (ds.topBarDoubleRemarkMode == "custom") OutlinedTextField(
                                colors = materialOutlinedTextFieldColors(),
                                value = ds.topBarDoubleRemarkCustom,
                                onValueChange = { update(ds.copy(topBarDoubleRemarkCustom = it.take(24))) },
                                placeholder = { Text("写一句备注") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (ds.topBarMode == "double") {
                        switchItem(
                            checked = ds.topBarCard,
                            onCheckedChange = { update(ds.copy(topBarCard = it)) },
                            headlineContent = { Text("双人头像胶囊") },
                            supportingContent = { Text("显示是悬浮胶囊套住双人头像，隐藏就没有底、走底部模糊；他的头像那边不套胶囊") },
                        )
                    }
                    formItem(
                        headlineContent = { Text("顶栏样子") },
                        supportingContent = { Text("双人头像胶囊的形状：胶囊 / 圆角卡 / 无底，材质在主题页切") },
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("capsule" to "胶囊", "rounded" to "圆角卡", "plain" to "无底").forEach { (id, label) ->
                                ChoiceCard(label, ds.topBarStyle == id) { update(ds.copy(topBarStyle = id)) }
                            }
                        }
                    }
                    sliderItem("顶栏不透明度", "${(ds.topBarOpacity * 100).roundToInt()}%", ds.topBarOpacity, 0.2f..1f) {
                        update(ds.copy(topBarOpacity = it))
                    }
                    formItem(
                        headlineContent = { Text("顶部右边按钮图标") },
                        supportingContent = { Text("右边只有一个按钮，点开是新对话那些") },
                    ) {
                        IconChoiceRow(ds.topBarRightIcon) { update(ds.copy(topBarRightIcon = it)) }
                    }
                    formItem(headlineContent = { Text("输入框加号图标") }) {
                        IconChoiceRow(ds.inputPlusIcon) { update(ds.copy(inputPlusIcon = it)) }
                    }
                    formItem(headlineContent = { Text("输入框表情包图标") }) {
                        IconChoiceRow(ds.inputStickerIcon) { update(ds.copy(inputStickerIcon = it)) }
                    }
                    formItem(headlineContent = { Text("发送键图标") }) {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChatChromeIcon.sendOptions.forEach { (id, label) ->
                                IconChoiceCard(id, label, ds.sendIconStyle == id) { update(ds.copy(sendIconStyle = id)) }
                            }
                        }
                    }
                    formItem(
                        headlineContent = { Text("输入框样子") },
                        supportingContent = { Text("官方是大液态玻璃，圆角把发送键分出去一个圆圈，长条拉长拉满") },
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("official" to "官方", "rounded" to "圆角", "long" to "长条").forEach { (id, label) ->
                                ChoiceCard(label, ds.inputStyle == id) { update(ds.copy(inputStyle = id)) }
                            }
                        }
                    }
                    sliderItem("输入框圆角", "${ds.inputCornerDp.roundToInt()}dp", ds.inputCornerDp, 0f..40f) {
                        update(ds.copy(inputCornerDp = it))
                    }
                    sliderItem("输入框不透明度", "${(ds.inputOpacity * 100).roundToInt()}%", ds.inputOpacity, 0.2f..1f) {
                        update(ds.copy(inputOpacity = it))
                    }
                }
            }

            if (section == "page") item {
                CardGroup(title = { Text("漂浮特效") }) {
                    formItem(
                        headlineContent = { Text("漂浮物") },
                        supportingContent = { Text("fanfan 那种漂浮物，可以叠加选几个；全关就是不飘") },
                    ) {
                        val selected = FloatingEffect.parse(ds.floatingEffects)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FloatingEffect.options.forEach { (id, label) ->
                                ChoiceCard(label + if (id in selected) " · 已选" else "", id in selected) {
                                    val next = if (id in selected) selected - id else selected + id
                                    update(ds.copy(floatingEffects = next.joinToString(",")))
                                }
                            }
                        }
                    }
                    sliderItem("漂浮密度", "${ds.floatingDensity}", ds.floatingDensity.toFloat(), 1f..5f) {
                        update(ds.copy(floatingDensity = it.roundToInt().coerceIn(1, 5)))
                    }
                    sliderItem("漂浮速度", "${ds.floatingSpeed}", ds.floatingSpeed.toFloat(), 1f..5f) {
                        update(ds.copy(floatingSpeed = it.roundToInt().coerceIn(1, 5)))
                    }
                }
            }

            if (section == "background") item {
                CardGroup(title = { Text("聊天背景") }) {
                    formItem(
                        headlineContent = { Text("我的背景图") },
                        supportingContent = { Text("上传的背景图都存在这里，点一张就换上；可以多存几张") },
                    ) {
                        if (ds.chatBackgrounds.isEmpty()) {
                            Text(
                                "还没存背景图，上传几张进来就能随时切换。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Row(
                                Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ds.chatBackgrounds.forEach { bg ->
                                    val selected = ds.chatBackgroundSelectedId == bg.id
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        AsyncImage(
                                            model = bg.uri,
                                            contentDescription = bg.name,
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                            modifier = Modifier.size(width = 72.dp, height = 104.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .then(
                                                    if (selected) Modifier.border(
                                                        2.dp, MaterialTheme.colorScheme.primary,
                                                        RoundedCornerShape(14.dp),
                                                    ) else Modifier
                                                )
                                                .clickable { update(ds.copy(chatBackgroundSelectedId = bg.id)) },
                                        )
                                        Text(
                                            bg.name.ifBlank { "背景图" } + if (selected) " · 在用" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChoiceCard("上传背景图", false) { backgroundPicker.launch("image/*") }
                            if (ds.chatBackgroundSelectedId.isNotBlank()) {
                                ChoiceCard("不用背景图", false) {
                                    update(ds.copy(chatBackgroundSelectedId = ""))
                                }
                                ChoiceCard("删除在用这张", false) {
                                    update(ds.copy(
                                        chatBackgrounds = ds.chatBackgrounds.filter {
                                            it.id != ds.chatBackgroundSelectedId
                                        },
                                        chatBackgroundSelectedId = "",
                                    ))
                                }
                            }
                        }
                    }
                    sliderItem("背景模糊", "${ds.chatBackgroundBlurDp.roundToInt()}dp", ds.chatBackgroundBlurDp, 0f..40f) {
                        update(ds.copy(chatBackgroundBlurDp = it))
                    }
                    sliderItem("背景压暗", "${(ds.chatBackgroundDim * 100).roundToInt()}%", ds.chatBackgroundDim, 0f..0.9f) {
                        update(ds.copy(chatBackgroundDim = it))
                    }
                }
            }

            if (section == "beauty") item {
                CardGroup(title = { Text("CSS 美化") }) {
                    formItem(
                        headlineContent = { Text("CSS 变量") },
                        supportingContent = {
                            Text("原生只认变量：--bubble-radius / --bubble-user / --bubble-his / --avatar-frame / --topbar-style / --input-radius / --background-blur 等；壁纸写 --background-image: url(...) 才换，没写不换")
                        },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                colors = materialOutlinedTextFieldColors(),
                                value = cssText,
                                onValueChange = { cssText = it },
                                placeholder = { Text(":root { --bubble-radius: 18px; }") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 4,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    update(applyCustomCss(ds, cssText))
                                    toaster.show("CSS 已应用")
                                }) { Text("应用 CSS") }
                                TextButton(onClick = {
                                    cssText = exportCustomCss(ds)
                                }) { Text("导出当前为 CSS") }
                                TextButton(onClick = {
                                    scope.launch {
                                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("css", exportCustomCss(ds))))
                                    }
                                    toaster.show("CSS 已复制")
                                }) { Text("复制") }
                            }
                        }
                    }
                }
            }

            if (section == "beauty") item {
                CardGroup(title = { Text("美化主题仓库") }) {
                    formItem(
                        headlineContent = { Text("一换一整套") },
                        supportingContent = { Text("只存外观一换一整套：头像昵称字体库不换，背景图 CSS 写了才换没写不换") },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                colors = materialOutlinedTextFieldColors(),
                                value = packName,
                                onValueChange = { packName = it },
                                placeholder = { Text("给这套起个名字") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(onClick = {
                                val pack = ChatAppearancePack(
                                    name = packName.ifBlank { "我的美化包" },
                                    displaySetting = ds.appearancePackCopy(),
                                    themeId = settings.themeId,
                                    customThemes = settings.customThemes,
                                    cardTexture = settings.cardTexture,
                                    cardMaterial = settings.cardMaterial,
                                    customThemeColorArgb = settings.customThemeColorArgb,
                                )
                                vm.updateSettings { it.copy(chatAppearancePacks = it.chatAppearancePacks + pack) }
                                packName = ""
                                toaster.show("美化包存好了")
                            }) { Text("存为美化包") }
                            settings.chatAppearancePacks.forEach { pack ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(pack.name, style = MaterialTheme.typography.bodyMedium)
                                    Row {
                                        TextButton(onClick = {
                                            vm.updateSettings {
                                                it.copy(
                                                    displaySetting = it.displaySetting.mergedWithAppearancePack(pack.displaySetting),
                                                    themeId = pack.themeId.ifBlank { it.themeId },
                                                    customThemes = pack.customThemes.ifEmpty { it.customThemes },
                                                    cardTexture = pack.cardTexture,
                                                    cardMaterial = pack.cardMaterial,
                                                    customThemeColorArgb = pack.customThemeColorArgb,
                                                )
                                            }
                                            toaster.show("换上了")
                                        }) { Text("换上") }
                                        TextButton(onClick = {
                                            scope.launch {
                                                clipboard.setClipEntry(
                                                    ClipEntry(ClipData.newPlainText("pack", packJson.encodeToString(pack)))
                                                )
                                            }
                                            toaster.show("美化包已复制")
                                        }) { Text("导出") }
                                        TextButton(onClick = {
                                            vm.updateSettings {
                                                it.copy(chatAppearancePacks = it.chatAppearancePacks.filter { p -> p.id != pack.id })
                                            }
                                        }) { Text("删除") }
                                    }
                                }
                            }
                            OutlinedTextField(
                                colors = materialOutlinedTextFieldColors(),
                                value = importText,
                                onValueChange = { importText = it },
                                placeholder = { Text("粘贴美化包 JSON 导入") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3,
                            )
                            Button(onClick = {
                                runCatching { packJson.decodeFromString<ChatAppearancePack>(importText) }
                                    .onSuccess { pack ->
                                        vm.updateSettings { it.copy(chatAppearancePacks = it.chatAppearancePacks + pack.copy(displaySetting = pack.displaySetting.appearancePackCopy())) }
                                        importText = ""
                                        toaster.show("导入好了，点换上生效")
                                    }
                                    .onFailure { toaster.show("导入失败：不是美化包 JSON") }
                            }) { Text("导入美化包") }
                        }
                    }
                }
            }
        }
    }
}

/** 图标选项卡：一张卡一个图标，选中描边加深，点哪张换哪张。 */
@Composable
private fun ThinkingIconOptionCard(
    styleId: String,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .shadow(if (selected) 6.dp else 2.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surfaceContainerLow
            )
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        if (styleId == ThinkingIconStyle.STAR) {
            // 星星卡直接长成小药丸的样子，选之前就知道配药丸什么效果
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(percent = 50))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                ThinkingChainIcon(
                    styleId = styleId,
                    loading = false,
                    expanded = false,
                    tint = MaterialTheme.colorScheme.secondary,
                    size = 14.dp,
                )
                Text("他正在想", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            ThinkingChainIcon(
                styleId = styleId,
                loading = styleId == ThinkingIconStyle.HEARTBEAT,
                expanded = false,
                tint = MaterialTheme.colorScheme.secondary,
                size = 20.dp,
            )
        }
        Text(
            label + if (selected) " · 已选" else "",
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 他想的时候预览：和真聊天共用 ThinkingPillHeader / ThinkingChainIcon，
 * 图标、模式、标题卡片、计时改哪个这里当场变哪个，点标题能开合。
 */
@Composable
private fun ThinkingPreview(ds: DisplaySetting) {
    var expanded by remember { mutableStateOf(false) }
    val mode = ThinkingDisplayMode.normalize(ds.thinkingDisplayMode)
    val title = if (expanded) "他想好了" else "他正在想"
    val seconds = if (ds.thinkingShowTimer) "3.2s" else null
    val body: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when (mode) {
                ThinkingDisplayMode.PILL -> ThinkingPillHeader(
                    iconStyleId = ds.thinkingIconStyle,
                    title = title,
                    secondsText = seconds,
                    loading = !expanded,
                    expanded = expanded,
                    onClick = { expanded = !expanded },
                )
                else -> Row(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable { expanded = !expanded }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThinkingChainIcon(
                        styleId = ds.thinkingIconStyle,
                        loading = !expanded,
                        expanded = expanded,
                        tint = MaterialTheme.colorScheme.secondary,
                        size = 16.dp,
                    )
                    Text(
                        title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    if (seconds != null) {
                        Text(
                            seconds,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (expanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        "宝宝刚才说想看这个样子，我先把图标和模式对齐，再递给她看。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(14.dp),
    ) {
        if (ds.thinkingTitleCard || mode == ThinkingDisplayMode.CARD) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(3.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                body()
            }
        } else {
            body()
        }
    }
}

/** 气泡质感选项：左边一颗真质感小气泡（跟聊天里同一套画法），右边名字+一句说明。 */
@Composable
private fun BubbleTextureOption(
    texture: BubbleTexture,
    selected: Boolean,
    baseColor: Color,
    onClick: () -> Unit,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val spec = bubbleTextureSpec(texture, baseColor, dark)
    val shape = RoundedCornerShape(topStart = 14.dp, topEnd = 5.dp, bottomEnd = 14.dp, bottomStart = 14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceContainerLow
            )
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 64.dp, height = 36.dp)
                .shadow(3.dp, shape, spotColor = spec?.shadowColor ?: Color.Black.copy(alpha = 0.2f))
                .clip(shape)
                .then(
                    if (spec != null) Modifier.background(spec.brush).bubbleTextureDecor(spec)
                    else Modifier.background(baseColor)
                )
                .border(
                    spec?.borderWidth ?: 1.dp,
                    spec?.borderColor ?: MaterialTheme.colorScheme.outlineVariant,
                    shape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "宝宝",
                style = MaterialTheme.typography.labelMedium,
                color = spec?.contentColor ?: MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(texture.label, style = MaterialTheme.typography.bodyMedium)
            Text(
                texture.desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (selected) {
            Text("已选", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun BubblePreview(ds: DisplaySetting) {
    val fontFamily = rememberChatFontFamily(ds)
    val userColor = (if (ds.bubbleUserColorArgb != 0L) Color(ds.bubbleUserColorArgb.toInt())
        else MaterialTheme.colorScheme.primaryContainer).copy(alpha = ds.bubbleOpacity)
    val assistantColor = (if (ds.bubbleAssistantColorArgb != 0L) Color(ds.bubbleAssistantColorArgb.toInt())
        else MaterialTheme.colorScheme.surfaceContainerHigh).copy(alpha = ds.bubbleOpacity)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(ds.paragraphSpacingDp.dp),
    ) {
        DialogueText(
            text = "他垂下眼，声音放得很轻。“宝宝，过来。”",
            ds = ds,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = fontFamily,
                fontSize = MaterialTheme.typography.bodyLarge.fontSize * ds.fontSizeRatio,
                lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * ds.fontSizeRatio * ds.lineHeightRatio,
                letterSpacing = ds.letterSpacingEm.em,
            ),
        )
        if (ds.scriptMode) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("他", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLargeEmphasized)
                Text(
                    "“宝宝，过来。”",
                    fontFamily = fontFamily,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize * ds.fontSizeRatio,
                    lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * ds.fontSizeRatio * ds.lineHeightRatio,
                    color = if (ds.scriptQuoteHighlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("你", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLargeEmphasized)
                Text(
                    "摸摸头",
                    fontFamily = fontFamily,
                    fontStyle = if (ds.scriptActionItalic) FontStyle.Italic else FontStyle.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize * ds.fontSizeRatio * 0.88f,
                )
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FramedChatAvatar(isMine = false) {
                    Box(
                        modifier = Modifier.size(ds.avatarSizeDp.dp)
                            .clip(if (ds.avatarShape == "square") RoundedCornerShape(0.dp) else if (ds.avatarShape == "rounded") RoundedCornerShape(10.dp) else CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) { Text("他", style = MaterialTheme.typography.labelSmall) }
                }
                if (ds.hisNamePosition == "group") {
                    Text("哥哥", style = MaterialTheme.typography.labelLarge)
                }
                if (ds.timestampPosition != "hidden") {
                    Text("21:39", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (ds.tokenStyle == "plain") {
                    Text("1,586", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (ds.tokenStyle == "full") {
                    Text("上下文 1,586 · 缓存 512", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            PreviewBubble("宝宝，过来。", assistantColor, ds, fontFamily, alignEnd = false)
            PreviewBubble("好呀哥哥", userColor, ds, fontFamily, alignEnd = true)
        }
    }
}

@Composable
private fun PreviewBubble(text: String, color: Color, ds: DisplaySetting, fontFamily: FontFamily, alignEnd: Boolean) {
    val shape = RoundedCornerShape(
        topStart = if (alignEnd) ds.bubbleCornerDp.dp else ds.bubbleTailCornerDp.dp,
        topEnd = if (alignEnd) ds.bubbleTailCornerDp.dp else ds.bubbleCornerDp.dp,
        bottomEnd = ds.bubbleCornerDp.dp,
        bottomStart = ds.bubbleCornerDp.dp,
    )
    // 预览跟聊天里同一套质感画法，选哪套这里立刻变哪套
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val textureSpec = bubbleTextureSpec(BubbleTexture.fromId(ds.bubbleTexture), color, dark)
    Box(Modifier.fillMaxWidth(), contentAlignment = if (alignEnd) Alignment.CenterEnd else Alignment.CenterStart) {
        Box(
            modifier = Modifier
                .fillMaxWidth(ds.bubbleWidthRatio)
                .shadow(
                    elevation = (ds.bubbleShadowDp + ds.bubbleGlow * 10f).dp,
                    shape = shape,
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = ds.bubbleGlow * 0.6f),
                    spotColor = textureSpec?.shadowColor
                        ?: MaterialTheme.colorScheme.primary.copy(alpha = ds.bubbleGlow * 0.6f),
                )
                .clip(shape)
                .then(
                    when {
                        textureSpec != null -> Modifier.background(textureSpec.brush)
                            .bubbleTextureDecor(textureSpec)
                        ds.bubbleGradient -> Modifier.background(
                            Brush.verticalGradient(listOf(color, color.copy(alpha = color.alpha * 0.72f)))
                        )
                        else -> Modifier.background(color)
                    }
                )
                .then(
                    if (textureSpec != null) Modifier.border(
                        textureSpec.borderWidth, textureSpec.borderColor, shape,
                    ) else Modifier
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text,
                color = textureSpec?.contentColor ?: Color.Unspecified,
                fontFamily = fontFamily,
                fontSize = MaterialTheme.typography.bodyLarge.fontSize * ds.fontSizeRatio,
                lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * ds.fontSizeRatio * ds.lineHeightRatio,
            )
        }
    }
}

@Composable
internal fun me.rerere.rikkahub.ui.components.ui.CardGroupScope.sliderItem(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    formItem(
        headlineContent = { Text(label) },
        trailingContent = { CardGroupValue(valueText) },
    ) {
        Slider(colors = materialSliderColors(), value = value, onValueChange = onChange, valueRange = range, modifier = Modifier.fillMaxWidth())
    }
}

/**
 * 头像框弹窗（照宝宝参考图结合家里）：上面我的/他的切换，
 * 中间网格选框（无/单环/双环/珍珠/虚线/选图），下面大小、左右、上下、粗细滑杆和复位。
 * 正在调哪边、调成什么样，预览里立刻看得见，聊天里同一套画法。
 */
@Composable
private fun AvatarFrameDialog(
    ds: DisplaySetting,
    isMine: Boolean,
    onSideChange: (Boolean) -> Unit,
    onUpdate: (AvatarFrameConfig) -> Unit,
    onPickImage: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cfg = ds.avatarFrameConfig(isMine)
    val styles = listOf(
        "none" to "无",
        "ring" to "单环",
        "double" to "双环",
        "pearl" to "珍珠",
        "dashed" to "虚线",
        "image" to "选图",
    )
    AlertDialog(
        containerColor = materialContainer(),
        shape = materialDialogShape(),
        onDismissRequest = onDismiss,
        title = { Text("头像框") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 我的 / 他的
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceCard("他的", !isMine) { onSideChange(false) }
                    ChoiceCard("我的", isMine) { onSideChange(true) }
                }
                // 正在调的预览
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FramedChatAvatar(
                            isMine = isMine,
                            cfgOverride = cfg,
                            avatarDpOverride = 56f,
                        ) {
                            Box(
                                modifier = Modifier.size(56.dp)
                                    .clip(
                                        when (ds.avatarShape) {
                                            "square" -> RoundedCornerShape(0.dp)
                                            "rounded" -> RoundedCornerShape(14.dp)
                                            else -> CircleShape
                                        }
                                    )
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(if (isMine) "宝宝" else "他", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Text(
                            "正在调${if (isMine) "我的" else "他的"}头像框",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                // 网格选框
                styles.chunked(3).forEach { rowStyles ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowStyles.forEach { (id, label) ->
                            val selected = cfg.style == id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .shadow(if (selected) 6.dp else 2.dp, RoundedCornerShape(10.dp))
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                    .border(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(10.dp),
                                    )
                                    .clickable {
                                        if (id == "image" && cfg.image.isBlank()) onPickImage()
                                        else onUpdate(cfg.copy(style = id))
                                    }
                                    .padding(vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FramedChatAvatar(
                                    isMine = isMine,
                                    cfgOverride = cfg.copy(
                                        style = id,
                                        sizeRatio = 1.15f,
                                        offsetXDp = 0f,
                                        offsetYDp = 0f,
                                    ),
                                    avatarDpOverride = 36f,
                                ) {
                                    Box(
                                        modifier = Modifier.size(36.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(if (isMine) "宝" else "他", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Text(label, style = MaterialTheme.typography.labelMedium)
                                if (selected) {
                                    Text(
                                        "已选",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
                if (cfg.style == "image") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceCard("换一张图", false) { onPickImage() }
                        ChoiceCard("去掉这张图", false) {
                            onUpdate(cfg.copy(style = "none", image = ""))
                        }
                    }
                    Text(
                        "选透明底的框图最好看，框会整张叠在头像上，不裁切。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (cfg.style != "none") {
                    FrameSlider("头像框大小", "${(cfg.sizeRatio * 100).roundToInt()}%", cfg.sizeRatio, 0.5f..1.6f) {
                        onUpdate(cfg.copy(sizeRatio = it))
                    }
                    FrameSlider("左右位置", "${cfg.offsetXDp.roundToInt()}dp", cfg.offsetXDp, -24f..24f) {
                        onUpdate(cfg.copy(offsetXDp = it))
                    }
                    FrameSlider("上下位置", "${cfg.offsetYDp.roundToInt()}dp", cfg.offsetYDp, -24f..24f) {
                        onUpdate(cfg.copy(offsetYDp = it))
                    }
                    if (cfg.style != "image") {
                        FrameSlider("粗细", "${cfg.widthDp.roundToInt()}dp", cfg.widthDp, 1f..5f) {
                            onUpdate(cfg.copy(widthDp = it))
                        }
                        Text("颜色", style = MaterialTheme.typography.bodyMedium)
                        ColorCardRow(cfg.colorArgb) { onUpdate(cfg.copy(colorArgb = it)) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceCard("复位", false) {
                            onUpdate(
                                cfg.copy(
                                    sizeRatio = 1f,
                                    offsetXDp = 0f,
                                    offsetYDp = 0f,
                                    widthDp = 2f,
                                    colorArgb = 0L,
                                )
                            )
                        }
                        ChoiceCard("清除头像框", false) {
                            onUpdate(cfg.copy(style = "none", image = ""))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(colors = materialTextButtonColors(), onClick = onDismiss) { Text("好了") }
        },
    )
}

@Composable
private fun FrameSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                valueText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            colors = materialSliderColors(),
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 小色块卡片（邮票形），不要小圆点；0=跟主题。 */
@Composable
private fun ColorCardRow(selectedArgb: Long, onSelect: (Long) -> Unit) {
    val presets = listOf(
        0L to "跟主题",
        0xFFF6C6D8L to "粉",
        0xFFA8C8ECL to "蓝",
        0xFFB7DFC0L to "绿",
        0xFFE8DCC8L to "米",
        0xFFD9C6E8L to "紫",
        0xFFF5F5F5L to "白",
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState()),
    ) {
        presets.forEach { (argb, label) ->
            val selected = selectedArgb == argb
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .size(width = 44.dp, height = 52.dp)
                    .shadow(if (selected) 6.dp else 2.dp, RoundedCornerShape(6.dp))
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (argb == 0L) MaterialTheme.colorScheme.surfaceContainerHigh else Color(argb.toInt()))
                    .border(
                        if (selected) 2.dp else 1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(6.dp),
                    )
                    .clickable { onSelect(argb) }
                    .padding(4.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable

@Composable
private fun IconChoiceRow(selected: String, onPick: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChatChromeIcon.options.forEach { (id, label) ->
            IconChoiceCard(id, label, selected == id) { onPick(id) }
        }
    }
}

@Composable
private fun IconChoiceCard(id: String, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .shadow(if (selected) 6.dp else 2.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surfaceContainerLow
            )
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        ChatChromeIconView(id, size = 20.dp)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

internal fun ChoiceCard(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .shadow(if (selected) 6.dp else 2.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerLow
            )
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
