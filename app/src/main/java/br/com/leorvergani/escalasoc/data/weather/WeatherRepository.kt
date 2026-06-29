package br.com.leorvergani.escalasoc.data.weather

import android.content.Context
import java.time.LocalDate

class WeatherRepository(context: Context) {
    private val cache = WeatherCache(context)
    private val client = OpenMeteoClient()

    private val defaultLatitude = -25.4284
    private val defaultLongitude = -49.2733

    fun forecastFor(date: LocalDate): WeatherForecastResult {
        val cached = cache.load(date)
        val start = date.minusDays(1)
        val end = date.plusDays(7)
        val fetched = runCatching {
            client.fetchDailyForecast(defaultLatitude, defaultLongitude, start, end)
        }.getOrNull().orEmpty()
        if (fetched.isNotEmpty()) {
            cache.saveAll(fetched)
            fetched.firstOrNull { it.date == date }?.let { return WeatherForecastResult.Available(it) }
        }
        return cached?.let { WeatherForecastResult.Available(it) }
            ?: WeatherForecastResult.Unavailable
    }
}

sealed interface WeatherForecastResult {
    data class Available(val forecast: WeatherForecast) : WeatherForecastResult
    data object Unavailable : WeatherForecastResult
}
