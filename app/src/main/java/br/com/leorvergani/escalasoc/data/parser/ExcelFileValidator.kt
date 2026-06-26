package br.com.leorvergani.escalasoc.data.parser

import java.util.Locale

object ExcelFileValidator {
    const val MaxFileSizeBytes: Long = 20L * 1024L * 1024L

    private val allowedExtensions = setOf("xls", "xlsx")

    fun validateFileName(fileName: String): ValidationResult {
        val extension = extensionFrom(fileName)
        return when {
            extension == null -> ValidationResult.Invalid("Selecione um arquivo .xls ou .xlsx.")
            extension !in allowedExtensions -> ValidationResult.Invalid("Formato inválido. Use um arquivo .xls ou .xlsx.")
            else -> ValidationResult.Valid(extension)
        }
    }

    fun validateSize(sizeBytes: Long): ValidationResult {
        return when {
            sizeBytes <= 0L -> ValidationResult.Invalid("O arquivo selecionado está vazio.")
            sizeBytes > MaxFileSizeBytes -> ValidationResult.Invalid("O arquivo é maior que 20 MB.")
            else -> ValidationResult.Valid(extension = null)
        }
    }

    fun cacheFileNameFor(extension: String): String {
        return "escala_importada.$extension"
    }

    private fun extensionFrom(fileName: String): String? {
        return fileName.substringAfterLast('.', missingDelimiterValue = "")
            .lowercase(Locale.ROOT)
            .takeIf { it.isNotBlank() }
    }
}

sealed interface ValidationResult {
    data class Valid(val extension: String?) : ValidationResult
    data class Invalid(val message: String) : ValidationResult
}
