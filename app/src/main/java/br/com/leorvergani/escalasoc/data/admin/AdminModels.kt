package br.com.leorvergani.escalasoc.data.admin

import java.io.File

data class AdminOneDriveImportResult(
    val success: Boolean,
    val message: String,
    val currentMonthFound: Boolean,
    val previousMonthFound: Boolean,
    val selectedFileName: String?,
    val preparedDropboxFile: File?,
    val lastSearchLabel: String
)

data class AdminDropboxStatus(
    val connected: Boolean,
    val lastPublicationLabel: String?
)
