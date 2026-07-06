package br.com.leorvergani.escalasoc.data.schedule

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Date

fun OnCallPeriod.toFirestoreMap(): Map<String, Any?> = mapOf(
    "periodId" to periodId,
    "teamId" to teamId,
    "name" to name,
    "startDate" to startDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
    "endDate" to endDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
    "sourceType" to sourceType.name,
    "active" to active,
    "sourceFileId" to sourceFileId,
    "publishedAt" to publishedAt?.toTimestamp(),
    "publishedBy" to publishedBy,
    "createdAt" to createdAt.toTimestamp(),
    "updatedAt" to updatedAt.toTimestamp()
)

fun OnCallAssignment.toFirestoreMap(): Map<String, Any?> = mapOf(
    "onCallId" to onCallId,
    "teamId" to teamId,
    "periodId" to periodId,
    "memberId" to memberId,
    "memberEmail" to memberEmail,
    "scaleName" to scaleName,
    "startDateTime" to startDateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
    "endDateTime" to endDateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
    "label" to label,
    "sourceFileId" to sourceFileId,
    "active" to active,
    "notes" to notes,
    "createdAt" to createdAt.toTimestamp(),
    "updatedAt" to updatedAt.toTimestamp()
)

fun DocumentSnapshot.toOnCallPeriodOrNull(): OnCallPeriod? {
    val data = data ?: return null
    return data.toOnCallPeriodOrNull()
}

fun DocumentSnapshot.toOnCallAssignmentOrNull(): OnCallAssignment? {
    val data = data ?: return null
    return data.toOnCallAssignmentOrNull()
}

fun Map<String, Any?>.toOnCallPeriodOrNull(): OnCallPeriod? {
    return OnCallPeriod(
        periodId = string("periodId") ?: return null,
        teamId = string("teamId") ?: return null,
        name = string("name") ?: return null,
        startDate = localDate("startDate") ?: return null,
        endDate = localDate("endDate") ?: return null,
        sourceType = enum<ScheduleSourceType>("sourceType") ?: return null,
        active = boolean("active") ?: return null,
        sourceFileId = string("sourceFileId"),
        publishedAt = timestamp("publishedAt"),
        publishedBy = string("publishedBy"),
        createdAt = timestamp("createdAt") ?: return null,
        updatedAt = timestamp("updatedAt") ?: return null
    )
}

fun Map<String, Any?>.toOnCallAssignmentOrNull(): OnCallAssignment? {
    return OnCallAssignment(
        onCallId = string("onCallId") ?: return null,
        teamId = string("teamId") ?: return null,
        periodId = string("periodId"),
        memberId = string("memberId"),
        memberEmail = string("memberEmail"),
        scaleName = string("scaleName") ?: return null,
        startDateTime = localDateTime("startDateTime") ?: return null,
        endDateTime = localDateTime("endDateTime") ?: return null,
        label = string("label") ?: return null,
        sourceFileId = string("sourceFileId"),
        active = boolean("active") ?: return null,
        notes = string("notes"),
        createdAt = timestamp("createdAt") ?: return null,
        updatedAt = timestamp("updatedAt") ?: return null
    )
}

private fun Map<String, Any?>.string(field: String): String? = this[field] as? String

private fun Map<String, Any?>.boolean(field: String): Boolean? = this[field] as? Boolean

private inline fun <reified T : Enum<T>> Map<String, Any?>.enum(field: String): T? {
    val value = string(field) ?: return null
    return runCatching { enumValueOf<T>(value) }.getOrNull()
}

private fun Map<String, Any?>.stringList(field: String): List<String>? {
    val values = this[field] as? List<*> ?: return null
    return values.map { value -> value as? String ?: return null }
}

private fun Map<String, Any?>.localDate(field: String): LocalDate? {
    return string(field)?.let { value ->
        runCatching { LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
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
