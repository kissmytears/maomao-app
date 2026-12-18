package me.rerere.rikkahub.ui.pages.chat

import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.Popup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import me.rerere.rikkahub.ui.theme.materialContainer
import me.rerere.rikkahub.ui.theme.materialDialogShape
import me.rerere.rikkahub.ui.theme.materialIconButtonColors
import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors
import me.rerere.rikkahub.ui.theme.materialSheetShape
import me.rerere.rikkahub.ui.theme.materialTextButtonColors

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowDpSize
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.ui.components.RikkaConfirmDialog
import me.rerere.ui.toast.ToastType
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ProviderSetting
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.ArrowLeft01
import me.rerere.hugeicons.stroke.Delete01
import me.rerere.hugeicons.stroke.LeftToRightListBullet
import me.rerere.hugeicons.stroke.Menu03
import me.rerere.hugeicons.stroke.MessageAdd01
import me.rerere.hugeicons.stroke.MoreVertical
import me.rerere.hugeicons.stroke.Share04
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.ChatScrollMode
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.datastore.getSelectedASRProvider
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.data.repository.WorkspaceRepository
import me.rerere.rikkahub.service.BackgroundShellStatus
import me.rerere.rikkahub.service.ChatError
import me.rerere.rikkahub.service.ChatService
import me.rerere.rikkahub.service.SessionActivity
import me.rerere.rikkahub.ui.components.ai.BackgroundTasksSheet
import me.rerere.rikkahub.ui.components.ai.ChatAttachmentPickerActions
import me.rerere.rikkahub.ui.components.ai.ChatInput
import me.rerere.rikkahub.ui.components.ai.ChatChromeIconView
import me.rerere.rikkahub.ui.components.ai.ChatTopBarCapsule
import me.rerere.rikkahub.ui.components.ai.topBarButtonSurface
import me.rerere.rikkahub.ui.components.ai.topBarIconButtonColors
import me.rerere.rikkahub.ui.components.ai.FloatingEffect
import me.rerere.rikkahub.ui.components.ai.FloatingEffectsOverlay
import me.rerere.rikkahub.ui.components.ai.chatInputHaze
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import me.rerere.rikkahub.ui.theme.cardSurface
import me.rerere.rikkahub.ui.theme.CardTexture
import me.rerere.rikkahub.ui.components.ai.CompressContextDialog
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.components.ai.FilesPicker
import me.rerere.rikkahub.ui.components.ai.SearchMode
import me.rerere.rikkahub.ui.components.ai.completion.WorkspaceCompletionProvider
import me.rerere.rikkahub.ui.components.ai.rememberChatAttachmentPickerActions
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.context.Navigator
import me.rerere.rikkahub.ui.hooks.ChatInputState
import me.rerere.rikkahub.ui.hooks.EditStateContent
import me.rerere.rikkahub.ui.hooks.useEditState
import me.rerere.rikkahub.ui.pages.home.isHomeTwoPane
import me.rerere.rikkahub.utils.base64Decode
import me.rerere.rikkahub.utils.navigateToChatPage
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf
import kotlin.uuid.Uuid

