package me.rerere.rikkahub.ui.theme

import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.data.datastore.ChatBackgroundEntry
import me.rerere.rikkahub.data.datastore.ChatFontFamily
import me.rerere.rikkahub.data.datastore.DisplaySetting

/**
 * 自定义 CSS（原生版）：只认变量，不执行任意 CSS。
 * 写法照 Float/网页习惯：--bubble-radius: 18px; --bubble-user: #FFD6E8;
 * 点「应用 CSS」时把变量写回 DisplaySetting 对应字段，聊天页真生效。
 * 不认识的变量忽略，不报错、不乱改。
 */
fun applyCustomCss(ds: DisplaySetting, css: String): DisplaySetting {
    var out = ds.copy(customCss = css)
    val vars = Regex("""--([a-zA-Z0-9-]+)\s*:\s*([^;}\n]+)""").findAll(css)
        .associate { it.groupValues[1].lowercase() to it.groupValues[2].trim() }
    fun num(name: String): Float? =
        vars[name]?.removeSuffix("px")?.removeSuffix("dp")?.removeSuffix("%")?.trim()?.toFloatOrNull()
    fun color(name: String): Long? {
        val v = vars[name] ?: return null
        val hex = v.removePrefix("#")
        return when (hex.length) {
            6 -> ("FF$hex").toLongOrNull(16)
            8 -> hex.toLongOrNull(16)
            else -> null
        }
    }
    num("bubble-radius")?.let { out = out.copy(bubbleCornerDp = it.coerceIn(0f, 32f)) }
    num("bubble-tail-radius")?.let { out = out.copy(bubbleTailCornerDp = it.coerceIn(0f, 24f)) }
    num("bubble-width")?.let {
        val r = if (it > 1f) it / 100f else it
        out = out.copy(bubbleWidthRatio = r.coerceIn(0.5f, 1f))
    }
    num("bubble-opacity")?.let {
        val r = if (it > 1f) it / 100f else it
        out = out.copy(bubbleOpacity = r.coerceIn(0.1f, 1f))
    }
    num("bubble-shadow")?.let { out = out.copy(bubbleShadowDp = it.coerceIn(0f, 12f)) }
    color("bubble-user")?.let { out = out.copy(bubbleUserColorArgb = it) }
    color("bubble-his")?.let { out = out.copy(bubbleAssistantColorArgb = it) }
    color("bubble-assistant")?.let { out = out.copy(bubbleAssistantColorArgb = it) }
    num("avatar-size")?.let { out = out.copy(avatarSizeDp = it.coerceIn(20f, 48f)) }
    color("avatar-frame-color")?.let { out = out.copy(avatarFrameColorArgb = it, avatarFrameMineColorArgb = it, avatarFrameHisColorArgb = it) }
    vars["avatar-frame"]?.let {
        if (it in listOf("none", "ring", "double", "pearl", "dashed")) out = out.copy(avatarFrame = it, avatarFrameMine = it, avatarFrameHis = it)
    }
    num("font-scale")?.let { out = out.copy(fontSizeRatio = it.coerceIn(0.8f, 1.4f)) }
    num("line-height")?.let { out = out.copy(lineHeightRatio = it.coerceIn(0.8f, 2f)) }
    num("message-spacing")?.let { out = out.copy(messageSpacingDp = it.coerceIn(2f, 32f)) }
    num("topbar-opacity")?.let {
        val r = if (it > 1f) it / 100f else it
        out = out.copy(topBarOpacity = r.coerceIn(0.2f, 1f))
    }
    vars["topbar-style"]?.let {
        if (it in listOf("capsule", "rounded", "plain")) out = out.copy(topBarStyle = it)
    }
    num("input-radius")?.let { out = out.copy(inputCornerDp = it.coerceIn(0f, 40f)) }
    num("input-opacity")?.let {
        val r = if (it > 1f) it / 100f else it
        out = out.copy(inputOpacity = r.coerceIn(0.2f, 1f))
    }
    num("background-blur")?.let { out = out.copy(chatBackgroundBlurDp = it.coerceIn(0f, 40f)) }
    num("background-dim")?.let {
        val r = if (it > 1f) it / 100f else it
        out = out.copy(chatBackgroundDim = r.coerceIn(0f, 0.9f))
    }
    // 壁纸：CSS 写了才换，没写不换（宝宝定）。--background-image: url(...) / --wallpaper: ...
    cssBackgroundImage(css)?.let { uri ->
        val entry = ChatBackgroundEntry(id = "css-background", uri = uri, name = "CSS 壁纸")
        out = out.copy(
            chatBackgrounds = out.chatBackgrounds.filter { it.id != entry.id } + entry,
            chatBackgroundSelectedId = entry.id,
        )
    }
    color("quote-color")?.let { out = out.copy(quoteColorArgb = it, enableQuoteHighlight = true) }
    return out
}

