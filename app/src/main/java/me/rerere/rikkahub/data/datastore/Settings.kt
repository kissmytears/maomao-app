package me.rerere.rikkahub.data.datastore

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import me.rerere.ai.core.ReasoningLevel
import me.rerere.ai.provider.ProviderSetting
import me.rerere.asr.ASRProviderSetting
import me.rerere.mediagen.provider.MediaGenerationProviderSetting
import me.rerere.rikkahub.data.ai.mcp.McpServerConfig
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_OCR_PROMPT
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_SUGGESTION_PROMPT
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_TITLE_PROMPT
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_TRANSLATION_PROMPT
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Anniversary
import me.rerere.rikkahub.data.model.DiaryEntry
import me.rerere.rikkahub.data.model.NotebookEntry
import me.rerere.rikkahub.data.model.MiniAppEntry
import me.rerere.rikkahub.data.model.LetterEntry
import me.rerere.rikkahub.data.model.AlbumPhoto
import me.rerere.rikkahub.data.model.BookEntry
import me.rerere.rikkahub.data.model.MomentPost
import me.rerere.rikkahub.data.model.CycleEntry
import me.rerere.rikkahub.data.model.MoodEntry
import me.rerere.rikkahub.data.model.MusicTrack
import me.rerere.rikkahub.data.model.EnvSettings
import me.rerere.rikkahub.data.model.MusicSettings
import me.rerere.rikkahub.data.model.StickerItem
import me.rerere.rikkahub.data.model.StickerPack
import me.rerere.rikkahub.data.model.RelaySite
import me.rerere.rikkahub.data.model.RELAY_SITE_SEEDS
import me.rerere.rikkahub.data.model.DesktopPhotoWidget
import me.rerere.rikkahub.data.model.EndlessSummerArchive
import me.rerere.rikkahub.data.model.HimSchedule
import me.rerere.rikkahub.data.model.ReadingSession
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.data.model.Lorebook
import me.rerere.rikkahub.data.model.PromptInjection
import me.rerere.rikkahub.data.model.QuickMessage
import me.rerere.rikkahub.data.model.Tag
import me.rerere.rikkahub.data.sync.s3.S3Config
import me.rerere.rikkahub.ui.theme.CustomTheme
import me.rerere.rikkahub.ui.theme.PresetThemes
import me.rerere.search.SearchCommonOptions
import me.rerere.search.SearchServiceOptions
import me.rerere.tts.provider.TTSProviderSetting
import kotlin.uuid.Uuid

