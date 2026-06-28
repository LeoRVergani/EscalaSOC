package br.com.leorvergani.escalasoc.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.runtime.Composable
import br.com.leorvergani.escalasoc.data.parser.ScaleWorkbookParser
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import br.com.leorvergani.escalasoc.ui.components.CollaboratorSelectorCard
import br.com.leorvergani.escalasoc.ui.components.PremiumHeader
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SectionHeader
import br.com.leorvergani.escalasoc.ui.components.SettingsCard
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import java.io.File

@Composable
fun SettingsScreen() {
    val result = ScaleSession.lastParseResult

    ScreenContainer {
        PremiumHeader()
        SectionHeader("Perfil")

        if (result == null) {
            SocCard {
                androidx.compose.material3.Text("Nenhuma escala processada", color = SocOnSurface)
                androidx.compose.material3.Text("Importe uma planilha para escolher o técnico/analista.", color = SocOnSurfaceVariant)
            }
        } else {
            SocCard {
                androidx.compose.material3.Text("Perfil selecionado", color = SocOnSurface, style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                androidx.compose.material3.Text(result.selectedCollaborator.orEmpty(), color = SocOnSurface)
                androidx.compose.material3.Text("Período: ${result.periodStart} a ${result.periodEnd}", color = SocOnSurfaceVariant)
                androidx.compose.material3.Text("Arquivo: ${result.fileName}", color = SocOnSurfaceVariant)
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

            SettingsCard(
                title = "Arquivo copiado para o cache",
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

private fun formatBytes(bytes: Long): String {
    val megabytes = bytes / (1024.0 * 1024.0)
    return "%.2f MB".format(megabytes)
}
