package com.preetjani.iphonesystem.feature

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.preetjani.iphonesystem.Screen
import com.preetjani.iphonesystem.util.hasPermission
import com.preetjani.iphonesystem.util.rememberPermissionsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

private data class HourForecast(val time: LocalDateTime, val temp: Double, val code: Int)
private data class DayForecast(val date: LocalDate, val code: Int, val max: Double, val min: Double)

private data class WeatherData(
    val city: String,
    val temp: Double,
    val feelsLike: Double,
    val humidity: Int,
    val windKmh: Double,
    val code: Int,
    val todayMax: Double,
    val todayMin: Double,
    val hourly: List<HourForecast>,
    val daily: List<DayForecast>,
)

private sealed class WeatherState {
    data object Loading : WeatherState()
    data class Error(val message: String) : WeatherState()
    data class Ready(val data: WeatherData) : WeatherState()
}

@Composable
fun WeatherScreen(onNavigate: (Screen) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val (locationGranted, requestLocation) = rememberPermissionsState(
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    )
    // Sirf coarse permission mile tab bhi mausam chal sakta hai.
    val anyLocation = locationGranted ||
        hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ||
        hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)

    var state by remember { mutableStateOf<WeatherState>(WeatherState.Loading) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(anyLocation, refreshKey) {
        if (!anyLocation) return@LaunchedEffect
        state = WeatherState.Loading
        state = withContext(Dispatchers.IO) {
            runCatching { fetchWeather(context) }
                .fold(
                    onSuccess = { WeatherState.Ready(it) },
                    onFailure = { e ->
                        WeatherState.Error(
                            e.message ?: "Mausam load nahi hua. Internet check karke dobara try karo."
                        )
                    },
                )
        }
    }

    val gradient = Brush.verticalGradient(
        listOf(Color(0xFF2E5FA3), Color(0xFF4A90C4), Color(0xFF7FB2D9))
    )

    Column(
        modifier = Modifier.fillMaxSize().background(gradient)
    ) {
        // Header safed text ke saath — IOSHeader ka title rang theme se aata hai,
        // isliye yahan apna header rakha hai taaki gradient par saaf dikhe.
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Text("‹", color = Color.White, fontSize = 34.sp)
            }
            Text(
                "Weather",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (anyLocation) {
                IconButton(onClick = { refreshKey++ }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = Color.White)
                }
            }
        }

        when {
            !anyLocation -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(56.dp),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Location permission chahiye",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Tumhare sheher ka asli mausam dikhane ke liye location chahiye. " +
                            "Location sirf mausam laane ke liye use hoti hai, kahin save nahi hoti.",
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = requestLocation,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF2E5FA3),
                        ),
                        shape = RoundedCornerShape(24.dp),
                    ) { Text("Location allow karo", fontSize = 17.sp) }
                }
            }
            state is WeatherState.Loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(color = Color.White)
                    Spacer(Modifier.height(16.dp))
                    Text("Mausam load ho raha hai...", color = Color.White)
                }
            }
            state is WeatherState.Error -> {
                val message = (state as WeatherState.Error).message
                Column(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        "Mausam nahi aaya",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        message,
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { refreshKey++ },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF2E5FA3),
                        ),
                        shape = RoundedCornerShape(24.dp),
                    ) { Text("Dobara try karo", fontSize = 17.sp) }
                }
            }
            state is WeatherState.Ready -> {
                WeatherContent((state as WeatherState.Ready).data)
            }
        }
    }
}

