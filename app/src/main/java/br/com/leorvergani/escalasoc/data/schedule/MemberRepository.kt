package br.com.leorvergani.escalasoc.data.schedule

interface MemberRepository {
    suspend fun listMembers(teamId: String): Result<List<Member>>

    suspend fun listActiveMembers(teamId: String): Result<List<Member>>

    suspend fun getActiveMemberByEmail(email: String): Result<Member?>

    suspend fun getMemberById(teamId: String, memberId: String): Result<Member?>

    suspend fun upsertMember(member: Member): Result<Unit>
}
