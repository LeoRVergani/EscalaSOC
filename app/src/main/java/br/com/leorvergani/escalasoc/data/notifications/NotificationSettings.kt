package br.com.leorvergani.escalasoc.data.notifications

data class NotificationSettings(
    val notifyTomorrowShift: Boolean = true,
    val notifyTomorrowRest: Boolean = true,
    val notifyShiftStart: Boolean = true,
    val notifyShiftEnd: Boolean = true,
    val notifyPauses: Boolean = false,
    val minutesBeforeShift: Int = 30,
    val pauseReminder: PauseReminder = PauseReminder()
) {
    val enabled: Boolean
        get() = notifyTomorrowShift || notifyTomorrowRest || notifyShiftStart || notifyShiftEnd || notifyPauses
}
