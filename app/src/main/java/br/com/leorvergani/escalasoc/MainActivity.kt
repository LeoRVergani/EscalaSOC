package br.com.leorvergani.escalasoc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import br.com.leorvergani.escalasoc.ui.navigation.EscalaSocApp
import br.com.leorvergani.escalasoc.ui.theme.EscalaSocTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            EscalaSocTheme {
                EscalaSocApp()
            }
        }
    }
}
