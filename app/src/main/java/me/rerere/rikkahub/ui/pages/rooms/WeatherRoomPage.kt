package me.rerere.rikkahub.ui.pages.rooms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import me.rerere.ai.provider.ProviderManager
import me.rerere.rikkahub.data.ai.WEATHER_CITIES
import me.rerere.rikkahub.data.ai.weatherCodeText
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.theme.CardStyleSpec
import me.rerere.rikkahub.ui.theme.LocalCardStyle
import me.rerere.rikkahub.ui.theme.cardSurface
import me.rerere.rikkahub.ui.theme.materialOutlinedTextFieldColors
import me.rerere.rikkahub.ui.theme.materialTextButtonColors
import me.rerere.rikkahub.utils.JsonInstant
import okhttp3.OkHttpClient
import okhttp3.Request
import org.koin.compose.koinInject
import java.net.URLEncoder
import kotlin.math.roundToInt

/**
 * 天气房间（Virgo 的 Open-Meteo 路子）+ 桌面天气组件骨架。
 * 真：定位（粗略位置权限）/ 手动搜城市 / 常用城市，当前天气 + 7 天预报，
 * 城市与缓存落库（RoomsExtraStore），桌面组件读缓存点开进本页。
 * 无 key 明说：Open-Meteo 免密钥，不用填任何 key；坐标只存本机，
 * 请求时发给 Open-Meteo 换天气。骨架：桌面组件不在桌面自动刷新，
 * 进天气房间刷新后组件跟着更新。
 */

private data class WeatherNow(
    val temp: Double,
    val feels: Double?,
    val humidity: Int?,
    val wind: Double?,
    val code: Int?,
)

private data class WeatherDay(
    val date: String,
    val code: Int?,
    val max: Double?,
    val min: Double?,
    val pop: Int?,
)

private data class CityHit(val name: String, val region: String, val lat: Double, val lon: Double)

/** 她常去的地方，点一下就设好（坐标写死，不用搜）。 */
private val PresetCities = listOf(
    CityHit("台北", "台湾", 25.03, 121.56),
    CityHit("香港", "", 22.32, 114.17),
    CityHit("东京", "日本", 35.68, 139.69),
    CityHit("首尔", "韩国", 37.57, 126.98),
)

