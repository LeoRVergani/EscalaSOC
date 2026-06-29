package br.com.leorvergani.escalasoc.data.notifications

import android.content.Context

class NotificationPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("notification_settings", Context.MODE_PRIVATE)

    fun load(): NotificationSettings {
        return NotificationSettings(
            notifyTomorrowShift = prefs.getBoolean(KEY_TOMORROW_SHIFT, true),
            notifyTomorrowRest = prefs.getBoolean(KEY_TOMORROW_REST, true),
            notifyShiftStart = prefs.getBoolean(KEY_SHIFT_START, true),
            notifyShiftEnd = prefs.getBoolean(KEY_SHIFT_END, true),
            notifyPauses = prefs.getBoolean(KEY_PAUSES, false),
            minutesBeforeShift = prefs.getInt(KEY_MINUTES_BEFORE, 30).coerceIn(0, 180),
            pauseReminder = PauseReminder(
                startTime = prefs.getString(KEY_PAUSE_START, "15:00") ?: "15:00",
                durationMinutes = prefs.getInt(KEY_PAUSE_DURATION, 15),
                enabled = prefs.getBoolean(KEY_PAUSE_ENABLED, true)
            )
        )
    }

    fun save(settings: NotificationSettings) {
        prefs.edit()
            .putBoolean(KEY_TOMORROW_SHIFT, settings.notifyTomorrowShift)
            .putBoolean(KEY_TOMORROW_REST, settings.notifyTomorrowRest)
            .putBoolean(KEY_SHIFT_START, settings.notifyShiftStart)
            .putBoolean(KEY_SHIFT_END, settings.notifyShiftEnd)
            .putBoolean(KEY_PAUSES, settings.notifyPauses)
            .putInt(KEY_MINUTES_BEFORE, settings.minutesBeforeShift.coerceIn(0, 180))
            .putString(KEY_PAUSE_START, settings.pauseReminder.startTime)
            .putInt(KEY_PAUSE_DURATION, settings.pauseReminder.durationMinutes)
            .putBoolean(KEY_PAUSE_ENABLED, settings.pauseReminder.enabled)
            .apply()
    }

    companion object {
        private const val KEY_TOMORROW_SHIFT = "tomorrow_shift"
        private const val KEY_TOMORROW_REST = "tomorrow_rest"
        private const val KEY_SHIFT_START = "shift_start"
        private const val KEY_SHIFT_END = "shift_end"
        private const val KEY_PAUSES = "pauses"
        private const val KEY_MINUTES_BEFORE = "minutes_before"
        private const val KEY_PAUSE_START = "pause_start"
        private const val KEY_PAUSE_DURATION = "pause_duration"
        private const val KEY_PAUSE_ENABLED = "pause_enabled"
    }
}
