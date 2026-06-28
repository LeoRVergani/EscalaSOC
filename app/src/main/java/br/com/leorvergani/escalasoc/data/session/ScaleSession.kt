package br.com.leorvergani.escalasoc.data.session

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.data.storage.SavedScaleMetadata
import br.com.leorvergani.escalasoc.domain.model.ShiftDay

object ScaleSession {
    var lastParseResult by mutableStateOf<ScaleParseResult?>(null)
    var selectedCollaborator by mutableStateOf<String?>(null)
    var cachePath by mutableStateOf<String?>(null)
    var persistedFilePath by mutableStateOf<String?>(null)
    var originalFileName by mutableStateOf<String?>(null)
    var lastImportTimestamp by mutableStateOf<Long?>(null)
    var fileSizeBytes by mutableStateOf<Long?>(null)
    var fileExtension by mutableStateOf<String?>(null)

    val selectedDays: List<ShiftDay>
        get() = lastParseResult?.days.orEmpty()

    val selectedCollaboratorInitials: String
        get() = selectedCollaborator?.initials().orEmpty().ifBlank { "AS" }

    fun updateParseResult(
        result: ScaleParseResult,
        cachePath: String? = this.cachePath,
        persistedFilePath: String? = this.persistedFilePath,
        originalFileName: String? = this.originalFileName,
        lastImportTimestamp: Long? = this.lastImportTimestamp,
        fileSizeBytes: Long? = this.fileSizeBytes,
        fileExtension: String? = this.fileExtension
    ) {
        lastParseResult = result
        selectedCollaborator = result.selectedCollaborator
        this.cachePath = cachePath
        this.persistedFilePath = persistedFilePath
        this.originalFileName = originalFileName ?: result.fileName
        this.lastImportTimestamp = lastImportTimestamp
        this.fileSizeBytes = fileSizeBytes
        this.fileExtension = fileExtension
    }

    fun updateStorageMetadata(metadata: SavedScaleMetadata) {
        persistedFilePath = metadata.persistedFilePath
        originalFileName = metadata.originalFileName
        lastImportTimestamp = metadata.importTimestamp
        fileSizeBytes = metadata.sizeBytes
        fileExtension = metadata.extension
        selectedCollaborator = metadata.selectedCollaborator ?: selectedCollaborator
    }

    fun clear() {
        lastParseResult = null
        selectedCollaborator = null
        cachePath = null
        persistedFilePath = null
        originalFileName = null
        lastImportTimestamp = null
        fileSizeBytes = null
        fileExtension = null
    }

    private fun String.initials(): String {
        val clean = trim()
        if (clean.isBlank()) return "AS"
        val parts = clean.split('.', '_', '-', ' ').filter { it.isNotBlank() }
        return if (parts.size >= 2) {
            parts.take(2).joinToString("") { it.first().uppercaseChar().toString() }
        } else {
            clean.take(2).uppercase()
        }
    }
}
