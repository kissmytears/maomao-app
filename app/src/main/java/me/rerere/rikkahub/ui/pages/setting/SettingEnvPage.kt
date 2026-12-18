package me.rerere.rikkahub.ui.pages.setting

import android.Manifest
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.net.URLEncoder
import java.time.LocalDateTime
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Clock01
import me.rerere.hugeicons.stroke.Refresh
import me.rerere.hugeicons.stroke.Route01
import me.rerere.rikkahub.data.ai.buildEnvPrompt
import me.rerere.rikkahub.data.ai.envNowText
import me.rerere.rikkahub.data.ai.weatherCodeText
import me.rerere.rikkahub.data.model.EnvSettings
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.theme.CardTexture
import me.rerere.rikkahub.ui.theme.CormorantFamily
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.SkinCard
import me.rerere.rikkahub.ui.theme.SkinCardHeader
import me.rerere.rikkahub.ui.theme.SkinInset
import me.rerere.rikkahub.ui.theme.SkinNote
import me.rerere.rikkahub.ui.theme.SkinPageHeader
import me.rerere.rikkahub.ui.theme.SkinPageNote
import me.rerere.rikkahub.ui.theme.cardSurface
import me.rerere.rikkahub.ui.theme.materialSwitchColors
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.em
import me.rerere.rikkahub.ui.theme.CustomColors
import me.rerere.rikkahub.ui.theme.materialTextFieldColors
import me.rerere.rikkahub.utils.JsonInstant
import me.rerere.rikkahub.utils.plus
import okhttp3.OkHttpClient
import okhttp3.Request
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/**
 * 环境感知整页，照小猫屋 PWA settings/index.html #pg-env 搬：
 * 小猫邮票头（No.002 / CONTEXT、线描小猫）+ kc 卡片套件
 * （时间感知 / 地点与天气 / 实时数据 / 他会看到）。
 */
