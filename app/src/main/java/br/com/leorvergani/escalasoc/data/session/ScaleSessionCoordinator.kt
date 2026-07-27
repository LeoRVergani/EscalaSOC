package br.com.leorvergani.escalasoc.data.session

import android.content.Context
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.data.notifications.NotificationScheduler
import br.com.leorvergani.escalasoc.data.parser.ScaleWorkbookParser
import br.com.leorvergani.escalasoc.data.storage.SavedScaleMetadata
import br.com.leorvergani.escalasoc.data.storage.ScaleLocalStorage
import br.com.leorvergani.escalasoc.data.storage.ScalePreferences
import java.io.File

class ScaleSessionCoordinator(context: Context) {
    private val appContext = context.applicationContext
    private val parser = ScaleWorkbookParser()
    private val preferences = ScalePreferences(appContext)
    private val localStorage = ScaleLocalStorage(appContext)
    private val notificationScheduler = NotificationScheduler(appContext)

    fun loadPersistedScale(): ScaleParseResult? {
        val metadata = preferences.load() ?: return null
        val file = localStorage.currentScaleFile(metadata) ?: return null
        val parsed = parser.parse(
            file = file,
            fileName = metadata.originalFileName,
            extension = metadata.extension,
            selectedCollaborator = metadata.selectedCollaborator
        )
        ScaleSession.updateParseResult(
            result = parsed,
            cachePath = file.absolutePath,
            persistedFilePath = file.absolutePath,
            originalFileName = metadata.originalFileName,
            lastImportTimestamp = metadata.importTimestamp,
            fileSizeBytes = metadata.sizeBytes,
            fileExtension = metadata.extension
        )
        LoggedScheduleSyncCoordinator.applyLocalImport(appContext, parsed)
        notificationScheduler.reschedule(parsed)
        return parsed
    }

    /**
     * Retorna `null` sem tocar em [ScaleSession] nem no armazenamento local quando
     * [result] não é uma escala válida (erros de parser, sem dias, sem colaborador
     * ou período) — a escala ativa anterior é preservada nesse caso.
     */
    fun saveImportedScale(
        sourceUri: android.net.Uri,
        result: ScaleParseResult,
        originalFileName: String,
        extension: String
    ): SavedScaleMetadata? {
        if (!result.isValidForActivation()) return null
        val metadata = localStorage.persistFromUri(
            uri = sourceUri,
            originalFileName = originalFileName,
            extension = extension,
            selectedCollaborator = result.selectedCollaborator,
            periodStart = result.periodStart,
            periodEnd = result.periodEnd
        )
        preferences.saveImport(metadata)
        ScaleSession.updateParseResult(
            result = result,
            cachePath = metadata.persistedFilePath,
            persistedFilePath = metadata.persistedFilePath,
            originalFileName = metadata.originalFileName,
            lastImportTimestamp = metadata.importTimestamp,
            fileSizeBytes = metadata.sizeBytes,
            fileExtension = metadata.extension
        )
        LoggedScheduleSyncCoordinator.applyLocalImport(appContext, result)
        notificationScheduler.reschedule(result)
        return metadata
    }

    /** Ver [saveImportedScale] — mesma regra de segurança para a escala baixada do Dropbox. */
    fun saveDownloadedScale(
        downloadedFile: File,
        originalFileName: String,
        extension: String,
        preferredCollaborator: String? = ScaleSession.selectedCollaborator
    ): ScaleParseResult? {
        val parsed = parser.parse(
            file = downloadedFile,
            fileName = originalFileName,
            extension = extension,
            selectedCollaborator = preferredCollaborator
        )
        if (!parsed.isValidForActivation()) return null
        val metadata = localStorage.persistFromFile(
            sourceFile = downloadedFile,
            originalFileName = originalFileName,
            extension = extension,
            selectedCollaborator = parsed.selectedCollaborator,
            periodStart = parsed.periodStart,
            periodEnd = parsed.periodEnd
        )
        preferences.saveImport(metadata)
        ScaleSession.updateParseResult(
            result = parsed,
            cachePath = metadata.persistedFilePath,
            persistedFilePath = metadata.persistedFilePath,
            originalFileName = metadata.originalFileName,
            lastImportTimestamp = metadata.importTimestamp,
            fileSizeBytes = metadata.sizeBytes,
            fileExtension = metadata.extension
        )
        LoggedScheduleSyncCoordinator.applyLocalImport(appContext, parsed)
        notificationScheduler.reschedule(parsed)
        return parsed
    }

    fun selectCollaborator(collaborator: String): ScaleParseResult? {
        val current = ScaleSession.lastParseResult ?: return null
        if (!current.validCollaborators().contains(collaborator)) return current
        val file = currentScaleFile() ?: return current
        val extension = ScaleSession.fileExtension ?: file.extension
        val parsed = parser.parse(
            file = file,
            fileName = ScaleSession.originalFileName ?: current.fileName,
            extension = extension,
            selectedCollaborator = collaborator
        )
        ScaleSession.updateParseResult(parsed)
        preferences.saveSelectedCollaborator(parsed.selectedCollaborator)
        notificationScheduler.reschedule(parsed)
        return parsed
    }

    fun clearLocalScale() {
        localStorage.removeLocalScale()
        preferences.clear()
        notificationScheduler.cancelAll()
        ScaleSession.clear()
    }

    private fun currentScaleFile(): File? {
        val persisted = ScaleSession.persistedFilePath?.let(::File)?.takeIf { it.exists() && it.isFile }
        if (persisted != null) return persisted
        return ScaleSession.cachePath?.let(::File)?.takeIf { it.exists() && it.isFile }
    }

    private fun ScaleParseResult.isValidForActivation(): Boolean {
        return errors.isEmpty() &&
            days.isNotEmpty() &&
            selectedCollaborator != null &&
            periodStart != null &&
            periodEnd != null
    }
}

fun ScaleParseResult.validCollaborators(): List<String> {
    return collaborators
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .filterNot { it in InvalidCollaboratorLabels }
        .distinct()
}

private val InvalidCollaboratorLabels = setOf(
    "DIA/MÊS",
    "Dia Semana",
    "Data",
    "Colaborador",
    "Escalista",
    "Técnico",
    "Analista"
)
