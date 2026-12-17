package me.rerere.rikkahub.ui.components.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import me.rerere.rikkahub.ui.theme.LocalWhiteTheme
import me.rerere.rikkahub.ui.theme.WhiteTokens
import me.rerere.rikkahub.ui.theme.CardMaterial
import me.rerere.rikkahub.ui.theme.LocalCardMaterial
import me.rerere.rikkahub.ui.theme.LocalDarkMode
import me.rerere.rikkahub.ui.theme.LocalStampTokens
import me.rerere.rikkahub.ui.theme.PaperFonts
import me.rerere.rikkahub.ui.theme.PaperTokens
import androidx.compose.foundation.border
import androidx.compose.material3.ListItemDefaults
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import me.rerere.rikkahub.ui.theme.CustomColors

private val CardGroupCorner = 20.dp
private val CardGroupItemSpacing = 2.dp
private val CardGroupInnerCorner = 4.dp

// 小猫屋：分组卡片的样子由「配色方案」和「材质」决定，集中在这里算
private data class GroupStyle(
    val singleCard: Boolean,
    val outer: Dp,
    val inner: Dp,
    val spacing: Dp,
    val shadow: Dp,
    val ambient: Color,
    val spot: Color,
    val container: Color?,
    val border: Color?,
    val compact: Boolean,
    val serif: Boolean,
    // 组内各项之间的细分隔线（null 表示不画）
    val divider: Color? = null,
)

private val WhiteGroupCorner = 20.dp
private val DefaultGroupCorner = 22.dp

@Composable
private fun groupStyle(): GroupStyle {
    val stamp = LocalWhiteTheme.current
    val material = LocalCardMaterial.current
    val dark = LocalDarkMode.current
    val tokens = LocalStampTokens.current
    val hairline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    return when {
        // 纸质：一整张纸，细边、小圆角、冷色长阴影；深色下只保留形状和细边
        material == CardMaterial.PAPER -> GroupStyle(
            singleCard = true,
            outer = PaperTokens.Radius,
            inner = 0.dp,
            spacing = 0.dp,
            shadow = if (dark) 0.dp else PaperTokens.ShadowElevation,
            ambient = PaperTokens.ShadowAmbient,
            spot = PaperTokens.ShadowSpot,
            container = if (dark) null else PaperTokens.Paper,
            border = if (dark) tokens.hairline else PaperTokens.Hairline,
            compact = true,
            serif = true,
            divider = if (dark) tokens.hairline else PaperTokens.Hairline,
        )
        // 简约：一整张平的卡，没有阴影也没有外框，只有组内细分隔线
        material == CardMaterial.SIMPLE -> GroupStyle(
            singleCard = true,
            outer = if (stamp) WhiteGroupCorner else DefaultGroupCorner,
            inner = 0.dp,
            spacing = 0.dp,
            shadow = 0.dp,
            ambient = Color.Transparent,
            spot = Color.Transparent,
            container = null,
            border = null,
            compact = stamp,
            serif = false,
            divider = if (stamp) tokens.hairline else hairline,
        )
        // 小猫邮票默认：一整张白卡（圆角 20、柔阴影），组内不留缝
        stamp -> GroupStyle(
            singleCard = true,
            outer = WhiteGroupCorner,
            inner = 0.dp,
            spacing = 0.dp,
            shadow = if (dark) 0.dp else 10.dp,
            ambient = WhiteTokens.ShadowAmbient,
            spot = WhiteTokens.ShadowSpot,
            container = null,
            border = null,
            compact = true,
            serif = false,
        )
        // 默认：一整张圆角白卡，细外框，组内细分隔线（兔子原来分段的圆角列表不再用）
        else -> GroupStyle(
            singleCard = true,
            outer = DefaultGroupCorner,
            inner = 0.dp,
            spacing = 0.dp,
            shadow = 0.dp,
            ambient = Color.Transparent,
            spot = Color.Transparent,
            container = null,
            border = hairline,
            compact = false,
            serif = false,
            divider = hairline,
        )
    }
}

