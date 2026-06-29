package br.com.leorvergani.escalasoc.data.weather

import java.time.LocalDate

data class WeatherForecast(
    val date: LocalDate,
    val minTemperatureC: Int?,
    val maxTemperatureC: Int?,
    val precipitationProbability: Int?,
    val weatherCode: Int? = null,
    val source: Source = Source.NETWORK
) {
    enum class Source { NETWORK, CACHE }

    val icon: String
        get() = when (weatherCode) {
            0 -> "☀"
            1, 2, 3 -> "⛅"
            in 45..48 -> "≋"
            in 51..67, in 80..82 -> "☂"
            in 71..77, in 85..86 -> "❄"
            in 95..99 -> "⚡"
            else -> if ((precipitationProbability ?: 0) >= 50) "☂" else "⛅"
        }

    val summary: String
        get() {
            val min = minTemperatureC?.let { "${it}°" } ?: "--"
            val max = maxTemperatureC?.let { "${it}°" } ?: "--"
            val rain = precipitationProbability?.let { " • chance de chuva ${it}%" }.orEmpty()
            return "Tempo: $min / $max$rain"
        }
}
