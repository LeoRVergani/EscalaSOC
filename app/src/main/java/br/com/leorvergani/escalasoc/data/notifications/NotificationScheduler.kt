package br.com.leorvergani.escalasoc.data.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs

class NotificationScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val notificationManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val preferences = NotificationPreferences(appContext)
    private val zoneId = ZoneId.systemDefault()

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Lembretes da escala", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Lembretes locais de turno, folga e pausas."
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun reschedule(result: ScaleParseResult?) {
        cancelAll()
        ensureChannel()
        val current = result ?: return
        val collaborator = current.selectedCollaborator.orEmpty().ifBlank { return }
        val settings = preferences.load()
        if (!settings.enabled) return
        val today = LocalDate.now()
        current.days
            .sortedBy { it.date }
            .filter { !it.date.isBefore(today) }
            .take(21)
            .forEach { day -> scheduleDay(day, collaborator, settings) }
    }

    fun cancelAll() {
        repeat(MAX_ALARMS) { requestCode ->
            pendingIntent(requestCode, "", "", 0, PendingIntent.FLAG_NO_CREATE)?.let(alarmManager::cancel)
        }
    }

    private fun scheduleDay(day: ShiftDay, collaborator: String, settings: NotificationSettings) {
        val tomorrowNoticeAt = LocalDateTime.of(day.date.minusDays(1), LocalTime.of(18, 0))
        if (day.type.isWorkShift && settings.notifyTomorrowShift) {
            schedule(
                requestCode = requestCode(day, 1),
                triggerAt = tomorrowNoticeAt,
                title = "Amanhã você trabalha ${day.type.shiftText()}",
                message = "Turno: ${day.timeLabel}. Analista: $collaborator."
            )
        }
        if (!day.type.isWorkShift && day.type != ShiftType.INDEFINIDO && settings.notifyTomorrowRest) {
            schedule(
                requestCode = requestCode(day, 2),
                triggerAt = tomorrowNoticeAt,
                title = "Amanhã você está de ${day.type.label.lowercase()}",
                message = "Aproveite sua ${day.type.label.lowercase()} em ${day.date.format(DayFormatter)}."
            )
        }
        if (day.type.isWorkShift && day.startTime != null && settings.notifyShiftStart) {
            schedule(
                requestCode = requestCode(day, 3),
                triggerAt = LocalDateTime.of(day.date, LocalTime.parse(day.startTime)).minusMinutes(settings.minutesBeforeShift.toLong()),
                title = "Seu turno começa em breve",
                message = "Hoje às ${day.startTime} — ${day.type.label}."
            )
        }
        if (day.type.isWorkShift && day.endTime != null && settings.notifyShiftEnd) {
            val endDate = if (day.crossesMidnight) day.date.plusDays(1) else day.date
            schedule(
                requestCode = requestCode(day, 4),
                triggerAt = LocalDateTime.of(endDate, LocalTime.parse(day.endTime)),
                title = "Fim de turno",
                message = "Seu turno termina às ${day.endTime}."
            )
        }
        if (day.type.isWorkShift && settings.notifyPauses && settings.pauseReminder.enabled) {
            settings.pauseReminder.scheduleFor(day)?.let { pause ->
                schedule(
                    requestCode = requestCode(day, 5),
                    triggerAt = pause.start,
                    title = "Hora da pausa",
                    message = "${pause.reminder.label}: pausa de ${pause.reminder.durationMinutes} minutos configurada."
                )
                schedule(
                    requestCode = requestCode(day, 6),
                    triggerAt = pause.end,
                    title = "Fim da pausa",
                    message = "Retorne ao turno ${day.type.label}."
                )
            }
        }
    }

    private fun schedule(requestCode: Int, triggerAt: LocalDateTime, title: String, message: String) {
        val millis = triggerAt.atZone(zoneId).toInstant().toEpochMilli()
        if (millis <= System.currentTimeMillis()) return
        pendingIntent(requestCode, title, message, requestCode, PendingIntent.FLAG_UPDATE_CURRENT)?.let { alarmManager.set(AlarmManager.RTC_WAKEUP, millis, it) }
    }

    private fun pendingIntent(requestCode: Int, title: String, message: String, id: Int, flags: Int): PendingIntent? {
        val intent = Intent(appContext, ShiftNotificationReceiver::class.java).apply {
            putExtra(ShiftNotificationReceiver.EXTRA_TITLE, title)
            putExtra(ShiftNotificationReceiver.EXTRA_MESSAGE, message)
            putExtra(ShiftNotificationReceiver.EXTRA_ID, id)
        }
        return PendingIntent.getBroadcast(appContext, requestCode, intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun requestCode(day: ShiftDay, type: Int): Int {
        return abs((day.date.toEpochDay() * 10 + type).toInt()) % MAX_ALARMS
    }

    private fun ShiftType.shiftText(): String = when (this) {
        ShiftType.MANHA -> "de manhã"
        ShiftType.TARDE -> "à tarde"
        ShiftType.NOITE -> "à noite"
        ShiftType.MADRUGADA -> "de madrugada"
        else -> label.lowercase()
    }

    companion object {
        const val CHANNEL_ID = "shift_reminders"
        private const val MAX_ALARMS = 512
        private val DayFormatter = java.time.format.DateTimeFormatter.ofPattern("dd/MM")
    }
}