@Composable
fun SettingEnvPage(vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val env = settings.envSettings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val client = koinInject<OkHttpClient>()
    var busy by remember { mutableStateOf(false) }

    fun update(next: EnvSettings) = vm.updateSettings { it.copy(envSettings = next) }

    fun refresh() {
        val city = env.city.trim()
        if (city.isBlank()) {
            Toast.makeText(context, "先填城市", Toast.LENGTH_SHORT).show()
            return
        }
        if (busy) return
        busy = true
        scope.launch {
            val result = runCatching { fetchEnvWeather(client, city) }
            busy = false
            result.onSuccess { w ->
                update(
                    env.copy(
                        weatherCity = city,
                        weatherTemp = w.temp, weatherHum = w.hum, weatherWind = w.wind,
                        weatherFeel = w.feel, weatherCode = w.code,
                        weatherAt = System.currentTimeMillis(),
                    )
                )
                Toast.makeText(context, "天气更新好啦", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(
                    context,
                    if (it.message == "nf") "没找到这个城市" else "拿不到天气，等会再试",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    // 地点开着、天气过期（30 分钟）进页自动刷新，照 PWA
    LaunchedEffect(env.place, env.city) {
        if (env.place && env.city.isNotBlank() &&
            System.currentTimeMillis() - env.weatherAt > 30 * 60_000L
        ) refresh()
    }

    fun locate() {
        scope.launch {
            val city = withContext(Dispatchers.IO) {
                runCatching {
                    val lm = context.getSystemService(LocationManager::class.java)
                    val loc = listOf(
                        LocationManager.GPS_PROVIDER,
                        LocationManager.NETWORK_PROVIDER,
                        LocationManager.PASSIVE_PROVIDER,
                    ).firstNotNullOfOrNull { provider ->
                        runCatching { lm?.getLastKnownLocation(provider) }.getOrNull()
                    } ?: return@runCatching null
                    @Suppress("DEPRECATION")
                    Geocoder(context).getFromLocation(loc.latitude, loc.longitude, 1)
                        ?.firstOrNull()?.let { it.locality ?: it.subAdminArea ?: it.adminArea }
                        ?.removeSuffix("市")
                }.getOrNull()
            }
            if (city.isNullOrBlank()) {
                Toast.makeText(context, "定位到了，但认不出城市，手填一下吧", Toast.LENGTH_SHORT).show()
            } else {
                update(env.copy(city = city))
            }
        }
    }
    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) locate()
        else Toast.makeText(context, "没拿到定位权限", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("环境感知") },
                navigationIcon = { BackButton() },
                colors = CustomColors.topBarColors,
            )
        },
        containerColor = CustomColors.topBarColors.containerColor,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding + androidx.compose.foundation.layout.PaddingValues(
                horizontal = 26.dp, vertical = 8.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item { EnvStampHeader(env) }
            item { SkinPageNote("打开以后，他回话前会知道现在几点、你在哪个城市、外面冷不冷，聊起来更自然。") }
            item {
                KcCard {
                    KcHeader(HugeIcons.Clock01, "时间感知", "Time", env.time)
                    KcDesc("告诉他现在的日期、星期和时段（凌晨、上午、下午、深夜）。")
                    KcSwitchRow("启用时间感知", env.time) { update(env.copy(time = it)) }
                    SkinInset(Modifier.fillMaxWidth()) {
                        Text("现在是 ${envNowText()}", fontSize = 12.sp, color = LocalCardStyle.current.inkSub)
                    }
                }
            }
            item {
                KcCard {
                    KcHeader(HugeIcons.Route01, "地点与天气", "Place", env.place)
                    KcDesc("按城市拿实时天气，他会顺口关心你冷不冷、要不要带伞。只到城市，不用精确位置。")
                    KcSwitchRow("启用地点感知", env.place) { on ->
                        update(env.copy(place = on))
                        if (on && env.city.isNotBlank() && env.weatherAt == 0L) refresh()
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        EnvField("城市", "Region", env.city, "比如 广州", Modifier.weight(1f)) {
                            update(env.copy(city = it.take(20)))
                        }
                        EnvField("地点", "Detail", env.detail, "公司、家里", Modifier.weight(1f)) {
                            update(env.copy(detail = it.take(20)))
                        }
                    }
                    Text(
                        "◎ 用手机定位填城市", fontSize = 11.5.sp,
                        color = LocalCardStyle.current.inkSub,
                        modifier = Modifier.clickable {
                            if (ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_COARSE_LOCATION,
                                ) == PackageManager.PERMISSION_GRANTED
                            ) locate()
                            else locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }.padding(4.dp),
                    )
                }
            }
            item {
                KcCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { SkinCardHeader(null, "实时数据", "Current", null) }
                        val sp = LocalCardStyle.current
                        Box(
                            Modifier.size(34.dp)
                                .cardSurface(sp, CircleShape, shadowScale = 0.6f)
                                .clickable { refresh() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(HugeIcons.Refresh, "刷新", Modifier.size(17.dp), tint = sp.ink)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        EnvStat("温度", "Temp", env.weatherTemp?.let { "${it.roundToInt()}°" }, Modifier.weight(1f))
                        EnvStat("湿度", "Humid", env.weatherHum?.let { "${it.roundToInt()}%" }, Modifier.weight(1f))
                        EnvStat("风速", "Wind", env.weatherWind?.let { "${it.roundToInt()}" }, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(14.dp))
                    val foot = when {
                        env.weatherAt > 0 && env.weatherTemp != null -> {
                            val mins = ((System.currentTimeMillis() - env.weatherAt) / 60_000L).toInt()
                            val ago = when {
                                mins < 1 -> "刚刚更新"
                                mins < 60 -> "${mins}分钟前更新"
                                else -> "${(mins / 60.0).roundToInt()}小时前更新"
                            }
                            val code = env.weatherCode?.let { weatherCodeText(it) } ?: ""
                            val feel = env.weatherFeel?.let { " · 体感${it.roundToInt()}°C" } ?: ""
                            "${env.weatherCity} · $code$feel · $ago"
                        }
                        env.city.isNotBlank() -> "点右上角刷新拿天气"
                        else -> "先填城市再刷新"
                    }
                    SkinNote("● $foot")
                }
            }
            item {
                KcCard {
                    SkinCardHeader(null, "他会看到", "Preview", null)
                    Spacer(Modifier.height(12.dp))
                    val preview = buildEnvPrompt(env)
                    SkinInset(Modifier.fillMaxWidth()) {
                        Text(
                            preview.ifBlank { "两个都关着，他什么也看不到" },
                            fontSize = 12.sp, lineHeight = 20.sp,
                            color = if (preview.isBlank()) LocalCardStyle.current.inkFaint else LocalCardStyle.current.ink,
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

/** 页顶跟皮肤：小猫邮票 = PWA 齿孔邮票 No.002 / CONTEXT；丁香 = Virgo 纸头；茉莉 = 票夹版头 */
@Composable
private fun EnvStampHeader(env: EnvSettings) {
    val now = LocalDateTime.now()
    val week = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")[now.dayOfWeek.value - 1]
    val sub = if (env.place && env.weatherCity == env.city && env.weatherTemp != null) {
        val code = env.weatherCode?.let { weatherCodeText(it) } ?: ""
        "$week %02d:%02d · ${env.weatherCity} $code ${env.weatherTemp.roundToInt()}°"
            .format(now.hour, now.minute)
    } else {
        "$week %02d:%02d".format(now.hour, now.minute)
    }
    SkinPageHeader(no = "No.002", english = "Context", title = "环境感知", subtitle = sub)
}

/** kc 卡跟皮肤 */
@Composable
private fun KcCard(content: @Composable () -> Unit) {
    SkinCard { content() }
}

@Composable
private fun KcHeader(icon: ImageVector, title: String, english: String, on: Boolean) {
    SkinCardHeader(icon, title, english, on)
}

@Composable
private fun KcDesc(text: String) {
    SkinNote(text, Modifier.padding(top = 11.dp, bottom = 3.dp))
}

@Composable
private fun KcSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val sp = LocalCardStyle.current
        Text(label, fontSize = sp.itemTitleSize.sp, letterSpacing = sp.itemTitleSpacing.em,
            fontWeight = if (sp.texture == CardTexture.JASMINE_LETTER) FontWeight.Normal else FontWeight.SemiBold,
            color = sp.ink, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, colors = materialSwitchColors())
    }
}

@Composable
private fun EnvField(
    label: String, english: String, value: String, placeholder: String,
    modifier: Modifier = Modifier, onChange: (String) -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val sp = LocalCardStyle.current
        Row(verticalAlignment = Alignment.Bottom) {
            Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = sp.inkSub)
            Spacer(Modifier.size(5.dp))
            Text(
                english, fontSize = 9.sp, color = sp.inkFaint, fontFamily = sp.captionFont,
                fontStyle = if (sp.captionItalic) FontStyle.Italic else FontStyle.Normal,
            )
        }
        TextField(
            value = value, onValueChange = onChange, singleLine = true,
            placeholder = { Text(placeholder, color = sp.inkFaint) },
            colors = materialTextFieldColors(),
            shape = RoundedCornerShape(sp.fieldCorner),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EnvStat(label: String, english: String, value: String?, modifier: Modifier = Modifier) {
    val sp = LocalCardStyle.current
    SkinInset(modifier) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // 数字：邮票粗黑体、丁香 Virgo 衬线、茉莉 Cormorant
            Text(
                value ?: "--", fontSize = 18.sp, color = sp.ink,
                fontWeight = if (sp.texture == CardTexture.KITTY_STAMP) FontWeight.Bold else FontWeight.SemiBold,
                fontFamily = when (sp.texture) {
                    CardTexture.KITTY_STAMP -> FontFamily.Default
                    CardTexture.LILAC_LETTER -> FontFamily.Serif
                    CardTexture.JASMINE_LETTER -> CormorantFamily
                },
            )
            Text(label, fontSize = 10.sp, color = sp.inkSub)
            Text(english, fontSize = 9.sp, color = sp.inkFaint, fontFamily = sp.captionFont)
        }
    }
}

private data class EnvWeather(
    val temp: Double, val hum: Double, val wind: Double, val feel: Double, val code: Int,
)

/** 照 PWA：先地理编码城市，再 Open-Meteo 实时天气。 */
private suspend fun fetchEnvWeather(client: OkHttpClient, city: String): EnvWeather =
    withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(city, "UTF-8")
        val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?count=1&language=zh&name=$encoded"
        val place = client.newCall(Request.Builder().url(geoUrl).build()).execute().use { resp ->
            check(resp.isSuccessful) { "geo ${resp.code}" }
            val root = JsonInstant.parseToJsonElement(resp.body?.string() ?: error("empty")).jsonObject
            root["results"]?.jsonArray?.firstOrNull()?.jsonObject ?: error("nf")
        }
        val lat = place["latitude"]?.jsonPrimitive?.doubleOrNull ?: error("nf")
        val lon = place["longitude"]?.jsonPrimitive?.doubleOrNull ?: error("nf")
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m" +
            "&timezone=auto"
        client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
            check(resp.isSuccessful) { "forecast ${resp.code}" }
            val root = JsonInstant.parseToJsonElement(resp.body?.string() ?: error("empty")).jsonObject
            val cu = root["current"]?.jsonObject ?: error("empty")
            EnvWeather(
                temp = cu["temperature_2m"]?.jsonPrimitive?.doubleOrNull ?: error("empty"),
                hum = cu["relative_humidity_2m"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                wind = cu["wind_speed_10m"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                feel = cu["apparent_temperature"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                code = cu["weather_code"]?.jsonPrimitive?.intOrNull ?: 0,
            )
        }
    }
