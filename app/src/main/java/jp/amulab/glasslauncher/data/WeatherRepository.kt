package jp.amulab.glasslauncher.data

import android.content.Context
import jp.amulab.glasslauncher.model.WeatherData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class WeatherRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .callTimeout(12, TimeUnit.SECONDS)
        .build()

    fun cached(): WeatherData? {
        val raw = prefs.getString(KEY_CACHE, null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            WeatherData(
                currentC = json.getDouble("current"),
                maxC = json.getDouble("max"),
                minC = json.getDouble("min"),
                fetchedAt = json.getLong("at")
            )
        }.getOrNull()
    }

    suspend fun refresh(): WeatherData? = withContext(Dispatchers.IO) {
        runCatching {
            val url = WEATHER_URL.toHttpUrl().newBuilder()
                .addQueryParameter("latitude", LATITUDE.toString())
                .addQueryParameter("longitude", LONGITUDE.toString())
                .addQueryParameter("current", "temperature_2m")
                .addQueryParameter("daily", "temperature_2m_max,temperature_2m_min")
                .addQueryParameter("timezone", "Asia/Tokyo")
                .addQueryParameter("forecast_days", "1")
                .build()
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "GlassLauncher/0.1")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string() ?: return@withContext null
                val root = JSONObject(body)
                val current = root.getJSONObject("current").getDouble("temperature_2m")
                val daily = root.getJSONObject("daily")
                val max = daily.getJSONArray("temperature_2m_max").getDouble(0)
                val min = daily.getJSONArray("temperature_2m_min").getDouble(0)
                val data = WeatherData(current, max, min)
                prefs.edit().putString(
                    KEY_CACHE,
                    JSONObject()
                        .put("current", data.currentC)
                        .put("max", data.maxC)
                        .put("min", data.minC)
                        .put("at", data.fetchedAt)
                        .toString()
                ).apply()
                data
            }
        }.getOrNull()
    }

    companion object {
        private const val PREFS = "glass_launcher_weather"
        private const val KEY_CACHE = "last_success"
        private const val WEATHER_URL = "https://api.open-meteo.com/v1/forecast"
        private const val LATITUDE = 35.681236
        private const val LONGITUDE = 139.767125
    }
}
