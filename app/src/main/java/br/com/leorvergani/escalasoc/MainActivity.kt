package br.com.leorvergani.escalasoc

import android.Manifest
import android.os.Build
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import br.com.leorvergani.escalasoc.data.admin.AdminDropboxRepository
import br.com.leorvergani.escalasoc.data.admin.AdminStateStorage
import br.com.leorvergani.escalasoc.data.update.AppUpdateCheckScheduler
import br.com.leorvergani.escalasoc.ui.auth.AuthGate
import br.com.leorvergani.escalasoc.ui.theme.EscalaSocTheme

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleDropboxRedirect(intent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        AppUpdateCheckScheduler(applicationContext).scheduleIfNeeded()

        setContent {
            EscalaSocTheme {
                AuthGate()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDropboxRedirect(intent)
    }

    private fun handleDropboxRedirect(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme != "br.com.leorvergani.escalasoc" || uri.host != "dropbox-auth") return

        Log.d(DropboxAdminLogTag, "Redirect Dropbox recebido")
        Thread {
            val storage = AdminStateStorage(applicationContext)
            runCatching {
                AdminDropboxRepository(applicationContext).handleRedirect(uri)
            }.onSuccess { handled ->
                Log.d(DropboxAdminLogTag, "Handle redirect result=$handled")
                storage.lastDropboxEvent = if (handled) {
                    "Dropbox ADM conectado com sucesso."
                } else {
                    "Retorno Dropbox ignorado."
                }
            }.onFailure { error ->
                Log.e(DropboxAdminLogTag, "Erro callback Dropbox: ${error.message}")
                storage.lastDropboxEvent = "Erro Dropbox: ${error.message?.take(120) ?: "falha desconhecida"}"
            }
        }.start()
    }

    private companion object {
        const val DropboxAdminLogTag = "EscalaSOCDropboxAdmin"
    }
}