/** 把当前外观导出成 CSS 变量文本，可粘贴分享/再导入。 */
fun exportCustomCss(ds: DisplaySetting): String {
    fun hex(argb: Long) = if (argb == 0L) "transparent" else "#%08X".format(argb)
    return """
        :root {
          --bubble-radius: ${ds.bubbleCornerDp.toInt()}px;
          --bubble-tail-radius: ${ds.bubbleTailCornerDp.toInt()}px;
          --bubble-width: ${(ds.bubbleWidthRatio * 100).toInt()}%;
          --bubble-opacity: ${ds.bubbleOpacity};
          --bubble-shadow: ${ds.bubbleShadowDp.toInt()}px;
          --bubble-user: ${hex(ds.bubbleUserColorArgb)};
          --bubble-his: ${hex(ds.bubbleAssistantColorArgb)};
          --avatar-size: ${ds.avatarSizeDp.toInt()}px;
          --avatar-frame: ${ds.avatarFrame};
          --avatar-frame-color: ${hex(ds.avatarFrameColorArgb)};
          --font-scale: ${ds.fontSizeRatio};
          --line-height: ${ds.lineHeightRatio};
          --message-spacing: ${ds.messageSpacingDp.toInt()}px;
          --topbar-style: ${ds.topBarStyle};
          --topbar-opacity: ${ds.topBarOpacity};
          --input-radius: ${ds.inputCornerDp.toInt()}px;
          --input-opacity: ${ds.inputOpacity};
          --background-blur: ${ds.chatBackgroundBlurDp.toInt()}px;
          --background-dim: ${ds.chatBackgroundDim};${ds.chatBackgrounds.firstOrNull { it.id == ds.chatBackgroundSelectedId }?.let { "\n          --background-image: url(${it.uri});" } ?: ""}
        }
    """.trimIndent()
}


/** CSS 里写的壁纸地址；没写返回 null（不换背景）。 */
fun cssBackgroundImage(css: String): String? {
    val vars = Regex("""--([a-zA-Z0-9-]+)\s*:\s*([^;}\n]+)""").findAll(css)
        .associate { it.groupValues[1].lowercase() to it.groupValues[2].trim() }
    val raw = vars["background-image"] ?: vars["chat-background"] ?: vars["wallpaper"] ?: return null
    val uri = raw.removePrefix("url(").removeSuffix(")").trim().trim('"', '\'')
    return uri.takeIf {
        it.startsWith("http://") || it.startsWith("https://") ||
            it.startsWith("file://") || it.startsWith("content://")
    }
}

/**
 * 美化包只存外观（宝宝定）：头像、昵称、顶栏备注文字、背景图仓库、字体库与本机字体路径
 * 都不进包；功能开关（通知/粘贴/发送键行为等）也不进包，换包时保留她现在的。
 * 背景图只认 CSS：存包时把在用壁纸写进 customCss 的 --background-image，
 * 换包时 CSS 写了才换、没写不换。
 */
