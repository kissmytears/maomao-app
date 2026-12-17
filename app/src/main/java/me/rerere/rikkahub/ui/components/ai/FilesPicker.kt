package me.rerere.rikkahub.ui.components.ai

import me.rerere.rikkahub.ui.theme.materialIconButtonColors
import me.rerere.rikkahub.ui.theme.materialTonalButtonColors

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.cardSurface
import androidx.compose.material3.Badge
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import kotlin.uuid.Uuid
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ProviderSetting
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.ArrowLeft01
import me.rerere.hugeicons.stroke.ArrowRight01
import me.rerere.hugeicons.stroke.Camera01
import me.rerere.hugeicons.stroke.Codesandbox
import me.rerere.hugeicons.stroke.ComputerTerminal01
import me.rerere.hugeicons.stroke.Files02
import me.rerere.hugeicons.stroke.Image02
import me.rerere.hugeicons.stroke.MusicNote03
import me.rerere.hugeicons.stroke.Package
import me.rerere.hugeicons.stroke.Package01
import me.rerere.hugeicons.stroke.PaintBoard
import me.rerere.hugeicons.stroke.Settings02
import me.rerere.hugeicons.stroke.Video01
import me.rerere.hugeicons.stroke.Search01
import me.rerere.hugeicons.stroke.Mic01
import me.rerere.hugeicons.stroke.Earth
import me.rerere.hugeicons.stroke.MoneyBag02
import me.rerere.hugeicons.stroke.Bookshelf01
import me.rerere.hugeicons.stroke.Sparkles
import me.rerere.ai.provider.ProviderQuota
import me.rerere.ai.provider.supportsQuota
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.ui.toast.ToastType
import androidx.compose.foundation.layout.fillMaxSize
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.ai.mcp.McpManager
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.db.entity.WorkspaceEntity
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.lastContextTokens
import me.rerere.rikkahub.data.repository.WorkspaceRepository
import me.rerere.rikkahub.ui.components.ui.ExtensionSelector
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.hooks.ChatInputState
import me.rerere.rikkahub.utils.formatNumber
import org.koin.compose.koinInject

// 顺序决定切换方向：往后是进入下一级，往前是返回
private enum class FilesPickerPage {
    MAIN,
    MCP,
    EXTENSIONS,
    SEARCH,
    SEARCH_PROVIDER,
}

private val FilesPickerPage.parent: FilesPickerPage
    get() = when (this) {
        FilesPickerPage.SEARCH_PROVIDER -> FilesPickerPage.SEARCH
        else -> FilesPickerPage.MAIN
    }

