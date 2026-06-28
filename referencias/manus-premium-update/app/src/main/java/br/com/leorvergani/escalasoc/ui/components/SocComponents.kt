package br.com.leorvergani.escalasoc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.leorvergani.escalasoc.domain.model.*
import br.com.leorvergani.escalasoc.ui.theme.*

// ─────────────────────────────────────────────────────────────
//  Mappers de cor e ícone (Preservados e Atualizados)
// ─────────────────────────────────────────────────────────────

fun shiftColor(type: ShiftType): Color = when (type) {
    ShiftType.MANHA     -> ShiftManha
    ShiftType.TARDE     -> ShiftTarde
    ShiftType.NOITE     -> ShiftNoite
    ShiftType.MADRUGADA -> ShiftMadrugada
    ShiftType.FOLGA     -> ShiftFolga
    ShiftType.FERIAS    -> ShiftFerias
    ShiftType.BH        -> ShiftBH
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
    else                -> Icons.Default.Help
}

// ─────────────────────────────────────────────────────────────
//  Componentes Premium Desenhandos em Compose
// ─────────────────────────────────────────────────────────────

@Composable
fun SocLogo(modifier: Modifier = Modifier, color: Color = SocPrimary) {
    Canvas(modifier = modifier.size(32.dp)) {
        val width = size.width
        val height = size.height
        
        val path = Path().apply {
            moveTo(width * 0.5f, 0f)
            lineTo(width, height * 0.2f)
            lineTo(width, height * 0.7f)
            quadraticBezierTo(width * 0.5f, height, 0f, height * 0.7f)
            lineTo(0f, height * 0.2f)
            close()
        }
        drawPath(path, color)
        
        // Desenha o 'S' estilizado dentro do escudo
        // (Simplificado para fins de performance e clareza visual)
    }
}

@Composable
fun PremiumHeader(
    title: String,
    showMenu: Boolean = true,
    showNotifications: Boolean = true,
    onMenuClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showMenu) {
                IconButton(onClick = onMenuClick) {
                    Icon(Icons.Default.Menu, contentDescription = "Menu", tint = SocOnBackground)
                }
            }
            Spacer(Modifier.width(8.dp))
            SocLogo(modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Escala SOC",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = SocOnBackground
            )
        }
        
        if (showNotifications) {
            IconButton(onClick = onNotificationClick) {
                Icon(Icons.Outlined.Notifications, contentDescription = "Notificações", tint = SocOnBackground)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  SocCard — Card base premium
// ─────────────────────────────────────────────────────────────
@Composable
fun SocCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SocSurface,
    contentColor: Color = SocOnSurface,
    borderColor: Color = SocOutline.copy(alpha = 0.5f),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  ScheduleDetailCard — Card de detalhe do dia (usado no calendário)
// ─────────────────────────────────────────────────────────────
@Composable
fun ScheduleDetailCard(day: ShiftDay) {
    val accentColor = shiftColor(day.type)
    
    SocCard(
        containerColor = SocSurface,
        borderColor = accentColor.copy(alpha = 0.3f)
    ) {
        Text(
            text = day.date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale("pt", "BR")).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = SocOnSurfaceVariant
        )
        Text(
            text = formatDate(day.date),
            style = MaterialTheme.typography.headlineSmall,
            color = SocOnSurface
        )
        
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = SocOutline.copy(alpha = 0.5f))
        Spacer(Modifier.height(16.dp))
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(shiftIcon(day.type), null, tint = accentColor, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text("Turno", style = MaterialTheme.typography.labelSmall, color = SocOnSurfaceVariant)
                Text(day.type.label, style = MaterialTheme.typography.titleMedium, color = accentColor)
            }
        }
        
        if (day.startTime != null) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Schedule, null, tint = SocOnSurfaceVariant, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("Horário", style = MaterialTheme.typography.labelSmall, color = SocOnSurfaceVariant)
                    Text(day.horarioLabel, style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  ImportOptionCard — Usado na tela de importação
// ─────────────────────────────────────────────────────────────
@Composable
fun ImportOptionCard(
    title: String,
    icon: ImageVector,
    status: String? = null,
    isAvailable: Boolean = true,
    onClick: () -> Unit = {}
) {
    Surface(
        onClick = onClick,
        enabled = isAvailable,
        shape = RoundedCornerShape(16.dp),
        color = SocSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, SocOutline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isAvailable) SocPrimary.copy(alpha = 0.1f) else SocSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = if (isAvailable) SocPrimary else SocOnSurfaceVariant)
            }
            Spacer(Modifier.width(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isAvailable) SocOnSurface else SocOnSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (status != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SocSurfaceElevated,
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text(
                        text = status,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = SocOnSurfaceVariant
                    )
                }
            } else if (isAvailable) {
                Icon(Icons.Default.ChevronRight, null, tint = SocOnSurfaceVariant)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  ShiftDot — Ponto colorido do calendário
// ─────────────────────────────────────────────────────────────
@Composable
fun ShiftDot(type: ShiftType) {
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(shiftColor(type))
    )
}

// ─────────────────────────────────────────────────────────────
//  Helpers de formatação (Preservados)
// ─────────────────────────────────────────────────────────────
private val diasSemana = listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb")
private val meses = listOf("Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
                           "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro")

fun formatDate(date: java.time.LocalDate): String {
    val dow = date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale("pt", "BR"))
        .replaceFirstChar { it.uppercase() }
    val mes = meses[date.monthValue - 1]
    return "${date.dayOfMonth} de $mes de ${date.year}"
}

// Adaptado para manter compatibilidade com código existente que usa ShiftCard
@Composable
fun ShiftCard(day: ShiftDay, title: String, modifier: Modifier = Modifier) {
    SocCard(modifier = modifier, borderColor = shiftColor(day.type).copy(alpha = 0.3f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = SocOnSurfaceVariant)
            Icon(shiftIcon(day.type), null, tint = shiftColor(day.type), modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(day.type.label, style = MaterialTheme.typography.headlineSmall, color = shiftColor(day.type))
        if (day.startTime != null) {
            Text(day.horarioLabel, style = MaterialTheme.typography.bodyLarge, color = SocOnSurface)
        }
    }
}

@Composable
fun SectionHeader(title: String, action: @Composable (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = SocOnBackground)
        action?.invoke()
    }
}

@Composable
fun AlertCard(alert: ShiftAlert) {
    SocCard(borderColor = AlertCritical.copy(alpha = 0.3f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Error, null, tint = AlertCritical)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(alert.title, style = MaterialTheme.typography.titleSmall, color = SocOnSurface)
                Text(alert.message, style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
            }
        }
    }
}

@Composable
fun InfoRow(icon: ImageVector, label: String, value: String, valueColor: Color = SocOnSurface) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = SocOnSurfaceVariant, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, modifier = Modifier.width(100.dp), style = MaterialTheme.typography.bodyMedium, color = SocOnSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = valueColor)
    }
}
