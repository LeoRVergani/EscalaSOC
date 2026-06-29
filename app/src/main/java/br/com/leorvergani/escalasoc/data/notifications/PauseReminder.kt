package br.com.leorvergani.escalasoc.data.notifications

data class PauseReminder(
    val id: Int = 1,
    val startTime: String = "15:00",
    val durationMinutes: Int = 15,
    val enabled: Boolean = true
)
