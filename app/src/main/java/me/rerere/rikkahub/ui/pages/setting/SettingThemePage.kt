package me.rerere.rikkahub.ui.pages.setting

import me.rerere.rikkahub.ui.theme.skinShadow
import me.rerere.rikkahub.ui.theme.materialButtonColors
import me.rerere.rikkahub.ui.theme.materialContainer
import me.rerere.rikkahub.ui.theme.materialDialogShape
import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors
import me.rerere.rikkahub.ui.theme.materialSheetShape
import me.rerere.rikkahub.ui.theme.materialSliderColors
import me.rerere.rikkahub.ui.theme.materialTextButtonColors
import me.rerere.rikkahub.ui.theme.materialTonalButtonColors

import android.content.ClipData
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.ui.toast.ToastType
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Delete01
import me.rerere.hugeicons.stroke.FileImport
import me.rerere.hugeicons.stroke.PencilEdit01
import me.rerere.hugeicons.stroke.PlusSign
import me.rerere.hugeicons.stroke.Share03
import me.rerere.hugeicons.stroke.Tick01
import me.rerere.rikkahub.R
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.ItemAction
import me.rerere.rikkahub.ui.components.ui.ItemActionMenu
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.theme.CustomColors
import me.rerere.rikkahub.ui.theme.CustomTheme
import me.rerere.rikkahub.ui.theme.CardMaterial
import me.rerere.rikkahub.ui.theme.CardTexture
import me.rerere.rikkahub.ui.theme.LocalDarkMode
import me.rerere.rikkahub.ui.theme.ThemeColorSwatches
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.cardStyleSpec
import me.rerere.rikkahub.ui.theme.cardSurface
import me.rerere.rikkahub.utils.plus
import me.rerere.ui.components.RikkaConfirmDialog
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt
import kotlin.uuid.Uuid