@Composable
fun ChatPage(id: Uuid, text: String?, files: List<Uri>, nodeId: Uuid? = null, assistantId: Uuid? = null, autoVoice: Boolean = false) {
    val vm: ChatVM = koinViewModel(
        parameters = {
            parametersOf(id.toString(), assistantId?.toString())
        }
    )
    val navController = LocalNavController.current
    val scope = rememberCoroutineScope()

    val setting by vm.settings.collectAsStateWithLifecycle()
    val conversation by vm.conversation.collectAsStateWithLifecycle()
    val loadingJob by vm.conversationJob.collectAsStateWithLifecycle()
    val processingStatus by vm.processingStatus.collectAsStateWithLifecycle()
    val currentChatModel by vm.currentChatModel.collectAsStateWithLifecycle()
    val assistant by vm.assistant.collectAsStateWithLifecycle()
    val errors by vm.errors.collectAsStateWithLifecycle()

    // 新会话发出第一条消息前，跟随抽屉当前选中的文件夹（#2133）
    val drawerVm: ChatDrawerVM = koinViewModel(viewModelStoreOwner = LocalContext.current as ComponentActivity)
    val selectedFolderId by drawerVm.selectedFolderId.collectAsStateWithLifecycle()
    // IM 模式没有抽屉，新会话不归入任何文件夹
    val imMode = navController.isImMode
    LaunchedEffect(selectedFolderId, imMode) {
        vm.updateDraftFolder(if (imMode) null else selectedFolderId)
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val softwareKeyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // Handle back press when drawer is open
    // IM 模式不显示抽屉：从打开的抽屉进设置再开启 IM 模式时，恢复出的抽屉状态仍是打开的，不能拦截返回
    BackHandler(enabled = !imMode && drawerState.isOpen) {
        scope.launch {
            drawerState.close()
        }
    }

    // Clear input focus so popup transitions cannot reopen the keyboard.
    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) {
            focusManager.clearFocus(force = true)
            softwareKeyboardController?.hide()
        }
    }

    val windowAdaptiveInfo = currentWindowDpSize()
    val isBigScreen =
        windowAdaptiveInfo.width > windowAdaptiveInfo.height && windowAdaptiveInfo.width >= 1100.dp

    // 进入大屏（永久抽屉）模式时重置抽屉状态为关闭，
    // 避免从横屏旋转回竖屏后，模态抽屉残留为打开状态且无法关闭（#1304）
    LaunchedEffect(isBigScreen) {
        if (isBigScreen && drawerState.isOpen) {
            drawerState.close()
        }
    }

    val startVoiceMode = rememberVoiceModeStarter(vm, setting)

    // 来电接听自动开麦：等模型就绪再启动现有语音模式（没录音权限时
    // rememberVoiceModeStarter 内部会弹授权；ASR 没配好会 toast 明说）
    LaunchedEffect(autoVoice, id) {
        if (!autoVoice) return@LaunchedEffect
        withTimeoutOrNull(8_000) {
            snapshotFlow { vm.currentChatModel.value }.first { it != null }
        }
        startVoiceMode()
    }

    val inputState = vm.inputState

    // 处理传入的 files 和 text 参数，和草稿的先后由 VM 决定
    LaunchedEffect(files, text) {
        vm.applyIncomingContent(files, text?.base64Decode())
    }

    val chatListState = rememberLazyListState()
    LaunchedEffect(nodeId, conversation.messageNodes.size) {
        if (!vm.chatListInitialized && conversation.messageNodes.isNotEmpty()) {
            if (nodeId != null) {
                val index = conversation.messageNodes.indexOfFirst { it.id == nodeId }
                if (index >= 0) {
                    chatListState.scrollToItem(index)
                }
            } else {
                chatListState.requestScrollToItem(conversation.currentMessages.size + 5)
            }
            vm.chatListInitialized = true
        }
    }

    when {
        // IM 模式下聊天页是从 Home 推进来的二级页面，不带抽屉；宽屏时它在首页右侧，不需要返回按钮
        imMode -> {
            ChatPageContent(
                onStartVoiceMode = startVoiceMode,
                inputState = inputState,
                loadingJob = loadingJob,
                processingStatus = processingStatus,
                setting = setting,
                conversation = conversation,
                drawerState = drawerState,
                navController = navController,
                vm = vm,
                chatListState = chatListState,
                assistant = assistant,
                currentChatModel = currentChatModel,
                bigScreen = isHomeTwoPane(),
                imMode = true,
                errors = errors,
                onDismissError = { vm.dismissError(it) },
                onClearAllErrors = { vm.clearAllErrors() },
            )
        }

        // 去抽屉：不带侧边抽屉，左上角头像点进设置、长按扇形切换（TopBar 里接）
        setting.hideDrawer -> {
            ChatPageContent(
                onStartVoiceMode = startVoiceMode,
                inputState = inputState,
                loadingJob = loadingJob,
                processingStatus = processingStatus,
                setting = setting,
                conversation = conversation,
                drawerState = drawerState,
                navController = navController,
                vm = vm,
                chatListState = chatListState,
                assistant = assistant,
                currentChatModel = currentChatModel,
                bigScreen = false,
                errors = errors,
                onDismissError = { vm.dismissError(it) },
                onClearAllErrors = { vm.clearAllErrors() },
            )
        }

        isBigScreen -> {
            PermanentNavigationDrawer(
                drawerContent = {
                    CatDrawerContent(
                        navController = navController,
                        current = conversation,
                        vm = vm,
                        settings = setting,
                        assistant = assistant,
                        contextLength = currentChatModel?.contextLength ?: 1_000_000,
                    )
                }
            ) {
                ChatPageContent(
                    onStartVoiceMode = startVoiceMode,
                    inputState = inputState,
                    loadingJob = loadingJob,
                    processingStatus = processingStatus,
                    setting = setting,
                    conversation = conversation,
                    drawerState = drawerState,
                    navController = navController,
                    vm = vm,
                    chatListState = chatListState,
                    assistant = assistant,
                    currentChatModel = currentChatModel,
                    bigScreen = true,
                    errors = errors,
                    onDismissError = { vm.dismissError(it) },
                    onClearAllErrors = { vm.clearAllErrors() },
                )
            }
        }

        else -> {
            // 猫猫推开式抽屉：抽屉在底层，聊天页推开变圆角卡，顶双人头像、只留会话列表
            CatPushDrawer(
                drawerState = drawerState,
                navController = navController,
                current = conversation,
                vm = vm,
                settings = setting,
                assistant = assistant,
                contextLength = currentChatModel?.contextLength ?: 1_000_000,
            ) {
                ChatPageContent(
                    onStartVoiceMode = startVoiceMode,
                    inputState = inputState,
                    loadingJob = loadingJob,
                    processingStatus = processingStatus,
                    setting = setting,
                    conversation = conversation,
                    drawerState = drawerState,
                    navController = navController,
                    vm = vm,
                    chatListState = chatListState,
                    assistant = assistant,
                    currentChatModel = currentChatModel,
                    bigScreen = false,
                    errors = errors,
                    onDismissError = { vm.dismissError(it) },
                    onClearAllErrors = { vm.clearAllErrors() },
                )
            }
            BackHandler(drawerState.isOpen) {
                scope.launch { drawerState.close() }
            }
        }
    }
}

