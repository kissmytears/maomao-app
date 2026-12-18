package me.rerere.rikkahub.ui.components.ui

import me.rerere.rikkahub.ui.theme.skinShadow
import me.rerere.rikkahub.ui.theme.materialSwitchColors

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import me.rerere.rikkahub.ui.theme.CustomColors
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.CardTexture
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.em
import me.rerere.rikkahub.ui.theme.cardSurface
import me.rerere.rikkahub.ui.theme.materialPill

private val CardGroupCorner = 28.dp
private val CardGroupItemSpacing = 2.dp
private val CardGroupInnerCorner = 4.dp

private data class CardGroupItem(
    val onClick: (() -> Unit)?,
    val modifier: Modifier,
    val overlineContent: (@Composable () -> Unit)?,
    val headlineContent: (@Composable () -> Unit)?,
    val supportingContent: (@Composable () -> Unit)?,
    val leadingContent: (@Composable () -> Unit)?,
    val trailingContent: (@Composable () -> Unit)?,
    val colors: ListItemColors?,
    // 不为空时是表单项，标题行下方接这块内容
    val formContent: (@Composable ColumnScope.() -> Unit)? = null,
)

@DslMarker
private annotation class CardGroupDsl

@CardGroupDsl
interface CardGroupScope {
    fun item(
        onClick: (() -> Unit)? = null,
        modifier: Modifier = Modifier,
        overlineContent: (@Composable () -> Unit)? = null,
        supportingContent: (@Composable () -> Unit)? = null,
        leadingContent: (@Composable () -> Unit)? = null,
        trailingContent: (@Composable () -> Unit)? = null,
        colors: ListItemColors? = null,
        headlineContent: @Composable () -> Unit,
    )

    // 表单项：标题行下方带一块自定义内容（输入框、滑块等），不传标题时整项都是自定义内容
    fun formItem(
        modifier: Modifier = Modifier,
        headlineContent: (@Composable () -> Unit)? = null,
        supportingContent: (@Composable () -> Unit)? = null,
        leadingContent: (@Composable () -> Unit)? = null,
        trailingContent: (@Composable () -> Unit)? = null,
        content: @Composable ColumnScope.() -> Unit,
    )
}

private class CardGroupScopeImpl : CardGroupScope {
    val items = mutableListOf<CardGroupItem>()

    override fun item(
        onClick: (() -> Unit)?,
        modifier: Modifier,
        overlineContent: (@Composable () -> Unit)?,
        supportingContent: (@Composable () -> Unit)?,
        leadingContent: (@Composable () -> Unit)?,
        trailingContent: (@Composable () -> Unit)?,
        colors: ListItemColors?,
        headlineContent: @Composable () -> Unit,
    ) {
        items.add(
            CardGroupItem(
                onClick = onClick,
                modifier = modifier,
                overlineContent = overlineContent,
                headlineContent = headlineContent,
                supportingContent = supportingContent,
                leadingContent = leadingContent,
                trailingContent = trailingContent,
                colors = colors,
            )
        )
    }

    override fun formItem(
        modifier: Modifier,
        headlineContent: (@Composable () -> Unit)?,
        supportingContent: (@Composable () -> Unit)?,
        leadingContent: (@Composable () -> Unit)?,
        trailingContent: (@Composable () -> Unit)?,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        items.add(
            CardGroupItem(
                onClick = null,
                modifier = modifier,
                overlineContent = null,
                headlineContent = headlineContent,
                supportingContent = supportingContent,
                leadingContent = leadingContent,
                trailingContent = trailingContent,
                colors = null,
                formContent = content,
            )
        )
    }
}

