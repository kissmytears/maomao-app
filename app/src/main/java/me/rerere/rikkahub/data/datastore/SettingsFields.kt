package me.rerere.rikkahub.data.datastore

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import me.rerere.ai.core.ReasoningLevel
import me.rerere.rikkahub.utils.JsonInstant
import kotlin.reflect.KProperty1
import kotlin.uuid.Uuid

/**
 * [Settings] 的一个字段和它在 DataStore 里的 key 的对应关系。
 *
 * 读、写、判断有没有变化都从这里走，新增字段只要在 [SETTINGS_FIELDS] 里加一行。
 */
internal class SettingsField<T, P : Any>(
    val key: Preferences.Key<P>,
    val property: KProperty1<Settings, T>,
    private val set: Settings.(T) -> Settings,
    private val encode: (T) -> P?,
    private val decode: (P) -> T,
) {
    fun changed(old: Settings, new: Settings): Boolean = property.get(old) != property.get(new)

    /** key 不存在时保留 [settings] 里原有的值。 */
    fun read(preferences: Preferences, settings: Settings): Settings {
        val stored = preferences[key] ?: return settings
        return settings.set(decode(stored))
    }

    /** 把这个字段恢复成 key 不存在时的取值。 */
    fun reset(settings: Settings): Settings = settings.set(property.get(MISSING_KEY_DEFAULTS))

    /** 编码结果为 null 时删除 key。 */
    fun write(preferences: MutablePreferences, settings: Settings) {
        val encoded = encode(property.get(settings))
        if (encoded != null) preferences[key] = encoded else preferences.remove(key)
    }
}

/** 原样存取的基本类型。 */
private fun <T : Any> plain(
    key: Preferences.Key<T>,
    property: KProperty1<Settings, T>,
    set: Settings.(T) -> Settings,
) = SettingsField(key, property, set, encode = { it }, decode = { it })

/** 存成 JSON 字符串。 */
private inline fun <reified T> json(
    key: Preferences.Key<String>,
    property: KProperty1<Settings, T>,
    noinline set: Settings.(T) -> Settings,
) = SettingsField(
    key,
    property,
    set,
    encode = { JsonInstant.encodeToString(it) },
    decode = { JsonInstant.decodeFromString<T>(it) },
)

private fun uuid(
    key: Preferences.Key<String>,
    property: KProperty1<Settings, Uuid>,
    set: Settings.(Uuid) -> Settings,
) = SettingsField(key, property, set, encode = { it.toString() }, decode = { Uuid.parse(it) })

/** 存枚举名，认不出的值按 AUTO 处理。 */
private fun reasoningLevel(
    key: Preferences.Key<String>,
    property: KProperty1<Settings, ReasoningLevel>,
    set: Settings.(ReasoningLevel) -> Settings,
) = SettingsField(
    key,
    property,
    set,
    encode = { it.name },
    decode = { name -> ReasoningLevel.entries.find { it.name == name } ?: ReasoningLevel.AUTO },
)