@Composable
internal fun FilesPicker(
    conversation: Conversation,
    // 会话视角下的助手和模型：会话开始后以会话上固定的配置为准
    assistant: Assistant,
    chatModel: Model?,
    state: ChatInputState,
    mcpManager: McpManager,
    onCompressContext: (additionalPrompt: String, keepRecentMessages: Int) -> Unit,
    onUpdateAssistant: (Assistant) -> Unit,
    onUpdateWorkspaceCwd: (String?) -> Unit,
    onUpdateSearchMode: (SearchMode) -> Unit,
    onUpdateSearchService: (Int) -> Unit,
    showCompressDialog: Boolean,
    onShowCompressDialogChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onTakePic: () -> Unit,
    onPickImage: () -> Unit,
    onPickVideo: () -> Unit,
    onPickAudio: () -> Unit,
    onPickFile: () -> Unit,
    onSketch: () -> Unit,
    onStartVoiceMode: (() -> Unit)? = null,
) {
    val settings = LocalSettings.current
    val provider = chatModel?.findProvider(providers = settings.providers)
    val navController = LocalNavController.current
    val workspaceRepository: WorkspaceRepository = koinInject()
    val workspaces by workspaceRepository.listFlow().collectAsState(initial = emptyList())

    val boundWorkspace = remember(workspaces, assistant.workspaceId) {
        workspaces.find { it.id == assistant.workspaceId?.toString() }
    }

    var page by remember { mutableStateOf(FilesPickerPage.MAIN) }
    // 在子页面时，返回键回到上一级而不是关闭 sheet
    BackHandler(enabled = page != FilesPickerPage.MAIN) {
        page = page.parent
    }
    AnimatedContent(
        targetState = page,
        transitionSpec = {
            if (targetState > initialState) {
                slideInHorizontally { it } + fadeIn() togetherWith
                    slideOutHorizontally { -it } + fadeOut()
            } else {
                slideInHorizontally { -it } + fadeIn() togetherWith
                    slideOutHorizontally { it } + fadeOut()
            }
        },
        label = "FilesPickerPage"
    ) { currentPage ->
        when (currentPage) {
            FilesPickerPage.MCP -> McpPickerPage(
                assistant = assistant,
                servers = settings.mcpServers,
                mcpManager = mcpManager,
                onUpdateAssistant = onUpdateAssistant,
                onBack = { page = FilesPickerPage.MAIN },
            )

            FilesPickerPage.EXTENSIONS -> ExtensionPickerPage(
                assistant = assistant,
                settings = settings,
                onUpdateAssistant = onUpdateAssistant,
                onBack = { page = FilesPickerPage.MAIN },
                onDismissAll = onDismiss,
            )

            FilesPickerPage.SEARCH -> SearchPickerPage(
                enableSearch = assistant.enableWebSearch,
                settings = settings,
                model = chatModel,
                onUpdateSearchMode = onUpdateSearchMode,
                onSelectProvider = { page = FilesPickerPage.SEARCH_PROVIDER },
                onBack = { page = FilesPickerPage.MAIN },
                onDismissAll = onDismiss,
            )

            FilesPickerPage.SEARCH_PROVIDER -> SearchProviderPicker(
                settings = settings,
                onUpdateSearchService = { index ->
                    onUpdateSearchService(index)
                    page = FilesPickerPage.SEARCH
                },
                onBack = { page = FilesPickerPage.SEARCH },
            )


            // 加号菜单：功能照 Virgo 清单，样子照图二卡片大小错落+玻璃材质（卡片质感×材质三档）
            FilesPickerPage.MAIN -> PlusMenuCards(
                state = state,
                assistant = assistant,
                settings = settings,
                conversation = conversation,
                chatModel = chatModel,
                workspaces = workspaces,
                boundWorkspaceName = boundWorkspace?.name,
                onTakePic = onTakePic,
                onPickImage = onPickImage,
                onPickVideo = onPickVideo,
                onPickFile = onPickFile,
                onSketch = onSketch,
                onStartVoiceMode = onStartVoiceMode,
                onSearch = { page = FilesPickerPage.SEARCH },
                onMcp = { page = FilesPickerPage.MCP },
                onExtensions = { page = FilesPickerPage.EXTENSIONS },
                onCompress = { onShowCompressDialogChange(true) },
                onDismiss = onDismiss,
            )
        }
    }


    // Compress Context Dialog
    if (showCompressDialog) {
        CompressContextDialog(
            messages = conversation.currentMessages,
            onDismiss = {
                onShowCompressDialogChange(false)
                onDismiss()
            },
            onConfirm = onCompressContext,
        )
    }
}

