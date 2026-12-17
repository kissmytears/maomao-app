package me.rerere.rikkahub.data.model

import kotlinx.serialization.Serializable

/** 她自己的一把 key（站子工作台里单独管的，不和服务商里那把重复存）。 */
@Serializable
data class RelayKey(
    val id: String = "",
    val name: String = "",
    val value: String = "",
    val note: String = "",
    val enabled: Boolean = true,
    val addedAt: Long = 0L,
)

/**
 * 站子 = 她自己的 API 工作台一条（宝宝定，2026-12-18 澄清）：
 * 链接台只是学 UI，内容是她自己的服务商/链接/key——控制台链接、签到链接、
 * 关联的服务商（余额走服务商的额度查询真查）、一堆 key 增删改复制。
 * 标签评分照链接台找回（宝宝定）：跑路/有瓜/无签到分类避雷，
 * 优良差是她自己打的、只给自己看（没有匿名评价），列表自动按评分排序。
 * trial/score/checkin/register 是旧字段，只为旧存档兼容保留。
 */
@Serializable
data class RelaySite(
    val id: String = "",
    val name: String = "",
    /** 控制台/官网链接，点开跳浏览器 */
    val url: String = "",
    /** 签到页链接，空则签到时打开控制台链接 */
    val checkinUrl: String = "",
    /** 关联的服务商 id（Settings.providers），空=未关联；余额靠它真查 */
    val providerId: String = "",
    val note: String = "",
    val keys: List<RelayKey> = emptyList(),
    /** 上次点「去签到」的时间，只记打开过，不冒充签到成功 */
    val lastCheckinOpenedAt: Long = 0L,
    /** 旧字段保留兼容存档：列表点开整页详情，不再直接跳转 */
    val directJump: Boolean = false,
    val favorite: Boolean = false,
    val addedAt: Long = 0L,
    /** 她自己打的评价，只给自己看："" 未评 / good 优 / ok 良 / bad 差。自动按评分排序。 */
    val myRating: String = "",
    /** 避雷标签：run 跑路 / melon 有瓜 / nocheckin 无签到，可多选。 */
    val tags: List<String> = emptyList(),
    // ---- 旧链接台字段，兼容旧存档，界面不用 ----
    val trial: String = "",
    val score: Float = 0f,
    val checkin: String = "unknown",
    val register: String = "unknown",
)

/** 工作台默认空着，是她自己的东西，不塞示例站子。 */
val RELAY_SITE_SEEDS: List<RelaySite> = emptyList()

/** 避雷标签 id -> 显示名。 */
val RELAY_TAGS: List<Pair<String, String>> = listOf(
    "run" to "跑路", "melon" to "有瓜", "nocheckin" to "无签到",
)

/** 她自己打的优良差 -> 分数（自动排序用）；未评 0。 */
fun RelaySite.myScore(): Int = when (myRating) {
    "good" -> 10
    "ok" -> 6
    "bad" -> 2
    else -> 0
}

fun RelaySite.myRatingLabel(): String = when (myRating) {
    "good" -> "优"
    "ok" -> "良"
    "bad" -> "差"
    else -> "未评"
}
