package br.com.leorvergani.escalasoc.data.remote

/**
 * ═══════════════════════════════════════════════════════════
 *  FASE 2 — Esqueleto da Integração Microsoft Graph
 *
 *  Este arquivo documenta e esboça a integração com MSAL +
 *  Microsoft Graph para baixar a escala do OneDrive.
 *
 *  Só ativar na Fase 2, após MVP com dados locais validado.
 * ═══════════════════════════════════════════════════════════
 *
 *  DEPENDÊNCIAS necessárias (já declaradas no build.gradle.kts):
 *  - com.microsoft.identity.client:msal:8.3.2
 *  - com.squareup.retrofit2:retrofit:2.11.0
 *  - com.squareup.okhttp3:logging-interceptor:4.12.0
 *
 *  ESCOPOS Graph necessários:
 *  - User.Read          → confirmar login (/me)
 *  - Files.Read         → listar e baixar arquivos do OneDrive pessoal
 *  - offline_access     → renovar tokens sem interação do usuário
 *
 *  Para OneDrive corporativo (SharePoint), adicionar:
 *  - Sites.Read.All
 *
 * ═══════════════════════════════════════════════════════════
 */

/*
import android.app.Activity
import android.content.Context
import com.microsoft.identity.client.*
import com.microsoft.identity.client.exception.MsalException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class GraphRepository(private val context: Context) {

    // ── Escopos mínimos ────────────────────────────────────
    private val scopes = arrayOf("User.Read", "Files.Read", "offline_access")

    // ── Inicialização do PCA (PublicClientApplication) ─────
    // Chamada assíncrona — use em um coroutine ou init lazy
    private var pca: ISingleAccountPublicClientApplication? = null

    suspend fun initMsal(): ISingleAccountPublicClientApplication =
        suspendCancellableCoroutine { cont ->
            PublicClientApplication.createSingleAccountPublicClientApplication(
                context,
                R.raw.msal_auth_config,
                object : IPublicClientApplication.ISingleAccountApplicationCreatedListener {
                    override fun onCreated(app: ISingleAccountPublicClientApplication) {
                        pca = app
                        cont.resume(app)
                    }
                    override fun onError(exception: MsalException) {
                        cont.resumeWithException(exception)
                    }
                }
            )
        }

    // ── Login interativo ───────────────────────────────────
    suspend fun signIn(activity: Activity): IAuthenticationResult =
        suspendCancellableCoroutine { cont ->
            val params = AcquireTokenParameters.Builder()
                .startAuthorizationFromActivity(activity)
                .withScopes(scopes.toList())
                .withCallback(object : AuthenticationCallback {
                    override fun onSuccess(result: IAuthenticationResult) = cont.resume(result)
                    override fun onError(ex: MsalException) = cont.resumeWithException(ex)
                    override fun onCancel() = cont.resumeWithException(
                        CancellationException("Usuário cancelou o login.")
                    )
                })
                .build()

            pca?.acquireToken(params)
                ?: cont.resumeWithException(IllegalStateException("MSAL não inicializado."))
        }

    // ── Adquirir token silenciosamente (token em cache) ────
    suspend fun acquireTokenSilently(): String =
        suspendCancellableCoroutine { cont ->
            val params = AcquireTokenSilentParameters.Builder()
                .withScopes(scopes.toList())
                .fromAuthority("https://login.microsoftonline.com/common")
                .withCallback(object : SilentAuthenticationCallback {
                    override fun onSuccess(result: IAuthenticationResult) =
                        cont.resume(result.accessToken)
                    override fun onError(ex: MsalException) =
                        cont.resumeWithException(ex)
                })
                .build()

            pca?.acquireTokenSilentAsync(params)
                ?: cont.resumeWithException(IllegalStateException("MSAL não inicializado."))
        }

    // ── Listar arquivos da pasta OneDrive ──────────────────
    //
    // Endpoint: GET /me/drive/root:/EscalaSOC:/children
    // Filtrar: arquivos .json, .xlsx, .xls
    // Ordenar por: lastModifiedDateTime DESC → pegar o mais recente
    //
    suspend fun listScheduleFiles(
        token: String,
        folderPath: String = "EscalaSOC"
    ): List<DriveItemDto> {
        val client = OkHttpClient()
        val url = "https://graph.microsoft.com/v1.0/me/drive/root:/$folderPath:/children" +
                  "?\$orderby=lastModifiedDateTime desc" +
                  "&\$filter=endswith(name,'.json') or endswith(name,'.xlsx') or endswith(name,'.xls')"

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $token")
            .build()

        // Deserializar resposta como DriveItemListDto usando Kotlin Serialization
        // return json.decodeFromString(response.body!!.string()).value
        return emptyList() // placeholder
    }

    // ── Baixar conteúdo de um arquivo ─────────────────────
    //
    // Endpoint: GET /me/drive/items/{item-id}/content
    //
    suspend fun downloadFileContent(token: String, itemId: String): ByteArray {
        val client = OkHttpClient()
        val request = Request.Builder()
            .url("https://graph.microsoft.com/v1.0/me/drive/items/$itemId/content")
            .addHeader("Authorization", "Bearer $token")
            .build()

        // Execute e retorne bytes
        // client.newCall(request).execute().use { response -> return response.body!!.bytes() }
        return ByteArray(0) // placeholder
    }

    // ── Logout ─────────────────────────────────────────────
    suspend fun signOut(): Unit = suspendCancellableCoroutine { cont ->
        pca?.getCurrentAccountAsync(object : ISingleAccountPublicClientApplication.CurrentAccountCallback {
            override fun onAccountLoaded(account: IAccount?) {
                if (account != null) {
                    pca?.signOut(object : ISingleAccountPublicClientApplication.SignOutCallback {
                        override fun onSignOut() = cont.resume(Unit)
                        override fun onError(ex: MsalException) = cont.resumeWithException(ex)
                    })
                } else cont.resume(Unit)
            }
            override fun onAccountChanged(priorAccount: IAccount?, currentAccount: IAccount?) = cont.resume(Unit)
            override fun onError(ex: MsalException) = cont.resumeWithException(ex)
        })
    }
}

// DTOs Graph (Fase 2)
@kotlinx.serialization.Serializable
data class DriveItemDto(
    val id: String,
    val name: String,
    val lastModifiedDateTime: String,
    val size: Long
)

@kotlinx.serialization.Serializable
data class DriveItemListDto(
    val value: List<DriveItemDto>
)
*/

