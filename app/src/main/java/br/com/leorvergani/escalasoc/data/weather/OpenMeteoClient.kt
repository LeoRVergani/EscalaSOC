package br.com.leorvergani.escalasoc.data.weather

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import kotlin.math.roundToInt

class OpenMeteoClient {
    fun fetchDailyForecast(
        latitude: Double,
        longitude: Double,
        startDate: LocalDate,
        endDate: LocalDate
    ): List<WeatherForecast> {
        val endpoint = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$latitude" +
            "&longitude=$longitude" +
            "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max,weather_code" +
            "&timezone=America%2FSao_Paulo" +
            "&start_date=$startDate" +
            "&end_date=$endDate"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
            requestMethod = "GET"
        }
        return try {
            if (connection.responseCode !in 200..299) return emptyList()
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parse(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun parse(body: String): List<WeatherForecast> {
        val daily = JSONObject(body).optJSONObject("daily") ?: return emptyList()
        val dates = daily.optJSONArray("time") ?: return emptyList()
        val max = daily.optJSONArray("temperature_2m_max")
        val min = daily.optJSONArray("temperature_2m_min")
        val rain = daily.optJSONArray("precipitation_probability_max")
        val code = daily.optJSONArray("weather_code")
        return List(dates.length()) { index ->
            WeatherForecast(
                date = LocalDate.parse(dates.getString(index)),
                minTemperatureC = min?.optDouble(index)?.takeUnless { it.isNaN() }?.roundToInt(),
                maxTemperatureC = max?.optDouble(index)?.takeUnless { it.isNaN() }?.roundToInt(),
                precipitationProbability = rain?.optNullableIntAt(index),
                weatherCode = code?.optNullableIntAt(index)
            )
        }
    }
}
