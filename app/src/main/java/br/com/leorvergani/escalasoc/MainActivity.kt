package br.com.leorvergani.escalasoc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import br.com.leorvergani.escalasoc.data.session.ScaleSessionCoordinator
import br.com.leorvergani.escalasoc.ui.navigation.EscalaSocApp
import br.com.leorvergani.escalasoc.ui.theme.EscalaSocTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            EscalaSocTheme {
                val context = LocalContext.current
                LaunchedEffect(Unit) {
                    ScaleSessionCoordinator(context).loadPersistedScale()
                }
                EscalaSocApp()
            }
        }
    }
}
