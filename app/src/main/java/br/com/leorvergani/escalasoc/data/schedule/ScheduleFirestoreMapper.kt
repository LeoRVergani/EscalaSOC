package br.com.leorvergani.escalasoc.data.schedule

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Date

fun WorkPattern.toFirestoreMap(): Map<String, Any?> = mapOf(
    "patternId" to patternId,
    "teamId" to teamId,
    "name" to name,
    "type" to type.name,
    "weekdays" to weekdays,
    "startTime" to startTime?.format(DateTimeFormatter.ISO_LOCAL_TIME),
    "endTime" to endTime?.format(DateTimeFormatter.ISO_LOCAL_TIME),
    "breakStart" to breakStart?.format(DateTimeFormatter.ISO_LOCAL_TIME),
    "breakEnd" to breakEnd?.format(DateTimeFormatter.ISO_LOCAL_TIME),
    "dailyHours" to dailyHours,
    "locationMode" to locationMode.name,
    "allowedShiftIds" to allowedShiftIds,
    "restRules" to restRules,
    "active" to active,
    "createdAt" to createdAt.toTimestamp(),
    "updatedAt" to updatedAt.toTimestamp()
)

fun ShiftDefinition.toFirestoreMap(): Map<String, Any?> = mapOf(
    "shiftId" to shiftId,
    "teamId" to teamId,
    "name" to name,
    "shortLabel" to shortLabel,
    "startTime" to startTime.format(DateTimeFormatter.ISO_LOCAL_TIME),
    "endTime" to endTime.format(DateTimeFormatter.ISO_LOCAL_TIME),
    "crossesMidnight" to crossesMidnight,
    "colorKey" to colorKey,
    "active" to active,
    "createdAt" to createdAt.toTimestamp(),
    "updatedAt" to updatedAt.toTimestamp()
)

fun SchedulePeriod.toFirestoreMap(): Map<String, Any?> = mapOf(
    "periodId" to periodId,
    "teamId" to teamId,
    "name" to name,
    "startDate" to startDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
    "endDate" to endDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
    "sourceType" to sourceType.name,
    "sourceFileId" to sourceFileId,
    "active" to active,
    "publishedAt" to publishedAt?.toTimestamp(),
    "publishedBy" to publishedBy,
    "createdAt" to createdAt.toTimestamp(),
    "updatedAt" to updatedAt.toTimestamp()
)

fun ScheduleAssignment.toFirestoreMap(): Map<String, Any?> = mapOf(
    "assignmentId" to assignmentId,
    "teamId" to teamId,
    "periodId" to periodId,
    "memberId" to memberId,
    "memberEmail" to memberEmail,
    "scaleName" to scaleName,
    "date" to date.format(DateTimeFormatter.ISO_LOCAL_DATE),
    "assignmentType" to assignmentType.name,
    "shiftId" to shiftId,
    "shiftName" to shiftName,
    "startDateTime" to startDateTime?.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
    "endDateTime" to endDateTime?.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
    "breakStartDateTime" to breakStartDateTime?.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
    "breakEndDateTime" to breakEndDateTime?.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
    "locationMode" to locationMode.name,
    "dailyHours" to dailyHours,
    "reason" to reason,
    "note" to note,
    "sourceFileId" to sourceFileId,
    "createdAt" to createdAt.toTimestamp(),
    "updatedAt" to updatedAt.toTimestamp()
)

fun DocumentSnapshot.toWorkPatternOrNull(): WorkPattern? {
    val data = data ?: return null
    return data.toWorkPatternOrNull()
}

fun DocumentSnapshot.toShiftDefinitionOrNull(): ShiftDefinition? {
    val data = data ?: return null
    return data.toShiftDefinitionOrNull()
}

fun DocumentSnapshot.toSchedulePeriodOrNull(): SchedulePeriod? {
    val data = data ?: return null
    return data.toSchedulePeriodOrNull()
}

fun DocumentSnapshot.toScheduleAssignmentOrNull(): ScheduleAssignment? {
    val data = data ?: return null
    return data.toScheduleAssignmentOrNull()
}

fun Map<String, Any?>.toWorkPatternOrNull(): WorkPattern? {
    return WorkPattern(
        patternId = string("patternId") ?: return null,
        teamId = string("teamId") ?: return null,
        name = string("name") ?: return null,
        type = enum<WorkPatternType>("type") ?: return null,
        weekdays = stringList("weekdays") ?: return null,
        startTime = localTime("startTime"),
        endTime = localTime("endTime"),
        breakStart = localTime("breakStart"),
        breakEnd = localTime("breakEnd"),
        dailyHours = double("dailyHours"),
        locationMode = enum<LocationMode>("locationMode") ?: return null,
        allowedShiftIds = stringList("allowedShiftIds") ?: return null,
        restRules = stringMap("restRules") ?: return null,
        active = boolean("active") ?: return null,
        createdAt = timestamp("createdAt") ?: return null,
        updatedAt = timestamp("updatedAt") ?: return null
    )
}

