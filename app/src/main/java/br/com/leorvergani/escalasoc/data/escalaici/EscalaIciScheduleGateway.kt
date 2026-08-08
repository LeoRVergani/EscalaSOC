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
        val email = firebaseUser.email?.trim()?.lowercase()
        if (email.isNullOrBlank()) return EscalaIciScheduleResult.UsuarioNaoEncontrado
        val login = email.substringBefore("@")

        val usuario = usuarioRepository.getUsuario(login).fold(
            onSuccess = { it },
            onFailure = { return it.toScheduleResult() }
        ) ?: return EscalaIciScheduleResult.UsuarioNaoEncontrado

        if (!usuario.ativo) return EscalaIciScheduleResult.UsuarioInativo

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

        val scale = EscalaIciScheduleMapper.map(turnoMes, usuario, catalogo)
        return EscalaIciScheduleResult.Sucesso(usuario.equipeId, scale)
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
