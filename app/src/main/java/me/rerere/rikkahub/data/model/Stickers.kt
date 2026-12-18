package me.rerere.rikkahub.data.model

import kotlinx.serialization.Serializable

/** 表情包：一包图片，导入时起名；图片本体复制进 app 文件目录，uri 是落盘后的 file uri。 */
@Serializable
data class StickerPack(
    val id: String,
    val name: String,
    val createdAt: Long,
)

/** 一张表情图。favorite=收藏，收藏页签单独看；packId 指向所属的包，可空（散图）。 */
@Serializable
data class StickerItem(
    val id: String,
    val uri: String,
    val name: String = "",
    val packId: String = "",
    val favorite: Boolean = false,
    val createdAt: Long = 0L,
)

/** 桌面图片小组件一张：选图复制落盘后存 uri，caption 是卡下的一句小字。 */
@Serializable
data class DesktopPhotoWidget(
    val id: String,
    val uri: String,
    val caption: String = "",
    val createdAt: Long = 0L,
)
