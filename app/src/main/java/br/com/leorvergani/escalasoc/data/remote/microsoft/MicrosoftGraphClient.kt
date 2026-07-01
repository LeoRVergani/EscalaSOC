package br.com.leorvergani.escalasoc.data.remote.microsoft

import android.util.Log
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.time.Instant

class MicrosoftGraphClient {
    fun me(accessToken: String): MicrosoftAccountInfo {
        val json = JSONObject(get("https://graph.microsoft.com/v1.0/me", accessToken))
        return MicrosoftAccountInfo(
            displayName = json.optString("displayName").takeIf { it.isNotBlank() },
            username = json.optString("mail").takeIf { it.isNotBlank() } ?: json.optString("userPrincipalName")
        )
    }

    fun searchScaleFiles(accessToken: String): OneDriveScaleSearchResult {
        val personalFiles = searchPersonalScaleFiles(accessToken)
        if (personalFiles.isNotEmpty()) {
            return OneDriveScaleSearchResult(
                files = personalFiles,
                message = "Sugestão: ${personalFiles.first().name}"
            )
        }

        return searchSharedSocScaleFiles(accessToken)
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
            Log.d(LogTag, "Download concluído name=${file.name} path=${target.absolutePath} size=${target.length()} first8=${target.firstBytesHex()}")
            return target
        } finally {
            connection.disconnect()
        }
    }

    private fun searchPersonalScaleFiles(accessToken: String): List<GraphDriveFile> {
        val query = URLEncoder.encode(ScaleFilePrefix, "UTF-8")
        val url = "https://graph.microsoft.com/v1.0/me/drive/root/search(q='$query')"
        return getPagedObjects(url, accessToken)
            .map { it.toDriveFile() }
            .filter { it.isScaleWorkbook && it.name.startsWith(ScaleFilePrefix, ignoreCase = true) }
            .sortedForScaleSuggestion()
    }

    private fun searchSharedSocScaleFiles(accessToken: String): OneDriveScaleSearchResult {
        val sharedItems = try {
            fetchSharedWithMeItems(accessToken)
        } catch (error: MicrosoftGraphException) {
            if (error.statusCode == HttpURLConnection.HTTP_FORBIDDEN || error.statusCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
                return OneDriveScaleSearchResult(emptyList(), SharedPermissionMessage)
            }
            throw error
        }
        if (sharedItems.isEmpty()) return OneDriveScaleSearchResult(emptyList(), SharedFolderMissingMessage)

        val sharedFolders = sharedItems.mapNotNull { it.toSharedDriveItemOrNull() }
        val directSocFolder = sharedFolders.findSocFolder()
        val socFolder = directSocFolder ?: findSocFolderInsideSharedFolders(accessToken, sharedFolders)
            ?: return OneDriveScaleSearchResult(emptyList(), SharedFolderMissingMessage)

        val files = try {
            listChildren(accessToken, socFolder)
                .map { it.toDriveFile(defaultDriveId = socFolder.driveId) }
                .filter { it.isScaleWorkbook && it.name.startsWith(ScaleFilePrefix, ignoreCase = true) }
                .sortedForScaleSuggestion()
        } catch (error: MicrosoftGraphException) {
            if (error.statusCode == HttpURLConnection.HTTP_FORBIDDEN || error.statusCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
                return OneDriveScaleSearchResult(emptyList(), SharedPermissionMessage)
            }
            throw error
        }

        return if (files.isEmpty()) {
            OneDriveScaleSearchResult(emptyList(), SharedFolderNoScaleMessage)
        } else {
            OneDriveScaleSearchResult(files, "Sugestão: ${files.first().name}")
        }
    }

    private fun fetchSharedWithMeItems(accessToken: String): List<JSONObject> {
        val items = mutableListOf<JSONObject>()
        var authError: MicrosoftGraphException? = null

        sharedWithMeUrls.forEach { url ->
            try {
                items += getPagedObjects(url, accessToken)
            } catch (error: MicrosoftGraphException) {
                if (error.statusCode == HttpURLConnection.HTTP_FORBIDDEN || error.statusCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
                    authError = error
                } else {
                    Log.e(LogTag, "Falha ao consultar sharedWithMe url=$url", error)
                }
            }
        }

        if (items.isEmpty()) {
            authError?.let { throw it }
        }

        return items
            .distinctBy { item -> item.sharedItemKey() }
            .onEach { item -> logSharedWithMeItem(item) }
    }

    private fun findSocFolderInsideSharedFolders(accessToken: String, sharedFolders: List<SharedDriveItem>): SharedDriveItem? {
        val pending = ArrayDeque<Pair<SharedDriveItem, Int>>()
        sharedFolders.forEach { folder -> pending.add(folder to 1) }
        val visited = mutableSetOf<String>()
        val discovered = mutableListOf<SharedDriveItem>()

        while (pending.isNotEmpty()) {
            val (folder, depth) = pending.removeFirst()
            if (depth > MaxSharedFolderSearchDepth || !visited.add("${folder.driveId}:${folder.itemId}")) continue

            val children = runCatching { listChildren(accessToken, folder) }
                .onFailure { Log.e(LogTag, "Falha ao listar filhos de ${folder.name} depth=$depth", it) }
                .getOrDefault(emptyList())

            val childFolders = children.mapNotNull { it.toDriveItemOrNull(defaultDriveId = folder.driveId) }
            childFolders.findSocFolder()?.let { return it }
            discovered += childFolders
            if (depth < MaxSharedFolderSearchDepth) {
                childFolders.forEach { child -> pending.add(child to depth + 1) }
            }
        }

        return discovered.findSocFolder()
    }

    private fun listChildren(accessToken: String, folder: SharedDriveItem): List<JSONObject> {
        val url = "https://graph.microsoft.com/v1.0/drives/${folder.driveId}/items/${folder.itemId}/children"
        return getPagedObjects(url, accessToken)
    }

    private fun getPagedObjects(startUrl: String, accessToken: String): List<JSONObject> {
        val items = mutableListOf<JSONObject>()
        var url: String? = startUrl
        while (url != null) {
            val json = JSONObject(get(url, accessToken))
            val values = json.optJSONArray("value")
            if (values != null) {
                repeat(values.length()) { index -> items += values.getJSONObject(index) }
            }
            url = json.optString("@odata.nextLink").takeIf { it.isNotBlank() }
        }
        return items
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
            if (connection.responseCode !in 200..299) throw MicrosoftGraphException(connection.responseCode, body)
            body
        } finally {
            connection.disconnect()
        }
    }

    private fun JSONObject.toDriveFile(defaultDriveId: String? = null): GraphDriveFile {
        val parent = optJSONObject("parentReference")
        return GraphDriveFile(
            id = getString("id"),
            name = getString("name"),
            sizeBytes = optLong("size", 0L),
            lastModified = optString("lastModifiedDateTime").takeIf { it.isNotBlank() }?.let { runCatching { Instant.parse(it) }.getOrNull() },
            webUrl = optString("webUrl").takeIf { it.isNotBlank() },
            driveId = parent?.optString("driveId")?.takeIf { it.isNotBlank() } ?: defaultDriveId,
            parentId = parent?.optString("id")?.takeIf { it.isNotBlank() },
            path = parent?.optString("path")?.takeIf { it.isNotBlank() },
            isFile = has("file") && !has("folder")
        )
    }

    private fun JSONObject.toSharedDriveItemOrNull(): SharedDriveItem? {
        val remote = optJSONObject("remoteItem") ?: this
        return remote.toDriveItemOrNull(defaultDriveId = null, fallbackName = optString("name"))
    }

    private fun JSONObject.toDriveItemOrNull(defaultDriveId: String?, fallbackName: String? = null): SharedDriveItem? {
        val parent = optJSONObject("parentReference")
        val driveId = parent?.optString("driveId")?.takeIf { it.isNotBlank() } ?: defaultDriveId ?: return null
        val itemId = optString("id").takeIf { it.isNotBlank() } ?: return null
        val name = optString("name").takeIf { it.isNotBlank() } ?: fallbackName?.takeIf { it.isNotBlank() } ?: return null
        val isFolder = has("folder")
        return SharedDriveItem(name = name, driveId = driveId, itemId = itemId).takeIf { isFolder }
    }

    private fun List<SharedDriveItem>.findSocFolder(): SharedDriveItem? {
        return sortedWith(
            compareByDescending<SharedDriveItem> { it.name.equals(SharedFolderName, ignoreCase = false) }
                .thenByDescending { it.name.equals(SharedFolderName, ignoreCase = true) }
                .thenBy { it.name.length }
        ).firstOrNull { item ->
            item.name.equals(SharedFolderName, ignoreCase = false) ||
                item.name.equals(SharedFolderName, ignoreCase = true) ||
                item.name.contains(SharedFolderName, ignoreCase = true)
        }
    }

    private fun List<GraphDriveFile>.sortedForScaleSuggestion(): List<GraphDriveFile> {
        return sortedWith(compareByDescending<GraphDriveFile> { it.lastModified ?: Instant.EPOCH }.thenBy { it.name.lowercase() })
    }

    private fun JSONObject.sharedItemKey(): String {
        val remote = optJSONObject("remoteItem")
        val remoteId = remote?.optString("id")?.takeIf { it.isNotBlank() }
        val driveId = remote?.optJSONObject("parentReference")?.optString("driveId")?.takeIf { it.isNotBlank() }
        return listOfNotNull(driveId, remoteId).joinToString(":").ifBlank { optString("id") }
    }

    private fun logSharedWithMeItem(item: JSONObject) {
        val remote = item.optJSONObject("remoteItem")
        val parent = remote?.optJSONObject("parentReference")
        Log.d(
            LogTag,
            "sharedWithMe item " +
                "name=${item.optString("name")} " +
                "id=${item.optString("id")} " +
                "webUrl=${item.optString("webUrl")} " +
                "remoteItem.id=${remote?.optString("id")} " +
                "remoteItem.name=${remote?.optString("name")} " +
                "remoteItem.folder=${remote?.has("folder")} " +
                "remoteItem.file=${remote?.has("file")} " +
                "remoteItem.parentReference.driveId=${parent?.optString("driveId")} " +
                "remoteItem.parentReference.id=${parent?.optString("id")} " +
                "remoteItem.parentReference.path=${parent?.optString("path")}"
        )
    }

    private fun File.firstBytesHex(): String {
        return inputStream().use { input ->
            val buffer = ByteArray(8)
            val read = input.read(buffer)
            if (read <= 0) "" else buffer.take(read).joinToString(" ") { byte -> "%02X".format(byte) }
        }
    }

    private data class SharedDriveItem(
        val name: String,
        val driveId: String,
        val itemId: String
    )

    private class MicrosoftGraphException(val statusCode: Int, body: String) : RuntimeException("Microsoft Graph retornou $statusCode. $body")

    private companion object {
        const val LogTag = "EscalaSOCGraph"
        const val ScaleFilePrefix = "Escala-SOC-Controle"
        const val SharedFolderName = "SOC"
        const val SharedFolderMissingMessage = "Pasta SOC não encontrada via busca automática. Use Escolher arquivo ou verifique se a pasta está compartilhada diretamente com sua conta."
        const val SharedFolderNoScaleMessage = "Pasta SOC encontrada, mas nenhum arquivo Escala-SOC-Controle .xls/.xlsx foi localizado."
        const val SharedPermissionMessage = "Não foi possível acessar os arquivos compartilhados. Use Escolher arquivo ou solicite permissão Files.Read."
        const val MaxSharedFolderSearchDepth = 2
        val sharedWithMeUrls = listOf(
            "https://graph.microsoft.com/v1.0/me/drive/sharedWithMe",
            "https://graph.microsoft.com/v1.0/me/drive/sharedWithMe?allowexternal=true"
        )
    }
}
