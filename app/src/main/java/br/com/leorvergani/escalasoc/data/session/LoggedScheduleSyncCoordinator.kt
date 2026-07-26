package br.com.leorvergani.escalasoc.data.session

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.com.leorvergani.escalasoc.data.demo.DemoUser
import br.com.leorvergani.escalasoc.data.demo.loadDemoPlantao
import br.com.leorvergani.escalasoc.data.demo.loadDemoScale
import br.com.leorvergani.escalasoc.data.notifications.NotificationScheduler
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.data.schedule.ActiveScheduleGateway
import br.com.leorvergani.escalasoc.data.schedule.FirestoreOnCallRepository
import br.com.leorvergani.escalasoc.data.schedule.FirestoreScheduleRepository
import br.com.leorvergani.escalasoc.data.schedule.OnCallPeriod
import br.com.leorvergani.escalasoc.data.schedule.SchedulePeriod
import br.com.leorvergani.escalasoc.data.schedule.ScheduleAssignment
import br.com.leorvergani.escalasoc.data.storage.PlantaoLocalStorage
import br.com.leorvergani.escalasoc.data.team.FirestoreTeamRepository
import br.com.leorvergani.escalasoc.domain.model.PlantaoData
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

object LoggedScheduleSyncCoordinator {
    var state by mutableStateOf(LoggedScheduleState())
        private set

    private val syncMutex = Mutex()

    suspend fun restoreCachedOrLocal(context: Context) {
        val appContext = context.applicationContext
        val userEmail = UserSession.userEmail
        if (isDemoEmail(userEmail)) {
            state = demoState(appContext)
            return
        }

        val cached = withContext(Dispatchers.IO) {
            LoggedScheduleCacheStorage(appContext).load(userEmail)
        }
        if (cached != null && !ScaleSession.lastParseResult.hasNewerPeriodThan(cached.scale)) {
            applySelectedCollaborator(cached)
            cached.scale?.let { NotificationScheduler(appContext).reschedule(it) }
            Log.d(LogTag, "Cache carregado (schemaVersion=${cached.cacheSchemaVersion}, cachedAt=${cached.cachedAt}, assignments=${cached.assignmentsCount}, onCall=${cached.onCallAssignmentsCount}).")
            state = cached.copy(isLoading = false, errorMessage = null, feedbackMessage = null)
            return
        }

        state = localFallbackState(appContext)
    }

    /**
     * Aplica imediatamente uma escala importada localmente (manual ou Dropbox) ao
     * estado consumido por Hoje/Escala, sem esperar o próximo [refresh]. Evita que
     * um cache Firebase antigo, já residente em memória desde a abertura do app,
     * continue sendo mostrado depois de uma nova importação bem-sucedida (FASE 7k-3).
     */
    fun applyLocalImport(result: ScaleParseResult) {
        if (result.days.isEmpty()) return
        state = state.copy(
            isLoading = false,
            source = ScheduleSource.LOCAL,
            scaleName = result.selectedCollaborator ?: state.scaleName,
            scale = result,
            errorMessage = null,
            feedbackMessage = null,
            memberNotFound = false,
            activeSchedulePeriodId = null,
            activeScheduleUpdatedAt = null
        )
    }

