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
import br.com.leorvergani.escalasoc.data.schedule.ActiveScheduleGateway
import br.com.leorvergani.escalasoc.data.storage.PlantaoLocalStorage
import br.com.leorvergani.escalasoc.data.team.FirestoreTeamRepository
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
        if (cached != null) {
            applySelectedCollaborator(cached)
            cached.scale?.let { NotificationScheduler(appContext).reschedule(it) }
            state = cached.copy(isLoading = false, errorMessage = null, feedbackMessage = null)
            return
        }

        state = localFallbackState(appContext)
    }

    suspend fun refresh(context: Context, showMessage: Boolean = false): LoggedScheduleState {
        val appContext = context.applicationContext
        if (!syncMutex.tryLock()) {
            if (showMessage) {
                state = state.copy(feedbackMessage = "Atualização já em andamento.")
            }
            return state
        }

        val previous = state
        state = previous.copy(isLoading = true, errorMessage = null, feedbackMessage = null)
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

            val team = FirestoreTeamRepository()
                .getTeamById(teamId)
                .getOrNull()
                ?: previous.team

            val scheduleResult = ActiveScheduleGateway.loadActiveScheduleSnapshot(
                teamId = teamId,
                expectedScaleName = scaleName,
                fallbackCollaborator = previous.scaleName ?: ScaleSession.selectedCollaborator,
                userEmail = userEmail
            )
            val onCallResult = ActiveScheduleGateway.loadActiveOnCallResult(teamId)
            val fallback = fallbackFrom(previous, appContext)

            val snapshot = scheduleResult.getOrNull()
            val scheduleFailed = scheduleResult.isFailure
            val scale = snapshot?.scale ?: fallback.scale
            val assignments = snapshot?.assignments ?: fallback.scheduleAssignments
            val source = if (snapshot?.scale != null) ScheduleSource.FIREBASE else fallback.source

            val plantao = when {
                onCallResult.isSuccess -> onCallResult.getOrNull()
                else -> fallback.plantao
            }
            val plantaoMessage = when {
                onCallResult.isFailure && fallback.plantao != null -> "Não foi possível atualizar o plantão. Mantendo dados salvos."
                onCallResult.isFailure -> "Não foi possível atualizar o plantão."
                onCallResult.getOrNull() == null -> "Nenhum plantão publicado para seu time"
                else -> null
            }

            val errorMessage = when {
                scheduleFailed && fallback.hasScale -> "Não foi possível atualizar. Mantendo dados salvos."
                scheduleFailed -> "Não foi possível atualizar a escala."
                snapshot == null && fallback.hasScale -> "Nenhuma escala ativa no Firebase. Mantendo dados salvos."
                snapshot == null -> "Nenhuma escala ativa publicada para seu time."
                else -> null
            }

            val syncedAt = if (snapshot != null || onCallResult.isSuccess) Instant.now() else fallback.lastSyncAt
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
                    if (snapshot != null || onCallResult.isSuccess) {
                        "Dados atualizados"
                    } else {
                        "Não foi possível atualizar. Mantendo dados salvos."
                    }
                } else {
                    null
                },
                memberNotFound = !resolution.found && scale == null,
                plantaoMessage = plantaoMessage
            )

            applySelectedCollaborator(nextState)
            if (snapshot != null) {
                NotificationScheduler(appContext).reschedule(snapshot.scale)
                LoggedScheduleCacheStorage(appContext).save(userEmail, nextState)
            }
            state = nextState
            nextState
        } catch (error: Throwable) {
            Log.w(LogTag, "Falha no sync global da escala", error)
            val fallback = fallbackFrom(previous, appContext)
            state = fallback.copy(
                isLoading = false,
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

    private const val DefaultTeamId = "soc"
    private const val LogTag = "EscalaSOCGlobalSync"
}
