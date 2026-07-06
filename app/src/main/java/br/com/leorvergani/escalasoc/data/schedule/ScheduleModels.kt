package br.com.leorvergani.escalasoc.data.schedule

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class Member(
    val memberId: String,
    val teamId: String,
    val displayName: String,
    val scaleName: String,
    val email: String? = null,
    val active: Boolean = true,
    val roles: List<String> = emptyList(),
    val defaultWorkPatternId: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class WorkPattern(
    val patternId: String,
    val teamId: String,
    val name: String,
    val type: WorkPatternType,
    val weekdays: List<String> = emptyList(),
    val startTime: LocalTime? = null,
    val endTime: LocalTime? = null,
    val breakStart: LocalTime? = null,
    val breakEnd: LocalTime? = null,
    val dailyHours: Double? = null,
    val locationMode: LocationMode = LocationMode.NOT_APPLICABLE,
    val allowedShiftIds: List<String> = emptyList(),
    val restRules: Map<String, String> = emptyMap(),
    val active: Boolean = true,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class ShiftDefinition(
    val shiftId: String,
    val teamId: String,
    val name: String,
    val shortLabel: String,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val crossesMidnight: Boolean = false,
    val colorKey: String? = null,
    val active: Boolean = true,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class SchedulePeriod(
    val periodId: String,
    val teamId: String,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val sourceType: ScheduleSourceType,
    val sourceFileId: String? = null,
    val active: Boolean = true,
    val publishedAt: Instant? = null,
    val publishedBy: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class ScheduleAssignment(
    val assignmentId: String,
    val teamId: String,
    val periodId: String,
    val memberId: String? = null,
    val memberEmail: String? = null,
    val scaleName: String,
    val date: LocalDate,
    val assignmentType: AssignmentType,
    val shiftId: String? = null,
    val shiftName: String? = null,
    val startDateTime: LocalDateTime? = null,
    val endDateTime: LocalDateTime? = null,
    val breakStartDateTime: LocalDateTime? = null,
    val breakEndDateTime: LocalDateTime? = null,
    val locationMode: LocationMode = LocationMode.NOT_APPLICABLE,
    val dailyHours: Double? = null,
    val reason: String? = null,
    val note: String? = null,
    val sourceFileId: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class OnCallPeriod(
    val periodId: String,
    val teamId: String,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val sourceType: ScheduleSourceType,
    val active: Boolean = true,
    val sourceFileId: String? = null,
    val publishedAt: Instant? = null,
    val publishedBy: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class OnCallAssignment(
    val onCallId: String,
    val teamId: String,
    val periodId: String? = null,
    val memberId: String? = null,
    val memberEmail: String? = null,
    val scaleName: String,
    val startDateTime: LocalDateTime,
    val endDateTime: LocalDateTime,
    val label: String,
    val sourceFileId: String? = null,
    val active: Boolean = true,
    val notes: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class SourceFileRecord(
    val sourceFileId: String,
    val teamId: String,
    val fileName: String,
    val fileType: SourceFileType,
    val storagePath: String? = null,
    val importedAt: Instant? = null,
    val importedBy: String? = null,
    val parserVersion: String? = null,
    val checksum: String? = null,
    val status: ImportJobStatus = ImportJobStatus.PENDING,
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val createdAt: Instant,
    val updatedAt: Instant
)

data class ImportJob(
    val jobId: String,
    val teamId: String,
    val sourceFileId: String? = null,
    val importType: SourceFileType,
    val startedAt: Instant,
    val finishedAt: Instant? = null,
    val status: ImportJobStatus = ImportJobStatus.PENDING,
    val warnings: List<String> = emptyList(),
    val errors: List<String> = emptyList(),
    val createdAssignmentsCount: Int = 0,
    val createdBy: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)

fun ScheduleAssignment.isWork(): Boolean =
    assignmentType == AssignmentType.WORK_SHIFT || assignmentType == AssignmentType.BUSINESS_DAY

fun ScheduleAssignment.isOff(): Boolean =
    assignmentType == AssignmentType.OFF ||
        assignmentType == AssignmentType.VACATION ||
        assignmentType == AssignmentType.ABSENCE ||
        assignmentType == AssignmentType.HOLIDAY

fun ScheduleAssignment.isBusinessDay(): Boolean =
    assignmentType == AssignmentType.BUSINESS_DAY

fun ScheduleAssignment.crossesMidnight(): Boolean =
    startDateTime != null && endDateTime != null && endDateTime.toLocalDate().isAfter(startDateTime.toLocalDate())

fun OnCallAssignment.durationHours(): Double =
    Duration.between(startDateTime, endDateTime).toMinutes() / 60.0
