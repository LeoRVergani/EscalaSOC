package br.com.leorvergani.escalasoc.data.parser

import android.util.Log
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import org.apache.poi.hssf.usermodel.HSSFWorkbook
import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.ss.usermodel.DateUtil
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileInputStream
import java.text.Normalizer
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/**
 * Leitura auxiliar e somente-leitura da aba Escala para mostrar, num mesmo dia,
 * quem está em cada turno (Madrugada/Manhã/Tarde/Noite). Totalmente separado de
 * [ScaleWorkbookParser] e de [br.com.leorvergani.escalasoc.domain.model.ShiftDay]:
 * não altera o contrato usado pelo restante do app, só relê o arquivo já
 * importado para exibir um resumo por turno na tela Escala.
 */
class DayShiftsReader {
    fun readShiftsForDate(file: File, extension: String, date: LocalDate): Map<ShiftType, List<String>> {
        return try {
            FileInputStream(file).use { input ->
                val workbook = when (extension.lowercase(Locale.ROOT)) {
                    "xls" -> HSSFWorkbook(input)
                    "xlsx" -> XSSFWorkbook(input)
                    else -> return emptyMap()
                }
                workbook.use { openedWorkbook ->
                    val sheetNames = List(openedWorkbook.numberOfSheets) { openedWorkbook.getSheetName(it) }
                    val escalaSheet = sheetNames.firstOrNull { it.normalizedKey() == "escala" }
                        ?.let(openedWorkbook::getSheet)
                        ?: return emptyMap()
                    val formatter = DataFormatter(Locale.forLanguageTag("pt-BR"))
                    readRowFor(escalaSheet, formatter, date)
                }
            }
        } catch (error: Throwable) {
            Log.e("EscalaSOCImport", "Falha ao ler turnos do dia $date", error)
            emptyMap()
        }
    }

    private fun readRowFor(sheet: Sheet, formatter: DataFormatter, date: LocalDate): Map<ShiftType, List<String>> {
        for (rowIndex in 2..sheet.lastRowNum) {
            val row = sheet.getRow(rowIndex) ?: continue
            val dateCell = row.getCell(0) ?: continue
            if (!dateCell.matchesDate(formatter, date)) continue
            return ShiftColumns.associate { (columnIndex, type) ->
                val cellText = row.getCell(columnIndex)?.let { formatter.formatCellValue(it) }.orEmpty()
                type to cellText.splitNames()
            }
        }
        return emptyMap()
    }

    private fun Cell.matchesDate(formatter: DataFormatter, target: LocalDate): Boolean {
        if (cellType == CellType.NUMERIC && DateUtil.isCellDateFormatted(this)) {
            val cellDate = dateCellValue.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
            return cellDate == target
        }
        val raw = formatter.formatCellValue(this).trim()
        if (raw.isBlank()) return false
        val match = Regex("""(\d{1,2})/(\d{1,2})(?:/(\d{2,4}))?""").find(raw) ?: return false
        val day = match.groupValues[1].toIntOrNull() ?: return false
        val month = match.groupValues[2].toIntOrNull() ?: return false
        val yearGroup = match.groupValues[3]
        if (yearGroup.isNotBlank()) {
            val year = yearGroup.toInt().let { if (it < 100) it + 2000 else it }
            return day == target.dayOfMonth && month == target.monthValue && year == target.year
        }
        return day == target.dayOfMonth && month == target.monthValue
    }

    private fun String.splitNames(): List<String> {
        return split('/', '\n', ',', ';')
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    private fun String.normalizedKey(): String {
        val withoutAccents = Normalizer.normalize(this, Normalizer.Form.NFD).replace(Regex("""\p{Mn}+"""), "")
        return withoutAccents.lowercase(Locale.ROOT).trim().replace(Regex("""\s+"""), "")
    }

    private companion object {
        val ShiftColumns = listOf(
            2 to ShiftType.MADRUGADA,
            3 to ShiftType.MANHA,
            4 to ShiftType.TARDE,
            5 to ShiftType.NOITE
        )
    }
}
