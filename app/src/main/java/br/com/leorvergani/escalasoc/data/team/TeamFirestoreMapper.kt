package br.com.leorvergani.escalasoc.data.team

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import java.time.Instant
import java.util.Date

fun TeamConfig.toFirestoreMap(): Map<String, Any?> = mapOf(
    "teamId" to teamId,
    "teamName" to teamName,
    "plantaoLabel" to plantaoLabel,
    "active" to active,
    "approverEmails" to approverEmails,
    "adminEmails" to adminEmails,
    "createdAt" to createdAt.toTimestamp(),
    "updatedAt" to updatedAt.toTimestamp()
)

fun DocumentSnapshot.toTeamConfigOrNull(): TeamConfig? {
    val data = data ?: return null
    return data.toTeamConfigOrNull()
}

fun Map<String, Any?>.toTeamConfigOrNull(): TeamConfig? {
    return TeamConfig(
        teamId = string("teamId") ?: return null,
        teamName = string("teamName") ?: return null,
        plantaoLabel = string("plantaoLabel") ?: return null,
        active = boolean("active") ?: return null,
        approverEmails = stringList("approverEmails") ?: return null,
        adminEmails = stringList("adminEmails") ?: return null,
        createdAt = timestamp("createdAt") ?: return null,
        updatedAt = timestamp("updatedAt") ?: return null
    )
}

private fun Map<String, Any?>.string(field: String): String? = this[field] as? String

private fun Map<String, Any?>.boolean(field: String): Boolean? = this[field] as? Boolean

private fun Map<String, Any?>.stringList(field: String): List<String>? {
    val values = this[field] as? List<*> ?: return null
    return values.map { value -> value as? String ?: return null }
}

private fun Map<String, Any?>.timestamp(field: String): Instant? {
    return (this[field] as? Timestamp)?.toDate()?.toInstant()
}

private fun Instant.toTimestamp(): Timestamp = Timestamp(Date.from(this))
