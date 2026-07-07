package br.com.leorvergani.escalasoc.data.schedule

import android.util.Log
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.domain.model.PlantaoData
import br.com.leorvergani.escalasoc.domain.model.PlantaoShift
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import java.text.Normalizer
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ActiveScheduleGateway {
    data class ActiveScheduleSnapshot(
        val period: SchedulePeriod,
        val assignments: List<ScheduleAssignment>,
        val scale: ScaleParseResult
    )

    suspend fun loadActiveSchedule(
        teamId: String,
        expectedScaleName: String?,
        fallbackCollaborator: String?,
        userEmail: String? = null,
        scheduleRepository: ScheduleRepository = FirestoreScheduleRepository()
    ): ScaleParseResult? {
        return loadActiveScheduleSnapshot(
            teamId = teamId,
            expectedScaleName = expectedScaleName,
            fallbackCollaborator = fallbackCollaborator,
            userEmail = userEmail,
            scheduleRepository = scheduleRepository
        ).onFailure { error ->
            Log.w(LogTag, "Falha ao carregar escala ativa do Firebase", error)
        }.getOrNull()
            ?.scale
    }

    suspend fun loadActiveScheduleSnapshot(
        teamId: String,
        expectedScaleName: String?,
        fallbackCollaborator: String?,
        userEmail: String? = null,
        scheduleRepository: ScheduleRepository = FirestoreScheduleRepository()
    ): Result<ActiveScheduleSnapshot?> {
        return runCatching {
            withContext(Dispatchers.IO) {
                val period = scheduleRepository.getActiveSchedulePeriod(teamId).getOrThrow() ?: return@withContext null
                if (!period.active) return@withContext null

                val assignments = scheduleRepository
                    .listScheduleAssignments(teamId, period.periodId)
                    .getOrThrow()
                if (assignments.isEmpty()) return@withContext null

                val normalizedEmail = userEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
                val emailPrefix = normalizedEmail?.substringBefore("@")?.takeIf { it.isNotBlank() }
                val targetName = expectedScaleName?.trim()?.takeIf { name ->
                    name.isNotBlank() && assignments.any { it.matchesScaleName(name) }
                } ?: normalizedEmail?.let { email ->
                    assignments.firstOrNull { it.memberEmail?.trim()?.lowercase() == email }?.scaleName
                } ?: emailPrefix?.let { prefix ->
                    assignments.firstOrNull { it.matchesScaleName(prefix) || it.scaleName.normalizedKey() == prefix.normalizedKey() }?.scaleName
                } ?: fallbackCollaborator?.trim()?.takeIf { name ->
                    name.isNotBlank() && assignments.any { it.matchesScaleName(name) }
                } ?: return@withContext null

                val mappedDays = assignments
                    .filter { assignment ->
                        assignment.matchesScaleName(targetName) ||
                            (normalizedEmail != null && assignment.memberEmail?.trim()?.lowercase() == normalizedEmail)
                    }
                    .distinctBy { it.date to it.assignmentId }
                    .map { assignment ->
                        assignment.toShiftDay(
                            targetName = targetName,
                            otherAssignmentsSameDate = assignments.filter { it.date == assignment.date }
                        )
                    }
                    .sortedBy { it.date }

                val scale = ScaleParseResult(
                    fileName = "firebase:$teamId:${period.periodId}",
                    periodStart = period.startDate,
                    periodEnd = period.endDate,
                    sheetNames = emptyList(),
                    collaborators = assignments.map { it.scaleName }.distinct(),
                    selectedCollaborator = targetName,
                    days = mappedDays,
                    warnings = emptyList(),
                    errors = emptyList(),
                    hasEscalaSheet = true,
                    hasEscalistasSheet = true
                )

                ActiveScheduleSnapshot(
                    period = period,
                    assignments = assignments,
                    scale = scale
                )
            }
        }
    }

    suspend fun loadActiveOnCall(
        teamId: String,
        onCallRepository: OnCallRepository = FirestoreOnCallRepository()
    ): PlantaoData? {
        return loadActiveOnCallResult(
            teamId = teamId,
            onCallRepository = onCallRepository
        ).onFailure { error ->
            Log.w(LogTag, "Falha ao carregar plantão ativo do Firebase", error)
        }.getOrNull()
    }

    suspend fun loadActiveOnCallResult(
        teamId: String,
        onCallRepository: OnCallRepository = FirestoreOnCallRepository()
    ): Result<PlantaoData?> {
        return runCatching {
            withContext(Dispatchers.IO) {
                val period = onCallRepository.getActiveOnCallPeriod(teamId).getOrThrow() ?: return@withContext null
                if (!period.active) return@withContext null

                val assignments = onCallRepository
                    .listOnCallAssignments(teamId, period.periodId)
                    .getOrThrow()
                    .filter { it.active }
                if (assignments.isEmpty()) return@withContext null

                val shifts = assignments
                    .map { assignment ->
                        PlantaoShift(
                            id = assignment.onCallId,
                            plantonista = assignment.scaleName,
                            startDateTime = assignment.startDateTime,
                            endDateTime = assignment.endDateTime,
                            durationHours = Duration.between(
                                assignment.startDateTime,
                                assignment.endDateTime
                            ).toMinutes() / 60.0,
                            source = assignment.label
                        )
                    }
                    .sortedBy { it.startDateTime }

                PlantaoData(
                    shifts = shifts,
                    startDateTime = shifts.minOf { it.startDateTime },
                    endDateTime = shifts.maxOf { it.endDateTime },
                    importDateTime = LocalDateTime.now(),
                    source = "Firebase (${period.name})",
                    warnings = emptyList()
                )
            }
        }
    }

    private fun ScheduleAssignment.toShiftDay(
        targetName: String,
        otherAssignmentsSameDate: List<ScheduleAssignment>
    ): ShiftDay {
        val type = resolveShiftType()
        return ShiftDay(
            date = date,
            dayOfWeek = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR")),
            type = type,
            label = type.label,
            startTime = startDateTime?.toLocalTime()?.toString(),
            endTime = endDateTime?.toLocalTime()?.toString(),
            crossesMidnight = startDateTime != null &&
                endDateTime != null &&
                endDateTime.toLocalDate() != startDateTime.toLocalDate(),
            sourceStatus = reason,
            notes = note,
            teamMembers = otherAssignmentsSameDate
                .filter { it.assignmentType == AssignmentType.WORK_SHIFT && it.shiftId == shiftId }
                .map { it.scaleName }
                .filterNot { it.equals(targetName, ignoreCase = true) }
                .distinctBy { it.lowercase(Locale.ROOT) },
            isRealData = true
        )
    }

    fun ScheduleAssignment.resolveShiftType(): ShiftType {
        if (assignmentType == AssignmentType.WORK_SHIFT && shiftId != null) {
            return ShiftType.entries.firstOrNull { it.code == shiftId } ?: ShiftType.INDEFINIDO
        }
        return when (assignmentType) {
            AssignmentType.OFF -> ShiftType.FOLGA
            AssignmentType.VACATION -> ShiftType.FERIAS
            AssignmentType.ABSENCE -> ShiftType.AFASTAMENTO
            AssignmentType.HOLIDAY -> ShiftType.FOLGA
            AssignmentType.NOTE_ONLY,
            AssignmentType.BUSINESS_DAY,
            AssignmentType.ON_CALL,
            AssignmentType.WORK_SHIFT -> ShiftType.INDEFINIDO
        }
    }

    private fun ScheduleAssignment.matchesScaleName(targetName: String): Boolean =
        scaleName.equals(targetName, ignoreCase = true)

    private fun String.normalizedKey(): String {
        val withoutAccents = Normalizer.normalize(this, Normalizer.Form.NFD)
            .replace(Regex("""\p{Mn}+"""), "")
        return withoutAccents.lowercase(Locale.ROOT).trim().replace(Regex("""\s+"""), "")
    }

    private const val LogTag = "EscalaSOCFirebase"
}
