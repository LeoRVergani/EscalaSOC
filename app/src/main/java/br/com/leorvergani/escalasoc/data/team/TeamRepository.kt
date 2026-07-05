package br.com.leorvergani.escalasoc.data.team

interface TeamRepository {
    suspend fun listActiveTeams(): Result<List<TeamConfig>>

    suspend fun getTeamById(teamId: String): Result<TeamConfig?>

    suspend fun createTeam(team: TeamConfig): Result<TeamConfig>

    suspend fun updateTeam(team: TeamConfig): Result<TeamConfig>

    suspend fun isApproverOfAnyActiveTeam(email: String): Result<Boolean>

    suspend fun listTeamsWhereApprover(email: String): Result<List<TeamConfig>>

    suspend fun isAdminOfAnyTeam(email: String): Result<Boolean>

    suspend fun listTeamsWhereAdmin(email: String): Result<List<TeamConfig>>
}