    /**
     * Sincroniza a escala/plantão do usuário logado.
     *
     * FASE 7k-2: por padrão ([forceFull] = false) primeiro faz uma checagem
     * leve dos metadados do período ativo (`schedule_periods`/`oncall_periods`,
     * só o documento do período, sem assignments) e só baixa os dados
     * completos se algo realmente mudou desde a última sincronização. Se os
     * metadados não puderem ser lidos com confiança, ou [forceFull] = true,
     * cai para o comportamento anterior (full sync). Ver docs/spec/31-
     * ANDROID-NOTIFICACOES-CACHE-SYNC.md, seção "FASE 7k-2".
     */
    suspend fun refresh(context: Context, showMessage: Boolean = false, forceFull: Boolean = false): LoggedScheduleState {
        val appContext = context.applicationContext
        if (!syncMutex.tryLock()) {
            if (showMessage) {
                state = state.copy(feedbackMessage = "Atualização já em andamento.")
            }
            Log.d(LogTag, "Sync ignorado: já havia uma sincronização em andamento.")
            return state
        }

        val previous = state
        state = previous.copy(isLoading = true, errorMessage = null, feedbackMessage = null)
        val attemptedAt = Instant.now()
        return try {
            val userEmail = UserSession.userEmail?.trim()?.lowercase()
            if (userEmail.isNullOrBlank()) {
                state = localFallbackState(appContext)
                return state
            }
            if (isDemoEmail(userEmail)) {
                state = demoState(appContext).copy(
                    feedbackMessage = if (showMessage) "Modo Demo não usa o Firebase." else null
                )
                return state
            }

            val localCollaborators = previous.scale?.collaborators
                ?: ScaleSession.lastParseResult?.collaborators
                ?: emptyList()
            val initialResolution = LoggedMemberResolver.resolve(
                userEmail = userEmail,
                localCollaborators = localCollaborators
            )
            val resolution = if (initialResolution.found) {
                initialResolution
            } else {
                LoggedMemberResolver.resolve(
                    teamId = previous.teamId ?: DefaultTeamId,
                    userEmail = userEmail,
                    localCollaborators = localCollaborators
                )
            }
            val member = resolution.member
            val teamId = member?.teamId ?: previous.teamId ?: DefaultTeamId
            val scaleName = resolution.scaleName
                ?: previous.scaleName
                ?: ScaleSession.selectedCollaborator
            val sameTeamAsCache = previous.teamId == teamId

            val team = FirestoreTeamRepository()
                .getTeamById(teamId)
                .getOrNull()
                ?: previous.team

            val scheduleRepository = FirestoreScheduleRepository()
            val onCallRepository = FirestoreOnCallRepository()
            val fallback = fallbackFrom(previous, appContext)

            // ---- Escala: checagem leve, depois decide se baixa tudo ----
            val schedulePeriodCheck = runCatching { scheduleRepository.getActiveSchedulePeriod(teamId).getOrThrow() }
            val currentSchedulePeriod = schedulePeriodCheck.getOrNull()
            val scheduleUnchanged = !forceFull &&
                sameTeamAsCache &&
                previous.hasScale &&
                schedulePeriodCheck.isSuccess &&
                isPeriodCurrent(currentSchedulePeriod?.toMetadata(), previous.activeSchedulePeriodId, previous.activeScheduleUpdatedAt)

            var scheduleFetchedFresh = false
            var freshlyFetchedScale: ScaleParseResult? = null
            val scale: ScaleParseResult?
            val assignments: List<ScheduleAssignment>
            val source: ScheduleSource
            val activeSchedulePeriodId: String?
            val activeScheduleUpdatedAt: Instant?
            var scheduleOk: Boolean
            var scheduleFailed = false

            if (scheduleUnchanged) {
                Log.d(LogTag, "Escala do time $teamId sem alteração (período ${previous.activeSchedulePeriodId}); mantendo cache, sem baixar assignments.")
                scale = previous.scale
                assignments = previous.scheduleAssignments
                source = previous.source
                activeSchedulePeriodId = previous.activeSchedulePeriodId
                activeScheduleUpdatedAt = previous.activeScheduleUpdatedAt
                scheduleOk = true
            } else {
                val scheduleResult = ActiveScheduleGateway.loadActiveScheduleSnapshot(
                    teamId = teamId,
                    expectedScaleName = scaleName,
                    fallbackCollaborator = previous.scaleName ?: ScaleSession.selectedCollaborator,
                    userEmail = userEmail,
                    scheduleRepository = scheduleRepository
                )
                val snapshot = scheduleResult.getOrNull()
                scheduleFailed = scheduleResult.isFailure
                scheduleOk = !scheduleFailed && snapshot != null
                scale = snapshot?.scale ?: fallback.scale
                assignments = snapshot?.assignments ?: fallback.scheduleAssignments
                source = if (snapshot?.scale != null) ScheduleSource.FIREBASE else fallback.source
                activeSchedulePeriodId = snapshot?.period?.periodId ?: previous.activeSchedulePeriodId
                activeScheduleUpdatedAt = snapshot?.period?.updatedAt ?: previous.activeScheduleUpdatedAt
                if (snapshot != null) {
                    scheduleFetchedFresh = true
                    freshlyFetchedScale = snapshot.scale
                    Log.d(LogTag, "Escala do time $teamId sincronizada por completo (período ${snapshot.period.periodId}, ${snapshot.assignments.size} assignment(s)).")
                }
            }

            // ---- Plantão: mesma lógica, independente da escala ----
            val onCallPeriodCheck = runCatching { onCallRepository.getActiveOnCallPeriod(teamId).getOrThrow() }
            val currentOnCallPeriod = onCallPeriodCheck.getOrNull()
            val onCallUnchanged = !forceFull &&
                sameTeamAsCache &&
                previous.plantao != null &&
                onCallPeriodCheck.isSuccess &&
                isPeriodCurrent(currentOnCallPeriod?.toMetadata(), previous.activeOnCallPeriodId, previous.activeOnCallUpdatedAt)

            var onCallFetchedFresh = false
            val plantao: PlantaoData?
            val activeOnCallPeriodId: String?
            val activeOnCallUpdatedAt: Instant?
            val plantaoMessage: String?
            val onCallOk: Boolean

            if (onCallUnchanged) {
                Log.d(LogTag, "Plantão do time $teamId sem alteração (período ${previous.activeOnCallPeriodId}); mantendo cache.")
                plantao = previous.plantao
                activeOnCallPeriodId = previous.activeOnCallPeriodId
                activeOnCallUpdatedAt = previous.activeOnCallUpdatedAt
                plantaoMessage = previous.plantaoMessage
                onCallOk = true
            } else {
                val onCallResult = ActiveScheduleGateway.loadActiveOnCallResult(teamId, onCallRepository)
                onCallOk = onCallResult.isSuccess
                plantao = if (onCallResult.isSuccess) onCallResult.getOrNull() else fallback.plantao
                activeOnCallPeriodId = if (onCallResult.isSuccess) currentOnCallPeriod?.periodId else previous.activeOnCallPeriodId
                activeOnCallUpdatedAt = if (onCallResult.isSuccess) currentOnCallPeriod?.updatedAt else previous.activeOnCallUpdatedAt
                plantaoMessage = when {
                    onCallResult.isFailure && fallback.plantao != null -> "Não foi possível atualizar o plantão. Mantendo dados salvos."
                    onCallResult.isFailure -> "Não foi possível atualizar o plantão."
                    onCallResult.getOrNull() == null -> "Nenhum plantão publicado para seu time"
                    else -> null
                }
                if (onCallResult.isSuccess) {
                    onCallFetchedFresh = true
                    Log.d(LogTag, "Plantão do time $teamId sincronizado por completo (período ${currentOnCallPeriod?.periodId}).")
                }
            }

            val errorMessage = when {
                scheduleFailed && fallback.hasScale -> "Não foi possível atualizar. Mantendo dados salvos."
                scheduleFailed -> "Não foi possível atualizar a escala."
                !scheduleOk && fallback.hasScale -> "Nenhuma escala ativa no Firebase. Mantendo dados salvos."
                !scheduleOk -> "Nenhuma escala ativa publicada para seu time."
                else -> null
            }

            val contentConfirmedCurrent = scheduleOk || onCallOk
            val syncedAt = if (contentConfirmedCurrent) Instant.now() else fallback.lastSyncAt
            val fullSyncHappened = scheduleFetchedFresh || onCallFetchedFresh

            val nextState = LoggedScheduleState(
                isLoading = false,
                source = source,
                member = member ?: fallback.member,
                team = team,
                teamId = teamId,
                scaleName = scale?.selectedCollaborator ?: scaleName,
                scale = scale,
                scheduleAssignments = assignments,
                plantao = plantao,
                lastSyncAt = syncedAt,
                errorMessage = errorMessage,
                feedbackMessage = if (showMessage) {
                    when {
                        fullSyncHappened -> "Dados atualizados"
                        scheduleUnchanged && onCallUnchanged -> "Nenhuma alteração encontrada"
                        contentConfirmedCurrent -> "Dados atualizados"
                        else -> "Não foi possível atualizar. Mantendo dados salvos."
                    }
                } else {
                    null
                },
                memberNotFound = !resolution.found && scale == null,
                plantaoMessage = plantaoMessage,
                activeSchedulePeriodId = activeSchedulePeriodId,
                activeScheduleUpdatedAt = activeScheduleUpdatedAt,
                activeOnCallPeriodId = activeOnCallPeriodId,
                activeOnCallUpdatedAt = activeOnCallUpdatedAt,
                lastFullSyncAt = if (fullSyncHappened) Instant.now() else previous.lastFullSyncAt,
                lastAttemptedSyncAt = attemptedAt,
                cachedAt = if (contentConfirmedCurrent) attemptedAt else previous.cachedAt
            )

            applySelectedCollaborator(nextState)
            freshlyFetchedScale?.let { NotificationScheduler(appContext).reschedule(it) }
            if (contentConfirmedCurrent) {
                LoggedScheduleCacheStorage(appContext).save(userEmail, nextState)
            }
            state = nextState
            nextState
        } catch (error: Throwable) {
            Log.w(LogTag, "Falha no sync global da escala", error)
            val fallback = fallbackFrom(previous, appContext)
            state = fallback.copy(
                isLoading = false,
                lastAttemptedSyncAt = attemptedAt,
                errorMessage = "Não foi possível atualizar. Mantendo dados salvos.",
                feedbackMessage = if (showMessage) "Não foi possível atualizar. Mantendo dados salvos." else null
            )
            state
        } finally {
            syncMutex.unlock()
        }
    }

