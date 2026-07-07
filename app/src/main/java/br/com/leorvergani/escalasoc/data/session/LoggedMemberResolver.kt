package br.com.leorvergani.escalasoc.data.session

import br.com.leorvergani.escalasoc.data.schedule.FirestoreMemberRepository
import br.com.leorvergani.escalasoc.data.schedule.Member
import br.com.leorvergani.escalasoc.data.schedule.MemberRepository
import java.text.Normalizer
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object LoggedMemberResolver {
    data class Resolution(
        val scaleName: String?,
        val member: Member?,
        val found: Boolean
    )

    suspend fun resolve(
        userEmail: String?,
        localCollaborators: List<String> = emptyList(),
        memberRepository: MemberRepository = FirestoreMemberRepository()
    ): Resolution {
        return runCatching {
            withContext(Dispatchers.IO) {
                if (userEmail.isNullOrBlank()) return@withContext Resolution(null, null, false)

                val normalizedEmail = userEmail.trim().lowercase()
                val emailPrefix = normalizedEmail.substringBefore("@")
                val matchedMember = memberRepository
                    .getActiveMemberByEmail(normalizedEmail)
                    .getOrNull()

                if (matchedMember != null) {
                    return@withContext Resolution(
                        scaleName = matchedMember.scaleName,
                        member = matchedMember,
                        found = true
                    )
                }

                val localMatch = localCollaborators.firstOrNull { collaborator ->
                    collaborator.normalizedKey() == emailPrefix.normalizedKey()
                }

                if (localMatch != null) {
                    return@withContext Resolution(scaleName = localMatch, member = null, found = true)
                }

                Resolution(null, null, false)
            }
        }.getOrElse {
            Resolution(null, null, false)
        }
    }

    suspend fun resolve(
        teamId: String,
        userEmail: String?,
        localCollaborators: List<String> = emptyList(),
        memberRepository: MemberRepository = FirestoreMemberRepository()
    ): Resolution {
        return runCatching {
            withContext(Dispatchers.IO) {
                if (userEmail.isNullOrBlank()) return@withContext Resolution(null, null, false)

                val normalizedEmail = userEmail.trim().lowercase()
                val emailPrefix = normalizedEmail.substringBefore("@")
                val members = memberRepository.listActiveMembers(teamId).getOrNull().orEmpty()

                val matchedMember = members.firstOrNull { member ->
                    member.email?.trim()?.lowercase() == normalizedEmail
                } ?: members.firstOrNull { member ->
                    member.scaleName.normalizedKey() == emailPrefix.normalizedKey()
                }

                if (matchedMember != null) {
                    return@withContext Resolution(
                        scaleName = matchedMember.scaleName,
                        member = matchedMember,
                        found = true
                    )
                }

                val localMatch = localCollaborators.firstOrNull { collaborator ->
                    collaborator.normalizedKey() == emailPrefix.normalizedKey()
                }

                if (localMatch != null) {
                    return@withContext Resolution(scaleName = localMatch, member = null, found = true)
                }

                Resolution(null, null, false)
            }
        }.getOrElse {
            Resolution(null, null, false)
        }
    }

    private fun String.normalizedKey(): String {
        val withoutAccents = Normalizer.normalize(this, Normalizer.Form.NFD)
            .replace(Regex("""\p{Mn}+"""), "")
        return withoutAccents.lowercase(Locale.ROOT).trim().replace(Regex("""\s+"""), "")
    }
}
