package br.com.leorvergani.escalasoc.data.parser

import org.apache.poi.hssf.usermodel.HSSFWorkbook
import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.ss.usermodel.Workbook
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileInputStream
import java.text.Normalizer
import java.util.Locale

class ExcelWorkbookProbeParser {
    fun probe(
        file: File,
        fileName: String,
        extension: String
    ): ExcelWorkbookProbeResult {
        return try {
            FileInputStream(file).use { input ->
                val workbook = when (extension.lowercase(Locale.ROOT)) {
                    "xls" -> HSSFWorkbook(input)
                    "xlsx" -> try {
                        XSSFWorkbook(input)
                    } catch (_: Throwable) {
                        return errorResult(fileName, "XLSX será suportado em próxima etapa.")
                    }
                    else -> return errorResult(fileName, "Formato inválido. Selecione um arquivo .xls ou .xlsx.")
                }

                workbook.use { openedWorkbook ->
                    val sheetNames = List(openedWorkbook.numberOfSheets) { index -> openedWorkbook.getSheetName(index) }
                    val previewRowsBySheet = readPreviewRows(openedWorkbook)
                    val escalistasSheetName = sheetNames.firstOrNull { it.matchesSheetName("Escalistas") }
                    val escalaSheetName = sheetNames.firstOrNull { it.matchesSheetName("Escala") }
                    val possibleTechnicians = detectPossibleTechnicians(
                        previewRowsBySheet = previewRowsBySheet,
                        escalistasSheetName = escalistasSheetName,
                        escalaSheetName = escalaSheetName
                    )

                    ExcelWorkbookProbeResult(
                        fileName = fileName,
                        sheetNames = sheetNames,
                        hasEscalistasSheet = escalistasSheetName != null,
                        hasEscalaSheet = escalaSheetName != null,
                        possibleTechnicians = possibleTechnicians,
                        previewRowsBySheet = previewRowsBySheet,
                        errorMessage = null
                    )
                }
            }
        } catch (_: Throwable) {
            errorResult(fileName, "Não foi possível analisar a planilha. Verifique se o arquivo não está corrompido ou protegido.")
        }
    }

    private fun readPreviewRows(workbook: Workbook): Map<String, List<List<String>>> {
        val formatter = DataFormatter(Locale.forLanguageTag("pt-BR"))
        return List(workbook.numberOfSheets) { index -> workbook.getSheetAt(index) }
            .associate { sheet ->
                val rows = buildList {
                    val lastRow = minOf(sheet.lastRowNum, MaxRows - 1)
                    for (rowIndex in 0..lastRow) {
                        val row = sheet.getRow(rowIndex)
                        if (row == null) {
                            add(emptyList())
                            continue
                        }

                        val cells = (0 until MaxColumns).map { columnIndex ->
                            row.getCell(columnIndex)?.text(formatter).orEmpty().trim()
                        }.dropLastWhile { it.isBlank() }

                        if (cells.isNotEmpty()) add(cells)
                    }
                }
                sheet.sheetName to rows
            }
    }

    private fun detectPossibleTechnicians(
        previewRowsBySheet: Map<String, List<List<String>>>,
        escalistasSheetName: String?,
        escalaSheetName: String?
    ): List<String> {
        val fromEscalistas = escalistasSheetName
            ?.let { previewRowsBySheet[it].orEmpty() }
            .orEmpty()
            .flatMap { row -> row }
            .mapNotNull(::candidateNameOrNull)
            .distinctBy { it.normalizedKey() }

        if (fromEscalistas.isNotEmpty()) return fromEscalistas.take(MaxTechnicians)

        val frequency = linkedMapOf<String, Int>()
        escalaSheetName
            ?.let { previewRowsBySheet[it].orEmpty() }
            .orEmpty()
            .flatMap { row -> row }
            .mapNotNull(::candidateNameOrNull)
            .forEach { candidate ->
                val normalized = candidate.normalizedKey()
                frequency[normalized] = (frequency[normalized] ?: 0) + 1
            }

        return frequency
            .filterValues { it >= 2 }
            .keys
            .map { normalized ->
                previewRowsBySheet[escalaSheetName].orEmpty()
                    .flatMap { it }
                    .mapNotNull(::candidateNameOrNull)
                    .first { it.normalizedKey() == normalized }
            }
            .distinctBy { it.normalizedKey() }
            .take(MaxTechnicians)
    }

    private fun candidateNameOrNull(value: String): String? {
        val clean = value.trim().replace(Regex("""\s+"""), " ")
        if (clean.length !in 5..60) return null
        if (clean.contains('/')) return null
        if (clean.any { it.isDigit() }) return null
        if (!clean.any { it.isLetter() }) return null
        if (clean.split(' ').size < 2) return null

        val normalized = clean.normalizedKey()
        val blocked = listOf(
            "nome", "escala", "turno", "data", "diames", "diasemana", "colaborador", "escalista",
            "folga", "manha", "tarde", "noite", "horario", "entrada", "saida", "matricula",
            "funcionario", "analista", "tecnico"
        )
        if (blocked.any { normalized == it || normalized.startsWith("$it ") }) return null

        return clean
    }

    private fun Cell.text(formatter: DataFormatter): String {
        return formatter.formatCellValue(this)
    }

    private fun String.matchesSheetName(expected: String): Boolean {
        return normalizedKey() == expected.normalizedKey()
    }

    private fun String.normalizedKey(): String {
        val withoutAccents = Normalizer.normalize(this, Normalizer.Form.NFD)
            .replace(Regex("""\p{Mn}+"""), "")
        return withoutAccents.lowercase(Locale.ROOT).trim().replace(Regex("""\s+"""), " ")
    }

    private fun errorResult(fileName: String, message: String): ExcelWorkbookProbeResult {
        return ExcelWorkbookProbeResult(
            fileName = fileName,
            sheetNames = emptyList(),
            hasEscalistasSheet = false,
            hasEscalaSheet = false,
            possibleTechnicians = emptyList(),
            previewRowsBySheet = emptyMap(),
            errorMessage = message
        )
    }

    private companion object {
        const val MaxRows = 20
        const val MaxColumns = 20
        const val MaxTechnicians = 24
    }
}
