package br.com.leorvergani.escalasoc.data.schedule

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import java.time.Instant
import java.util.Date

fun SourceFileRecord.toFirestoreMap(): Map<String, Any?> = mapOf(
    "sourceFileId" to sourceFileId,
    "teamId" to teamId,
    "fileName" to fileName,
    "fileType" to fileType.name,
    "storagePath" to storagePath,
    "importedAt" to importedAt?.toTimestamp(),
    "importedBy" to importedBy,
    "parserVersion" to parserVersion,
    "checksum" to checksum,
    "status" to status.name,
    "errors" to errors,
    "warnings" to warnings,
    "createdAt" to createdAt.toTimestamp(),
    "updatedAt" to updatedAt.toTimestamp()
)

fun DocumentSnapshot.toSourceFileRecordOrNull(): SourceFileRecord? {
    val data = data ?: return null
    return data.toSourceFileRecordOrNull()
}

fun Map<String, Any?>.toSourceFileRecordOrNull(): SourceFileRecord? {
    return SourceFileRecord(
        sourceFileId = string("sourceFileId") ?: return null,
        teamId = string("teamId") ?: return null,
        fileName = string("fileName") ?: return null,
        fileType = enum<SourceFileType>("fileType") ?: return null,
        storagePath = string("storagePath"),
        importedAt = timestamp("importedAt"),
        importedBy = string("importedBy"),
        parserVersion = string("parserVersion"),
        checksum = string("checksum"),
        status = enum<ImportJobStatus>("status") ?: return null,
        errors = stringList("errors") ?: return null,
        warnings = stringList("warnings") ?: return null,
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

private fun Map<String, Any?>.timestamp(field: String): Instant? {
    return (this[field] as? Timestamp)?.toDate()?.toInstant()
}

private fun Instant.toTimestamp(): Timestamp = Timestamp(Date.from(this))
