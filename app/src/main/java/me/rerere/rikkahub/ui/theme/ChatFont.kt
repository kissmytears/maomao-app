package me.rerere.rikkahub.ui.theme

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.ChatFontFamily
import me.rerere.rikkahub.data.datastore.DisplaySetting
import me.rerere.rikkahub.data.datastore.ImportedFont
import me.rerere.rikkahub.data.files.FileFolders
import me.rerere.rikkahub.data.files.FileUtils
import java.io.File
import java.util.UUID

val LocalChatFontFamily = staticCompositionLocalOf<FontFamily?> { null }
val LocalUiFontFamily = staticCompositionLocalOf<FontFamily?> { null }

@Composable
fun ChatFontProvider(
    displaySetting: DisplaySetting,
    content: @Composable () -> Unit,
) {
    val chatFontFamily = rememberChatFontFamily(displaySetting)
    CompositionLocalProvider(LocalChatFontFamily provides chatFontFamily) {
        content()
    }
}

/** 正文字体：字体库里选的那款优先，老的单款自定义路径兜底。 */
@Composable
fun rememberChatFontFamily(displaySetting: DisplaySetting): FontFamily {
    val context = LocalContext.current
    return remember(
        displaySetting.chatFontFamily,
        displaySetting.chatCustomFontId,
        displaySetting.chatCustomFontPath,
        displaySetting.importedFonts,
    ) {
        resolveFontFamily(
            context, displaySetting.chatFontFamily,
            displaySetting.importedFonts.firstOrNull { it.id == displaySetting.chatCustomFontId }?.relativePath
                ?: displaySetting.chatCustomFontPath,
        )
    }
}

/** 界面字体：与正文分开选，同样从字体库里挑。 */
@Composable
fun rememberUiFontFamily(displaySetting: DisplaySetting): FontFamily {
    val context = LocalContext.current
    return remember(
        displaySetting.uiFontFamily,
        displaySetting.uiCustomFontId,
        displaySetting.importedFonts,
    ) {
        resolveFontFamily(
            context, displaySetting.uiFontFamily,
            displaySetting.importedFonts.firstOrNull { it.id == displaySetting.uiCustomFontId }?.relativePath
                .orEmpty(),
        )
    }
}

fun DisplaySetting.resolveChatFontFamily(context: Context): FontFamily = resolveFontFamily(
    context, chatFontFamily,
    importedFonts.firstOrNull { it.id == chatCustomFontId }?.relativePath ?: chatCustomFontPath,
)

fun resolveFontFamily(context: Context, family: ChatFontFamily, relativePath: String): FontFamily =
    when (family) {
        ChatFontFamily.DEFAULT -> FontFamily.Default
        ChatFontFamily.SERIF -> FontFamily.Serif
        ChatFontFamily.MONOSPACE -> FontFamily.Monospace
        ChatFontFamily.SCRIPT -> pinyonFontFamily(context)
        ChatFontFamily.CUSTOM -> loadCustomFontFamily(context, relativePath) ?: FontFamily.Default
    }

private fun loadCustomFontFamily(context: Context, relativePath: String): FontFamily? {
    val file = resolveFilesDirFile(context, relativePath) ?: return null
    if (!file.isFile) return null
    return runCatching {
        Typeface.createFromFile(file)
        FontFamily(Font(file))
    }.getOrNull()
}

private fun resolveFilesDirFile(context: Context, relativePath: String): File? {
    if (relativePath.isBlank()) return null
    val filesDir = runCatching { context.filesDir.canonicalFile }.getOrNull() ?: return null
    val file = runCatching { File(filesDir, relativePath).canonicalFile }.getOrNull() ?: return null
    return file.takeIf { it.path.startsWith("${filesDir.path}${File.separator}") }
}

val FontImportMimeTypes = arrayOf(
    "font/*",
    "application/x-font-ttf",
    "application/x-font-otf",
    "application/vnd.ms-opentype",
    "application/octet-stream",
    "*/*",
)

private val FontExtensions = setOf("ttf", "otf", "ttc")

/**
 * 导入一款字体进字体库：复制到 filesDir/fonts 下独立文件，不动库里已有的其他字体。
 * 校验不过（不是字体文件）直接抛错，调用方提示失败。
 */
fun importFontToLibrary(context: Context, uri: Uri): ImportedFont {
    val displayName = FileUtils.getFileNameFromUri(context, uri)?.takeIf { it.isNotBlank() }
        ?: "custom_font"
    val extension = displayName.substringAfterLast('.', "")
        .lowercase()
        .takeIf { it in FontExtensions }
        ?: "ttf"
    val fontDir = File(context.filesDir, FileFolders.FONTS).apply { mkdirs() }
    val id = UUID.randomUUID().toString()
    val targetFile = File(fontDir, "font_$id.$extension")
    val tempFile = File(fontDir, "font_import_$id.tmp")
    try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            tempFile.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Unable to open selected font")
        runCatching { Typeface.createFromFile(tempFile) }
            .onFailure { throw IllegalArgumentException(it.message ?: "Invalid font file", it) }
        check(tempFile.renameTo(targetFile)) { "Unable to save selected font" }
    } catch (error: Throwable) {
        tempFile.delete()
        throw error
    }
    val relativePath = FileUtils.getRelativePathInFilesDir(context.filesDir, targetFile)
        ?: "${FileFolders.FONTS}/${targetFile.name}"
    return ImportedFont(id = id, name = displayName, relativePath = relativePath)
}

/** 从字体库删一款：只删它自己的文件。 */
fun deleteLibraryFontFile(context: Context, relativePath: String) {
    resolveFilesDirFile(context, relativePath)?.delete()
}
