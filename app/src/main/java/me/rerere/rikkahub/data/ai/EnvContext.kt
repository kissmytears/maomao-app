package me.rerere.rikkahub.data.ai

import java.time.LocalDateTime
import kotlin.math.roundToInt
import me.rerere.rikkahub.data.model.EnvSettings

/**
 * 环境感知文本（照小猫屋 PWA maomao.env 的 prompt 拼法）：
 * 时间开着就告诉他日期/星期/时段；地点开着且填了城市，
 * 再带上缓存天气（只认同城市的缓存）。两个都关返回空串，他什么也看不到。
 */
fun envNowText(now: LocalDateTime = LocalDateTime.now()): String {
    val week = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")[now.dayOfWeek.value - 1]
    val part = when (now.hour) {
        in 0..4 -> "凌晨"
        in 5..7 -> "清晨"
        in 8..10 -> "上午"
        in 11..12 -> "中午"
        in 13..17 -> "下午"
        in 18..22 -> "晚上"
        else -> "深夜"
    }
    return "${now.year}年${now.monthValue}月${now.dayOfMonth}日 $week $part " +
        "%02d:%02d".format(now.hour, now.minute)
}

fun buildEnvPrompt(env: EnvSettings, who: String = "宝宝"): String {
    val lines = mutableListOf<String>()
    if (env.time) lines += "现在是${envNowText()}。"
    if (env.place && env.city.isNotBlank()) {
        val detail = if (env.detail.isNotBlank()) "（${env.detail}）" else ""
        val weather = if (env.weatherCity == env.city && env.weatherTemp != null) {
            val code = env.weatherCode?.let { weatherCodeText(it) } ?: ""
            val feel = env.weatherFeel?.let { "，体感${it.roundToInt()}°C" } ?: ""
            "，$code，${env.weatherTemp.roundToInt()}°C$feel"
        } else ""
        lines += "$who 在${env.city}$detail$weather。"
    }
    return lines.joinToString("\n")
}
