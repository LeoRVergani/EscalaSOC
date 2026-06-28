package br.com.leorvergani.escalasoc.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.parser.ScaleWorkbookParser
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import br.com.leorvergani.escalasoc.domain.usecase.GenerateScaleAlertsUseCase
import br.com.leorvergani.escalasoc.ui.components.CollaboratorSelectorCard
import br.com.leorvergani.escalasoc.ui.components.PremiumHeader
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SectionHeader
import br.com.leorvergani.escalasoc.ui.components.SettingsCard
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.theme.SocOnPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated
import br.com.leorvergani.escalasoc.ui.theme.SocTertiary
import java.io.File

@Composable
fun SettingsScreen() {
    val result = ScaleSession.lastParseResult

    ScreenContainer {
        PremiumHeader()
        SectionHeader("Perfil")

        if (result == null) {
            SocCard(containerColor = SocSurfaceElevated) {
                Text("Nenhuma escala processada", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
                Text("Importe uma planilha para escolher o técnico/analista.", color = SocOnSurfaceVariant)
            }
        } else {
            val worked = result.days.count { it.type.isWorkShift }
            val rest = result.days.size - worked
            val hours = worked * 6
            val criticalAlerts = GenerateScaleAlertsUseCase()(result).count { it.severity.name == "CRITICO" }

            SocCard(borderColor = SocPrimary.copy(alpha = 0.38f), containerColor = SocSurfaceElevated.copy(alpha = 0.88f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(58.dp).clip(CircleShape).background(SocPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(result.selectedCollaborator.initials(), color = SocOnPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Perfil selecionado", color = SocOnSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        Text(result.selectedCollaborator.orEmpty(), color = SocOnSurface, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Escala real carregada", color = SocTertiary, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Text("Período: ${result.periodStart} a ${result.periodEnd}", color = SocOnSurfaceVariant)
                Text("Arquivo: ${result.fileName}", color = SocOnSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            CollaboratorSelectorCard(
                collaborators = result.collaborators,
                selectedCollaborator = result.selectedCollaborator,
                onSelect = { collaborator ->
                    val cachePath = ScaleSession.cachePath
                    val extension = ScaleSession.fileExtension
                    if (cachePath != null && extension != null) {
                        val reparsed = ScaleWorkbookParser().parse(
                            file = File(cachePath),
                            fileName = result.fileName,
                            extension = extension,
                            selectedCollaborator = collaborator
                        )
                        ScaleSession.updateParseResult(reparsed)
                    }
                }
            )

            SocCard(borderColor = SocPrimary.copy(alpha = 0.25f)) {
                Text("Resumo do perfil", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ProfileMetric("Trabalho", "${worked}d", Modifier.weight(1f))
                    ProfileMetric("Folgas", "${rest}d", Modifier.weight(1f))
                    ProfileMetric("Horas", "${hours}h", Modifier.weight(1f))
                }
                Text("Alertas críticos: $criticalAlerts", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }

            SettingsCard(
                title = "Arquivo",
                items = listOf(
                    "Nome: ${result.fileName}",
                    "Tamanho: ${formatBytes(ScaleSession.fileSizeBytes ?: 0L)}",
                    "Extensão: .${ScaleSession.fileExtension.orEmpty()}",
                    "Cache: ${ScaleSession.cachePath.orEmpty()}"
                )
            )
        }

        SettingsCard(
            title = "Notificações",
            items = listOf("Plantão amanhã", "Folga amanhã", "Alterações na escala"),
            icon = Icons.Default.Notifications
        )
        SettingsCard(
            title = "Segurança",
            items = listOf("Sem senha SOC no app", "Login Microsoft futuro via MSAL", "Leitura segura do arquivo no cache interno"),
            icon = Icons.Default.Security
        )
        SettingsCard(
            title = "Regras validadas",
            items = listOf("6x1", "Descanso mínimo de 11h", "Inconsistências entre turnos"),
            icon = Icons.AutoMirrored.Filled.Rule
        )
    }
}

@Composable
private fun ProfileMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(14.dp)).background(SocSurfaceElevated).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = SocOnSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, color = SocOnSurfaceVariant, style = MaterialTheme.typography.labelSmall)
    }
}

private fun String?.initials(): String {
    val clean = this?.trim().orEmpty()
    return if (clean.isBlank()) "AS" else clean.take(2).uppercase()
}

private fun formatBytes(bytes: Long): String {
    val megabytes = bytes / (1024.0 * 1024.0)
    return "%.2f MB".format(megabytes)
}
