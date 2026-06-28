package br.com.leorvergani.escalasoc.data.storage

import android.content.Context
import java.time.LocalDate

class ScalePreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PreferencesName, Context.MODE_PRIVATE)

    fun load(): SavedScaleMetadata? {
        val originalFileName = prefs.getString(KeyOriginalFileName, null)?.takeIf { it.isNotBlank() } ?: return null
        val persistedFilePath = prefs.getString(KeyPersistedFilePath, null)?.takeIf { it.isNotBlank() } ?: return null
        return SavedScaleMetadata(
            originalFileName = originalFileName,
            sizeBytes = prefs.getLong(KeySizeBytes, 0L),
            extension = prefs.getString(KeyExtension, null).orEmpty(),
            importTimestamp = prefs.getLong(KeyImportTimestamp, 0L),
            persistedFilePath = persistedFilePath,
            periodStart = prefs.getString(KeyPeriodStart, null)?.toLocalDateOrNull(),
            periodEnd = prefs.getString(KeyPeriodEnd, null)?.toLocalDateOrNull(),
            selectedCollaborator = prefs.getString(KeySelectedCollaborator, null)
        )
    }

    fun saveImport(metadata: SavedScaleMetadata) {
        prefs.edit()
            .putString(KeyOriginalFileName, metadata.originalFileName)
            .putLong(KeySizeBytes, metadata.sizeBytes)
            .putString(KeyExtension, metadata.extension)
            .putLong(KeyImportTimestamp, metadata.importTimestamp)
            .putString(KeyPersistedFilePath, metadata.persistedFilePath)
            .putString(KeyPeriodStart, metadata.periodStart?.toString())
            .putString(KeyPeriodEnd, metadata.periodEnd?.toString())
            .putString(KeySelectedCollaborator, metadata.selectedCollaborator)
            .apply()
    }

    fun saveSelectedCollaborator(collaborator: String?) {
        prefs.edit().putString(KeySelectedCollaborator, collaborator).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private fun String.toLocalDateOrNull(): LocalDate? {
        return runCatching { LocalDate.parse(this) }.getOrNull()
    }

    private companion object {
        const val PreferencesName = "scale_preferences"
        const val KeyOriginalFileName = "original_file_name"
        const val KeySizeBytes = "size_bytes"
        const val KeyExtension = "extension"
        const val KeyImportTimestamp = "import_timestamp"
        const val KeyPersistedFilePath = "persisted_file_path"
        const val KeyPeriodStart = "period_start"
        const val KeyPeriodEnd = "period_end"
        const val KeySelectedCollaborator = "selected_collaborator"
    }
}

data class SavedScaleMetadata(
    val originalFileName: String,
    val sizeBytes: Long,
    val extension: String,
    val importTimestamp: Long,
    val persistedFilePath: String,
    val periodStart: LocalDate?,
    val periodEnd: LocalDate?,
    val selectedCollaborator: String?
)
