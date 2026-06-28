package br.com.leorvergani.escalasoc.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.leorvergani.escalasoc.ui.theme.*

// ─────────────────────────────────────────────────────────────
//  SettingsViewModel (leve — apenas UI state)
// ─────────────────────────────────────────────────────────────
data class SettingsUiState(
    val notifyShiftTomorrow:  Boolean = true,
    val notifyDayOffTomorrow: Boolean = true,
    val notifyScaleChanges:   Boolean = true,
    val notifyInconsistencies: Boolean = true,
    val notificationHour:     Int = 19,
    val notificationMinute:   Int = 0,
    val oneDriveFolderPath:   String = "EscalaSOC",
    val expectedFileName:     String = "escala_soc.json",
    val isMsalConnected:      Boolean = false,
    val syncStatus:           String? = null,
    val isImporting:          Boolean = false
)

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    // SAF — Storage Access Framework para importar arquivo JSON/XLSX
    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.importFromUri(context, it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        // ── Cabeçalho ─────────────────────────────────────
        Surface(
            modifier       = Modifier.fillMaxWidth(),
            color          = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Text(
                "Configurações",
                style    = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color    = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
            )
        }

        Column(
            modifier            = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            // ── Seção: Fonte da Escala ─────────────────────
            SettingsSectionHeader("Fonte da Escala", Icons.Default.CloudDownload)

            // Importar manualmente
            SettingsButton(
                icon    = Icons.Default.FolderOpen,
                title   = "Importar arquivo",
                subtitle = "JSON, XLSX (em breve)",
                enabled  = !state.isImporting
            ) {
                fileLauncher.launch(
                    arrayOf(
                        "application/json",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "application/vnd.ms-excel",
                        "*/*"
                    )
                )
            }

            state.syncStatus?.let { status ->
                StatusBanner(status)
            }

            HorizontalDivider(
                modifier  = Modifier.padding(vertical = 4.dp),
                color     = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            )

            // ── Seção: OneDrive / Microsoft Graph ──────────
            SettingsSectionHeader("OneDrive & Microsoft Graph", Icons.Default.Cloud)

            // Status de conexão
            MsalConnectionCard(
                isConnected = state.isMsalConnected,
                onConnect   = { viewModel.connectMsal() },
                onDisconnect= { viewModel.disconnectMsal() },
                onSync      = { viewModel.syncFromOneDrive() }
            )

            // Caminho da pasta no OneDrive
            SettingsTextField(
                icon     = Icons.Default.FolderSpecial,
                label    = "Pasta no OneDrive",
                value    = state.oneDriveFolderPath,
                onChange = { viewModel.setOneDrivePath(it) }
            )

            // Nome do arquivo esperado
            SettingsTextField(
                icon     = Icons.Default.Description,
                label    = "Arquivo esperado",
                value    = state.expectedFileName,
                onChange = { viewModel.setExpectedFileName(it) }
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color    = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            )

            // ── Seção: Notificações ────────────────────────
            SettingsSectionHeader("Notificações", Icons.Default.Notifications)

            // Horário da notificação diária
            NotificationTimeRow(
                hour   = state.notificationHour,
                minute = state.notificationMinute,
                onSet  = { h, m -> viewModel.setNotificationTime(h, m) }
            )

            SettingsToggle(
                icon     = Icons.Default.NightlightRound,
                title    = "Avisar plantão amanhã",
                subtitle = "Notificação antes do turno",
                checked  = state.notifyShiftTomorrow,
                onToggle = { viewModel.toggle { copy(notifyShiftTomorrow = it) } }
            )

            SettingsToggle(
                icon     = Icons.Default.BeachAccess,
                title    = "Avisar folga amanhã",
                subtitle = "Lembrete de folga no dia anterior",
                checked  = state.notifyDayOffTomorrow,
                onToggle = { viewModel.toggle { copy(notifyDayOffTomorrow = it) } }
            )

            SettingsToggle(
                icon     = Icons.Default.ChangeCircle,
                title    = "Avisar alterações na escala",
                subtitle = "Quando o arquivo OneDrive mudar",
                checked  = state.notifyScaleChanges,
                onToggle = { viewModel.toggle { copy(notifyScaleChanges = it) } }
            )

            SettingsToggle(
                icon     = Icons.Default.Warning,
                title    = "Avisar inconsistências",
                subtitle = "Regra 6x1 e descanso < 11h",
                checked  = state.notifyInconsistencies,
                onToggle = { viewModel.toggle { copy(notifyInconsistencies = it) } }
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color    = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            )

            // ── Seção: Dados ───────────────────────────────
            SettingsSectionHeader("Dados locais", Icons.Default.Storage)

            SettingsButton(
                icon     = Icons.Default.DeleteForever,
                title    = "Limpar dados locais",
                subtitle = "Remove toda a escala do dispositivo",
                isDanger = true
            ) {
                viewModel.clearLocalData()
            }

            Spacer(Modifier.height(80.dp))
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  Componentes internos
// ─────────────────────────────────────────────────────────────

@Composable
private fun SettingsSectionHeader(title: String, icon: ImageVector) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SettingsButton(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    isDanger: Boolean = false,
    onClick: () -> Unit
) {
    val accent = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Surface(
        onClick   = onClick,
        shape     = RoundedCornerShape(12.dp),
        color     = MaterialTheme.colorScheme.surfaceVariant,
        modifier  = Modifier.fillMaxWidth(),
        enabled   = enabled
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = accent.copy(alpha = if (enabled) 1f else 0.4f), modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = accent.copy(alpha = if (enabled) 1f else 0.5f))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 0.8f else 0.4f))
            }
            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SettingsToggle(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        shape  = RoundedCornerShape(12.dp),
        color  = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun SettingsTextField(
    icon: ImageVector,
    label: String,
    value: String,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value           = value,
        onValueChange   = onChange,
        label           = { Text(label) },
        leadingIcon     = { Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        modifier        = Modifier.fillMaxWidth(),
        singleLine      = true,
        shape           = RoundedCornerShape(12.dp),
        colors          = OutlinedTextFieldDefaults.colors(
            focusedBorderColor   = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedLabelColor    = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
private fun MsalConnectionCard(
    isConnected: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onSync: () -> Unit
) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(12.dp),
        colors    = CardDefaults.cardColors(
            containerColor = if (isConnected) ShiftFolgaContainer else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (isConnected) Icons.Default.CloudDone else Icons.Default.CloudOff,
                    null,
                    tint = if (isConnected) ShiftFolga else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (isConnected) "Microsoft conectado" else "Não conectado ao Microsoft",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isConnected) ShiftOnFolga else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (isConnected) "OneDrive sincronizado" else "Conecte para sincronizar automaticamente",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isConnected) ShiftOnFolga.copy(0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isConnected) {
                    Button(
                        onClick  = onConnect,
                        modifier = Modifier.weight(1f),
                        colors   = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Login, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Conectar")
                    }
                } else {
                    OutlinedButton(onClick = onSync, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Sync, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sincronizar")
                    }
                    OutlinedButton(
                        onClick = onDisconnect,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Sair")
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationTimeRow(hour: Int, minute: Int, onSet: (Int, Int) -> Unit) {
    Surface(
        shape  = RoundedCornerShape(12.dp),
        color  = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Schedule, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                Column {
                    Text("Horário da notificação diária", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
                    Text("Lembrete diário enviado às:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                "%02d:%02d".format(hour, minute),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun StatusBanner(status: String) {
    val isError = status.contains("Erro", ignoreCase = true)
    Surface(
        shape  = RoundedCornerShape(8.dp),
        color  = if (isError) AlertCriticalContainer else ShiftFolgaContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (isError) Icons.Default.Error else Icons.Default.CheckCircle,
                null,
                tint = if (isError) AlertCritical else ShiftFolga,
                modifier = Modifier.size(16.dp)
            )
            Text(
                status,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) AlertOnCritical else ShiftOnFolga
            )
        }
    }
}
