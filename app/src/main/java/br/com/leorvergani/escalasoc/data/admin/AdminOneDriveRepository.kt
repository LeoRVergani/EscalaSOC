package br.com.leorvergani.escalasoc.data.admin

import android.content.Context
import android.util.Base64
import android.util.Log
import br.com.leorvergani.escalasoc.data.parser.ScaleWorkbookParser
import br.com.leorvergani.escalasoc.data.session.ScaleSessionCoordinator
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class AdminOneDriveRepository(context: Context) {
    private val appContext = context.applicationContext
    private val parser = ScaleWorkbookParser()
    private val coordinator = ScaleSessionCoordinator(appContext)
    private val state = AdminStateStorage(appContext)

    fun importCurrentMonthScale(accessToken: String): AdminOneDriveImportResult {
        Log.d(LogTag, "Início da busca OneDrive ADM")
        val currentMonth = monthName(LocalDate.now().monthValue)
        val previousMonth = monthName(LocalDate.now().minusMonths(1).monthValue)
        val lastSearch = nowLabel()

        val childrenResult = runCatching { listByPath(accessToken) }
            .onSuccess { Log.d(LogTag, "Método usado: path") }
            .getOrElse { pathError ->
                Log.e(LogTag, "Busca por path falhou: ${pathError.message?.summarize()}", pathError)
                runCatching { listBySharedLink(accessToken) }
                    .onSuccess { Log.d(LogTag, "Método usado: shared link") }
                    .getOrElse { sharedError ->
                        Log.e(LogTag, "Busca por shared link falhou: ${sharedError.message?.summarize()}", sharedError)
                        return persistStatus(
                            AdminOneDriveImportResult(false, "Não foi possível acessar a pasta Escala no OneDrive ADM.", false, false, null, null, lastSearch)
                        )
                    }
            }

        val files = childrenResult.files.filter { it.name.endsWith(".xls", ignoreCase = true) && ScaleNameRegex.matches(it.name) }
        Log.d(LogTag, "Quantidade de arquivos encontrados=${files.size}")
        val current = files.firstOrNull { it.month.equals(currentMonth, ignoreCase = true) }
        val previous = files.firstOrNull { it.month.equals(previousMonth, ignoreCase = true) }
        Log.d(LogTag, "Arquivo mês atual encontrado=${current?.name}")
        Log.d(LogTag, "Arquivo mês anterior encontrado=${previous?.name}")

        if (current == null) {
            val message = if (previous != null) {
                "Escala do mês atual não encontrada. Mês anterior disponível: ${previous.name}."
            } else {
                "Não encontrei escala do mês atual nem do mês anterior na pasta Escala."
            }
            return persistStatus(AdminOneDriveImportResult(false, message, false, previous != null, null, null, lastSearch))
        }

        Log.d(LogTag, "Arquivo escolhido=${current.name}")
        val originalFile = File(File(appContext.cacheDir, "admin/onedrive").apply { mkdirs() }, current.name)
        download(accessToken, childrenResult.driveId, current.id, originalFile)
        Log.d(LogTag, "Tamanho baixado=${originalFile.length()}")

        val parsed = parser.parse(originalFile, current.name, "xls")
        val parserOk = parsed.errors.isEmpty() && parsed.days.isNotEmpty()
        Log.d(LogTag, "Sucesso parser=$parserOk erros=${parsed.errors.size} dias=${parsed.days.size}")
        if (!parserOk) {
            originalFile.delete()
            return persistStatus(
                AdminOneDriveImportResult(false, "Arquivo encontrado no OneDrive, mas a escala não pôde ser lida.", true, previous != null, current.name, null, lastSearch)
            )
        }

        coordinator.saveDownloadedScale(originalFile, current.name, "xls")
        val finalFile = File(File(appContext.cacheDir, "admin/dropbox").apply { mkdirs() }, AdminConfig.DROPBOX_PUBLIC_SCALE_FILE_NAME)
        if (finalFile.exists()) finalFile.delete()
        originalFile.inputStream().use { input -> finalFile.outputStream().use { output -> input.copyTo(output) } }
        Log.d(LogTag, "Preparação do arquivo final .xls path=${finalFile.absolutePath} size=${finalFile.length()}")

        return persistStatus(
            AdminOneDriveImportResult(
                success = true,
                message = "Escala do mês atual importada do OneDrive ADM com sucesso.",
                currentMonthFound = true,
                previousMonthFound = previous != null,
                selectedFileName = current.name,
                preparedDropboxFile = finalFile,
                lastSearchLabel = lastSearch
            )
        )
    }

    private fun persistStatus(result: AdminOneDriveImportResult): AdminOneDriveImportResult {
        state.lastOneDriveSearchLabel = result.lastSearchLabel
        state.currentMonthFound = result.currentMonthFound
        state.previousMonthFound = result.previousMonthFound
        state.selectedFileName = result.selectedFileName
        state.preparedDropboxFilePath = result.preparedDropboxFile?.absolutePath
        return result
    }

    private fun listByPath(accessToken: String): ChildrenResult {
        val folder = URLEncoder.encode(AdminConfig.ONEDRIVE_SCALE_FOLDER_PATH, "UTF-8").replace("+", "%20")
        val url = "https://graph.microsoft.com/v1.0/me/drive/root:/$folder:/children"
        return ChildrenResult(driveId = null, files = getPaged(url, accessToken).mapNotNull { it.toAdminFile(null) })
    }

    private fun listBySharedLink(accessToken: String): ChildrenResult {
        val shareId = AdminConfig.ONEDRIVE_SCALE_FOLDER_SHARED_URL.toGraphShareId()
        val item = JSONObject(get("https://graph.microsoft.com/v1.0/shares/$shareId/driveItem", accessToken))
        val parent = item.optJSONObject("parentReference")
        val driveId = parent?.optString("driveId")?.takeIf { it.isNotBlank() } ?: error("Shared folder sem driveId.")
        val itemId = item.optString("id").takeIf { it.isNotBlank() } ?: error("Shared folder sem itemId.")
        val childrenUrl = "https://graph.microsoft.com/v1.0/drives/$driveId/items/$itemId/children"
        return ChildrenResult(driveId = driveId, files = getPaged(childrenUrl, accessToken).mapNotNull { it.toAdminFile(driveId) })
    }

    private fun getPaged(startUrl: String, accessToken: String): List<JSONObject> {
        val items = mutableListOf<JSONObject>()
        var url: String? = startUrl
        while (url != null) {
            val json = JSONObject(get(url, accessToken))
            val values = json.optJSONArray("value")
            if (values != null) repeat(values.length()) { index -> items += values.getJSONObject(index) }
            url = json.optString("@odata.nextLink").takeIf { it.isNotBlank() }
        }
        Log.d(LogTag, "Itens retornados=${items.map { it.optString("name") }}")
        return items
    }

    private fun download(accessToken: String, driveId: String?, itemId: String, target: File) {
        val url = if (driveId != null) {
            "https://graph.microsoft.com/v1.0/drives/$driveId/items/$itemId/content"
        } else {
            "https://graph.microsoft.com/v1.0/me/drive/items/$itemId/content"
        }
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 15000
            readTimeout = 30000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) error("Download OneDrive ADM HTTP $status")
            target.parentFile?.mkdirs()
            connection.inputStream.use { input -> target.outputStream().use { output -> input.copyTo(output) } }
        } finally {
            connection.disconnect()
        }
    }

    private fun get(url: String, accessToken: String): String {
        Log.d(LogTag, "Graph GET $url")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 15000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val status = connection.responseCode
            val body = (if (status in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) error("HTTP $status ${body.summarize()}")
            return body
        } finally {
            connection.disconnect()
        }
    }

    private fun JSONObject.toAdminFile(defaultDriveId: String?): AdminDriveFile? {
        if (!has("file")) return null
        val name = optString("name").takeIf { it.isNotBlank() } ?: return null
        val match = ScaleNameRegex.find(name) ?: return null
        val parent = optJSONObject("parentReference")
        return AdminDriveFile(
            id = optString("id"),
            name = name,
            month = match.groupValues[1],
            driveId = parent?.optString("driveId")?.takeIf { it.isNotBlank() } ?: defaultDriveId
        )
    }

    private fun String.toGraphShareId(): String {
        val encoded = Base64.encodeToString(toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            .trimEnd('=')
            .replace('/', '_')
            .replace('+', '-')
        return "u!$encoded"
    }

    private fun monthName(monthValue: Int): String = MonthNames[monthValue - 1]
    private fun nowLabel(): String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
    private fun String.summarize(): String = replace(Regex("\\s+"), " ").take(300)

    private data class ChildrenResult(val driveId: String?, val files: List<AdminDriveFile>)
    private data class AdminDriveFile(val id: String, val name: String, val month: String, val driveId: String?)

    private companion object {
        const val LogTag = "EscalaSOCAdminOneDrive"
        val ScaleNameRegex = Regex("^Escala-SOC-Controle-(Janeiro|Fevereiro|Mar[cç]o|Abril|Maio|Junho|Julho|Agosto|Setembro|Outubro|Novembro|Dezembro)\\.xls$", RegexOption.IGNORE_CASE)
        val MonthNames = listOf("Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho", "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro")
    }
}
