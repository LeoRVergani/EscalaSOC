package br.com.leorvergani.escalasoc.data.weather

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

class WeatherCache(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("weather_cache", Context.MODE_PRIVATE)

    fun load(date: LocalDate): WeatherForecast? {
        val raw = prefs.getString(date.toString(), null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            WeatherForecast(
                date = LocalDate.parse(json.getString("date")),
                minTemperatureC = json.optNullableInt("min"),
                maxTemperatureC = json.optNullableInt("max"),
                precipitationProbability = json.optNullableInt("rain"),
                weatherCode = json.optNullableInt("code"),
                source = WeatherForecast.Source.CACHE
            )
        }.getOrNull()
    }

    fun saveAll(forecasts: List<WeatherForecast>) {
        prefs.edit().apply {
            forecasts.forEach { forecast ->
                putString(
                    forecast.date.toString(),
                    JSONObject()
                        .put("date", forecast.date.toString())
                        .put("min", forecast.minTemperatureC)
                        .put("max", forecast.maxTemperatureC)
                        .put("rain", forecast.precipitationProbability)
                        .put("code", forecast.weatherCode)
                        .toString()
                )
            }
        }.apply()
    }
}

internal fun JSONObject.optNullableInt(name: String): Int? {
    return if (has(name) && !isNull(name)) optInt(name) else null
}

internal fun JSONArray.optNullableIntAt(index: Int): Int? {
    return if (index in 0 until length() && !isNull(index)) optInt(index) else null
}
