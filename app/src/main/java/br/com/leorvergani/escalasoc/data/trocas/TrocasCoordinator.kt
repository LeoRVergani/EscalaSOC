package br.com.leorvergani.escalasoc.data.trocas

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.com.leorvergani.escalasoc.data.escalaici.ColegaTurnoDia
import br.com.leorvergani.escalasoc.data.escalaici.EquipeDoDia
import br.com.leorvergani.escalasoc.data.escalaici.EscalaIciLogin
import br.com.leorvergani.escalasoc.data.escalaici.EscalaIciScheduleMapper
import br.com.leorvergani.escalasoc.data.escalaici.Jornada
import br.com.leorvergani.escalasoc.data.escalaici.TipoTurnoEscalaIci
import br.com.leorvergani.escalasoc.data.escalaici.TiposTurnoEscalaIciRepository
import br.com.leorvergani.escalasoc.data.escalaici.TurnoMesEscalaIci
import br.com.leorvergani.escalasoc.data.escalaici.TurnosMesEscalaIciRepository
import br.com.leorvergani.escalasoc.data.escalaici.UsuarioEscalaIci
import br.com.leorvergani.escalasoc.data.escalaici.UsuarioEscalaIciRepository
import br.com.leorvergani.escalasoc.data.escalaici.hojeIso
import br.com.leorvergani.escalasoc.data.session.UserSession
import br.com.leorvergani.escalasoc.domain.model.ShiftAlert
import br.com.leorvergani.escalasoc.domain.usecase.GenerateScaleAlertsUseCase
import com.google.firebase.firestore.ListenerRegistration

/** Espelha `perfilDe()` das Firestore Rules — mesmo fallback por `nivelHierarquico` quando `perfil` está ausente. */
private const val PerfilGestorEquipe = "GESTOR_EQUIPE"
private const val PerfilAdminSistema = UsuarioEscalaIci.PerfilAdminSistema

fun perfilEfetivo(usuario: UsuarioEscalaIci): String {
    return usuario.perfil ?: if (usuario.nivelHierarquico <= 5) PerfilGestorEquipe else "ANALISTA_SOC"
}

fun podeAgirComoGestor(usuario: UsuarioEscalaIci): Boolean {
    val perfil = perfilEfetivo(usuario)
    return perfil == PerfilGestorEquipe || perfil == PerfilAdminSistema
}

/**
 * Contador global de notificações de troca não lidas — alimentado pelo
 * listener de [TrocasCoordinator.iniciar] para que o badge da aba "Trocas"
 * na navegação principal reflita notificações mesmo com o usuário em
 * outra aba. Limitação conhecida (documentada no checkpoint): só é
 * atualizado depois que a aba Trocas é aberta ao menos uma vez nesta sessão
 * do processo, já que é o único ponto que hoje abre o listener em tempo real.
 */
object TrocasNotificacoesBadge {
    var naoLidas by mutableStateOf(0)
        internal set
}

data class TrocasUiState(
    val carregando: Boolean = true,
    val erro: String? = null,
    val usuario: UsuarioEscalaIci? = null,
    val ehGestor: Boolean = false,
    val competencia: String? = null,
    val minhaEscala: TurnoMesEscalaIci? = null,
    val equipeUsuarios: List<UsuarioEscalaIci> = emptyList(),
    val equipeEscalas: List<TurnoMesEscalaIci> = emptyList(),
    val catalogo: Map<String, TipoTurnoEscalaIci> = emptyMap(),
    val minhasTrocas: List<SolicitacaoTroca> = emptyList(),
    val trocasGestor: List<SolicitacaoTroca> = emptyList(),
    val notificacoes: List<NotificacaoTroca> = emptyList()
) {
    val login: String? get() = usuario?.login

    val abaMinhas: List<SolicitacaoTroca> get() = minhasTrocas.filter { it.solicitanteLogin == login }
    val abaParaResponder: List<SolicitacaoTroca> get() = minhasTrocas.filter { it.destinatarioLogin == login && it.status == StatusTroca.PENDENTE_USUARIO }
    val abaHistorico: List<SolicitacaoTroca> get() = minhasTrocas.filter { !statusEhAtivo(it.status) }
    val abaGestor: List<SolicitacaoTroca> get() = trocasGestor.filter { it.status == StatusTroca.PENDENTE_GESTOR }
    val notificacoesNaoLidas: Int get() = notificacoes.count { it.lidaEm == null }

    /** `dataIso` -> colegas da equipe com jornada nesse dia (base do assistente de nova solicitação). */
    val colegasPorDia: Map<String, List<ColegaTurnoDia>> get() = EquipeDoDia.resolverPorDia(equipeUsuarios, equipeEscalas)
}

