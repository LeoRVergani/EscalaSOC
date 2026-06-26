package br.com.leorvergani.escalasoc.ui.settings

import androidx.compose.runtime.Composable
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SectionTitle
import br.com.leorvergani.escalasoc.ui.components.SettingsCard

@Composable
fun SettingsScreen() {
    ScreenContainer {
        SectionTitle("Configurações")

        SettingsCard(
            title = "Fonte da escala",
            content = "Importação manual XLS/XLSX e futura conexão com OneDrive via Microsoft Graph."
        )

        SettingsCard(
            title = "Notificações",
            content = "Avisar plantão amanhã, folga amanhã, alteração na escala e inconsistências."
        )

        SettingsCard(
            title = "Segurança",
            content = "Sem usuário/senha SOC no app. Login Microsoft via MSAL e permissões mínimas no Graph."
        )

        SettingsCard(
            title = "Regras validadas",
            content = "Regra 6x1, descanso mínimo de 11h e inconsistências entre turnos."
        )
    }
}
