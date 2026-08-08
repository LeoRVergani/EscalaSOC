package br.com.leorvergani.escalasoc.data.session

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.com.leorvergani.escalasoc.data.demo.DemoUser
import br.com.leorvergani.escalasoc.data.demo.loadDemoPlantao
import br.com.leorvergani.escalasoc.data.demo.loadDemoScale
import br.com.leorvergani.escalasoc.data.escalaici.EscalaIciAuthManager
import br.com.leorvergani.escalasoc.data.escalaici.EscalaIciScheduleGateway
import br.com.leorvergani.escalasoc.data.escalaici.EscalaIciScheduleResult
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
import java.time.LocalDate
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
        state = restoreMergedLocalState(appContext)
    }

    /**
     * Aplica imediatamente uma escala importada localmente (manual ou Dropbox) ao
     * estado consumido por Hoje/Escala, sem esperar o próximo [refresh]. Evita que
     * um cache Firebase antigo, já residente em memória desde a abertura do app,
     * continue sendo mostrado depois de uma nova importação bem-sucedida (FASE 7k-3).
     *
     * FASE 7k-3a: em vez de substituir [LoggedScheduleState.scale] diretamente, funde
     * [result] no histórico de até dois períodos ([SchedulePeriodHistoryPolicy]) e só
     * então recalcula qual período fica selecionado para a data de hoje — assim uma
     * importação de um período futuro não apaga o período em vigor hoje, e vice-versa.
     * O histórico é persistido de imediato (chave de convidado quando não há login,
     * ver [cacheKeyFor]) para sobreviver a um `force-stop`, mesmo sem Firebase.
     *
     * Funde com [state.schedulePeriods] **e** com o que já estiver salvo em disco antes
     * de decidir o resultado — não confia só no em-memória. Logo após um `force-stop`,
     * `state` começa vazio até algo o preencher; se esta função só olhasse `state`,
     * qualquer chamada nesse momento (ex.: `ScaleSessionCoordinator.loadPersistedScale`
     * no início do app) fundiria a partir de um histórico vazio e regravaria o cache
     * em disco com um único período, apagando o outro que já estava persistido — um bug
     * real encontrado durante a validação manual desta fase, independente da ordem dos
     * `LaunchedEffect` em `AuthGate.kt`.
     */
    fun applyLocalImport(context: Context, result: ScaleParseResult) {
        if (result.days.isEmpty()) return
        val appContext = context.applicationContext
        val cachedPeriods = LoggedScheduleCacheStorage(appContext).load(cacheKeyFor(UserSession.userEmail))
            ?.schedulePeriods
            .orEmpty()
        val basePeriods = state.schedulePeriods.fold(cachedPeriods) { acc, period ->
            SchedulePeriodHistoryPolicy.withIncoming(acc, period)
        }
        val mergedPeriods = SchedulePeriodHistoryPolicy.withIncoming(basePeriods, result)
        val selected = SchedulePeriodHistoryPolicy.select(mergedPeriods, LocalDate.now()) ?: result
        val importedIsSelected = SchedulePeriodHistoryPolicy.samePeriod(selected, result)
        val nextState = state.copy(
            isLoading = false,
            source = if (importedIsSelected) ScheduleSource.LOCAL else state.source,
            scaleName = selected.selectedCollaborator ?: state.scaleName,
            scale = selected,
            schedulePeriods = mergedPeriods,
            // Assignments do Firebase nunca correspondem a um ScaleParseResult local;
            // só ficam válidos aqui se o período selecionado continuar sendo o mesmo
            // de antes (import não mudou qual período está em vigor).
            scheduleAssignments = if (importedIsSelected) emptyList() else state.scheduleAssignments,
            errorMessage = null,
            feedbackMessage = null,
            memberNotFound = false,
            activeSchedulePeriodId = if (importedIsSelected) null else state.activeSchedulePeriodId,
            activeScheduleUpdatedAt = if (importedIsSelected) null else state.activeScheduleUpdatedAt,
            cachedAt = Instant.now()
        )
        state = nextState
        LoggedScheduleCacheStorage(appContext).save(cacheKeyFor(UserSession.userEmail), nextState)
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
                state = restoreMergedLocalState(appContext)
                return state
            }
            if (isDemoEmail(userEmail)) {
                state = demoState(appContext).copy(
                    feedbackMessage = if (showMessage) "Modo Demo não usa o Firebase." else null
                )
                return state
            }

            // Caminho novo (contrato Escala-ICI: usuarios/equipes/tiposTurno/turnosMes),
            // só ativo quando existe sessão Firebase Auth de teste/staging — hoje isso
            // nunca acontece em produção (MSAL não cria sessão Firebase Auth), então o
            // caminho legado abaixo continua byte-a-byte igual para todo usuário real.
            // Ver CHECKPOINT-PRE-MIGRACAO-ESCALASOC-FIREBASE-ATUAL.md (AUTH_PRODUCAO_PENDENTE).
            EscalaIciAuthManager().currentUser()?.let { firebaseUser ->
                val result = EscalaIciScheduleGateway.loadCurrentSchedule(firebaseUser)
                state = stateFromEscalaIci(result, previous, showMessage, attemptedAt, appContext, userEmail)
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

            // FASE 7k-3a (Hipótese 1): o período ativo retornado pelo Firestore nunca é
            // aceito incondicionalmente — funde no histórico de até dois períodos e só
            // então decide qual fica selecionado para hoje. Um período Firebase mais
            // antigo (ex.: time ainda não republicou o mês novo) não apaga um período
            // local mais novo; ele só passa a conviver como período anterior. Se o time
            // mudou (login de outra pessoa/time), não arrasta o histórico do time
            // anterior — começa vazio para não misturar escalas de times diferentes.
            val previousPeriodsForMerge = if (sameTeamAsCache) previous.schedulePeriods else emptyList()
            val mergedSchedulePeriods = scale?.let { SchedulePeriodHistoryPolicy.withIncoming(previousPeriodsForMerge, it) }
                ?: previousPeriodsForMerge
            val selectedScale = SchedulePeriodHistoryPolicy.select(mergedSchedulePeriods, LocalDate.now())
            val selectedAssignments = when {
                SchedulePeriodHistoryPolicy.samePeriod(selectedScale, scale) -> assignments
                SchedulePeriodHistoryPolicy.samePeriod(selectedScale, previous.scale) -> previous.scheduleAssignments
                else -> emptyList()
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
                scaleName = selectedScale?.selectedCollaborator ?: scaleName,
                scale = selectedScale,
                schedulePeriods = mergedSchedulePeriods,
                scheduleAssignments = selectedAssignments,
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
                memberNotFound = !resolution.found && selectedScale == null,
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
            // Reagenda pelo período SELECIONADO (o que Hoje/Escala mostram), não pelo
            // que acabou de ser baixado — com o histórico de dois períodos, o que foi
            // baixado agora pode não ser o que está em vigor hoje.
            if (scheduleFetchedFresh) {
                selectedScale?.let { NotificationScheduler(appContext).reschedule(it) }
            }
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

    /**
     * Converte o resultado tipado de [EscalaIciScheduleGateway] em [LoggedScheduleState],
     * seguindo o mesmo padrão de mensagens/fallback do caminho legado (seção 11 do
     * prompt mestre: nenhum erro pode derrubar a Activity nem vazar stack trace).
     */
    private suspend fun stateFromEscalaIci(
        result: EscalaIciScheduleResult,
        previous: LoggedScheduleState,
        showMessage: Boolean,
        attemptedAt: Instant,
        context: Context,
        userEmail: String
    ): LoggedScheduleState = when (result) {
        is EscalaIciScheduleResult.Sucesso -> {
            val nextState = previous.copy(
                isLoading = false,
                source = ScheduleSource.FIREBASE,
                teamId = result.equipeId,
                scaleName = result.scale.selectedCollaborator ?: previous.scaleName,
                scale = result.scale,
                schedulePeriods = listOf(result.scale),
                scheduleAssignments = emptyList(),
                lastSyncAt = Instant.now(),
                errorMessage = null,
                feedbackMessage = if (showMessage) "Dados atualizados" else null,
                memberNotFound = false,
                lastFullSyncAt = Instant.now(),
                lastAttemptedSyncAt = attemptedAt,
                cachedAt = attemptedAt
            )
            applySelectedCollaborator(nextState)
            LoggedScheduleCacheStorage(context).save(userEmail, nextState)
            nextState
        }
        EscalaIciScheduleResult.UsuarioNaoEncontrado -> previous.copy(
            isLoading = false,
            lastAttemptedSyncAt = attemptedAt,
            errorMessage = "Seu login não está cadastrado na escala.",
            feedbackMessage = if (showMessage) "Seu login não está cadastrado na escala." else null
        )
        EscalaIciScheduleResult.UsuarioInativo -> previous.copy(
            isLoading = false,
            lastAttemptedSyncAt = attemptedAt,
            errorMessage = "Seu cadastro está inativo.",
            feedbackMessage = if (showMessage) "Seu cadastro está inativo." else null
        )
        EscalaIciScheduleResult.SemEscalaPublicada -> {
            val fallback = fallbackFrom(previous, context)
            val message = if (fallback.hasScale) {
                "Nenhuma escala publicada foi encontrada para você. Mantendo dados salvos."
            } else {
                "Nenhuma escala publicada foi encontrada para você."
            }
            fallback.copy(
                isLoading = false,
                lastAttemptedSyncAt = attemptedAt,
                errorMessage = message,
                feedbackMessage = if (showMessage) message else null
            )
        }
        EscalaIciScheduleResult.PermissaoNegada -> {
            val fallback = fallbackFrom(previous, context)
            fallback.copy(
                isLoading = false,
                lastAttemptedSyncAt = attemptedAt,
                errorMessage = "Sem permissão para acessar a escala.",
                feedbackMessage = if (showMessage) "Sem permissão para acessar a escala." else null
            )
        }
        EscalaIciScheduleResult.SemConexao -> {
            val fallback = fallbackFrom(previous, context)
            fallback.copy(
                isLoading = false,
                lastAttemptedSyncAt = attemptedAt,
                errorMessage = "Sem conexão. Exibindo dados salvos.",
                feedbackMessage = if (showMessage) "Sem conexão. Exibindo dados salvos." else null
            )
        }
        is EscalaIciScheduleResult.ErroInesperado -> {
            val fallback = fallbackFrom(previous, context)
            fallback.copy(
                isLoading = false,
                lastAttemptedSyncAt = attemptedAt,
                errorMessage = "Não foi possível atualizar. Mantendo dados salvos.",
                feedbackMessage = if (showMessage) "Não foi possível atualizar. Mantendo dados salvos." else null
            )
        }
    }

    private suspend fun fallbackFrom(previous: LoggedScheduleState, context: Context): LoggedScheduleState {
        if (previous.hasScale || previous.plantao != null) {
            return previous.copy(isLoading = false, errorMessage = null, feedbackMessage = null)
        }
        return restoreMergedLocalState(context)
    }

    /**
     * FASE 7k-3a: reconstrói o estado a partir do histórico de até dois períodos —
     * o que já estiver persistido em [LoggedScheduleCacheStorage] (por e-mail quando
     * logado, ou pela chave de convidado [cacheKeyFor] quando não há login/Firebase)
     * fundido com a escala local recém-carregada ([ScaleSession.lastParseResult]).
     * Funciona igual para uso 100% local/convidado e para usuário Firebase logado —
     * os dois períodos sobrevivem a reabertura do app mesmo sem login Microsoft, o
     * que uma versão anterior desta função (que só olhava [ScaleSession]) não fazia.
     */
    private suspend fun restoreMergedLocalState(context: Context): LoggedScheduleState {
        val appContext = context.applicationContext
        val localPlantao = withContext(Dispatchers.IO) {
            PlantaoLocalStorage(appContext).load()
        }
        val cacheKey = cacheKeyFor(UserSession.userEmail)
        val cached = withContext(Dispatchers.IO) {
            LoggedScheduleCacheStorage(appContext).load(cacheKey)
        }
        val basePeriods = cached?.schedulePeriods.orEmpty()
        val localScale = ScaleSession.lastParseResult
        val mergedPeriods = localScale?.let { SchedulePeriodHistoryPolicy.withIncoming(basePeriods, it) } ?: basePeriods
        val selected = SchedulePeriodHistoryPolicy.select(mergedPeriods, LocalDate.now()) ?: localScale
        val assignmentsForSelected = if (SchedulePeriodHistoryPolicy.samePeriod(selected, cached?.scale)) {
            cached?.scheduleAssignments.orEmpty()
        } else {
            emptyList()
        }
        val restored = (cached ?: LoggedScheduleState()).copy(
            isLoading = false,
            source = if (SchedulePeriodHistoryPolicy.samePeriod(selected, localScale)) ScheduleSource.LOCAL else cached?.source ?: ScheduleSource.NONE,
            scaleName = selected?.selectedCollaborator ?: cached?.scaleName ?: ScaleSession.selectedCollaborator,
            scale = selected,
            schedulePeriods = mergedPeriods,
            scheduleAssignments = assignmentsForSelected,
            plantao = cached?.plantao ?: localPlantao,
            errorMessage = null,
            feedbackMessage = null
        )
        applySelectedCollaborator(restored)
        selected?.let { NotificationScheduler(appContext).reschedule(it) }
        if (mergedPeriods != basePeriods) {
            // Um import local novo entrou no histórico desde o último save — persiste
            // já, mesmo sem Firebase, para sobreviver a um force-stop (ver seção 2 da
            // spec, "persistir as duas escalas no dispositivo").
            LoggedScheduleCacheStorage(appContext).save(cacheKey, restored)
        }
        Log.d(LogTag, "Estado local/cache restaurado (cacheKey=$cacheKey, períodos=${mergedPeriods.size}).")
        return restored
    }

    /** Chave usada em [LoggedScheduleCacheStorage]: e-mail normalizado quando logado, ou uma
     * chave fixa de convidado quando não há login — mantém o histórico local isolado do de
     * qualquer conta Firebase, e vice-versa, sem misturar dados entre os dois modos. */
    private fun cacheKeyFor(userEmail: String?): String =
        userEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() } ?: GuestCacheKey

    /**
     * FASE 7k-3a: reaproveita [restoreMergedLocalState] (mesmo mecanismo de histórico
     * de dois períodos usado fora do Modo Demo) em vez de montar `scale`/`plantao`
     * na mão sem olhar [SchedulePeriodHistoryPolicy]. Antes, `demoState` descartava
     * silenciosamente qualquer `schedulePeriods` já calculado — um segundo import
     * dentro do Modo Demo sempre "vencia", mesmo em datas em que o período anterior
     * deveria continuar valendo. `cacheKeyFor` usa o e-mail do próprio usuário demo
     * (cada `DemoUser` tem o seu), então o histórico de um usuário demo nunca se
     * mistura com o de outro nem com o de uma conta real/convidado.
     *
     * FASE 7k-3a: agora que [restoreCachedOrLocal] (que chama esta função) roda
     * ANTES de `ScaleSessionCoordinator.loadPersistedScale()` em `AuthGate` (ver
     * comentário lá), `ScaleSession.lastParseResult` ainda pode estar `null` neste
     * ponto mesmo quando já existe um arquivo local persistido — carregamos aqui
     * explicitamente antes de checar `== null`, senão o Modo Demo gerava uma escala
     * sintética nova a cada reabertura do app, mesmo com uma escala real já
     * importada.
     */
    private suspend fun demoState(context: Context): LoggedScheduleState {
        val appContext = context.applicationContext
        val demoUser = DemoUser.entries.firstOrNull { demo ->
            demo.email.equals(UserSession.userEmail?.trim(), ignoreCase = true)
        }
        if (demoUser != null) {
            ScaleSessionCoordinator(appContext).loadPersistedScale()
        }
        if (demoUser != null && ScaleSession.lastParseResult == null) {
            withContext(Dispatchers.IO) {
                loadDemoScale(appContext, demoUser.scaleName)
                loadDemoPlantao(appContext)
            }
        }
        return restoreMergedLocalState(appContext).copy(source = ScheduleSource.DEMO, teamId = "soc-demo")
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
    private const val GuestCacheKey = "local-guest"
    private const val LogTag = "EscalaSOCGlobalSync"
}
