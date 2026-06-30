package br.com.leorvergani.escalasoc.data.storage

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.Locale

class ScaleLocalStorage(private val context: Context) {
    private val scalesDir: File
        get() = File(context.filesDir, ScalesDirectoryName).apply { mkdirs() }

    fun persistFromUri(
        uri: Uri,
        originalFileName: String,
        extension: String,
        selectedCollaborator: String?,
        periodStart: java.time.LocalDate?,
        periodEnd: java.time.LocalDate?
    ): SavedScaleMetadata {
        clearScaleFiles()
        val safeExtension = extension.lowercase(Locale.ROOT).ifBlank { originalFileName.substringAfterLast('.', "xls") }
        val target = File(scalesDir, "${CurrentScaleBaseName}.${safeExtension}")
        val sizeBytes = context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: 0L

        return SavedScaleMetadata(
            originalFileName = originalFileName,
            sizeBytes = sizeBytes,
            extension = safeExtension,
            importTimestamp = System.currentTimeMillis(),
            persistedFilePath = target.absolutePath,
            periodStart = periodStart,
            periodEnd = periodEnd,
            selectedCollaborator = selectedCollaborator
        )
    }

    fun persistFromFile(
        sourceFile: File,
        originalFileName: String,
        extension: String,
        selectedCollaborator: String?,
        periodStart: java.time.LocalDate?,
        periodEnd: java.time.LocalDate?
    ): SavedScaleMetadata {
        clearScaleFiles()
        val safeExtension = extension.lowercase(Locale.ROOT).ifBlank { originalFileName.substringAfterLast('.', "xls") }
        val target = File(scalesDir, "${CurrentScaleBaseName}.${safeExtension}")
        val sizeBytes = sourceFile.inputStream().use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        return SavedScaleMetadata(
            originalFileName = originalFileName,
            sizeBytes = sizeBytes,
            extension = safeExtension,
            importTimestamp = System.currentTimeMillis(),
            persistedFilePath = target.absolutePath,
            periodStart = periodStart,
            periodEnd = periodEnd,
            selectedCollaborator = selectedCollaborator
        )
    }

    fun currentScaleFile(metadata: SavedScaleMetadata?): File? {
        val path = metadata?.persistedFilePath ?: return null
        return File(path).takeIf { it.exists() && it.isFile }
    }

    fun removeLocalScale() {
        clearScaleFiles()
    }

    private fun clearScaleFiles() {
        scalesDir.listFiles()?.forEach { file ->
            if (file.isFile) file.delete()
        }
    }

    private companion object {
        const val ScalesDirectoryName = "scales"
        const val CurrentScaleBaseName = "current_scale"
    }
}