    fun clearState() {
        state = LoggedScheduleState()
    }

    private suspend fun fallbackFrom(previous: LoggedScheduleState, context: Context): LoggedScheduleState {
        if (previous.hasScale || previous.plantao != null) {
            return previous.copy(isLoading = false, errorMessage = null, feedbackMessage = null)
        }
        return localFallbackState(context)
    }

    private suspend fun localFallbackState(context: Context): LoggedScheduleState {
        val localPlantao = withContext(Dispatchers.IO) {
            PlantaoLocalStorage(context.applicationContext).load()
        }
        val localScale = ScaleSession.lastParseResult
        return LoggedScheduleState(
            source = if (localScale != null) ScheduleSource.LOCAL else ScheduleSource.NONE,
            scaleName = localScale?.selectedCollaborator ?: ScaleSession.selectedCollaborator,
            scale = localScale,
            plantao = localPlantao
        )
    }

    private suspend fun demoState(context: Context): LoggedScheduleState {
        val demoUser = DemoUser.entries.firstOrNull { demo ->
            demo.email.equals(UserSession.userEmail?.trim(), ignoreCase = true)
        }
        if (demoUser != null && ScaleSession.lastParseResult == null) {
            withContext(Dispatchers.IO) {
                loadDemoScale(context.applicationContext, demoUser.scaleName)
                loadDemoPlantao(context.applicationContext)
            }
        }
        val demoPlantao = withContext(Dispatchers.IO) {
            PlantaoLocalStorage(context.applicationContext).load()
        }
        val scale = ScaleSession.lastParseResult
        return LoggedScheduleState(
            source = ScheduleSource.DEMO,
            teamId = "soc-demo",
            scaleName = scale?.selectedCollaborator ?: ScaleSession.selectedCollaborator,
            scale = scale,
            plantao = demoPlantao
        )
    }

