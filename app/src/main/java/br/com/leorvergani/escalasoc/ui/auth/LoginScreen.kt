package br.com.leorvergani.escalasoc.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.BuildConfig
import br.com.leorvergani.escalasoc.data.demo.DemoUser
import br.com.leorvergani.escalasoc.data.demo.loginAsDemoUser
import br.com.leorvergani.escalasoc.data.remote.microsoft.MicrosoftAuthManager
import br.com.leorvergani.escalasoc.data.remote.microsoft.MicrosoftGraphClient
import br.com.leorvergani.escalasoc.data.session.UserSession
import br.com.leorvergani.escalasoc.data.session.UserSessionStorage
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.components.SocLogo
import br.com.leorvergani.escalasoc.ui.theme.AlertCritical
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.SocBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocPrimaryContainer
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        SocBackground,
                        SocPrimaryContainer.copy(alpha = 0.25f),
                        SocBackground
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            SocLogo(modifier = Modifier.size(56.dp), color = SocPrimary)
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Acesso corporativo",
                color = SocOnSurface,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Use sua conta Microsoft para acessar sua escala",
                color = SocOnSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))

            SocCard(containerColor = SocSurfaceElevated) {
                OutlinedTextField(
                    value = "",
                    onValueChange = {},
                    enabled = false,
                    label = { Text("Usuário corporativo") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = "",
                    onValueChange = {},
                    enabled = false,
                    label = { Text("Senha") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = PasswordVisualTransformation()
                )
                Text(
                    text = "A autenticação será realizada pela Microsoft",
                    color = SocOnSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                Button(
                    onClick = ::onLoginClick,
                    enabled = !isLoggingIn,
                    modifier = Modifier.fillMaxWidth(),
                    shape = PremiumShapes.button,
                    colors = ButtonDefaults.buttonColors(containerColor = SocPrimary)
                ) {
                    if (isLoggingIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = SocOnSurface,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Text("Entrar com Microsoft corporativo")
                }
                errorMessage?.let { message ->
                    Text(
                        text = message,
                        color = AlertCritical,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            Text(
                text = "Acesso restrito a colaboradores autorizados",
                color = SocOnSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                color = SocOutline,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center
            )

            if (BuildConfig.DEBUG) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    enabled = !isDemoLoading,
                    onClick = { showDemoOptions = true }
                ) {
                    Text("Modo Demo", color = if (isDemoLoading) SocOnSurfaceVariant else SocPrimary)
                }
            }
        }
    }

    if (BuildConfig.DEBUG && showDemoOptions) {
        AlertDialog(
            onDismissRequest = { if (!isDemoLoading) showDemoOptions = false },
            containerColor = SocSurfaceElevated,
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
