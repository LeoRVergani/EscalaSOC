package br.com.leorvergani.escalasoc.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.BuildConfig
import br.com.leorvergani.escalasoc.data.demo.DemoUser
import br.com.leorvergani.escalasoc.data.demo.loginAsDemoUser
import br.com.leorvergani.escalasoc.data.escalaici.EscalaIciAuthManager
import br.com.leorvergani.escalasoc.data.remote.microsoft.MicrosoftAuthManager
import br.com.leorvergani.escalasoc.data.remote.microsoft.MicrosoftGraphClient
import br.com.leorvergani.escalasoc.data.session.UserSession
import br.com.leorvergani.escalasoc.data.session.UserSessionStorage
import br.com.leorvergani.escalasoc.ui.components.SocPremiumBackground
import br.com.leorvergani.escalasoc.ui.theme.AlertCritical
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.SocBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LoginScreen() {
    val context = LocalContext.current
    val activity = context.findActivity()
    val scope = rememberCoroutineScope()
    val storage = remember(context) { UserSessionStorage(context.applicationContext) }
    var isLoggingIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showDemoOptions by remember { mutableStateOf(false) }
    var isDemoLoading by remember { mutableStateOf(false) }
    var showEscalaIciDialog by remember { mutableStateOf(false) }
    var isEscalaIciLoading by remember { mutableStateOf(false) }
    var escalaIciEmail by remember { mutableStateOf("") }
    var escalaIciSenha by remember { mutableStateOf("") }
    var escalaIciError by remember { mutableStateOf<String?>(null) }

    fun onLoginClick() {
        if (activity == null) {
            errorMessage = "Não foi possível abrir o login Microsoft."
            return
        }
        errorMessage = null
        isLoggingIn = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val auth = MicrosoftAuthManager(activity)
                    val account = auth.identitySignIn()
                    val token = auth.getGraphAccessTokenForCurrentAccount(MicrosoftAuthManager.IdentityScopes)
                    val graphAccount = runCatching { MicrosoftGraphClient().me(token) }.getOrNull()
                    val email = (graphAccount?.username ?: account.username).orEmpty().trim().lowercase()
                    val displayName = (graphAccount?.displayName ?: account.displayName).orEmpty().trim()
                    email to displayName
                }
            }
            isLoggingIn = false
            result.onSuccess { (email, displayName) ->
                if (email.isBlank()) {
                    errorMessage = "Não foi possível identificar a conta."
                } else {
                    storage.userEmail = email
                    storage.userDisplayName = displayName.takeIf { it.isNotBlank() }
                    UserSession.update(email, displayName)
                }
            }.onFailure {
                errorMessage = "Não foi possível conectar com a conta Microsoft. Tente novamente."
            }
        }
    }

    fun onEscalaIciLogin() {
        if (isEscalaIciLoading) return
        escalaIciError = null
        isEscalaIciLoading = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                EscalaIciAuthManager().signIn(escalaIciEmail, escalaIciSenha)
            }
            isEscalaIciLoading = false
            result.onSuccess { user ->
                val email = user.email.orEmpty().trim().lowercase()
                if (email.isBlank()) {
                    escalaIciError = "Não foi possível identificar a conta."
                } else {
                    storage.userEmail = email
                    storage.userDisplayName = null
                    UserSession.update(email, null)
                    showEscalaIciDialog = false
                    escalaIciSenha = ""
                }
            }.onFailure {
                escalaIciError = "Não foi possível autenticar no Firebase (Emulator/staging)."
            }
        }
    }

    fun onDemoLogin(user: DemoUser) {
        if (isDemoLoading) return
        errorMessage = null
        isDemoLoading = true
        scope.launch {
            runCatching {
                loginAsDemoUser(context.applicationContext, user)
            }.onFailure {
                errorMessage = "Não foi possível carregar o perfil demo."
            }
            isDemoLoading = false
            showDemoOptions = false
        }
    }

    SocPremiumBackground {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .widthIn(max = 400.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Escala ICI",
                color = SocOnSurface,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(40.dp))

            Button(
                onClick = ::onLoginClick,
                enabled = !isLoggingIn,
                modifier = Modifier.fillMaxWidth(),
                shape = PremiumShapes.button,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SocPrimary,
                    disabledContainerColor = SocPrimary,
                    disabledContentColor = SocOnSurface
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Login", color = SocOnSurface.copy(alpha = if (isLoggingIn) 0f else 1f))
                    if (isLoggingIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = SocOnSurface,
                            strokeWidth = 2.dp
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Será aberta a autenticação Microsoft corporativa",
                color = SocOnSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
            errorMessage?.let { message ->
                Spacer(Modifier.height(12.dp))
                Text(
                    text = message,
                    color = AlertCritical,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }

            if (BuildConfig.DEBUG) {
                Spacer(Modifier.height(24.dp))
                TextButton(
                    enabled = !isDemoLoading,
                    onClick = { showDemoOptions = true }
                ) {
                    Text("Modo Demo", color = if (isDemoLoading) SocOnSurfaceVariant else SocPrimary)
                }
                TextButton(
                    enabled = !isEscalaIciLoading,
                    onClick = {
                        escalaIciError = null
                        showEscalaIciDialog = true
                    }
                ) {
                    Text(
                        "Firebase ICI (teste)",
                        color = if (isEscalaIciLoading) SocOnSurfaceVariant else SocPrimary
                    )
                }
            }
        }
    }

    if (BuildConfig.DEBUG && showDemoOptions) {
        AlertDialog(
            onDismissRequest = { if (!isDemoLoading) showDemoOptions = false },
            containerColor = SocBackground,
            titleContentColor = SocOnSurface,
            textContentColor = SocOnSurfaceVariant,
            title = { Text("Modo Demo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DemoOptionButton("Teste SOC A", enabled = !isDemoLoading) {
                        onDemoLogin(DemoUser.REQUESTER)
                    }
                    DemoOptionButton("Teste SOC B", enabled = !isDemoLoading) {
                        onDemoLogin(DemoUser.TARGET)
                    }
                    DemoOptionButton("Aprovador SOC", enabled = !isDemoLoading) {
                        onDemoLogin(DemoUser.APPROVER)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    enabled = !isDemoLoading,
                    onClick = { showDemoOptions = false }
                ) {
                    Text("Cancelar", color = SocPrimary)
                }
            },
            shape = PremiumShapes.cardMedium,
            tonalElevation = 6.dp
        )
    }

    fun closeEscalaIciDialog() {
        if (isEscalaIciLoading) return
        showEscalaIciDialog = false
        escalaIciEmail = ""
        escalaIciSenha = ""
        escalaIciError = null
    }

    if (BuildConfig.DEBUG && showEscalaIciDialog) {
        AlertDialog(
            onDismissRequest = ::closeEscalaIciDialog,
            containerColor = SocBackground,
            titleContentColor = SocOnSurface,
            textContentColor = SocOnSurfaceVariant,
            title = { Text("Firebase ICI (Emulator/staging)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = escalaIciEmail,
                        onValueChange = { escalaIciEmail = it },
                        label = { Text("E-mail de teste") },
                        singleLine = true,
                        enabled = !isEscalaIciLoading
                    )
                    OutlinedTextField(
                        value = escalaIciSenha,
                        onValueChange = { escalaIciSenha = it },
                        label = { Text("Senha") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        enabled = !isEscalaIciLoading
                    )
                    escalaIciError?.let { message ->
                        Text(
                            text = message,
                            color = AlertCritical,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isEscalaIciLoading && escalaIciEmail.isNotBlank() && escalaIciSenha.isNotBlank(),
                    onClick = ::onEscalaIciLogin
                ) {
                    Text("Entrar", color = SocPrimary)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isEscalaIciLoading,
                    onClick = ::closeEscalaIciDialog
                ) {
                    Text("Cancelar", color = SocPrimary)
                }
            },
            shape = PremiumShapes.cardMedium,
            tonalElevation = 6.dp
        )
    }
}

@Composable
private fun DemoOptionButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    TextButton(
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        onClick = onClick
    ) {
        Text(text, color = if (enabled) SocPrimary else SocOnSurfaceVariant)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