@Composable
private fun groupItemShape(index: Int, count: Int): Shape {
    val style = groupStyle()
    val top = if (index == 0) style.outer else style.inner
    val bottom = if (index == count - 1) style.outer else style.inner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

// 白色主题下的紧凑字号：标题 15、灰色说明 12.5、右侧取值 13.5
private val WhiteHeadlineStyle = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
private val WhiteSupportingStyle = TextStyle(fontSize = 12.5.sp, lineHeight = 17.sp)
private val WhiteTrailingStyle = TextStyle(fontSize = 13.5.sp, lineHeight = 18.sp)

/** 小猫邮票 / 纸质下给一段内容套上紧凑字号（纸质再换成衬线艺术体；颜色仍由外层决定） */
@Composable
private fun whiteStyled(style: TextStyle, content: (@Composable () -> Unit)?): (@Composable () -> Unit)? {
    val groupStyle = groupStyle()
    if (content == null || !groupStyle.compact) return content
    val finalStyle = if (groupStyle.serif) style.copy(fontFamily = PaperFonts.Serif) else style
    return { ProvideTextStyle(LocalTextStyle.current.merge(finalStyle), content) }
}

/** 白色主题的卡片阴影：柔和、扩散 */
internal fun Modifier.whiteCardShadow(radius: androidx.compose.ui.unit.Dp, elevation: androidx.compose.ui.unit.Dp = 10.dp) =
    this.shadow(
        elevation = elevation,
        shape = RoundedCornerShape(radius),
        clip = false,
        ambientColor = WhiteTokens.ShadowAmbient,
        spotColor = WhiteTokens.ShadowSpot,
    )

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
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = if (LocalWhiteTheme.current) whiteSwitchColors() else SwitchDefaults.colors(),
        )
    },
    headlineContent = headlineContent,
)

// 分组里第 index 项的形状，给不方便走 CardGroup 的列表（比如可拖拽排序的）用
fun cardGroupItemShape(index: Int, count: Int): Shape {
    val top = if (index == 0) CardGroupCorner else CardGroupInnerCorner
    val bottom = if (index == count - 1) CardGroupCorner else CardGroupInnerCorner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

// 列表项开头带圆形底色的图标
@Composable
fun CardGroupIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    val animatedContainerColor by animateColorAsState(
        targetValue = containerColor,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    )
    val animatedContentColor by animateColorAsState(
        targetValue = contentColor,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    )
    if (LocalCardMaterial.current == CardMaterial.PAPER) {
        // 纸质：小圆角细边的方块
        Box(
            modifier = modifier
                .size(32.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(PaperTokens.Radius))
                .border(0.5.dp, if (LocalDarkMode.current) LocalStampTokens.current.hairline else PaperTokens.Hairline2, RoundedCornerShape(PaperTokens.Radius)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = animatedContentColor,
            )
        }
        return
    }
    if (LocalWhiteTheme.current) {
        // 小猫屋「白色」：白色圆角小方块，自带一点柔阴影，图标是线稿
        Box(
            modifier = modifier
                .size(32.dp)
                .whiteCardShadow(10.dp, elevation = 4.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = animatedContentColor,
            )
        }
        return
    }
    Box(
        modifier = modifier
            .size(40.dp)
            .background(animatedContainerColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = animatedContentColor,
        )
    }
}

