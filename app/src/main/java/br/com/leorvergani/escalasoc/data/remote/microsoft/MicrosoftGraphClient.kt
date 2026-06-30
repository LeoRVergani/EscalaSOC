package br.com.leorvergani.escalasoc.data.remote.microsoft

import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.time.Instant
import java.util.Locale

class MicrosoftGraphClient {
    fun me(accessToken: String): MicrosoftAccountInfo {
        val json = JSONObject(get("https://graph.microsoft.com/v1.0/me", accessToken))
        return MicrosoftAccountInfo(
            displayName = json.optString("displayName").takeIf { it.isNotBlank() },
            username = json.optString("mail").takeIf { it.isNotBlank() } ?: json.optString("userPrincipalName")
        )
    }

    fun searchScaleFiles(accessToken: String): List<GraphDriveFile> {
        val query = URLEncoder.encode("Escala-SOC-Controle", "UTF-8")
        val url = "https://graph.microsoft.com/v1.0/me/drive/root/search(q='$query')"
        val values = JSONObject(get(url, accessToken)).optJSONArray("value") ?: return emptyList()
        return List(values.length()) { index -> values.getJSONObject(index).toDriveFile() }
            .filter { it.isScaleWorkbook }
            .sortedWith(compareByDescending<GraphDriveFile> { it.name.startsWith("Escala-SOC-Controle", ignoreCase = true) }.thenByDescending { it.lastModified })
    }

    fun download(accessToken: String, file: GraphDriveFile, target: File): File {
        val driveId = file.driveId ?: error("Arquivo sem driveId retornado pelo Graph.")
        val url = "https://graph.microsoft.com/v1.0/drives/$driveId/items/${file.id}/content"
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 30000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        try {
            if (connection.responseCode !in 200..299) error("Falha ao baixar arquivo (${connection.responseCode}).")
            target.parentFile?.mkdirs()
            connection.inputStream.use { input -> target.outputStream().use { output -> input.copyTo(output) } }
            return target
        } finally {
            connection.disconnect()
        }
    }

    private fun get(url: String, accessToken: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 15000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (connection.responseCode !in 200..299) error("Microsoft Graph retornou ${connection.responseCode}.")
            body
        } finally {
            connection.disconnect()
        }
    }

    private fun JSONObject.toDriveFile(): GraphDriveFile {
        val parent = optJSONObject("parentReference")
        return GraphDriveFile(
            id = getString("id"),
            name = getString("name"),
            sizeBytes = optLong("size", 0L),
            lastModified = optString("lastModifiedDateTime").takeIf { it.isNotBlank() }?.let { runCatching { Instant.parse(it) }.getOrNull() },
            webUrl = optString("webUrl").takeIf { it.isNotBlank() },
            driveId = parent?.optString("driveId")?.takeIf { it.isNotBlank() },
            parentId = parent?.optString("id")?.takeIf { it.isNotBlank() },
            path = parent?.optString("path")?.takeIf { it.isNotBlank() },
            isFile = has("file") && !has("folder")
        )
    }
}
