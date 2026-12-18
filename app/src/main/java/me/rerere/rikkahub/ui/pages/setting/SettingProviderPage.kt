package me.rerere.rikkahub.ui.pages.setting

import me.rerere.rikkahub.ui.theme.materialBorder
import me.rerere.rikkahub.ui.theme.materialButtonColors
import me.rerere.rikkahub.ui.theme.materialCardElevation
import me.rerere.rikkahub.ui.theme.materialContainer
import me.rerere.rikkahub.ui.theme.materialDialogShape
import me.rerere.rikkahub.ui.theme.materialIconButtonColors
import me.rerere.rikkahub.ui.theme.materialOutlinedButtonColors
import me.rerere.rikkahub.ui.theme.materialSheetShape
import me.rerere.rikkahub.ui.theme.materialTextButtonColors
import me.rerere.rikkahub.ui.theme.materialTonalIconButtonColors

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.ui.toast.ToastType
import kotlin.uuid.Uuid
import me.rerere.ai.provider.ProviderSetting
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Add01
import me.rerere.hugeicons.stroke.ArrowRight01
import me.rerere.hugeicons.stroke.Camera01
import me.rerere.hugeicons.stroke.Cancel01
import me.rerere.hugeicons.stroke.Delete01
import me.rerere.hugeicons.stroke.FileImport
import me.rerere.hugeicons.stroke.Image02
import me.rerere.hugeicons.stroke.Search01
import me.rerere.hugeicons.stroke.Sparkles
import me.rerere.hugeicons.stroke.Tick02
import me.rerere.rikkahub.R
import me.rerere.rikkahub.ui.components.ui.QRCodeScannerDialog
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.RECOMMENDED_PROVIDERS
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.AutoAIIcon
import me.rerere.rikkahub.ui.components.ui.ItemAction
import me.rerere.rikkahub.ui.components.ui.ItemActionMenu
import me.rerere.rikkahub.ui.components.ui.Tag
import me.rerere.rikkahub.ui.components.ui.TagType
import me.rerere.rikkahub.ui.components.ui.cardGroupItemShape
import me.rerere.rikkahub.ui.components.ui.decodeProviderSetting
import me.rerere.rikkahub.ui.components.ui.longPressReorder
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.theme.CustomColors
import me.rerere.rikkahub.utils.ImageUtils
import me.rerere.rikkahub.utils.plus
import me.rerere.ai.provider.ProviderQuota
import me.rerere.ai.provider.supportsQuota
import me.rerere.rikkahub.data.model.RelayKey
import me.rerere.rikkahub.ui.components.ai.rememberProviderQuota
import me.rerere.rikkahub.data.model.RELAY_TAGS
import me.rerere.rikkahub.data.model.RelaySite
import me.rerere.rikkahub.data.model.myRatingLabel
import me.rerere.rikkahub.data.model.myScore
import me.rerere.rikkahub.utils.JsonInstant
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import me.rerere.ui.components.RikkaConfirmDialog
import org.koin.androidx.compose.koinViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun SettingProviderPage(vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val navController = LocalNavController.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var searchQuery by remember { mutableStateOf("") }
    var providerTab by rememberSaveable { mutableStateOf("official") } // official 官方 / relay 站子
    var deleteTarget by remember { mutableStateOf<ProviderSetting?>(null) }
    val lazyListState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val newProviders = settings.providers.toMutableList().apply {
            add(to.index, removeAt(from.index))
        }
        vm.updateSettings { it.copy(providers = newProviders) }
    }

    val filteredProviders = remember(settings.providers, searchQuery) {
        if (searchQuery.isBlank()) {
            settings.providers
        } else {
            settings.providers.filter { provider ->
                provider.name.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    // 设置是异步写入的，等新提供商真正出现在列表里再滚过去；新建时会跳详情页，所以要能跨页面保存
    var pendingScrollId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(pendingScrollId, filteredProviders) {
        val id = pendingScrollId ?: return@LaunchedEffect
        val index = filteredProviders.indexOfFirst { it.id.toString() == id }
        if (index >= 0) {
            lazyListState.animateScrollToItem(index)
            pendingScrollId = null
        }
    }

    fun addProvider(provider: ProviderSetting) {
        // 搜索词可能把新提供商过滤掉
        searchQuery = ""
        pendingScrollId = provider.id.toString()
        vm.updateSettings { latest ->
            // 连点时第二次写入已经能看到第一次的结果，避免出现重复 id
            if (latest.providers.any { it.id == provider.id }) return@updateSettings latest
            latest.copy(providers = listOf(provider) + latest.providers)
        }
    }

    Scaffold(
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(text = stringResource(R.string.setting_provider_page_title))
                },
                navigationIcon = {
                    BackButton()
                },
                actions = {
                    // 推荐提供商保留固定 id，读盘后才能按 id 补回不落盘的描述
                    RecommendProviderButton(
                        addedIds = settings.providers.map { it.id }.toSet(),
                    ) { provider ->
                        addProvider(provider.copyProvider())
                    }
                    ImportProviderButton {
                        addProvider(it.copyProvider(Uuid.random()))
                    }
                    AddButton { provider ->
                        addProvider(provider)
                        navController.navigate(Screen.SettingProviderDetail(providerId = provider.id.toString()))
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = CustomColors.topBarColors
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                listOf("official" to "官方", "relay" to "站子").forEach { (id, label) ->
                    Surface(
                        onClick = { providerTab = id },
                        shape = CircleShape,
                        color = if (providerTab == id) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            label,
                            modifier = Modifier.padding(vertical = 12.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            color = if (providerTab == id) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = CustomColors.topBarColors.containerColor,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            if (providerTab == "relay") {
                RelaySitesContent(
                    providers = settings.providers,
                    sites = settings.relaySites,
                    bottomPadding = innerPadding.calculateBottomPadding(),
                    onUpdate = { list -> vm.updateSettings { it.copy(relaySites = list) } },
                )
            } else {
            // Search bar
            TextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(stringResource(R.string.setting_provider_page_search_providers)) },
                leadingIcon = {
                    Icon(HugeIcons.Search01, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(colors = materialIconButtonColors(), onClick = { searchQuery = "" }) {
                            Icon(HugeIcons.Cancel01, contentDescription = stringResource(R.string.clear))
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceBright,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceBright,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            )


            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .imePadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp) +
                    PaddingValues(bottom = innerPadding.calculateBottomPadding()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                state = lazyListState,
            ) {
                items(filteredProviders, key = { it.id }) { provider ->
                    ReorderableItem(
                        state = reorderableState,
                        key = provider.id
                    ) { isDragging ->
                        ProviderItem(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(longPressReorder(isDragging, enabled = searchQuery.isBlank())),
                            provider = provider,
                            onClick = {
                                navController.navigate(Screen.SettingProviderDetail(providerId = provider.id.toString()))
                            },
                            onDelete = {
                                deleteTarget = provider
                            }
                        )
                    }
                }
            }
            }
        }
    }

    RikkaConfirmDialog(
        show = deleteTarget != null,
        title = stringResource(R.string.confirm_delete),
        confirmText = stringResource(R.string.delete),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
            deleteTarget?.let { target ->
                vm.updateSettings { latest -> latest.copy(providers = latest.providers.filter { it.id != target.id }) }
            }
            deleteTarget = null
        },
        onDismiss = { deleteTarget = null },
    ) {
        Text(stringResource(R.string.setting_provider_page_delete_dialog_text))
    }
}

@Composable
private fun RecommendProviderButton(
    addedIds: Set<Uuid>,
    onAdd: (ProviderSetting) -> Unit
) {
    val toaster = LocalToaster.current
    var showSheet by remember { mutableStateOf(false) }
    val importSuccessMessage = stringResource(R.string.setting_provider_page_import_success)

    IconButton(colors = materialIconButtonColors(), 
        onClick = { showSheet = true }
    ) {
        Icon(HugeIcons.Sparkles, contentDescription = stringResource(R.string.setting_provider_page_recommend))
    }

    if (showSheet) {
        ModalBottomSheet(containerColor = materialContainer(), shape = materialSheetShape(), 
            onDismissRequest = { showSheet = false },
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.setting_provider_page_recommend),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    RECOMMENDED_PROVIDERS.fastForEachIndexed { index, provider ->
                        RecommendProviderItem(
                            provider = provider,
                            added = provider.id in addedIds,
                            shape = cardGroupItemShape(index, RECOMMENDED_PROVIDERS.size),
                            onAdd = {
                                onAdd(provider)
                                toaster.show(
                                    importSuccessMessage,
                                    type = ToastType.Success
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecommendProviderItem(
    provider: ProviderSetting,
    added: Boolean,
    shape: Shape,
    onAdd: () -> Unit
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AutoAIIcon(
                        name = provider.name,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = provider.name,
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ProvideTextStyle(MaterialTheme.typography.labelSmall) {
                    CompositionLocalProvider(LocalContentColor provides LocalContentColor.current.copy(alpha = 0.7f)) {
                        provider.shortDescription()
                    }
                }
            }
            FilledTonalIconButton(colors = materialTonalIconButtonColors(), onClick = onAdd, enabled = !added) {
                if (added) {
                    Icon(HugeIcons.Tick02, contentDescription = "已添加")
                } else {
                    Icon(HugeIcons.Add01, contentDescription = stringResource(R.string.setting_provider_page_add))
                }
            }
        }
    }
}

@Composable
private fun ImportProviderButton(
    onAdd: (ProviderSetting) -> Unit
) {
    val toaster = LocalToaster.current
    val context = LocalContext.current
    var showImportDialog by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }

    if (showScanner) {
        QRCodeScannerDialog(
            onResult = { content ->
                showScanner = false
                handleScannedQRCode(content, onAdd, toaster, context)
            },
            onPermissionDenied = {
                showScanner = false
                toaster.show(context.getString(R.string.setting_provider_page_no_permission), type = ToastType.Error)
            },
            onDismissRequest = { showScanner = false },
        )
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            handleImageQRCode(it, onAdd, toaster, context)
        }
    }

    IconButton(colors = materialIconButtonColors(), 
        onClick = {
            showImportDialog = true
        }
    ) {
        Icon(HugeIcons.FileImport, null)
    }

    if (showImportDialog) {
        AlertDialog(containerColor = materialContainer(), shape = materialDialogShape(), 
            onDismissRequest = { showImportDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.setting_provider_page_import_dialog_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Text(
                        text = stringResource(R.string.setting_provider_page_import_dialog_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // 主要操作：扫描二维码
                        Button(colors = materialButtonColors(), 
                            onClick = {
                                showImportDialog = false
                                showScanner = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = HugeIcons.Camera01,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.setting_provider_page_scan_qr_code),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        // 次要操作：从相册选择
                        OutlinedButton(colors = materialOutlinedButtonColors(), border = materialBorder(), 
                            onClick = {
                                showImportDialog = false
                                pickImageLauncher.launch(
                                    androidx.activity.result.PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = HugeIcons.Image02,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.setting_provider_page_select_from_gallery),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(colors = materialTextButtonColors(), 
                    onClick = { showImportDialog = false },
                    shape = MaterialTheme.shapes.large
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        )
    }
}

private fun handleScannedQRCode(
    content: String,
    onAdd: (ProviderSetting) -> Unit,
    toaster: me.rerere.ui.toast.ToasterState,
    context: android.content.Context
) {
    runCatching {
        val setting = decodeProviderSetting(content)
        onAdd(setting)
        toaster.show(
            context.getString(R.string.setting_provider_page_import_success),
            type = ToastType.Success
        )
    }.onFailure { error ->
        toaster.show(
            context.getString(R.string.setting_provider_page_qr_decode_failed, error.message ?: ""),
            type = ToastType.Error
        )
    }
}

private fun handleImageQRCode(
    uri: Uri,
    onAdd: (ProviderSetting) -> Unit,
    toaster: me.rerere.ui.toast.ToasterState,
    context: android.content.Context
) {
    runCatching {
        // 使用ImageUtils解析二维码
        val qrContent = ImageUtils.decodeQRCodeFromUri(context, uri)

        if (qrContent.isNullOrEmpty()) {
            toaster.show(
                context.getString(R.string.setting_provider_page_no_qr_found),
                type = ToastType.Error
            )
            return
        }

        val setting = decodeProviderSetting(qrContent)
        onAdd(setting)
        toaster.show(
            context.getString(R.string.setting_provider_page_import_success),
            type = ToastType.Success
        )
    }.onFailure { error ->
        toaster.show(
            context.getString(R.string.setting_provider_page_image_qr_decode_failed, error.message ?: ""),
            type = ToastType.Error
        )
    }
}


// 新建时只选类型，其余配置到详情页里填
@Composable
private fun AddButton(onAdd: (ProviderSetting) -> Unit) {
    var showSheet by remember { mutableStateOf(false) }
    val templates = remember {
        listOf(
            ProviderSetting.OpenAI(),
            ProviderSetting.Google(),
            ProviderSetting.Claude(),
            ProviderSetting.ChatGPT(),
            ProviderSetting.Grok(),
        )
    }

    IconButton(colors = materialIconButtonColors(), 
        onClick = { showSheet = true }
    ) {
        Icon(HugeIcons.Add01, stringResource(R.string.add))
    }

    if (showSheet) {
        ModalBottomSheet(containerColor = materialContainer(), shape = materialSheetShape(), 
            onDismissRequest = { showSheet = false },
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.setting_provider_page_add_provider),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    templates.fastForEachIndexed { index, template ->
                        Surface(
                            onClick = {
                                showSheet = false
                                onAdd(template.copyProvider(Uuid.random()))
                            },
                            shape = cardGroupItemShape(index, templates.size),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val typeName = template.typeName()
                                AutoAIIcon(
                                    name = typeName,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = typeName,
                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(HugeIcons.ArrowRight01, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
    }
}

// 类型的显示名，和用户可改的 ProviderSetting.name 分开
@Composable
private fun ProviderSetting.typeName(): String = when (this) {
    is ProviderSetting.OpenAI -> "OpenAI"
    is ProviderSetting.Google -> "Google"
    is ProviderSetting.Claude -> "Claude"
    is ProviderSetting.ChatGPT -> stringResource(R.string.setting_provider_page_type_subscription, "ChatGPT")
    is ProviderSetting.Grok -> stringResource(R.string.setting_provider_page_type_subscription, "Grok")
}

@Composable
private fun ProviderItem(
    provider: ProviderSetting,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(border = materialBorder(), elevation = materialCardElevation(), 
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (provider.enabled) {
                CustomColors.listItemColors.containerColor
            } else MaterialTheme.colorScheme.errorContainer,
        ),
        onClick = {
            onClick()
        }
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 4.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AutoAIIcon(
                name = provider.name,
                modifier = Modifier.size(40.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = provider.name,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                ProvideTextStyle(MaterialTheme.typography.labelSmall) {
                    CompositionLocalProvider(LocalContentColor provides LocalContentColor.current.copy(alpha = 0.7f)) {
                        provider.shortDescription()
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Tag(type = if (provider.enabled) TagType.SUCCESS else TagType.WARNING) {
                        Text(stringResource(if (provider.enabled) R.string.setting_provider_page_enabled else R.string.setting_provider_page_disabled))
                    }
                    Tag(type = TagType.INFO) {
                        Text(
                            stringResource(
                                R.string.setting_provider_page_model_count,
                                provider.models.size
                            )
                        )
                    }
                    if (provider.name == "AiHubMix") {
                        Tag(type = TagType.INFO) {
                            Text("10% 优惠")
                        }
                    }
                }
            }
            ItemActionMenu(
                actions = listOf(
                    ItemAction(
                        text = stringResource(R.string.delete),
                        icon = HugeIcons.Delete01,
                        destructive = true,
                        enabled = !provider.builtIn,
                        onClick = onDelete,
                    ),
                )
            )
        }
    }
}

/**
 * 站子 = 她自己的 API 工作台（宝宝定）：链接台只学 UI（搜索/筛选/卡片），详情和官方一样点开整页、不要弹窗，
 * 内容是她自己的服务商与 key：余额关联服务商真查、签到跳浏览器、key 增删改复制。
 * 标签评分找回（宝宝定）：跑路/有瓜/无签到分类避雷；优良差她自己打、只给自己看，
 * 没有匿名评价；列表自动按评分排序，跑路沉底。不放管理入口，不塞示例站子。
 */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.RelaySitesContent(
    providers: List<ProviderSetting>,
    sites: List<RelaySite>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onUpdate: (List<RelaySite>) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val toaster = LocalToaster.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var sort by remember { mutableStateOf("score") } // score 评分自动排 / name 名字 / recent 最近添加
    val navController = LocalNavController.current
    var showImport by remember { mutableStateOf(false) }

    fun openUrl(url: String): Boolean {
        if (url.isBlank()) return false
        val u = if (url.startsWith("http")) url else "https://$url"
        return runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) }
            .onFailure { toaster.show("打不开这个链接", type = ToastType.Error) }.isSuccess
    }

    fun providerOf(site: RelaySite): ProviderSetting? =
        providers.firstOrNull { it.id.toString() == site.providerId }

    // 宝宝定：官方 key 和站子 key 分开管。站子只数、只显示站子自己的 key，
    // 官方服务商的 key 只在「官方」页的服务商详情里，不混进站子工作台。
    fun keyCount(site: RelaySite): Int = site.keys.size

    fun checkedToday(site: RelaySite): Boolean {
        if (site.lastCheckinOpenedAt <= 0L) return false
        val zone = java.time.ZoneId.systemDefault()
        val day = java.time.Instant.ofEpochMilli(site.lastCheckinOpenedAt).atZone(zone).toLocalDate()
        return day == java.time.LocalDate.now(zone)
    }

    fun saveSite(saved: RelaySite) {
        onUpdate(if (sites.any { it.id == saved.id }) sites.map { if (it.id == saved.id) saved else it } else listOf(saved) + sites)
    }

    val shown = remember(sites, providers, query, filter, sort) {
        sites.filter { site ->
            (query.isBlank() || site.name.contains(query, true) || site.url.contains(query, true) ||
                site.note.contains(query, true) || site.keys.any { it.name.contains(query, true) }) &&
                when (filter) {
                    "fav" -> site.favorite
                    "unchecked" -> "nocheckin" !in site.tags && !checkedToday(site)
                    "balance" -> providerOf(site)?.supportsQuota == true
                    "keys" -> keyCount(site) > 0
                    "avoid" -> "run" in site.tags || "melon" in site.tags
                    "run", "melon", "nocheckin" -> filter in site.tags
                    "good", "ok", "bad" -> site.myRating == filter
                    else -> true
                }
        }.sortedWith(
            when (sort) {
                "name" -> compareBy<RelaySite> { "run" in it.tags }.thenBy { it.name }
                "recent" -> compareBy<RelaySite> { "run" in it.tags }.thenByDescending { it.addedAt }
                // 自动整理评分排序：跑路沉底，优>良>未评>差，有瓜再降一档，收藏靠前
                else -> compareBy<RelaySite> { "run" in it.tags }
                    .thenByDescending { it.myScore() - if ("melon" in it.tags) 3 else 0 }
                    .thenByDescending { it.favorite }
                    .thenBy { it.name }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth().weight(1f).imePadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp) + PaddingValues(bottom = bottomPadding + 72.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("我的 API 工作台", style = MaterialTheme.typography.titleLarge)
                Text(
                    "共 ${sites.size} 个站子 · ${sites.sumOf { keyCount(it) }} 把站子 key · 今天打开过签到 ${sites.count { checkedToday(it) }} 个 · 避雷 ${sites.count { "run" in it.tags || "melon" in it.tags }} 个。评价是自己打的，只给自己看，自动按评分排序。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = {
                        // 和官方一样：新建直接进整页详情填，不弹窗
                        val created = RelaySite(
                            id = Uuid.random().toString(), name = "新站子",
                            addedAt = System.currentTimeMillis(),
                        )
                        onUpdate(listOf(created) + sites)
                        navController.navigate(Screen.SettingRelaySiteDetail(siteId = created.id))
                    }) { Text("添加站子") }
                    OutlinedButton(onClick = {
                        val linked = sites.map { it.providerId }.toSet()
                        val fresh = providers.filter { it.id.toString() !in linked }.map { provider ->
                            val base = (provider as? ProviderSetting.ApiKey)?.baseUrl.orEmpty()
                            RelaySite(
                                id = Uuid.random().toString(),
                                name = provider.name,
                                url = base.substringBefore("/v1").substringBefore("/v1beta"),
                                providerId = provider.id.toString(),
                                addedAt = System.currentTimeMillis(),
                            )
                        }
                        if (fresh.isEmpty()) toaster.show("服务商都已经在工作台里了", type = ToastType.Warning)
                        else {
                            onUpdate(fresh + sites)
                            toaster.show("加了 ${fresh.size} 个服务商进来", type = ToastType.Success)
                        }
                    }) { Text("从我的服务商添加") }
                    OutlinedButton(onClick = { showImport = true }) { Text("导入") }
                    OutlinedButton(onClick = {
                        clipboard.setText(AnnotatedString(JsonInstant.encodeToString(sites)))
                        toaster.show("工作台 JSON 已复制，里面有 key，别外发", type = ToastType.Warning)
                    }) { Text("导出") }
                }
            }
        }
        item {
            TextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("搜索站子、链接或 key 名字") },
                leadingIcon = { Icon(HugeIcons.Search01, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceBright,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceBright,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            )
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "all" to "全部", "fav" to "收藏", "unchecked" to "今天还没签",
                    "balance" to "能查余额", "keys" to "有 key",
                    "avoid" to "避雷", "run" to "跑路", "melon" to "有瓜", "nocheckin" to "无签到",
                    "good" to "优", "ok" to "良", "bad" to "差",
                ).forEach { (id, label) ->
                    Surface(
                        onClick = { filter = id },
                        shape = CircleShape,
                        color = if (filter == id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            label, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            color = if (filter == id) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("排序", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 7.dp))
                listOf("score" to "评分", "name" to "名字", "recent" to "最近添加").forEach { (id, label) ->
                    Surface(
                        onClick = { sort = id },
                        shape = CircleShape,
                        color = if (sort == id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            label, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            color = if (sort == id) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
        if (shown.isEmpty()) {
            item {
                Text(
                    if (sites.isEmpty()) "工作台还空着。点「从我的服务商添加」把你的服务商搬进来，或者手加一个站子。"
                    else "没搜到，换个筛选试试。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(shown, key = { it.id }) { site ->
            val provider = providerOf(site)
            Card(
                border = materialBorder(), elevation = materialCardElevation(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CustomColors.listItemColors.containerColor),
                onClick = {
                    navController.navigate(Screen.SettingRelaySiteDetail(siteId = site.id))
                },
            ) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            site.name, style = MaterialTheme.typography.titleMediumEmphasized,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { saveSite(site.copy(favorite = !site.favorite)) }) {
                            Text(if (site.favorite) "♥" else "♡")
                        }
                        ItemActionMenu(
                            actions = listOf(
                                ItemAction(text = "编辑", icon = HugeIcons.Sparkles, onClick = { navController.navigate(Screen.SettingRelaySiteDetail(siteId = site.id)) }),
                                ItemAction(
                                    text = "复制链接", icon = HugeIcons.FileImport, enabled = site.url.isNotBlank(),
                                    onClick = {
                                        clipboard.setText(AnnotatedString(site.url))
                                        toaster.show("链接已复制", type = ToastType.Success)
                                    },
                                ),
                                ItemAction(
                                    text = stringResource(R.string.delete), icon = HugeIcons.Delete01, destructive = true,
                                    onClick = { onUpdate(sites.filter { it.id != site.id }) },
                                ),
                            )
                        )
                    }
                    if (site.url.isNotBlank()) Text(
                        site.url, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("余额", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        when {
                            provider == null -> Text("未关联服务商", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            !provider.supportsQuota -> Text("服务商还没配额度查询", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            else -> RelayBalanceText(provider)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Tag(type = when (site.myRating) {
                            "good" -> TagType.SUCCESS; "bad" -> TagType.WARNING; else -> TagType.INFO
                        }) { Text("我的评价 ${site.myRatingLabel()}${if (site.myScore() > 0) " · ${site.myScore()} 分" else ""}") }
                        RELAY_TAGS.filter { it.first in site.tags }.forEach { (id, label) ->
                            Tag(type = if (id == "nocheckin") TagType.INFO else TagType.WARNING) { Text(label) }
                        }
                        Tag(type = TagType.INFO) { Text("${keyCount(site)} 把 key") }
                        if (provider != null) Tag(type = TagType.INFO) { Text("关联 ${provider.name}") }
                        if ("nocheckin" !in site.tags) Tag(type = if (checkedToday(site)) TagType.SUCCESS else TagType.WARNING) {
                            Text(if (checkedToday(site)) "今天打开过签到" else "今天还没签")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            enabled = site.url.isNotBlank(),
                            onClick = { openUrl(site.url) },
                        ) { Text("打开控制台") }
                        OutlinedButton(enabled = "nocheckin" !in site.tags, onClick = {
                            val target = site.checkinUrl.ifBlank { site.url }
                            if (target.isBlank()) {
                                navController.navigate(Screen.SettingRelaySiteDetail(siteId = site.id))
                                toaster.show("先填签到或控制台链接", type = ToastType.Warning)
                            } else if (openUrl(target)) {
                                saveSite(site.copy(lastCheckinOpenedAt = System.currentTimeMillis()))
                            }
                        }) { Text(if ("nocheckin" in site.tags) "无签到" else "去签到") }
                        val firstKey = site.keys.firstOrNull { it.enabled && it.value.isNotBlank() }?.value
                        OutlinedButton(
                            enabled = firstKey != null,
                            onClick = {
                                clipboard.setText(AnnotatedString(firstKey.orEmpty()))
                                toaster.show("key 已复制", type = ToastType.Success)
                            },
                        ) { Text("复制 key") }
                    }
                }
            }
        }
    }

    if (showImport) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            containerColor = materialContainer(), shape = materialDialogShape(),
            onDismissRequest = { showImport = false },
            title = { Text("导入工作台 JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "粘贴导出的工作台数组 JSON，同名覆盖，其余追加。里面可能有 key，只导自己的。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextField(text, { text = it }, modifier = Modifier.fillMaxWidth().height(160.dp))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching { JsonInstant.decodeFromString<List<RelaySite>>(text) }
                        .onSuccess { imported ->
                            val merged = sites.toMutableList()
                            imported.forEach { item ->
                                val normalized = item.copy(
                                    id = item.id.ifBlank { Uuid.random().toString() },
                                    addedAt = if (item.addedAt == 0L) System.currentTimeMillis() else item.addedAt,
                                )
                                val idx = merged.indexOfFirst { it.name.equals(normalized.name, true) }
                                if (idx >= 0) merged[idx] = normalized.copy(id = merged[idx].id, favorite = merged[idx].favorite)
                                else merged.add(normalized)
                            }
                            onUpdate(merged)
                            showImport = false
                            toaster.show("导入 ${imported.size} 个站子", type = ToastType.Success)
                        }
                        .onFailure { toaster.show("JSON 读不出来，检查一下格式", type = ToastType.Error) }
                }) { Text("导入") }
            },
            dismissButton = { TextButton(onClick = { showImport = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/**
 * 站子详情：和左边官方一样，列表点开整页（Scaffold + 顶栏返回 + 滚动表单），不要弹窗。
 * 官方 key 在「官方」页管，这里只管站子自己的链接/余额/签到/key/评价/避雷标签。
 */
@Composable
fun SettingRelaySiteDetailPage(siteId: String, vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val navController = LocalNavController.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val toaster = LocalToaster.current
    val site = settings.relaySites.firstOrNull { it.id == siteId } ?: return
    val provider = settings.providers.firstOrNull { it.id.toString() == site.providerId }

    fun saveSite(saved: RelaySite) {
        vm.updateSettings { latest ->
            latest.copy(relaySites = latest.relaySites.map { if (it.id == saved.id) saved else it })
        }
    }

    fun openUrl(url: String): Boolean {
        if (url.isBlank()) return false
        val u = if (url.startsWith("http")) url else "https://$url"
        return runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) }
            .onFailure { toaster.show("打不开这个链接", type = ToastType.Error) }.isSuccess
    }

    var name by remember(site.id) { mutableStateOf(site.name) }
    var url by remember(site.id) { mutableStateOf(site.url) }
    var checkinUrl by remember(site.id) { mutableStateOf(site.checkinUrl) }
    var note by remember(site.id) { mutableStateOf(site.note) }
    var providerId by remember(site.id) { mutableStateOf(site.providerId) }
    var editingKey by remember { mutableStateOf<RelayKey?>(null) }

    Scaffold(
        containerColor = CustomColors.topBarColors.containerColor,
        topBar = {
            TopAppBar(
                navigationIcon = { BackButton() },
                colors = CustomColors.topBarColors,
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AutoAIIcon(site.name, modifier = Modifier.size(22.dp))
                        Text(text = site.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                actions = {
                    TextButton(onClick = { saveSite(site.copy(favorite = !site.favorite)) }) {
                        Text(if (site.favorite) "♥" else "♡")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("余额", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                when {
                    provider == null -> Text("未关联服务商", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    !provider.supportsQuota -> Text("服务商还没配额度查询", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else -> RelayBalanceText(provider)
                }
            }
            Button(
                colors = materialButtonColors(), modifier = Modifier.fillMaxWidth(),
                enabled = site.url.isNotBlank(), onClick = { openUrl(site.url) },
            ) { Text("打开链接") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    modifier = Modifier.weight(1f), enabled = site.url.isNotBlank(),
                    onClick = {
                        clipboard.setText(AnnotatedString(site.url))
                        toaster.show("链接已复制", type = ToastType.Success)
                    },
                ) { Text("复制链接") }
                OutlinedButton(
                    modifier = Modifier.weight(1f), enabled = "nocheckin" !in site.tags,
                    onClick = {
                        val target = site.checkinUrl.ifBlank { site.url }
                        if (target.isBlank()) toaster.show("先填签到或控制台链接", type = ToastType.Warning)
                        else if (openUrl(target)) saveSite(site.copy(lastCheckinOpenedAt = System.currentTimeMillis()))
                    },
                ) { Text(if ("nocheckin" in site.tags) "无签到" else "去签到") }
            }

            Text("站子设置", style = MaterialTheme.typography.titleMedium)
            TextField(name, { name = it }, label = { Text("站子名字") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            TextField(url, { url = it }, label = { Text("控制台链接") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            TextField(checkinUrl, { checkinUrl = it }, label = { Text("签到链接（空则用控制台）") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            TextField(note, { note = it }, label = { Text("备注") }, modifier = Modifier.fillMaxWidth())
            Text("关联服务商（余额靠它查）", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { providerId = "" }) {
                    Text("不关联", color = if (providerId.isBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                settings.providers.forEach { item ->
                    TextButton(onClick = { providerId = item.id.toString() }) {
                        Text(
                            item.name,
                            color = if (providerId == item.id.toString()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Button(
                colors = materialButtonColors(), modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (name.isBlank()) {
                        toaster.show("站子名字不能为空", type = ToastType.Warning)
                    } else {
                        saveSite(
                            site.copy(
                                name = name.trim(), url = url.trim(), checkinUrl = checkinUrl.trim(),
                                note = note.trim(), providerId = providerId,
                            )
                        )
                        toaster.show("已保存", type = ToastType.Success)
                    }
                },
            ) { Text("保存") }

            Text("我的评价（只给自己看）", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("good" to "优", "ok" to "良", "bad" to "差").forEach { (id, label) ->
                    Surface(
                        onClick = { saveSite(site.copy(myRating = if (site.myRating == id) "" else id)) },
                        shape = CircleShape, modifier = Modifier.weight(1f),
                        color = if (site.myRating == id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            label, modifier = Modifier.padding(vertical = 10.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            color = if (site.myRating == id) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
            Text(
                if (site.myScore() > 0) "综合分 ${site.myScore()}.0 · 自动按评分排序，跑路沉底" else "还没评，点优/良/差打一个，自动按评分排序",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("避雷标签", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RELAY_TAGS.forEach { (id, label) ->
                    Surface(
                        onClick = {
                            saveSite(site.copy(tags = if (id in site.tags) site.tags - id else site.tags + id))
                        },
                        shape = CircleShape,
                        color = if (id in site.tags) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            label, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            color = if (id in site.tags) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            Text("站子 key", style = MaterialTheme.typography.titleMedium)
            Text("官方 key 在「官方」页管，这里只管站子的。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            site.keys.forEach { key ->
                RelayKeyRow(
                    title = key.name.ifBlank { "没起名的 key" } + if (key.enabled) "" else "（停用）",
                    value = key.value, note = key.note,
                    onCopy = {
                        clipboard.setText(AnnotatedString(key.value))
                        toaster.show("key 已复制", type = ToastType.Success)
                    },
                    onEdit = { editingKey = key },
                    onDelete = { saveSite(site.copy(keys = site.keys.filter { it.id != key.id })) },
                )
            }
            if (site.keys.isEmpty()) Text(
                "还没有站子 key，添加一把放这里管。官方 key 去「官方」页。",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            editingKey?.let { key ->
                var keyName by remember(key.id) { mutableStateOf(key.name) }
                var keyValue by remember(key.id) { mutableStateOf(key.value) }
                var keyNote by remember(key.id) { mutableStateOf(key.note) }
                var keyEnabled by remember(key.id) { mutableStateOf(key.enabled) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (key.value.isBlank()) "添加 key" else "编辑 key", style = MaterialTheme.typography.titleSmall)
                    TextField(keyName, { keyName = it }, label = { Text("key 名字，如 主号/小号") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    TextField(keyValue, { keyValue = it }, label = { Text("key") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    TextField(keyNote, { keyNote = it }, label = { Text("备注") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("启用", modifier = Modifier.weight(1f))
                        androidx.compose.material3.Switch(checked = keyEnabled, onCheckedChange = { keyEnabled = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(modifier = Modifier.weight(1f), onClick = { editingKey = null }) { Text(stringResource(R.string.cancel)) }
                        Button(
                            colors = materialButtonColors(), modifier = Modifier.weight(1f),
                            onClick = {
                                if (keyValue.isBlank()) {
                                    toaster.show("key 不能为空", type = ToastType.Warning)
                                } else {
                                    val saved = key.copy(
                                        name = keyName.trim(), value = keyValue.trim(),
                                        note = keyNote.trim(), enabled = keyEnabled,
                                    )
                                    saveSite(
                                        site.copy(
                                            keys = if (site.keys.any { it.id == key.id }) {
                                                site.keys.map { if (it.id == key.id) saved else it }
                                            } else site.keys + saved
                                        )
                                    )
                                    editingKey = null
                                }
                            },
                        ) { Text("保存 key") }
                    }
                }
            }
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    editingKey = RelayKey(id = Uuid.random().toString(), addedAt = System.currentTimeMillis())
                },
            ) { Text("添加站子 key") }

            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    vm.updateSettings { latest ->
                        latest.copy(relaySites = latest.relaySites.filter { it.id != site.id })
                    }
                    navController.popBackStack()
                },
            ) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun RelayBalanceText(provider: ProviderSetting) {
    val result = rememberProviderQuota(provider)
    val quota = result?.getOrNull()
    Text(
        text = when {
            result == null -> "查询中…"
            quota == null -> "查不到"
            else -> when (quota) {
                is ProviderQuota.Balance -> quota.value
                is ProviderQuota.UsageLimits -> quota.windows.joinToString(" · ") {
                    "${it.usedPercent.toInt()}%"
                }
            }
        },
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun RelayKeyRow(
    title: String,
    value: String,
    note: String,
    onCopy: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    var shown by remember(value) { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (shown) value else maskRelayKey(value),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (note.isNotBlank()) Text(
                note, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = { shown = !shown }) { Text(if (shown) "藏" else "看") }
        TextButton(onClick = onCopy) { Text("复制") }
        if (onEdit != null) TextButton(onClick = onEdit) { Text("改") }
        if (onDelete != null) TextButton(onClick = onDelete) { Text("删") }
    }
}

private fun maskRelayKey(value: String): String =
    if (value.length <= 8) "••••" else "${value.take(4)}••••${value.takeLast(4)}"
