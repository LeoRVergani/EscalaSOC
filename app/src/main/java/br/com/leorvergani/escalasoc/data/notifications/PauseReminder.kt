package br.com.leorvergani.escalasoc.data.notifications

data class PauseReminder(
    val id: Int = 1,
    val enabled: Boolean = true,
    val label: String = "Pausa 1",
    val offsetMinutesAfterShiftStart: Int = 60,
    val durationMinutes: Int = 15
)
