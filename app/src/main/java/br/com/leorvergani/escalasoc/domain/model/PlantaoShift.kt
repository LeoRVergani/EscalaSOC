package br.com.leorvergani.escalasoc.domain.model

import java.time.LocalDate
import java.time.LocalDateTime

data class PlantaoShift(
    val id: String,
    val plantonista: String,
    val startDateTime: LocalDateTime,
    val endDateTime: LocalDateTime,
    val durationHours: Double,
    val source: String? = null
)

data class PlantaoData(
    val shifts: List<PlantaoShift>,
    val startDateTime: LocalDateTime,
    val endDateTime: LocalDateTime,
    val importDateTime: LocalDateTime,
    val source: String,
    val warnings: List<String> = emptyList()
)

fun overlapsDay(shift: PlantaoShift, date: LocalDate): Boolean {
    val startOfDay = date.atStartOfDay()
    val endOfDay = date.plusDays(1).atStartOfDay()
    return shift.startDateTime < endOfDay && shift.endDateTime > startOfDay
}

fun getActiveShifts(data: PlantaoData?, now: LocalDateTime = LocalDateTime.now()): List<PlantaoShift> {
    if (data == null) return emptyList()
    return data.shifts.filter { it.startDateTime <= now && it.endDateTime > now }
}

fun getNextShift(data: PlantaoData?, now: LocalDateTime = LocalDateTime.now()): PlantaoShift? {
    if (data == null) return null
    return data.shifts.firstOrNull { it.startDateTime > now }
}