// 带开关的项，点整行也能切换
fun CardGroupScope.switchItem(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    supportingContent: (@Composable () -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    headlineContent: @Composable () -> Unit,
) = item(
    onClick = if (enabled) {
        { onCheckedChange(!checked) }
    } else null,
    modifier = modifier,
    supportingContent = supportingContent,
    leadingContent = leadingContent,
    trailingContent = {
        Switch(colors = materialSwitchColors(), checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    },
    headlineContent = headlineContent,
)

// 分组里第 index 项的形状，给不方便走 CardGroup 的列表（比如可拖拽排序的）用
fun cardGroupItemShape(index: Int, count: Int): Shape {
    val top = if (index == 0) CardGroupCorner else CardGroupInnerCorner
    val bottom = if (index == count - 1) CardGroupCorner else CardGroupInnerCorner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

// 设置图标跟皮肤：小猫邮票照 PWA .tile（灰底小方块 30×.8、圆角 9×.8、线描 #5c5c62）；
// 丁香信笺照 Virgo 抽屉（不要底块，只画 #5E5C68 线描）；茉莉旧信照票夹（淡墨 #b9bec6 线描）。
@Composable
fun CardGroupIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    val spec = LocalCardStyle.current
    Box(
        modifier = modifier
            .size(spec.iconTileSize)
            .then(
                if (spec.texture == CardTexture.KITTY_STAMP)
                    // 白方块的柔影（原 whiteCardShadow elevation 4）
                    Modifier.skinShadow(spec, RoundedCornerShape(spec.iconTileCorner), 0.6f)
                else Modifier
            )
            .clip(RoundedCornerShape(spec.iconTileCorner))
            // 只跟皮肤和材质走，不跟主题色：邮票 = 卡面色（浅色白、深色卡面，磨砂/液态同样透），
            // 其他皮肤 = 自己的底块色再乘材质通透
            .background(
                if (spec.texture == CardTexture.KITTY_STAMP) spec.container
                else spec.tint(spec.iconTile)
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(spec.iconSize),
            tint = spec.iconTint,
        )
    }
}

// 标题行右侧显示当前取值的小标签，比如滑块的数值
@Composable
fun CardGroupValue(
    text: String,
    modifier: Modifier = Modifier,
) {
    val spec = LocalCardStyle.current
    Box(
        modifier = modifier.materialPill(spec, selected = true),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            // 等宽数字，拖动滑块时标签宽度不跳
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            maxLines = 1,
        )
    }
}

@Composable
private fun CardGroupFormItem(
    item: CardGroupItem,
    formContent: @Composable ColumnScope.() -> Unit,
    count: Int,
    index: Int,
) {
    Surface(
        modifier = item.modifier.fillMaxWidth(),
        shape = cardGroupItemShape(index, count),
        color = Color.Transparent,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (item.headlineContent != null || item.leadingContent != null || item.trailingContent != null) {
                Row(
                    // 和 ListItem 一致：带说明文字时，两侧内容靠上对齐
                    verticalAlignment = if (item.supportingContent != null) Alignment.Top else Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item.leadingContent?.invoke()
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        item.headlineContent?.let { headline ->
                            ProvideTextStyle(skinItemTitleStyle(), headline)
                        }
                        item.supportingContent?.let { supporting ->
                            CompositionLocalProvider(
                                LocalContentColor provides LocalCardStyle.current.inkSub
                            ) {
                                ProvideTextStyle(skinItemNoteStyle(), supporting)
                            }
                        }
                    }
                    item.trailingContent?.invoke()
                }
            }
            formContent()
        }
    }
}

@Composable
private fun CardGroupListItem(
    item: CardGroupItem,
    count: Int,
    index: Int,
) {
    val isFirst = index == 0
    val isLast = index == count - 1

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val groupCorner = LocalCardStyle.current.groupCorner
    val topCorner by animateDpAsState(
        targetValue = if (isPressed || count == 1 || isFirst) groupCorner else CardGroupInnerCorner,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    )
    val bottomCorner by animateDpAsState(
        targetValue = if (isPressed || count == 1 || isLast) groupCorner else CardGroupInnerCorner,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    )

    ListItem(
        headlineContent = {
            ProvideTextStyle(skinItemTitleStyle()) { item.headlineContent?.invoke() }
        },
        modifier = item.modifier
            .fillMaxWidth()
            .clip(
                RoundedCornerShape(
                    topStart = topCorner,
                    topEnd = topCorner,
                    bottomStart = bottomCorner,
                    bottomEnd = bottomCorner,
                )
            )
            .then(
                if (item.onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = item.onClick,
                    )
                } else Modifier
            ),
        overlineContent = item.overlineContent,
        supportingContent = item.supportingContent?.let { supporting ->
            {
                CompositionLocalProvider(
                    LocalContentColor provides LocalCardStyle.current.inkSub
                ) {
                    ProvideTextStyle(skinItemNoteStyle()) { supporting() }
                }
            }
        },
        leadingContent = item.leadingContent,
        trailingContent = item.trailingContent,
        colors = item.colors ?: ListItemDefaults.colors(
            containerColor = Color.Transparent,
        ),
    )
}

