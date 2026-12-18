package me.rerere.rikkahub.ui.pages.setting

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import me.rerere.hugeicons.stroke.ArrowRight01
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.rerere.rikkahub.data.datastore.MyProfile
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.theme.CardStyleSpec
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.cardSurface
import me.rerere.rikkahub.ui.theme.materialButtonColors
import me.rerere.rikkahub.ui.theme.materialTextButtonColors
import org.koin.compose.koinInject

/** 资料还差几项（照 PWA：头像、用户ID、想被叫作、生日、城市） */
fun myProfileMissing(p: MyProfile, userId: String, hasAvatar: Boolean): Int =
    listOf(hasAvatar, userId.isNotBlank(), p.call.isNotBlank(), p.birthday.isNotBlank(), p.city.isNotBlank())
        .count { !it }

/**
 * 我的资料（字段照小猫屋 PWA 设置 · 我的账号）：邮票头 + 头像，名字/用户ID/想被叫作，
 * 生日/MBTI/城市/签名，关于我、希望他怎么对你。名字、想被叫作和两段话每次聊天发给他，其余只在家里显示。
 */
@Composable
fun MyAccountPage() {
    val nav = LocalNavController.current
    val settings = LocalSettings.current
    val store = koinInject<SettingsStore>()
    val scope = rememberCoroutineScope()
    val spec = LocalCardStyle.current

    // 旧「宝宝的简介」并进「关于我」
    var p by remember {
        mutableStateOf(settings.myProfile.let { if (it.notes.isBlank()) it.copy(notes = settings.spaceIntro) else it })
    }
    var userId by remember { mutableStateOf(settings.displaySetting.userNickname) }
    var confirmReset by remember { mutableStateOf(false) }
    var dirty by remember { mutableStateOf(false) }
    LaunchedEffect(p, userId, dirty) {
        if (!dirty) return@LaunchedEffect
        delay(350)
        store.update { it.copy(myProfile = p, displaySetting = it.displaySetting.copy(userNickname = userId)) }
    }
    fun edit(f: (MyProfile) -> MyProfile) { p = f(p); dirty = true }

    val title = p.real.ifBlank { if (userId.isNotBlank()) "@$userId" else "还没填名字" }
    Column(
        Modifier.fillMaxSize().background(spec.pageBackground.copy(alpha = 1f)).statusBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding()
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("‹", fontSize = 26.sp, color = spec.ink,
                modifier = Modifier.clickable { nav.popBackStack() }.padding(horizontal = 8.dp))
            Text("我的资料", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = spec.ink, fontFamily = spec.titleFont)
        }

        // 邮票头：No.000 ACCOUNT / 头像 / 名字 / 点击头像更换
        Column(
            Modifier.fillMaxWidth().padding(vertical = 8.dp).cardSurface(spec).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth()) {
                Text("No.000", fontSize = 9.sp, letterSpacing = 1.sp, color = spec.inkFaint, modifier = Modifier.weight(1f))
                Text("ACCOUNT", fontSize = 9.sp, letterSpacing = 2.sp, color = spec.inkFaint)
            }
            Spacer(Modifier.height(8.dp))
            UIAvatar(
                name = title, value = settings.displaySetting.userAvatar,
                modifier = Modifier.size(84.dp),
                onUpdate = { a: Avatar ->
                    scope.launch { store.update { it.copy(displaySetting = it.displaySetting.copy(userAvatar = a)) } }
                },
            )
            Spacer(Modifier.height(10.dp))
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = spec.ink, fontFamily = spec.titleFont)
            Row(verticalAlignment = Alignment.Bottom) {
                Text("点击头像更换", fontSize = 11.sp, color = spec.inkSub)
                Text(" Tap to change", fontSize = 9.sp, fontStyle = FontStyle.Italic, color = spec.inkFaint)
            }
        }

        Group(spec) {
            EdRow("名字", "Name", p.real, "比如 念念", spec) { v -> edit { it.copy(real = v.take(24)) } }
            Hair(spec)
            EdRow("用户ID", "User ID", userId, "念念有词", spec, prefix = "@") { v ->
                userId = v.trimStart('@').replace(Regex("\\s+"), "").take(24); dirty = true
            }
            Hair(spec)
            EdRow("想被叫作", "Call me", p.call, "小宝、宝宝", spec) { v -> edit { it.copy(call = v.take(40)) } }
        }
        AcNote("名字和想被叫作会告诉他，用户ID 是聊天页显示的。想被叫作可以写好几个，用顿号隔开。", spec)

        Group(spec) {
            EdRow("生日", "Birthday", p.birthday, "比如 2002-11-28", spec) { v -> edit { it.copy(birthday = v.take(10)) } }
            Hair(spec)
            EdRow("MBTI", "Type", p.mbti, "比如 INFP", spec, caps = true) { v -> edit { it.copy(mbti = v.uppercase().take(6)) } }
            Hair(spec)
            EdRow("所在城市", "City", p.city, "天气和时间跟着它", spec) { v -> edit { it.copy(city = v.take(20)) } }
            Hair(spec)
            EdRow("个人签名", "Signature", p.signature, "写点什么", spec) { v -> edit { it.copy(signature = v.take(40)) } }
        }

        AcLabel("关于我", "About me", spec)
        NotesBox(p.notes, "你是谁、在做什么、喜欢和讨厌什么、最近在忙什么……", spec) { v -> edit { it.copy(notes = v) } }
        AcLabel("希望他怎么对你", "How to treat me", spec)
        NotesBox(p.treat, "说话的语气、要不要撒娇、回复长短、哪些话题别提……", spec) { v -> edit { it.copy(treat = v) } }
        AcNote("这两段和名字、想被叫作会一起发给他，每次聊天都带着。签名、生日这些只在小猫屋里显示。", spec)

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { confirmReset = true }, colors = materialButtonColors(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
        ) { Text("恢复默认头像和资料") }
        Spacer(Modifier.height(40.dp))
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("恢复默认？") },
            text = { Text("头像和这页的资料都会清空。") },
            confirmButton = {
                TextButton(colors = materialTextButtonColors(), onClick = {
                    p = MyProfile(); userId = ""; dirty = false
                    scope.launch {
                        store.update {
                            it.copy(myProfile = MyProfile(), spaceIntro = "",
                                displaySetting = it.displaySetting.copy(userAvatar = Avatar.Dummy, userNickname = ""))
                        }
                    }
                    confirmReset = false
                }) { Text("清空") }
            },
            dismissButton = { TextButton(colors = materialTextButtonColors(), onClick = { confirmReset = false }) { Text("算了") } },
        )
    }
}