@Serializable
data class Settings(
    @Transient
    val init: Boolean = false,
    val themeId: String = PresetThemes[0].id,
    val customThemes: List<CustomTheme> = emptyList(),
    // 卡片质感三套皮肤：kitty_stamp 冰透白 / lilac_letter 梦境亚克力果冻（默认，Virgo 那套）/ jasmine_letter 纸质
    val cardTexture: String = "lilac_letter",
    // 材质三档：solid 纯色 / frosted 磨砂玻璃 / liquid 液态玻璃
    val cardMaterial: String = "solid",
    // 自定义主题色 ARGB，0=未选；themeId="custom_accent" 时生效
    val customThemeColorArgb: Long = 0L,
    // 桌面布局：桌面顺序|Dock 顺序，逗号分隔入口 id，空=默认
    val desktopLayout: String = "",
    // PWA 桌面美化：壁纸/图标/组件/效果，照 Float 个性化面板三页
    val desktopStyle: DesktopStyle = DesktopStyle(),
    // 陪伴房间：日记与朋友圈，本地持久化
    val diaryEntries: List<DiaryEntry> = emptyList(),
    val momentPosts: List<MomentPost> = emptyList(),
    // 允许 AI 读日记（他写日记/评论时可参考最近日记）
    val diaryAiRead: Boolean = true,
    // 纪念日列表（已经 N 天 / 还有 N 天）
    val anniversaries: List<Anniversary> = emptyList(),
    // 无尽夏：压缩后/手动存档的摘要+原文，按日期铺满屏幕翻；壁纸可换，空=粉色氛围底
    val endlessSummerArchives: List<EndlessSummerArchive> = emptyList(),
    // 支线对话 id（新支线 fork 出来的自动记这里，长按可手动挪主线/支线；其余非主窗口都算主线）
    val branchConversationIds: List<String> = emptyList(),
    val endlessSummerWallpaper: String = "",
    // 信箱：她写的信存本地
    val letters: List<LetterEntry> = emptyList(),
    // 开屏（旋转木马语气骨架）：启动先看开屏，点一下进桌面；可关
    val splashEnabled: Boolean = true,
    // 桌面美化方案：可存多套整套切换，导入导出 JSON（照 PWA/Float 主题包）
    val desktopSchemes: List<DesktopThemeScheme> = emptyList(),
    // 聊天美化包：整套聊天外观存多套/导入导出（Virgo 主题包，结合家里）
    val chatAppearancePacks: List<ChatAppearancePack> = emptyList(),
    val activeDesktopSchemeId: String = "",
    // 表情包：包 + 图（图本体复制进 app 文件目录），收藏标记在图上
    val stickerPacks: List<StickerPack> = emptyList(),
    val stickers: List<StickerItem> = emptyList(),
    // 桌面图片小组件：可放多张，顺序即显示顺序
    val desktopPhotoWidgets: List<DesktopPhotoWidget> = emptyList(),
    // 小应用库：小屋应用的顺序与隐藏名单（id 见 CottageAppLibrary），空=默认全显
    val cottageAppOrder: List<String> = emptyList(),
    val cottageHiddenApps: List<String> = emptyList(),
    // 收尾批房间落库：相册 / 书房书架 / 阅读统计 / 心情曲线 / 音乐列表
    val albumPhotos: List<AlbumPhoto> = emptyList(),
    val books: List<BookEntry> = emptyList(),
    val readingSessions: List<ReadingSession> = emptyList(),
    val moodEntries: List<MoodEntry> = emptyList(),
    val cycleEntries: List<CycleEntry> = emptyList(),
    // IB 思路重写：Space 简介（可设只给自己看）、桌面便笺、相遇日
    val spaceIntro: String = "",
    // 我的账号（照 PWA 设置·我的账号）：名字/想被叫作/关于我/希望他怎么对你 每次聊天发给他，其余只显示
    val myProfile: MyProfile = MyProfile(),
    val spaceIntroForHim: Boolean = true,
    val deskNote: String = "",
    val metEpochDay: Long = 0L,
    val musicTracks: List<MusicTrack> = emptyList(),
    val musicSettings: MusicSettings = MusicSettings(),
    // 环境感知：时间/地点天气，他回话前知道（照小猫屋 PWA）
    val envSettings: EnvSettings = EnvSettings(),
    val notebookEntries: List<NotebookEntry> = emptyList(),
    val miniApps: List<MiniAppEntry> = emptyList(),
    // 查岗 / 应用锁骨架开关（真权限待真机接无障碍与录屏）
    val patrolEnabled: Boolean = false,
    val appLockEnabled: Boolean = false,
    // 应用锁名单：被他锁住的应用包名，无障碍服务命中时拉回桌面
    val appLockPackages: List<String> = emptyList(),
    // 他主动定时写日记 / 发朋友圈（WorkManager 周期任务到点生成）
    val himDiarySchedule: HimSchedule = HimSchedule(),
    val himMomentSchedule: HimSchedule = HimSchedule(hour = 21),
    // 去抽屉：聊天页不带侧边抽屉，左上角头像进设置/长按扇形切换
    val hideDrawer: Boolean = false,
    // 他自己写的问候语（侧边栏+桌面 home 欢迎语共用）：每次打开自动生成替换，不写死
    val himGreeting: String = "",
    val himGreetingPeriod: String = "", // yyyy-MM-dd-时段，他写时所在时段
    val himGreetingAt: Long = 0L,
    val developerMode: Boolean = false,
    val displaySetting: DisplaySetting = DisplaySetting(),
    val networkSetting: NetworkSetting = NetworkSetting(),
    val favoriteModels: List<Uuid> = emptyList(),
    val chatModelId: Uuid = Uuid.random(),
    val fastModelId: Uuid = Uuid.random(),
    val fastModelReasoningLevel: ReasoningLevel = ReasoningLevel.AUTO,
    // 记忆整理用的模型，没设置时用快速模型
    val memoryModelId: Uuid? = null,
    val memoryModelReasoningLevel: ReasoningLevel = ReasoningLevel.AUTO,
    val imageGenerationModelId: Uuid = Uuid.random(),
    val enableAutoTitle: Boolean = true,
    val titlePrompt: String = DEFAULT_TITLE_PROMPT,
    val translateModeId: Uuid = Uuid.random(),
    val translatePrompt: String = DEFAULT_TRANSLATION_PROMPT,
    val translateThinkingBudget: Int = 0,
    // 翻译页的目标语言，存 BCP 47 语言标签
    val translateTargetLanguage: String = "zh-CN",
    // 思考链自动翻译：非中文的推理用翻译模型翻一遍，消息里可以切回原文
    val autoTranslateReasoning: Boolean = true,
    val enableSuggestion: Boolean = true,
    val suggestionPrompt: String = DEFAULT_SUGGESTION_PROMPT,
    // 回复结束后上下文占用达到聊天模型上下文窗口的 autoCompressThreshold 时自动压缩历史
    val enableAutoCompress: Boolean = true,
    val autoCompressThreshold: Float = 0.8f,
    // 多少条自动压缩：上一个检查点之后攒到这么多条就压；0 = 不按条数，只看上面的比例
    val autoCompressMessageCount: Int = 0,
    val ocrModelId: Uuid = Uuid.random(),
    val ocrPrompt: String = DEFAULT_OCR_PROMPT,
    // 压缩提示词：空 = 用内置的七段结构；填了就整体替换（见 CompressPrompt.buildCompressPrompt）
    val compressPrompt: String = "",
    val assistantId: Uuid = DEFAULT_ASSISTANT_ID,
    val providers: List<ProviderSetting> = DEFAULT_PROVIDERS,
    // 站子：她自己的 API 工作台（链接/余额/签到/key），默认空
    val relaySites: List<RelaySite> = RELAY_SITE_SEEDS,
    val assistants: List<Assistant> = DEFAULT_ASSISTANTS,
    val assistantTags: List<Tag> = emptyList(),
    val searchServices: List<SearchServiceOptions> = listOf(SearchServiceOptions.DEFAULT),
    val searchCommonOptions: SearchCommonOptions = SearchCommonOptions(),
    val searchServiceSelected: Int = 0,
    val mcpServers: List<McpServerConfig> = emptyList(),
    val webDavConfig: WebDavConfig = WebDavConfig(),
    val s3Config: S3Config = S3Config(),
    // RemoteFileStore 上传临时素材用的桶，和备份的 s3Config 互不影响；items 字段在这里不使用
    val uploadS3Config: S3Config = S3Config(),
    val mediaGenerationProviders: List<MediaGenerationProviderSetting> = emptyList(),
    val ttsProviders: List<TTSProviderSetting> = DEFAULT_TTS_PROVIDERS,
    val selectedTTSProviderId: Uuid = DEFAULT_SYSTEM_TTS_ID,
    val defaultTTSPlaybackSpeed: Float = 1.0f,
    val asrProviders: List<ASRProviderSetting> = emptyList(),
    val selectedASRProviderId: Uuid? = null,
    val modeInjections: List<PromptInjection.ModeInjection> = DEFAULT_MODE_INJECTIONS,
    val lorebooks: List<Lorebook> = emptyList(),
    val quickMessages: List<QuickMessage> = emptyList(),
    val webServerEnabled: Boolean = false,
    val webServerPort: Int = 8080,
    val webServerJwtEnabled: Boolean = false,
    val webServerAccessPassword: String = "",
    val webServerLocalhostOnly: Boolean = false,
    val backupReminderConfig: BackupReminderConfig = BackupReminderConfig(),
    val sponsorAlertDismissedAt: Int = 0,
    // /recall.md 短期召回的开关：关掉后每轮不再检索召回库（向量与词法都不跑）
    val recallEnabled: Boolean = true,
    // /recall.md 短期召回的向量检索开关：打开后嵌入模型与词表会在首次使用时下载到 filesDir
    val vectorRecallEnabled: Boolean = false,
    /**
     * 召回陪衬词：命中这些片段的钩子不再参与匹配。
     *
     * 切词是两字一滑，所以存的是**片段**而不是完整词——加"今天"会连带屏蔽所有含这两个字的组合。
     * 下一次检索才生效，已经召回的条目不受影响。英语按小写存。
     */
    val recallFillerWords: List<String> = emptyList(),
) {
    companion object {
        // 构造一个用于初始化的settings, 但它不能用于保存，防止使用初始值存储
        fun dummy() = Settings(init = true)
    }
}

