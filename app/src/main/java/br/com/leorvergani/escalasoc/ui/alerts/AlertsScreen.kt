package br.com.leorvergani.escalasoc.ui.alerts

import androidx.compose.runtime.Composable
import br.com.leorvergani.escalasoc.ui.components.AlertCard
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SectionTitle
import br.com.leorvergani.escalasoc.ui.theme.SocBlue
import br.com.leorvergani.escalasoc.ui.theme.SocGreen
import br.com.leorvergani.escalasoc.ui.theme.SocRed

@Composable
fun AlertsScreen() {
    ScreenContainer {
        SectionTitle("Alertas da escala")

        AlertCard(
            title = "Descanso menor que 11h",
            message = "01/07 Noite → 02/07 Manhã: descanso de apenas 6h.",
            severityColor = SocRed
        )

        AlertCard(
            title = "Regra 6x1 OK",
            message = "Maior sequência encontrada: 4 dias trabalhados.",
            severityColor = SocGreen
        )

        AlertCard(
            title = "Fonte da escala",
            message = "Última escala carregada: Escala-SOC-Controle-Julho.xls",
            severityColor = SocBlue
        )
    }
}
