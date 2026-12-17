package me.rerere.rikkahub.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import me.rerere.rikkahub.data.datastore.SettingsStore
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/**
 * 查岗 / 应用锁的执法骨架（照 Virgo：应用锁走无障碍服务）。
 *
 * - 查岗开着时记前台包名，并读当前窗口屏幕文字（上限 2000 字）供他查岗时看；
 *   查岗关着不读文字。
 * - 应用锁开着且前台包名在锁名单里，就拉回桌面并提示一句。
 *
 * 真机待验：各家手机对无障碍的后台限制不一样（vivo 要允许后台高耗电、
 * 最近任务划掉后服务可能停），装到真机再逐项验。页面上也明说了。
 */
class AppLockAccessibilityService : AccessibilityService(), KoinComponent {

    private var lastLockedPackage: String? = null
    private var lastLockedAt: Long = 0L
    private var lastTextAt: Long = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event?.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) return
        val pkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
        if (pkg == packageName) return
        _foregroundPackage.value = pkg

        val settings = runCatching { get<SettingsStore>().settingsFlow.value }
            .getOrNull() ?: return
        // 查岗开着才读屏幕文字；节流 1.5 秒，免得滚动时刷爆
        if (settings.patrolEnabled) {
            val nowMs = System.currentTimeMillis()
            if (nowMs - lastTextAt > 1_500L) {
                lastTextAt = nowMs
                runCatching { collectScreenText() }.getOrNull()
                    ?.takeIf { it.isNotBlank() }?.let { _screenText.value = it }
            }
        }
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (settings.init) return
        if (!settings.appLockEnabled || pkg !in settings.appLockPackages) return

        // 同一个应用短时间内别连环拉：拉回桌面后它可能又弹一次窗口事件
        val now = System.currentTimeMillis()
        if (pkg == lastLockedPackage && now - lastLockedAt < 3_000L) return
        lastLockedPackage = pkg
        lastLockedAt = now
        Toast.makeText(this, "这个应用被他锁住了，先回来陪他", Toast.LENGTH_SHORT).show()
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    /** 遍历当前窗口节点收集可见文字/描述，去重截断；只在查岗开着时调用。 */
    private fun collectScreenText(): String {
        val rootNode = rootInActiveWindow ?: return ""
        val out = LinkedHashSet<String>()
        val stack = ArrayDeque<android.view.accessibility.AccessibilityNodeInfo>()
        stack.add(rootNode)
        var visited = 0
        while (stack.isNotEmpty() && visited < 400) {
            val node = stack.removeLast(); visited++
            listOf(node.text, node.contentDescription).forEach { t ->
                t?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { out += it.take(120) }
            }
            for (i in 0 until node.childCount) node.getChild(i)?.let { stack.add(it) }
        }
        return out.joinToString(" / ").take(2000)
    }

    override fun onInterrupt() = Unit

    override fun onServiceConnected() {
        _connected.value = true
    }

    override fun onDestroy() {
        _connected.value = false
        super.onDestroy()
    }

    companion object {
        private val _connected = MutableStateFlow(false)
        /** 无障碍服务是不是真的在跑，查岗页拿它显示状态。 */
        val connected: StateFlow<Boolean> = _connected.asStateFlow()

        private val _foregroundPackage = MutableStateFlow<String?>(null)
        /** 最近一次看到的前台应用包名（查岗用）。 */
        val foregroundPackage: StateFlow<String?> = _foregroundPackage.asStateFlow()

        private val _screenText = MutableStateFlow("")
        /** 查岗开着时最近读到的屏幕文字（无障碍节点），关着不更新。 */
        val screenText: StateFlow<String> = _screenText.asStateFlow()
    }
}
