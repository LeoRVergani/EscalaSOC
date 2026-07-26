package br.com.leorvergani.escalasoc.data.parser

import android.util.Log
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import org.apache.poi.hssf.usermodel.HSSFWorkbook
import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.ss.usermodel.DateUtil
import org.apache.poi.ss.usermodel.Row
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.ss.usermodel.Workbook
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileInputStream
import java.text.Normalizer
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.TextStyle
import java.time.temporal.ChronoField
import java.util.Locale

class ScaleWorkbookParser {
    fun parse(
        file: File,
        fileName: String,
        extension: String,
        selectedCollaborator: String? = null
    ): ScaleParseResult {
        val warnings = mutableListOf<String>()
        val errors = mutableListOf<String>()
        return try {
            FileInputStream(file).use { input ->
                val workbook = when (extension.lowercase(Locale.ROOT)) {
                    "xls" -> HSSFWorkbook(input)
                    "xlsx" -> try {
                        XSSFWorkbook(input)
                    } catch (error: Throwable) {
                        Log.e("EscalaSOCImport", "Exceção completa do parser XLSX para $fileName", error)
                        return errorResult(fileName, listOf("XLSX será suportado em próxima etapa."))
                    }
                    else -> return errorResult(fileName, listOf("Formato inválido. Selecione um arquivo .xls ou .xlsx."))
                }

                workbook.use { openedWorkbook ->
                    val sheetNames = List(openedWorkbook.numberOfSheets) { openedWorkbook.getSheetName(it) }
                    val escalaSheet = sheetNames.firstOrNull { it.matchesSheetName("Escala") }?.let(openedWorkbook::getSheet)
                    val escalistasSheet = sheetNames.firstOrNull { it.matchesSheetName("Escalistas") }?.let(openedWorkbook::getSheet)

                    if (escalaSheet == null) errors += "Aba Escala não encontrada."
                    if (escalistasSheet == null) errors += "Aba Escalistas não encontrada."

                    val formatter = DataFormatter(Locale.forLanguageTag("pt-BR"))
                    val collaborators = escalistasSheet?.readCollaborators(formatter).orEmpty()
                    if (collaborators.isEmpty()) warnings += "Nenhum colaborador encontrado na aba Escalistas."

                    val effectiveCollaborator = selectedCollaborator
                        ?.takeIf { requested -> collaborators.any { it.sameToken(requested) } }
                        ?: collaborators.firstOrNull { it.sameToken(DefaultCollaborator) }
                        ?: collaborators.firstOrNull()

                    val statusByDate = if (escalistasSheet != null && effectiveCollaborator != null) {
                        escalistasSheet.readStatusesByDate(formatter, effectiveCollaborator, warnings)
                    } else emptyMap()

                    val days = if (escalaSheet != null && effectiveCollaborator != null) {
                        escalaSheet.readScaleDays(formatter, effectiveCollaborator, statusByDate, warnings)
                    } else emptyList()

                    ScaleParseResult(
                        fileName = fileName,
                        periodStart = days.minOfOrNull { it.date },
                        periodEnd = days.maxOfOrNull { it.date },
                        sheetNames = sheetNames,
                        collaborators = collaborators,
                        selectedCollaborator = effectiveCollaborator,
                        days = days,
                        warnings = warnings,
                        errors = errors,
                        hasEscalaSheet = escalaSheet != null,
                        hasEscalistasSheet = escalistasSheet != null
                    )
                }
            }
        } catch (error: Throwable) {
            Log.e("EscalaSOCImport", "Exceção completa do parser para $fileName", error)
            val detail = error.message?.let { ": $it" }.orEmpty()
            errorResult(fileName, listOf("Não foi possível processar a escala (${error::class.java.simpleName}$detail)."))
        }
    }

    private fun Sheet.readCollaborators(formatter: DataFormatter): List<String> {
        val names = mutableListOf<String>()
        for (rowIndex in 2..lastRowNum) {
            val name = getRow(rowIndex)?.getCell(2)?.text(formatter)?.trim().orEmpty()
            if (!name.isValidCollaboratorName()) continue
            names += name
        }
        return names.distinctBy { it.normalizedKey() }
    }

