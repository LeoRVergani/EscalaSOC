package br.com.leorvergani.escalasoc.data.escalaici

import android.app.Activity
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser

/**
 * Orquestra os dois provedores Firebase Auth novos (Microsoft corporativo e
 * e-mail+senha administrativo), convergindo ambos para o mesmo
 * [UsuarioAutenticadoResolver] — autenticação (quem é) nunca decide sozinha
 * autorização (o que pode fazer). Composables não devem chamar Firebase/
 * Firestore diretamente nem calcular autorização (seção 24 da FASE 7K-3C);
 * este coordinator é o único lugar que faz isso para os fluxos novos.
 */
class EscalaIciAuthCoordinator(
    private val authManager: EscalaIciAuthManager = EscalaIciAuthManager(),
    private val resolver: UsuarioAutenticadoResolver = UsuarioAutenticadoResolver()
) {
    var state by mutableStateOf<EscalaIciAuthState>(EscalaIciAuthState.Idle)
        private set

    fun reset() {
        state = EscalaIciAuthState.Idle
    }

    /**
     * Chamar uma vez ao entrar na tela de login (ex.: `LaunchedEffect(Unit)`)
     * — recupera um login Microsoft que já tinha sido concluído antes da
     * Activity ser recriada (rotação, processo em background durante o
     * Custom Chrome Tab), sem abrir nenhuma UI nova. Não faz nada (`state`
     * continua `Idle`) quando não há nenhum resultado pendente — é o caso
     * comum e não deve mostrar loading nem erro algum.
     */
    suspend fun resumePendingMicrosoftSignIn() {
        val result = authManager.resumePendingMicrosoftSignIn() ?: return
        state = EscalaIciAuthState.ResolvingUser
        handleAuthResult(result, exigirAdmin = false)
    }

    /** Login corporativo — qualquer perfil válido e ativo pode prosseguir. */
    suspend fun signInWithMicrosoft(activity: Activity) {
        if (MicrosoftEntraConfig.tenantId == null) {
            state = EscalaIciAuthState.ConfigurationMissing
            return
        }
        state = EscalaIciAuthState.AuthenticatingMicrosoft
        val result = authManager.signInWithMicrosoft(activity)
        handleAuthResult(result, exigirAdmin = false)
    }

    /** Acesso administrativo — exige `perfil == ADMIN_SISTEMA`; qualquer outro perfil é negado. */
    suspend fun signInAsAdmin(email: String, senha: String) {
        state = EscalaIciAuthState.AuthenticatingAdmin
        val result = authManager.signIn(email, senha)
        handleAuthResult(result, exigirAdmin = true)
    }

    private suspend fun handleAuthResult(result: Result<FirebaseUser>, exigirAdmin: Boolean) {
        result.fold(
            onSuccess = { firebaseUser -> resolveAndAuthorize(firebaseUser, exigirAdmin) },
            onFailure = { throwable ->
                logAuthFailure(throwable)
                state = when {
                    throwable is EscalaIciAuthConfigException -> EscalaIciAuthState.ConfigurationMissing
                    EscalaIciAuthManager.isCancellation(throwable) -> EscalaIciAuthState.AuthenticationCancelled
                    else -> EscalaIciAuthState.AuthenticationFailed("Não foi possível autenticar. Tente novamente.")
                }
            }
        )
    }

    /**
     * Diagnóstico (seção 3 da FASE 7K-3C): classe/errorCode/mensagem da falha
     * real, nunca o objeto de credencial/token em si — [Throwable] aqui nunca
     * carrega token/senha, só metadados de erro do SDK do Firebase.
     */
    private fun logAuthFailure(throwable: Throwable) {
        val errorCode = (throwable as? FirebaseAuthException)?.errorCode
        Log.w(
            LogTag,
            "Falha na autenticação Firebase: classe=${throwable::class.simpleName} " +
                "errorCode=$errorCode mensagem=${throwable.message}",
            throwable
        )
    }

    private suspend fun resolveAndAuthorize(firebaseUser: FirebaseUser, exigirAdmin: Boolean) {
        state = EscalaIciAuthState.ResolvingUser
        val resolucao = resolver.resolve(firebaseUser.email)
        when (val decisao = autorizarAcesso(resolucao, exigirAdmin)) {
            is DecisaoAutorizacao.Permitido -> state = EscalaIciAuthState.Authenticated(decisao.usuario)
            is DecisaoAutorizacao.Negado -> {
                authManager.signOut()
                state = if (exigirAdmin && resolucao is ResolucaoUsuarioResult.Sucesso) {
                    EscalaIciAuthState.AuthorizationDenied(decisao.motivo)
                } else {
                    EscalaIciAuthState.AuthenticationFailed(decisao.motivo)
                }
            }
        }
    }

    private companion object {
        const val LogTag = "EscalaIciAuth"
    }
}
