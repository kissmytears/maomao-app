package me.rerere.rikkahub.ui.pages.rooms

/** 一行歌词。timeMs 为 null 是没时间戳的纯文本行。 */
internal data class LyricLine(val timeMs: Int?, val text: String)

private val TIME_TAG = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
private val OFFSET_TAG = Regex("""\[offset:\s*([+-]?\d+)\s*]""", RegexOption.IGNORE_CASE)
private val META_TAG = Regex("""\[(ti|ar|al|by|length|re|ve):.*]""", RegexOption.IGNORE_CASE)

/**
 * 解析 .lrc / 纯文本歌词：
 * - `[mm:ss.xx]` 时间戳，一行多个时间戳就拆成多行（副歌重复那种）；
 * - `[offset:+500]` 整体偏移（正数歌词提前）；
 * - ti/ar/al 等元信息行跳过；
 * - 一行时间戳都没有就按纯文本逐行返回，timeMs 全是 null。
 */
internal fun parseLyrics(raw: String): List<LyricLine> {
    if (raw.isBlank()) return emptyList()
    val offset = OFFSET_TAG.find(raw)?.groupValues?.get(1)?.toIntOrNull() ?: 0
    val timed = mutableListOf<LyricLine>()
    val plain = mutableListOf<LyricLine>()
    raw.lineSequence().forEach { line ->
        val tags = TIME_TAG.findAll(line).toList()
        val text = line.replace(TIME_TAG, "").replace(OFFSET_TAG, "")
            .replace(META_TAG, "").trim()
        if (tags.isEmpty()) {
            if (text.isNotEmpty()) plain += LyricLine(null, text)
        } else if (text.isNotEmpty()) {
            tags.forEach { tag ->
                val minutes = tag.groupValues[1].toIntOrNull() ?: 0
                val seconds = tag.groupValues[2].toIntOrNull() ?: 0
                val fraction = tag.groupValues[3]
                val fractionMs = when (fraction.length) {
                    0 -> 0
                    1 -> fraction.toInt() * 100
                    2 -> fraction.toInt() * 10
                    else -> fraction.take(3).toInt()
                }
                val timeMs = (minutes * 60 + seconds) * 1000 + fractionMs - offset
                timed += LyricLine(timeMs.coerceAtLeast(0), text)
            }
        }
    }
    return if (timed.isNotEmpty()) timed.sortedBy { it.timeMs } else plain
}

/** 当前唱到哪一行：最后一个时间戳 <= 播放进度的行；还没到第一行返回 -1。 */
internal fun currentLyricIndex(lines: List<LyricLine>, positionMs: Int): Int {
    var index = -1
    lines.forEachIndexed { i, line ->
        val time = line.timeMs ?: return@forEachIndexed
        if (time <= positionMs) index = i
    }
    return index
}