@Serializable
data class NetworkSetting(
    val userAgent: String = "",
    val proxyUrl: String = "",
    val proxyUsername: String = "",
    val proxyPassword: String = "",
    val enableAutoRetry: Boolean = true,
)

@Serializable
enum class ChatFontFamily {
    @SerialName("default")
    DEFAULT,

    @SerialName("serif")
    SERIF,

    @SerialName("monospace")
    MONOSPACE,

    @SerialName("custom")
    CUSTOM,

    // 花体占位：暂用系统 Cursive，导入花体文件后走 CUSTOM
    @SerialName("script")
    SCRIPT,
}

// 发送消息后聊天列表怎么滚
@Serializable
enum class ChatScrollMode {
    // 用户消息停在顶部，回复在下方展开
    @SerialName("pin_message")
    PIN_MESSAGE,

    // 滚到底部并跟随回复输出
    @SerialName("follow_reply")
    FOLLOW_REPLY,
}

@Serializable
enum class BackgroundEffectType {
    @SerialName("blur")
    BLUR,

    @SerialName("glass")
    GLASS,
}

@Serializable
enum class ConversationSortOrder {
    @SerialName("update_time")
    UPDATE_TIME,

    @SerialName("create_time")
    CREATE_TIME,
}

@Serializable
enum class ChainOfThoughtStyle {
    // 卡片包裹，步骤之间用时间线串起来
    @SerialName("card")
    CARD,

