package me.rerere.rikkahub.service

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import me.rerere.ai.provider.ProviderManager
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.DiaryEntry
import me.rerere.rikkahub.data.model.HimSchedule
import me.rerere.rikkahub.data.model.MomentPost
import me.rerere.rikkahub.ui.pages.rooms.generateAsHim
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import kotlin.uuid.Uuid

/**
 * 他主动定时写日记 / 发朋友圈的排期。
 *
 * 每天一个周期任务（WorkManager Periodic，24 小时一周期，首次延迟对齐到
 * 设定的本地时间）。进程被杀、手机重启后任务还在；但国产手机的后台限制
 * 可能把到点时间往后拖，系统调度真机待验，页面上也明说了。
 */
object HimScheduleScheduler {
    const val KIND_DIARY = "diary"
    const val KIND_MOMENT = "moment"

    private fun uniqueName(kind: String) = "him_schedule_$kind"

    /** 开关或时间变了就重排；关掉就取消。 */
    fun sync(context: Context, kind: String, schedule: HimSchedule) {
        val workManager = WorkManager.getInstance(context)
        if (!schedule.enabled) {
            workManager.cancelUniqueWork(uniqueName(kind))
            return
        }
        val request = PeriodicWorkRequestBuilder<HimScheduleWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(initialDelay(schedule))
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            )
            .setInputData(workDataOf(HimScheduleWorker.KEY_KIND to kind))
            .build()
        workManager.enqueueUniquePeriodicWork(
            uniqueName(kind), ExistingPeriodicWorkPolicy.UPDATE, request,
        )
    }

    /** 离下一个设定时刻还有多久；今天的点过了就排明天。 */
    internal fun initialDelay(schedule: HimSchedule, now: LocalDateTime = LocalDateTime.now()): Duration {
        val target = LocalTime.of(schedule.hour.coerceIn(0, 23), schedule.minute.coerceIn(0, 59))
        var next = now.toLocalDate().atTime(target)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }
}

/**
 * 到点跑一次：复用手动「让他写一篇 / 让他发一条」同一条生成路子
 * （[generateAsHim]），生成完直接落库。失败不重试，明天再来——
 * 重试会在没配模型这种本来就写不了的情况下反复打请求。
 */
class HimScheduleWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

    override suspend fun doWork(): Result {
        val kind = inputData.getString(KEY_KIND) ?: return Result.success()
        val store = get<SettingsStore>()
        val settings = store.awaitLoaded()
        // 开关在排期之后被关掉的话，这次不写
        val schedule = when (kind) {
            HimScheduleScheduler.KIND_DIARY -> settings.himDiarySchedule
            HimScheduleScheduler.KIND_MOMENT -> settings.himMomentSchedule
            else -> return Result.success()
        }
        if (!schedule.enabled) return Result.success()
        runCatching {
            val providerManager = get<ProviderManager>()
            when (kind) {
                HimScheduleScheduler.KIND_DIARY -> {
                    val recent = if (settings.diaryAiRead) settings.diaryEntries.take(3)
                        .joinToString("\n") { "- ${it.content.take(120)}" } else ""
                    val text = generateAsHim(
                        settings, providerManager,
                        "你在写自己的私人日记，用第一人称、你的口吻，像真人写日记一样自然，" +
                            "可以写对她的心情和今天的小事。只输出日记正文，不要标题不要解释。" +
                            if (recent.isNotBlank()) "\n最近的日记（参考，不要复述）：\n$recent" else "",
                    )
                    val entry = DiaryEntry(
                        Uuid.random().toString(), "him", "", text, System.currentTimeMillis(),
                    )
                    store.update { it.copy(diaryEntries = listOf(entry) + it.diaryEntries) }
                    RoomNotifications.notify(applicationContext, 7201, "他写了日记", text.take(80))
                }
                else -> {
                    val text = generateAsHim(
                        settings, providerManager,
                        "你想发一条自己的朋友圈：分享此刻的心情、身边的小事或者想对她说又不想直说的话。" +
                            "按你的人设写，口语、简短，不要加引号、不要 markdown、不要话题标签。只输出朋友圈正文。",
                    )
                    val post = MomentPost(
                        Uuid.random().toString(), "him", text, System.currentTimeMillis(),
                    )
                    store.update { it.copy(momentPosts = listOf(post) + it.momentPosts) }
                    RoomNotifications.notify(applicationContext, 7202, "他发了朋友圈", text.take(80))
                }
            }
        }
        return Result.success()
    }

    companion object {
        const val KEY_KIND = "kind"
    }
}
