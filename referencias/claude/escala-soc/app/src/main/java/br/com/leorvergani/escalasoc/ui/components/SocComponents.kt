package br.com.leorvergani.escalasoc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.domain.model.*
import br.com.leorvergani.escalasoc.ui.theme.*

// ─────────────────────────────────────────────────────────────
//  Mappers de cor por tipo de turno
// ─────────────────────────────────────────────────────────────

fun shiftColor(type: ShiftType): Color = when (type) {
    ShiftType.MANHA     -> ShiftManha
    ShiftType.TARDE     -> ShiftTarde
    ShiftType.NOITE     -> ShiftNoite
    ShiftType.MADRUGADA -> ShiftMadrugada
    ShiftType.FOLGA     -> ShiftFolga
    ShiftType.FERIAS    -> ShiftFerias
    ShiftType.BH        -> ShiftBH
    ShiftType.AFASTAMENTO, ShiftType.ANIVERSARIO -> ShiftAfastamento
    else                -> ShiftAfastamento
}

fun shiftContainerColor(type: ShiftType): Color = when (type) {
    ShiftType.MANHA     -> ShiftManhaContainer
    ShiftType.TARDE     -> ShiftTardeContainer
    ShiftType.NOITE     -> ShiftNoiteContainer
    ShiftType.MADRUGADA -> ShiftMadrugadaContainer
    ShiftType.FOLGA     -> ShiftFolgaContainer
    ShiftType.FERIAS    -> ShiftFeriasContainer
    ShiftType.BH        -> ShiftBHContainer
    else                -> ShiftAfastamentoContainer
}

fun shiftOnColor(type: ShiftType): Color = when (type) {
    ShiftType.MANHA     -> ShiftOnManha
    ShiftType.TARDE     -> ShiftOnTarde
    ShiftType.NOITE     -> ShiftOnNoite
    ShiftType.MADRUGADA -> ShiftOnMadrugada
    ShiftType.FOLGA     -> ShiftOnFolga
    ShiftType.FERIAS    -> ShiftOnFerias
    ShiftType.BH        -> ShiftOnBH
    else                -> ShiftOnAfastamento
}

fun shiftIcon(type: ShiftType): ImageVector = when (type) {
    ShiftType.MANHA     -> Icons.Default.WbSunny
    ShiftType.TARDE     -> Icons.Default.WbTwilight
    ShiftType.NOITE     -> Icons.Default.Nightlight
    ShiftType.MADRUGADA -> Icons.Default.DarkMode
    ShiftType.FOLGA     -> Icons.Default.BeachAccess
    ShiftType.FERIAS    -> Icons.Default.FlightTakeoff
    ShiftType.BH        -> Icons.Default.AccountBalance
    ShiftType.AFASTAMENTO -> Icons.Default.LocalHospital
    else                -> Icons.Default.Help
}

fun alertColor(severity: AlertSeverity): Color = when (severity) {
    AlertSeverity.INFO    -> AlertInfo
    AlertSeverity.ATENCAO -> AlertWarning
    AlertSeverity.CRITICO -> AlertCritical
}

fun alertContainerColor(severity: AlertSeverity): Color = when (severity) {
    AlertSeverity.INFO    -> AlertInfoContainer
    AlertSeverity.ATENCAO -> AlertWarningContainer
    AlertSeverity.CRITICO -> AlertCriticalContainer
}

fun alertOnColor(severity: AlertSeverity): Color = when (severity) {
    AlertSeverity.INFO    -> AlertOnInfo
    AlertSeverity.ATENCAO -> AlertOnWarning
    AlertSeverity.CRITICO -> AlertOnCritical
}

fun alertIcon(severity: AlertSeverity): ImageVector = when (severity) {
    AlertSeverity.INFO    -> Icons.Default.Info
    AlertSeverity.ATENCAO -> Icons.Default.Warning
    AlertSeverity.CRITICO -> Icons.Default.Error
}

// ─────────────────────────────────────────────────────────────
//  ShiftCard — card grande do próximo plantão
// ─────────────────────────────────────────────────────────────
@Composable
fun ShiftCard(
    day: ShiftDay,
    title: String,
    modifier: Modifier = Modifier
) {
    val containerColor = shiftContainerColor(day.type)
    val accentColor    = shiftColor(day.type)
    val textColor      = shiftOnColor(day.type)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Linha superior: label e ícone
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text  = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor.copy(alpha = 0.7f)
                )
                Icon(
                    imageVector        = shiftIcon(day.type),
                    contentDescription = day.type.label,
                    tint               = accentColor,
                    modifier           = Modifier.size(28.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            // Nome do turno
            Text(
                text  = day.type.label,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )

            // Horário
            if (day.startTime != null && day.endTime != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text  = day.horarioLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor
                )
            }

            // Data
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = accentColor.copy(alpha = 0.3f), thickness = 1.dp)
            Spacer(Modifier.height(8.dp))
            Text(
                text  = formatDate(day.date),
                style = MaterialTheme.typography.bodyMedium,
                color = textColor.copy(alpha = 0.7f)
            )

            // Alertas embarcados
            if (day.alerts.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                day.alerts.forEach { alert ->
                    ShiftAlertChip(alert)
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  AlertCard — card de alerta na tela de Alertas
// ─────────────────────────────────────────────────────────────
@Composable
fun AlertCard(
    alert: ShiftAlert,
    modifier: Modifier = Modifier
) {
    val containerColor = alertContainerColor(alert.severity)
    val accentColor    = alertColor(alert.severity)
    val textColor      = alertOnColor(alert.severity)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Ícone de severidade
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector        = alertIcon(alert.severity),
                    contentDescription = alert.severity.label,
                    tint               = accentColor,
                    modifier           = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text  = alert.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = textColor
                    )
                    SeverityBadge(alert.severity)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text  = alert.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor.copy(alpha = 0.8f)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text  = formatDate(alert.date),
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor.copy(alpha = 0.5f)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  Chip de alerta pequeno (dentro do ShiftCard)
// ─────────────────────────────────────────────────────────────
@Composable
private fun ShiftAlertChip(alert: ShiftAlert) {
    val color = alertColor(alert.severity)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(alertIcon(alert.severity), null, tint = color, modifier = Modifier.size(12.dp))
        Text(alert.title, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

// ─────────────────────────────────────────────────────────────
//  Severity Badge
// ─────────────────────────────────────────────────────────────
@Composable
fun SeverityBadge(severity: AlertSeverity) {
    val color = alertColor(severity)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text  = severity.label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}

// ─────────────────────────────────────────────────────────────
//  Info Row (linha de dado com ícone)
// ─────────────────────────────────────────────────────────────
@Composable
fun InfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(120.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = valueColor)
    }
}

// ─────────────────────────────────────────────────────────────
//  Section Header (título de seção)
// ─────────────────────────────────────────────────────────────
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text  = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground
        )
        action?.invoke()
    }
}

// ─────────────────────────────────────────────────────────────
//  Helper de formatação de data
// ─────────────────────────────────────────────────────────────
private val diasSemana = listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb")
private val meses = listOf("Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
                           "Jul", "Ago", "Set", "Out", "Nov", "Dez")

fun formatDate(date: java.time.LocalDate): String {
    val dow = diasSemana[date.dayOfWeek.value % 7]
    val mes = meses[date.monthValue - 1]
    return "$dow, ${date.dayOfMonth} $mes ${date.year}"
}
