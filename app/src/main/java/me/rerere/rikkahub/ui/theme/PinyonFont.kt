package me.rerere.rikkahub.ui.theme

import android.content.Context
import android.util.Base64
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import java.io.File

/**
 * 茉莉旧信花体 Pinyon Script：字体以 base64 文本放在 assets 里，
 * 首次用时解码落到 cacheDir 再加载（不走 res/font 二进制，方便仓库推送）。
 */
@Volatile
private var cachedPinyon: FontFamily? = null

fun pinyonFontFamily(context: Context): FontFamily {
    cachedPinyon?.let { return it }
    val family = runCatching {
        val dir = File(context.cacheDir, "fonts").apply { mkdirs() }
        val file = File(dir, "pinyon_script.ttf")
        if (!file.isFile || file.length() == 0L) {
            val encoded = context.assets.open("fonts/pinyon_script.ttf.b64")
                .bufferedReader().use { it.readText() }
            file.writeBytes(Base64.decode(encoded, Base64.DEFAULT))
        }
        FontFamily(Font(file))
    }.getOrElse { FontFamily.Cursive }
    cachedPinyon = family
    return family
}