@Composable
private fun ChatPageContent(
    onStartVoiceMode: () -> Unit,
    inputState: ChatInputState,
    loadingJob: Job?,
    processingStatus: String? = null,
    setting: Settings,
    bigScreen: Boolean,
    imMode: Boolean = false,
    conversation: Conversation,
    drawerState: DrawerState,
    navController: Navigator,
    vm: ChatVM,
    chatListState: LazyListState,
    assistant: Assistant,
    currentChatModel: Model?,
    errors: List<ChatError>,
    onDismissError: (Uuid) -> Unit,
    onClearAllErrors: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    val workspaceRepository: WorkspaceRepository = koinInject()
    val sessionActivity by vm.sessionActivity.collectAsStateWithLifecycle()

    var previewMode by rememberSaveable { mutableStateOf(false) }
    val selectionState = rememberChatSelectionState()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val hazeState = rememberHazeState()
    var showFilesSheet by remember { mutableStateOf(false) }
    val attachmentPickerActions = rememberChatAttachmentPickerActions(
        inputState = inputState,
        setting = setting,
        onAttachmentAdded = { showFilesSheet = false },
    )
    val allowAudioVideoAttachments =
        currentChatModel?.findProvider(setting.providers) is ProviderSetting.Google

    val completionProviders = remember(assistant.workspaceId, conversation.workspaceCwd, workspaceRepository) {
        assistant.workspaceId?.let { workspaceId ->
            listOf(
                WorkspaceCompletionProvider(
                    workspaceId = workspaceId.toString(),
                    repository = workspaceRepository,
                    currentCwd = conversation.workspaceCwd,
                )
            )
        }.orEmpty()
    }

    // 列表滚到标题栏下面时才显示胶囊背景，空页面或在顶部时按钮直接浮在背景上
    // 概览页有自己的列表，切过去后跟着它判断
    val previewListState = rememberLazyListState()
    val chatScrollAnchor = remember(setting.displaySetting.chatScrollMode) {
        ChatScrollAnchorState(followReply = setting.displaySetting.chatScrollMode == ChatScrollMode.FOLLOW_REPLY)
    }
    val listScrolledUnderTopBar by remember(chatListState, previewListState) {
        derivedStateOf {
            if (previewMode) previewListState.canScrollBackward else chatListState.canScrollBackward
        }
    }

    TTSAutoPlay(vm = vm, setting = setting, conversation = conversation)

    BackHandler(previewMode) {
        previewMode = false
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        AssistantBackground(setting = setting, modifier = Modifier.hazeSource(hazeState))
        // 漂浮特效氛围层：在背景之上、消息之下，不挡触摸
        FloatingEffectsOverlay(
            effects = FloatingEffect.parse(setting.displaySetting.floatingEffects),
            density = setting.displaySetting.floatingDensity,
            speed = setting.displaySetting.floatingSpeed,
        )
        Scaffold(
            topBar = {
                TopBar(
                    settings = setting,
                    assistant = assistant,
                    chatModel = currentChatModel,
                    conversation = conversation,
                    bigScreen = bigScreen,
                    drawerState = drawerState,
                    onBack = if (imMode && !bigScreen) navController::popBackStack else null,
                    hazeState = hazeState,
                    showCapsuleBackground = listScrolledUnderTopBar,
                    onNewChat = {
                        navigateToChatPage(navController)
                    },
                    onShowOverview = {
                        selectionState.selecting = false
                        previewMode = true
                    },
                    onExport = {
                        // 跟消息上的分享一样进入多选，默认全选，用户可以再挑
                        previewMode = false
                        selectionState.start(conversation.messageNodes.map { it.id })
                    },
                    onDelete = {
                        showDeleteConfirm = true
                    },
                    onUpdateTitle = {
                        vm.updateTitle(it)
                    }
                )
            },
            bottomBar = {
                val messageQueue by vm.messageQueue.collectAsStateWithLifecycle()
                val voiceState by vm.voiceSession.state.collectAsStateWithLifecycle()
                val backgroundTasks by vm.backgroundTasks.collectAsStateWithLifecycle()
                var showBackgroundTasks by remember { mutableStateOf(false) }
                if (showBackgroundTasks) {
                    BackgroundTasksSheet(
                        tasks = backgroundTasks,
                        onStop = vm::stopBackgroundTask,
                        onDismiss = { showBackgroundTasks = false },
                    )
                }
                ChatInput(
                    onStartVoiceMode = onStartVoiceMode,
                    voiceState = voiceState,
                    onStopVoiceMode = vm.voiceSession::stop,
                    state = inputState,
                    messageQueue = messageQueue,
                    onRemoveQueuedMessage = vm::removeQueuedMessage,
                    onBeginEditQueuedMessage = vm::beginEditQueuedMessage,
                    onFinishEditQueuedMessage = vm::finishEditQueuedMessage,
                    onResumeMessageQueue = vm::resumeMessageQueue,
                    runningBackgroundTasks = backgroundTasks.count { it.status == BackgroundShellStatus.RUNNING },
                    onShowBackgroundTasks = { showBackgroundTasks = true },
                    loading = loadingJob != null,
                    settings = setting,
                    assistant = assistant,
                    chatModel = currentChatModel,
                    hazeState = hazeState,
                    completionProviders = completionProviders,
                    onCancelClick = {
                        vm.stopGeneration()
                    },
                    onSendClick = {
                        if (currentChatModel == null) {
                            toaster.show("请先选择模型", type = ToastType.Error)
                            return@ChatInput
                        }
                        if (inputState.isEditing()) {
                            vm.handleMessageEdit(
                                parts = inputState.getContents(),
                                messageId = inputState.editingMessage!!,
                            )
                        } else {
                            chatScrollAnchor.anchorNextUserMessage(conversation.messageNodes)
                            vm.handleMessageSend(inputState.getContents())
                        }
                        inputState.clearInput()
                    },
                    onLongSendClick = {
                        if (inputState.isEditing()) {
                            vm.handleMessageEdit(
                                parts = inputState.getContents(),
                                messageId = inputState.editingMessage!!,
                            )
                        } else {
                            chatScrollAnchor.anchorNextUserMessage(conversation.messageNodes)
                            vm.handleMessageSend(content = inputState.getContents(), answer = false)
                        }
                        inputState.clearInput()
                    },
                    onUpdateChatModel = vm::setChatModel,
                    onUpdateAssistant = vm::updateAssistant,
                    onMoreClick = {
                        showFilesSheet = true
                    },
                )
            },
            containerColor = Color.Transparent,
        ) { innerPadding ->
            ChatList(
                innerPadding = innerPadding,
                conversation = conversation,
                state = chatListState,
                previewListState = previewListState,
                selectionState = selectionState,
                scrollAnchor = chatScrollAnchor,
                loading = loadingJob != null,
                compressing = sessionActivity == SessionActivity.Compressing,
                processingStatus = processingStatus,
                previewMode = previewMode,
                onPreviewModeChange = { previewMode = it },
                settings = setting,
                hazeState = hazeState,
                errors = errors,
                onDismissError = onDismissError,
                onClearAllErrors = onClearAllErrors,
                onRegenerate = {
                    chatScrollAnchor.anchorTurnOf(conversation.messageNodes, it.id)
                    vm.regenerateAtMessage(it)
                },
                onEdit = {
                    inputState.editingMessage = it.id
                    inputState.setContents(it.parts)
                },
                onForkMessage = {
                    scope.launch {
                        val fork = vm.forkMessage(message = it)
                        navigateToChatPage(navController, chatId = fork.id)
                    }
                },
                onDelete = {
                    if (loadingJob != null) {
                        vm.showDeleteBlockedWhileGeneratingError()
                    } else {
                        vm.deleteMessage(it)
                    }
                },
                onUpdateMessage = { newNode ->
                    vm.selectMessageNode(newNode.id, newNode.selectIndex)
                },
                onRecallEntryForgotten = { text ->
                    vm.forgetRecallEntry(text)
                },
                onClickSuggestion = { suggestion ->
                    inputState.exitEditing()
                    inputState.setMessageText(suggestion)
                },
                onTranslate = { message, locale ->
                    vm.translateMessage(message, locale)
                },
                onClearTranslation = { message ->
                    vm.clearTranslationField(message.id)
                },
                onJumpToMessage = { index ->
                    previewMode = false
                    scope.launch {
                        chatListState.requestScrollToItem(index)
                    }
                },
                onToolApproval = { toolCallId, approved, reason ->
                    vm.handleToolApproval(toolCallId, approved, reason)
                },
                onToolAnswer = { toolCallId, answer ->
                    vm.handleToolAnswer(toolCallId, answer)
                },
                onToggleFavorite = { node ->
                    vm.toggleMessageFavorite(node)
                },
                onConversationSystemPromptChange = { newPrompt ->
                    vm.updateConversationSystemPrompt(newPrompt)
                },
            )
        }

        RikkaConfirmDialog(
            show = showDeleteConfirm,
            title = stringResource(R.string.confirm_delete),
            confirmText = stringResource(R.string.delete),
            dismissText = stringResource(R.string.cancel),
            onConfirm = {
                showDeleteConfirm = false
                scope.launch {
                    vm.deleteConversation(conversation).join()
                    // IM 模式删完回到会话列表，经典模式开一个新会话
                    if (imMode) navController.popBackStack() else navigateToChatPage(navController)
                }
            },
            onDismiss = { showDeleteConfirm = false },
            text = { Text(stringResource(R.string.chat_page_delete_conversation_confirm)) },
        )

        if (showFilesSheet) {
            ChatFilesPickerSheet(
                inputState = inputState,
                setting = setting,
                conversation = conversation,
                assistant = assistant,
                chatModel = currentChatModel,
                vm = vm,
                attachmentPickerActions = attachmentPickerActions,
                onStartVoiceMode = onStartVoiceMode,
                onDismiss = { showFilesSheet = false },
            )
        }
    }
}

