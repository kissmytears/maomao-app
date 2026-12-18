package me.rerere.rikkahub.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import me.rerere.rikkahub.RouteActivity
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.Anniversary
import me.rerere.rikkahub.utils.NotificationUtil
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

object RoomNotifications {
    const val CHANNEL_ID = "rooms"
    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "小屋提醒", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "纪念日、日记和朋友圈提醒" }
            )
        }
    }
    fun notify(context: Context, id: Int, title: String, text: String) {
        ensureChannel(context)
        val intent = Intent(context, RouteActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(
            context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        NotificationUtil.notify(context, CHANNEL_ID, id) {
            this.title = title; content = text; autoCancel = true
            contentIntent = pending; useBigTextStyle = true; useDefaults = true
        }
    }
}

object AnniversaryScheduler {
    private const val NAME = "anniversary_reminders"
    fun sync(context: Context, anniversaries: List<Anniversary>) {
        val wm = WorkManager.getInstance(context)
        if (anniversaries.none { it.remind }) { wm.cancelUniqueWork(NAME); return }
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(LocalTime.of(9, 0))
        if (!next.isAfter(now)) next = next.plusDays(1)
        val request = PeriodicWorkRequestBuilder<AnniversaryWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(Duration.between(now, next)).build()
        wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}

class AnniversaryWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params), KoinComponent {
    override suspend fun doWork(): Result {
        val settings = get<SettingsStore>().awaitLoaded()
        val today = LocalDate.now()
        settings.anniversaries.filter { it.remind }.forEach { item ->
            val date = LocalDate.ofEpochDay(item.dateEpochDay)
            val thisYear = if (item.repeatYearly) date.withYear(today.year) else date
            val next = if (item.repeatYearly && thisYear.isBefore(today)) thisYear.plusYears(1) else thisYear
            when (next) {
                today -> RoomNotifications.notify(applicationContext, item.id.hashCode(),
                    "今天是${item.name}", "他记着这一天，点开看看。")
                today.plusDays(1) -> RoomNotifications.notify(applicationContext, item.id.hashCode() + 1,
                    "明天是${item.name}", "提前提醒你，明天就是这一天。")
            }
        }
        return Result.success()
    }
}
