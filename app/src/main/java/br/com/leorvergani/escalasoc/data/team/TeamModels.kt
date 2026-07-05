package br.com.leorvergani.escalasoc.data.team

import java.time.Instant

data class TeamConfig(
    val teamId: String,
    val teamName: String,
    val plantaoLabel: String,
    val active: Boolean,
    val approverEmails: List<String>,
    val adminEmails: List<String>,
    val createdAt: Instant,
    val updatedAt: Instant
)

fun TeamConfig.hasApprover(email: String): Boolean {
    val normalizedEmail = email.normalizedEmail()
    return approverEmails.any { it.normalizedEmail() == normalizedEmail }
}

fun TeamConfig.hasAdmin(email: String): Boolean {
    val normalizedEmail = email.normalizedEmail()
    return adminEmails.any { it.normalizedEmail() == normalizedEmail }
}

private fun String.normalizedEmail(): String = trim().lowercase()
