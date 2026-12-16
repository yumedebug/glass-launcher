package jp.amulab.glasslauncher.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class WeatherState(
    val temp: Int,
    val maxTemp: Int,
    val minTemp: Int,
    val weatherCode: Int,
    val placeLabel: String,
) {
    /** WMO天気コードを短い日本語に。 */
    val conditionLabel: String
        get() = when (weatherCode) {
            0 -> "快晴"
            1, 2 -> "晴れ"
            3 -> "くもり"
            45, 48 -> "霧"
            51, 53, 55, 56, 57 -> "霧雨"
            61, 63, 65, 66, 67, 80, 81, 82 -> "雨"
            71, 73, 75, 77, 85, 86 -> "雪"
            95, 96, 99 -> "雷雨"
            else -> "—"
        }
}

/**
 * Open-Meteo (APIキー不要) から天気を取る。
 * 位置情報の許可があれば現在地、無ければ埼玉県の座標を使う。
 */
object WeatherRepository {

    // 埼玉県 (さいたま市付近)
    private const val DEFAULT_LAT = 35.86
    private const val DEFAULT_LON = 139.65
    private const val DEFAULT_LABEL = "埼玉県"

    suspend fun fetch(context: Context): WeatherState? = withContext(Dispatchers.IO) {
        val (lat, lon, label) = locationOrDefault(context)
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,weather_code" +
            "&daily=temperature_2m_max,temperature_2m_min" +
            "&timezone=Asia%2FTokyo&forecast_days=1"
        try {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 8000
            connection.readTimeout = 8000
            val text = connection.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(text)
            val current = root.getJSONObject("current")
            val daily = root.getJSONObject("daily")
            WeatherState(
                temp = current.getDouble("temperature_2m").toInt(),
                maxTemp = daily.getJSONArray("temperature_2m_max").getDouble(0).toInt(),
                minTemp = daily.getJSONArray("temperature_2m_min").getDouble(0).toInt(),
                weatherCode = current.optInt("weather_code", -1),
                placeLabel = label,
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun locationOrDefault(context: Context): Triple<Double, Double, String> {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return Triple(DEFAULT_LAT, DEFAULT_LON, DEFAULT_LABEL)
        return try {
            val manager = context.getSystemService(LocationManager::class.java)
            val providers = listOf(
                LocationManager.NETWORK_PROVIDER,
                LocationManager.GPS_PROVIDER,
                LocationManager.PASSIVE_PROVIDER,
            )
            for (provider in providers) {
                @Suppress("MissingPermission")
                val location = manager?.getLastKnownLocation(provider)
                if (location != null) {
                    return Triple(location.latitude, location.longitude, "現在地")
                }
            }
            Triple(DEFAULT_LAT, DEFAULT_LON, DEFAULT_LABEL)
        } catch (e: Exception) {
            Triple(DEFAULT_LAT, DEFAULT_LON, DEFAULT_LABEL)
        }
    }
}