    // 无容器，步骤以图标 + 文字平铺在消息流里
    @SerialName("text")
    TEXT,
}

/** 字体库里的一款导入字体：文件存 filesDir/fonts，id 不随改名变。 */
@Serializable
data class ImportedFont(
    val id: String,
    val name: String,
    val relativePath: String,
)

@Serializable
data class ChatAppearancePack(
    val id: String = Uuid.random().toString(),
    val name: String = "",
    val displaySetting: DisplaySetting = DisplaySetting(),
    val themeId: String = "",
    val customThemes: List<me.rerere.rikkahub.ui.theme.CustomTheme> = emptyList(),
    val cardTexture: String = "lilac_letter",
    val cardMaterial: String = "solid",
    val customThemeColorArgb: Long = 0L,
)

/** 聊天背景图一条（宝宝定：多存几张上传的，随时切换）：uri 是复制进 app 的本地文件。 */
@Serializable
data class ChatBackgroundEntry(
    val id: String,
    val uri: String,
    val name: String = "",
    val addedAt: Long = 0L,
)

@Serializable
data class DisplaySetting(
    val userAvatar: Avatar = Avatar.Dummy,
    val userNickname: String = "",
    val showUserAvatar: Boolean = true,
    val showAssistantBubble: Boolean = false,
    val splitAssistantBubbleByParagraph: Boolean = false,
    val bubbleOpacity: Float = 1.0f,
    // 气泡细调（Virgo 复刻）：圆角/尖角 dp、宽度占比、阴影 dp、发光强度、渐变与自定义色（0=跟主题）
    val bubbleCornerDp: Float = 18f,
    val bubbleTailCornerDp: Float = 6f,
    val bubbleWidthRatio: Float = 0.86f,
    val bubbleShadowDp: Float = 2f,
    val bubbleGlow: Float = 0f,
    val bubbleGradient: Boolean = false,
    val bubbleUserColorArgb: Long = 0L,
    val bubbleAssistantColorArgb: Long = 0L,
    // 头像细调
    val avatarSizeDp: Float = 28f,
    val avatarShape: String = "circle", // circle / rounded / square
    val avatarOnlyFirst: Boolean = false,
    val avatarTopText: String = "",
    val avatarShowNameBelow: Boolean = false,
    // 头像框：none 无 / ring 单环 / double 双环 / pearl 珍珠点 / dashed 虚线环 / image 选图
    // avatarFrame* 是旧版两边共用的；下面我的/他的分开存，空/0 表示还没分开、沿用旧版
    val avatarFrame: String = "none",
    val avatarFrameColorArgb: Long = 0L, // 0=跟主题色
    val avatarFrameWidthDp: Float = 2f,
    val avatarFrameMine: String = "",
    val avatarFrameHis: String = "",
    val avatarFrameMineColorArgb: Long = -1L, // -1=沿用旧版，0=跟主题色
    val avatarFrameHisColorArgb: Long = -1L,
    val avatarFrameMineWidthDp: Float = 0f, // 0=沿用旧版
    val avatarFrameHisWidthDp: Float = 0f,
    val avatarFrameMineImage: String = "", // 选图后复制到本机的文件 uri
    val avatarFrameHisImage: String = "",
    val avatarFrameMineSize: Float = 0f, // 0=100%，0.5..1.6 相对头像大小
    val avatarFrameHisSize: Float = 0f,
    val avatarFrameMineOffsetXDp: Float = 0f, // 左右位置，负左正右
    val avatarFrameMineOffsetYDp: Float = 0f, // 上下位置，负上正下
    val avatarFrameHisOffsetXDp: Float = 0f,
    val avatarFrameHisOffsetYDp: Float = 0f,
    // 顶栏/底栏自定义：capsule 胶囊 / rounded 圆角卡 / plain 无底
    val topBarStyle: String = "capsule",
    val topBarOpacity: Float = 1f,
    // 顶栏两种（宝宝定）：his 只显示他的头像 / double 双人头像
    val topBarMode: String = "his",
    // his 位置：show 显示 / hidden 隐藏 / left 靠左（头像左备注右）/ center 居中（头像上备注下）
    val topBarHisPosition: String = "show",
    // his 备注：name 他的名字 / custom 自定义 / him 他自己改的
    val topBarHisRemarkMode: String = "name",
    val topBarHisRemarkCustom: String = "",
    val topBarHimRemark: String = "",
    val topBarHimCanEditRemark: Boolean = false,
    // double 样式：tietie 贴贴（叠一起）/ xintiao 心跳（分开，中间心跳线）
    val topBarDoubleStyle: String = "tietie",
    // double 备注：names 名字 / tietie 和他贴贴 / date 和他约会 / custom 自定义 / hidden 隐藏
    val topBarDoubleRemarkMode: String = "names",
    val topBarDoubleRemarkCustom: String = "",
    // 双人头像胶囊显示/隐藏（宝宝定：胶囊是给双人头像的，他头像模式不套胶囊；
    // 显示=悬浮胶囊套住双人头像，隐藏=没有底、走底部模糊整条）
    val topBarCard: Boolean = true,
    // 图标选择（顶部右边只有一个按钮；输入框加号/表情包）：clip 纸夹子 / bow 蝴蝶结 /
    // cloud 云朵 / rain 雨滴 / leaf 叶子 / sun 太阳 / pencil 铅笔 / heartbeat 心跳 /
    // dots 三个点 / attachment 附件扣 / plus 加号 / smile 笑脸
    val topBarRightIcon: String = "dots",
    val inputPlusIcon: String = "plus",
    val inputStickerIcon: String = "smile",
    // 发送键图标：arrow 箭头 / wave 声波 / plane 飞机 / cloud 云朵 / paw 猫爪
    val sendIconStyle: String = "arrow",
    // 输入框：official 官方大液态玻璃 / rounded 圆角（发送键分出去一个圆圈）/ long 长条
    val inputStyle: String = "official",
    val inputCornerDp: Float = 28f,
    val inputOpacity: Float = 1f,
    // 漂浮特效（fanfan 那种漂浮物，可叠加）：逗号分隔 snow 雪花 / stardust 星尘 /
    // petal 花瓣 / paw 猫爪 / heart 爱心，空=无；密度与速度 1-5
    val floatingEffects: String = "",
    val floatingDensity: Int = 2,
    val floatingSpeed: Int = 2,
    // 消息样式：消息间距、聊天背景模糊与压暗（背景图在他的设置里选）
    val messageSpacingDp: Float = 12f,
    val chatBackgroundBlurDp: Float = 0f,
    val chatBackgroundDim: Float = 0f,
    // 聊天背景图仓库：多存上传的背景图，selected 为空=不用仓库图（回落他的设置里的背景）
    val chatBackgrounds: List<ChatBackgroundEntry> = emptyList(),
    val chatBackgroundSelectedId: String = "",
    // 自定义 CSS 变量（原生解析 --变量: 值;，应用时写回上面的字段）
    val customCss: String = "",
    // Aru 式排布与显示：布局/头像位置/名字/时间/token/双对象气泡
    val messageLayout: String = "paragraph", // sentence 逐句 / paragraph 段落 / script 剧本 / sms 短信
    val avatarPosition: String = "every", // first 首句旁 / every 每句旁 / last 尾句旁 / top 头像在上
    val hisNamePosition: String = "group", // group 组首 / below 头像下方 / hidden 不显示
    val timestampPosition: String = "below", // below 下方 / inside 气泡内侧 / side 侧边 / center 居中 / hidden 不显示
    val tokenStyle: String = "plain", // plain 光数字 / full 全统计 / hidden 不显示
    val bubbleCornerUserDp: Float = 0f, // 0=跟共享圆角
    val bubbleCornerHisDp: Float = 0f,
    val bubbleTailPosition: String = "top", // top 收口在上 / bottom 收口在下
    // 字体细调
    val lineHeightRatio: Float = 1.0f,
    val paragraphSpacingDp: Float = 6f,
    // 剧本模式
    val scriptMode: Boolean = false,
    val scriptQuoteHighlight: Boolean = false, // 照 rikka-build 原版：对白默认全关
    val scriptActionItalic: Boolean = true,
    val showModelIcon: Boolean = false,
    val showModelName: Boolean = false,
    val showDateTimeInMessage: Boolean = false,
    val showTokenUsage: Boolean = true,
    val showThinkingContent: Boolean = true,
    val autoCloseThinking: Boolean = true,
    val chainOfThoughtStyle: ChainOfThoughtStyle = ChainOfThoughtStyle.CARD,
    // 他想的时候（宝宝定的）：图标六选一 / 三种模式 / 标题卡片开关 / 计时开关
    // heartbeat 心跳 / star 星星 / moon 月亮 / chevron 折叠 / bar 竖线 / bulb 灯泡
    val thinkingIconStyle: String = "bulb",
    // pill 小药丸 / card 卡片 / plain 平铺；与 chainOfThoughtStyle 同步
    // （card=CARD，pill/plain=TEXT），工具步骤的容器跟着走
    val thinkingDisplayMode: String = "card",
    // 标题卡片：大标题外面套一层卡片，展开时跟着一起长
    val thinkingTitleCard: Boolean = false,
    // 计时：关掉标题只留「他正在想 / 他想好了」，不再算秒
    val thinkingShowTimer: Boolean = true,
    // 居中提示：capsule 胶囊有底 / plain 没有底一行小字（正体，不要斜体）
    val centeredHintStyle: String = "capsule",
    val updateCheckDisabledUntilEpochMillis: Long = 0L,
    val showMessageJumper: Boolean = true,
    val messageJumperOnLeft: Boolean = false,
    val fontSizeRatio: Float = 1.0f,
    val enableMessageGenerationHapticEffect: Boolean = false,
    val skipCropImage: Boolean = true,
    /**
     * 发送图片前是否压缩：0 = 不压缩，大于 0 = 压缩（尺寸规则见 ImageCompressor）。
     *
     * 名字沿用早期的「长边上限」，是为了让老数据里存着的 600 / 1024 平滑变成「开启」；
     * 具体压到多大已经不由这个值决定，它只当开关用。
     */
    val imageCompressMaxEdge: Int = 0,
    val enableNotificationOnMessageGeneration: Boolean = false,
    val enableLiveUpdateNotification: Boolean = false,
    val enableFloatingChatWindow: Boolean = false,
    val codeBlockAutoWrap: Boolean = false,
    val codeBlockAutoCollapse: Boolean = false,
    val showLineNumbers: Boolean = false,
    val ttsOnlyReadQuoted: Boolean = false,
    val ttsOnlyReadOutsideBrackets: Boolean = false,
    val autoPlayTTSAfterGeneration: Boolean = false,
    val voiceModeListenWhileReplying: Boolean = true,
    val pasteLongTextAsFile: Boolean = false,
    val pasteLongTextThreshold: Int = 1000,
    val sendOnEnter: Boolean = false,
    val chatScrollMode: ChatScrollMode = ChatScrollMode.FOLLOW_REPLY,
    val swipeToConversationMap: Boolean = true,
    val enableLatexRendering: Boolean = true,
    val enableQuoteHighlight: Boolean = false,
    val enableBlurEffect: Boolean = false,
    val backgroundEffectType: BackgroundEffectType = BackgroundEffectType.BLUR,
    val chatFontFamily: ChatFontFamily = ChatFontFamily.DEFAULT,
    val chatCustomFontPath: String = "",
    val chatCustomFontName: String = "",
    // 字体库（照 rikka-build 样子重写）：多款导入存库，随时切/删；界面与正文分开选
    val importedFonts: List<ImportedFont> = emptyList(),
    val chatCustomFontId: String = "",
    val uiFontFamily: ChatFontFamily = ChatFontFamily.DEFAULT,
    val uiCustomFontId: String = "",
    val uiFontScale: Float = 1f, // 界面字号 0.85-1.15
    val letterSpacingEm: Float = 0f, // 字间距 em，0=原样
    val firstLineIndentChars: Int = 0, // 首行缩进 0-4 格，只作用渲染层
    // 对白样式（照 rikka-build 原版默认：全部默认关，开什么才有什么）
    val quoteColorArgb: Long = 0L, // 0=跟随正文色
    val quoteBgEnabled: Boolean = false,
    val quoteBgColorArgb: Long = 0L,
    val quoteBgAlpha: Float = 0.18f,
    val quoteBgCornerDp: Float = 4f,
    val quoteBgGapDp: Float = 2f,
    val quoteUnderlineSolid: Boolean = false,
    val quoteUnderlineSolidColorArgb: Long = 0L,
    val quoteUnderlineDashed: Boolean = false,
    val quoteUnderlineDashedColorArgb: Long = 0L,
    val quoteUnderlineDotted: Boolean = false,
    val quoteUnderlineDottedColorArgb: Long = 0L,
    val quoteUnderlineOffsetDp: Float = 2f,
    val quoteDashDensity: Float = 1f,
    val quoteUnderlineInsetDp: Float = 0f,
    val quoteBarEnabled: Boolean = false,
    val quoteBarColorArgb: Long = 0L,
    val quoteBarWidthDp: Float = 2f,
    val quoteBarHeightScale: Float = 0.7f,
    val quoteBarOffsetDp: Float = 0f, // -8..4，负=往左离开引号
    val quoteOuterDecor: String = "none", // none / corner「」 / double『』
    val quoteOuterSpace: Int = 0,
    val quoteOuterFollowColor: Boolean = true,
    val quoteOuterScale: Float = 1f,
    val quoteOuterSystemFont: Boolean = false,
    val enableVolumeKeyScroll: Boolean = false,
    val volumeKeyScrollRatio: Float = 1.0f,
    val conversationSortOrder: ConversationSortOrder = ConversationSortOrder.UPDATE_TIME,
)

