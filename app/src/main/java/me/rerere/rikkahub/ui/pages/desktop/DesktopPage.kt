package me.rerere.rikkahub.ui.pages.desktop

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import me.rerere.rikkahub.IM_MODE_PREFERENCE
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.context.Navigator
import me.rerere.rikkahub.ui.hooks.readBooleanPreference
import me.rerere.rikkahub.ui.hooks.readStringPreference
import me.rerere.rikkahub.ui.pages.chat.AssistantBackground
import me.rerere.rikkahub.utils.getActivity
import me.rerere.rikkahub.utils.navigateToChatPage
import java.util.Calendar
import kotlin.math.sqrt
import kotlin.uuid.Uuid

// ---------- 配色：照网页版小猫屋桌面（kissmytears/maomao-desktop index.html 的 :root 和装扮默认值） ----------
private val Lace = Color(0xFFFDF7F8) // --lace 蕾丝白底
private val Pink = Color(0xFFE8A7B8) // --pink
private val Rose2 = Color(0xFFF4CBD6) // --rose2
private val IconMain = Color(0xFF6B7280) // 装扮默认「图标主色」
private val LabelColor = Color(0xFF4B4F57) // 装扮默认「标题字色」
private val WidgetSub = Color(0xFFA97C8C) // .lkw .dt 日期色
private val BubbleBg = Color(0xFFFBE7EE) // 猫猫说气泡底
private val BubbleLine = Color(0xFFE8B9C7) // 猫猫说气泡描边
private val BubbleText = Color(0xFF7A5563)
private val TileDot = Color(0x47787C84) // rgba(120,124,132,.28) 贴纸底上的小圆点
private val WidgetDot = Color(0x3D787C84) // rgba(120,124,132,.24)
private val TileShadow = Color(0x293C4048) // rgba(60,64,72,.16)
private val DockShadow = Color(0x42BA788E) // rgba(186,120,142,.26)

/** 本次进程里是否已经从桌面进过聊天：「启动时新建会话」只在第一次进聊天时生效 */
private var openedChatThisProcess = false

/**
 * 小猫屋：桌面。打开 App 的第一页，所有页面的栈底。
 *
 * 照网页版：蕾丝白底 + 两团柔粉光晕 + 粉色小圆点壁纸，白底圆点「贴纸」图标 4 列，
 * 上面一条「哥哥说」和时间、日历两个小组件，底部一条圆角 Dock。
 * 当前助手设了聊天背景（图片或动态渐变）时，桌面直接用它当壁纸。
 */
@Composable
fun DesktopPage() {
    val navController = LocalNavController.current
    val settings = LocalSettings.current
    val context = LocalContext.current
    val assistant = settings.getCurrentAssistant()

    LightSystemBars()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Lace)
    ) {
        // 图标尺寸跟着屏幕走：clamp(48px, min(14.8vw, 8.6vh), 58px)
        val icon: Dp = minOf(maxWidth * 0.148f, maxHeight * 0.086f).coerceIn(48.dp, 58.dp)
        val dockHeight = icon * 1.24f + 12.dp
        val dockGap = icon * 0.18f

        LaceWallpaper(dotSpacing = icon * 0.4f, modifier = Modifier.fillMaxSize())
        // 复用 App 已有的背景设置：当前助手的聊天背景（没设就什么都不画，露出蕾丝白壁纸）
        AssistantBackground(setting = settings, modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = dockHeight + dockGap + 24.dp),
            verticalArrangement = Arrangement.spacedBy(icon * 0.3f),
        ) {
            HeSaysWidget(
                icon = icon,
                assistantName = assistant.name,
                avatar = { size ->
                    UIAvatar(
                        name = assistant.name.ifBlank { "哥哥" },
                        value = assistant.avatar,
                        shape = CircleShape,
                        modifier = Modifier.size(size),
                    )
                },
                nickname = settings.displaySetting.userNickname,
                onClick = { openChatFromDesktop(context, navController) },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(icon * 0.24f),
            ) {
                ClockWidget(icon = icon, modifier = Modifier.weight(1f))
                CalendarWidget(icon = icon, modifier = Modifier.weight(1f))
            }

            // 图标网格：4 列，散着排；常用的在下面 Dock 里，不在桌面重复放
            Row(modifier = Modifier.fillMaxWidth()) {
                DesktopApp(
                    label = "MCP",
                    imageVector = DesktopIcons.Plug,
                    icon = icon,
                    modifier = Modifier.weight(1f),
                    onClick = { navController.navigate(Screen.SettingMcp) { launchSingleTop = true } },
                )
                Spacer(Modifier.weight(3f))
            }
        }

        Dock(
            icon = icon,
            height = dockHeight,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = dockGap, start = 14.dp, end = 14.dp)
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
        ) {
            DesktopApp(
                label = "聊天",
                imageVector = DesktopIcons.Chat,
                icon = icon,
                inDock = true,
                modifier = Modifier.weight(1f),
                onClick = { openChatFromDesktop(context, navController) },
            )
            DesktopApp(
                label = "收藏",
                imageVector = DesktopIcons.Star,
                icon = icon,
                inDock = true,
                modifier = Modifier.weight(1f),
                onClick = { navController.navigate(Screen.Favorite) { launchSingleTop = true } },
            )
            DesktopApp(
                label = "统计",
                imageVector = DesktopIcons.Chart,
                icon = icon,
                inDock = true,
                modifier = Modifier.weight(1f),
                onClick = { navController.navigate(Screen.Stats) { launchSingleTop = true } },
            )
            DesktopApp(
                label = "设置",
                imageVector = DesktopIcons.Gear,
                icon = icon,
                inDock = true,
                modifier = Modifier.weight(1f),
                onClick = { navController.navigate(Screen.Setting) { launchSingleTop = true } },
            )
        }
    }
}