internal val SETTINGS_FIELDS: List<SettingsField<*, *>> = with(SettingsStore) {
    listOf(
        // UI设置
        plain(THEME_ID, Settings::themeId) { copy(themeId = it) },
        json(CUSTOM_THEMES, Settings::customThemes) { copy(customThemes = it) },
        plain(CARD_TEXTURE, Settings::cardTexture) { copy(cardTexture = it) },
        plain(CUSTOM_THEME_COLOR, Settings::customThemeColorArgb) { copy(customThemeColorArgb = it) },
        plain(CARD_MATERIAL, Settings::cardMaterial) { copy(cardMaterial = it) },
        plain(DESKTOP_LAYOUT, Settings::desktopLayout) { copy(desktopLayout = it) },
        json(DESKTOP_STYLE, Settings::desktopStyle) { copy(desktopStyle = it) },
        json(DIARY_ENTRIES, Settings::diaryEntries) { copy(diaryEntries = it) },
        json(MOMENT_POSTS, Settings::momentPosts) { copy(momentPosts = it) },
        plain(DIARY_AI_READ, Settings::diaryAiRead) { copy(diaryAiRead = it) },
        json(ANNIVERSARIES, Settings::anniversaries) { copy(anniversaries = it) },
        json(LETTERS, Settings::letters) { copy(letters = it) },
        plain(SPLASH_ENABLED, Settings::splashEnabled) { copy(splashEnabled = it) },
        json(DESKTOP_SCHEMES, Settings::desktopSchemes) { copy(desktopSchemes = it) },
        json(CHAT_APPEARANCE_PACKS, Settings::chatAppearancePacks) { copy(chatAppearancePacks = it) },
        plain(ACTIVE_DESKTOP_SCHEME, Settings::activeDesktopSchemeId) { copy(activeDesktopSchemeId = it) },
        json(STICKER_PACKS, Settings::stickerPacks) { copy(stickerPacks = it) },
        json(STICKERS, Settings::stickers) { copy(stickers = it) },
        json(DESKTOP_PHOTO_WIDGETS, Settings::desktopPhotoWidgets) { copy(desktopPhotoWidgets = it) },
        json(COTTAGE_APP_ORDER, Settings::cottageAppOrder) { copy(cottageAppOrder = it) },
        json(COTTAGE_HIDDEN_APPS, Settings::cottageHiddenApps) { copy(cottageHiddenApps = it) },
        json(ALBUM_PHOTOS, Settings::albumPhotos) { copy(albumPhotos = it) },
        json(BOOKS, Settings::books) { copy(books = it) },
        json(READING_SESSIONS, Settings::readingSessions) { copy(readingSessions = it) },
        json(MOOD_ENTRIES, Settings::moodEntries) { copy(moodEntries = it) },
        json(CYCLE_ENTRIES, Settings::cycleEntries) { copy(cycleEntries = it) },
        plain(SPACE_INTRO, Settings::spaceIntro) { copy(spaceIntro = it) },
        json(MY_PROFILE, Settings::myProfile) { copy(myProfile = it) },
        plain(SPACE_INTRO_FOR_HIM, Settings::spaceIntroForHim) { copy(spaceIntroForHim = it) },
        plain(DESK_NOTE, Settings::deskNote) { copy(deskNote = it) },
        plain(MET_EPOCH_DAY, Settings::metEpochDay) { copy(metEpochDay = it) },
        json(MUSIC_TRACKS, Settings::musicTracks) { copy(musicTracks = it) },
        json(MUSIC_SETTINGS, Settings::musicSettings) { copy(musicSettings = it) },
        json(ENV_SETTINGS, Settings::envSettings) { copy(envSettings = it) },
        json(NOTEBOOK_ENTRIES, Settings::notebookEntries) { copy(notebookEntries = it) },
        json(MINI_APPS, Settings::miniApps) { copy(miniApps = it) },
        plain(PATROL_ENABLED, Settings::patrolEnabled) { copy(patrolEnabled = it) },
        plain(APP_LOCK_ENABLED, Settings::appLockEnabled) { copy(appLockEnabled = it) },
        plain(HIDE_DRAWER, Settings::hideDrawer) { copy(hideDrawer = it) },
        json(APP_LOCK_PACKAGES, Settings::appLockPackages) { copy(appLockPackages = it) },
        json(HIM_DIARY_SCHEDULE, Settings::himDiarySchedule) { copy(himDiarySchedule = it) },
        json(HIM_MOMENT_SCHEDULE, Settings::himMomentSchedule) { copy(himMomentSchedule = it) },
        json(DISPLAY_SETTING, Settings::displaySetting) { copy(displaySetting = it) },
        json(NETWORK_SETTING, Settings::networkSetting) { copy(networkSetting = it) },
        plain(DEVELOPER_MODE, Settings::developerMode) { copy(developerMode = it) },

        // 模型选择
        json(FAVORITE_MODELS, Settings::favoriteModels) { copy(favoriteModels = it) },
        uuid(SELECT_MODEL, Settings::chatModelId) { copy(chatModelId = it) },
        uuid(FAST_MODEL, Settings::fastModelId) { copy(fastModelId = it) },
        reasoningLevel(FAST_MODEL_REASONING_LEVEL, Settings::fastModelReasoningLevel) {
            copy(fastModelReasoningLevel = it)
        },
        SettingsField(
            MEMORY_MODEL,
            Settings::memoryModelId,
            { copy(memoryModelId = it) },
            // 没设置时不存这个 key
            encode = { it?.toString() },
            decode = { Uuid.parse(it) },
        ),
        reasoningLevel(MEMORY_MODEL_REASONING_LEVEL, Settings::memoryModelReasoningLevel) {
            copy(memoryModelReasoningLevel = it)
        },
        uuid(TRANSLATE_MODEL, Settings::translateModeId) { copy(translateModeId = it) },
        plain(ENABLE_SUGGESTION, Settings::enableSuggestion) { copy(enableSuggestion = it) },
        uuid(IMAGE_GENERATION_MODEL, Settings::imageGenerationModelId) { copy(imageGenerationModelId = it) },
        plain(ENABLE_AUTO_TITLE, Settings::enableAutoTitle) { copy(enableAutoTitle = it) },
        plain(TITLE_PROMPT, Settings::titlePrompt) { copy(titlePrompt = it) },
        plain(TRANSLATION_PROMPT, Settings::translatePrompt) { copy(translatePrompt = it) },
        plain(TRANSLATE_THINKING_BUDGET, Settings::translateThinkingBudget) { copy(translateThinkingBudget = it) },
        plain(TRANSLATE_TARGET_LANGUAGE, Settings::translateTargetLanguage) { copy(translateTargetLanguage = it) },
        plain(AUTO_TRANSLATE_REASONING, Settings::autoTranslateReasoning) { copy(autoTranslateReasoning = it) },
        plain(SUGGESTION_PROMPT, Settings::suggestionPrompt) { copy(suggestionPrompt = it) },
        uuid(OCR_MODEL, Settings::ocrModelId) { copy(ocrModelId = it) },
        plain(OCR_PROMPT, Settings::ocrPrompt) { copy(ocrPrompt = it) },
        plain(COMPRESS_PROMPT, Settings::compressPrompt) { copy(compressPrompt = it) },

        // 自动压缩
        plain(ENABLE_AUTO_COMPRESS, Settings::enableAutoCompress) { copy(enableAutoCompress = it) },
        plain(AUTO_COMPRESS_THRESHOLD, Settings::autoCompressThreshold) { copy(autoCompressThreshold = it) },
        plain(AUTO_COMPRESS_MESSAGE_COUNT, Settings::autoCompressMessageCount) { copy(autoCompressMessageCount = it) },

        // 提供商
        json(PROVIDERS, Settings::providers) { copy(providers = it) },
        json(RELAY_SITES, Settings::relaySites) { copy(relaySites = it) },

        // 助手
        uuid(SELECT_ASSISTANT, Settings::assistantId) { copy(assistantId = it) },
        json(ASSISTANTS, Settings::assistants) { copy(assistants = it) },
        json(ASSISTANT_TAGS, Settings::assistantTags) { copy(assistantTags = it) },

        // 搜索
        json(SEARCH_SERVICES, Settings::searchServices) { copy(searchServices = it) },
        json(SEARCH_COMMON, Settings::searchCommonOptions) { copy(searchCommonOptions = it) },
        plain(SEARCH_SELECTED, Settings::searchServiceSelected) { copy(searchServiceSelected = it) },

        // MCP
        json(MCP_SERVERS, Settings::mcpServers) { copy(mcpServers = it) },

        // WebDAV
        json(WEBDAV_CONFIG, Settings::webDavConfig) { copy(webDavConfig = it) },

        // S3
        json(S3_CONFIG, Settings::s3Config) { copy(s3Config = it) },
        json(UPLOAD_S3_CONFIG, Settings::uploadS3Config) { copy(uploadS3Config = it) },

        // 媒体生成
        json(MEDIA_GENERATION_PROVIDERS, Settings::mediaGenerationProviders) { copy(mediaGenerationProviders = it) },

        // TTS
        json(TTS_PROVIDERS, Settings::ttsProviders) { copy(ttsProviders = it) },
        uuid(SELECTED_TTS_PROVIDER, Settings::selectedTTSProviderId) { copy(selectedTTSProviderId = it) },
        plain(DEFAULT_TTS_PLAYBACK_SPEED, Settings::defaultTTSPlaybackSpeed) { copy(defaultTTSPlaybackSpeed = it) },

        // ASR
        json(ASR_PROVIDERS, Settings::asrProviders) { copy(asrProviders = it) },
        SettingsField(
            SELECTED_ASR_PROVIDER,
            Settings::selectedASRProviderId,
            { copy(selectedASRProviderId = it) },
            // 没选时不存这个 key
            encode = { it?.toString() },
            decode = { Uuid.parse(it) },
        ),

        // Web Server
        plain(WEB_SERVER_ENABLED, Settings::webServerEnabled) { copy(webServerEnabled = it) },
        plain(WEB_SERVER_PORT, Settings::webServerPort) { copy(webServerPort = it) },
        plain(WEB_SERVER_JWT_ENABLED, Settings::webServerJwtEnabled) { copy(webServerJwtEnabled = it) },
        plain(WEB_SERVER_ACCESS_PASSWORD, Settings::webServerAccessPassword) { copy(webServerAccessPassword = it) },
        plain(WEB_SERVER_LOCALHOST_ONLY, Settings::webServerLocalhostOnly) { copy(webServerLocalhostOnly = it) },

        // 提示词注入
        json(MODE_INJECTIONS, Settings::modeInjections) { copy(modeInjections = it) },
        json(LOREBOOKS, Settings::lorebooks) { copy(lorebooks = it) },
        json(QUICK_MESSAGES, Settings::quickMessages) { copy(quickMessages = it) },

        // 备份提醒
        json(BACKUP_REMINDER_CONFIG, Settings::backupReminderConfig) { copy(backupReminderConfig = it) },

        // 赞助提醒
        plain(SPONSOR_ALERT_DISMISSED_AT, Settings::sponsorAlertDismissedAt) { copy(sponsorAlertDismissedAt = it) },

        // 短期召回
        plain(RECALL_ENABLED, Settings::recallEnabled) { copy(recallEnabled = it) },
        plain(VECTOR_RECALL_ENABLED, Settings::vectorRecallEnabled) { copy(vectorRecallEnabled = it) },
        json(RECALL_FILLER_WORDS, Settings::recallFillerWords) { copy(recallFillerWords = it) },
    )
}

/**
 * key 不存在时各字段的取值。
 *
 * 和 [Settings] 构造函数的默认值只有一处不同，沿用的是一直以来的读取行为：没选过的模型指向内置的自动模型。
 */
private val MISSING_KEY_DEFAULTS = Settings(
    chatModelId = DEFAULT_AUTO_MODEL_ID,
    fastModelId = DEFAULT_AUTO_MODEL_ID,
    translateModeId = DEFAULT_AUTO_MODEL_ID,
)

/** 解码出的是盘上的原始值，还没有经过 [normalized]。 */
internal fun Preferences.toSettings(): Settings =
    SETTINGS_FIELDS.fold(MISSING_KEY_DEFAULTS) { settings, field -> field.read(this, settings) }

/**
 * 把 [settings] 写进 Preferences。
 *
 * 给了 [persisted]（盘上现有的那一份）时只写和它不同的字段：整份设置的 JSON 编码很重，没变的字段不用重新编码。
 */
internal fun MutablePreferences.putSettings(settings: Settings, persisted: Settings? = null) {
    SETTINGS_FIELDS.forEach { field ->
        if (persisted == null || field.changed(persisted, settings)) {
            field.write(this, settings)
        }
    }
}
