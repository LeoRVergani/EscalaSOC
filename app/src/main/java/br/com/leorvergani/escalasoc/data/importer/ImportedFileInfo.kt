package br.com.leorvergani.escalasoc.data.importer

data class ImportedFileInfo(
    val fileName: String,
    val sizeBytes: Long,
    val cachePath: String,
    val extension: String
)