@Composable
private fun Group(spec: CardStyleSpec, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 10.dp).cardSurface(spec, RoundedCornerShape(spec.groupCorner))
        .padding(horizontal = 16.dp)) { content() }
}

@Composable
private fun Hair(spec: CardStyleSpec) {
    // 小猫邮票照环境感知不画分隔线
    if (spec.texture != me.rerere.rikkahub.ui.theme.CardTexture.KITTY_STAMP)
        HorizontalDivider(thickness = 0.6.dp, color = spec.hair)
}

@Composable
private fun EdRow(
    label: String, en: String, value: String, placeholder: String, spec: CardStyleSpec,
    prefix: String = "", caps: Boolean = false, onChange: (String) -> Unit,
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.width(118.dp), verticalAlignment = Alignment.Bottom) {
            Text(label, fontSize = 14.sp, color = spec.ink)
            Text(" $en", fontSize = 9.sp, fontStyle = FontStyle.Italic, color = spec.inkFaint)
        }
        if (prefix.isNotEmpty()) Text(prefix, fontSize = 14.sp, color = spec.inkSub)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (value.isEmpty()) Text(placeholder, fontSize = 14.sp, color = spec.inkFaint, textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth())
            BasicTextField(
                value = value, onValueChange = onChange, singleLine = true,
                textStyle = TextStyle(fontSize = 14.sp, color = spec.ink, textAlign = TextAlign.End),
                cursorBrush = SolidColor(spec.accent),
                keyboardOptions = if (caps) KeyboardOptions(capitalization = KeyboardCapitalization.Characters) else KeyboardOptions.Default,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AcNote(text: String, spec: CardStyleSpec) =
    Text(text, fontSize = 11.sp, color = spec.inkSub, lineHeight = 16.sp,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp))

@Composable
private fun AcLabel(title: String, en: String, spec: CardStyleSpec) {
    Row(Modifier.padding(start = 6.dp, top = 12.dp, bottom = 6.dp), verticalAlignment = Alignment.Bottom) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = spec.inkSub)
        Text(" $en", fontSize = 9.sp, fontStyle = FontStyle.Italic, color = spec.inkFaint)
    }
}

@Composable
private fun NotesBox(value: String, placeholder: String, spec: CardStyleSpec, onChange: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().cardSurface(spec, RoundedCornerShape(spec.groupCorner)).padding(16.dp)) {
        if (value.isEmpty()) Text(placeholder, fontSize = 14.sp, color = spec.inkFaint, lineHeight = 21.sp)
        BasicTextField(
            value = value, onValueChange = onChange,
            textStyle = TextStyle(fontSize = 14.sp, color = spec.ink, lineHeight = 21.sp),
            cursorBrush = SolidColor(spec.accent), minLines = 5,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 设置顶部头像卡（照 Virgo MsHeaderCard 取值），卡面跟皮肤×材质。 */
@Composable
fun SettingsHeaderCard(name: String, sub: String, avatarName: String, avatar: Avatar, onClick: () -> Unit) {
    val spec = LocalCardStyle.current
    Row(
        Modifier.fillMaxWidth().cardSurface(spec, RoundedCornerShape(16.dp)).clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UIAvatar(name = avatarName, value = avatar,
            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(27.dp)), onClick = onClick)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, fontSize = 19.sp, fontWeight = FontWeight.SemiBold,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(sub, fontSize = 13.sp, maxLines = 1,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
        }
        androidx.compose.material3.Icon(
            me.rerere.hugeicons.HugeIcons.ArrowRight01, null, Modifier.size(16.dp),
            tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
        )
    }
}
