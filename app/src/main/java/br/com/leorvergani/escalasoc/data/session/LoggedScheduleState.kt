package br.com.leorvergani.escalasoc.data.session

import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.data.schedule.Member
import br.com.leorvergani.escalasoc.data.schedule.ScheduleAssignment
import br.com.leorvergani.escalasoc.data.team.TeamConfig
import br.com.leorvergani.escalasoc.domain.model.PlantaoData
import java.time.Instant

enum class ScheduleSource {
    FIREBASE,
    LOCAL,
    DEMO,
    NONE
}

data class LoggedScheduleState(
    val isLoading: Boolean = false,
    val source: ScheduleSource = ScheduleSource.NONE,
    val member: Member? = null,
    val team: TeamConfig? = null,
    val teamId: String? = null,
    val scaleName: String? = null,
    val scale: ScaleParseResult? = null,
    val scheduleAssignments: List<ScheduleAssignment> = emptyList(),
    val plantao: PlantaoData? = null,
    val lastSyncAt: Instant? = null,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null,
    val memberNotFound: Boolean = false,
    val plantaoMessage: String? = null
) {
    val hasScale: Boolean
        get() = scale?.days?.isNotEmpty() == true
}