    private fun Sheet.readStatusesByDate(
        formatter: DataFormatter,
        collaborator: String,
        warnings: MutableList<String>
    ): Map<LocalDate, String> {
        val dateRow = getRow(2) ?: return emptyMap()
        val collaboratorRow = findCollaboratorRow(formatter, collaborator) ?: return emptyMap()
        val statuses = linkedMapOf<LocalDate, String>()

        for (columnIndex in 3 until dateRow.lastCellNum.toInt()) {
            val date = dateRow.getCell(columnIndex)?.dateFromCell(formatter, YearFallback)
            if (date == null) continue
            val status = collaboratorRow.getCell(columnIndex)?.text(formatter)?.trim().orEmpty()
            if (status.isNotBlank()) statuses[date] = status
        }

        if (statuses.isEmpty()) warnings += "Não foram encontrados status diários para $collaborator na aba Escalistas."
        return statuses
    }

    private fun Sheet.findCollaboratorRow(formatter: DataFormatter, collaborator: String): Row? {
        for (rowIndex in 2..lastRowNum) {
            val name = getRow(rowIndex)?.getCell(2)?.text(formatter).orEmpty()
            if (name.sameToken(collaborator)) return getRow(rowIndex)
        }
        return null
    }

    private fun Sheet.readScaleDays(
        formatter: DataFormatter,
        collaborator: String,
        statusByDate: Map<LocalDate, String>,
        warnings: MutableList<String>
    ): List<ShiftDay> {
        val days = mutableListOf<ShiftDay>()
        for (rowIndex in 2..lastRowNum) {
            val row = getRow(rowIndex) ?: continue
            val date = row.getCell(0)?.dateFromCell(formatter, YearFallback) ?: continue
            val notes = row.getCell(6)?.text(formatter)?.trim()?.takeIf { it.isNotBlank() }
            val foundShiftEntry = ShiftColumns.firstNotNullOfOrNull { (columnIndex, type) ->
                val cellText = row.getCell(columnIndex)?.text(formatter).orEmpty()
                if (cellText.containsCollaborator(collaborator)) ShiftCellMatch(type, cellText) else null
            }
            val foundShift = foundShiftEntry?.type
            val teamMembers = foundShiftEntry?.rawCell.orEmpty().teamMembersExcluding(collaborator)
            val status = statusByDate[date]
            val missingTurnWithWorkSequence = foundShift == null && status.isWorkSequenceNumber()
            val type = foundShift ?: if (missingTurnWithWorkSequence) ShiftType.INCONSISTENCIA else status.toShiftTypeFallback()
            val sourceStatus = status ?: foundShift?.code
            val finalNotes = if (missingTurnWithWorkSequence) {
                "Status origem: $status. Colaborador não encontrado nos turnos da aba Escala."
            } else notes

            days += ShiftDay(
                date = date,
                dayOfWeek = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR")),
                type = type,
                status = type.label,
                label = if (missingTurnWithWorkSequence) "Trabalho sem turno localizado" else labelFor(type, sourceStatus),
                startTime = startTimeFor(type),
                endTime = endTimeFor(type),
                crossesMidnight = type == ShiftType.NOITE,
                sourceStatus = sourceStatus,
                notes = finalNotes,
                teamMembers = teamMembers,
                isRealData = true
            )
        }

        if (days.isEmpty()) warnings += "Nenhum dia de escala foi lido para $collaborator."
        return days.sortedBy { it.date }
    }

    private fun Cell.text(formatter: DataFormatter): String = formatter.formatCellValue(this)

    private fun Cell.dateFromCell(formatter: DataFormatter, fallbackYear: Int): LocalDate? {
        if (cellType == CellType.NUMERIC && DateUtil.isCellDateFormatted(this)) {
            return dateCellValue.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
        }
        val raw = text(formatter).trim()
        if (raw.isBlank()) return null
        val dateToken = raw.split(Regex("""\s+""")).firstOrNull().orEmpty()
        return parseDateToken(dateToken, fallbackYear)
    }

    private fun parseDateToken(value: String, fallbackYear: Int): LocalDate? {
        val normalized = value.trim()
        val formatters = listOf(
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatterBuilder()
                .appendPattern("dd/MM")
                .parseDefaulting(ChronoField.YEAR, fallbackYear.toLong())
                .toFormatter(),
            DateTimeFormatterBuilder()
                .appendPattern("d/M")
                .parseDefaulting(ChronoField.YEAR, fallbackYear.toLong())
                .toFormatter()
        )
        return formatters.firstNotNullOfOrNull { formatter ->
            runCatching { LocalDate.parse(normalized, formatter) }.getOrNull()
        }
    }

