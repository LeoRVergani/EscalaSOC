package br.com.leorvergani.escalasoc.data.admin

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.util.Log
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class AdminDropboxRepository(context: Context) {
    private val appContext = context.applicationContext
    private val state = AdminStateStorage(appContext)

    fun isConfigured(): Boolean = AdminConfig.DROPBOX_APP_KEY != "COLE_AQUI_O_APP_KEY_DO_DROPBOX"
    fun status(): AdminDropboxStatus = AdminDropboxStatus(state.dropboxAccessToken != null || state.dropboxRefreshToken != null, state.lastDropboxPublicationLabel)

    fun buildAuthIntent(): Intent {
        if (!isConfigured()) error("Configure DROPBOX_APP_KEY em AdminConfig.kt.")
        val verifier = generateCodeVerifier()
        val challenge = codeChallenge(verifier)
        // TODO: migrar para armazenamento criptografado.
        appContext.getSharedPreferences("escala_soc_admin_dropbox_oauth", Context.MODE_PRIVATE)
            .edit().putString("codeVerifier", verifier).apply()
        val url = "https://www.dropbox.com/oauth2/authorize" +
            "?client_id=${AdminConfig.DROPBOX_APP_KEY.url()}" +
            "&response_type=code" +
            "&redirect_uri=${AdminConfig.DROPBOX_REDIRECT_URI.url()}" +
            "&token_access_type=offline" +
            "&scope=${"files.content.read files.content.write".url()}" +
            "&code_challenge=${challenge.url()}" +
            "&code_challenge_method=S256"
        return Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun handleRedirect(uri: Uri): Boolean {
        if (uri.scheme != "br.com.leorvergani.escalasoc" || uri.host != "dropbox-auth") return false
        Log.d(LogTag, "Redirect Dropbox válido recebido")

        val redirectError = uri.getQueryParameter("error")
        if (!redirectError.isNullOrBlank()) {
            val description = uri.getQueryParameter("error_description").orEmpty().summarize()
            val event = "Erro Dropbox: $redirectError ${description}".trim().take(140)
            state.lastDropboxEvent = event
            Log.e(LogTag, "Redirect Dropbox retornou erro=${redirectError.summarize()} description=${description}")
            return false
        }

        val code = uri.getQueryParameter("code")
        Log.d(LogTag, "Authorization code recebido: ${if (code.isNullOrBlank()) "não" else "sim"}")
        if (code.isNullOrBlank()) {
            state.lastDropboxEvent = "Retorno Dropbox sem authorization code."
            return false
        }

        val verifier = appContext.getSharedPreferences("escala_soc_admin_dropbox_oauth", Context.MODE_PRIVATE).getString("codeVerifier", null)
        Log.d(LogTag, "Code verifier encontrado: ${if (verifier.isNullOrBlank()) "não" else "sim"}")
        if (verifier.isNullOrBlank()) {
            state.lastDropboxEvent = "Sessão OAuth Dropbox expirada."
            error("Sessão OAuth Dropbox expirada.")
        }

        Log.d(LogTag, "Iniciando troca por token")
        exchangeCode(code, verifier)
        Log.d(LogTag, "Token salvo: ${if (state.dropboxAccessToken != null || state.dropboxRefreshToken != null) "sim" else "não"}")
        return true
    }

    fun uploadPreparedScale(file: File): String {
        if (!file.exists() || file.name != AdminConfig.DROPBOX_PUBLIC_SCALE_FILE_NAME) error("Arquivo final .xls não preparado.")
        val token = validAccessToken()
        Log.d(LogTag, "Início upload Dropbox path=${AdminConfig.DROPBOX_SCALE_UPLOAD_PATH} size=${file.length()}")
        val connection = (URL("https://content.dropboxapi.com/2/files/upload").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 30000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "application/octet-stream")
            setRequestProperty("Dropbox-API-Arg", JSONObject().apply {
                put("path", AdminConfig.DROPBOX_SCALE_UPLOAD_PATH)
                put("mode", "overwrite")
                put("autorename", false)
                put("mute", false)
            }.toString())
        }
        try {
            file.inputStream().use { input -> connection.outputStream.use { output -> input.copyTo(output) } }
            val status = connection.responseCode
            Log.d(LogTag, "Status HTTP upload=$status")
            if (status !in 200..299) {
                val body = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                Log.e(LogTag, "Upload Dropbox falhou status=$status body=${body.summarize()}")
                error("Não foi possível publicar a escala no Dropbox.")
            }
            val label = nowLabel()
            state.lastDropboxPublicationLabel = label
            Log.d(LogTag, "Upload Dropbox concluído path=${AdminConfig.DROPBOX_SCALE_UPLOAD_PATH} size=${file.length()}")
            return "Escala publicada no Dropbox com sucesso."
        } finally {
            connection.disconnect()
        }
    }

    private fun exchangeCode(code: String, verifier: String) {
        Log.d(LogTag, "Trocando authorization code Dropbox por tokens")
        val body = listOf(
            "code" to code,
            "grant_type" to "authorization_code",
            "client_id" to AdminConfig.DROPBOX_APP_KEY,
            "redirect_uri" to AdminConfig.DROPBOX_REDIRECT_URI,
            "code_verifier" to verifier
        ).formBody()
        tokenRequest(body)
    }

    private fun validAccessToken(): String {
        val current = state.dropboxAccessToken
        if (current != null && System.currentTimeMillis() < state.dropboxTokenExpiresAt - 60_000L) return current
        val refresh = state.dropboxRefreshToken ?: current ?: error("Dropbox ADM desconectado.")
        if (state.dropboxRefreshToken == null) return refresh
        Log.d(LogTag, "Atualizando access_token Dropbox via refresh_token")
        val body = listOf(
            "grant_type" to "refresh_token",
            "refresh_token" to refresh,
            "client_id" to AdminConfig.DROPBOX_APP_KEY
        ).formBody()
        tokenRequest(body)
        return state.dropboxAccessToken ?: error("Dropbox ADM desconectado.")
    }

    private fun tokenRequest(body: String) {
        val connection = (URL("https://api.dropboxapi.com/oauth2/token").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 30000
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        }
        try {
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val response = (if (status in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            Log.d(LogTag, "Status HTTP token=$status")
            if (status !in 200..299) error("Falha OAuth Dropbox HTTP $status ${response.summarize()}")
            val json = JSONObject(response)
            // TODO: migrar para EncryptedSharedPreferences.
            state.dropboxAccessToken = json.getString("access_token")
            json.optString("refresh_token").takeIf { it.isNotBlank() }?.let { state.dropboxRefreshToken = it }
            val expiresIn = json.optLong("expires_in", 14_400L)
            state.dropboxTokenExpiresAt = System.currentTimeMillis() + expiresIn * 1000L
            state.lastDropboxEvent = "Token Dropbox salvo com sucesso."
            Log.d(LogTag, "Dropbox ADM conectado")
        } finally {
            connection.disconnect()
        }
    }

    private fun generateCodeVerifier(): String {
        val bytes = ByteArray(64)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    private fun codeChallenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    private fun List<Pair<String, String>>.formBody(): String = joinToString("&") { (k, v) -> "${k.url()}=${v.url()}" }
    private fun String.url(): String = URLEncoder.encode(this, "UTF-8")
    private fun String.summarize(): String = replace(Regex("\\s+"), " ").take(300)
    private fun nowLabel(): String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))

    private companion object {
        const val LogTag = "EscalaSOCDropboxAdmin"
    }
}
