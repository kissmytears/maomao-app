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
            item {
                Text(
                    "打开以后，他回话前会知道现在几点、你在哪个城市、外面冷不冷，聊起来更自然。",
                    fontSize = 13.sp, lineHeight = 20.sp, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                )
            }
            item {
                KcCard {
                    KcHeader(HugeIcons.Clock01, "时间感知", "Time", env.time)
                    KcDesc("告诉他现在的日期、星期和时段（凌晨、上午、下午、深夜）。")
                    KcSwitchRow("启用时间感知", env.time) { update(env.copy(time = it)) }
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFF5F5F7)).padding(16.dp, 12.dp)
                    ) {
                        Text("现在是 ${envNowText()}", fontSize = 14.sp, color = Color(0xFF6E6E73))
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
                        "◎ 用手机定位填城市", fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        Text(
                            "实时数据", fontSize = 16.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text("Current", fontSize = 11.sp, color = Color(0xFFA2A2A6))
                        Spacer(Modifier.size(10.dp))
                        Box(
                            Modifier.size(42.dp).shadow(4.dp, CircleShape)
                                .clip(CircleShape).background(Color.White)
                                .clickable { refresh() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(HugeIcons.Refresh, "刷新", Modifier.size(20.dp), tint = Color(0xFF3A3A3D))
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
                    Text("● $foot", fontSize = 13.sp, color = Color(0xFF9A9A9F))
                }
            }
            item {
                KcCard {
                    Text("他会看到", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Preview", fontSize = 11.sp, color = Color(0xFFA2A2A6))
                    Spacer(Modifier.height(14.dp))
                    val preview = buildEnvPrompt(env)
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFF5F5F7)).padding(16.dp, 14.dp)
                    ) {
                        Text(
                            preview.ifBlank { "两个都关着，他什么也看不到" },
                            fontSize = 14.sp, lineHeight = 24.sp,
                            color = if (preview.isBlank()) Color(0xFFB0B0B5) else Color(0xFF555555),
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

/** 小猫邮票头：白底方角、齿孔圆点边、内细框、No.002 / CONTEXT、线描小猫。 */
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
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 6.dp)
            .shadow(8.dp, RoundedCornerShape(0.dp))
            .background(Color.White)
            .padding(14.dp)
    ) {
        // 齿孔边：四边一圈小圆点，照 PWA mask 12px 一格
        Canvas(Modifier.matchParentSize()) {
            val r = 2.6.dp.toPx(); val step = 12.dp.toPx(); val inset = 1.dp.toPx()
            var x = step / 2
            while (x < size.width) {
                drawCircle(Color(0xFFF4F4F6), r, Offset(x, inset))
                drawCircle(Color(0xFFF4F4F6), r, Offset(x, size.height - inset))
                x += step
            }
            var y = step / 2
            while (y < size.height) {
                drawCircle(Color(0xFFF4F4F6), r, Offset(inset, y))
                drawCircle(Color(0xFFF4F4F6), r, Offset(size.width - inset, y))
                y += step
            }
        }
        Column(
            Modifier.fillMaxWidth().border(1.dp, Color(0xFFDEDEE0))
                .padding(horizontal = 18.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    "No.002", fontSize = 11.sp, letterSpacing = 1.8.sp,
                    color = Color(0xFFA8A8AC), fontFamily = FontFamily.SansSerif,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "CONTEXT", fontSize = 11.sp, letterSpacing = 1.8.sp,
                    color = Color(0xFFA8A8AC), fontFamily = FontFamily.SansSerif,
                )
            }
            StampCat()
            Text(
                "环境感知", fontSize = 25.sp, fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.5.sp, color = Color(0xFF222222),
            )
            Spacer(Modifier.height(10.dp))
            Text(sub, fontSize = 13.5.sp, color = Color(0xFFA2A2A6))
        }
    }
}

