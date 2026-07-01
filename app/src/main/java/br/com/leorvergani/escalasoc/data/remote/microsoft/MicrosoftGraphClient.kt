package br.com.leorvergani.escalasoc.data.remote.microsoft

import android.util.Base64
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
        val attempts = listOf(
            ::searchOfficialSharePointEscalasFolder,
            ::searchOfficialSharePointPortugueseLibraryFolder,
            ::searchOfficialSharePointEnglishLibraryFolder,
            ::searchPersonalEscalaFolder,
            ::searchPersonalEscalasFolder,
            ::searchPersonalScaleFiles,
            ::searchSharedSocScaleFiles,
            ::searchShareLinkSocScaleFiles,
            ::searchKnownSocPathFiles,
            ::searchKnownSocDocumentsPathFiles
        )
        var officialSiteAccessFailure = false
        var officialPermissionFailure = false
        var officialFolderMissing = false
        var officialFolderWithoutScale = false
        var foundEscalaWithoutScale = false
        var escalaFolderMissing = false
        var foundSocWithoutScale = false
        var permissionFailure = false
        var fixedPathForbidden = false
        var fixedPathNotFound = false
        var shareLinkAccessFailure = false

        attempts.forEach { attempt ->
            when (val result = attempt(accessToken)) {
                is ScaleSearchAttempt.FilesFound -> {
                    return OneDriveScaleSearchResult(
                        files = result.files,
                        message = "Sugestão: ${result.files.first().name}"
                    ).also { Log.d(LogTag, "Arquivo escolhido=${result.files.first().name}") }
                }
                ScaleSearchAttempt.OfficialSiteAccessFailure -> officialSiteAccessFailure = true
                ScaleSearchAttempt.OfficialPermissionFailure -> officialPermissionFailure = true
                ScaleSearchAttempt.OfficialFolderMissing -> officialFolderMissing = true
                ScaleSearchAttempt.OfficialFolderFoundWithoutFiles -> officialFolderWithoutScale = true
                ScaleSearchAttempt.EscalaFolderFoundWithoutFiles -> foundEscalaWithoutScale = true
                ScaleSearchAttempt.EscalaFolderMissing -> escalaFolderMissing = true
                ScaleSearchAttempt.FolderFoundWithoutFiles -> foundSocWithoutScale = true
                ScaleSearchAttempt.PermissionFailure -> permissionFailure = true
                ScaleSearchAttempt.FixedPathForbidden -> fixedPathForbidden = true
                ScaleSearchAttempt.FixedPathNotFound -> fixedPathNotFound = true
                ScaleSearchAttempt.ShareLinkAccessFailure -> shareLinkAccessFailure = true
                ScaleSearchAttempt.NotFound -> Unit
            }
        }

        return when {
            officialPermissionFailure -> OneDriveScaleSearchResult(emptyList(), OfficialSharePointPermissionMessage)
            officialFolderWithoutScale -> OneDriveScaleSearchResult(emptyList(), OfficialSharePointNoScaleMessage)
            officialFolderMissing -> OneDriveScaleSearchResult(emptyList(), OfficialSharePointFolderMissingMessage)
            officialSiteAccessFailure -> OneDriveScaleSearchResult(emptyList(), OfficialSharePointUnavailableMessage)
            foundEscalaWithoutScale -> OneDriveScaleSearchResult(emptyList(), EscalaFolderNoScaleMessage)
            foundSocWithoutScale -> OneDriveScaleSearchResult(emptyList(), SharedFolderNoScaleMessage)
            fixedPathForbidden -> OneDriveScaleSearchResult(emptyList(), FixedPathForbiddenMessage)
            fixedPathNotFound -> OneDriveScaleSearchResult(emptyList(), FixedPathNotFoundMessage)
            shareLinkAccessFailure -> OneDriveScaleSearchResult(emptyList(), ShareLinkAccessFailureMessage)
            permissionFailure -> OneDriveScaleSearchResult(emptyList(), SharedPermissionMessage)
            escalaFolderMissing -> OneDriveScaleSearchResult(emptyList(), EscalaFolderMissingMessage)
            else -> OneDriveScaleSearchResult(emptyList(), SharedFolderMissingMessage)
        }
    }

    fun download(accessToken: String, file: GraphDriveFile, target: File): File {
        val driveId = file.driveId ?: error("Arquivo sem driveId retornado pelo Graph.")
        val url = "https://graph.microsoft.com/v1.0/drives/$driveId/items/${file.id}/content"
        Log.d(LogTag, "Método download Graph GET $url")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 30000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        try {
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                val body = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                Log.e(LogTag, "Download falhou HTTP $responseCode body=${body.summarizeBody()}")
                error("Falha ao baixar arquivo ($responseCode).")
            }
            target.parentFile?.mkdirs()
            connection.inputStream.use { input -> target.outputStream().use { output -> input.copyTo(output) } }
            Log.d(LogTag, "Download concluído name=${file.name} driveId=$driveId itemId=${file.id} path=${target.absolutePath} size=${target.length()} first8=${target.firstBytesHex()}")
            return target
        } finally {
            connection.disconnect()
        }
    }



    private fun searchOfficialSharePointEscalasFolder(accessToken: String): ScaleSearchAttempt {
        return searchOfficialSharePointChildren(
            accessToken = accessToken,
            url = "https://graph.microsoft.com/v1.0/sites/$OfficialSharePointHost:/$OfficialSharePointSitePath:/drive/root:/Escalas:/children",
            method = "official SharePoint Escalas"
        )
    }

    private fun searchOfficialSharePointPortugueseLibraryFolder(accessToken: String): ScaleSearchAttempt {
        return searchOfficialSharePointChildren(
            accessToken = accessToken,
            url = "https://graph.microsoft.com/v1.0/sites/$OfficialSharePointHost:/$OfficialSharePointSitePath:/drive/root:/Documentos%20Compartilhados/Escalas:/children",
            method = "official SharePoint Documentos Compartilhados"
        )
    }

    private fun searchOfficialSharePointEnglishLibraryFolder(accessToken: String): ScaleSearchAttempt {
        return searchOfficialSharePointChildren(
            accessToken = accessToken,
            url = "https://graph.microsoft.com/v1.0/sites/$OfficialSharePointHost:/$OfficialSharePointSitePath:/drive/root:/Shared%20Documents/Escalas:/children",
            method = "official SharePoint Shared Documents"
        )
    }

    private fun searchOfficialSharePointChildren(accessToken: String, url: String, method: String): ScaleSearchAttempt {
        return try {
            val files = scaleFilesFromChildren(url, accessToken, method, OfficialSharePointSuccessMessage)
            if (files.isEmpty()) ScaleSearchAttempt.OfficialFolderFoundWithoutFiles else ScaleSearchAttempt.FilesFound(files)
        } catch (error: MicrosoftGraphException) {
            Log.e(LogTag, "Método $method falhou status=${error.statusCode}", error)
            when (error.statusCode) {
                HttpURLConnection.HTTP_FORBIDDEN, HttpURLConnection.HTTP_UNAUTHORIZED -> ScaleSearchAttempt.OfficialPermissionFailure
                HttpURLConnection.HTTP_NOT_FOUND -> ScaleSearchAttempt.OfficialFolderMissing
                else -> ScaleSearchAttempt.OfficialSiteAccessFailure
            }
        }
    }

    private fun searchPersonalEscalaFolder(accessToken: String): ScaleSearchAttempt {
        return searchChildrenPath(
            accessToken = accessToken,
            url = "https://graph.microsoft.com/v1.0/me/drive/root:/Escala:/children",
            method = "personal folder Escala",
            folderFound = false,
            importSuccessMessage = OneDriveSuccessMessage,
            emptyResult = ScaleSearchAttempt.EscalaFolderFoundWithoutFiles,
            notFoundResult = ScaleSearchAttempt.EscalaFolderMissing
        )
    }

    private fun searchPersonalEscalasFolder(accessToken: String): ScaleSearchAttempt {
        return searchChildrenPath(
            accessToken = accessToken,
            url = "https://graph.microsoft.com/v1.0/me/drive/root:/Escalas:/children",
            method = "personal folder Escalas",
            folderFound = false,
            importSuccessMessage = OneDriveSuccessMessage
        )
    }

    private fun searchPersonalScaleFiles(accessToken: String): ScaleSearchAttempt {
        val query = URLEncoder.encode(ScaleFilePrefix, "UTF-8")
        val url = "https://graph.microsoft.com/v1.0/me/drive/root/search(q='$query')"
        return runCatching {
            val files = getPagedObjects(url, accessToken, "personal search")
                .map { it.toDriveFile(importSuccessMessage = OneDriveSuccessMessage) }
                .filter { it.isScaleWorkbook && it.name.startsWith(ScaleFilePrefix, ignoreCase = true) }
                .sortedForScaleSuggestion()
            Log.d(LogTag, "Método personal search arquivos encontrados=${files.map { it.name }}")
            files.toAttempt(folderFound = false)
        }.getOrElse { error ->
            Log.e(LogTag, "Método personal search falhou", error)
            if (error.isPermissionFailure()) ScaleSearchAttempt.PermissionFailure else ScaleSearchAttempt.NotFound
        }
    }

    private fun searchSharedSocScaleFiles(accessToken: String): ScaleSearchAttempt {
        val sharedItems = try {
            fetchSharedWithMeItems(accessToken)
        } catch (error: MicrosoftGraphException) {
            return if (error.isPermissionFailure()) ScaleSearchAttempt.PermissionFailure else ScaleSearchAttempt.NotFound
        }
        if (sharedItems.isEmpty()) return ScaleSearchAttempt.NotFound

        val sharedFolders = sharedItems.mapNotNull { it.toSharedDriveItemOrNull() }
        val directSocFolder = sharedFolders.findSocFolder()
        val socFolder = directSocFolder ?: findSocFolderInsideSharedFolders(accessToken, sharedFolders)
            ?: return ScaleSearchAttempt.NotFound

        Log.d(LogTag, "Método sharedWithMe SOC driveId=${socFolder.driveId} itemId=${socFolder.itemId} name=${socFolder.name}")
        return filesInSocFolder(accessToken, socFolder, "sharedWithMe").toAttempt(folderFound = true)
    }

    private fun searchShareLinkSocScaleFiles(accessToken: String): ScaleSearchAttempt {
        val shareId = SharedSocFolderUrl.toGraphShareId()
        val url = "https://graph.microsoft.com/v1.0/shares/$shareId/driveItem"
        return try {
            val item = JSONObject(get(url, accessToken, "shareLink"))
            Log.d(LogTag, "Método shareLink item retornado name=${item.optString("name")}")
            val folder = item.toDriveItemOrNull(defaultDriveId = null)
                ?: return ScaleSearchAttempt.NotFound
            Log.d(LogTag, "Método shareLink SOC driveId=${folder.driveId} itemId=${folder.itemId} name=${folder.name}")
            filesInSocFolder(accessToken, folder, "shareLink", ShareLinkSuccessMessage).toAttempt(folderFound = true)
        } catch (error: MicrosoftGraphException) {
            Log.e(LogTag, "Método shareLink falhou status=${error.statusCode}", error)
            if (error.isShareLinkAccessFailure()) ScaleSearchAttempt.ShareLinkAccessFailure else ScaleSearchAttempt.NotFound
        }
    }

    private fun searchKnownSocPathFiles(accessToken: String): ScaleSearchAttempt {
        val url = "https://graph.microsoft.com/v1.0/users/$KnownSocOwnerUser/drive/root:/$KnownSocFolderPath:/children"
        return searchFixedPathChildren(accessToken, url, "known path")
    }

    private fun searchKnownSocDocumentsPathFiles(accessToken: String): ScaleSearchAttempt {
        val url = "https://graph.microsoft.com/v1.0/users/$KnownSocOwnerUser/drive/root:/$KnownSocDocumentsFolderPath:/children"
        return searchFixedPathChildren(accessToken, url, "known path Documents")
    }

    private fun searchFixedPathChildren(accessToken: String, url: String, method: String): ScaleSearchAttempt {
        return try {
            val files = scaleFilesFromChildren(url, accessToken, method)
            files.toAttempt(folderFound = true)
        } catch (error: MicrosoftGraphException) {
            Log.e(LogTag, "Método $method falhou status=${error.statusCode}", error)
            when (error.statusCode) {
                HttpURLConnection.HTTP_FORBIDDEN -> ScaleSearchAttempt.FixedPathForbidden
                HttpURLConnection.HTTP_NOT_FOUND -> ScaleSearchAttempt.FixedPathNotFound
                HttpURLConnection.HTTP_UNAUTHORIZED -> ScaleSearchAttempt.PermissionFailure
                else -> ScaleSearchAttempt.NotFound
            }
        }
    }

    private fun searchChildrenPath(
        accessToken: String,
        url: String,
        method: String,
        folderFound: Boolean,
        importSuccessMessage: String? = null,
        emptyResult: ScaleSearchAttempt? = null,
        notFoundResult: ScaleSearchAttempt = ScaleSearchAttempt.NotFound
    ): ScaleSearchAttempt {
        return try {
            val files = scaleFilesFromChildren(url, accessToken, method, importSuccessMessage)
            if (files.isEmpty() && emptyResult != null) emptyResult else files.toAttempt(folderFound = folderFound)
        } catch (error: MicrosoftGraphException) {
            Log.e(LogTag, "Método $method falhou status=${error.statusCode}", error)
            when {
                error.statusCode == HttpURLConnection.HTTP_NOT_FOUND -> notFoundResult
                error.isPermissionFailure() -> ScaleSearchAttempt.PermissionFailure
                else -> ScaleSearchAttempt.NotFound
            }
        }
    }

    private fun scaleFilesFromChildren(
        url: String,
        accessToken: String,
        method: String,
        importSuccessMessage: String? = null
    ): List<GraphDriveFile> {
        val files = getPagedObjects(url, accessToken, method)
            .map { it.toDriveFile(importSuccessMessage = importSuccessMessage) }
            .filter { it.isScaleWorkbook && it.name.startsWith(ScaleFilePrefix, ignoreCase = true) }
            .sortedForScaleSuggestion()
        Log.d(LogTag, "Método $method arquivos candidatos=${files.map { it.name }}")
        return files
    }

    private fun fetchSharedWithMeItems(accessToken: String): List<JSONObject> {
        val items = mutableListOf<JSONObject>()
        var authError: MicrosoftGraphException? = null

        sharedWithMeUrls.forEach { url ->
            try {
                items += getPagedObjects(url, accessToken, "sharedWithMe")
            } catch (error: MicrosoftGraphException) {
                if (error.isPermissionFailure()) {
                    authError = error
                } else {
                    Log.e(LogTag, "Método sharedWithMe falhou url=$url", error)
                }
            }
        }

        if (items.isEmpty()) authError?.let { throw it }

        return items
            .distinctBy { item -> item.sharedItemKey() }
            .also { logItems("sharedWithMe", it) }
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

            val children = runCatching { listChildren(accessToken, folder, "sharedWithMe depth=$depth") }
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

    private fun filesInSocFolder(
        accessToken: String,
        folder: SharedDriveItem,
        method: String,
        importSuccessMessage: String? = null
    ): List<GraphDriveFile> {
        val children = listChildren(accessToken, folder, method)
        val files = children
            .map { it.toDriveFile(defaultDriveId = folder.driveId, importSuccessMessage = importSuccessMessage) }
            .filter { it.isScaleWorkbook && it.name.startsWith(ScaleFilePrefix, ignoreCase = true) }
            .sortedForScaleSuggestion()
        Log.d(LogTag, "Método $method arquivos encontrados=${files.map { it.name }}")
        return files
    }

    private fun listChildren(accessToken: String, folder: SharedDriveItem, method: String): List<JSONObject> {
        val url = "https://graph.microsoft.com/v1.0/drives/${folder.driveId}/items/${folder.itemId}/children"
        Log.d(LogTag, "Método $method listando children driveId=${folder.driveId} itemId=${folder.itemId}")
        return getPagedObjects(url, accessToken, "$method children")
    }

    private fun getPagedObjects(startUrl: String, accessToken: String, method: String): List<JSONObject> {
        val items = mutableListOf<JSONObject>()
        var url: String? = startUrl
        while (url != null) {
            val json = JSONObject(get(url, accessToken, method))
            val values = json.optJSONArray("value")
            if (values != null) {
                repeat(values.length()) { index -> items += values.getJSONObject(index) }
            }
            url = json.optString("@odata.nextLink").takeIf { it.isNotBlank() }
        }
        logItems(method, items)
        return items
    }

    private fun get(url: String, accessToken: String, method: String = "GET"): String {
        Log.d(LogTag, "Método $method Graph GET $url")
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
            if (connection.responseCode !in 200..299) {
                Log.e(LogTag, "Método $method falhou HTTP ${connection.responseCode} body=${body.summarizeBody()}")
                throw MicrosoftGraphException(connection.responseCode, body)
            }
            Log.d(LogTag, "Método $method HTTP ${connection.responseCode}")
            body
        } finally {
            connection.disconnect()
        }
    }

    private fun JSONObject.toDriveFile(defaultDriveId: String? = null, importSuccessMessage: String? = null): GraphDriveFile {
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
            isFile = has("file") && !has("folder"),
            importSuccessMessage = importSuccessMessage
        )
    }

    private fun JSONObject.toSharedDriveItemOrNull(): SharedDriveItem? {
        val remote = optJSONObject("remoteItem") ?: this
        val folder = remote.toDriveItemOrNull(defaultDriveId = null, fallbackName = optString("name")) ?: return null
        return folder.takeIf { matchesSocFolder(item = this, remote = remote, folder = folder) }
    }

    private fun JSONObject.toDriveItemOrNull(defaultDriveId: String?, fallbackName: String? = null): SharedDriveItem? {
        val parent = optJSONObject("parentReference")
        val driveId = parent?.optString("driveId")?.takeIf { it.isNotBlank() } ?: defaultDriveId ?: return null
        val itemId = optString("id").takeIf { it.isNotBlank() } ?: return null
        val name = optString("name").takeIf { it.isNotBlank() } ?: fallbackName?.takeIf { it.isNotBlank() } ?: return null
        val isFolder = has("folder")
        return SharedDriveItem(name = name, driveId = driveId, itemId = itemId).takeIf { isFolder }
    }

    private fun matchesSocFolder(item: JSONObject, remote: JSONObject, folder: SharedDriveItem): Boolean {
        val itemName = item.optString("name")
        val remoteName = remote.optString("name")
        val itemWebUrl = item.optString("webUrl")
        val remoteWebUrl = remote.optString("webUrl")
        val itemPath = item.optJSONObject("parentReference")?.optString("path").orEmpty()
        val remotePath = remote.optJSONObject("parentReference")?.optString("path").orEmpty()
        return folder.name.isSocNameOrContainer() ||
            itemName.isSocNameOrContainer() ||
            remoteName.isSocNameOrContainer() ||
            itemWebUrl.pointsToKnownSocFolder() ||
            remoteWebUrl.pointsToKnownSocFolder() ||
            itemPath.pointsToKnownSocParent() ||
            remotePath.pointsToKnownSocParent()
    }

    private fun List<SharedDriveItem>.findSocFolder(): SharedDriveItem? {
        return sortedWith(
            compareByDescending<SharedDriveItem> { it.name.equals(SharedFolderName, ignoreCase = false) }
                .thenByDescending { it.name.equals(SharedFolderName, ignoreCase = true) }
                .thenBy { it.name.length }
        ).firstOrNull { item -> item.name.isSocNameOrContainer() }
    }

    private fun List<GraphDriveFile>.sortedForScaleSuggestion(): List<GraphDriveFile> {
        return sortedWith(compareByDescending<GraphDriveFile> { it.lastModified ?: Instant.EPOCH }.thenBy { it.name.lowercase() })
    }

    private fun List<GraphDriveFile>.toAttempt(folderFound: Boolean): ScaleSearchAttempt {
        return when {
            isNotEmpty() -> ScaleSearchAttempt.FilesFound(this)
            folderFound -> ScaleSearchAttempt.FolderFoundWithoutFiles
            else -> ScaleSearchAttempt.NotFound
        }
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

    private fun logItems(method: String, items: List<JSONObject>) {
        Log.d(LogTag, "Método $method retornou ${items.size} item(ns): ${items.map { it.optString("name") }}")
    }

    private fun String.toGraphShareId(): String {
        val encoded = Base64.encodeToString(toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        return "u!$encoded"
    }

    private fun String.isSocNameOrContainer(): Boolean {
        return equals(SharedFolderName, ignoreCase = true) || contains(SharedFolderName, ignoreCase = true)
    }

    private fun String.pointsToKnownSocFolder(): Boolean {
        val normalized = replace("%2F", "/", ignoreCase = true)
            .replace("%5F", "_", ignoreCase = true)
            .lowercase()
        return normalized.contains(KnownSocFolderPath.lowercase()) || normalized.contains(KnownSocEncodedPathHint.lowercase())
    }

    private fun String.pointsToKnownSocParent(): Boolean {
        val normalized = replace("%2F", "/", ignoreCase = true)
            .replace("%5F", "_", ignoreCase = true)
            .lowercase()
        return normalized.contains("dio/gedsi/cosi") || normalized.contains("dio%2fgedsi%2fcosi")
    }

    private fun Throwable.isPermissionFailure(): Boolean {
        return this is MicrosoftGraphException && (statusCode == HttpURLConnection.HTTP_FORBIDDEN || statusCode == HttpURLConnection.HTTP_UNAUTHORIZED)
    }

    private fun Throwable.isShareLinkAccessFailure(): Boolean {
        return this is MicrosoftGraphException && (statusCode == HttpURLConnection.HTTP_FORBIDDEN || statusCode == HttpURLConnection.HTTP_NOT_FOUND)
    }

    private fun String.summarizeBody(): String {
        return replace(Regex("\\s+"), " ").take(500)
    }

    private fun File.firstBytesHex(): String {
        return inputStream().use { input ->
            val buffer = ByteArray(8)
            val read = input.read(buffer)
            if (read <= 0) "" else buffer.take(read).joinToString(" ") { byte -> "%02X".format(byte) }
        }
    }

    private sealed interface ScaleSearchAttempt {
        data class FilesFound(val files: List<GraphDriveFile>) : ScaleSearchAttempt
        data object OfficialSiteAccessFailure : ScaleSearchAttempt
        data object OfficialPermissionFailure : ScaleSearchAttempt
        data object OfficialFolderMissing : ScaleSearchAttempt
        data object OfficialFolderFoundWithoutFiles : ScaleSearchAttempt
        data object EscalaFolderFoundWithoutFiles : ScaleSearchAttempt
        data object EscalaFolderMissing : ScaleSearchAttempt
        data object FolderFoundWithoutFiles : ScaleSearchAttempt
        data object PermissionFailure : ScaleSearchAttempt
        data object FixedPathForbidden : ScaleSearchAttempt
        data object FixedPathNotFound : ScaleSearchAttempt
        data object ShareLinkAccessFailure : ScaleSearchAttempt
        data object NotFound : ScaleSearchAttempt
    }

    private data class SharedDriveItem(
        val name: String,
        val driveId: String,
        val itemId: String
    )

    private class MicrosoftGraphException(val statusCode: Int, body: String) : RuntimeException("Microsoft Graph retornou $statusCode. ${body.replace(Regex("\\s+"), " ").take(500)}")

    private companion object {
        const val LogTag = "EscalaSOCGraph"
        const val ScaleFilePrefix = "Escala-SOC-Controle"
        const val SharedFolderName = "SOC"
        const val OfficialSharePointHost = "icipr.sharepoint.com"
        const val OfficialSharePointSitePath = "sites/EscalaSOC-Escalas"
        const val KnownSocOwnerUser = "driveici@ici.tec.br"
        const val KnownSocFolderPath = "DIO/GEDSI/COSI/SOC"
        const val KnownSocDocumentsFolderPath = "Documents/DIO/GEDSI/COSI/SOC"
        const val KnownSocEncodedPathHint = "DIO%2FGEDSI%2FCOSI%2FSOC"
        const val SharedSocFolderUrl = "https://icipr-my.sharepoint.com/shared?id=%2Fpersonal%2Fdriveici%5Fici%5Ftec%5Fbr%2FDocuments%2FDIO%2FGEDSI%2FCOSI%2FSOC&listurl=%2Fpersonal%2Fdriveici%5Fici%5Ftec%5Fbr%2FDocuments"
        const val OfficialSharePointSuccessMessage = "Escala importada com sucesso do SharePoint oficial."
        const val OfficialSharePointUnavailableMessage = "Não foi possível acessar o SharePoint oficial. Verifique se você faz parte do canal privado Escalas."
        const val OfficialSharePointFolderMissingMessage = "Pasta Escalas não encontrada no SharePoint oficial."
        const val OfficialSharePointNoScaleMessage = "Pasta Escalas encontrada, mas nenhum arquivo Escala-SOC-Controle .xls/.xlsx foi localizado."
        const val OfficialSharePointPermissionMessage = "Sem permissão Graph para acessar o SharePoint oficial. Peça ao administrador para aprovar Files.Read.All/Sites.Read.All para o app Escala SOC."
        const val OneDriveSuccessMessage = "Escala importada com sucesso do OneDrive."
        const val EscalaFolderMissingMessage = "Não encontrei OneDrive > Escala. Crie essa pasta ou use Escolher arquivo."
        const val EscalaFolderNoScaleMessage = "Pasta OneDrive > Escala encontrada, mas nenhum arquivo Escala-SOC-Controle .xls/.xlsx foi localizado."
        const val SharedFolderMissingMessage = "Não encontrei a escala automaticamente. Use Escolher arquivo ou coloque o arquivo em OneDrive > Escala."
        const val SharedFolderNoScaleMessage = "Pasta SOC encontrada, mas nenhum arquivo Escala-SOC-Controle .xls/.xlsx foi localizado."
        const val SharedPermissionMessage = "Não foi possível acessar automaticamente a pasta SOC. Use Escolher arquivo ou solicite permissão ao administrador."
        const val FixedPathForbiddenMessage = "Não foi possível acessar automaticamente a pasta SOC. Use Escolher arquivo ou solicite permissão ao administrador."
        const val FixedPathNotFoundMessage = "Pasta SOC não encontrada pelo caminho automático. Use Escolher arquivo."
        const val ShareLinkAccessFailureMessage = "Não foi possível acessar o link compartilhado automaticamente. Use Escolher arquivo ou copie a escala para OneDrive > Escala."
        const val ShareLinkSuccessMessage = "Escala importada com sucesso do OneDrive/SharePoint."
        const val MaxSharedFolderSearchDepth = 2
        val sharedWithMeUrls = listOf(
            "https://graph.microsoft.com/v1.0/me/drive/sharedWithMe"
        )
    }
}
