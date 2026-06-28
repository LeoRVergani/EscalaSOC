package br.com.leorvergani.escalasoc

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class EscalaSocApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)

            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_SHIFT,
                    "Plantões",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Lembretes de plantão e folga" }
            )

            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ALERT,
                    "Alertas de Escala",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Inconsistências e alterações na escala" }
            )
        }
    }

    companion object {
        const val CHANNEL_SHIFT = "escala_soc_shifts"
        const val CHANNEL_ALERT = "escala_soc_alerts"
    }
}
