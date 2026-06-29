package br.com.leorvergani.escalasoc.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.notifications.NotificationPreferences
import br.com.leorvergani.escalasoc.data.notifications.NotificationScheduler
import br.com.leorvergani.escalasoc.data.notifications.NotificationSettings
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import br.com.leorvergani.escalasoc.data.session.ScaleSessionCoordinator
import br.com.leorvergani.escalasoc.data.session.validCollaborators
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
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SettingsScreen() {
    val result = ScaleSession.lastParseResult
    val context = LocalContext.current
    val coordinator = remember(context) { ScaleSessionCoordinator(context) }
    val notificationPreferences = remember(context) { NotificationPreferences(context.applicationContext) }
    val notificationScheduler = remember(context) { NotificationScheduler(context.applicationContext) }
    var notificationSettings by remember { mutableStateOf(notificationPreferences.load()) }

    fun updateNotificationSettings(settings: NotificationSettings) {
        notificationSettings = settings
        notificationPreferences.save(settings)
        notificationScheduler.reschedule(ScaleSession.lastParseResult)
    }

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
                        Text(result.selectedCollaborator.orEmpty(), color = SocOnSurface, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Escala salva no dispositivo", color = SocTertiary, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Text("Período: ${result.periodStart} a ${result.periodEnd}", color = SocOnSurfaceVariant)
                Text("Arquivo: ${result.fileName}", color = SocOnSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            CollaboratorSelectorCard(
                collaborators = result.validCollaborators(),
                selectedCollaborator = result.selectedCollaborator,
                onSelect = { collaborator -> coordinator.selectCollaborator(collaborator) }
            )

            SocCard(borderColor = SocPrimary.copy(alpha = 0.25f)) {
                Text("Resumo do perfil", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
                ProfileMetricsRow(worked = worked, rest = rest, hours = hours)
                Text("Alertas críticos: $criticalAlerts", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }

            SocCard(borderColor = SocPrimary.copy(alpha = 0.25f)) {
                Text("Armazenamento local", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
                Text("Arquivo salvo: ${ScaleSession.originalFileName ?: result.fileName}", color = SocOnSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Tamanho: ${formatBytes(ScaleSession.fileSizeBytes ?: 0L)}", color = SocOnSurfaceVariant)
                Text("Importado em: ${formatTimestamp(ScaleSession.lastImportTimestamp)}", color = SocOnSurfaceVariant)
                Text("Status: Escala salva no dispositivo", color = SocTertiary, style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = { coordinator.clearLocalScale() }) {
                    Text("Remover escala local", color = SocPrimary)
                }
            }
        }

        NotificationSettingsCard(
            settings = notificationSettings,
            selectedCollaborator = ScaleSession.selectedCollaborator,
            onSettingsChange = { updateNotificationSettings(it) },
            onReschedule = { notificationScheduler.reschedule(ScaleSession.lastParseResult) }
        )
        PauseSettingsCard(
            settings = notificationSettings,
            selectedCollaborator = ScaleSession.selectedCollaborator,
            onSettingsChange = { updateNotificationSettings(it) }
        )
        SettingsCard(
            title = "Segurança",
            items = listOf("Sem senha SOC no app", "Login Microsoft futuro", "Leitura segura do arquivo no armazenamento interno"),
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
private fun NotificationSettingsCard(
    settings: NotificationSettings,
    selectedCollaborator: String?,
    onSettingsChange: (NotificationSettings) -> Unit,
    onReschedule: () -> Unit
) {
    SocCard(borderColor = SocPrimary.copy(alpha = 0.30f), containerColor = SocSurfaceElevated.copy(alpha = 0.88f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Default.Notifications, contentDescription = null, tint = SocPrimary, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Notificações", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
                Text(if (settings.enabled) "Status: Ativas" else "Status: Inativas", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
        Text("Alertas são problemas detectados na escala. Notificações são lembretes enviados pelo celular.", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        NotificationToggle("Plantão amanhã", settings.notifyTomorrowShift) { onSettingsChange(settings.copy(notifyTomorrowShift = it)) }
        NotificationToggle("Folga amanhã", settings.notifyTomorrowRest) { onSettingsChange(settings.copy(notifyTomorrowRest = it)) }
        NotificationToggle("Entrada do turno", settings.notifyShiftStart) { onSettingsChange(settings.copy(notifyShiftStart = it)) }
        NotificationToggle("Saída do turno", settings.notifyShiftEnd) { onSettingsChange(settings.copy(notifyShiftEnd = it)) }
        NotificationToggle("Pausas", settings.notifyPauses) { onSettingsChange(settings.copy(notifyPauses = it)) }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Minutos antes do turno", color = SocOnSurface, style = MaterialTheme.typography.bodyMedium)
                Text("${settings.minutesBeforeShift} minutos", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { onSettingsChange(settings.copy(minutesBeforeShift = (settings.minutesBeforeShift - 5).coerceAtLeast(0))) }) {
                Icon(Icons.Default.Remove, contentDescription = "Reduzir", tint = SocPrimary)
            }
            IconButton(onClick = { onSettingsChange(settings.copy(minutesBeforeShift = (settings.minutesBeforeShift + 5).coerceAtMost(180))) }) {
                Icon(Icons.Default.Add, contentDescription = "Aumentar", tint = SocPrimary)
            }
        }
        Text("Técnico: ${selectedCollaborator.orEmpty().ifBlank { "nenhum selecionado" }}", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        TextButton(onClick = onReschedule) {
            Text("Reprogramar notificações", color = SocPrimary)
        }
    }
}

@Composable
private fun PauseSettingsCard(
    settings: NotificationSettings,
    selectedCollaborator: String?,
    onSettingsChange: (NotificationSettings) -> Unit
) {
    val pause = settings.pauseReminder
    SocCard(borderColor = SocTertiary.copy(alpha = 0.30f), containerColor = SocSurfaceElevated.copy(alpha = 0.86f)) {
        Text("Pausas", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
        NotificationToggle("Pausa 1 habilitada", pause.enabled) {
            onSettingsChange(settings.copy(pauseReminder = pause.copy(enabled = it)))
        }
        Text("Pausa configurada: ${pause.startTime} - ${pause.endLabel()}", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Text("Duração: ${pause.durationMinutes} minutos", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Text("Técnico: ${selectedCollaborator.orEmpty().ifBlank { "perfil selecionado" }}", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("As pausas são aplicadas ao perfil selecionado.", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun NotificationToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = SocOnSurface, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ProfileMetricsRow(worked: Int, rest: Int, hours: Int) {
    val metrics = listOf(
        "Trabalho" to "${worked}d",
        "Folgas" to "${rest}d",
        "Horas" to "${hours}h"
    )
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth < 330.dp) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(metrics) { (label, value) ->
                    ProfileMetric(label, value, Modifier.width(104.dp))
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                metrics.forEach { (label, value) ->
                    ProfileMetric(label, value, Modifier.weight(1f))
                }
            }
        }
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

private fun br.com.leorvergani.escalasoc.data.notifications.PauseReminder.endLabel(): String {
    return runCatching {
        java.time.LocalTime.parse(startTime).plusMinutes(durationMinutes.toLong()).toString()
    }.getOrDefault(startTime)
}

private fun String?.initials(): String {
    val clean = this?.trim().orEmpty()
    return if (clean.isBlank()) "AS" else clean.take(2).uppercase()
}

private fun formatBytes(bytes: Long): String {
    val megabytes = bytes / (1024.0 * 1024.0)
    return "%.2f MB".format(megabytes)
}

private fun formatTimestamp(timestamp: Long?): String {
    if (timestamp == null || timestamp <= 0L) return "Não informado"
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    return Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).format(formatter)
}
