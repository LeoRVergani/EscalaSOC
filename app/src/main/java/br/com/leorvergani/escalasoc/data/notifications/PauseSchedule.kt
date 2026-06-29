package br.com.leorvergani.escalasoc.data.notifications

import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import java.time.LocalDateTime
import java.time.LocalTime

data class ScheduledPause(
    val reminder: PauseReminder,
    val start: LocalDateTime,
    val end: LocalDateTime
)

fun PauseReminder.scheduleFor(day: ShiftDay): ScheduledPause? {
    if (!enabled || !day.type.isWorkShift || day.startTime == null) return null
    val startTime = runCatching { LocalTime.parse(day.startTime) }.getOrNull() ?: return null
    val start = LocalDateTime.of(day.date, startTime).plusMinutes(offsetMinutesAfterShiftStart.toLong())
    return ScheduledPause(
        reminder = this,
        start = start,
        end = start.plusMinutes(durationMinutes.toLong())
    )
}

fun PauseReminder.offsetLabel(): String {
    val hours = offsetMinutesAfterShiftStart / 60
    val minutes = offsetMinutesAfterShiftStart % 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h${minutes.toString().padStart(2, '0')} após o início do turno"
        hours > 0 -> "${hours}h após o início do turno"
        else -> "${minutes} min após o início do turno"
    }
}
