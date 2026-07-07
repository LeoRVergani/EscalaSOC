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
        ScaleSessionCoordinator(context).loadPersistedScale()
        LoggedScheduleSyncCoordinator.restoreCachedOrLocal(context)
        sessionRestored = true
    }

    LaunchedEffect(sessionRestored, UserSession.userEmail) {
        if (!sessionRestored) return@LaunchedEffect
        if (UserSession.isLoggedIn) {
            LoggedScheduleSyncCoordinator.restoreCachedOrLocal(context)
            LoggedScheduleSyncCoordinator.refresh(context)
        } else {
            LoggedScheduleSyncCoordinator.clearState()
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