/**
 * 桌面上的「聊天」：进当前/最近的对话。
 * 经典模式：本次打开 App 第一次进聊天且开着「启动时新建会话」就开新的，否则接着上次那个；
 * IM 模式：有上次的会话就压在会话列表上打开，没有就只进会话列表。
 */
private fun openChatFromDesktop(context: Context, navController: Navigator) {
    val last = context.readStringPreference("lastConversationId")
        ?.let { runCatching { Uuid.parse(it) }.getOrNull() }
    if (context.readBooleanPreference(IM_MODE_PREFERENCE, false)) {
        if (last != null) navigateToChatPage(navController, chatId = last) else navController.navigateToImHome()
        openedChatThisProcess = true
        return
    }
    val newOnStart = context.readBooleanPreference("create_new_conversation_on_start", true)
    val id = if (last == null || (newOnStart && !openedChatThisProcess)) Uuid.random() else last
    openedChatThisProcess = true
    navigateToChatPage(navController, chatId = id)
}

/** 桌面底色是浅的：深色模式下也把状态栏/导航栏图标换成深色，离开桌面时还原 */
@Composable
private fun LightSystemBars() {
    val view = LocalView.current
    val activity = view.context.getActivity() ?: return
    DisposableEffect(view, activity) {
        val controller = WindowCompat.getInsetsController(activity.window, view)
        val previousStatus = controller.isAppearanceLightStatusBars
        val previousNavigation = controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightStatusBars = true
        controller.isAppearanceLightNavigationBars = true
        onDispose {
            controller.isAppearanceLightStatusBars = previousStatus
            controller.isAppearanceLightNavigationBars = previousNavigation
        }
    }
}

// ---------- 壁纸 ----------

/** 蕾丝白上两团柔粉光晕（18% 12%、86% 78%），再铺一层粉色小圆点 */
@Composable
private fun LaceWallpaper(dotSpacing: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.drawBehind {
            drawGlow(center = Offset(size.width * 0.18f, size.height * 0.12f), stop = 0.34f, alpha = 0.22f)
            drawGlow(center = Offset(size.width * 0.86f, size.height * 0.78f), stop = 0.36f, alpha = 0.18f)
            // radial-gradient(circle, rgba(232,167,184,.22) 1.2px, transparent 1.7px)，整层 opacity .5
            drawDots(spacing = dotSpacing.toPx(), radius = 1.45.dp.toPx(), color = Pink.copy(alpha = 0.11f))
        }
    )
}

