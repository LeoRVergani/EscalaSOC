package br.com.leorvergani.escalasoc.data.escalaici

import android.app.Activity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.OAuthProvider

/** Lançada quando uma pré-condição de configuração (ex.: tenant Microsoft) está ausente. */
class EscalaIciAuthConfigException(message: String) : Exception(message)

/**
 * Sessões Firebase Auth do EscalaSOC: e-mail+senha (teste/debug e acesso
 * administrativo) e Microsoft/Entra ID (login corporativo, FASE 7K-3C). Não
 * substitui MSAL (`MicrosoftAuthManager`), que continua exclusivo para
 * Microsoft Graph/OneDrive — ver seção 15/16 da FASE 7K-3C.
 */
class EscalaIciAuthManager(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    suspend fun signIn(email: String, senha: String): Result<FirebaseUser> = runCatching {
        EscalaIciFirebaseConfig.configureIfNeeded()
        val result = auth.signInWithEmailAndPassword(email.trim(), senha).awaitTask()
        result.user ?: error("Login sem usuário retornado.")
    }

    /**
     * Consulta [FirebaseAuth.getPendingAuthResult] sem abrir nenhuma UI —
     * recomendação oficial do Firebase para o provedor OAuth genérico
     * (Custom Chrome Tab): a Activity que chamou
     * [startActivityForSignInWithProvider] pode ser recriada (rotação,
     * processo encerrado em background) antes do redirect voltar, então o
     * resultado precisa ser recuperado de forma independente da instância
     * de Activity que iniciou o fluxo — nunca guardamos essa Activity numa
     * referência de vida longa. Retorna `null` quando não há nenhum login
     * Microsoft pendente (não é erro; é o caso comum).
     */
    suspend fun resumePendingMicrosoftSignIn(): Result<FirebaseUser>? {
        val pending = auth.pendingAuthResult ?: return null
        EscalaIciFirebaseConfig.configureIfNeeded()
        return runCatching { pending.awaitTask().user ?: error("Login Microsoft sem usuário retornado.") }
    }

    /**
     * Login corporativo via provedor `microsoft.com` do Firebase Auth (fluxo
     * oficial do SDK, Custom Chrome Tab — nada de WebView próprio, OAuth
     * manual ou Custom Token). Sempre consulta [resumePendingMicrosoftSignIn]
     * primeiro — só chama [FirebaseAuth.startActivityForSignInWithProvider]
     * (que abre um novo Custom Chrome Tab) quando não há nenhum resultado
     * pendente, evitando dois popups Microsoft concorrentes. Falha com
     * [EscalaIciAuthConfigException] antes de qualquer chamada ao Firebase
     * se o tenant não estiver configurado — nunca usa `tenant = common`
     * (seção 7/8).
     */
    suspend fun signInWithMicrosoft(activity: Activity): Result<FirebaseUser> {
        resumePendingMicrosoftSignIn()?.let { return it }
        return runCatching {
            val tenantId = MicrosoftEntraConfig.tenantId
                ?: throw EscalaIciAuthConfigException("MICROSOFT_TENANT_PENDENTE")
            EscalaIciFirebaseConfig.configureIfNeeded()
            val provider = OAuthProvider.newBuilder(MicrosoftProviderId, auth)
            provider.addCustomParameter("tenant", tenantId)
            auth.startActivityForSignInWithProvider(activity, provider.build()).awaitTask()
                .user ?: error("Login Microsoft sem usuário retornado.")
        }
    }

    fun currentUser(): FirebaseUser? = auth.currentUser

    fun signOut() {
        auth.signOut()
    }

    companion object {
        const val MicrosoftProviderId = "microsoft.com"

        /** Cancelamento do usuário no popup Microsoft — não é erro crítico (seção 21). */
        fun isCancellation(throwable: Throwable): Boolean {
            val code = (throwable as? FirebaseAuthException)?.errorCode
            return code == "ERROR_WEB_CONTEXT_CANCELED" || code == "ERROR_USER_CANCELLED"
        }
    }
}
