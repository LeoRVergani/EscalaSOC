package br.com.leorvergani.escalasoc.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.escalaici.EscalaIciAuthManager
import br.com.leorvergani.escalasoc.data.session.LoggedScheduleSyncCoordinator
import br.com.leorvergani.escalasoc.data.session.ScaleSessionCoordinator
import br.com.leorvergani.escalasoc.data.session.UserSession
import br.com.leorvergani.escalasoc.data.session.UserSessionStorage
import br.com.leorvergani.escalasoc.ui.navigation.EscalaSocApp
import br.com.leorvergani.escalasoc.ui.theme.SocBackground
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocPrimaryContainer

@Composable
fun AuthGate() {
    val context = LocalContext.current
    var sessionRestored by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        UserSession.restore(UserSessionStorage(context.applicationContext))
        // Reabertura do app depois de um login Firebase de teste/staging (botão
        // "Firebase ICI (teste)" em LoginScreen): Firebase Auth já persiste sua
        // própria sessão, mas UserSessionStorage (usado pelo MSAL) pode não ter
        // e-mail salvo. Sem isso, o app voltaria para a tela de login mesmo com
        // uma sessão Firebase Auth válida.
        if (!UserSession.isLoggedIn) {
            EscalaIciAuthManager().currentUser()?.email?.trim()?.lowercase()?.let { email ->
                if (email.isNotBlank()) UserSession.update(email, null)
            }
        }
        // FASE 7k-3a: restoreCachedOrLocal() precisa rodar ANTES de loadPersistedScale().
        // Depois de um force-stop, LoggedScheduleSyncCoordinator.state começa vazio
        // (schedulePeriods = []) até algo o preencher. loadPersistedScale() aciona
        // applyLocalImport(), que funde no histórico EM MEMÓRIA (state.schedulePeriods)
        // — se rodasse primeiro, fundiria num histórico ainda vazio e regravaria o
        // cache em disco com só 1 período, apagando o outro que já estava persistido.
        // Chamando restoreCachedOrLocal() primeiro, o histórico de dois períodos do
        // disco é restaurado para state.schedulePeriods antes de qualquer merge novo.
        LoggedScheduleSyncCoordinator.restoreCachedOrLocal(context)
        ScaleSessionCoordinator(context).loadPersistedScale()
        sessionRestored = true
    }

    LaunchedEffect(sessionRestored, UserSession.userEmail) {
        if (!sessionRestored) return@LaunchedEffect
        if (UserSession.isLoggedIn) {
            LoggedScheduleSyncCoordinator.restoreCachedOrLocal(context)
            LoggedScheduleSyncCoordinator.refresh(context)
        } else {
            // FASE 7k-3a: não usa mais clearState() aqui — isso apagava também o
            // histórico de até dois períodos da escala local/convidado (sem login),
            // que precisa sobreviver a um logout. restoreCachedOrLocal() já isola
            // corretamente por chave (e-mail vs. convidado, ver LoggedScheduleSyncCoordinator.cacheKeyFor),
            // então não há risco de mostrar dados Firebase de uma conta anterior.
            LoggedScheduleSyncCoordinator.restoreCachedOrLocal(context)
        }
    }

    when {
        !sessionRestored -> AuthLoadingScreen()
        UserSession.isLoggedIn -> EscalaSocApp()
        else -> LoginScreen()
    }
}

@Composable
private fun AuthLoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        SocBackground,
                        SocPrimaryContainer.copy(alpha = 0.22f),
                        SocBackground
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            color = SocPrimary,
            strokeWidth = 2.dp
        )
    }
}
