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
    // ---- FASE 7k-3a: histórico de até dois períodos (docs/spec/31, seção "FASE 7k-3a") ----
    /**
     * Os até dois períodos de escala válidos mais recentes (anterior + atual),
     * mantidos por [SchedulePeriodHistoryPolicy]. [scale] acima continua sendo o
     * período SELECIONADO — o que Hoje/Escala/Alertas devem usar — derivado deste
     * histórico via `SchedulePeriodHistoryPolicy.select(schedulePeriods, hoje)` toda
     * vez que o histórico muda (import local) ou que o app é reaberto/sincronizado.
     */
    val schedulePeriods: List<ScaleParseResult> = emptyList(),
    val scheduleAssignments: List<ScheduleAssignment> = emptyList(),
    val plantao: PlantaoData? = null,
    val lastSyncAt: Instant? = null,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null,
    val memberNotFound: Boolean = false,
    val plantaoMessage: String? = null,
    // ---- FASE 7k-2: metadados leves de cache/sync (docs/spec/31-ANDROID-NOTIFICACOES-CACHE-SYNC.md) ----
    /** ID do período de escala ativo na última vez que foi confirmado (via checagem leve ou full sync). */
    val activeSchedulePeriodId: String? = null,
    /** `schedule_periods.updatedAt` do período acima, usado para detectar mudança sem baixar os assignments. */
    val activeScheduleUpdatedAt: Instant? = null,
    /** ID do período de plantão ativo na última vez que foi confirmado. */
    val activeOnCallPeriodId: String? = null,
    /** `oncall_periods.updatedAt` do período acima. */
    val activeOnCallUpdatedAt: Instant? = null,
    /** Última vez que os assignments (escala e/ou plantão) foram de fato baixados por inteiro. */
    val lastFullSyncAt: Instant? = null,
    /** Última vez que uma sincronização foi tentada, com sucesso ou não (inclui checagens leves). */
    val lastAttemptedSyncAt: Instant? = null,
    /** Quando este snapshot foi persistido em [LoggedScheduleCacheStorage]. */
    val cachedAt: Instant? = null,
    /** Versão do formato JSON do cache. Ver [LOGGED_SCHEDULE_CACHE_SCHEMA_VERSION]. */
    val cacheSchemaVersion: Int = LOGGED_SCHEDULE_CACHE_SCHEMA_VERSION
) {
    val hasScale: Boolean
        get() = scale?.days?.isNotEmpty() == true

    /** Derivado, não persistido — evita duplicar/desatualizar uma contagem separada. */
    val assignmentsCount: Int
        get() = scheduleAssignments.size

    /** Derivado, não persistido. */
    val onCallAssignmentsCount: Int
        get() = plantao?.shifts?.size ?: 0
}
