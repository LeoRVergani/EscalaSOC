package br.com.leorvergani.escalasoc.data.demo

import br.com.leorvergani.escalasoc.data.team.FirestoreTeamRepository
import br.com.leorvergani.escalasoc.data.team.TeamConfig
import br.com.leorvergani.escalasoc.data.team.TeamRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun createOrUpdateDemoTeam(): Result<TeamConfig> {
    return withContext(Dispatchers.IO) {
        val repository: TeamRepository = FirestoreTeamRepository()
        repository.createTeam(DemoTeam)
    }
}
