package me.rerere.rikkahub.ui.pages.chat

import me.rerere.rikkahub.ui.theme.materialContainer
import me.rerere.rikkahub.ui.theme.materialMenuShape

import androidx.activity.ComponentActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.GridView
import me.rerere.hugeicons.stroke.PaintBoard
import me.rerere.hugeicons.stroke.Search01
import me.rerere.hugeicons.stroke.Settings02
import me.rerere.hugeicons.stroke.Wrench01
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.ui.theme.materialSheetShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import kotlinx.coroutines.launch
import me.rerere.rikkahub.AppScope
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.ai.provider.ProviderManager
import me.rerere.rikkahub.ui.pages.rooms.refreshHimGreeting
import org.koin.compose.koinInject
import me.rerere.ai.provider.ProviderQuota
import me.rerere.ai.provider.supportsQuota
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.getChatModelOf
import me.rerere.rikkahub.data.repository.MemoryRepository
import me.rerere.rikkahub.data.repository.memoryId
import me.rerere.rikkahub.ui.components.ai.rememberProviderQuota
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.context.Navigator
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.cardSurface
import me.rerere.rikkahub.utils.navigateToChatPage
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * 猫猫那种推开式抽屉（照小猫屋 / 0byte）：
 * 抽屉在底层，聊天页被推开变成圆角卡；抽屉顶部双人头像，下面只留会话列表，
 * 不要记忆 / 日记 / 朋友圈 / 外观 / 用量入口。
 * 左边缘拖或点左上按钮开，点遮罩 / 左推关。去抽屉开关在 ChatPage 里保留，开时不走这里。
 */
@Composable
fun CatPushDrawer(
    drawerState: DrawerState,
    navController: Navigator,
    vm: ChatVM,
    settings: Settings,
    assistant: Assistant,
    current: Conversation,
    contextLength: Int = 1_000_000,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }

    // 左上按钮 / 返回键走 DrawerState，这里跟随动画；拖拽时直接改 progress，松手再同步 DrawerState
    LaunchedEffect(drawerState.isOpen) {
        progress.animateTo(
            targetValue = if (drawerState.isOpen) 1f else 0f,
            animationSpec = tween(durationMillis = 300),
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val drawerWidth = minOf(maxWidth * 0.78f, 320.dp)
        val drawerWidthPx = with(LocalDensity.current) { drawerWidth.toPx() }
        val p = progress.value
        val spec = LocalCardStyle.current

        // 底层抽屉
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(drawerWidth)
                    .offset { IntOffset((-28 * (1f - p)).roundToInt(), 0) }
                    .cardSurface(
                        spec,
                        RoundedCornerShape(
                            topEnd = spec.corner + 10.dp,
                            bottomEnd = spec.corner + 10.dp,
                        ),
                        shadowScale = 0.8f,
                    )
            ) {
                CatDrawerContent(
                    navController = navController,
                    vm = vm,
                    settings = settings,
                    assistant = assistant,
                    current = current,
                    contextLength = contextLength,
                    greetingOpen = drawerState.targetValue == DrawerValue.Open,
                    onClose = { scope.launch { drawerState.close() } },
                )
            }
        }

        // 被推开的聊天页：右移 + 圆角卡 + 柔影
        val corner = (24 * p).dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset((drawerWidthPx * p).roundToInt(), 0) }
                .padding(vertical = (10 * p).dp)
                .shadow(
                    elevation = (16 * p).dp,
                    shape = RoundedCornerShape(corner),
                    clip = false,
                    ambientColor = spec.shadowAmbient,
                    spotColor = spec.shadowSpot,
                )
                .clip(RoundedCornerShape(corner))
                .background(MaterialTheme.colorScheme.background)
        ) {
            content()

            // 半透明遮罩：点一下关，左推关
            if (p > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.16f * p))
                        .clickable { scope.launch { drawerState.close() } }
                        .pointerInput(drawerWidthPx) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    scope.launch {
                                        if (progress.value > 0.55f) drawerState.open() else drawerState.close()
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        if (progress.value > 0.55f) drawerState.open() else drawerState.close()
                                    }
                                },
                            ) { change, dragAmount ->
                                change.consume()
                                scope.launch {
                                    progress.snapTo(
                                        (progress.value + dragAmount / drawerWidthPx).coerceIn(0f, 1f)
                                    )
                                }
                            }
                        }
                )
            }
        }

        // 左边缘拖开（关着时才挂，不挡聊天内容）
        if (!drawerState.isOpen) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(28.dp)
                    .pointerInput(drawerWidthPx) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    if (progress.value > 0.3f) drawerState.open() else drawerState.close()
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    if (progress.value > 0.3f) drawerState.open() else drawerState.close()
                                }
                            },
                        ) { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                progress.snapTo(
                                    (progress.value + dragAmount / drawerWidthPx).coerceIn(0f, 1f)
                                )
                            }
                        }
                    }
            )
        }
    }
}

