package me.rerere.rikkahub.ui.context

import androidx.compose.runtime.compositionLocalOf
import androidx.navigation3.runtime.NavKey
import me.rerere.rikkahub.Screen

/**
 * 小猫屋：栈底固定是桌面 [Screen.Desktop]。
 * 经典模式：桌面 → 聊天页；IM 模式：桌面 → 会话列表 [Screen.Home] → 聊天页。
 *
 * [imModePreference] 读设置里的 IM 模式开关：刚打开 App 只有桌面时栈里还看不出是不是 IM 模式，
 * 从桌面进聊天要靠它决定先垫一层 Home。
 */
class Navigator(
    private val backStack: MutableList<NavKey>,
    private val imModePreference: () -> Boolean = { false },
) {
    fun navigate(screen: Screen, builder: NavigateOptionsBuilder.() -> Unit = {}) {
        val options = NavigateOptionsBuilder().apply(builder)

        options.popUpToScreen?.let { target ->
            val targetIndex = backStack.indexOfLast { it == target }
            if (targetIndex != -1) {
                val removeFromIndex = if (options.popUpToInclusive) targetIndex else targetIndex + 1
                repeat(backStack.size - removeFromIndex) {
                    backStack.removeLastOrNull()
                }
            }
        }

        if (options.launchSingleTop && backStack.lastOrNull() == screen) {
            return
        }

        backStack.add(screen)
    }

    fun clearAndNavigate(screen: Screen) {
        backStack.clear()
        backStack.add(screen)
    }

    /** IM 模式下 [Screen.Home] 压在桌面上面，聊天页再压在它上面；经典模式下聊天页直接压在桌面上 */
    val isImMode: Boolean get() = backStack.any { it == Screen.Home }

    /** 栈顶的聊天页；IM 模式宽屏时首页用它高亮右侧正在显示的会话 */
    val currentChat: Screen.Chat? get() = backStack.lastOrNull() as? Screen.Chat

    /** 聊天页是不是栈底（老的栈里没有桌面）；这时返回键要回桌面而不是退出 */
    val isChatAtRoot: Boolean get() = backStack.size == 1 && backStack.firstOrNull() is Screen.Chat

    /** 栈底没有桌面就补一个（旧版本恢复出来的栈） */
    private fun ensureDesktopRoot() {
        if (backStack.firstOrNull() != Screen.Desktop) {
            backStack.removeAll { it == Screen.Desktop }
            backStack.add(0, Screen.Desktop)
        }
    }

    /**
     * 打开聊天页：只留桌面（IM 模式再留会话列表），上面的页面都出栈，再压聊天页。
     * 不 clear 再加回桌面/Home，避免它们的 entry 被当成出栈而丢掉状态。
     */
    fun navigateToChat(screen: Screen.Chat) {
        ensureDesktopRoot()
        if (!isImMode && imModePreference()) {
            // IM 模式从桌面进来：先垫上会话列表，返回时 聊天 → 会话列表 → 桌面
            while (backStack.size > 1) backStack.removeLastOrNull()
            backStack.add(Screen.Home)
        }
        val keepIndex = backStack.indexOfFirst { it == Screen.Home }.takeIf { it >= 0 } ?: 0
        while (backStack.size > keepIndex + 1) backStack.removeLastOrNull()
        backStack.add(screen)
    }

    /** 回桌面：桌面以上全部出栈（相当于 popUpTo(Desktop) + launchSingleTop），不会叠出第二个桌面 */
    fun navigateToDesktop() {
        ensureDesktopRoot()
        navigate(Screen.Desktop) {
            popUpTo(Screen.Desktop)
            launchSingleTop = true
        }
    }

    /** IM 模式从桌面进会话列表：桌面上只留一个 Home */
    fun navigateToImHome() {
        ensureDesktopRoot()
        navigate(Screen.Home) {
            popUpTo(Screen.Desktop)
            launchSingleTop = true
        }
    }

    /** 设置里切换 IM 模式时直接改栈，不用重启：IM 模式在桌面上面插一层 Home，关掉时拿掉 */
    fun applyImMode(enabled: Boolean) {
        if (enabled == isImMode) return
        ensureDesktopRoot()
        if (enabled) {
            backStack.add(1, Screen.Home)
        } else {
            backStack.removeAll { it == Screen.Home }
        }
    }

    fun popBackStack() {
        if (backStack.size > 1) backStack.removeLastOrNull()
    }
}

class NavigateOptionsBuilder {
    internal var popUpToScreen: Screen? = null
    internal var popUpToInclusive: Boolean = false
    var launchSingleTop: Boolean = false

    fun popUpTo(screen: Screen, builder: PopUpToBuilder.() -> Unit = {}) {
        val options = PopUpToBuilder().apply(builder)
        popUpToScreen = screen
        popUpToInclusive = options.inclusive
    }
}

class PopUpToBuilder {
    var inclusive: Boolean = false
}

val LocalNavController = compositionLocalOf<Navigator> {
    error("No Navigator provided")
}