private val themeJson = Json {
    ignoreUnknownKeys = true
    prettyPrint = true
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingThemePage(vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val clipboardManager = LocalClipboard.current
    val toaster = LocalToaster.current
    val scope = rememberCoroutineScope()
    val exportSuccessMsg = stringResource(R.string.setting_theme_page_export_success)
    val importSuccessMsg = stringResource(R.string.setting_theme_page_import_success)

    var showEditSheet by remember { mutableStateOf(false) }
    var editingTheme by remember { mutableStateOf<CustomTheme?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var deletingTheme by remember { mutableStateOf<CustomTheme?>(null) }
    var showAccentPicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            // 桌面美化主题页（宝宝定：主题色/质感/材质在桌面美化里，系统设置不放）
            TopAppBar(
                title = { Text("主题色 · 自订主题") },
                navigationIcon = { BackButton() },
                colors = CustomColors.topBarColors
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = CustomColors.topBarColors.containerColor
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding + PaddingValues(horizontal = 8.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {

            item("presetThemes") {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    Text(
                        text = "主题色",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 8.dp)
                    )
                    // 邮票形色卡：小色块卡片带名字，选中阴影描边，不要小圆点
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeColorSwatches.forEach { swatch ->
                            StampColorCard(
                                label = swatch.label,
                                color = swatch.color,
                                selected = settings.themeId == swatch.themeId,
                            ) {
                                vm.updateSettings { latest -> latest.copy(themeId = swatch.themeId) }
                            }
                        }
                        StampColorCard(
                            label = "选色",
                            color = if (settings.customThemeColorArgb != 0L) {
                                Color(settings.customThemeColorArgb.toInt())
                            } else MaterialTheme.colorScheme.surfaceContainerHigh,
                            selected = settings.themeId == "custom_accent",
                        ) { showAccentPicker = true }
                    }
                }
            }

            item("cardTexture") {
                AppearanceSection(title = "皮肤") {
                    // 三套皮肤各一张真预览小卡（齿孔邮票/丁香信纸/茉莉双框邮戳），点哪张换哪套
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CardTexture.entries.forEach { texture ->
                            val mini = cardStyleSpec(
                                texture,
                                CardMaterial.fromId(settings.cardMaterial),
                                LocalDarkMode.current,
                                LocalContext.current,
                            )
                            val selected = settings.cardTexture == texture.id
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .cardSurface(mini, shadowScale = if (selected) 1f else 0.45f)
                                    .border(
                                        if (selected) 1.6.dp else 0.dp,
                                        if (selected) mini.accent else Color.Transparent,
                                        RoundedCornerShape(mini.corner),
                                    )
                                    .clickable {
                                        vm.updateSettings { it.copy(cardTexture = texture.id) }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    texture.label,
                                    fontFamily = mini.titleFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = mini.accent,
                                )
                                Text(
                                    texture.english,
                                    fontSize = 8.sp,
                                    letterSpacing = 1.2.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    if (selected) "正在用" else "点我换上",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item("cardMaterial") {
                AppearanceSection(title = "材质") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardMaterial.entries.forEach { material ->
                            ChoiceChipSmall(
                                label = material.label,
                                selected = settings.cardMaterial == material.id,
                                onClick = { vm.updateSettings { it.copy(cardMaterial = material.id) } },
                            )
                        }
                    }
                }
            }

            item("cardPreview") {
                val texture = CardTexture.fromId(settings.cardTexture)
                val material = CardMaterial.fromId(settings.cardMaterial)
                val spec = cardStyleSpec(texture, material, LocalDarkMode.current, LocalContext.current)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .cardSurface(spec)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            texture.label,
                            fontFamily = spec.titleFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 19.sp,
                            color = spec.accent,
                        )
                        Text(
                            "${texture.english} · ${material.label}",
                            fontSize = 10.sp,
                            letterSpacing = 1.4.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "整页底色、卡片、标题字体都跟着这套皮肤走。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item("customThemesHeader") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.setting_theme_page_custom_themes),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(colors = materialTonalButtonColors(), 
                            onClick = { showImportDialog = true }
                        ) {
                            Icon(HugeIcons.FileImport, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.setting_theme_page_import_theme))
                        }
                        FilledTonalButton(colors = materialTonalButtonColors(), 
                            onClick = {
                                editingTheme = null
                                showEditSheet = true
                            }
                        ) {
                            Icon(HugeIcons.PlusSign, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.setting_theme_page_add_theme))
                        }
                    }
                }
            }

            if (settings.customThemes.isEmpty()) {
                item("emptyCustomThemes") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.setting_theme_page_no_custom_themes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(settings.customThemes, key = { it.id }) { theme ->
                CustomThemeItem(
                    theme = theme,
                    isSelected = settings.themeId == theme.id,
                    onSelect = {
                        vm.updateSettings { it.copy(themeId = theme.id) }
                    },
                    onExport = {
                        val json = themeJson.encodeToString(theme)
                        scope.launch {
                            clipboardManager.setClipEntry(
                                ClipEntry(ClipData.newPlainText("theme", json))
                            )
                        }
                        toaster.show(exportSuccessMsg, type = ToastType.Success)
                    },
                    onEdit = {
                        editingTheme = theme
                        showEditSheet = true
                    },
                    onDelete = {
                        deletingTheme = theme
                    }
                )
            }
        }
    }

    if (showAccentPicker) {
        AccentColorPickerSheet(
            initialArgb = settings.customThemeColorArgb,
            onDismiss = { showAccentPicker = false },
            onPick = { argb ->
                vm.updateSettings { it.copy(customThemeColorArgb = argb, themeId = "custom_accent") }
            },
        )
    }

    if (showEditSheet) {
        CustomThemeEditSheet(
            theme = editingTheme,
            onDismiss = { showEditSheet = false },
            onSave = { theme ->
                val newThemes = if (editingTheme != null) {
                    settings.customThemes.map { if (it.id == theme.id) theme else it }
                } else {
                    settings.customThemes + theme
                }
                vm.updateSettings {
                    it.copy(
                        customThemes = newThemes,
                        themeId = theme.id
                    )
                }
                showEditSheet = false
            }
        )
    }

    if (showImportDialog) {
        ImportThemeDialog(
            onDismiss = { showImportDialog = false },
            onImport = { theme ->
                val importedTheme = theme.copy(id = Uuid.random().toString())
                vm.updateSettings {
                    it.copy(
                        customThemes = it.customThemes + importedTheme,
                        themeId = importedTheme.id
                    )
                }
                showImportDialog = false
                toaster.show(importSuccessMsg, type = ToastType.Success)
            }
        )
    }

    RikkaConfirmDialog(
        show = deletingTheme != null,
        title = stringResource(R.string.setting_theme_page_delete_theme_title),
        confirmText = stringResource(android.R.string.ok),
        dismissText = stringResource(android.R.string.cancel),
        onConfirm = {
            deletingTheme?.let { theme ->
                val newThemes = settings.customThemes.filter { it.id != theme.id }
                val newThemeId = if (settings.themeId == theme.id) "sakura" else settings.themeId
                vm.updateSettings { it.copy(customThemes = newThemes, themeId = newThemeId) }
            }
            deletingTheme = null
        },
        onDismiss = { deletingTheme = null },
        text = {
            Text(stringResource(R.string.setting_theme_page_delete_theme_message))
        }
    )
}