fun Map<String, Any?>.toShiftDefinitionOrNull(): ShiftDefinition? {
    return ShiftDefinition(
        shiftId = string("shiftId") ?: return null,
        teamId = string("teamId") ?: return null,
        name = string("name") ?: return null,
        shortLabel = string("shortLabel") ?: return null,
        startTime = localTime("startTime") ?: return null,
        endTime = localTime("endTime") ?: return null,
        crossesMidnight = boolean("crossesMidnight") ?: return null,
        colorKey = string("colorKey"),
        active = boolean("active") ?: return null,
        createdAt = timestamp("createdAt") ?: return null,
        updatedAt = timestamp("updatedAt") ?: return null
    )
}

fun Map<String, Any?>.toSchedulePeriodOrNull(): SchedulePeriod? {
    return SchedulePeriod(
        periodId = string("periodId") ?: return null,
        teamId = string("teamId") ?: return null,
        name = string("name") ?: return null,
        startDate = localDate("startDate") ?: return null,
        endDate = localDate("endDate") ?: return null,
        sourceType = enum<ScheduleSourceType>("sourceType") ?: return null,
        sourceFileId = string("sourceFileId"),
        active = boolean("active") ?: return null,
        publishedAt = timestamp("publishedAt"),
        publishedBy = string("publishedBy"),
        createdAt = timestamp("createdAt") ?: return null,
        updatedAt = timestamp("updatedAt") ?: return null
    )
}

fun Map<String, Any?>.toScheduleAssignmentOrNull(): ScheduleAssignment? {
    return ScheduleAssignment(
        assignmentId = string("assignmentId") ?: return null,
        teamId = string("teamId") ?: return null,
        periodId = string("periodId") ?: return null,
        memberId = string("memberId"),
        memberEmail = string("memberEmail"),
        scaleName = string("scaleName") ?: return null,
        date = localDate("date") ?: return null,
        assignmentType = enum<AssignmentType>("assignmentType") ?: return null,
        shiftId = string("shiftId"),
        shiftName = string("shiftName"),
        startDateTime = localDateTime("startDateTime"),
        endDateTime = localDateTime("endDateTime"),
        breakStartDateTime = localDateTime("breakStartDateTime"),
        breakEndDateTime = localDateTime("breakEndDateTime"),
        locationMode = enum<LocationMode>("locationMode") ?: return null,
        dailyHours = double("dailyHours"),
        reason = string("reason"),
        note = string("note"),
        sourceFileId = string("sourceFileId"),
        createdAt = timestamp("createdAt") ?: return null,
        updatedAt = timestamp("updatedAt") ?: return null
    )
}

private fun Map<String, Any?>.string(field: String): String? = this[field] as? String

private fun Map<String, Any?>.boolean(field: String): Boolean? = this[field] as? Boolean

private fun Map<String, Any?>.double(field: String): Double? = (this[field] as? Number)?.toDouble()

private inline fun <reified T : Enum<T>> Map<String, Any?>.enum(field: String): T? {
    val value = string(field) ?: return null
    return runCatching { enumValueOf<T>(value) }.getOrNull()
}

private fun Map<String, Any?>.stringList(field: String): List<String>? {
    val values = this[field] as? List<*> ?: return null
    return values.map { value -> value as? String ?: return null }
}

private fun Map<String, Any?>.stringMap(field: String): Map<String, String>? {
    val values = this[field] as? Map<*, *> ?: return null
    return values.entries.associate { (key, value) ->
        (key as? String ?: return null) to (value as? String ?: return null)
    }
}

private fun Map<String, Any?>.localDate(field: String): LocalDate? {
    return string(field)?.let { value ->
        runCatching { LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
    }
}

private fun Map<String, Any?>.localTime(field: String): LocalTime? {
    return string(field)?.let { value ->
        runCatching { LocalTime.parse(value, DateTimeFormatter.ISO_LOCAL_TIME) }.getOrNull()
    }
}

private fun Map<String, Any?>.localDateTime(field: String): LocalDateTime? {
    return string(field)?.let { value ->
        runCatching { LocalDateTime.parse(value, DateTimeFormatter.ISO_LOCAL_DATE_TIME) }.getOrNull()
    }
}

private fun Map<String, Any?>.timestamp(field: String): Instant? {
    return (this[field] as? Timestamp)?.toDate()?.toInstant()
}

private fun Instant.toTimestamp(): Timestamp = Timestamp(Date.from(this))
