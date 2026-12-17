package me.rerere.rikkahub.ui.pages.setting

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.ArrowRight01
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.CardGroup
import me.rerere.rikkahub.ui.components.ui.ConnectedChoiceButtons
import me.rerere.rikkahub.ui.components.ui.ConnectedChoiceLabel
import me.rerere.rikkahub.ui.components.ui.StampPage
import me.rerere.rikkahub.ui.components.ui.stampHeaderItem
import me.rerere.rikkahub.ui.components.ui.switchItem
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.hooks.rememberAmoledDarkMode
import me.rerere.rikkahub.ui.hooks.rememberColorMode
import me.rerere.rikkahub.ui.theme.ColorMode
import me.rerere.rikkahub.ui.theme.CustomColors
import me.rerere.rikkahub.ui.theme.LocalStampHeader
import me.rerere.rikkahub.ui.theme.PresetThemes
import me.rerere.rikkahub.ui.theme.presets.WHITE_THEME_ID
import me.rerere.rikkahub.ui.theme.presets.BLACK_STAMP_THEME_ID
import me.rerere.rikkahub.ui.theme.CARD_MATERIAL_PREF_KEY
import me.rerere.rikkahub.ui.theme.CardMaterial
import me.rerere.rikkahub.ui.theme.toCardMaterial
import me.rerere.rikkahub.ui.hooks.rememberSharedPreferenceString
import me.rerere.rikkahub.utils.plus
import org.koin.androidx.compose.koinViewModel

/**
 * 小猫屋「主题」页：颜色模式 + 配色方案（默认 / 白色 / 黑色）+ 材质（默认 / 简约 / 纸质）+ 纯黑深色。
 * 兔子原来的配色方案、动态取色入口不再显示；themeId / dynamicColor 这两个设置照旧保存：
 * 切到白色前记下原来的值，切回默认时还原，不丢数据。
 */
@Composable
fun SettingPreferencesThemePage(vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    var amoledDarkMode by rememberAmoledDarkMode()
    var colorMode by rememberColorMode()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val navController = LocalNavController.current
    val context = LocalContext.current
    val themePrefs = remember(context) { context.getSharedPreferences("maomao_theme", Context.MODE_PRIVATE) }
    val currentScheme = when {
        settings.dynamicColor -> SchemeChoice.DEFAULT
        settings.themeId == WHITE_THEME_ID -> SchemeChoice.WHITE
        settings.themeId == BLACK_STAMP_THEME_ID -> SchemeChoice.BLACK
        else -> SchemeChoice.DEFAULT
    }
    var materialPref by rememberSharedPreferenceString(CARD_MATERIAL_PREF_KEY, CardMaterial.DEFAULT.name)
    val cardMaterial = materialPref.toCardMaterial()
    val stampWhite = LocalStampHeader.current

    Scaffold(
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(stringResource(R.string.setting_page_preferences_theme))
                },
                navigationIcon = {
                    BackButton()
                },
                scrollBehavior = scrollBehavior,
                colors = CustomColors.topBarColors
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = CustomColors.topBarColors.containerColor
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding + PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            stampHeaderItem(white = stampWhite, page = StampPage.THEME, title = "主题", subtitle = "亮一点、暗一点，换一身衣服")
            item {
                CardGroup {
                    formItem(
                        headlineContent = { Text(stringResource(R.string.setting_page_color_mode)) },
                        supportingContent = { Text("跟着手机走，或者一直亮着、一直暗着；配色选白色或黑色时以配色为准") },
                    ) {
                        ConnectedChoiceButtons(
                            options = ColorMode.entries,
                            selected = colorMode,
                            onSelect = { colorMode = it },
                        ) { mode, selected ->
                            ConnectedChoiceLabel(
                                text = when (mode) {
                                    ColorMode.SYSTEM -> stringResource(R.string.setting_page_color_mode_system)
                                    ColorMode.LIGHT -> stringResource(R.string.setting_page_color_mode_light)
                                    ColorMode.DARK -> stringResource(R.string.setting_page_color_mode_dark)
                                },
                                selected = selected,
                            )
                        }
                    }
                    formItem(
                        headlineContent = { Text("配色方案") },
                        supportingContent = { Text("默认跟着上面的亮暗走；白色一直是浅色，黑色一直是深色") },
                    ) {
                        ConnectedChoiceButtons(
                            options = SchemeChoice.entries,
                            selected = currentScheme,
                            onSelect = { choice ->
                                if (choice != currentScheme) {
                                    vm.updateSettings { latest ->
                                        val latestIsStamp = !latest.dynamicColor &&
                                            (latest.themeId == WHITE_THEME_ID || latest.themeId == BLACK_STAMP_THEME_ID)
                                        if (!latestIsStamp) {
                                            // 第一次离开默认：记下原来的配色，回到默认时还原
                                            themePrefs.edit()
                                                .putString("prev_theme_id", latest.themeId)
                                                .putBoolean("prev_dynamic_color", latest.dynamicColor)
                                                .apply()
                                        }
                                        when (choice) {
                                            SchemeChoice.WHITE -> latest.copy(themeId = WHITE_THEME_ID, dynamicColor = false)
                                            SchemeChoice.BLACK -> latest.copy(themeId = BLACK_STAMP_THEME_ID, dynamicColor = false)
                                            SchemeChoice.DEFAULT -> {
                                                val prevId = themePrefs.getString("prev_theme_id", null)
                                                    ?.takeIf { it != WHITE_THEME_ID && it != BLACK_STAMP_THEME_ID }
                                                    ?: PresetThemes.first().id
                                                latest.copy(
                                                    themeId = prevId,
                                                    dynamicColor = themePrefs.getBoolean("prev_dynamic_color", false),
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                        ) { choice, selected ->
                            ConnectedChoiceLabel(
                                text = when (choice) {
                                    SchemeChoice.DEFAULT -> "默认"
                                    SchemeChoice.WHITE -> "白色"
                                    SchemeChoice.BLACK -> "黑色"
                                },
                                selected = selected,
                            )
                        }
                    }
                    formItem(
                        headlineContent = { Text("材质") },
                        supportingContent = { Text("默认是圆角白卡；简约是平平的卡片；纸质像票夹里的小票，细边、淡淡的长影子和花体字") },
                    ) {
                        ConnectedChoiceButtons(
                            options = CardMaterial.entries,
                            selected = cardMaterial,
                            onSelect = { materialPref = it.name },
                        ) { material, selected ->
                            ConnectedChoiceLabel(
                                text = when (material) {
                                    CardMaterial.DEFAULT -> "默认"
                                    CardMaterial.SIMPLE -> "简约"
                                    CardMaterial.PAPER -> "纸质"
                                },
                                selected = selected,
                            )
                        }
                    }
                    switchItem(
                        checked = amoledDarkMode,
                        onCheckedChange = { amoledDarkMode = it },
                        supportingContent = { Text(stringResource(R.string.setting_display_page_amoled_dark_mode_desc)) },
                        headlineContent = { Text(stringResource(R.string.setting_display_page_amoled_dark_mode_title)) },
                    )
                    item(
                        onClick = {
                            navController.navigate(Screen.ChatRoomSettings(assistantId = settings.assistantId.toString()))
                        },
                        headlineContent = { Text("聊天外观") },
                        supportingContent = { Text("气泡、头像、顶栏和输入框长什么样") },
                        trailingContent = { Icon(HugeIcons.ArrowRight01, contentDescription = null) },
                    )
                }
            }
        }
    }
}

private enum class SchemeChoice { DEFAULT, WHITE, BLACK }
