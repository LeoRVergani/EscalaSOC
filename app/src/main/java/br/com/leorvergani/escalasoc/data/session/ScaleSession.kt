package br.com.leorvergani.escalasoc.data.session

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.domain.model.ShiftDay

object ScaleSession {
    var lastParseResult by mutableStateOf<ScaleParseResult?>(null)
    var selectedCollaborator by mutableStateOf<String?>(null)
    var cachePath by mutableStateOf<String?>(null)
    var fileSizeBytes by mutableStateOf<Long?>(null)
    var fileExtension by mutableStateOf<String?>(null)

    val selectedDays: List<ShiftDay>
        get() = lastParseResult?.days.orEmpty()

    val selectedCollaboratorInitials: String
        get() = selectedCollaborator?.initials().orEmpty().ifBlank { "AS" }

    fun updateParseResult(
        result: ScaleParseResult,
        cachePath: String? = this.cachePath,
        fileSizeBytes: Long? = this.fileSizeBytes,
        fileExtension: String? = this.fileExtension
    ) {
        lastParseResult = result
        selectedCollaborator = result.selectedCollaborator
        this.cachePath = cachePath
        this.fileSizeBytes = fileSizeBytes
        this.fileExtension = fileExtension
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