@Serializable
data class WebDavConfig(
    val url: String = "",
    val username: String = "",
    val password: String = "",
    val path: String = "rikkahub_backups",
    val items: List<BackupItem> = listOf(
        BackupItem.DATABASE,
        BackupItem.FILES
    ),
) {
    @Serializable
    enum class BackupItem {
        DATABASE,
        FILES,
    }
}

@Serializable
data class BackupReminderConfig(
    val enabled: Boolean = false,
    val intervalDays: Int = 7,
    val lastBackupTime: Long = 0L,
)

/** 桌面美化设置（PWA/Float 个性化面板）：颜色存 hex，选色只调透明度。 */
@Serializable
data class DesktopStyle(
    // 壁纸：preset id（grey_white 默认简约灰白）或图片 uri
    val wallpaper: String = "grey_white",
    // 图标设定
    val iconMaterial: String = "flat", // flat 扁平 / frosted 磨砂
    val iconBaseColor: String = "#FFFFFF", val iconBaseAlpha: Float = 1f,
    val iconMainColor: String = "#3A3A3C", val iconMainAlpha: Float = 1f,
    val iconTitleColor: String = "#6E6E73", val iconTitleAlpha: Float = 1f,
    // 组件设定：材质 + 五色
    val widgetMaterial: String = "flat",
    val widgetBaseColor: String = "#FFFFFF", val widgetBaseAlpha: Float = 1f,
    val widgetAuxColor: String = "#F2F2F4", val widgetAuxAlpha: Float = 1f,
    val widgetTextColor: String = "#1C1C1E", val widgetTextAlpha: Float = 1f,
    val widgetSubColor: String = "#8E8E93", val widgetSubAlpha: Float = 1f,
    val widgetAccentColor: String = "#8E8E93", val widgetAccentAlpha: Float = 1f,
    // 效果调节
    val strokeEnabled: Boolean = true,
    val strokeColor: String = "#E7E7EB", val strokeAlpha: Float = 1f,
    val shadow: Int = 50, // 0-100
    val outlineWidth: Float = 1f, // 0.5-4.0
    val outlineAlpha: Float = 0.6f,
    // 桌面小组件顺序，逗号分隔 id
    val widgets: String = "identity,greeting,recent",
    // 桌面网格密度：列数 3-6；行数 0=不限（占满），>0 时网格只占这么多行高、内滚
    val gridColumns: Int = 4,
    val gridRows: Int = 0,
    // ---- 装扮 v2（照 PWA 主屏美化）----
    // 2 = 已迁到新桌面（组件按格子排、Dock 默认 聊天/记忆/日记/设置）
    val lookVersion: Int = 0,
    // 壁纸效果：模糊 0-30、变暗 0-70；壁纸库存上传过的图（复制进 app 的本地 uri）
    val wallpaperBlur: Int = 0,
    val wallpaperDim: Int = 0,
    val wallpaperLibrary: List<String> = emptyList(),
    // 图标方案：skin 跟皮肤 / tint 主题色底 / bare 无底线描 / ink 深色块；customIcons=入口 id → 自己换的图
    val iconPack: String = "skin",
    val customIcons: Map<String, String> = emptyMap(),
    // 桌面组件（按格子排：size 写「列x行」如 4x2）
    val deskWidgets: List<DeskWidget> = emptyList(),
    // 文字：上传字体（filesDir 相对路径）/ 字号缩放 / 图标名字显示
    val fontPath: String = "",
    val fontName: String = "",
    val fontScale: Float = 1f,
    val showLabels: Boolean = true,
    // Dock：背景图 + 透明度
    val dockBg: String = "",
    val dockOpacity: Float = 1f,
    // 微调：图标边长 dp、圆角占边长百分比；followSkin=颜色跟皮肤走（关了才用上面那些自定色）
    val iconSize: Int = 56,
    val iconCorner: Int = 28,
    val followSkin: Boolean = true,
)

/** 我的账号：用户ID 用 displaySetting.userNickname（聊天页显示的那个），头像用 displaySetting.userAvatar。 */
@Serializable
data class MyProfile(
    val real: String = "",
    val call: String = "",
    val birthday: String = "",
    val mbti: String = "",
    val city: String = "",
    val signature: String = "",
    val notes: String = "",
    val treat: String = "",
)

/** 桌面上的一个组件：type 见 DeskWidgetCatalog，size「列x行」，uri/text 给相框、便笺用。 */
@Serializable
data class DeskWidget(
    val id: String,
    val type: String,
    val size: String = "2x2",
    val uri: String = "",
    val text: String = "",
)

/** 一套桌面美化方案：名字 + 桌面美化（壁纸/图标/组件/效果）+ 主题色 + 卡片质感 + 材质 + 桌面布局，整套存整套换。 */
@Serializable
data class DesktopThemeScheme(
    val id: String,
    val name: String,
    val desktopStyle: DesktopStyle = DesktopStyle(),
    val themeId: String = "",
    val customThemeColorArgb: Long = 0L,
    val cardTexture: String = "lilac_letter",
    val cardMaterial: String = "solid",
    val desktopLayout: String = "",
)
