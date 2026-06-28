package br.com.leorvergani.escalasoc.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.ui.components.*
import br.com.leorvergani.escalasoc.ui.theme.*

@Composable
fun ImportScaleScreen() {
    var isImported by remember { mutableStateOf(true) } // Simulação de estado importado para o mockup

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SocBackground)
            .padding(horizontal = 16.dp)
    ) {
        PremiumHeader(title = "Escala SOC")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(16.dp))

            Text(
                text = "Importar Escala",
                style = MaterialTheme.typography.headlineMedium,
                color = SocOnBackground
            )
            Text(
                text = "Escolha a origem do arquivo da escala que deseja importar.",
                style = MaterialTheme.typography.bodyMedium,
                color = SocOnSurfaceVariant
            )

            Spacer(Modifier.height(24.dp))

            // Opção: Arquivo Local
            if (isImported) {
                SocCard(borderColor = ShiftFolga.copy(alpha = 0.5f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ShiftFolga.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.FolderOpen, null, tint = ShiftFolga)
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Arquivo Local", style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
                            Spacer(Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(ShiftFolga.copy(alpha = 0.2f))
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, null, tint = ShiftFolga, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Escala importada com sucesso!", style = MaterialTheme.typography.labelSmall, color = ShiftFolga)
                                }
                            }
                        }
                        Icon(Icons.Default.ChevronRight, null, tint = SocOnSurfaceVariant)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "O arquivo da escala foi processado e está pronto para uso.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SocOnSurfaceVariant
                    )
                }
            } else {
                ImportOptionCard(
                    title = "Arquivo Local",
                    icon = Icons.Outlined.FolderOpen,
                    onClick = { /* Abrir seletor */ }
                )
            }

            Spacer(Modifier.height(16.dp))

            // Opção: OneDrive (Em breve)
            ImportOptionCard(
                title = "OneDrive / SharePoint",
                icon = Icons.Outlined.CloudQueue,
                status = "Em breve",
                isAvailable = false
            )

            Spacer(Modifier.height(24.dp))

            // Card Informativo
            SocCard(containerColor = SocSurfaceElevated, borderColor = Color.Transparent) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Info, null, tint = SocPrimary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "A importação deve seguir o modelo oficial da Escala SOC.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SocOnSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = { /* Baixar modelo */ },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Baixar modelo", color = SocPrimary, style = MaterialTheme.typography.labelLarge)
                                Icon(Icons.Default.ChevronRight, null, tint = SocPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(100.dp))
        }
    }
}