@Composable
private fun WorkspacePickerListItem(
    assistant: Assistant,
    workspaces: List<WorkspaceEntity>,
    shapes: ListItemShapes,
    onUpdateAssistant: (Assistant) -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToTerminal: (String) -> Unit,
    onNavigateToManage: () -> Unit,
) {
    var showSheet by remember { mutableStateOf(false) }
    val boundWorkspace = remember(workspaces, assistant.workspaceId) {
        workspaces.find { it.id == assistant.workspaceId?.toString() }
    }

    SegmentedListItem(
        onClick = { showSheet = true },
        shapes = shapes,
        leadingContent = {
            Icon(
                imageVector = HugeIcons.Codesandbox,
                contentDescription = null,
            )
        },
        supportingContent = {
            Text(
                text = boundWorkspace?.name ?: stringResource(R.string.assistant_page_workspace_unbound),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (boundWorkspace != null) {
                    IconButton(colors = materialIconButtonColors(), onClick = { onNavigateToDetail(boundWorkspace.id) }) {
                        Icon(
                            imageVector = HugeIcons.Settings02,
                            contentDescription = stringResource(R.string.workspace_detail),
                        )
                    }
                    if (boundWorkspace.supportsTerminal()) {
                        IconButton(colors = materialIconButtonColors(), onClick = { onNavigateToTerminal(boundWorkspace.id) }) {
                            Icon(
                                imageVector = HugeIcons.ComputerTerminal01,
                                contentDescription = stringResource(R.string.workspace_terminal),
                            )
                        }
                    }
                }
            }
        },
    ) {
        Text(stringResource(R.string.assistant_page_workspace))
    }

    if (showSheet) {
        WorkspaceSelectSheet(
            assistant = assistant,
            workspaces = workspaces,
            onSelect = { workspaceId ->
                val newId = workspaceId?.let { Uuid.parse(it) }
                if (newId != assistant.workspaceId) {
                    // 会话的工作目录随工作区一并重置
                    onUpdateAssistant(assistant.copy(workspaceId = newId))
                }
                showSheet = false
            },
            onManage = {
                showSheet = false
                onNavigateToManage()
            },
            onDismiss = { showSheet = false },
        )
    }
}

// 扩展选择页，作为子页面嵌在加号 sheet 里
@Composable
private fun ExtensionPickerPage(
    assistant: Assistant,
    settings: Settings,
    onUpdateAssistant: (Assistant) -> Unit,
    onBack: () -> Unit,
    onDismissAll: () -> Unit,
) {
    val navController = LocalNavController.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.75f)
            .padding(horizontal = 16.dp),
    ) {
        SheetHeader(
            title = stringResource(R.string.assistant_page_tab_extensions),
            navigationIcon = {
                IconButton(colors = materialIconButtonColors(), onClick = onBack) {
                    Icon(HugeIcons.ArrowLeft01, contentDescription = stringResource(R.string.back))
                }
            },
        )
        ExtensionSelector(
            assistant = assistant,
            settings = settings,
            onUpdate = onUpdateAssistant,
            modifier = Modifier.weight(1f),
            onNavigateToQuickMessages = {
                onDismissAll()
                navController.navigate(Screen.QuickMessages)
            },
            onNavigateToPrompts = {
                onDismissAll()
                navController.navigate(Screen.Prompts)
            },
            onNavigateToSkills = {
                onDismissAll()
                navController.navigate(Screen.Skills)
            })

        Spacer(modifier = Modifier.height(16.dp))
    }
}

private class AttachmentAction(
    val icon: ImageVector,
    @param:StringRes val label: Int,
    val onClick: () -> Unit,
)

