package br.com.leorvergani.escalasoc.data.demo

import br.com.leorvergani.escalasoc.data.team.TeamConfig
import java.time.Instant

enum class DemoUser(
    val email: String,
    val displayName: String,
    val scaleName: String,
    val role: String
) {
    REQUESTER(
        email = "testesoc.a@ici.tec.br",
        displayName = "Teste SOC A",
        scaleName = "testesoc.a",
        role = "solicitante"
    ),
    TARGET(
        email = "testesoc.b@ici.tec.br",
        displayName = "Teste SOC B",
        scaleName = "testesoc.b",
        role = "destino"
    ),
    APPROVER(
        email = "aprovador.soc@ici.tec.br",
        displayName = "Aprovador SOC",
        scaleName = "aprovador.soc",
        role = "aprovador"
    )
}

val DemoTeam: TeamConfig = TeamConfig(
    teamId = "soc-demo",
    teamName = "SOC DEMO",
    plantaoLabel = "Plantão",
    active = true,
    approverEmails = listOf(DemoUser.APPROVER.email),
    adminEmails = listOf(DemoUser.REQUESTER.email, DemoUser.APPROVER.email),
    createdAt = Instant.now(),
    updatedAt = Instant.now()
)
