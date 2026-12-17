package me.rerere.rikkahub.ui.pages.rooms

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * 电影 / 来电邀请 / 天气三间房的独立落库。
 *
 * 真落库：本机 SharedPreferences（rooms_extra）存 JSON，重启还在。
 * 明说骨架：没并进 Settings，所以不进现有备份/导出；之后要进备份，
 * 把这三组字段搬进 Settings + SettingsFields 即可，页面不用改。
 */

@Serializable
data class MovieComment(
    val id: String,
    val author: String, // me / him
    val content: String,
    val atSec: Int = 0, // 评论时播到第几秒，0 = 没在播
    val createdAt: Long,
)

@Serializable
data class MovieEntry(
    val id: String,
    val title: String,
    val uri: String = "", // 本地视频 uri（持久授权）；空 = 只在片单里想看
    val sourceUrl: String = "", // 在线片源直链（http/https 视频文件）；空 = 非在线
    val lastPositionSec: Int = 0, // 上次播到第几秒，续播/陪看进度同步用
    val durationSec: Int = 0,
    val note: String = "",
    val watched: Boolean = false,
    val comments: List<MovieComment> = emptyList(),
    val addedAt: Long,
)

@Serializable
data class CallLogEntry(
    val id: String,
    val state: String, // answered / declined / missed
    val reason: String = "",
    val createdAt: Long,
)

@Serializable
data class CallInviteSettings(
    val enabled: Boolean = false, // 他可以主动打来邀请（WorkManager 排期触发）
    val quietStart: String = "23:00",
    val quietEnd: String = "08:00",
    // 排期方式：random = 在间隔区间里随机抽下一次；fixed = 每天固定时刻
    val scheduleMode: String = "random",
    val fixedTime: String = "20:00",
    val minIntervalMinutes: Int = 180,
    val maxIntervalMinutes: Int = 480,
    val ringtoneEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
)

@Serializable
data class WeatherRoomSettings(
    val cityName: String = "",
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val hasPlace: Boolean = false,
    val source: String = "", // 定位 / 手动城市 / 常用城市
    val cachedSummary: String = "", // 桌面天气组件只读这份缓存，不在桌面发请求
    val cachedAt: Long = 0L,
    val himLine: String = "", // 他看完天气说的一句
)

object RoomsExtraStore {
    private const val PREFS = "rooms_extra"
    private val json = Json { ignoreUnknownKeys = true }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private inline fun <reified T> load(context: Context, key: String, fallback: T): T =
        runCatching {
            prefs(context).getString(key, null)?.let { json.decodeFromString<T>(it) }
        }.getOrNull() ?: fallback

    private inline fun <reified T> save(context: Context, key: String, value: T) {
        prefs(context).edit().putString(key, json.encodeToString(value)).apply()
    }

    fun loadMovies(context: Context): List<MovieEntry> =
        load(context, "movies", emptyList())

    fun saveMovies(context: Context, movies: List<MovieEntry>) =
        save(context, "movies", movies)

    fun loadCallSettings(context: Context): CallInviteSettings =
        load(context, "call_settings", CallInviteSettings())

    fun saveCallSettings(context: Context, settings: CallInviteSettings) =
        save(context, "call_settings", settings)

    fun loadCallLog(context: Context): List<CallLogEntry> =
        load(context, "call_log", emptyList())

    fun saveCallLog(context: Context, log: List<CallLogEntry>) =
        save(context, "call_log", log)

    fun loadWeather(context: Context): WeatherRoomSettings =
        load(context, "weather", WeatherRoomSettings())

    fun saveWeather(context: Context, settings: WeatherRoomSettings) =
        save(context, "weather", settings)
}
