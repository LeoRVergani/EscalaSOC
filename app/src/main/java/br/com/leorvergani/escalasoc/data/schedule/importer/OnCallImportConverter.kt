package br.com.leorvergani.escalasoc.data.schedule.importer

import br.com.leorvergani.escalasoc.data.parser.PlantaoWorkbookParser
import br.com.leorvergani.escalasoc.data.schedule.OnCallAssignment
import br.com.leorvergani.escalasoc.data.schedule.OnCallPeriod
import br.com.leorvergani.escalasoc.data.schedule.ScheduleSourceType
import java.io.File
import java.time.Instant
import java.time.format.DateTimeFormatter

class OnCallImportConverter(
    private val parser: PlantaoWorkbookParser = PlantaoWorkbookParser()
) {
    fun convert(
        file: File,
        extension: String,
        sourceFileName: String,
        teamId: String,
        teamName: String,
        plantaoLabel: String? = null
    ): OnCallImportPreview {
        val data = try {
            parser.parse(file, extension, sourceFileName)
        } catch (error: Exception) {
            return OnCallImportPreview(
                teamId = teamId,
                teamName = teamName,
                sourceFileName = sourceFileName,
                period = null,
                assignments = emptyList(),
                warnings = emptyList(),
                errors = listOf(error.message ?: "Falha ao ler arquivo de plantão.")
            )
        }

        val now = Instant.now()
        val label = plantaoLabel?.takeIf { it.isNotBlank() } ?: "Plantão"
        val startDate = data.startDateTime.toLocalDate()
        val endDate = data.endDateTime.toLocalDate()
        val periodId = "${teamId}_oncall_${startDate.format(YearMonthFormatter)}"
        val period = OnCallPeriod(
            periodId = periodId,
            teamId = teamId,
            name = "Plantão $startDate a $endDate",
            startDate = startDate,
            endDate = endDate,
            sourceType = ScheduleSourceType.MANUAL_IMPORT,
            active = false,
            sourceFileId = null,
            publishedAt = null,
            publishedBy = null,
            createdAt = now,
            updatedAt = now
        )
        val assignments = data.shifts.map { shift ->
            OnCallAssignment(
                onCallId = "${teamId}_${shift.id}",
                teamId = teamId,
                periodId = periodId,
                memberId = null,
                memberEmail = null,
                scaleName = shift.plantonista,
                startDateTime = shift.startDateTime,
                endDateTime = shift.endDateTime,
                label = label,
                sourceFileId = null,
                active = true,
                notes = shift.source,
                createdAt = now,
                updatedAt = now
            )
        }

        return OnCallImportPreview(
            teamId = teamId,
            teamName = teamName,
            sourceFileName = sourceFileName,
            period = period,
            assignments = assignments,
            warnings = data.warnings,
            errors = emptyList()
        )
    }

    private companion object {
        val YearMonthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMM")
    }
}
