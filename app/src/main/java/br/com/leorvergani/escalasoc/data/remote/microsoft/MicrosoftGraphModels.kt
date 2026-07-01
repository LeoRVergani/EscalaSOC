package br.com.leorvergani.escalasoc.data.remote.microsoft

import java.time.Instant

data class MicrosoftAccountInfo(
    val displayName: String?,
    val username: String?
) {
    val label: String get() = displayName?.takeIf { it.isNotBlank() } ?: username.orEmpty()
}

data class GraphDriveFile(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val lastModified: Instant?,
    val webUrl: String?,
    val driveId: String?,
    val parentId: String?,
    val path: String?,
    val isFile: Boolean,
    val importSuccessMessage: String? = null
) {
    val extension: String get() = name.substringAfterLast('.', "xls")
    val isScaleWorkbook: Boolean
        get() = isFile && (name.endsWith(".xls", true) || name.endsWith(".xlsx", true))
}

data class OneDriveScaleSearchResult(
    val files: List<GraphDriveFile>,
    val message: String
)

sealed interface OneDriveConnectionState {
    data object NotConfigured : OneDriveConnectionState
    data object Disconnected : OneDriveConnectionState
    data object Connecting : OneDriveConnectionState
    data class Connected(val account: MicrosoftAccountInfo) : OneDriveConnectionState
    data class Error(val message: String) : OneDriveConnectionState
}