/** CSS 的 radial-gradient(circle at x y, color, transparent stop%)：半径按到最远角的距离算 */
private fun DrawScope.drawGlow(center: Offset, stop: Float, alpha: Float) {
    val dx = maxOf(center.x, size.width - center.x)
    val dy = maxOf(center.y, size.height - center.y)
    val radius = sqrt(dx * dx + dy * dy) * stop
    if (radius <= 0f) return
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Pink.copy(alpha = alpha), Pink.copy(alpha = 0f)),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/** 格点小圆点：贴纸图标、小组件底和壁纸都用 */
private fun DrawScope.drawDots(spacing: Float, radius: Float, color: Color) {
    if (spacing <= 1f) return
    var y = spacing / 2f
    while (y < size.height) {
        var x = spacing / 2f
        while (x < size.width) {
            drawCircle(color = color, radius = radius, center = Offset(x, y))
            x += spacing
        }
        y += spacing
    }
}

// ---------- 图标 ----------

/**
 * 白底圆点的「贴纸」图标（.app .tile）：圆角 = 图标 × 0.3，阴影 0 7 16 rgba(60,64,72,.16)，1px 白边；
 * Dock 里小一圈（× 0.86，圆角 × 0.26，阴影更淡）。按下缩到 0.9。
 */
@Composable
private fun DesktopApp(
    label: String,
    imageVector: ImageVector,
    icon: Dp,
    modifier: Modifier = Modifier,
    inDock: Boolean = false,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (pressed) 0.9f else 1f, label = "desktop_app_press")
    val tileSize = if (inDock) icon * 0.86f else icon
    val shape = RoundedCornerShape(if (inDock) icon * 0.26f else icon * 0.3f)
    Column(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (inDock) icon * 0.05f else icon * 0.1f),
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = if (inDock) 4.dp else 7.dp,
                    shape = shape,
                    ambientColor = if (inDock) Pink.copy(alpha = 0.16f) else TileShadow,
                    spotColor = if (inDock) Pink.copy(alpha = 0.16f) else TileShadow,
                )
                .size(tileSize)
                .clip(shape)
                .background(Color.White.copy(alpha = 0.92f))
                .drawBehind {
                    drawDots(spacing = (icon * 0.17f).toPx(), radius = 1.1.dp.toPx(), color = TileDot)
                }
                .border(1.dp, Color.White.copy(alpha = 0.95f), shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = imageVector,
                contentDescription = label,
                tint = IconMain,
                modifier = Modifier.size(tileSize * 0.5f),
            )
        }
        Text(
            text = label,
            style = TextStyle(
                fontSize = if (inDock) 10.sp else 11.sp,
                lineHeight = if (inDock) 12.sp else 13.sp,
                letterSpacing = if (inDock) 0.06.em else 0.02.em,
                fontWeight = FontWeight.Medium,
                color = LabelColor,
                shadow = Shadow(color = Color.White.copy(alpha = 0.7f), offset = Offset(0f, 1f), blurRadius = 0f),
            ),
            maxLines = 1,
        )
    }
}