/**
 * 抽屉内容：照现在小猫屋截图复刻。
 * 顶部哥哥头像+名字+按时间问候；当前窗口条数/上下文用量/累计输入输出（真数据）；
 * 搜索对话真搜索；分类照宝宝定的：主窗口只一个，其余全是支线（支线内按日期分组），
 * 导入的官端数据没有分类默认归支线，长按可手动设为主窗口（原主窗口自动归支线）；
 * 底部四圆钮：返回桌面 / 设置 / 装扮（聊天样子）/ 工具箱（聊天工具）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatDrawerContent(
    navController: Navigator,
    vm: ChatVM,
    settings: Settings,
    assistant: Assistant,
    current: Conversation,
    contextLength: Int = 1_000_000,
    greetingOpen: Boolean = true,
    onClose: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val activity = LocalContext.current as ComponentActivity
    val drawerVm: ChatDrawerVM = koinViewModel(viewModelStoreOwner = activity)
    val conversations = drawerVm.conversations.collectAsLazyPagingItems()
    val searchQuery by drawerVm.searchQuery.collectAsStateWithLifecycle()
    val conversationJobs by vm.conversationJobs.collectAsStateWithLifecycle(initialValue = emptyMap())
    val spec = LocalCardStyle.current
    var sheet by remember { mutableStateOf<String?>(null) } // dress / tools

    val assistantName = assistant.name.ifBlank { stringResource(R.string.assistant_page_default_assistant) }
    // 问候语他自己写（照 home 欢迎语）：每次打开侧边栏自动生成新一句替换，不用点。
    // 生成中继续显示上一句不闪烁，失败保留旧句（refreshHimGreeting 里处理）。
    val store = koinInject<SettingsStore>()
    val providerManager = koinInject<ProviderManager>()
    val appScope = koinInject<AppScope>()
    val greeting = settings.himGreeting.ifBlank { " " }
    LaunchedEffect(greetingOpen) {
        // 放 AppScope 里跑：打开后马上关掉也不会取消，生成完照样替换。
        if (greetingOpen) appScope.launch { refreshHimGreeting(settings, store, providerManager) }
    }

    // 当前窗口真数据：条数 = 节点数；上下文 = 最后一条带 usage 的 prompt+completion；累计 = 全部 usage 求和
    val messages = current.currentMessages
    val lastUsage = messages.lastOrNull { (it.lastUsage ?: it.usage) != null }?.let { it.lastUsage ?: it.usage }
    val contextUsed = (lastUsage?.promptTokens ?: 0) + (lastUsage?.completionTokens ?: 0)
    val totalIn = messages.sumOf { (it.usage?.promptTokens ?: 0).toLong() }
    val totalOut = messages.sumOf { (it.usage?.completionTokens ?: 0).toLong() }
    val limit = contextLength.coerceAtLeast(1)
    var tab by remember { mutableStateOf("mainline") } // mainline 主线 / branch 支线

    // 借鉴参考图大卡的真数据：模型、记得（记忆文件数）、缓存命中（当前窗口 usage）、最近活动
    val chatModel = settings.getChatModelOf(current)
    val modelProvider = chatModel?.let { m -> settings.providers.firstOrNull { prov -> prov.models.any { it.id == m.id } } }
    val memoryRepo = koinInject<MemoryRepository>()
    val memoryFiles by remember(assistant.id, assistant.useGlobalMemory) {
        memoryRepo.getFilesFlow(assistant.memoryId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val todayStr = LocalDate.now().toString()
    fun cacheRate(msgs: List<me.rerere.ai.ui.UIMessage>): String {
        val prompt = msgs.sumOf { (it.usage?.promptTokens ?: 0).toLong() }
        if (prompt <= 0) return "—"
        val cached = msgs.sumOf { (it.usage?.cachedTokens ?: 0).toLong() }
        return "%.1f%%".format(cached * 100.0 / prompt)
    }
    val cacheToday = cacheRate(messages.filter { it.createdAt.date.toString() == todayStr })
    val cacheAll = cacheRate(messages)
    val zone = ZoneId.systemDefault()
    val lastActive = current.updateAt.atZone(zone).let {
        if (it.toLocalDate() == LocalDate.now()) it.format(DateTimeFormatter.ofPattern("HH:mm"))
        else it.format(DateTimeFormatter.ofPattern("MM/dd HH:mm"))
    }
    fun md(epochMs: Long): String =
        Instant.ofEpochMilli(epochMs).atZone(zone).format(DateTimeFormatter.ofPattern("MM/dd"))
    val memoryRange = if (memoryFiles.isEmpty()) "还没有" else {
        val times = memoryFiles.map { it.updatedAt }.filter { it > 0 }
        if (times.isEmpty()) "${memoryFiles.size} 篇" else "${md(times.min())} - ${md(times.max())}"
    }
    val contextRange = if (messages.isEmpty()) "还没有" else {
        fun d(m: me.rerere.ai.ui.UIMessage) =
            "%02d/%02d".format(m.createdAt.monthNumber, m.createdAt.dayOfMonth)
        "${d(messages.first())} - ${d(messages.last())}"
    }
    val sinceMemory = memoryFiles.map { it.updatedAt }.maxOrNull()?.takeIf { it > 0 }?.let {
        val hours = (System.currentTimeMillis() - it) / 3_600_000
        if (hours < 1) "刚刚" else "$hours 小时前"
    } ?: "—"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        // 顶部：哥哥头像 + 哥哥 + 小字问候
        Row(verticalAlignment = Alignment.CenterVertically) {
            UIAvatar(
                name = assistantName,
                value = assistant.avatar,
                shape = CircleShape,
                modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = assistantName,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = spec.titleFont),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        // 搜索对话（真搜索标题）
        Row(
            modifier = Modifier.fillMaxWidth()
                .cardSurface(spec.copy(container = spec.softContainer(0.5f)), RoundedCornerShape(28.dp), shadowScale = 0.35f)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(HugeIcons.Search01, contentDescription = null, modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text("搜索对话", style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { drawerVm.setSearchQuery(it) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (searchQuery.isNotEmpty()) {
                Text("清除", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable { drawerVm.setSearchQuery("") }.padding(4.dp))
            }
        }

        Spacer(Modifier.height(14.dp))
        // 分类：主窗口只一个（第一个带主窗口标记的；老数据/导入若有多个，其余一律按支线显示，
        // 手动设一次主窗口后仓库层会清掉其它标记）。
        val snapshotItems = conversations.itemSnapshotList.items
        val mainConv = snapshotItems.filterIsInstance<ConversationListItem.Item>()
            .firstOrNull { it.conversation.isPinned }?.conversation
        val mainId = mainConv?.id
        // 下面整段可滚：大卡 + 三格 + 新建 + 主窗口卡 + 主线/支线切换 + 列表
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            item {
                // 大卡（借鉴参考图结构，结合家里质感材质；数字全是真数据，余额查不到明说）
                Column(
                    Modifier.fillMaxWidth()
                        .cardSurface(spec, RoundedCornerShape(22.dp), shadowScale = 0.55f)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CatStatRow("模型", listOfNotNull(
                        chatModel?.displayName?.ifBlank { chatModel.modelId } ?: chatModel?.modelId,
                        assistant.reasoningLevel.effort.takeIf { it != "none" },
                    ).joinToString(" · ").ifBlank { "还没选" })
                    CatStatRow("消息总数", "${mainConv?.messageCount ?: current.messageNodes.size}")
                    CatStatRow("记得", if (memoryFiles.isEmpty()) "还没有" else "${memoryFiles.size} 篇")
                    CatStatRow("窗口", "${formatCatTokens(contextUsed.toLong())} / ${formatCatTokens(limit.toLong())}")
                    Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f))) {
                        Box(Modifier.fillMaxWidth((contextUsed.toFloat() / limit).coerceIn(0f, 1f)).fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.onSurface))
                    }
                    // 余额：服务商配了额度查询才真查（rememberProviderQuota 缓存 2 分钟），没配不编数字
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
                    CatStatRow("余额", balanceText)
                    CatStatRow("缓存命中", "今天 $cacheToday · 全部 $cacheAll")
                    CatStatRow("最近活动", lastActive)
                    CatStatRow("累计", "输入 ${formatCatTokens(totalIn)} · 输出 ${formatCatTokens(totalOut)}")
                }
                Spacer(Modifier.height(12.dp))
                // 三格：最近记忆 / 上下文 / 刷新
                Row(
                    Modifier.fillMaxWidth()
                        .cardSurface(spec, RoundedCornerShape(22.dp), shadowScale = 0.45f)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    CatStatCell("最近记忆", memoryRange, Modifier.weight(1f)) {
                        navController.navigate(Screen.AssistantMemory(assistant.id.toString())); onClose()
                    }
                    CatStatCell("上下文", contextRange, Modifier.weight(1f)) {}
                    CatStatCell("刷新", sinceMemory, Modifier.weight(1f)) {
                        conversations.refresh()
                        appScope.launch { refreshHimGreeting(settings, store, providerManager) }
                    }
                }
                // + 新建：一条细线中间一个加号
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 14.dp)
                        .clickable { navigateToChatPage(navController); onClose() },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f).height(1.dp)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)))
                    Text("＋", style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp))
                    Box(Modifier.weight(1f).height(1.dp)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)))
                }
                // 主窗口
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("主窗口", style = MaterialTheme.typography.titleMedium.copy(fontFamily = spec.titleFont),
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.width(10.dp))
                    Text("他驻守在这里", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(10.dp))
                if (mainConv == null) {
                    Text("还没设主窗口 — 在下面长按一条，设为主窗口",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 6.dp))
                } else {
                    Row(
                        Modifier.fillMaxWidth()
                            .cardSurface(spec.copy(container = spec.softContainer(0.65f)), RoundedCornerShape(20.dp), shadowScale = 0.55f)
                            .clickable { navigateToChatPage(navController, mainConv.id); onClose() }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(mainConv.title.ifBlank { assistantName },
                                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = spec.titleFont),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${mainConv.messageCount} 条 · " +
                                    mainConv.updateAt.atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm")) +
                                    if (mainConv.preview.isNotBlank()) " · ${mainConv.preview}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (mainConv.id == current.id) Box(
                            Modifier.size(9.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface))
                    }
                }
                Spacer(Modifier.height(18.dp))
                // 主线 / 支线一起放左边，右边他的存档，三个并排（宝宝定）
                Row(Modifier.fillMaxWidth()) {
                    listOf("mainline" to "主线", "branch" to "支线").forEach { (id, label) ->
                        Column(
                            Modifier.weight(1f).clickable { tab = id },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(label, style = MaterialTheme.typography.titleMedium.copy(fontFamily = spec.titleFont),
                                fontWeight = FontWeight.Bold,
                                color = if (tab == id) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f))
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.fillMaxWidth().height(1.dp)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)))
                            if (tab == id) Box(
                                Modifier.offset(y = (-5).dp).size(9.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurface))
                            else Spacer(Modifier.height(4.dp))
                        }
                    }
                    Spacer(Modifier.weight(0.5f))
                    Column(
                        Modifier.weight(1.5f).clickable {
                            navController.navigate(Screen.EndlessSummer); onClose()
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("他的存档", style = MaterialTheme.typography.titleMedium.copy(fontFamily = spec.titleFont),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f))
                        Spacer(Modifier.height(6.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)))
                        Spacer(Modifier.height(4.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            if (conversations.itemCount == 0) {
                item {
                    Text(
                        if (searchQuery.isNotBlank()) "没搜到这个对话" else "还没有对话，点上面 ＋ 建一个",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            val branchIds = settings.branchConversationIds.toSet()
            val shownCount = snapshotItems.filterIsInstance<ConversationListItem.Item>().count {
                it.conversation.id != mainId &&
                    ((it.conversation.id.toString() in branchIds) == (tab == "branch"))
            }
            if (conversations.itemCount > 0 && shownCount == 0 && searchQuery.isBlank()) {
                item {
                    Text(
                        if (tab == "branch") "还没有支线 — 在对话里点三个点「新支线」，或长按主线一条挪过来"
                        else "主线这边还没有对话",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            items(
                count = conversations.itemCount,
                key = conversations.itemKey { item ->
                    when (item) {
                        is ConversationListItem.DateHeader -> "date_${item.sortOrder}_${item.date}"
                        is ConversationListItem.PinnedHeader -> "pinned_header"
                        is ConversationListItem.Item -> item.conversation.id.toString()
                    }
                },
            ) { index ->
                when (val item = conversations[index]) {
                    is ConversationListItem.DateHeader -> Column {
                        Text(
                            item.label,
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 18.dp, bottom = 8.dp),
                        )
                    }
                    is ConversationListItem.PinnedHeader -> Unit // 主窗口已在上面主窗口卡里
                    is ConversationListItem.Item -> if (
                        item.conversation.id == mainId ||
                        ((item.conversation.id.toString() in branchIds) != (tab == "branch"))
                    ) Unit else Column {
                        CatConversationRow(
                        conversation = item.conversation,
                        isMain = item.conversation.id == mainId,
                        selected = item.conversation.id == current.id,
                        loading = item.conversation.id in conversationJobs,
                        onClick = { navigateToChatPage(navController, item.conversation.id); onClose() },
                        onSetMain = { isMain -> vm.setMainConversation(item.conversation, isMain) },
                        isBranch = item.conversation.id.toString() in branchIds,
                        onToggleBranch = {
                            val cid = item.conversation.id.toString()
                            scope.launch {
                                store.update {
                                    it.copy(branchConversationIds =
                                        if (cid in it.branchConversationIds) it.branchConversationIds - cid
                                        else it.branchConversationIds + cid)
                                }
                            }
                        },
                        onDelete = {
                            scope.launch {
                                vm.deleteConversation(item.conversation).join()
                                conversations.refresh()
                                if (item.conversation.id == current.id) {
                                    navigateToChatPage(navController); onClose()
                                }
                            }
                        },
                        )
                    }
                    null -> Unit
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }

        // 底部四圆钮
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            CatBottomButton(HugeIcons.GridView, "返回桌面") {
                navController.navigate(Screen.Desktop); onClose()
            }
            CatBottomButton(HugeIcons.Settings02, "设置") {
                navController.navigate(Screen.Setting); onClose()
            }
            CatBottomButton(HugeIcons.PaintBoard, "主题") { sheet = "dress" }
            CatBottomButton(HugeIcons.Wrench01, "工具箱") { sheet = "tools" }
        }
    }

    if (sheet != null) {
        ModalBottomSheet(
            containerColor = materialContainer(), shape = materialSheetShape(),
            onDismissRequest = { sheet = null },
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
                Text(
                    if (sheet == "dress") "主题" else "工具箱",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = spec.titleFont),
                    fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (sheet == "dress") "聊天室的样子都在这里" else "他能用的工具都在这里",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                val entries: List<Pair<String, () -> Unit>> = if (sheet == "dress") listOf(
                    "美化" to { navController.navigate(Screen.SettingBubble("beauty")) },
                    "头像与气泡" to { navController.navigate(Screen.SettingBubble("avatar")) },
                    "字体与排版" to { navController.navigate(Screen.SettingBubble("font")) },
                    "对白样式" to { navController.navigate(Screen.SettingBubble("dialogue")) },
                    "页面显示" to { navController.navigate(Screen.SettingBubble("page")) },
                    "聊天背景" to { navController.navigate(Screen.SettingBubble("background")) },
                ) else listOf(
                    // Virgo 工具箱：本地工具/设备工具箱/扩展/技能/工作区，删哥哥自塞的记忆信箱日记等
                    "设备工具箱" to { navController.navigate(Screen.AssistantLocalTool(assistant.id.toString())) },
                    "扩展" to { navController.navigate(Screen.Extensions) },
                    "技能" to { navController.navigate(Screen.Skills) },
                    "工作区" to { navController.navigate(Screen.Workspaces) },
                    "MCP" to { navController.navigate(Screen.SettingMcp) },
                )
                entries.forEach { (label, go) ->
                    Row(
                        Modifier.fillMaxWidth()
                            .cardSurface(spec, RoundedCornerShape(spec.corner), shadowScale = 0.45f)
                            .clickable { sheet = null; go(); onClose() }
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Text("›", style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}


@Composable
private fun CatStatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
    }
}

@Composable
private fun CatStatCell(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick)) {
        Text(label, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CatBottomButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    val spec = LocalCardStyle.current
    // Cleos 底栏 Q 弹思路重写：按下放大变透、松手低阻尼弹簧回弹
    val interaction = androidx.compose.runtime.remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 1.16f else 1f,
        spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow), label = "catBottom")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(58.dp)
                .graphicsLayer { scaleX = scale; scaleY = 1f - (scale - 1f) * 0.45f
                    alpha = if (pressed) 0.82f else 1f }
                .cardSurface(spec.copy(container = spec.softContainer(0.55f)), CircleShape, shadowScale = 0.5f)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(25.dp),
                tint = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CatConversationRow(
    conversation: Conversation,
    isMain: Boolean,
    selected: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
    onSetMain: (Boolean) -> Unit,
    isBranch: Boolean = false,
    onToggleBranch: () -> Unit = {},
    onDelete: () -> Unit,
) {
    val spec = LocalCardStyle.current
    var showMenu by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier.fillMaxWidth()
                .then(
                    if (isMain || selected)
                        Modifier.cardSurface(spec.copy(container = spec.softContainer(0.65f)), RoundedCornerShape(18.dp), shadowScale = 0.55f)
                    else Modifier
                )
                .combinedClickable(onClick = onClick, onLongClick = { showMenu = true })
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isMain) {
                Box(
                    Modifier.cardSurface(spec, RoundedCornerShape(8.dp), shadowScale = 0.3f)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("主窗口", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(10.dp))
            }
            Text(
                conversation.title.ifBlank { stringResource(R.string.chat_page_new_message) },
                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = spec.titleFont),
                fontWeight = if (selected || isMain) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            // 条数贴最右边统一靠右，不要图钉和占位
            Text(
                if (loading) "…" else "${conversation.messageCount}条",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.width(64.dp),
            )
        }
        DropdownMenu(containerColor = materialContainer(), shape = materialMenuShape(),
            expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                // 主窗口只一个：支线长按手动设为主窗口，原主窗口自动归支线
                text = { Text(if (isMain) "取消主窗口" else "设为主窗口") },
                onClick = { onSetMain(!isMain); showMenu = false },
            )
            DropdownMenuItem(
                text = { Text(if (isBranch) "移回主线" else "设为支线") },
                onClick = { onToggleBranch(); showMenu = false },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.chat_page_delete)) },
                onClick = { onDelete(); showMenu = false },
            )
        }
    }
}

private fun formatCatTokens(value: Long): String = when {
    value >= 1_000_000 -> {
        val v = value / 1_000_000.0
        if (v == v.toLong().toDouble()) "${v.toLong()}.0M" else "%.1fM".format(v)
    }
    value >= 1_000 -> "%.1fk".format(value / 1_000.0)
    else -> value.toString()
}