fun DisplaySetting.appearancePackCopy(): DisplaySetting {
    val selectedBg = chatBackgrounds.firstOrNull { it.id == chatBackgroundSelectedId }
    val css = when {
        cssBackgroundImage(customCss) != null -> customCss
        selectedBg != null -> (customCss.trim() + "\n:root { --background-image: url(${selectedBg.uri}); }").trim()
        else -> customCss
    }
    return copy(
        userAvatar = Avatar.Dummy,
        userNickname = "",
        avatarFrameMineImage = "",
        avatarFrameHisImage = "",
        topBarHisRemarkCustom = "",
        topBarHimRemark = "",
        topBarDoubleRemarkCustom = "",
        chatBackgrounds = emptyList(),
        chatBackgroundSelectedId = "",
        importedFonts = emptyList(),
        chatCustomFontPath = "",
        chatCustomFontName = "",
        chatCustomFontId = "",
        uiCustomFontId = "",
        chatFontFamily = if (chatFontFamily == ChatFontFamily.CUSTOM) ChatFontFamily.DEFAULT else chatFontFamily,
        uiFontFamily = if (uiFontFamily == ChatFontFamily.CUSTOM) ChatFontFamily.DEFAULT else uiFontFamily,
        customCss = css,
    )
}

/** 换美化包：外观整套换，个人与功能字段保留现在的；壁纸只在包的 CSS 写了才换。 */
fun DisplaySetting.mergedWithAppearancePack(pack: DisplaySetting): DisplaySetting {
    val clean = pack.appearancePackCopy()
    val merged = clean.copy(
        userAvatar = userAvatar,
        userNickname = userNickname,
        avatarFrameMineImage = avatarFrameMineImage,
        avatarFrameHisImage = avatarFrameHisImage,
        topBarHisRemarkCustom = topBarHisRemarkCustom,
        topBarHimRemark = topBarHimRemark,
        topBarDoubleRemarkCustom = topBarDoubleRemarkCustom,
        chatBackgrounds = chatBackgrounds,
        chatBackgroundSelectedId = chatBackgroundSelectedId,
        importedFonts = importedFonts,
        chatCustomFontPath = chatCustomFontPath,
        chatCustomFontName = chatCustomFontName,
        chatCustomFontId = chatCustomFontId,
        uiCustomFontId = uiCustomFontId,
        // 字体选择是外观，但选了本机导入字体时包里没有那款，保留现在的字体选择
        chatFontFamily = if (chatFontFamily == ChatFontFamily.CUSTOM) chatFontFamily else clean.chatFontFamily,
        uiFontFamily = if (uiFontFamily == ChatFontFamily.CUSTOM) uiFontFamily else clean.uiFontFamily,
        // 功能开关不跟美化包走
        updateCheckDisabledUntilEpochMillis = updateCheckDisabledUntilEpochMillis,
        enableMessageGenerationHapticEffect = enableMessageGenerationHapticEffect,
        skipCropImage = skipCropImage,
        imageCompressMaxEdge = imageCompressMaxEdge,
        enableNotificationOnMessageGeneration = enableNotificationOnMessageGeneration,
        enableLiveUpdateNotification = enableLiveUpdateNotification,
        enableFloatingChatWindow = enableFloatingChatWindow,
        ttsOnlyReadQuoted = ttsOnlyReadQuoted,
        ttsOnlyReadOutsideBrackets = ttsOnlyReadOutsideBrackets,
        autoPlayTTSAfterGeneration = autoPlayTTSAfterGeneration,
        voiceModeListenWhileReplying = voiceModeListenWhileReplying,
        pasteLongTextAsFile = pasteLongTextAsFile,
        pasteLongTextThreshold = pasteLongTextThreshold,
        sendOnEnter = sendOnEnter,
        chatScrollMode = chatScrollMode,
        swipeToConversationMap = swipeToConversationMap,
        enableVolumeKeyScroll = enableVolumeKeyScroll,
        volumeKeyScrollRatio = volumeKeyScrollRatio,
        conversationSortOrder = conversationSortOrder,
    )
    // CSS 写了壁纸才换背景，没写上面保留的背景原样不动
    return if (cssBackgroundImage(clean.customCss) != null) {
        applyCustomCss(merged, clean.customCss)
    } else merged
}