@Composable
private fun WeatherContent(data: WeatherData) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(12.dp))
        Text(data.city, color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Medium)
        Text(
            "${data.temp.roundToInt()}°",
            color = Color.White,
            fontSize = 96.sp,
            fontWeight = FontWeight.Thin,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                weatherIcon(data.code),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(weatherText(data.code), color = Color.White, fontSize = 18.sp)
        }
        Text(
            "H:${data.todayMax.roundToInt()}°  L:${data.todayMin.roundToInt()}°",
            color = Color.White,
            fontSize = 17.sp,
        )
        Spacer(Modifier.height(24.dp))

        // Hourly
        GlassCard {
            Text(
                "AGLE 24 GHANTE",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                data.hourly.forEachIndexed { index, hour ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(56.dp),
                    ) {
                        Text(
                            if (index == 0) "Now"
                            else hour.time.format(DateTimeFormatter.ofPattern("h a", Locale.US)),
                            color = Color.White,
                            fontSize = 14.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Icon(
                            weatherIcon(hour.code),
                            contentDescription = weatherText(hour.code),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${hour.temp.roundToInt()}°",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        // 7-day
        GlassCard {
            Text(
                "7 DIN KA MAUSAM",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            val weekMin = data.daily.minOfOrNull { it.min } ?: 0.0
            val weekMax = data.daily.maxOfOrNull { it.max } ?: 1.0
            val span = (weekMax - weekMin).coerceAtLeast(1.0)
            data.daily.forEachIndexed { index, day ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (index == 0) "Today"
                        else day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US),
                        color = Color.White,
                        fontSize = 16.sp,
                        modifier = Modifier.width(58.dp),
                    )
                    Icon(
                        weatherIcon(day.code),
                        contentDescription = weatherText(day.code),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "${day.min.roundToInt()}°",
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 15.sp,
                        modifier = Modifier.width(36.dp),
                        textAlign = TextAlign.End,
                    )
                    Spacer(Modifier.width(8.dp))
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.25f))
                    ) {
                        val startFrac = ((day.min - weekMin) / span).toFloat().coerceIn(0f, 1f)
                        val endFrac = ((day.max - weekMin) / span).toFloat().coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .offset(x = maxWidth * startFrac)
                                .width((maxWidth * (endFrac - startFrac)).coerceAtLeast(6.dp))
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF5AC8FA), Color(0xFFFFCC00), Color(0xFFFF9500))
                                    )
                                )
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${day.max.roundToInt()}°",
                        color = Color.White,
                        fontSize = 15.sp,
                        modifier = Modifier.width(36.dp),
                    )
                }
                if (index < data.daily.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.5.dp)
                            .background(Color.White.copy(alpha = 0.25f))
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        // Details grid
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            DetailCard(
                icon = Icons.Filled.Thermostat,
                label = "FEELS LIKE",
                value = "${data.feelsLike.roundToInt()}°",
                modifier = Modifier.weight(1f),
            )
            DetailCard(
                icon = Icons.Filled.Opacity,
                label = "HUMIDITY",
                value = "${data.humidity}%",
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            DetailCard(
                icon = Icons.Filled.Air,
                label = "WIND",
                value = "${data.windKmh.roundToInt()} km/h",
                modifier = Modifier.weight(1f),
            )
            DetailCard(
                icon = weatherIcon(data.code),
                label = "CONDITION",
                value = weatherText(data.code),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "Mausam Open-Meteo se aata hai (free, bina key). Refresh ke liye upar wala button dabao.",
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun GlassCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.18f))
            .padding(16.dp)
    ) { content() }
}

@Composable
private fun DetailCard(icon: ImageVector, label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.18f))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        Text(value, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Medium)
    }
}

private fun weatherText(code: Int): String = when (code) {
    0 -> "Saaf aasmaan"
    1 -> "Zyada tar saaf"
    2 -> "Thode baadal"
    3 -> "Baadal chhaye hain"
    45, 48 -> "Dhundh (fog)"
    51, 53, 55 -> "Halki boonda-baandi"
    56, 57 -> "Thandi boonda-baandi"
    61 -> "Halki baarish"
    63 -> "Baarish"
    65 -> "Tez baarish"
    66, 67 -> "Thandi baarish"
    71 -> "Halki barf"
    73 -> "Barf"
    75 -> "Tez barf"
    77 -> "Barf ke daane"
    80 -> "Halki baarish ki bauchhaar"
    81 -> "Baarish ki bauchhaar"
    82 -> "Tez bauchhaar"
    85, 86 -> "Barf ki bauchhaar"
    95 -> "Garaj ke saath baarish"
    96, 99 -> "Olon ke saath garaj-baarish"
    else -> "Mausam code $code"
}

private fun weatherIcon(code: Int): ImageVector = when (code) {
    0, 1 -> Icons.Filled.WbSunny
    2, 3, 45, 48 -> Icons.Filled.Cloud
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> Icons.Filled.Umbrella
    71, 73, 75, 77, 85, 86 -> Icons.Filled.AcUnit
    95, 96, 99 -> Icons.Filled.Thunderstorm
    else -> Icons.Filled.WaterDrop
}

// ---------------- Location + fetch (IO thread) ----------------

