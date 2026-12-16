package me.rerere.rikkahub.ui.pages.chat

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 小猫屋：推开式侧边栏的状态。
 *
 * [progress] 0 = 关、1 = 开，拖动时跟手，松手后弹到 0 或 1。[isOpen] 是「想要的」开关状态，
 * 拖动过程中不变，松手或调用 [open]/[close] 时才变；返回键、键盘收起都看它。
 */
@Stable
class PushDrawerController internal constructor(initialOpen: Boolean, private val scope: CoroutineScope) {
    var progress by mutableFloatStateOf(if (initialOpen) 1f else 0f)
        private set
    var isOpen by mutableStateOf(initialOpen)
        private set
    private var job: Job? = null

    fun open() = settle(open = true)

    fun close() = settle(open = false)

    /** [velocity] 是每秒变化的进度（拖动松手时的速度折算过来） */
    fun settle(open: Boolean, velocity: Float = 0f) {
        isOpen = open
        job?.cancel()
        job = scope.launch {
            animate(
                initialValue = progress,
                targetValue = if (open) 1f else 0f,
                initialVelocity = velocity,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 500f),
            ) { value, _ -> progress = value }
        }
    }

    internal fun dragBy(fraction: Float) {
        job?.cancel()
        progress = (progress + fraction).coerceIn(0f, 1f)
    }
}

/**
 * 记住推开式侧边栏的状态，并和 [drawerState] 双向同步：
 * 这里开关时把 [drawerState] 也拨过去（页面里看 drawerState.isOpen 的逻辑照常工作）；
 * 别处调 drawerState.open()/close() 时这里跟着开关。
 *
 * 推开式抽屉没有挂到 ModalNavigationDrawer 上，drawerState 没有锚点，snapTo 只用来改它的值；
 * 万一失败也只是 drawerState 不同步，抽屉本身的开关以这里为准。
 */
@Composable
fun rememberPushDrawerController(drawerState: DrawerState): PushDrawerController {
    val scope = rememberCoroutineScope()
    val controller = remember(drawerState) { PushDrawerController(drawerState.isOpen, scope) }
    LaunchedEffect(controller, controller.isOpen) {
        val target = if (controller.isOpen) DrawerValue.Open else DrawerValue.Closed
        if (drawerState.currentValue != target) {
            runCatching { drawerState.snapTo(target) }
        }
    }
    LaunchedEffect(controller, drawerState) {
        snapshotFlow { drawerState.targetValue }.collect { value ->
            val wantOpen = value == DrawerValue.Open
            if (wantOpen != controller.isOpen) controller.settle(wantOpen)
        }
    }
    return controller
}

/**
 * 小猫屋：推开式侧边栏（手机竖屏用）。
 *
 * 侧边栏铺在底下靠左，打开时整个聊天页像一张卡片往右滑，带大圆角和柔和阴影，右边还露出一截。
 * 点露出来的卡片或往左滑关闭；往右滑或点顶栏的抽屉按钮打开。
 * 横向拖动和 ModalNavigationDrawer 一样在整页上识别：子组件（横向滚动的表格、概览页的左滑）先拿到手势，
 * 它们不要的才归抽屉。
 */
@Composable
fun PushNavigationDrawer(
    controller: PushDrawerController,
    drawerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    drawerWidth: Dp = 300.dp,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        // 右边至少露出 64dp 的卡片，窄屏也点得到
        val openWidth = drawerWidth.coerceAtMost(maxWidth - 64.dp).coerceAtLeast(0.dp)
        val openWidthPx = with(density) { openWidth.toPx() }.coerceAtLeast(1f)
        val flingThreshold = with(density) { 400.dp.toPx() }
        val dragState = rememberDraggableState { delta -> controller.dragBy(delta / openWidthPx) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = { velocity ->
                        val open = when {
                            velocity > flingThreshold -> true
                            velocity < -flingThreshold -> false
                            else -> controller.progress > 0.5f
                        }
                        controller.settle(open, velocity / openWidthPx)
                    },
                )
        ) {
            // 侧边栏：跟着卡片稍微往右带一点（视差），关着时淡掉
            Box(
                modifier = Modifier
                    .width(openWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        val p = controller.progress
                        translationX = -(1f - p) * openWidthPx * 0.25f
                        alpha = if (p <= 0f) 0f else 0.3f + 0.7f * p
                    }
            ) {
                // 和 ModalNavigationDrawer 一样一直组合着，打开时列表位置、分页数据都还在
                drawerContent()
            }

            // 聊天页卡片
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = controller.progress
                        translationX = p * openWidthPx
                        val scale = 1f - 0.06f * p
                        scaleX = scale
                        scaleY = scale
                        if (p > 0f) {
                            shape = RoundedCornerShape(32.dp * p)
                            clip = true
                            shadowElevation = 24.dp.toPx() * p
                        } else {
                            clip = false
                            shadowElevation = 0f
                        }
                    }
            ) {
                content()
                // 打开时盖一层：聊天页不响应点击，点一下就关；横向拖动交给外层关抽屉
                if (controller.progress > 0f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .pointerInput(controller) {
                                detectTapGestures { controller.close() }
                            }
                    )
                }
            }
        }
    }
}