/** 底部 Dock：一条宽白圆角条，四格均分（圆角 = 图标 × 0.4，粉色阴影 0 14 32，边上一圈白光） */
@Composable
private fun Dock(
    icon: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(icon * 0.4f)
    Row(
        modifier = modifier
            .height(height)
            .shadow(elevation = 14.dp, shape = shape, ambientColor = DockShadow, spotColor = DockShadow)
            .clip(shape)
            // 网页版是液态玻璃折射；不支持时退回 rgba(255,245,248,.82) 磨砂底，这里用退回的样子
            .background(Color(0xD1FFF5F8))
            .border(0.5.dp, Color.White.copy(alpha = 0.85f), shape)
            .padding(horizontal = icon * 0.14f, vertical = icon * 0.09f),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

// ---------- 小组件 ----------

/** 小组件的底（.wg）：白底圆点，圆角 = 图标 × 0.36，阴影 0 8 20 rgba(60,64,72,.14) */
@Composable
private fun WidgetCard(
    icon: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(icon * 0.36f)
    Box(
        modifier = modifier
            .shadow(elevation = 8.dp, shape = shape, ambientColor = TileShadow, spotColor = TileShadow)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.92f))
            .drawBehind {
                drawDots(spacing = (icon * 0.17f).toPx(), radius = 1.1.dp.toPx(), color = WidgetDot)
            }
            .border(1.dp, Color.White, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        content()
    }
}

/** 「哥哥说」：照网页版「猫猫说」，左边圆头像，右边粉色气泡，按时间说一句；点一下进聊天 */
@Composable
private fun HeSaysWidget(
    icon: Dp,
    assistantName: String,
    avatar: @Composable (Dp) -> Unit,
    nickname: String,
    onClick: () -> Unit,
) {
    val now by rememberMinuteTicker()
    val hour = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
    val name = nickname.ifBlank { "宝宝" }
    val line = when (hour) {
        in 5..10 -> "早上好呀$name，早饭要好好吃。"
        in 11..13 -> "$name，中午了，先去吃饭，我等你。"
        in 14..17 -> "下午好，$name，累了就歇一会儿。"
        in 18..22 -> "晚上好，$name，今天辛苦啦。"
        else -> "这么晚还没睡呀，$name，我陪着你。"
    }
    WidgetCard(
        icon = icon,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = icon * 1.6f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(icon * 0.25f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(icon * 0.2f),
        ) {
            Box(
                modifier = Modifier
                    .size(icon * 0.95f)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, Rose2, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                avatar(icon * 0.95f - 4.dp)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(BubbleBg)
                    .border(1.5.dp, BubbleLine, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    text = if (assistantName.isBlank()) "哥哥说" else "${assistantName}说",
                    fontSize = 10.sp,
                    letterSpacing = 0.1.em,
                    color = Color(0xFFC98A9C),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = line,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = BubbleText,
                )
            }
        }
    }
}

/** 时间小组件（.lkw）：大号时间 + 日期 */
@Composable
private fun ClockWidget(icon: Dp, modifier: Modifier = Modifier) {
    val now by rememberMinuteTicker()
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    val time = "%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    val date = "${cal.get(Calendar.MONTH) + 1}月${cal.get(Calendar.DAY_OF_MONTH)}日 · ${weekdayName(cal)}"
    WidgetCard(icon = icon, modifier = modifier.aspectRatio(1f)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(icon * 0.22f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(icon * 0.07f, Alignment.CenterVertically),
        ) {
            Text(
                text = time,
                fontSize = (icon.value * 0.62f).sp,
                lineHeight = (icon.value * 0.66f).sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4A3A42),
                maxLines = 1,
            )
            Text(
                text = date,
                fontSize = 11.sp,
                letterSpacing = 0.14.em,
                color = WidgetSub,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** 日历小组件（.lkw-cal）：月份 + 周几 + 这个月的日子，今天是粉色圆点 */
@Composable
private fun CalendarWidget(icon: Dp, modifier: Modifier = Modifier) {
    val now by rememberMinuteTicker()
    val today = Calendar.getInstance().apply { timeInMillis = now }
    val year = today.get(Calendar.YEAR)
    val month = today.get(Calendar.MONTH)
    val day = today.get(Calendar.DAY_OF_MONTH)
    val first = Calendar.getInstance().apply {
        clear()
        set(year, month, 1)
    }
    // 周日开头：周日 = 0
    val leading = first.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    val daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cells: List<Int?> = List(leading) { null } + (1..daysInMonth).toList()
    val rows = cells.chunked(7)

    WidgetCard(icon = icon, modifier = modifier.aspectRatio(1f)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(icon * 0.2f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "${month + 1}月",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFC98A9C),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "$year",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFC98A9C),
                )
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("日", "一", "二", "三", "四", "五", "六").forEach {
                    Text(
                        text = it,
                        fontSize = 9.sp,
                        color = Color(0xFFB7A3AB),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.SpaceAround,
            ) {
                rows.forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (i in 0 until 7) {
                            val d = week.getOrNull(i)
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (d != null) {
                                    val isToday = d == day
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(if (isToday) Pink else Color.Transparent),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "$d",
                                            fontSize = 9.sp,
                                            lineHeight = 10.sp,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isToday) Color.White else Color(0xFF6A5760),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun weekdayName(cal: Calendar): String = when (cal.get(Calendar.DAY_OF_WEEK)) {
    Calendar.MONDAY -> "周一"
    Calendar.TUESDAY -> "周二"
    Calendar.WEDNESDAY -> "周三"
    Calendar.THURSDAY -> "周四"
    Calendar.FRIDAY -> "周五"
    Calendar.SATURDAY -> "周六"
    else -> "周日"
}

/** 每到整分钟更新一次的当前时间（毫秒） */
@Composable
private fun rememberMinuteTicker(): State<Long> {
    val state = remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            delay(60_000L - now % 60_000L + 50L)
            state.longValue = System.currentTimeMillis()
        }
    }
    return state
}