@Composable
private fun ChatFilesPickerSheet(
    inputState: ChatInputState,
    setting: Settings,
    conversation: Conversation,
    assistant: Assistant,
    chatModel: Model?,
    vm: ChatVM,
    attachmentPickerActions: ChatAttachmentPickerActions,
    onStartVoiceMode: () -> Unit,
    onDismiss: () -> Unit,
) {
    val voiceState by vm.voiceSession.state.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var showCompressDialog by remember { mutableStateOf(false) }

    fun dismissAll() {
        showCompressDialog = false
        onDismiss()
    }

    val filesSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    ModalBottomSheet(containerColor = materialContainer(), shape = materialSheetShape(), 
        sheetState = filesSheetState,
        onDismissRequest = { dismissAll() },
    ) {
        FilesPicker(
            conversation = conversation,
            state = inputState,
            assistant = assistant,
            chatModel = chatModel,
            mcpManager = vm.mcpManager,
            onCompressContext = vm::handleCompressContext,
            onUpdateAssistant = vm::updateAssistant,
            onUpdateWorkspaceCwd = vm::updateWorkspaceCwd,
            onUpdateSearchMode = { mode ->
                vm.updateSearch(
                    enableWebSearch = mode == SearchMode.LOCAL,
                    builtInSearch = mode == SearchMode.BUILT_IN,
                )
            },
            onUpdateSearchService = { index ->
                vm.updateSettings { it.copy(searchServiceSelected = index) }
            },
            showCompressDialog = showCompressDialog,
            onShowCompressDialogChange = { showCompressDialog = it },
            onDismiss = { dismissAll() },
            onTakePic = attachmentPickerActions.onTakePicture,
            onPickImage = attachmentPickerActions.onPickImage,
            onPickVideo = attachmentPickerActions.onPickVideo,
            onPickAudio = attachmentPickerActions.onPickAudio,
            onPickFile = attachmentPickerActions.onPickFile,
            onSketch = attachmentPickerActions.onSketch,
            onStartVoiceMode = if (
                setting.getSelectedASRProvider()?.supportsServerVadVoiceMode == true &&
                voiceState.phase == VoicePhase.Off
            ) {
                {
                    dismissAll()
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onStartVoiceMode()
                }
            } else null,
        )
    }
}