/**
 * Orquestra a tela de Trocas: identidade (login/equipe/perfil), elegibilidade
 * do assistente de nova solicitação e os três listeners em tempo real
 * (minhas/gestor/notificações) — Composables não devem consultar
 * `TrocasEscalaRepository` diretamente (mesmo princípio de
 * `EscalaIciAuthCoordinator`, seção 12 do contrato Escala-ICI).
 */
class TrocasCoordinator(
    private val repository: TrocasEscalaRepository = TrocasEscalaRepository(),
    private val usuarioRepository: UsuarioEscalaIciRepository = UsuarioEscalaIciRepository(),
    private val tiposTurnoRepository: TiposTurnoEscalaIciRepository = TiposTurnoEscalaIciRepository(),
    private val turnosMesRepository: TurnosMesEscalaIciRepository = TurnosMesEscalaIciRepository()
) {
    var state by mutableStateOf(TrocasUiState())
        private set

    private var listenerMinhas: ListenerRegistration? = null
    private var listenerGestor: ListenerRegistration? = null
    private var listenerNotificacoes: ListenerRegistration? = null

    suspend fun iniciar() {
        val email = UserSession.userEmail
        if (email.isNullOrBlank()) {
            state = state.copy(carregando = false, erro = "Entre com sua conta corporativa para ver as trocas.")
            return
        }
        val login = EscalaIciLogin.normalize(email)
        val usuario = usuarioRepository.getUsuario(login).getOrElse {
            state = state.copy(carregando = false, erro = "Não foi possível carregar seu cadastro.")
            return
        }
        if (usuario == null) {
            state = state.copy(carregando = false, erro = "Seu login não está cadastrado na escala.")
            return
        }
        if (!usuario.ativo) {
            state = state.copy(carregando = false, erro = "Seu cadastro está inativo.")
            return
        }

        val minhaEscala = turnosMesRepository.resolveEscalaAtual(login, usuario.equipeId, hojeIso()).getOrNull()
        val competencia = minhaEscala?.competencia ?: Jornada.competenciaOperacional(hojeIso())
        val catalogo = tiposTurnoRepository.listCatalogo(usuario.equipeId).getOrElse {
            Log.w(LogTag, "Falha ao carregar catálogo da equipe para Trocas", it)
            emptyMap()
        }
        val equipeUsuarios = usuarioRepository.listarUsuarios(usuario.equipeId).getOrElse {
            Log.w(LogTag, "Falha ao carregar usuários da equipe para Trocas", it)
            emptyList()
        }
        val equipeEscalas = turnosMesRepository.listarEscalasEquipe(usuario.equipeId, competencia).getOrElse {
            Log.w(LogTag, "Falha ao carregar escalas da equipe para Trocas", it)
            emptyList()
        }
        val ehGestor = podeAgirComoGestor(usuario)

        state = state.copy(
            carregando = false,
            erro = null,
            usuario = usuario,
            ehGestor = ehGestor,
            competencia = competencia,
            minhaEscala = minhaEscala,
            equipeUsuarios = equipeUsuarios,
            equipeEscalas = equipeEscalas,
            catalogo = catalogo
        )

        pararListeners()
        listenerMinhas = repository.observarTrocasDoUsuario(
            equipeId = usuario.equipeId,
            competencia = competencia,
            login = login,
            aoAtualizar = { trocas -> state = state.copy(minhasTrocas = trocas) },
            aoFalhar = { erro -> Log.w(LogTag, "Falha ao observar minhas trocas", erro) }
        )
        if (ehGestor) {
            listenerGestor = repository.observarTrocasDoGestor(
                equipeId = usuario.equipeId,
                competencia = competencia,
                aoAtualizar = { trocas -> state = state.copy(trocasGestor = trocas) },
                aoFalhar = { erro -> Log.w(LogTag, "Falha ao observar trocas do gestor", erro) }
            )
        }
        listenerNotificacoes = repository.observarNotificacoes(
            login = login,
            aoAtualizar = { notificacoes ->
                state = state.copy(notificacoes = notificacoes)
                TrocasNotificacoesBadge.naoLidas = notificacoes.count { it.lidaEm == null }
            },
            aoFalhar = { erro -> Log.w(LogTag, "Falha ao observar notificações de troca", erro) }
        )
    }

    fun pararListeners() {
        listenerMinhas?.remove()
        listenerGestor?.remove()
        listenerNotificacoes?.remove()
        listenerMinhas = null
        listenerGestor = null
        listenerNotificacoes = null
    }

    /** Dias em que o usuário logado tem jornada de trabalho publicada — passo 1 do assistente (seção 27). */
    fun diasElegiveisParaTroca(): List<String> {
        val escala = state.minhaEscala ?: return emptyList()
        return escala.dias.entries
            .filter { (_, dia) -> state.catalogo[dia.codigo]?.categoria in TrabalhoCategorias }
            .map { it.key }
            .sorted()
    }

    /**
     * Colegas elegíveis para o dia escolhido — mesma equipe, ativos, com
     * jornada nesse dia, turno diferente do solicitante (seção 28/23).
     */
    fun colegasElegiveis(dataIso: String): List<ColegaTurnoDia> {
        val login = state.login ?: return emptyList()
        val meuCodigo = state.minhaEscala?.dias?.get(dataIso)?.codigo ?: return emptyList()
        val ativos = state.equipeUsuarios.filter { it.ativo }.map { it.login }.toSet()
        return state.colegasPorDia[dataIso].orEmpty()
            .filter { it.login != login && it.login in ativos && it.codigo != meuCodigo }
            .distinctBy { it.login }
    }

    suspend fun criarSolicitacao(dataIso: String, destinatarioLogin: String, mensagem: String): Result<String> {
        val usuario = state.usuario ?: return Result.failure(IllegalStateException("Usuário não resolvido."))
        val competencia = state.competencia ?: return Result.failure(IllegalStateException("Competência não resolvida."))
        val destinatario = state.equipeUsuarios.firstOrNull { it.login == destinatarioLogin }
            ?: return Result.failure(IllegalStateException("Colega não encontrado na equipe."))
        return repository.criarSolicitacao(
            TrocasEscalaRepository.EntradaCriarSolicitacao(
                equipeId = usuario.equipeId,
                competencia = competencia,
                data = dataIso,
                solicitante = TrocasEscalaRepository.Colaborador(usuario.login, usuario.nome, usuario.ativo),
                destinatario = TrocasEscalaRepository.Colaborador(destinatario.login, destinatario.nome, destinatario.ativo),
                mensagem = mensagem,
                catalogo = state.catalogo
            )
        )
    }

    suspend fun cancelar(trocaId: String): Result<Unit> {
        val usuario = state.usuario ?: return Result.failure(IllegalStateException("Usuário não resolvido."))
        return repository.cancelarSolicitacao(trocaId, TrocasEscalaRepository.Colaborador(usuario.login, usuario.nome, usuario.ativo))
    }

    suspend fun responder(trocaId: String, aceitar: Boolean, motivoRecusa: String? = null): Result<Unit> {
        val usuario = state.usuario ?: return Result.failure(IllegalStateException("Usuário não resolvido."))
        return repository.responderSolicitacao(trocaId, TrocasEscalaRepository.Colaborador(usuario.login, usuario.nome, usuario.ativo), aceitar, motivoRecusa)
    }

    suspend fun gestorRecusar(trocaId: String, motivo: String): Result<Unit> {
        val usuario = state.usuario ?: return Result.failure(IllegalStateException("Usuário não resolvido."))
        return repository.gestorRecusar(trocaId, TrocasEscalaRepository.Colaborador(usuario.login, usuario.nome, usuario.ativo), motivo)
    }

    suspend fun gestorAprovar(trocaId: String): Result<Unit> {
        val usuario = state.usuario ?: return Result.failure(IllegalStateException("Usuário não resolvido."))
        return repository.gestorAprovarEPublicar(trocaId, TrocasEscalaRepository.Colaborador(usuario.login, usuario.nome, usuario.ativo), state.catalogo)
    }

    suspend fun marcarNotificacaoComoLida(notificacaoId: String): Result<Unit> = repository.marcarNotificacaoComoLida(notificacaoId)

    suspend fun buscarTroca(trocaId: String): Result<SolicitacaoTroca?> = repository.buscarTroca(trocaId)

    /**
     * Impacto hipotético da troca nas duas escalas — copia os dois
     * `turnosMes` em memória, aplica a troca sem gravar nada, e reaproveita
     * [GenerateScaleAlertsUseCase] (mesmo algoritmo de 6x1/descanso mínimo já
     * usado em Alertas — nenhum cálculo paralelo novo) para os dias
     * hipotéticos. Só INFORMA o gestor antes de aprovar; nunca bloqueia
     * (mesmo comportamento de `bloqueiaPublicacaoPorAlerta()`, sempre `false`
     * no Escala-ICI/main).
     */
    suspend fun calcularAlertasHipoteticos(troca: SolicitacaoTroca): Result<AlertasHipoteticosTroca> {
        val docSolicitante = turnosMesRepository.buscarPorId(troca.snapshotValidacao.solicitanteDocId).getOrElse { return Result.failure(it) }
            ?: return Result.failure(IllegalStateException("Escala publicada não encontrada para o solicitante."))
        val docDestinatario = turnosMesRepository.buscarPorId(troca.snapshotValidacao.destinatarioDocId).getOrElse { return Result.failure(it) }
            ?: return Result.failure(IllegalStateException("Escala publicada não encontrada para o destinatário."))

        // Daqui em diante é só cálculo puro em memória (nenhuma chamada suspend) —
        // seguro para envolver em runCatching (ex.: aplicarTrocaNosDias lança se
        // o dia não existir em um dos dois documentos).
        return runCatching {
            val (novosDiasSolicitante, novosDiasDestinatario) = aplicarTrocaNosDias(docSolicitante.dias, docDestinatario.dias, troca.data)
            val usuarioSolicitante = usuarioMinimoPara(troca.solicitanteLogin, troca.solicitanteNome, docSolicitante.equipeId)
            val usuarioDestinatario = usuarioMinimoPara(troca.destinatarioLogin, troca.destinatarioNome, docDestinatario.equipeId)
            val catalogo = state.catalogo

            val scaleSolicitante = EscalaIciScheduleMapper.map(docSolicitante.copy(dias = novosDiasSolicitante), usuarioSolicitante, catalogo)
            val scaleDestinatario = EscalaIciScheduleMapper.map(docDestinatario.copy(dias = novosDiasDestinatario), usuarioDestinatario, catalogo)

            val alertasSolicitante = GenerateScaleAlertsUseCase()(scaleSolicitante).filter { it.severity == ShiftAlert.Severity.CRITICO }
            val alertasDestinatario = GenerateScaleAlertsUseCase()(scaleDestinatario).filter { it.severity == ShiftAlert.Severity.CRITICO }
            AlertasHipoteticosTroca(alertasSolicitante, alertasDestinatario)
        }
    }

    private fun usuarioMinimoPara(login: String, nome: String, equipeId: String) = UsuarioEscalaIci(
        login = login,
        nome = nome,
        email = "",
        cargo = "",
        equipeId = equipeId,
        nivelHierarquico = Int.MAX_VALUE,
        turnoPadrao = "",
        ativo = true,
        perfil = null,
        escopo = null
    )

    private companion object {
        const val LogTag = "TrocasCoordinator"
        val TrabalhoCategorias = setOf("TRABALHO", "PLANTAO", "EXTRA")
    }
}

/** Alertas CRÍTICOS (6x1/descanso mínimo) que passariam a existir se a troca fosse aprovada — só informativo, nunca bloqueia (seção 6 da revisão 7K-3E-R1). */
data class AlertasHipoteticosTroca(
    val alertasSolicitante: List<ShiftAlert>,
    val alertasDestinatario: List<ShiftAlert>
) {
    val temAlertas: Boolean get() = alertasSolicitante.isNotEmpty() || alertasDestinatario.isNotEmpty()
}
