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
import me.rerere.rikkahub.ui.theme.LocalWhiteTheme
import me.rerere.rikkahub.ui.theme.PresetThemes
import me.rerere.rikkahub.ui.theme.presets.WHITE_THEME_ID
import me.rerere.rikkahub.utils.plus
import org.koin.androidx.compose.koinViewModel

/**
 * 小猫屋「主题」页：颜色模式 + 主题（默认 · 原版极简 / 白色小猫邮票）+ 纯黑深色。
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
    val isWhite = !settings.dynamicColor && settings.themeId == WHITE_THEME_ID
    val stampWhite = LocalWhiteTheme.current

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
                        supportingContent = { Text("跟着手机走，或者一直亮着、一直暗着") },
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
                        headlineContent = { Text("主题") },
                        supportingContent = { Text("默认是原来的样子；白色是小猫邮票：白卡片、黑色点缀、浅灰小字，浅色模式下生效") },
                    ) {
                        ConnectedChoiceButtons(
                            options = listOf(false, true),
                            selected = isWhite,
                            onSelect = { white ->
                                if (white != isWhite) {
                                    vm.updateSettings { latest ->
                                        if (white) {
                                            themePrefs.edit()
                                                .putString("prev_theme_id", latest.themeId)
                                                .putBoolean("prev_dynamic_color", latest.dynamicColor)
                                                .apply()
                                            latest.copy(themeId = WHITE_THEME_ID, dynamicColor = false)
                                        } else {
                                            val prevId = themePrefs.getString("prev_theme_id", null)
                                                ?.takeIf { it != WHITE_THEME_ID }
                                                ?: PresetThemes.first().id
                                            latest.copy(
                                                themeId = prevId,
                                                dynamicColor = themePrefs.getBoolean("prev_dynamic_color", latest.dynamicColor),
                                            )
                                        }
                                    }
                                }
                            },
                        ) { white, selected ->
                            ConnectedChoiceLabel(text = if (white) "白色" else "默认 · 原版极简", selected = selected)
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
