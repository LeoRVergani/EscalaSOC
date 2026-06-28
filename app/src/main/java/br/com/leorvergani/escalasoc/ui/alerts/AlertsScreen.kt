package br.com.leorvergani.escalasoc.ui.alerts

import androidx.compose.runtime.Composable
import br.com.leorvergani.escalasoc.domain.model.ShiftAlert
import br.com.leorvergani.escalasoc.ui.components.AlertCard
import br.com.leorvergani.escalasoc.ui.components.EmptyStateCard
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SectionHeader
import java.time.LocalDate

@Composable
fun AlertsScreen() {
    val alerts = listOf(
        ShiftAlert(
            title = "Descanso menor que 11h",
            message = "01/07 Noite → 02/07 Manhã: descanso de apenas 6h.",
            severity = ShiftAlert.Severity.CRITICO,
            date = LocalDate.of(2026, 7, 2)
        ),
        ShiftAlert(
            title = "Regra 6x1",
            message = "Maior sequência encontrada: 4 dias trabalhados. Dentro do limite.",
            severity = ShiftAlert.Severity.INFO,
            date = LocalDate.of(2026, 7, 6)
        ),
        ShiftAlert(
            title = "Alteração de escala",
            message = "Plantão de 25/07 marcado como inconsistência para revisão manual.",
            severity = ShiftAlert.Severity.ATENCAO,
            date = LocalDate.of(2026, 7, 25)
        ),
        ShiftAlert(
            title = "Fonte da escala",
            message = "Última escala carregada: Escala-SOC-Controle-Julho.xls.",
            severity = ShiftAlert.Severity.INFO,
            date = LocalDate.of(2026, 7, 1)
        )
    )

    ScreenContainer {
        SectionHeader("Alertas da escala", actionLabel = "${alerts.size} itens")

        if (alerts.isEmpty()) {
            EmptyStateCard(
                title = "Nenhum alerta encontrado",
                message = "Quando a escala for importada, inconsistências aparecerão aqui."
            )
        } else {
            alerts.forEach { alert ->
                AlertCard(
                    title = alert.title,
                    message = alert.message,
                    severity = alert.severity,
                    dateLabel = alert.severity.label
                )
            }
        }
    }
}
