package br.com.leorvergani.escalasoc.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import br.com.leorvergani.escalasoc.BuildConfig
import br.com.leorvergani.escalasoc.data.cloud.DropboxCloudConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

class AppUpdateManager(private val context: Context) {
    private val appContext = context.applicationContext

    /** Só consulta o manifest remoto; não baixa nem instala. Retorna null se já estiver atualizado ou em caso de erro. */
    fun checkOnly(): AppUpdateManifest? {
        return try {
            val manifest = fetchManifest()
            Log.d(LogTag, "checkOnly: remoto=${manifest.versionCode} local=${BuildConfig.VERSION_CODE}")
            manifest.takeIf { it.versionCode > BuildConfig.VERSION_CODE }
        } catch (error: Throwable) {
            Log.e(LogTag, "Falha ao checar atualização: ${error.message?.summarize()}", error)
            null
        }
    }

    fun checkDownloadAndInstall(): AppUpdateResult {
        Log.d(LogTag, "Verificando atualização currentCode=${BuildConfig.VERSION_CODE} currentName=${BuildConfig.VERSION_NAME}")
        return try {
            val manifest = fetchManifest()
            Log.d(LogTag, "Manifest remoto versionCode=${manifest.versionCode} versionName=${manifest.versionName}")
            if (manifest.versionCode <= BuildConfig.VERSION_CODE) return AppUpdateResult.UpToDate

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !appContext.packageManager.canRequestPackageInstalls()) {
                openUnknownSourcesSettings()
                return AppUpdateResult.UnknownSourcesPermissionRequired
            }

            val apk = downloadApk(manifest.apkUrl.ifBlank { DropboxCloudConfig.DROPBOX_APK_FALLBACK_URL })
            openInstaller(apk)
            AppUpdateResult.InstallStarted(manifest.versionName, manifest.changelog)
        } catch (error: Throwable) {
            Log.e(LogTag, "Falha ao atualizar app: ${error.message?.summarize()}", error)
            AppUpdateResult.Failure("Não foi possível verificar ou baixar a atualização.")
        }
    }

    private fun fetchManifest(): AppUpdateManifest {
        val body = getText(DropboxCloudConfig.APP_UPDATE_MANIFEST_URL, "version.json")
        val json = JSONObject(body)
        return AppUpdateManifest(
            versionCode = json.optInt("versionCode", 0),
            versionName = json.optString("versionName"),
            apkUrl = json.optString("apkUrl", DropboxCloudConfig.DROPBOX_APK_FALLBACK_URL),
            changelog = json.optString("changelog").takeIf { it.isNotBlank() }
        )
    }

    private fun getText(url: String, label: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 15000
            readTimeout = 30000
        }
        try {
            val status = connection.responseCode
            Log.d(LogTag, "$label HTTP=$status url=${url.maskUrl()}")
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) error("HTTP $status ${body.summarize()}")
            return body
        } finally {
            connection.disconnect()
        }
    }

    private fun downloadApk(url: String): File {
        val target = File(File(appContext.cacheDir, "updates"), "EscalaSOC-latest.apk")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 15000
            readTimeout = 60000
        }
        try {
            val status = connection.responseCode
            Log.d(LogTag, "APK HTTP=$status url=${url.maskUrl()}")
            if (status !in 200..299) {
                val body = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                error("HTTP $status ${body.summarize()}")
            }
            target.parentFile?.mkdirs()
            if (target.exists()) target.delete()
            connection.inputStream.use { input -> target.outputStream().use { output -> input.copyTo(output) } }
            if (!target.exists() || target.length() <= 0L || target.extension.lowercase() != "apk") {
                target.delete()
                error("APK inválido")
            }
            Log.d(LogTag, "APK baixado size=${target.length()} path=${target.absolutePath}")
            return target
        } finally {
            connection.disconnect()
        }
    }

    private fun openUnknownSourcesSettings() {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${appContext.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(intent)
    }

    private fun openInstaller(apk: File) {
        val apkUri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        appContext.startActivity(intent)
    }

    private fun String.maskUrl(): String = substringBefore('?') + if (contains('?')) "?***" else ""
    private fun String.summarize(): String = replace(Regex("\\s+"), " ").take(300)

    private companion object {
        const val LogTag = "EscalaSOCUpdate"
    }
}