@Composable
fun CardGroup(
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
    content: CardGroupScope.() -> Unit,
) {
    val scope = CardGroupScopeImpl()
    scope.content()

    Column(modifier = modifier) {
        val spec = LocalCardStyle.current
        if (title != null) {
            // 分组小标题跟皮肤：邮票 PWA .group-label 粗黑；丁香 Virgo 小标 12.5 粗 #6F6D79；
            // 茉莉票夹 .section-head 12sp 字距 .42em 灰 + 右侧发丝线
            CompositionLocalProvider(LocalContentColor provides spec.groupLabelColor) {
                ProvideTextStyle(
                    MaterialTheme.typography.titleMedium.copy(
                        fontSize = spec.groupLabelSize.sp,
                        fontWeight = if (spec.texture == CardTexture.JASMINE_LETTER) FontWeight.Normal else FontWeight.Bold,
                        letterSpacing = spec.groupLabelSpacing.em,
                        fontFamily = FontFamily.Default,
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        title()
                        if (spec.texture == CardTexture.JASMINE_LETTER) {
                            Spacer(Modifier.size(10.dp))
                            Box(Modifier.weight(1f).height(1.dp).background(spec.hair))
                        }
                    }
                }
            }
        }
        val count = scope.items.size
        if (spec.texture == CardTexture.KITTY_STAMP) {
            // 小猫邮票照 PWA 环境感知：每项一张独立白卡、卡间留白，不画行间分隔线
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                scope.items.fastForEachIndexed { _, item ->
                    Column(Modifier.cardSurface(spec, shape = RoundedCornerShape(spec.corner))) {
                        val formContent = item.formContent
                        if (formContent != null) {
                            CardGroupFormItem(item = item, formContent = formContent, count = 1, index = 0)
                        } else {
                            CardGroupListItem(item = item, count = 1, index = 0)
                        }
                    }
                }
            }
        } else Column(
            modifier = Modifier.cardSurface(
                spec,
                shape = RoundedCornerShape(spec.groupCorner),
            )
        ) {
        scope.items.fastForEachIndexed { index, item ->
            val formContent = item.formContent
            if (formContent != null) {
                CardGroupFormItem(item = item, formContent = formContent, count = count, index = index)
            } else {
                CardGroupListItem(item = item, count = count, index = index)
            }
            if (index != count - 1) {
                // 行间发丝线：邮票 #eeeeef 左缩进到文字、丁香 #E4E3EA、茉莉 #e7e9ed 两侧留白
                Box(
                    Modifier.fillMaxWidth()
                        .padding(
                            start = if (spec.texture == CardTexture.JASMINE_LETTER) 16.dp else 56.dp,
                            end = if (spec.texture == CardTexture.JASMINE_LETTER) 16.dp else 0.dp,
                        )
                        .height(if (spec.texture == CardTexture.LILAC_LETTER) 0.8.dp else 1.dp)
                        .background(spec.hair)
                )
            }
        }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun CardGroupPreview() {
    Scaffold(
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text("Card Group")
                },
                colors = CustomColors.topBarColors,
            )
        },
        containerColor = CustomColors.topBarColors.containerColor,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            CardGroup(
                modifier = Modifier.padding(horizontal = 16.dp),
                title = { Text("About") },
            ) {
                item(
                    headlineContent = { Text("第一项") },
                )
                item(
                    headlineContent = { Text("第二项") },
                    supportingContent = { Text("支持文本") },
                )
                item(
                    onClick = {},
                    headlineContent = { Text("第三项") },
                    trailingContent = { Text("→") },
                )
            }
        }
    }
}


/** 列表行标题：邮票 PWA .name（16×.8 粗）/ Virgo 抽屉 15sp / 票夹 13.5 字距 .1em */
@Composable
internal fun skinItemTitleStyle(): TextStyle {
    val spec = LocalCardStyle.current
    return MaterialTheme.typography.bodyLarge.copy(
        fontSize = spec.itemTitleSize.sp,
        fontWeight = when (spec.texture) {
            CardTexture.KITTY_STAMP -> FontWeight.SemiBold
            CardTexture.LILAC_LETTER -> FontWeight.Medium
            CardTexture.JASMINE_LETTER -> FontWeight.Normal
        },
        letterSpacing = spec.itemTitleSpacing.em,
        color = spec.ink,
        fontFamily = FontFamily.Default,
    )
}

/** 列表行白话注释：邮票 .rsub 灰 / Virgo 11.5 #8E8C98 / 票夹 .small 11sp 淡墨 */
@Composable
internal fun skinItemNoteStyle(): TextStyle {
    val spec = LocalCardStyle.current
    return MaterialTheme.typography.bodyMedium.copy(
        fontSize = spec.itemNoteSize.sp,
        lineHeight = (spec.itemNoteSize * 1.55f).sp,
        letterSpacing = if (spec.texture == CardTexture.JASMINE_LETTER) 0.06.em else 0.em,
        color = spec.inkSub,
        fontFamily = FontFamily.Default,
    )
}
