package br.com.leorvergani.escalasoc.data.remote.microsoft

import android.app.Activity
import br.com.leorvergani.escalasoc.R
import com.microsoft.identity.client.AuthenticationCallback
import com.microsoft.identity.client.IAccount
import com.microsoft.identity.client.IAuthenticationResult
import com.microsoft.identity.client.IPublicClientApplication
import com.microsoft.identity.client.ISingleAccountPublicClientApplication
import com.microsoft.identity.client.PublicClientApplication
import com.microsoft.identity.client.exception.MsalException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

class MicrosoftAuthManager(private val activity: Activity) {
    private var application: ISingleAccountPublicClientApplication? = null

    val isConfigured: Boolean by lazy {
        val raw = activity.resources.openRawResource(R.raw.auth_config_single_account).bufferedReader().use { it.readText() }
        !raw.contains("COLOQUE_SEU_CLIENT_ID_AQUI") && !raw.contains("COLOQUE_SUA_REDIRECT_URI_AQUI")
    }

    suspend fun currentAccount(): MicrosoftAccountInfo? {
        if (!isConfigured) return null
        val app = ensureApplication()
        val account = suspendCancellableCoroutine<IAccount?> { continuation ->
            app.getCurrentAccountAsync(object : ISingleAccountPublicClientApplication.CurrentAccountCallback {
                override fun onAccountLoaded(activeAccount: IAccount?) {
                    continuation.resume(activeAccount)
                }

                override fun onAccountChanged(priorAccount: IAccount?, currentAccount: IAccount?) {
                    if (continuation.isActive) continuation.resume(currentAccount)
                }

                override fun onError(exception: MsalException) {
                    if (continuation.isActive) continuation.resumeWithException(exception)
                }
            })
        }
        return account?.toInfo()
    }

    suspend fun signIn(): MicrosoftAccountInfo {
        val app = ensureApplication()
        currentMsalAccount(app)?.let { return it.toInfo() }
        val result = acquireTokenInteractive()
        return result.account.toInfo()
    }

    suspend fun accessToken(): String = getGraphAccessTokenForCurrentAccount()

    suspend fun getGraphAccessTokenForCurrentAccount(): String {
        val app = ensureApplication()
        val account = currentMsalAccount(app)
            ?: throw IllegalStateException(NotConnectedMessage)

        return runCatching { acquireTokenSilent(app, account).accessToken }
            .getOrElse { error ->
                if (error.requiresInteractiveConsent()) {
                    acquireTokenInteractiveForCurrentAccount(app).accessToken
                } else {
                    throw error
                }
            }
    }

    private suspend fun acquireTokenSilent(
        app: ISingleAccountPublicClientApplication,
        account: IAccount
    ): IAuthenticationResult {
        return suspendCancellableCoroutine { continuation ->
            app.acquireTokenSilentAsync(DefaultScopes, account.authority, object : AuthenticationCallback {
                override fun onSuccess(authenticationResult: IAuthenticationResult) {
                    continuation.resume(authenticationResult)
                }

                override fun onError(exception: MsalException) {
                    if (continuation.isActive) continuation.resumeWithException(exception)
                }

                override fun onCancel() {
                    if (continuation.isActive) continuation.resumeWithException(IllegalStateException("Login cancelado."))
                }
            })
        }
    }

    private suspend fun acquireTokenInteractiveForCurrentAccount(
        app: ISingleAccountPublicClientApplication
    ): IAuthenticationResult {
        return suspendCancellableCoroutine { continuation ->
            app.acquireToken(activity, DefaultScopes, object : AuthenticationCallback {
                override fun onSuccess(authenticationResult: IAuthenticationResult) {
                    continuation.resume(authenticationResult)
                }

                override fun onError(exception: MsalException) {
                    if (continuation.isActive) continuation.resumeWithException(exception)
                }

                override fun onCancel() {
                    if (continuation.isActive) continuation.resumeWithException(IllegalStateException("Login cancelado."))
                }
            })
        }
    }

    suspend fun signOut() {
        if (!isConfigured) return
        val app = ensureApplication()
        suspendCancellableCoroutine<Unit> { continuation ->
            app.signOut(object : ISingleAccountPublicClientApplication.SignOutCallback {
                override fun onSignOut() {
                    continuation.resume(Unit)
                }

                override fun onError(exception: MsalException) {
                    if (continuation.isActive) continuation.resumeWithException(exception)
                }
            })
        }
    }

    private suspend fun acquireTokenInteractive(): IAuthenticationResult {
        val app = ensureApplication()
        return suspendCancellableCoroutine { continuation ->
            app.signIn(activity, null, DefaultScopes, object : AuthenticationCallback {
                override fun onSuccess(authenticationResult: IAuthenticationResult) {
                    continuation.resume(authenticationResult)
                }

                override fun onError(exception: MsalException) {
                    if (continuation.isActive) continuation.resumeWithException(exception)
                }

                override fun onCancel() {
                    if (continuation.isActive) continuation.resumeWithException(IllegalStateException("Login cancelado."))
                }
            })
        }
    }

    private suspend fun ensureApplication(): ISingleAccountPublicClientApplication {
        application?.let { return it }
        return suspendCancellableCoroutine { continuation ->
            PublicClientApplication.createSingleAccountPublicClientApplication(
                activity.applicationContext,
                R.raw.auth_config_single_account,
                object : IPublicClientApplication.ISingleAccountApplicationCreatedListener {
                    override fun onCreated(application: ISingleAccountPublicClientApplication) {
                        this@MicrosoftAuthManager.application = application
                        continuation.resume(application)
                    }

                    override fun onError(exception: MsalException) {
                        if (continuation.isActive) continuation.resumeWithException(exception)
                    }
                }
            )
        }
    }

    private suspend fun currentMsalAccount(app: ISingleAccountPublicClientApplication): IAccount? {
        return suspendCancellableCoroutine { continuation ->
            app.getCurrentAccountAsync(object : ISingleAccountPublicClientApplication.CurrentAccountCallback {
                override fun onAccountLoaded(activeAccount: IAccount?) { continuation.resume(activeAccount) }
                override fun onAccountChanged(priorAccount: IAccount?, currentAccount: IAccount?) {
                    if (continuation.isActive) continuation.resume(currentAccount)
                }
                override fun onError(exception: MsalException) {
                    if (continuation.isActive) continuation.resumeWithException(exception)
                }
            })
        }
    }

    private fun Throwable.requiresInteractiveConsent(): Boolean {
        val message = message.orEmpty().lowercase()
        return this is MsalException ||
            message.contains("consent") ||
            message.contains("interaction") ||
            message.contains("scope") ||
            message.contains("token")
    }

    private fun IAccount.toInfo(): MicrosoftAccountInfo {
        return MicrosoftAccountInfo(displayName = claims?.get("name") as? String, username = username)
    }

    companion object {
        const val NotConnectedMessage = "Conta Microsoft não conectada. Toque em Conectar Microsoft."
        val DefaultScopes = arrayOf("User.Read", "Files.Read.All", "Sites.Read.All")
    }
}
