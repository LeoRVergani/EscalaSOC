package br.com.leorvergani.escalasoc.data.parser

data class ExcelWorkbookProbeResult(
    val fileName: String,
    val sheetNames: List<String>,
    val hasEscalistasSheet: Boolean,
    val hasEscalaSheet: Boolean,
    val possibleTechnicians: List<String>,
    val previewRowsBySheet: Map<String, List<List<String>>>,
    val errorMessage: String?
)
