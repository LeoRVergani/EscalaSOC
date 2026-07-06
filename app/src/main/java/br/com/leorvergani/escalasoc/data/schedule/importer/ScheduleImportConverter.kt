package br.com.leorvergani.escalasoc.data.schedule.importer

import br.com.leorvergani.escalasoc.data.parser.ScaleWorkbookParser
import br.com.leorvergani.escalasoc.data.schedule.AssignmentType
import br.com.leorvergani.escalasoc.data.schedule.LocationMode
import br.com.leorvergani.escalasoc.data.schedule.Member
import br.com.leorvergani.escalasoc.data.schedule.ScheduleAssignment
import br.com.leorvergani.escalasoc.data.schedule.SchedulePeriod
import br.com.leorvergani.escalasoc.data.schedule.ScheduleSourceType
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import java.io.File
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class ScheduleImportConverter(
    private val parser: ScaleWorkbookParser = ScaleWorkbookParser()
) {
    fun convert(
        file: File,
        fileName: String,
        extension: String,
        teamId: String,
        teamName: String
    ): ScheduleImportPreview {
        val discovery = parser.parse(
            file = file,
            fileName = fileName,
            extension = extension,
            selectedCollaborator = null
        )
        val discoveryErrors = buildList {
            addAll(discovery.errors)
            if (discovery.collaborators.isEmpty()) {
                add("Nenhum colaborador encontrado para montar o preview.")
            }
            if (discovery.periodStart == null || discovery.periodEnd == null) {
                add("Não foi possível identificar o período da escala para montar o preview.")
            }
        }.distinct()

        if (discoveryErrors.isNotEmpty()) {
            return ScheduleImportPreview(
                teamId = teamId,
                teamName = teamName,
                sourceFileName = fileName,
                period = null,
                members = emptyList(),
                assignments = emptyList(),
                warnings = discovery.warnings.distinct(),
                errors = discoveryErrors
            )
        }

        val periodStart = requireNotNull(discovery.periodStart)
        val periodEnd = requireNotNull(discovery.periodEnd)
        val now = Instant.now()
        val periodId = "${teamId}_${periodStart.format(YearMonthFormatter)}"
        val period = SchedulePeriod(
            periodId = periodId,
            teamId = teamId,
            name = "Escala $periodStart a $periodEnd",
            startDate = periodStart,
            endDate = periodEnd,
            sourceType = ScheduleSourceType.MANUAL_IMPORT,
            sourceFileId = null,
            active = false,
            publishedAt = null,
            publishedBy = null,
            createdAt = now,
            updatedAt = now
        )
        val members = discovery.collaborators.map { scaleName ->
            Member(
                memberId = buildMemberId(teamId, scaleName),
                teamId = teamId,
                displayName = scaleName,
                scaleName = scaleName,
                email = null,
                active = true,
                roles = emptyList(),
                defaultWorkPatternId = null,
                createdAt = now,
                updatedAt = now
            )
        }

        val warnings = mutableListOf<String>().apply { addAll(discovery.warnings) }
        val errors = mutableListOf<String>().apply { addAll(discovery.errors) }
        val assignments = mutableListOf<ScheduleAssignment>()

        discovery.collaborators.forEach { scaleName ->
            val result = parser.parse(
                file = file,
                fileName = fileName,
                extension = extension,
                selectedCollaborator = scaleName
            )
            warnings += result.warnings
            errors += result.errors

            val memberId = buildMemberId(teamId, scaleName)
            assignments += result.days.map { day ->
                day.toScheduleAssignment(
                    teamId = teamId,
                    periodId = periodId,
                    memberId = memberId,
                    scaleName = scaleName,
                    now = now
                )
            }
        }

        return ScheduleImportPreview(
            teamId = teamId,
            teamName = teamName,
            sourceFileName = fileName,
            period = period,
            members = members,
            assignments = assignments,
            warnings = warnings.distinct(),
            errors = errors.distinct()
        )
    }

    private fun ShiftDay.toScheduleAssignment(
        teamId: String,
        periodId: String,
        memberId: String,
        scaleName: String,
        now: Instant
    ): ScheduleAssignment {
        val assignmentType = type.toAssignmentType()
        val (startDateTime, endDateTime) = buildDateTimes(
            date = date,
            startTime = startTime,
            endTime = endTime,
            crossesMidnight = crossesMidnight
        )

        return ScheduleAssignment(
            assignmentId = "${memberId}_$date",
            teamId = teamId,
            periodId = periodId,
            memberId = memberId,
            memberEmail = null,
            scaleName = scaleName,
            date = date,
            assignmentType = assignmentType,
            shiftId = if (assignmentType == AssignmentType.WORK_SHIFT) type.code else null,
            shiftName = if (assignmentType == AssignmentType.WORK_SHIFT) type.label else null,
            startDateTime = startDateTime,
            endDateTime = endDateTime,
            breakStartDateTime = null,
            breakEndDateTime = null,
            locationMode = LocationMode.NOT_APPLICABLE,
            dailyHours = null,
            reason = if (assignmentType.hasReason()) sourceStatus ?: label else null,
            note = notes,
            sourceFileId = null,
            createdAt = now,
            updatedAt = now
        )
    }

    private fun ShiftType.toAssignmentType(): AssignmentType {
        return when (this) {
            ShiftType.MANHA,
            ShiftType.TARDE,
            ShiftType.NOITE,
            ShiftType.MADRUGADA,
            ShiftType.HORA_EXTRA -> AssignmentType.WORK_SHIFT
            ShiftType.FOLGA,
            ShiftType.BH,
            ShiftType.ANIVERSARIO -> AssignmentType.OFF
            ShiftType.FERIAS -> AssignmentType.VACATION
            ShiftType.AFASTAMENTO -> AssignmentType.ABSENCE
            ShiftType.INCONSISTENCIA,
            ShiftType.INDEFINIDO -> AssignmentType.NOTE_ONLY
        }
    }

    private fun AssignmentType.hasReason(): Boolean {
        return this == AssignmentType.OFF ||
            this == AssignmentType.VACATION ||
            this == AssignmentType.ABSENCE
    }

    private fun buildDateTimes(
        date: LocalDate,
        startTime: String?,
        endTime: String?,
        crossesMidnight: Boolean
    ): Pair<LocalDateTime?, LocalDateTime?> {
        if (startTime == null || endTime == null) return null to null

        val start = date.atTime(LocalTime.parse(startTime))
        val endDate = if (crossesMidnight) date.plusDays(1) else date
        val end = endDate.atTime(LocalTime.parse(endTime))
        return start to end
    }

    private fun buildMemberId(teamId: String, scaleName: String): String {
        val slug = Normalizer.normalize(scaleName, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return "${teamId}_$slug"
    }

    private companion object {
        val YearMonthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMM")
    }
}
