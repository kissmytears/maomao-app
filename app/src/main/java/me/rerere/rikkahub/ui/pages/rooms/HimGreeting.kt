package me.rerere.rikkahub.ui.pages.rooms

import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.sync.Mutex
import me.rerere.ai.provider.ProviderManager
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore

private val himGreetingMutex = Mutex()

/**
 * 每次打开侧边栏 / 桌面时自动让他换一句问候，不用点。
 * 生成期间不改 Settings，界面继续显示上一句、不闪烁；
 * 生成成功才整句替换，失败或空结果保留旧句、不报错打扰她。
 * 同一时间只跑一次，侧边栏和桌面撞上时不重复请求。
 */
internal suspend fun refreshHimGreeting(
    settings: Settings,
    store: SettingsStore,
    providerManager: ProviderManager,
) {
    if (!himGreetingMutex.tryLock()) return
    try {
        val nowHour = LocalTime.now().hour
        val slot = when (nowHour) {
            in 5..8 -> "清晨"
            in 9..11 -> "上午"
            in 12..13 -> "中午"
            in 14..17 -> "下午"
            in 18..21 -> "晚上"
            else -> "夜里"
        }
        val period = "${LocalDate.now()}-$slot"
        val text = runCatching {
            generateAsHim(
                settings,
                providerManager,
                "现在是$slot（${nowHour}点）。她刚打开侧边栏或桌面，你在头像下面留一句话给宝宝，" +
                    "像 home 欢迎语那样，用你自己的口吻，短短一句，不超过24个字，" +
                    "可以带一个软软的表情。只输出这一句，不要解释不要引号。",
            )
        }.getOrNull() ?: return
        val clean = text.lineSequence().firstOrNull()?.trim()
            ?.trim('"', '“', '”')?.take(40).orEmpty()
        if (clean.isBlank()) return
        store.update {
            it.copy(
                himGreeting = clean,
                himGreetingPeriod = period,
                himGreetingAt = System.currentTimeMillis(),
            )
        }
    } finally {
        himGreetingMutex.unlock()
    }
}