@Composable
fun WeatherPage() {
    val settings = LocalSettings.current
    val providerManager = koinInject<ProviderManager>()
    val client = koinInject<OkHttpClient>()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val spec = LocalCardStyle.current
    val himName = settings.getCurrentAssistant().name.ifBlank { "他" }

    var weather by remember { mutableStateOf(RoomsExtraStore.loadWeather(context)) }
    var now by remember { mutableStateOf<WeatherNow?>(null) }
    var days by remember { mutableStateOf<List<WeatherDay>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var cityQuery by remember { mutableStateOf("") }
    var cityHits by remember { mutableStateOf<List<CityHit>>(emptyList()) }
    var himBusy by remember { mutableStateOf(false) }

    fun persist(next: WeatherRoomSettings) {
        weather = next
        RoomsExtraStore.saveWeather(context, next)
    }

    fun refresh(target: WeatherRoomSettings = weather) {
        if (!target.hasPlace) return
        busy = true; error = null
        scope.launch {
            runCatching { fetchForecast(client, target.lat, target.lon) }
                .onSuccess { (current, forecast) ->
                    now = current; days = forecast
                    val summary = buildString {
                        append(target.cityName.ifBlank { "当前位置" })
                        append(" ${current.temp.roundToInt()}℃")
                        current.code?.let { weatherCodeText(it) }?.let { append("，$it") }
                        forecast.firstOrNull()?.let { today ->
                            if (today.min != null && today.max != null) {
                                append("，今天 ${today.min.roundToInt()}~${today.max.roundToInt()}℃")
                            }
                        }
                    }
                    persist(target.copy(
                        cachedSummary = summary,
                        cachedAt = System.currentTimeMillis(),
                    ))
                }
                .onFailure { error = "天气没拿到：${it.message ?: "网络不通"}。缓存还在桌面组件上。" }
            busy = false
        }
    }

    fun pickPlace(name: String, lat: Double, lon: Double, source: String) {
        val next = weather.copy(
            cityName = name, lat = lat, lon = lon, hasPlace = true, source = source,
        )
        persist(next)
        cityHits = emptyList()
        refresh(next)
    }

    fun locate() {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val loc = try {
            listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER,
            ).firstNotNullOfOrNull { lm?.getLastKnownLocation(it) }
        } catch (_: SecurityException) {
            null
        }
        if (loc != null) {
            pickPlace("当前位置", loc.latitude, loc.longitude, "定位")
        } else {
            error = "还没拿到位置。打开手机定位再试，或者手动搜城市。"
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) locate() else error = "没给位置权限，可以手动搜城市，一样能看。"
    }

    LaunchedEffect(Unit) { if (weather.hasPlace) refresh() }

    RoomScaffold("天气", "他陪你看今天穿什么", "Open-Meteo · 免密钥") {
        LazyColumn(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                RoomCard {
                    if (weather.hasPlace) {
                        Text(weather.cityName.ifBlank { "当前位置" },
                            fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                            fontFamily = spec.titleFont)
                        Text("来源：${weather.source.ifBlank { "手动" }} · 坐标只存本机",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        val current = now
                        if (current != null) {
                            Text(
                                "${current.temp.roundToInt()}℃" +
                                    (current.code?.let { weatherCodeText(it) }
                                        ?.let { " · $it" } ?: ""),
                                fontSize = 30.sp, fontWeight = FontWeight.SemiBold,
                                fontFamily = spec.titleFont,
                            )
                            Text(
                                buildString {
                                    current.feels?.let { append("体感 ${it.roundToInt()}℃") }
                                    current.humidity?.let { append(" · 湿度 $it%") }
                                    current.wind?.let { append(" · 风速 ${it.roundToInt()} km/h") }
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else if (weather.cachedSummary.isNotBlank()) {
                            Text(weather.cachedSummary, fontSize = 14.sp)
                            Text("这是上次的缓存，正在刷新…", fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (weather.himLine.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text("$himName 说：${weather.himLine}", fontSize = 13.sp,
                                lineHeight = 20.sp, color = spec.accent)
                        }
                        Row {
                            TextButton(
                                colors = materialTextButtonColors(), enabled = !busy,
                                onClick = { refresh() },
                            ) { Text(if (busy) "刷新中…" else "刷新", fontSize = 12.sp) }
                            TextButton(
                                colors = materialTextButtonColors(),
                                enabled = !himBusy && weather.cachedSummary.isNotBlank(),
                                onClick = {
                                    himBusy = true; error = null
                                    scope.launch {
                                        runCatching {
                                            generateAsHim(
                                                settings, providerManager,
                                                "她那边的天气是：${weather.cachedSummary}。" +
                                                    "按你的人设提醒她一句穿衣/出门：" +
                                                    "口语、亲近、简短（40字内）。只输出这句。",
                                            )
                                        }.onSuccess { line ->
                                            persist(weather.copy(himLine = line))
                                        }.onFailure {
                                            error = it.message ?: "他那句没生成出来"
                                        }
                                        himBusy = false
                                    }
                                },
                            ) {
                                Text(if (himBusy) "$himName 正在看…" else "让$himName 看看",
                                    fontSize = 12.sp)
                            }
                        }
                    } else {
                        Text("还没设地方。定位一下，或者搜个城市，就能看天气了。",
                            fontSize = 13.sp, lineHeight = 20.sp)
                    }
                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp,
                            lineHeight = 18.sp)
                    }
                }
            }

            if (days.isNotEmpty()) {
                item {
                    Text("接下来几天", fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        fontFamily = spec.titleFont)
                }
                items(days, key = { it.date }) { day ->
                    Row(
                        Modifier.fillMaxWidth()
                            .cardSurface(spec, RoundedCornerShape(spec.corner),
                                shadowScale = 0.55f)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(day.date.takeLast(5), fontSize = 13.sp,
                            modifier = Modifier.weight(1f))
                        Text(day.code?.let { weatherCodeText(it) } ?: "",
                            fontSize = 12.sp, color = spec.accent)
                        Text("  ", fontSize = 12.sp)
                        Text(
                            if (day.min != null && day.max != null)
                                "${day.min.roundToInt()}~${day.max.roundToInt()}℃" else "",
                            fontSize = 13.sp,
                        )
                        if (day.pop != null && day.pop >= 30) {
                            Text(" 降水 ${day.pop}%", fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                RoomCard {
                    Text("换个地方", fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        fontFamily = spec.titleFont)
                    Spacer(Modifier.height(6.dp))
                    Text("天气来自 Open-Meteo，免密钥，不用填 key。",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row {
                        TextButton(
                            colors = materialTextButtonColors(),
                            onClick = {
                                if (ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ) == PackageManager.PERMISSION_GRANTED
                                ) locate()
                                else locationLauncher.launch(
                                    Manifest.permission.ACCESS_COARSE_LOCATION)
                            },
                        ) { Text("用定位", fontSize = 12.sp) }
                        PresetCities.forEach { city ->
                            TextButton(
                                colors = materialTextButtonColors(),
                                onClick = { pickPlace(city.name, city.lat, city.lon, "常用城市") },
                            ) { Text(city.name, fontSize = 12.sp) }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            cityQuery, { cityQuery = it },
                            placeholder = { Text("搜城市名，如 郑州 / 大阪") },
                            modifier = Modifier.weight(1f), singleLine = true,
                            colors = materialOutlinedTextFieldColors(),
                        )
                        TextButton(
                            colors = materialTextButtonColors(),
                            enabled = cityQuery.isNotBlank() && !busy,
                            onClick = {
                                busy = true; error = null
                                scope.launch {
                                    val hits = runCatching {
                                        searchCities(client, cityQuery.trim())
                                    }.getOrElse {
                                        error = "城市没搜到：${it.message ?: "网络不通"}"
                                        emptyList()
                                    }
                                    cityHits = hits
                                    if (hits.isEmpty() && error == null) {
                                        error = "没搜到这个城市，换个名字试试，" +
                                            "或从下面常用城市里选。"
                                    }
                                    busy = false
                                }
                            },
                        ) { Text("搜") }
                    }
                    cityHits.forEach { hit ->
                        Text(
                            hit.name + if (hit.region.isNotBlank()) " · ${hit.region}" else "",
                            fontSize = 13.sp,
                            modifier = Modifier.fillMaxWidth()
                                .clickable { pickPlace(hit.name, hit.lat, hit.lon, "手动城市") }
                                .padding(vertical = 7.dp),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("国内常用", fontSize = 11.sp, color = spec.accent)
                    // 内置城市表（主动消息天气同一份），点选直接设
                    WEATHER_CITIES.chunked(6).forEach { rowCities ->
                        Row {
                            rowCities.forEach { city ->
                                TextButton(
                                    colors = materialTextButtonColors(),
                                    onClick = {
                                        pickPlace(city.name, city.lat, city.lon, "手动城市")
                                    },
                                ) { Text(city.name, fontSize = 11.sp) }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

/**
 * 桌面天气组件骨架：只读落库缓存（不在桌面发请求），点开进天气房间刷新。
 * 在桌面编辑模式的组件列表里添加「天气」。
 */
@Composable
fun WeatherWidgetCard(spec: CardStyleSpec, onClick: () -> Unit) {
    val context = LocalContext.current
    val weather = remember { RoomsExtraStore.loadWeather(context) }
    Column(
        Modifier.fillMaxWidth()
            .cardSurface(spec, RoundedCornerShape(spec.corner))
            .clickable { onClick() }
            .padding(14.dp),
    ) {
        Text("天气", fontSize = 13.sp, fontFamily = spec.titleFont,
            color = MaterialTheme.colorScheme.onSurface)
        Text(
            when {
                weather.cachedSummary.isNotBlank() -> weather.cachedSummary
                weather.hasPlace -> "${weather.cityName}，点开刷新天气"
                else -> "还没设地方，点开设一下就能看"
            },
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (weather.himLine.isNotBlank()) {
            Text(weather.himLine, fontSize = 11.sp, color = spec.accent)
        }
    }
}

private suspend fun fetchForecast(
    client: OkHttpClient, lat: Double, lon: Double,
): Pair<WeatherNow, List<WeatherDay>> = withContext(Dispatchers.IO) {
    val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
        "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m" +
        "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
        "&timezone=auto&forecast_days=7"
    client.newCall(Request.Builder().url(url).build()).execute().use { response ->
        check(response.isSuccessful) { "天气接口回了 ${response.code}" }
        val root = JsonInstant.parseToJsonElement(
            response.body?.string() ?: error("天气接口没回内容"),
        ).jsonObject
        val current = root["current"]?.jsonObject ?: error("天气数据不全")
        val now = WeatherNow(
            temp = current["temperature_2m"]?.jsonPrimitive?.doubleOrNull
                ?: error("天气数据不全"),
            feels = current["apparent_temperature"]?.jsonPrimitive?.doubleOrNull,
            humidity = current["relative_humidity_2m"]?.jsonPrimitive?.intOrNull,
            wind = current["wind_speed_10m"]?.jsonPrimitive?.doubleOrNull,
            code = current["weather_code"]?.jsonPrimitive?.intOrNull,
        )
        val daily = root["daily"]?.jsonObject
        val dates = daily?.get("time")?.jsonArray
            ?.map { it.jsonPrimitive.content } ?: emptyList()
        val codes = daily?.get("weather_code")?.jsonArray
        val maxs = daily?.get("temperature_2m_max")?.jsonArray
        val mins = daily?.get("temperature_2m_min")?.jsonArray
        val pops = daily?.get("precipitation_probability_max")?.jsonArray
        val days = dates.mapIndexed { index, date ->
            WeatherDay(
                date = date,
                code = codes?.getOrNull(index)?.jsonPrimitive?.intOrNull,
                max = maxs?.getOrNull(index)?.jsonPrimitive?.doubleOrNull,
                min = mins?.getOrNull(index)?.jsonPrimitive?.doubleOrNull,
                pop = pops?.getOrNull(index)?.jsonPrimitive?.intOrNull,
            )
        }
        now to days
    }
}

private suspend fun searchCities(
    client: OkHttpClient, query: String,
): List<CityHit> = withContext(Dispatchers.IO) {
    val encoded = URLEncoder.encode(query, "UTF-8")
    val url = "https://geocoding-api.open-meteo.com/v1/search" +
        "?name=$encoded&count=5&language=zh&format=json"
    client.newCall(Request.Builder().url(url).build()).execute().use { response ->
        check(response.isSuccessful) { "搜城市接口回了 ${response.code}" }
        val root = JsonInstant.parseToJsonElement(
            response.body?.string() ?: return@use emptyList(),
        ).jsonObject
        root["results"]?.jsonArray?.mapNotNull { element ->
            val obj = element.jsonObject
            val name = obj["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val lat = obj["latitude"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val lon = obj["longitude"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val region = listOfNotNull(
                obj["admin1"]?.jsonPrimitive?.content,
                obj["country"]?.jsonPrimitive?.content,
            ).joinToString(" ")
            CityHit(name, region, lat, lon)
        } ?: emptyList()
    }
}