// 标题行右侧显示当前取值的小标签，比如滑块的数值
@Composable
fun CardGroupValue(
    text: String,
    modifier: Modifier = Modifier,
) {
    val white = LocalWhiteTheme.current
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = if (white) LocalStampTokens.current.pill else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (white) LocalStampTokens.current.ink else MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            // 等宽数字，拖动滑块时标签宽度不跳
            style = (if (white) MaterialTheme.typography.labelLarge.merge(WhiteTrailingStyle) else MaterialTheme.typography.labelLarge)
                .copy(fontFeatureSettings = "tnum"),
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
        shape = groupItemShape(index, count),
        color = groupStyle().container ?: CustomColors.listItemColors.containerColor,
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
                        val white = groupStyle().compact
                        item.headlineContent?.let { headline ->
                            ProvideTextStyle(
                                if (white) MaterialTheme.typography.bodyLarge.merge(WhiteHeadlineStyle) else MaterialTheme.typography.bodyLarge,
                                headline,
                            )
                        }
                        item.supportingContent?.let { supporting ->
                            CompositionLocalProvider(
                                LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant
                            ) {
                                ProvideTextStyle(
                                    if (white) MaterialTheme.typography.bodyMedium.merge(WhiteSupportingStyle) else MaterialTheme.typography.bodyMedium,
                                    supporting,
                                )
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

    val style = groupStyle()
    val outerCorner = style.outer
    val innerCorner = style.inner
    val topCorner by animateDpAsState(
        targetValue = if (isPressed || count == 1 || isFirst) outerCorner else innerCorner,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    )
    val bottomCorner by animateDpAsState(
        targetValue = if (isPressed || count == 1 || isLast) outerCorner else innerCorner,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    )

    ListItem(
        headlineContent = whiteStyled(WhiteHeadlineStyle, item.headlineContent) ?: {},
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
        supportingContent = whiteStyled(WhiteSupportingStyle, item.supportingContent),
        leadingContent = item.leadingContent,
        trailingContent = whiteStyled(WhiteTrailingStyle, item.trailingContent),
        colors = item.colors ?: style.container?.let { ListItemDefaults.colors(containerColor = it) } ?: CustomColors.listItemColors,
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

    val style = groupStyle()
    val white = style.compact
    val itemSpacing = style.spacing
    Column(modifier = modifier) {
        if (title != null) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary) {
                ProvideTextStyle(
                    if (white) {
                        TextStyle(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = if (style.serif) PaperFonts.Serif else null,
                        )
                    } else {
                        MaterialTheme.typography.titleSmallEmphasized
                    }
                ) {
                    Box(modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 8.dp)) {
                        title()
                    }
                }
            }
        }
        val count = scope.items.size
        Column(
            modifier = if (style.singleCard && count > 0) {
                Modifier
                    .then(
                        if (style.shadow > 0.dp) {
                            Modifier.shadow(
                                elevation = style.shadow,
                                shape = RoundedCornerShape(style.outer),
                                clip = false,
                                ambientColor = style.ambient,
                                spotColor = style.spot,
                            )
                        } else Modifier
                    )
                    .then(
                        if (style.border != null) {
                            Modifier.border(0.5.dp, style.border, RoundedCornerShape(style.outer))
                        } else Modifier
                    )
            } else Modifier,
        ) {
            scope.items.fastForEachIndexed { index, item ->
                val formContent = item.formContent
                if (formContent != null) {
                    CardGroupFormItem(item = item, formContent = formContent, count = count, index = index)
                } else {
                    CardGroupListItem(item = item, count = count, index = index)
                }
                if (index != count - 1 && itemSpacing > 0.dp) {
                    Spacer(modifier = Modifier.height(itemSpacing))
                }
                val divider = style.divider
                if (index != count - 1 && divider != null) {
                    // 分隔线从文字开头画起，有图标时让开图标
                    val dividerStart = if (item.leadingContent != null) 72.dp else 16.dp
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(style.container ?: CustomColors.listItemColors.containerColor)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(start = dividerStart)
                                .fillMaxWidth()
                                .height(0.5.dp)
                                .background(divider)
                        )
                    }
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

/** 小猫屋「白色」开关：开是黑色轨道 + 白色圆点，关是浅灰轨道 + 白色圆点，没有描边 */
@Composable
fun whiteSwitchColors(): SwitchColors {
    val tokens = LocalStampTokens.current
    return SwitchDefaults.colors(
        checkedThumbColor = tokens.switchThumbOn,
        checkedTrackColor = tokens.ink,
        checkedBorderColor = Color.Transparent,
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = tokens.switchOff,
        uncheckedBorderColor = Color.Transparent,
    )
}