    private fun applySelectedCollaborator(nextState: LoggedScheduleState) {
        nextState.scaleName
            ?.takeIf { it.isNotBlank() }
            ?.let { ScaleSession.selectedCollaborator = it }
    }

    private fun isDemoEmail(email: String?): Boolean {
        val normalizedEmail = email?.trim()?.lowercase() ?: return false
        return DemoUser.entries.any { it.email.equals(normalizedEmail, ignoreCase = true) }
    }

    /**
     * Um arquivo importado localmente (manual ou Dropbox) não pode ficar preso
     * atrás de um cache Firebase salvo antes dele: só vale a pena usar o cache se
     * ele não estiver, ele mesmo, desatualizado em relação ao período já importado.
     */
    private fun ScaleParseResult?.hasNewerPeriodThan(other: ScaleParseResult?): Boolean {
        val localEnd = this?.periodEnd ?: return false
        val otherEnd = other?.periodEnd ?: return true
        return localEnd.isAfter(otherEnd)
    }

    /** Metadados mínimos para comparar se um período mudou, sem depender do tipo concreto. */
    private data class PeriodMetadata(val periodId: String, val active: Boolean, val updatedAt: Instant)

    private fun SchedulePeriod.toMetadata() = PeriodMetadata(periodId, active, updatedAt)
    private fun OnCallPeriod.toMetadata() = PeriodMetadata(periodId, active, updatedAt)

    private fun isPeriodCurrent(current: PeriodMetadata?, previousPeriodId: String?, previousUpdatedAt: Instant?): Boolean {
        if (current == null || !current.active) return false
        if (previousPeriodId == null || previousUpdatedAt == null) return false
        return current.periodId == previousPeriodId && current.updatedAt == previousUpdatedAt
    }

    private const val DefaultTeamId = "soc"
    private const val LogTag = "EscalaSOCGlobalSync"
}
