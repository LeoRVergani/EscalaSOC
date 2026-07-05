package br.com.leorvergani.escalasoc.data.parser

import br.com.leorvergani.escalasoc.domain.model.PlantaoData
import br.com.leorvergani.escalasoc.domain.model.PlantaoShift
import org.apache.poi.hssf.usermodel.HSSFWorkbook
import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.ss.usermodel.DateUtil
import org.apache.poi.ss.usermodel.Row
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileInputStream
import java.text.Normalizer
import java.time.LocalDateTime
import java.util.Locale

/**
 * Parser do relatório Plantão COSI. Totalmente separado do [ScaleWorkbookParser]:
 * o Plantão trabalha com intervalos de data/hora, não com dias da escala 6x1.
 */
class PlantaoWorkbookParser {

    fun parse(file: File, extension: String, source: String): PlantaoData {
        val warnings = mutableListOf<String>()
        val shifts = mutableListOf<PlantaoShift>()
        val formatter = DataFormatter(Locale.forLanguageTag("pt-BR"))

        FileInputStream(file).use { input ->
            val workbook = when (extension.lowercase(Locale.ROOT)) {
                "xls" -> HSSFWorkbook(input)
                "xlsx" -> XSSFWorkbook(input)
                else -> throw IllegalArgumentException("Formato inválido. Selecione um arquivo .xls ou .xlsx.")
            }

            workbook.use { openedWorkbook ->
                for (sheetIndex in 0 until openedWorkbook.numberOfSheets) {
                    val sheet = openedWorkbook.getSheetAt(sheetIndex)
                    val header = sheet.findHeaderIndexes(formatter) ?: continue

                    for (rowIndex in (header.rowNum + 1)..sheet.lastRowNum) {
                        val row = sheet.getRow(rowIndex) ?: continue
                        val lineNumber = rowIndex + 1

                        val plantonista = row.getCell(header.nameColumn)?.text(formatter)?.trim()?.replace(Regex("""\s+"""), " ").orEmpty()
                        val start = row.getCell(header.startColumn)?.parseDateTimeValue(formatter)
                        val end = row.getCell(header.endColumn)?.parseDateTimeValue(formatter)

                        if (plantonista.isBlank() && start == null && end == null) continue

                        if (plantonista.isBlank() || start == null || end == null) {
                            warnings += "Linha $lineNumber: plantão incompleto ignorado."
                            continue
                        }

                        if (end <= start) {
                            warnings += "Linha $lineNumber: data final menor ou igual à inicial."
                            continue
                        }

                        val durationHours = java.time.Duration.between(start, end).toMinutes() / 60.0
                        shifts += PlantaoShift(
                            id = "${plantonista.normalizedKey()}:$start:$end",
                            plantonista = plantonista,
                            startDateTime = start,
                            endDateTime = end,
                            durationHours = Math.round(durationHours * 100) / 100.0,
                            source = sheet.sheetName
                        )
                    }
                }
            }
        }

        val ordered = shifts.sortedWith(compareBy<PlantaoShift> { it.startDateTime }.thenBy { it.plantonista.lowercase(Locale.forLanguageTag("pt-BR")) })
        if (ordered.isEmpty()) {
            throw IllegalStateException("Não encontrei plantões no formato esperado: Plantonista Segurança, Data Inicio e Data Fim.")
        }

        return PlantaoData(
            shifts = ordered,
            startDateTime = ordered.first().startDateTime,
            endDateTime = ordered.last().endDateTime,
            importDateTime = LocalDateTime.now(),
            source = source,
            warnings = warnings
        )
    }

    private data class HeaderIndexes(val rowNum: Int, val nameColumn: Int, val startColumn: Int, val endColumn: Int)

    private fun Sheet.findHeaderIndexes(formatter: DataFormatter): HeaderIndexes? {
        for (rowIndex in 0..lastRowNum) {
            val row = getRow(rowIndex) ?: continue
            var nameColumn = -1
            var startColumn = -1
            var endColumn = -1

            for (columnIndex in 0..row.lastCellNum.coerceAtLeast(0)) {
                val normalized = row.getCell(columnIndex)?.text(formatter)?.normalizedKey().orEmpty()
                if (normalized.isBlank()) continue
                if (nameColumn < 0 && normalized.contains("plantonista")) nameColumn = columnIndex
                if (startColumn < 0 && (normalized.contains("datainicio") || normalized.contains("inicio"))) startColumn = columnIndex
                if (endColumn < 0 && (normalized.contains("datafim") || normalized.contains("fim"))) endColumn = columnIndex
            }

            if (nameColumn >= 0 && startColumn >= 0 && endColumn >= 0) {
                return HeaderIndexes(rowIndex, nameColumn, startColumn, endColumn)
            }
        }
        return null
    }

    private fun Cell.text(formatter: DataFormatter): String = formatter.formatCellValue(this)

    private fun Cell.parseDateTimeValue(formatter: DataFormatter): LocalDateTime? {
        if (cellType == CellType.NUMERIC) {
            return runCatching { DateUtil.getLocalDateTime(numericCellValue) }.getOrNull()
        }

        val text = text(formatter).trim()
        if (text.isBlank()) return null

        val match = DateTimeRegex.find(text) ?: return null
        val (dayStr, monthStr, yearStr, hourStr, minuteStr) = match.destructured
        val day = dayStr.toInt()
        val month = monthStr.toInt()
        var year = yearStr.toInt()
        if (year < 100) year += 2000
        val hour = hourStr.toInt()
        val minute = minuteStr.toInt()

        return runCatching { LocalDateTime.of(year, month, day, hour, minute) }.getOrNull()
    }

    private fun String.normalizedKey(): String {
        val withoutAccents = Normalizer.normalize(this, Normalizer.Form.NFD).replace(Regex("""\p{Mn}+"""), "")
        return withoutAccents.lowercase(Locale.ROOT).trim().replace(Regex("""\s+"""), "")
    }

    private companion object {
        val DateTimeRegex = Regex("""(\d{1,2})/(\d{1,2})/(\d{2,4})\s*-?\s*(\d{1,2}):(\d{2})""")
    }
}
