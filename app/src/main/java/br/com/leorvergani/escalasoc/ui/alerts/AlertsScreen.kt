package br.com.leorvergani.escalasoc.ui.alerts

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import br.com.leorvergani.escalasoc.domain.usecase.GenerateScaleAlertsUseCase
import br.com.leorvergani.escalasoc.ui.components.AlertCard
import br.com.leorvergani.escalasoc.ui.components.EmptyStateCard
import br.com.leorvergani.escalasoc.ui.components.PremiumHeader
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SectionHeader
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import java.time.format.DateTimeFormatter

private val AlertDateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
fun AlertsScreen() {
    val result = ScaleSession.lastParseResult
    val alerts = result?.let { GenerateScaleAlertsUseCase()(it) }.orEmpty()

    ScreenContainer {
        PremiumHeader()
        SectionHeader("Alertas da escala", actionLabel = if (result == null) "Demo" else "${alerts.size} itens")

        if (result == null) {
            SocCard {
                androidx.compose.material3.Text("Importe uma escala para gerar alertas reais", color = SocOnSurface)
                androidx.compose.material3.Text("Os alertas serão calculados por técnico/analista selecionado.", color = SocOnSurfaceVariant)
            }
            return@ScreenContainer
        }

        SocCard(borderColor = SocPrimary.copy(alpha = 0.35f)) {
            Text("Técnico: ${result.selectedCollaborator.orEmpty()}", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
            Text("Período: ${result.periodStart} a ${result.periodEnd}", color = SocOnSurfaceVariant)
            Text("${alerts.size} alertas gerados a partir da escala real.", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }

        if (alerts.isEmpty()) {
            EmptyStateCard(
                title = "Nenhum alerta encontrado",
                message = "A escala processada não gerou alertas para este técnico."
            )
        } else {
            alerts.forEach { alert ->
                AlertCard(
                    title = alert.title,
                    message = alert.message,
                    severity = alert.severity,
                    dateLabel = alert.date?.format(AlertDateFormatter) ?: alert.severity.label
                )
            }
        }
    }
}