@Composable
private fun TopBar(
    settings: Settings,
    assistant: Assistant,
    chatModel: Model?,
    conversation: Conversation,
    drawerState: DrawerState,
    bigScreen: Boolean,
    onBack: (() -> Unit)?,
    hazeState: HazeState,
    showCapsuleBackground: Boolean,
    onNewChat: () -> Unit,
    onShowOverview: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onUpdateTitle: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    val titleState = useEditState<String> {
        onUpdateTitle(it)
    }
    var showFanSwitch by remember { mutableStateOf(false) }
    var showLuggage by remember { mutableStateOf(false) }
    // 换窗口先开行李箱选带走多少条；空窗口没行李，直接开
    val openNewChat: () -> Unit = {
        if (conversation.messageNodes.isEmpty()) onNewChat() else showLuggage = true
    }
    val navController = LocalNavController.current
    if (showFanSwitch) {
        AssistantFanSwitch(
            settings = settings,
            current = assistant,
            onDismiss = { showFanSwitch = false },
            onPick = { picked ->
                showFanSwitch = false
                navController.navigate(Screen.Chat(
                    id = Uuid.random().toString(),
                    assistantId = picked.id.toString(),
                ))
            },
        )
    }

    if (showLuggage) {
        val luggageService = koinInject<ChatService>()
        CompressContextDialog(
            messages = conversation.currentMessages,
            switchWindow = true,
            onDismiss = { showLuggage = false },
            onSkipCarry = onNewChat,
            onConfirm = { prompt, carry ->
                scope.launch {
                    runCatching {
                        luggageService.carryToNewWindow(conversation.id, prompt, carry)
                    }.onSuccess { newWindow ->
                        navigateToChatPage(navController, chatId = newWindow.id)
                    }.onFailure {
                        toaster.show("行李没带成，还在这个窗口", type = ToastType.Warning)
                    }
                }
            },
        )
    }

    // 顶栏两种（宝宝定）：显示他的头像 / 显示双人头像；右边只有一个按钮（图标可选，菜单含新对话）
    val ds = settings.displaySetting
    val himName = assistant.name.ifBlank { stringResource(R.string.assistant_page_default_assistant) }
    val myName = ds.userNickname.ifBlank { "宝宝" }
    val hisRemark = when (ds.topBarHisRemarkMode) {
        "custom" -> ds.topBarHisRemarkCustom.ifBlank { himName }
        "him" -> ds.topBarHimRemark.ifBlank { himName }
        else -> himName
    }
    val doubleRemark = when (ds.topBarDoubleRemarkMode) {
        "tietie" -> "和${himName}贴贴"
        "date" -> "和${himName}约会"
        "custom" -> ds.topBarDoubleRemarkCustom
        "hidden" -> ""
        else -> "$myName & $himName"
    }
    val editTitleWarning = stringResource(R.string.chat_page_edit_title_warning)
    val openDrawerOrSettings: () -> Unit = {
        if (settings.hideDrawer) navController.navigate(Screen.Setting)
        else scope.launch { drawerState.open() }
    }
    // 胶囊只给双人头像（宝宝定）：他的头像模式永远不套胶囊背景
    val showDoubleCapsule = ds.topBarMode == "double" && ds.topBarCard
    val chatService = koinInject<ChatService>()
    val menuNewBranch: () -> Unit = {
        val lastId = conversation.messageNodes.lastOrNull()?.id
        if (lastId != null) scope.launch {
            runCatching { chatService.forkConversationAtMessage(conversation.id, lastId) }
                .onSuccess { fork -> navigateToChatPage(navController, chatId = fork.id) }
                .onFailure { toaster.show("支线没开成", type = ToastType.Warning) }
        }
    }
    val menuSetMain: () -> Unit = {
        scope.launch {
            chatService.setConversationMain(conversation.id, !conversation.isPinned)
            toaster.show(
                if (!conversation.isPinned) "设为主窗口了，他驻守在这里" else "取消主窗口了",
                type = ToastType.Success,
            )
        }
    }
    val skin = LocalCardStyle.current
    if (skin.texture == CardTexture.LILAC_LETTER && onBack == null && !bigScreen) {
        // 丁香信笺 = Virgo 的紧凑顶栏（ModCompactTopBar 布局重写）：
        // 行高 42、左右 12 上下 5、间距 8；左边一枚胶囊放他的头像 30 + 细竖线 16 + ⋯（18 图标 30 圆）；
        // 右边一条通栏胶囊写标题 13sp Medium 82% 墨色；没有侧栏按钮，抽屉靠左边缘右滑（或点头像）。
        val pill = RoundedCornerShape(50)
        val solid = skin.copy(container = skin.container.copy(alpha = maxOf(skin.container.alpha, 0.94f)))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp).height(42.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.height(40.dp).cardSurface(solid, pill, shadowScale = 0.6f)
                    .padding(start = 5.dp, end = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                UIAvatar(
                    name = himName, value = assistant.avatar,
                    modifier = Modifier.size(30.dp).clip(CircleShape).combinedClickable(
                        onClick = openDrawerOrSettings,
                        onLongClick = { showFanSwitch = true },
                    ),
                )
                Box(
                    Modifier.padding(horizontal = 6.dp).width(1.dp).height(16.dp)
                        .background(skin.inkSub.copy(alpha = 0.5f))
                )
                ChatPageMenu(
                    iconId = ds.topBarRightIcon,
                    compact = true,
                    enabled = conversation.messageNodes.isNotEmpty(),
                    isMainWindow = conversation.isPinned,
                    onNewChat = openNewChat,
                    onNewBranch = menuNewBranch,
                    onSetMainWindow = menuSetMain,
                    onShowOverview = onShowOverview,
                    onExport = onExport,
                    onDelete = onDelete,
                    onEndlessSummer = { navController.navigate(Screen.EndlessSummer) },
                )
            }
            Box(
                modifier = Modifier.weight(1f).height(40.dp)
                    .cardSurface(solid, pill, shadowScale = 0.6f)
                    .combinedClickable(
                        onClick = {
                            if (conversation.messageNodes.isNotEmpty()) titleState.open(conversation.title)
                            else toaster.show(editTitleWarning, type = ToastType.Warning)
                        },
                        onLongClick = { showFanSwitch = true },
                    )
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    conversation.title.ifBlank { hisRemark },
                    fontSize = 13.sp, fontWeight = FontWeight.Medium,
                    color = skin.ink.copy(alpha = 0.82f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    } else Box(Modifier.fillMaxWidth()) {
        if (!showDoubleCapsule) {
            // 没有胶囊时：底部模糊整条（顶栏身下化开的雾面）
            // 只留模糊、不叠半透明白（原来 container×0.45 + 玻璃 tint 正是顶栏发白的白雾）
            Surface(
                modifier = Modifier.fillMaxWidth().height(92.dp)
                    .chatInputHaze(hazeState, ds, Color.Transparent, RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)),
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                color = Color.Transparent,
                content = {},
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 左边：返回 / 抽屉入口。他的头像靠左显示时头像本身就是入口
            if (onBack != null) {
                ChatTopBarCapsule(hazeState, ds, false, modifier = Modifier.topBarButtonSurface()) {
                    IconButton(colors = topBarIconButtonColors(), onClick = onBack) {
                        Icon(HugeIcons.ArrowLeft01, stringResource(R.string.back))
                    }
                }
            } else if (!bigScreen) {
                ChatTopBarCapsule(hazeState, ds, false, modifier = Modifier.topBarButtonSurface()) {
                    IconButton(colors = topBarIconButtonColors(), onClick = openDrawerOrSettings) {
                        Icon(HugeIcons.Menu03, stringResource(R.string.chat_page_open_conversation_list))
                    }
                }
            }
            // 中间：头像与备注（点按改会话标题，长按头像扇形换人）
            Box(Modifier.weight(1f), contentAlignment = if (ds.topBarMode == "his" && ds.topBarHisPosition == "left") Alignment.CenterStart else Alignment.Center) {
                val centerContent: @Composable () -> Unit = {
                    when {
                        ds.topBarMode == "double" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (ds.topBarDoubleStyle == "xintiao") {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    UIAvatar(name = himName, value = assistant.avatar, modifier = Modifier.size(30.dp))
                                    // 心跳：两个头像分开，中间一条心跳线
                                    ChatChromeIconView("heartbeat", size = 34.dp)
                                    UIAvatar(name = myName, value = ds.userAvatar, modifier = Modifier.size(30.dp))
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.Center) {
                                    UIAvatar(name = himName, value = assistant.avatar,
                                        modifier = Modifier.size(30.dp).offset(x = 7.dp))
                                    UIAvatar(name = myName, value = ds.userAvatar,
                                        modifier = Modifier.size(30.dp).offset(x = (-7).dp))
                                }
                            }
                            if (doubleRemark.isNotBlank()) Text(
                                doubleRemark, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        ds.topBarHisPosition == "hidden" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(conversation.title.ifBlank { stringResource(R.string.chat_page_new_chat) },
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium)
                        }
                        ds.topBarHisPosition == "center" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            UIAvatar(name = himName, value = assistant.avatar, modifier = Modifier.size(30.dp))
                            Text(hisRemark, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium)
                        }
                        else -> Row(verticalAlignment = Alignment.CenterVertically) {
                            // show 显示 / left 靠左：头像在左，备注在右
                            UIAvatar(name = himName, value = assistant.avatar, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(hisRemark, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium)
                                if (chatModel != null) Text(
                                    chatModel.displayName,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    color = LocalContentColor.current.copy(0.65f),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                )
                            }
                        }
                    }
                }
                val clickable = Modifier.combinedClickable(
                    onClick = {
                        if (conversation.messageNodes.isNotEmpty()) titleState.open(conversation.title)
                        else toaster.show(editTitleWarning, type = ToastType.Warning)
                    },
                    onLongClick = { showFanSwitch = true },
                )
                if (showDoubleCapsule) {
                    ChatTopBarCapsule(hazeState, ds, showCapsuleBackground, modifier = clickable) {
                        Box(Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) { centerContent() }
                    }
                } else {
                    Box(clickable.padding(horizontal = 6.dp, vertical = 2.dp)) { centerContent() }
                }
            }
            // 右边只有一个按钮
            ChatTopBarCapsule(hazeState, ds, false, modifier = Modifier.topBarButtonSurface()) {
                ChatPageMenu(
                    iconId = ds.topBarRightIcon,
                    enabled = conversation.messageNodes.isNotEmpty(),
                    isMainWindow = conversation.isPinned,
                    onNewChat = openNewChat,
                    onNewBranch = menuNewBranch,
                    onSetMainWindow = menuSetMain,
                    onShowOverview = onShowOverview,
                    onExport = onExport,
                    onDelete = onDelete,
                    onEndlessSummer = { navController.navigate(Screen.EndlessSummer) },
                )
            }
        }
    }
    titleState.EditStateContent { title, onUpdate ->
        AlertDialog(containerColor = materialContainer(), shape = materialDialogShape(), 
            onDismissRequest = {
                titleState.dismiss()
            },
            title = {
                Text(stringResource(R.string.chat_page_edit_title))
            },
            text = {
                OutlinedTextField(colors = materialOutlinedTextFieldColors(), 
                    value = title,
                    onValueChange = onUpdate,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(colors = materialTextButtonColors(), 
                    onClick = {
                        titleState.confirm()
                    }
                ) {
                    Text(stringResource(R.string.chat_page_save))
                }
            },
            dismissButton = {
                TextButton(colors = materialTextButtonColors(), 
                    onClick = {
                        titleState.dismiss()
                    }
                ) {
                    Text(stringResource(R.string.chat_page_cancel))
                }
            }
        )
    }
}

// 顶栏右侧三点弹窗：照宝宝截图一整块圆角卡，行间无分割线，图标+文字，材质套三档
@Composable
private fun ChatPageMenu(
    iconId: String = "dots",
    compact: Boolean = false,
    enabled: Boolean,
    isMainWindow: Boolean = false,
    onNewChat: () -> Unit = {},
    onNewBranch: () -> Unit = {},
    onSetMainWindow: () -> Unit = {},
    onShowOverview: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onEndlessSummer: () -> Unit = {},
) {
    var expanded by remember { mutableStateOf(false) }

    @Composable
    fun MenuRow(
        text: String,
        icon: ImageVector,
        destructive: Boolean = false,
        rowEnabled: Boolean = true,
        onClick: () -> Unit,
    ) {
        val color = when {
            destructive -> MaterialTheme.colorScheme.error
            !rowEnabled -> LocalContentColor.current.copy(alpha = 0.38f)
            else -> LocalContentColor.current
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = rowEnabled) {
                    expanded = false
                    onClick()
                }
                .padding(horizontal = 22.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(16.dp))
            Text(text, color = color, style = MaterialTheme.typography.bodyLarge)
        }
    }

    Box {
        if (compact) {
            // Virgo：30 圆里一个横向 ⋯（18），自己画三点，不依赖图标库
            val ink = LocalCardStyle.current.ink
            Box(
                Modifier.size(30.dp).clip(CircleShape).clickable { expanded = true },
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.Canvas(Modifier.size(18.dp)) {
                    val r = 1.7.dp.toPx()
                    val cy = size.height / 2f
                    listOf(0.2f, 0.5f, 0.8f).forEach { fx ->
                        drawCircle(ink, r, androidx.compose.ui.geometry.Offset(size.width * fx, cy))
                    }
                }
            }
        } else IconButton(colors = topBarIconButtonColors(), onClick = { expanded = true }) {
            ChatChromeIconView(iconId, size = 22.dp)
        }
        if (expanded) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, 140),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true),
            ) {
                // 一整块：单张圆角卡包全部行，无分组、无分割线，底色/阴影随材质三档
                Surface(
                    modifier = Modifier.width(280.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = materialContainer(),
                    shadowElevation = 12.dp,
                    tonalElevation = 2.dp,
                ) {
                    Column(Modifier.padding(vertical = 10.dp)) {
                        MenuRow("新对话", HugeIcons.MessageAdd01, onClick = onNewChat)
                        MenuRow("新支线", HugeIcons.LeftToRightListBullet, rowEnabled = enabled, onClick = onNewBranch)
                        MenuRow(
                            if (isMainWindow) "取消主窗口" else "设为主窗口",
                            HugeIcons.Menu03,
                            onClick = onSetMainWindow,
                        )
                        MenuRow("他的存档", HugeIcons.LeftToRightListBullet, onClick = onEndlessSummer)
                        MenuRow(stringResource(R.string.chat_page_conversation_map), HugeIcons.LeftToRightListBullet, rowEnabled = enabled, onClick = onShowOverview)
                        MenuRow(stringResource(R.string.export_title), HugeIcons.Share04, rowEnabled = enabled, onClick = onExport)
                        MenuRow(stringResource(R.string.delete), HugeIcons.Delete01, destructive = true, rowEnabled = enabled, onClick = onDelete)
                    }
                }
            }
        }
    }
}