    private fun String?.toShiftTypeFallback(): ShiftType {
        return when (this?.trim()?.uppercase(Locale.ROOT)) {
            "DF", "DU", "FOLGA" -> ShiftType.FOLGA
            "X" -> ShiftType.FERIAS
            "BH" -> ShiftType.BH
            "AN" -> ShiftType.ANIVERSARIO
            "HE" -> ShiftType.HORA_EXTRA
            "#" -> ShiftType.AFASTAMENTO
            null, "" -> ShiftType.INDEFINIDO
            else -> ShiftType.INDEFINIDO
        }
    }

    private fun labelFor(type: ShiftType, sourceStatus: String?): String {
        return when (type) {
            ShiftType.FOLGA -> if (sourceStatus.isNullOrBlank()) "Folga" else "Folga / $sourceStatus"
            ShiftType.FERIAS -> "Férias"
            ShiftType.BH -> "Banco de horas"
            ShiftType.ANIVERSARIO -> "Folga aniversário"
            ShiftType.HORA_EXTRA -> "Hora extra"
            ShiftType.AFASTAMENTO -> "Afastamento"
            ShiftType.INDEFINIDO -> "Indefinido"
            else -> type.label
        }
    }

    private fun startTimeFor(type: ShiftType): String? = when (type) {
        ShiftType.MADRUGADA -> "01:00"
        ShiftType.MANHA -> "07:00"
        ShiftType.TARDE -> "13:00"
        ShiftType.NOITE -> "19:00"
        else -> null
    }

    private fun endTimeFor(type: ShiftType): String? = when (type) {
        ShiftType.MADRUGADA -> "07:00"
        ShiftType.MANHA -> "13:00"
        ShiftType.TARDE -> "19:00"
        ShiftType.NOITE -> "01:00"
        else -> null
    }

    private fun String?.isWorkSequenceNumber(): Boolean {
        return this?.trim()?.matches(Regex("[1-6]")) == true
    }

    private fun String.isValidCollaboratorName(): Boolean {
        val clean = trim()
        if (clean.isBlank()) return false
        if (clean.contains('/')) return false
        if (clean.any { it.isDigit() }) return false
        if (parseDateToken(clean.split(Regex("""\s+""")).first(), YearFallback) != null) return false
        val blocked = setOf(
            "diames", "diasemana", "data", "colaborador", "colaboradores", "escalista", "escalistas",
            "tecnico", "tecnica", "analista", "nome", "turno", "escala"
        )
        val key = clean.normalizedKey()
        if (key in blocked) return false
        return clean.matches(Regex("[A-Za-zÀ-ÿ._-]{3,}"))
    }

    private data class ShiftCellMatch(val type: ShiftType, val rawCell: String)

    private fun String.teamMembersExcluding(collaborator: String): List<String> {
        return split('/', '\n', ',')
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .filterNot { it.sameToken(collaborator) }
            .distinctBy { it.normalizedKey() }
    }



    private fun String.containsCollaborator(collaborator: String): Boolean {
        return split('/', '\n', ',', ';')
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .any { it.sameToken(collaborator) }
    }

    private fun String.sameToken(other: String): Boolean = normalizedKey() == other.normalizedKey()

    private fun String.matchesSheetName(expected: String): Boolean = normalizedKey() == expected.normalizedKey()

    private fun String.normalizedKey(): String {
        val withoutAccents = Normalizer.normalize(this, Normalizer.Form.NFD)
            .replace(Regex("""\p{Mn}+"""), "")
        return withoutAccents.lowercase(Locale.ROOT).trim().replace(Regex("""\s+"""), "")
    }

    private fun errorResult(fileName: String, errors: List<String>): ScaleParseResult {
        return ScaleParseResult(
            fileName = fileName,
            periodStart = null,
            periodEnd = null,
            sheetNames = emptyList(),
            collaborators = emptyList(),
            selectedCollaborator = null,
            days = emptyList(),
            warnings = emptyList(),
            errors = errors,
            hasEscalaSheet = false,
            hasEscalistasSheet = false
        )
    }

    private companion object {
        const val DefaultCollaborator = "lvergani"
        const val YearFallback = 2026
        val ShiftColumns = listOf(
            2 to ShiftType.MADRUGADA,
            3 to ShiftType.MANHA,
            4 to ShiftType.TARDE,
            5 to ShiftType.NOITE
        )
    }
}
