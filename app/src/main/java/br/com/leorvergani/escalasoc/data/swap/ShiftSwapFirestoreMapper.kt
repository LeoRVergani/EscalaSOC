package br.com.leorvergani.escalasoc.data.swap

import br.com.leorvergani.escalasoc.domain.model.ShiftType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Date

fun ShiftSwapRequest.toFirestoreMap(): Map<String, Any?> = mapOf(
    "requesterEmail" to requester.email,
    "requesterName" to requester.displayName,
    "requesterScaleName" to requester.scaleName,
    "targetEmail" to target.email,
    "targetName" to target.displayName,
    "targetScaleName" to target.scaleName,
    "requesterShiftDate" to requesterShift.date.format(DateTimeFormatter.ISO_LOCAL_DATE),
    "requesterShiftType" to requesterShift.shiftType.name,
    "requesterShiftLabel" to requesterShift.label,
    "requesterShiftStart" to requesterShift.startTime?.format(DateTimeFormatter.ISO_LOCAL_TIME),
    "requesterShiftEnd" to requesterShift.endTime?.format(DateTimeFormatter.ISO_LOCAL_TIME),
    "targetShiftDate" to targetShift.date.format(DateTimeFormatter.ISO_LOCAL_DATE),
    "targetShiftType" to targetShift.shiftType.name,
    "targetShiftLabel" to targetShift.label,
    "targetShiftStart" to targetShift.startTime?.format(DateTimeFormatter.ISO_LOCAL_TIME),
    "targetShiftEnd" to targetShift.endTime?.format(DateTimeFormatter.ISO_LOCAL_TIME),
    "status" to status.name,
    "createdAt" to createdAt.toTimestamp(),
    "updatedAt" to updatedAt.toTimestamp(),
    "targetRespondedAt" to targetRespondedAt?.toTimestamp(),
    "coordinatorRespondedAt" to coordinatorRespondedAt?.toTimestamp(),
    "coordinatorEmail" to coordinatorEmail,
    "coordinatorName" to coordinatorName,
    "rejectReason" to rejectReason,
    "notes" to notes,
    "sourceScalePeriod" to sourceScalePeriod,
    "sourceScaleVersionOrImportDate" to sourceScaleVersionOrImportDate,
    "teamId" to teamId,
    "teamName" to teamName
)

fun DocumentSnapshot.toShiftSwapRequestOrNull(): ShiftSwapRequest? {
    val data = data ?: return null
    return data.toShiftSwapRequestOrNull(id)
}

fun Map<String, Any?>.toShiftSwapRequestOrNull(id: String): ShiftSwapRequest? {
    val status = string("status")?.let { value ->
        runCatching { ShiftSwapStatus.valueOf(value) }.getOrNull()
    } ?: return null

    val requesterShift = shiftSummary("requester") ?: return null
    val targetShift = shiftSummary("target") ?: return null

    return ShiftSwapRequest(
        id = id,
        requester = ShiftSwapParticipant(
            email = string("requesterEmail") ?: return null,
            displayName = string("requesterName"),
            scaleName = string("requesterScaleName")
        ),
        target = ShiftSwapParticipant(
            email = string("targetEmail") ?: return null,
            displayName = string("targetName"),
            scaleName = string("targetScaleName")
        ),
        requesterShift = requesterShift,
        targetShift = targetShift,
        status = status,
        createdAt = timestamp("createdAt") ?: return null,
        updatedAt = timestamp("updatedAt") ?: return null,
        targetRespondedAt = timestamp("targetRespondedAt"),
        coordinatorRespondedAt = timestamp("coordinatorRespondedAt"),
        coordinatorEmail = string("coordinatorEmail"),
        coordinatorName = string("coordinatorName"),
        rejectReason = string("rejectReason"),
        notes = string("notes"),
        sourceScalePeriod = string("sourceScalePeriod"),
        sourceScaleVersionOrImportDate = string("sourceScaleVersionOrImportDate"),
        teamId = string("teamId"),
        teamName = string("teamName")
    )
}

private fun Map<String, Any?>.shiftSummary(prefix: String): ShiftSwapShiftSummary? {
    val date = string("${prefix}ShiftDate")?.let { value ->
        runCatching { LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
    } ?: return null
    val shiftType = string("${prefix}ShiftType")?.toShiftTypeOrNull() ?: return null
    val label = string("${prefix}ShiftLabel") ?: return null

    return ShiftSwapShiftSummary(
        date = date,
        shiftType = shiftType,
        label = label,
        startTime = string("${prefix}ShiftStart")?.toLocalTimeOrNull(),
        endTime = string("${prefix}ShiftEnd")?.toLocalTimeOrNull()
    )
}

private fun String.toShiftTypeOrNull(): ShiftType? {
    return runCatching { ShiftType.valueOf(this) }.getOrNull()
        ?: ShiftType.entries.firstOrNull { it.code == this }
}

private fun String.toLocalTimeOrNull(): LocalTime? {
    return runCatching { LocalTime.parse(this, DateTimeFormatter.ISO_LOCAL_TIME) }.getOrNull()
}

private fun Map<String, Any?>.string(field: String): String? = this[field] as? String

private fun Map<String, Any?>.timestamp(field: String): Instant? {
    return (this[field] as? Timestamp)?.toDate()?.toInstant()
}

private fun Instant.toTimestamp(): Timestamp = Timestamp(Date.from(this))
