package br.com.leorvergani.escalasoc.data.schedule

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import java.time.Instant
import java.util.Date

fun Member.toFirestoreMap(): Map<String, Any?> = mapOf(
    "memberId" to memberId,
    "teamId" to teamId,
    "displayName" to displayName,
    "scaleName" to scaleName,
    "email" to email,
    "active" to active,
    "roles" to roles,
    "defaultWorkPatternId" to defaultWorkPatternId,
    "createdAt" to createdAt.toTimestamp(),
    "updatedAt" to updatedAt.toTimestamp()
)

fun DocumentSnapshot.toMemberOrNull(): Member? {
    val data = data ?: return null
    return data.toMemberOrNull()
}

fun Map<String, Any?>.toMemberOrNull(): Member? {
    return Member(
        memberId = string("memberId") ?: return null,
        teamId = string("teamId") ?: return null,
        displayName = string("displayName") ?: return null,
        scaleName = string("scaleName") ?: return null,
        email = string("email"),
        active = boolean("active") ?: return null,
        roles = stringList("roles") ?: return null,
        defaultWorkPatternId = string("defaultWorkPatternId"),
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
