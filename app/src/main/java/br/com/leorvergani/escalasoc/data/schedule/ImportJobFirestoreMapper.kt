package br.com.leorvergani.escalasoc.data.schedule

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import java.time.Instant
import java.util.Date

fun ImportJob.toFirestoreMap(): Map<String, Any?> = mapOf(
    "jobId" to jobId,
    "teamId" to teamId,
    "sourceFileId" to sourceFileId,
    "importType" to importType.name,
    "startedAt" to startedAt.toTimestamp(),
    "finishedAt" to finishedAt?.toTimestamp(),
    "status" to status.name,
    "warnings" to warnings,
    "errors" to errors,
    "createdAssignmentsCount" to createdAssignmentsCount,
    "createdBy" to createdBy,
    "createdAt" to createdAt.toTimestamp(),
    "updatedAt" to updatedAt.toTimestamp()
)

fun DocumentSnapshot.toImportJobOrNull(): ImportJob? {
    val data = data ?: return null
    return data.toImportJobOrNull()
}

fun Map<String, Any?>.toImportJobOrNull(): ImportJob? {
    return ImportJob(
        jobId = string("jobId") ?: return null,
        teamId = string("teamId") ?: return null,
        sourceFileId = string("sourceFileId"),
        importType = enum<SourceFileType>("importType") ?: return null,
        startedAt = timestamp("startedAt") ?: return null,
        finishedAt = timestamp("finishedAt"),
        status = enum<ImportJobStatus>("status") ?: return null,
        warnings = stringList("warnings") ?: return null,
        errors = stringList("errors") ?: return null,
        createdAssignmentsCount = int("createdAssignmentsCount") ?: return null,
        createdBy = string("createdBy"),
        createdAt = timestamp("createdAt") ?: return null,
        updatedAt = timestamp("updatedAt") ?: return null
    )
}

private fun Map<String, Any?>.string(field: String): String? = this[field] as? String

private fun Map<String, Any?>.boolean(field: String): Boolean? = this[field] as? Boolean

private fun Map<String, Any?>.int(field: String): Int? = (this[field] as? Number)?.toInt()

private inline fun <reified T : Enum<T>> Map<String, Any?>.enum(field: String): T? {
    val value = string(field) ?: return null
    return runCatching { enumValueOf<T>(value) }.getOrNull()
}

private fun Map<String, Any?>.stringList(field: String): List<String>? {
    val values = this[field] as? List<*> ?: return null
    return values.map { value -> value as? String ?: return null }
}

private fun Map<String, Any?>.timestamp(field: String): Instant? {
    return (this[field] as? Timestamp)?.toDate()?.toInstant()
}

private fun Instant.toTimestamp(): Timestamp = Timestamp(Date.from(this))
