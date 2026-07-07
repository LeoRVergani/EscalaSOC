package br.com.leorvergani.escalasoc.data.update

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

class AppUpdateCheckScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val notificationManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Atualizações do app", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Avisa quando uma nova versão do Escala ICI está disponível."
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    /** Agenda a primeira checagem só se ainda não houver uma pendente (chamado a cada abertura do app). */
    fun scheduleIfNeeded() {
        ensureChannel()
        if (pendingIntent(PendingIntent.FLAG_NO_CREATE) != null) return
        scheduleNext()
    }

    /** Reagenda a próxima checagem para daqui a 24h. Chamado pelo próprio receiver após cada execução. */
    fun scheduleNext() {
        val triggerAt = System.currentTimeMillis() + CHECK_INTERVAL_MILLIS
        pendingIntent(PendingIntent.FLAG_UPDATE_CURRENT)?.let { alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, it) }
    }

    private fun pendingIntent(flags: Int): PendingIntent? {
        val intent = Intent(appContext, AppUpdateCheckReceiver::class.java)
        return PendingIntent.getBroadcast(appContext, REQUEST_CODE, intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val CHANNEL_ID = "app_updates"
        private const val REQUEST_CODE = 9001
        private const val CHECK_INTERVAL_MILLIS = 24L * 60 * 60 * 1000
    }
}
