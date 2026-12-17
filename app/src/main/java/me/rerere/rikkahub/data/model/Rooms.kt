package me.rerere.rikkahub.data.model

import kotlinx.serialization.Serializable

/** 日记一条。author: "me" 是她写的，"him" 是他（现在陪你的是）写的。 */
@Serializable
data class DiaryEntry(
    val id: String,
    val author: String,
    val title: String = "",
    val content: String,
    val createdAt: Long,
)

/** 纪念日一条。dateEpochDay 是 LocalDate.toEpochDay()；repeatYearly 每年重复（生日/在一起纪念日）。 */
@Serializable
data class Anniversary(
    val id: String,
    val name: String,
    val dateEpochDay: Long,
    val repeatYearly: Boolean = true,
    // 提醒开关骨架：先存开关，真通知排期后续批次接
    val remind: Boolean = false,
)

/** 无尽夏存档一条：压缩后（或手动）把一段对话的摘要与原文按日期留下来。
 * dateEpochDay 是这段最后一条消息的日期；original 是原文（他/宝宝逐条），summary 是压缩摘要。 */
@Serializable
data class EndlessSummerArchive(
    val id: String,
    val conversationId: String,
    val title: String = "",
    val dateEpochDay: Long,
    val messageCount: Int,
    val summary: String,
    val original: String,
    val manual: Boolean = false,
    val createdAt: Long,
)

/** 信箱一封信。author me=她写的，him=他回的；replyToId 指向被回的那封。 */
@Serializable
data class LetterEntry(
    val id: String,
    val content: String,
    val createdAt: Long,
    val author: String = "me",
    val replyToId: String = "",
)

/** 相册一张照片：uri 落库持久化（选图时取 persistable 权限），himComment 是他看照片的留言。 */
@Serializable
data class AlbumPhoto(
    val id: String,
    val uri: String,
    val caption: String = "",
    val himComment: String = "",
    val createdAt: Long,
)

/** 共读标注一条：quote 是原文片段，note 是标注（她写的或他划的）。 */
@Serializable
data class CoReadAnnotation(
    val id: String,
    val author: String,
    val quote: String,
    val note: String,
    val createdAt: Long,
)

/** 书房书架一本书：content 存贴进来的正文，progressChars 读到哪。 */
@Serializable
data class BookEntry(
    val id: String,
    val title: String,
    val author: String = "",
    val content: String = "",
    val progressChars: Int = 0,
    val annotations: List<CoReadAnnotation> = emptyList(),
    val addedAt: Long,
)

/** 一次阅读记录，喂阅读统计。 */
@Serializable
data class ReadingSession(
    val id: String,
    val bookId: String,
    val title: String,
    val chars: Int,
    val minutes: Int,
    val createdAt: Long,
)

/** 心情打卡一条：score 1..5。 */
@Serializable
data class MoodEntry(
    val id: String,
    val score: Int,
    val note: String = "",
    val createdAt: Long,
)

/** 经期一天一条：flow 0点滴..4超多，pain 0没事..4要命，symptoms 症状标签。dateEpochDay=LocalDate.toEpochDay() */
@Serializable
data class CycleEntry(
    val id: String,
    val dateEpochDay: Long,
    val flow: Int = 0,
    val pain: Int = 0,
    val symptoms: List<String> = emptyList(),
    val createdAt: Long,
)

/** 音乐播放列表一首：本地音频 uri 落库。 */
@Serializable
data class MusicTrack(
    val id: String,
    val uri: String,
    val title: String,
    val addedAt: Long,
    // 这首歌的歌词原文（.lrc 带时间戳或纯文本），按歌曲存，播放时解析同步
    val lyrics: String = "",
    // 在线导入（QQ/网易云）：source=local/netease/qq；在线歌 uri 为空，
    // 播放时凭 remoteId（网易云歌曲 id / QQ songmid）+ 已登录 Cookie 现解析播放地址，
    // 不把会过期的直链存下来假装能一直播。
    val source: String = "local",
    val remoteId: String = "",
    val artist: String = "",
    val album: String = "",
    val coverUrl: String = "",
    val playlistName: String = "",
)

/** 笔记本一条（Virgo notebook_* 工具）：他记的事，可搜可改。 */
@Serializable
data class NotebookEntry(val id: String, val title: String = "", val content: String, val createdAt: Long, val updatedAt: Long = createdAt)

/** 小应用（Virgo 创造模式插件）：他写的单页 HTML，默认不联网，存本地。 */
@Serializable
data class MiniAppEntry(val id: String, val name: String, val html: String, val createdAt: Long, val updatedAt: Long = createdAt)

/** 朋友圈评论。author 同上。 */
@Serializable
data class MomentComment(
    val id: String,
    val author: String,
    val content: String,
    val createdAt: Long,
)

/** 朋友圈一条动态。likedByMe / likedByHim 分开记。 */
@Serializable
data class MomentPost(
    val id: String,
    val author: String,
    val content: String,
    val createdAt: Long,
    val comments: List<MomentComment> = emptyList(),
    val likedByMe: Boolean = false,
    val likedByHim: Boolean = false,
    // 动态配图：选图时复制进 app 文件后存 uri，朋友圈相簿汇总这里
    val images: List<String> = emptyList(),
)

/** 他主动定时写日记/发朋友圈的排期：每天这个点（本地时间）写一次。 */
@Serializable
data class HimSchedule(
    val enabled: Boolean = false,
    val hour: Int = 22,
    val minute: Int = 0,
)

/**
 * 环境感知（照小猫屋 PWA maomao.env）：时间默认开、地点默认关；
 * 天气缓存随设置落库，30 分钟过期在页面里刷新。
 */
@Serializable
data class EnvSettings(
    val time: Boolean = true,
    val place: Boolean = false,
    val city: String = "",
    val detail: String = "",
    val weatherCity: String = "",
    val weatherTemp: Double? = null,
    val weatherHum: Double? = null,
    val weatherWind: Double? = null,
    val weatherFeel: Double? = null,
    val weatherCode: Int? = null,
    val weatherAt: Long = 0L,
)

/** 音乐背景图一条：导入相册后命名，uri 落库。 */
@Serializable
data class MusicBackground(val id: String, val uri: String, val name: String, val addedAt: Long)

/** 音乐（一起听）设置，照 PWA music 设置组。头像卡 tietie 贴贴 / xintiao 心跳。 */
@Serializable
data class MusicSettings(
    val backgrounds: List<MusicBackground> = emptyList(),
    val selectedBackgroundId: String = "",
    val backgroundFill: String = "crop",
    val backgroundBlur: Float = 0f,
    val themeColorArgb: Long = 0L,
    val himName: String = "", val himSignature: String = "",
    val myName: String = "", val mySignature: String = "",
    val lyricSizeSp: Float = 13f,
    val lyricAlign: String = "center",
    val playMode: String = "order",
    val avatarCardStyle: String = "tietie",
    // QQ音乐/网易云登录 Cookie，加密后存本机（照 Virgo qq_music_cookie_enc/netease_cookie_enc），空=没登录
    val qqCookieEnc: String = "",
    val neteaseCookieEnc: String = "",
)