// ─────────────────────────────────────────────────────────────
//  DIAGNÓSTICO DE ERROS COMUNS DE MSAL / TENANT
// ─────────────────────────────────────────────────────────────
//
//  1. AADSTS65001 — O usuário não consentiu com os escopos.
//     → Solução: adicionar os escopos na tela de consentimento do App Registration.
//
//  2. AADSTS70011 — Escopo inválido.
//     → Solução: verificar que Files.Read está nos escopos do App Registration.
//
//  3. AADSTS50020 — Conta de usuário não pertence ao tenant.
//     → Solução: mudar audience para "AzureADandPersonalMicrosoftAccount" no msal_auth_config.json.
//
//  4. AADSTS90094 — Admin Consent necessário.
//     → O administrador do tenant bloqueou apps externos.
//     → Solução A: Pedir ao admin para conceder admin consent no portal Entra.
//     → Solução B: Registrar o app no tenant corporativo (não como app pessoal).
//
//  5. App não listado no tenant (enterprise apps).
//     → O tenant usa "User assignment required" ou "Allowed only for tenant admins".
//     → Solução: Admin deve aprovar o app em: Entra > Enterprise Applications > New App.
//
//  6. OneDrive corporativo vs pessoal:
//     → OneDrive pessoal: /me/drive/root → OK com Files.Read + personal account.
//     → OneDrive for Business: pode exigir Sites.Read.All e usar /drives/{drive-id}.
//     → SharePoint: usa endpoints /sites/{site-id}/drive e exige permissões adicionais.
//
//  COMO GERAR O SIGNATURE HASH (redirect URI):
//     keytool -exportcert -alias androiddebugkey \
//         -keystore ~/.android/debug.keystore \
//         -storepass android | openssl sha1 -binary | openssl base64
//
//  COMO CONFIGURAR O APP REGISTRATION (Microsoft Entra):
//  1. Acesse: https://entra.microsoft.com > App registrations > New registration
//  2. Name: Escala SOC
//  3. Supported account types: "Personal Microsoft accounts only" ou "Any org + personal"
//  4. Redirect URI: Mobile and desktop apps → msauth://br.com.leorvergani.escalasoc/<hash>
//  5. API Permissions: Add permission → Microsoft Graph → Delegated:
//     - User.Read
//     - Files.Read
//     - offline_access
//  6. NÃO adicione client secret (app Android é público).
//  7. Copie o Application (client) ID para msal_auth_config.json.
