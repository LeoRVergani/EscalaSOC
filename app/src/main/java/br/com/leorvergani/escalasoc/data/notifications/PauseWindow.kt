package br.com.leorvergani.escalasoc.data.notifications

import br.com.leorvergani.escalasoc.domain.model.ShiftType
import java.time.Duration
import java.time.LocalTime

/**
 * Janela permitida para a pausa de 15 minutos de cada turno de 6 horas:
 * só pode começar depois de 2h de turno e precisa terminar antes da última hora de trabalho.
 */
data class PauseWindow(
    val shiftName: String,
    val start: LocalTime,
    val end: LocalTime
)

private const val PauseWindowStartOffsetMinutes = 120L
private const val PauseWindowEndOffsetMinutes = 285L
const val PauseDurationMinutes = 15

private val ShiftStartTimes: Map<ShiftType, LocalTime> = mapOf(
    ShiftType.MADRUGADA to LocalTime.of(1, 0),
    ShiftType.MANHA to LocalTime.of(7, 0),
    ShiftType.TARDE to LocalTime.of(13, 0),
    ShiftType.NOITE to LocalTime.of(19, 0)
)

fun getPauseWindow(shiftType: ShiftType): PauseWindow? {
    val start = ShiftStartTimes[shiftType] ?: return null
    return PauseWindow(
        shiftName = shiftType.label,
        start = start.plusMinutes(PauseWindowStartOffsetMinutes),
        end = start.plusMinutes(PauseWindowEndOffsetMinutes)
    )
}

fun isPauseTimeAllowed(shiftType: ShiftType, pauseTime: LocalTime): Boolean {
    val window = getPauseWindow(shiftType) ?: return false
    return !pauseTime.isBefore(window.start) && !pauseTime.isAfter(window.end)
}

fun getShiftNotificationTime(shiftStart: LocalTime, minutesBefore: Int): LocalTime {
    return shiftStart.minusMinutes(minutesBefore.toLong())
}

fun suggestedPauseTimes(shiftType: ShiftType): List<LocalTime> {
    val window = getPauseWindow(shiftType) ?: return emptyList()
    return (0..5).map { window.start.plusMinutes(it * 30L) }
}

fun pauseTimeToOffsetMinutes(shiftType: ShiftType, pauseTime: LocalTime): Int? {
    val start = ShiftStartTimes[shiftType] ?: return null
    return Duration.between(start, pauseTime).toMinutes().toInt()
}

fun offsetMinutesToPauseTime(shiftType: ShiftType, offsetMinutes: Int): LocalTime? {
    val start = ShiftStartTimes[shiftType] ?: return null
    return start.plusMinutes(offsetMinutes.toLong())
}

val PauseWindowShiftTypes = listOf(ShiftType.MADRUGADA, ShiftType.MANHA, ShiftType.TARDE, ShiftType.NOITE)
