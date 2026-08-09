package br.com.leorvergani.escalasoc.data.escalaici

import android.util.Log
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.auth.FirebaseUser

/**
 * Estados tipados de erro (seção 11 do prompt mestre da migração) — nenhum
 * deles deve derrubar a Activity nem vazar stack trace para a UI.
 */
sealed class EscalaIciScheduleResult {
    data class Sucesso(val equipeId: String, val scale: ScaleParseResult) : EscalaIciScheduleResult()
    data object UsuarioNaoEncontrado : EscalaIciScheduleResult()
    data object UsuarioInativo : EscalaIciScheduleResult()
    data object SemEscalaPublicada : EscalaIciScheduleResult()
    data object PermissaoNegada : EscalaIciScheduleResult()
    data object SemConexao : EscalaIciScheduleResult()
    data class ErroInesperado(val mensagem: String) : EscalaIciScheduleResult()
}

/**
 * Resolve Hoje/Escala a partir do contrato real do Escala-ICI:
 * e-mail autenticado → login → `usuarios/{login}` → `equipeId` → `tiposTurno`
 * → `turnosMes` PUBLICADA vigente. Análogo a `ActiveScheduleGateway`, mas
 * lendo do contrato novo em vez das coleções legadas.
 */
object EscalaIciScheduleGateway {
    suspend fun loadCurrentSchedule(
        firebaseUser: FirebaseUser,
        usuarioRepository: UsuarioEscalaIciRepository = UsuarioEscalaIciRepository(),
        tiposTurnoRepository: TiposTurnoEscalaIciRepository = TiposTurnoEscalaIciRepository(),
        turnosMesRepository: TurnosMesEscalaIciRepository = TurnosMesEscalaIciRepository()
    ): EscalaIciScheduleResult {
        val resolucao = UsuarioAutenticadoResolver(getUsuario = usuarioRepository::getUsuario)
            .resolve(firebaseUser.email)
        val usuario = when (resolucao) {
            is ResolucaoUsuarioResult.Sucesso -> resolucao.usuario
            ResolucaoUsuarioResult.EmailAusente,
            ResolucaoUsuarioResult.UsuarioNaoEncontrado -> return EscalaIciScheduleResult.UsuarioNaoEncontrado
            ResolucaoUsuarioResult.UsuarioInativo -> return EscalaIciScheduleResult.UsuarioInativo
            is ResolucaoUsuarioResult.ErroInesperado -> return resolucao.causa.toScheduleResult()
        }
        val login = usuario.login

        val catalogo = tiposTurnoRepository.listCatalogo(usuario.equipeId).fold(
            onSuccess = { it },
            onFailure = { return it.toScheduleResult() }
        )

        val turnoMes = turnosMesRepository.resolveEscalaAtual(
            login = login,
            equipeId = usuario.equipeId,
            hojeIso = hojeIso()
        ).fold(
            onSuccess = { it },
            onFailure = { return it.toScheduleResult() }
        ) ?: return EscalaIciScheduleResult.SemEscalaPublicada

        val colegasPorDia = carregarColegasPorDia(usuario, turnoMes, usuarioRepository, turnosMesRepository)
        val scale = EscalaIciScheduleMapper.map(turnoMes, usuario, catalogo, colegasPorDia)
        return EscalaIciScheduleResult.Sucesso(usuario.equipeId, scale)
    }

    /**
     * "Equipe"/"Quem trabalha nesse dia" (FASE 7K-3E, seções 11-14) é
     * enriquecimento, não o dado principal de Hoje/Escala — uma falha aqui
     * (rede, permissão) não pode derrubar a tela: cai para mapa vazio
     * (equivalente ao comportamento anterior, "Equipe não localizada").
     */
    private suspend fun carregarColegasPorDia(
        usuario: UsuarioEscalaIci,
        turnoMes: TurnoMesEscalaIci,
        usuarioRepository: UsuarioEscalaIciRepository,
        turnosMesRepository: TurnosMesEscalaIciRepository
    ): Map<String, List<ColegaTurnoDia>> {
        val equipeUsuarios = usuarioRepository.listarUsuarios(usuario.equipeId).getOrElse {
            Log.w(LogTag, "Falha ao carregar usuários da equipe para 'Quem trabalha nesse dia'", it)
            emptyList()
        }
        val equipeEscalas = turnosMesRepository.listarEscalasEquipe(usuario.equipeId, turnoMes.competencia).getOrElse {
            Log.w(LogTag, "Falha ao carregar escalas da equipe para 'Quem trabalha nesse dia'", it)
            emptyList()
        }
        return EquipeDoDia.resolverPorDia(equipeUsuarios, equipeEscalas)
    }

    private fun Throwable.toScheduleResult(): EscalaIciScheduleResult {
        Log.w(LogTag, "Falha ao resolver escala Escala-ICI", this)
        return when {
            this is FirebaseFirestoreException && code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                EscalaIciScheduleResult.PermissaoNegada
            this is FirebaseFirestoreException && code == FirebaseFirestoreException.Code.UNAVAILABLE ->
                EscalaIciScheduleResult.SemConexao
            this is FirebaseNetworkException -> EscalaIciScheduleResult.SemConexao
            else -> EscalaIciScheduleResult.ErroInesperado(message ?: "Erro desconhecido")
        }
    }

    private const val LogTag = "EscalaIciSchedule"
}