/** 线描小猫，照 PWA .stamp-cat 的 SVG 路径（viewBox 5 2 60 60）描。 */
@Composable
private fun StampCat() {
    Canvas(Modifier.size(50.dp).padding(bottom = 2.dp)) {
        val sx = size.width / 60f
        val sy = size.height / 60f
        fun pt(x: Float, y: Float) = Offset((x - 5f) * sx, (y - 2f) * sy)
        val stroke = Stroke(
            width = 1.3f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round,
        )
        val color = Color(0xFF7D7D82)
        val body = Path().apply {
            moveTo(pt(21.5f, 25.5f).x, pt(21.5f, 25.5f).y)
            cubicTo(pt(19.6f, 22.4f).x, pt(19.6f, 22.4f).y, pt(19.2f, 18.2f).x, pt(19.2f, 18.2f).y, pt(20.4f, 13.6f).x, pt(20.4f, 13.6f).y)
            lineTo(pt(21.6f, 8.2f).x, pt(21.6f, 8.2f).y)
            cubicTo(pt(24f, 10.4f).x, pt(24f, 10.4f).y, pt(25.6f, 11.9f).x, pt(25.6f, 11.9f).y, pt(26.8f, 13f).x, pt(26.8f, 13f).y)
            cubicTo(pt(28.6f, 12.2f).x, pt(28.6f, 12.2f).y, pt(30.8f, 11.9f).x, pt(30.8f, 11.9f).y, pt(32.6f, 12.3f).x, pt(32.6f, 12.3f).y)
            lineTo(pt(36.2f, 8.9f).x, pt(36.2f, 8.9f).y)
            cubicTo(pt(37f, 12.4f).x, pt(37f, 12.4f).y, pt(37.2f, 15.6f).x, pt(37.2f, 15.6f).y, pt(36.8f, 18.6f).x, pt(36.8f, 18.6f).y)
            cubicTo(pt(36.4f, 22.6f).x, pt(36.4f, 22.6f).y, pt(34.6f, 25.6f).x, pt(34.6f, 25.6f).y, pt(32.2f, 27.3f).x, pt(32.2f, 27.3f).y)
            cubicTo(pt(37.6f, 29.4f).x, pt(37.6f, 29.4f).y, pt(42.6f, 34.4f).x, pt(42.6f, 34.4f).y, pt(43.9f, 41.2f).x, pt(43.9f, 41.2f).y)
            cubicTo(pt(45f, 47f).x, pt(45f, 47f).y, pt(42.4f, 52.6f).x, pt(42.4f, 52.6f).y, pt(37.4f, 54.6f).x, pt(37.4f, 54.6f).y)
            cubicTo(pt(34.6f, 55.6f).x, pt(34.6f, 55.6f).y, pt(30f, 55.8f).x, pt(30f, 55.8f).y, pt(26.2f, 55.6f).x, pt(26.2f, 55.6f).y)
            cubicTo(pt(22.8f, 55.4f).x, pt(22.8f, 55.4f).y, pt(21.4f, 54f).x, pt(21.4f, 54f).y, pt(21.6f, 51.4f).x, pt(21.6f, 51.4f).y)
            cubicTo(pt(22f, 46.6f).x, pt(22f, 46.6f).y, pt(23.6f, 41.8f).x, pt(23.6f, 41.8f).y, pt(24.8f, 37.6f).x, pt(24.8f, 37.6f).y)
            cubicTo(pt(25.4f, 35.2f).x, pt(25.4f, 35.2f).y, pt(25f, 32.8f).x, pt(25f, 32.8f).y, pt(23.8f, 30.6f).x, pt(23.8f, 30.6f).y)
            cubicTo(pt(23f, 29f).x, pt(23f, 29f).y, pt(22.2f, 27.4f).x, pt(22.2f, 27.4f).y, pt(21.5f, 25.5f).x, pt(21.5f, 25.5f).y)
            close()
        }
        drawPath(body, color, style = stroke)
        val leg = Path().apply {
            moveTo(pt(30.4f, 55.4f).x, pt(30.4f, 55.4f).y)
            cubicTo(pt(30.2f, 50.6f).x, pt(30.2f, 50.6f).y, pt(29.8f, 46.8f).x, pt(29.8f, 46.8f).y, pt(28.6f, 43.6f).x, pt(28.6f, 43.6f).y)
        }
        drawPath(leg, color, style = stroke)
        val tail = Path().apply {
            moveTo(pt(42.6f, 50.6f).x, pt(42.6f, 50.6f).y)
            cubicTo(pt(47.4f, 51.6f).x, pt(47.4f, 51.6f).y, pt(51.8f, 50f).x, pt(51.8f, 50f).y, pt(53.4f, 46.4f).x, pt(53.4f, 46.4f).y)
            cubicTo(pt(54.6f, 43.6f).x, pt(54.6f, 43.6f).y, pt(53.4f, 40.8f).x, pt(53.4f, 40.8f).y, pt(50.8f, 40.6f).x, pt(50.8f, 40.6f).y)
        }
        drawPath(tail, color, style = stroke)
        // 闭眼 + 小嘴
        drawLine(color, pt(25.4f, 19.6f), pt(26.4f, 20.2f), stroke.width, StrokeCap.Round)
        drawLine(color, pt(26.4f, 20.2f), pt(27.4f, 19.6f), stroke.width, StrokeCap.Round)
        drawLine(color, pt(31.2f, 19.4f), pt(32.2f, 20f), stroke.width, StrokeCap.Round)
        drawLine(color, pt(32.2f, 20f), pt(33.2f, 19.4f), stroke.width, StrokeCap.Round)
        drawLine(color, pt(28.8f, 22.6f), pt(29.4f, 23.2f), stroke.width, StrokeCap.Round)
        drawLine(color, pt(29.4f, 23.2f), pt(30f, 22.6f), stroke.width, StrokeCap.Round)
    }
}