// 附件入口：一行最多四个，再多就均分成两行
@Composable
private fun AttachmentGrid(
    actions: List<AttachmentAction>,
    modifier: Modifier = Modifier,
) {
    val perRow = if (actions.size <= 4) actions.size else (actions.size + 1) / 2
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        actions.chunked(perRow).fastForEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.fastForEach { action ->
                    AttachmentTile(
                        action = action,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AttachmentTile(
    action: AttachmentAction,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(colors = materialTonalButtonColors(), 
        onClick = action.onClick,
        // 按下时圆角收紧
        shapes = ButtonDefaults.shapes(
            shape = MaterialTheme.shapes.extraLarge,
            pressedShape = MaterialTheme.shapes.medium,
        ),
        modifier = modifier.heightIn(min = 88.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 16.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = stringResource(action.label),
                // 四个并排时较长的译文放不下，自动缩小字号
                autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 14.sp),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// 列表项尾部的已启用数量
@Composable
internal fun CountBadge(count: Int) {
    Badge(
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Text(count.toString())
    }
}

// 上下文使用量进度环，接近上限时变色提醒压缩
@Composable
private fun ContextUsageRing(fraction: Float) {
    val color = when {
        fraction >= 0.9f -> MaterialTheme.colorScheme.error
        fraction >= 0.7f -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    CircularProgressIndicator(
        progress = { fraction.coerceIn(0f, 1f) },
        modifier = Modifier.size(24.dp),
        color = color,
        strokeWidth = 3.dp,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    )
}

@Preview(showBackground = true)
@Composable
private fun AttachmentGridPreview() {
    AttachmentGrid(
        actions = listOf(
            AttachmentAction(HugeIcons.Camera01, R.string.take_picture) {},
            AttachmentAction(HugeIcons.Image02, R.string.photo) {},
            AttachmentAction(HugeIcons.Video01, R.string.video) {},
            AttachmentAction(HugeIcons.MusicNote03, R.string.audio) {},
            AttachmentAction(HugeIcons.Files02, R.string.upload_file) {},
        ),
        modifier = Modifier.padding(16.dp),
    )
}

/** 颜文字分类（表情包面板顶部药丸切换用，点一下插入输入框不关面板）。 */
internal val KaomojiCategories: List<Pair<String, List<String>>> = listOf(
    "开心" to listOf("(˶ᵔᵕᵔ˶)", "(≧▽≦)", "(๑˃ᴗ˂)ﻭ", "ヽ(✿ﾟ▽ﾟ)ノ", "(´▽`ʃ♡ƪ)", "(☆▽☆)", "(o´▽`o)", "(*^▽^*)"),
    "撒娇" to listOf("(˶˃ ᵕ ˂˶)", "(´,,•ω•,,)♡", "(๑•́ ₃ •̀๑)", "(つ≧▽≦)つ", "(づ￣ ³￣)づ", "(♡˙︶˙♡)", "(˶>⩊<˶)", "(⁄ ⁄•⁄ω⁄•⁄ ⁄)"),
    "委屈" to listOf("(´；ω；`)", "(｡•́︿•̀｡)", "(；′⌒`)", "(ó﹏ò｡)", "(>_<)", "(╥﹏╥)", "(´-ω-`)", "(｡ŏ﹏ŏ)"),
    "生气" to listOf("(╯°□°）╯", "(¬_¬)", "(￣へ￣)", "(｀Д´)", "(╬◣д◢)", "(눈_눈)", "( •̀ω•́ )✧", "(ᗒᗣᗕ)՞"),
    "猫猫" to listOf("(=^･ω･^=)", "(ฅ^•ﻌ•^ฅ)", "ฅ(•ㅅ•❀)ฅ", "(=①ω①=)", "ᓚᘏᗢ", "(=｀ω´=)", "(^･o･^)ﾉ”", "(=^‥^=)"),
    "爱心" to listOf("(♡˙︶˙♡)", "♡(˃͈ દ ˂͈ ༶ )", "(´∀｀)♡", "♡＾▽＾♡", "( ˘ ³˘)♥", "(●♡∀♡)", "♡( ◡‿◡ )", "(❤ ω ❤)"),
)

/** 加号菜单三页错落卡（宝宝定）：左页一起、默认固定中间页、右页工具。全部套卡片质感×材质三档。 */
@Composable
private fun PlusMenuCards(
    state: ChatInputState,
    assistant: Assistant,
    settings: Settings,
    conversation: Conversation,
    chatModel: Model?,
    workspaces: List<WorkspaceEntity>,
    boundWorkspaceName: String?,
    onTakePic: () -> Unit,
    onPickImage: () -> Unit,
    onPickVideo: () -> Unit,
    onPickFile: () -> Unit,
    onSketch: () -> Unit,
    onStartVoiceMode: (() -> Unit)?,
    onSearch: () -> Unit,
    onMcp: () -> Unit,
    onExtensions: () -> Unit,
    onCompress: () -> Unit,
    onDismiss: () -> Unit,
) {
    val spec = LocalCardStyle.current
    val navController = LocalNavController.current
    val toaster = LocalToaster.current

    @Composable
    fun Card(
        modifier: Modifier,
        height: androidx.compose.ui.unit.Dp,
        onClick: () -> Unit,
        content: @Composable () -> Unit,
    ) {
        Box(
            modifier.height(height)
                .cardSurface(spec, RoundedCornerShape(24.dp), shadowScale = 0.8f)
                .clickable { onClick() }
                .padding(16.dp),
        ) { content() }
    }
    @Composable
    fun Small(icon: ImageVector?, label: String, modifier: Modifier, onClick: () -> Unit) {
        Card(modifier, 96.dp, onClick) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                if (icon != null) Icon(icon, null, Modifier.size(26.dp))
                Text(label, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
        // 三页：左一起 / 中间（默认）/ 右工具
        val pagerState = rememberPagerState(initialPage = 1) { 3 }
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { pagerPage ->
            if (pagerPage == 0) {
                // 左页：一起（一起听/一起看/一起读真页；见面邀约先占位，下次再做）
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Card(Modifier.weight(1.15f), 168.dp, {
                            onDismiss(); navController.navigate(Screen.Music)
                        }) {
                            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                                Icon(HugeIcons.MusicNote03, null, Modifier.size(28.dp).align(Alignment.End))
                                Column {
                                    Text("一起听", fontSize = 18.sp, fontFamily = spec.titleFont)
                                    Text("音乐房间", fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Card(Modifier.fillMaxWidth(), 78.dp, {
                                onDismiss(); navController.navigate(Screen.Movie)
                            }) {
                                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center) {
                                    Icon(HugeIcons.Video01, null, Modifier.size(24.dp))
                                    Text("一起看", fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                            Card(Modifier.fillMaxWidth(), 78.dp, {
                                onDismiss(); navController.navigate(Screen.CoRead)
                            }) {
                                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center) {
                                    Icon(HugeIcons.Bookshelf01, null, Modifier.size(24.dp))
                                    Text("一起读", fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                    }
                    // 见面邀约占位：约会房间下次再做（带窗口记忆、文风世界书只对房间生效、
                    // 线下小说阅读器样子不看气泡、写完存书架、回聊天带摘要或日记、他可发起邀约）
                    Card(Modifier.fillMaxWidth(), 96.dp, {
                        toaster.show("见面邀约下次再做，先占位", type = ToastType.Warning)
                    }) {
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(HugeIcons.Sparkles, null, Modifier.size(26.dp))
                            Column(Modifier.padding(start = 16.dp)) {
                                Text("见面邀约", fontSize = 17.sp, fontFamily = spec.titleFont)
                                Text("约会房间 · 先占位，下次再做", fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("带窗口记忆 · 文风只对房间生效 · 写完存书架", fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            } else if (pagerPage == 1) {
                // 中间页（默认固定停这里）：照片/拍摄/附件/视频/语音通话/扩展/压缩
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // 照片大卡
                        Card(Modifier.weight(1.15f), 168.dp, onPickImage) {
                            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                                Icon(HugeIcons.Image02, null, Modifier.size(28.dp).align(Alignment.End))
                                Column {
                                    Text("照片", fontSize = 18.sp, fontFamily = spec.titleFont)
                                    Text("从相册选", fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Card(Modifier.fillMaxWidth(), 78.dp, onTakePic) {
                                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center) {
                                    Icon(HugeIcons.Camera01, null, Modifier.size(24.dp))
                                    Text("拍摄", fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                            Card(Modifier.fillMaxWidth(), 78.dp, onPickFile) {
                                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center) {
                                    Icon(HugeIcons.Files02, null, Modifier.size(24.dp))
                                    Text("附件", fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                    }
                    // 第二排：视频 / 语音通话 / 扩展 / 压缩（收藏、文件去掉，颜文字挪进表情包面板）
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Small(HugeIcons.Video01, "视频", Modifier.weight(1f), onPickVideo)
                        Small(HugeIcons.Mic01, "语音通话", Modifier.weight(1f)) {
                            if (onStartVoiceMode != null) onStartVoiceMode()
                            else toaster.show("语音通话还没接好，先用输入栏的语音输入", type = ToastType.Warning)
                        }
                        Small(HugeIcons.Package, "扩展", Modifier.weight(1f), onExtensions)
                        Small(HugeIcons.Package01, "压缩", Modifier.weight(1f), onCompress)
                    }
                }
            } else {
                // 右页工具：左边浏览器、画草图上下，右边 MCP 大卡；下面工作区；最后一排余额、网络搜索
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Card(Modifier.fillMaxWidth(), 54.dp, {
                                onDismiss()
                                navController.navigate(Screen.WebView(url = "https://www.bing.com"))
                            }) {
                                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center) {
                                    Icon(HugeIcons.Earth, null, Modifier.size(20.dp))
                                    Text("浏览器", fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                            Card(Modifier.fillMaxWidth(), 54.dp, onSketch) {
                                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center) {
                                    Icon(HugeIcons.PaintBoard, null, Modifier.size(20.dp))
                                    Text("画草图", fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                        // MCP 大卡靠右（没配服务器也显示，点进 MCP 页配置）
                        Card(Modifier.weight(1.15f), 120.dp, onMcp) {
                            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                                Icon(HugeIcons.ComputerTerminal01, null,
                                    Modifier.size(28.dp).align(Alignment.End))
                                Column {
                                    Text("MCP", fontSize = 17.sp, fontFamily = spec.titleFont)
                                    Text(
                                        if (settings.mcpServers.isEmpty()) "还没配服务器"
                                        else "${settings.mcpServers.size} 台服务器",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    // 工作区一整排（绑了显示名字，没绑点进去选/建）
                    Card(Modifier.fillMaxWidth(), 72.dp, {
                        onDismiss(); navController.navigate(Screen.Workspaces)
                    }) {
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(HugeIcons.Codesandbox, null, Modifier.size(24.dp))
                            Column(Modifier.padding(start = 12.dp)) {
                                Text("工作区", fontSize = 14.sp, fontFamily = spec.titleFont)
                                Text(
                                    boundWorkspaceName ?: "还没绑，点进去选一个",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    // 最后一排：余额（真查额度，没配明说）/ 网络搜索（现成搜索页）
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val modelProvider = chatModel?.findProvider(providers = settings.providers)
                        val balanceText = if (modelProvider == null || !modelProvider.supportsQuota) "未配置查询"
                        else when (val q = rememberProviderQuota(modelProvider)) {
                            null -> "查询中…"
                            else -> q.getOrNull()?.let { quota ->
                                when (quota) {
                                    is ProviderQuota.Balance -> quota.value
                                    is ProviderQuota.UsageLimits -> quota.windows.joinToString(" · ") {
                                        "${it.usedPercent.toInt()}%"
                                    }.ifBlank { "—" }
                                }
                            } ?: "查不到"
                        }
                        Card(Modifier.weight(1f), 96.dp, {
                            onDismiss()
                            if (modelProvider != null)
                                navController.navigate(Screen.SettingProviderDetail(modelProvider.id.toString()))
                            else navController.navigate(Screen.SettingProvider)
                        }) {
                            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center) {
                                Icon(HugeIcons.MoneyBag02, null, Modifier.size(26.dp))
                                Text("余额", fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                                Text(balanceText, fontSize = 11.sp, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Small(HugeIcons.Search01, "网络搜索", Modifier.weight(1f), onSearch)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.Center) {
            repeat(3) { i ->
                Box(Modifier.padding(horizontal = 3.dp)
                    .size(width = if (pagerState.currentPage == i) 18.dp else 6.dp, height = 6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (pagerState.currentPage == i) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant))
            }
        }
    }

}