@Composable
private fun CustomThemeItem(
    theme: CustomTheme,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onExport: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val darkMode = LocalDarkMode.current
    val scheme = theme.generateColorScheme(darkMode)

    ListItem(
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onSelect() },
        headlineContent = { Text(theme.name.ifEmpty { "Unnamed" }) },
        leadingContent = {
            Box(contentAlignment = Alignment.Center) {
                Canvas(
                    modifier = Modifier
                        .clip(CircleShape)
                        .size(40.dp)
                ) {
                    drawRect(color = scheme.primaryContainer, size = size)
                    drawRect(
                        color = scheme.secondaryContainer,
                        size = size,
                        topLeft = Offset(x = size.width / 2, y = 0f)
                    )
                    drawRect(
                        color = scheme.tertiaryContainer,
                        size = size,
                        topLeft = Offset(x = size.width / 2, y = size.height / 2)
                    )
                    drawCircle(
                        color = scheme.primary,
                        radius = if (isSelected) 10.dp.toPx() else 6.dp.toPx(),
                        center = Offset(x = size.width / 2, y = size.height / 2)
                    )
                }
                if (isSelected) {
                    Icon(
                        HugeIcons.Tick01,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        },
        trailingContent = {
            ItemActionMenu(
                actions = listOf(
                    ItemAction(
                        text = stringResource(R.string.edit),
                        icon = HugeIcons.PencilEdit01,
                        onClick = onEdit,
                    ),
                    ItemAction(
                        text = stringResource(R.string.export_title),
                        icon = HugeIcons.Share03,
                        onClick = onExport,
                    ),
                    ItemAction(
                        text = stringResource(R.string.delete),
                        icon = HugeIcons.Delete01,
                        destructive = true,
                        onClick = onDelete,
                    ),
                )
            )
        },
        colors = CustomColors.listItemColors,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomThemeEditSheet(
    theme: CustomTheme?,
    onDismiss: () -> Unit,
    onSave: (CustomTheme) -> Unit,
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    var currentTheme by remember {
        mutableStateOf(theme ?: CustomTheme())
    }

    ModalBottomSheet(containerColor = materialContainer(), shape = materialSheetShape(), 
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        ) {
            Text(
                text = if (theme == null) stringResource(R.string.setting_theme_page_create_theme)
                else stringResource(R.string.setting_theme_page_edit_theme),
                style = MaterialTheme.typography.titleLarge,
            )

            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OutlinedTextField(colors = materialOutlinedTextFieldColors(), 
                    value = currentTheme.name,
                    onValueChange = { currentTheme = currentTheme.copy(name = it) },
                    label = { Text(stringResource(R.string.setting_theme_page_theme_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                Text(
                    text = stringResource(R.string.setting_theme_page_primary_color),
                    style = MaterialTheme.typography.titleSmall,
                )
                ColorPickerRow(
                    color = Color(currentTheme.primaryColorArgb.toInt()),
                    onColorChange = {
                        currentTheme = currentTheme.copy(primaryColorArgb = it.toArgb().toLong() and 0xFFFFFFFFL)
                    }
                )

                Text(
                    text = stringResource(R.string.setting_theme_page_secondary_color),
                    style = MaterialTheme.typography.titleSmall,
                )
                ColorPickerRow(
                    color = if (currentTheme.secondaryColorArgb != null) {
                        Color(currentTheme.secondaryColorArgb!!.toInt())
                    } else {
                        Color(currentTheme.generateColorScheme(false).secondary.toArgb())
                    },
                    onColorChange = {
                        currentTheme = currentTheme.copy(secondaryColorArgb = it.toArgb().toLong() and 0xFFFFFFFFL)
                    }
                )

                Text(
                    text = stringResource(R.string.setting_theme_page_tertiary_color),
                    style = MaterialTheme.typography.titleSmall,
                )
                ColorPickerRow(
                    color = if (currentTheme.tertiaryColorArgb != null) {
                        Color(currentTheme.tertiaryColorArgb!!.toInt())
                    } else {
                        Color(currentTheme.generateColorScheme(false).tertiary.toArgb())
                    },
                    onColorChange = {
                        currentTheme = currentTheme.copy(tertiaryColorArgb = it.toArgb().toLong() and 0xFFFFFFFFL)
                    }
                )

                ThemePreview(currentTheme)
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(colors = materialTextButtonColors(), onClick = onDismiss) {
                    Text(stringResource(android.R.string.cancel))
                }
                Spacer(Modifier.width(8.dp))
                Button(colors = materialButtonColors(), 
                    onClick = { onSave(currentTheme) },
                    enabled = currentTheme.name.isNotBlank()
                ) {
                    Text(stringResource(R.string.setting_theme_page_save))
                }
            }
        }
    }
}

@Composable
private fun ImportThemeDialog(
    onDismiss: () -> Unit,
    onImport: (CustomTheme) -> Unit,
) {
    var jsonText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(containerColor = materialContainer(), shape = materialDialogShape(), 
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.setting_theme_page_import_theme)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(colors = materialOutlinedTextFieldColors(), 
                    value = jsonText,
                    onValueChange = {
                        jsonText = it
                        errorMessage = null
                    },
                    label = { Text("JSON") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    maxLines = 8,
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { msg -> { Text(msg) } },
                )
            }
        },
        confirmButton = {
            Button(colors = materialButtonColors(), 
                onClick = {
                    try {
                        val theme = themeJson.decodeFromString<CustomTheme>(jsonText)
                        onImport(theme)
                    } catch (e: Exception) {
                        errorMessage = e.message
                    }
                },
                enabled = jsonText.isNotBlank()
            ) {
                Text(stringResource(R.string.setting_theme_page_import_theme))
            }
        },
        dismissButton = {
            TextButton(colors = materialTextButtonColors(), onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
private fun ColorPickerRow(
    color: Color,
    onColorChange: (Color) -> Unit,
) {
    val hsl = remember(color) {
        FloatArray(3).also { ColorUtils.colorToHSL(color.toArgb(), it) }
    }
    var hue by remember(color) { mutableFloatStateOf(hsl[0]) }
    var saturation by remember(color) { mutableFloatStateOf(hsl[1]) }
    var lightness by remember(color) { mutableFloatStateOf(hsl[2]) }
    var hslCode by remember(color) { mutableStateOf(formatHslCode(hsl[0], hsl[1], hsl[2])) }
    var hslCodeError by remember(color) { mutableStateOf(false) }

    fun updateColor(newHue: Float, newSaturation: Float, newLightness: Float) {
        hue = newHue
        saturation = newSaturation
        lightness = newLightness
        hslCode = formatHslCode(newHue, newSaturation, newLightness)
        hslCodeError = false
        onColorChange(Color(ColorUtils.HSLToColor(floatArrayOf(newHue, newSaturation, newLightness))))
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
            ) {
                drawCircle(color = color)
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("H", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(16.dp))
                    Slider(colors = materialSliderColors(), 
                        value = hue,
                        onValueChange = {
                            updateColor(it, saturation, lightness)
                        },
                        valueRange = 0f..360f,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("S", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(16.dp))
                    Slider(colors = materialSliderColors(), 
                        value = saturation,
                        onValueChange = {
                            updateColor(hue, it, lightness)
                        },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("L", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(16.dp))
                    Slider(colors = materialSliderColors(), 
                        value = lightness,
                        onValueChange = {
                            updateColor(hue, saturation, it)
                        },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        OutlinedTextField(colors = materialOutlinedTextFieldColors(), 
            value = hslCode,
            onValueChange = { value ->
                hslCode = value
                val parsedHsl = parseHslCode(value)
                hslCodeError = parsedHsl == null
                if (parsedHsl != null) {
                    hue = parsedHsl[0]
                    saturation = parsedHsl[1]
                    lightness = parsedHsl[2]
                    onColorChange(Color(ColorUtils.HSLToColor(parsedHsl)))
                }
            },
            label = { Text("HSL") },
            placeholder = { Text("hsl(267 36% 48%)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = hslCodeError,
            supportingText = if (hslCodeError) {
                { Text("Use hsl(267 36% 48%)") }
            } else {
                null
            },
        )
    }
}

private val hslNumberRegex = Regex("""[-+]?\d*\.?\d+""")

private fun parseHslCode(value: String): FloatArray? {
    val values = buildList {
        for (match in hslNumberRegex.findAll(value)) {
            add(match.value.toFloatOrNull() ?: return null)
            if (size == 3) break
        }
    }

    if (values.size != 3) return null

    val hue = values[0].coerceIn(0f, 360f)
    val saturation = parseHslPercentOrFraction(values[1]) ?: return null
    val lightness = parseHslPercentOrFraction(values[2]) ?: return null

    return floatArrayOf(hue, saturation, lightness)
}

private fun parseHslPercentOrFraction(value: Float): Float? {
    if (!value.isFinite()) return null
    return if (value > 1f) {
        (value / 100f).coerceIn(0f, 1f)
    } else {
        value.coerceIn(0f, 1f)
    }
}

private fun formatHslCode(hue: Float, saturation: Float, lightness: Float): String {
    return "hsl(${hue.roundToInt()} ${(saturation * 100).roundToInt()}% ${(lightness * 100).roundToInt()}%)"
}

@Composable
private fun ThemePreview(theme: CustomTheme) {
    val darkMode = LocalDarkMode.current
    val scheme = theme.generateColorScheme(darkMode)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.setting_theme_page_preview),
            style = MaterialTheme.typography.titleSmall,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.surface)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            ColorSwatch(scheme.primary, "P")
            ColorSwatch(scheme.secondary, "S")
            ColorSwatch(scheme.tertiary, "T")
            ColorSwatch(scheme.primaryContainer, "PC")
            ColorSwatch(scheme.secondaryContainer, "SC")
            ColorSwatch(scheme.surface, "Sf")
        }
    }
}

@Composable
private fun ColorSwatch(color: Color, label: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Canvas(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
        ) {
            drawCircle(color = color)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AppearanceSection(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 8.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .cardSurface(LocalCardStyle.current)
                .padding(12.dp),
        ) { content() }
    }
}

@Composable
private fun ChoiceChipSmall(label: String, selected: Boolean, onClick: () -> Unit) {
    val spec = LocalCardStyle.current
    Box(
        modifier = Modifier
            .cardSurface(
                spec.copy(
                    container = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else spec.container,
                    border = if (selected) spec.accent.copy(alpha = 0.6f) else spec.border,
                ),
                shape = RoundedCornerShape(9.dp),
                shadowScale = if (selected) 0.5f else 0.3f,
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

/** 主题色邮票卡片：大色块在左边，名字打在右边；选中带阴影描边。 */
@Composable
private fun StampColorCard(label: String, color: Color, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .size(width = 84.dp, height = 46.dp)
            .skinShadow(LocalCardStyle.current, RoundedCornerShape(8.dp), 0.5f)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                if (selected) 1.2.dp else 0.6.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onClick)
            .padding(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 30.dp, height = 36.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(color)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(5.dp)),
        )
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

/** 自定义选色弹层（照 Virgo 设置配色弹层）：色环拖选 + 饱和/明度 + 十六进制输入。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccentColorPickerSheet(
    initialArgb: Long,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit,
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    val initial = if (initialArgb != 0L) Color(initialArgb.toInt()) else Color(0xFFF2A7C3)
    val hsl = remember { FloatArray(3).also { ColorUtils.colorToHSL(initial.toArgb(), it) } }
    var hue by remember { mutableFloatStateOf(hsl[0]) }
    var saturation by remember { mutableFloatStateOf(hsl[1].coerceIn(0.15f, 1f)) }
    var lightness by remember { mutableFloatStateOf(hsl[2].coerceIn(0.25f, 0.85f)) }
    val color = Color(ColorUtils.HSLToColor(floatArrayOf(hue, saturation, lightness)))
    var hex by remember { mutableStateOf(String.format("#%06X", color.toArgb() and 0xFFFFFF)) }
    var hexError by remember { mutableStateOf(false) }

    fun apply(h: Float = hue, s: Float = saturation, l: Float = lightness) {
        hue = h; saturation = s; lightness = l
        val c = Color(ColorUtils.HSLToColor(floatArrayOf(h, s, l)))
        hex = String.format("#%06X", c.toArgb() and 0xFFFFFF)
        hexError = false
        onPick(c.toArgb().toLong() and 0xFFFFFFFFL)
    }

    ModalBottomSheet(containerColor = materialContainer(), shape = materialSheetShape(), onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("选主题色", style = MaterialTheme.typography.titleMedium)
            // 色环：拖动按角度选色相，中间是当前色邮票卡预览
            Box(contentAlignment = Alignment.Center) {
                Canvas(
                    modifier = Modifier
                        .size(190.dp)
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                val dx = change.position.x - size.width / 2f
                                val dy = change.position.y - size.height / 2f
                                var angle = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                                if (angle < 0f) angle += 360f
                                apply(h = angle)
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val dx = offset.x - size.width / 2f
                                val dy = offset.y - size.height / 2f
                                var angle = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                                if (angle < 0f) angle += 360f
                                apply(h = angle)
                            }
                        },
                ) {
                    val stroke = 26.dp.toPx()
                    for (i in 0 until 72) {
                        drawArc(
                            color = Color(ColorUtils.HSLToColor(floatArrayOf(i * 5f, saturation, lightness))),
                            startAngle = i * 5f - 90f,
                            sweepAngle = 5.5f,
                            useCenter = false,
                            topLeft = Offset(stroke / 2, stroke / 2),
                            size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
                        )
                    }
                    val rad = Math.toRadians((hue - 90f).toDouble())
                    val r = (size.width - stroke) / 2f
                    drawCircle(
                        color = Color.White,
                        radius = 9.dp.toPx(),
                        center = Offset(size.width / 2f + (r * kotlin.math.cos(rad)).toFloat(), size.height / 2f + (r * kotlin.math.sin(rad)).toFloat()),
                    )
                }
                StampColorCard(label = "选色", color = color, selected = true) {}
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("饱和", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(36.dp))
                Slider(colors = materialSliderColors(), value = saturation, onValueChange = { apply(s = it) }, valueRange = 0.05f..1f, modifier = Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("明度", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(36.dp))
                Slider(colors = materialSliderColors(), value = lightness, onValueChange = { apply(l = it) }, valueRange = 0.15f..0.9f, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(colors = materialOutlinedTextFieldColors(), 
                value = hex,
                onValueChange = { value ->
                    hex = value
                    val cleaned = value.trim().removePrefix("#")
                    val parsed = cleaned.toIntOrNull(16)
                    if (cleaned.length == 6 && parsed != null) {
                        val c = Color(parsed or 0xFF000000.toInt())
                        val arr = FloatArray(3).also { ColorUtils.colorToHSL(c.toArgb(), it) }
                        hue = arr[0]; saturation = arr[1]; lightness = arr[2]
                        hexError = false
                        onPick(c.toArgb().toLong() and 0xFFFFFFFFL)
                    } else {
                        hexError = true
                    }
                },
                label = { Text("十六进制") },
                placeholder = { Text("#F2A7C3") },
                singleLine = true,
                isError = hexError,
                supportingText = if (hexError) ({ Text("写成 #RRGGBB") }) else null,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(colors = materialButtonColors(), onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("就这个颜色") }
        }
    }
}