@SuppressLint("MissingPermission")
private suspend fun fetchWeather(context: Context): WeatherData {
    val location = currentLocation(context)
        ?: throw IllegalStateException(
            "Location nahi mili. Phone ki location (GPS) on karke dobara try karo."
        )
    val url = "https://api.open-meteo.com/v1/forecast" +
        "?latitude=${location.latitude}&longitude=${location.longitude}" +
        "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m" +
        "&hourly=temperature_2m,weather_code" +
        "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
        "&timezone=auto&forecast_days=7"
    val body = httpGet(url)
    val json = JSONObject(body)
    val current = json.getJSONObject("current")

    val hourlyJson = json.getJSONObject("hourly")
    val hourTimes = hourlyJson.getJSONArray("time")
    val hourTemps = hourlyJson.getJSONArray("temperature_2m")
    val hourCodes = hourlyJson.getJSONArray("weather_code")
    val nowHour = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0)
    val hourly = mutableListOf<HourForecast>()
    for (i in 0 until hourTimes.length()) {
        val t = runCatching { LocalDateTime.parse(hourTimes.getString(i)) }.getOrNull() ?: continue
        if (t.isBefore(nowHour)) continue
        hourly.add(HourForecast(t, hourTemps.optDouble(i, 0.0), hourCodes.optInt(i, 0)))
        if (hourly.size >= 24) break
    }

    val dailyJson = json.getJSONObject("daily")
    val dayTimes = dailyJson.getJSONArray("time")
    val dayCodes = dailyJson.getJSONArray("weather_code")
    val dayMax = dailyJson.getJSONArray("temperature_2m_max")
    val dayMin = dailyJson.getJSONArray("temperature_2m_min")
    val daily = mutableListOf<DayForecast>()
    for (i in 0 until dayTimes.length()) {
        val d = runCatching { LocalDate.parse(dayTimes.getString(i)) }.getOrNull() ?: continue
        daily.add(
            DayForecast(d, dayCodes.optInt(i, 0), dayMax.optDouble(i, 0.0), dayMin.optDouble(i, 0.0))
        )
    }
    if (daily.isEmpty() || hourly.isEmpty()) {
        throw IllegalStateException("Mausam ka data adhoora aaya. Dobara try karo.")
    }

    val city = cityName(context, location)
    return WeatherData(
        city = city,
        temp = current.optDouble("temperature_2m", 0.0),
        feelsLike = current.optDouble("apparent_temperature", 0.0),
        humidity = current.optInt("relative_humidity_2m", 0),
        windKmh = current.optDouble("wind_speed_10m", 0.0),
        code = current.optInt("weather_code", 0),
        todayMax = daily.first().max,
        todayMin = daily.first().min,
        hourly = hourly,
        daily = daily,
    )
}

private fun httpGet(urlString: String): String {
    val connection = URL(urlString).openConnection() as HttpURLConnection
    connection.connectTimeout = 12000
    connection.readTimeout = 12000
    connection.requestMethod = "GET"
    try {
        val code = connection.responseCode
        if (code !in 200..299) {
            throw IllegalStateException("Mausam server ne jawab nahi diya (code $code). Dobara try karo.")
        }
        return connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
        connection.disconnect()
    }
}

@SuppressLint("MissingPermission")
private suspend fun currentLocation(context: Context): Location? {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        ?: return null
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }

    // Pehle taaza location maango (8 second tak), phir last known par giro.
    for (provider in providers) {
        val fresh = withTimeoutOrNull(8000) {
            suspendCancellableCoroutine<Location?> { cont ->
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        runCatching { manager.removeUpdates(this) }
                        if (cont.isActive) cont.resume(location)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {
                        runCatching { manager.removeUpdates(this) }
                        if (cont.isActive) cont.resume(null)
                    }
                }
                cont.invokeOnCancellation { runCatching { manager.removeUpdates(listener) } }
                runCatching {
                    manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
        if (fresh != null) return fresh
    }
    var best: Location? = null
    for (provider in providers + LocationManager.PASSIVE_PROVIDER) {
        val last = runCatching { manager.getLastKnownLocation(provider) }.getOrNull() ?: continue
        if (best == null || last.time > best.time) best = last
    }
    return best
}

private fun cityName(context: Context, location: Location): String {
    val name = runCatching {
        @Suppress("DEPRECATION")
        val addresses = Geocoder(context, Locale.getDefault())
            .getFromLocation(location.latitude, location.longitude, 1)
        val address = addresses?.firstOrNull()
        address?.locality ?: address?.subAdminArea ?: address?.adminArea
    }.getOrNull()
    return name?.takeIf { it.isNotBlank() } ?: "Meri Location"
}