/**
 * 长按左上角头像的扇形切换：助手卡片扇形展开，点一张切过去
 * （先更新现在陪你的是，再打开他最近的对话，没有就新建）。
 * 手指滑选+震动是骨架简化：先点选，真机再细调手势。
 */
@Composable
private fun AssistantFanSwitch(
    settings: Settings,
    current: Assistant,
    onDismiss: () -> Unit,
    onPick: (Assistant) -> Unit,
) {
    val store = koinInject<SettingsStore>()
    val repo = koinInject<ConversationRepository>()
    val navController = LocalNavController.current
    val scope = rememberCoroutineScope()
    Dialog(onDismissRequest = onDismiss) {
        Box(Modifier.fillMaxWidth().height(320.dp), contentAlignment = Alignment.BottomCenter) {
            val assistants = settings.assistants.take(7)
            assistants.forEachIndexed { index, item ->
                val center = (assistants.size - 1) / 2f
                val angle = (index - center) * 16f
                val xOff = ((index - center) * 52).toInt()
                val yOff = (kotlin.math.abs(index - center) * 14).toInt()
                Surface(
                    modifier = Modifier
                        .offset { IntOffset(xOff * 3, -yOff * 3) }
                        .rotate(angle)
                        .width(84.dp)
                        .combinedClickable(onClick = {
                            scope.launch {
                                store.update { it.copy(assistantId = item.id) }
                                val recent = runCatching {
                                    repo.getRecentConversations(item.id, 1).firstOrNull()
                                }.getOrNull()
                                onDismiss()
                                if (recent != null) {
                                    navController.navigate(Screen.Chat(recent.id.toString()))
                                } else {
                                    onPick(item)
                                }
                            }
                        }),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                    tonalElevation = if (item.id == current.id) 8.dp else 2.dp,
                    shadowElevation = 6.dp,
                ) {
                    Column(
                        Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        UIAvatar(name = item.name, value = item.avatar,
                            modifier = Modifier.size(40.dp))
                        Text(item.name.ifBlank { "助手" }, maxLines = 1,
                            style = MaterialTheme.typography.labelMedium)
                        if (item.id == current.id) {
                            Text("当前", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