/** kc 卡：白卡圆角28、内边距22、柔影（PWA .kc） */
@Composable
private fun KcCard(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().shadow(10.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp)).background(Color.White)
            .padding(22.dp),
    ) { content() }
}

@Composable
private fun KcHeader(icon: ImageVector, title: String, english: String, on: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            Modifier.size(46.dp).shadow(5.dp, RoundedCornerShape(15.dp))
                .clip(RoundedCornerShape(15.dp)).background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, Modifier.size(24.dp), tint = Color(0xFF3A3A3D))
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF222222))
            Text(english, fontSize = 11.sp, color = Color(0xFFA2A2A6))
        }
        Box(
            Modifier.clip(RoundedCornerShape(99.dp))
                .background(if (on) Color(0xFF2B2B2E) else Color(0xFFECECEF))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                if (on) "ON" else "OFF", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = if (on) Color.White else Color(0xFFA2A2A6),
            )
        }
    }
}

@Composable
private fun KcDesc(text: String) {
    Text(
        text, fontSize = 14.sp, lineHeight = 24.sp, color = Color(0xFF9A9A9F),
        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp),
    )
}

@Composable
private fun KcSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold,
            color = Color(0xFF333333), modifier = Modifier.weight(1f))
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = Color(0xFF2B2B2E),
                checkedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFE3E4E8),
                uncheckedThumbColor = Color.White,
                uncheckedBorderColor = Color.Transparent,
                checkedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun EnvField(
    label: String, english: String, value: String, placeholder: String,
    modifier: Modifier = Modifier, onChange: (String) -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF8A8A8F))
            Spacer(Modifier.size(6.dp))
            Text(english, fontSize = 11.sp, color = Color(0xFFA2A2A6))
        }
        TextField(
            value = value, onValueChange = onChange, singleLine = true,
            placeholder = { Text(placeholder, color = Color(0xFFB8B8BD)) },
            colors = materialTextFieldColors(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EnvStat(label: String, english: String, value: String?, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFFF5F5F7))
            .padding(vertical = 18.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(value ?: "--", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF222222))
        Text(label, fontSize = 12.sp, color = Color(0xFF8A8A8F))
        Text(english, fontSize = 11.sp, color = Color(0xFFA2A2A6))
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
