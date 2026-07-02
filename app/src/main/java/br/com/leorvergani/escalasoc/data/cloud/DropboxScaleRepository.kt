package br.com.leorvergani.escalasoc.data.cloud

import android.content.Context
import android.util.Log
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class DropboxScaleRepository(context: Context) {
    private val appContext = context.applicationContext

    fun downloadCurrentScale(): File {
        val target = File(File(appContext.filesDir, "scales/dropbox"), ScaleFileName)
        Log.d(LogTag, "Iniciando download da escala Dropbox url=${DropboxCloudConfig.DROPBOX_SCALE_URL.maskUrl()}")
        val downloaded = downloadToFile(DropboxCloudConfig.DROPBOX_SCALE_URL, target)
        val firstBytes = downloaded.firstBytesHex()
        if (downloaded.length() <= 0L || firstBytes.isBlank()) {
            downloaded.delete()
            error("Arquivo Dropbox vazio.")
        }
        Log.d(LogTag, "Escala Dropbox salva path=${downloaded.absolutePath} size=${downloaded.length()} first8=$firstBytes")
        return downloaded
    }

    private fun downloadToFile(url: String, target: File): File {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 15000
            readTimeout = 30000
        }
        try {
            val status = connection.responseCode
            Log.d(LogTag, "Status HTTP Dropbox=$status")
            if (status !in 200..299) {
                val body = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                Log.e(LogTag, "Falha HTTP Dropbox status=$status body=${body.summarize()}")
                error("HTTP $status")
            }
            target.parentFile?.mkdirs()
            if (target.exists()) target.delete()
            connection.inputStream.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            Log.d(LogTag, "Dropbox baixado size=${target.length()} path=${target.absolutePath}")
            return target
        } catch (error: Throwable) {
            target.delete()
            Log.e(LogTag, "Erro ao baixar escala Dropbox: ${error.message?.summarize()}", error)
            throw error
        } finally {
            connection.disconnect()
        }
    }

    private fun File.firstBytesHex(): String {
        return inputStream().use { input ->
            val buffer = ByteArray(8)
            val read = input.read(buffer)
            if (read <= 0) "" else buffer.take(read).joinToString(" ") { byte -> "%02X".format(byte) }
        }
    }

    private fun String.maskUrl(): String = substringBefore('?') + if (contains('?')) "?***" else ""
    private fun String.summarize(): String = replace(Regex("\\s+"), " ").take(300)

    private companion object {
        const val LogTag = "EscalaSOCDropbox"
        const val ScaleFileName = "Escala-SOC-Controle-Atual.xls"
    }
}
