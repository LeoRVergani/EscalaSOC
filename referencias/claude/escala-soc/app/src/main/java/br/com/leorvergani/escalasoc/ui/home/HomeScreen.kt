package br.com.leorvergani.escalasoc.ui.home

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import br.com.leorvergani.escalasoc.ui.components.*
import br.com.leorvergani.escalasoc.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (state.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color    = MaterialTheme.colorScheme.primary
            )
        } else {
            HomeContent(state = state, onRefresh = viewModel::refresh)
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ── Cabeçalho ──────────────────────────────────────────
        HomeHeader(state.today, onRefresh)

        // ── Status do dia atual ─────────────────────────────────
        TodayStatusCard(state)

        // ── Próximo plantão ─────────────────────────────────────
        state.nextWorkShift?.let { nextShift ->
            SectionHeader(
                title  = "Próximo Plantão",
                action = {
                    val daysUntil = java.time.temporal.ChronoUnit.DAYS
                        .between(state.today, nextShift.date)
                    Text(
                        text  = if (daysUntil == 0L) "Hoje" else "em ${daysUntil}d",
                        style = MaterialTheme.typography.labelMedium,
                        color = shiftColor(nextShift.type)
                    )
                }
            )
            ShiftCard(
                day   = nextShift,
                title = when {
                    nextShift.date == state.today            -> "Hoje você trabalha"
                    nextShift.date == state.today.plusDays(1)-> "Amanhã você trabalha"
                    else -> "Próximo: ${formatDate(nextShift.date)}"
                }
            )

            // Descanso antes do próximo turno
            state.restMinutesBeforeNext?.let { minutes ->
                RestWarningCard(minutes)
            }
        } ?: EmptyStateCard(
            icon    = Icons.Default.EventAvailable,
            message = "Nenhum plantão agendado nos próximos dias."
        )

        // ── Próxima folga ───────────────────────────────────────
        state.nextDayOff?.let { nextOff ->
            SectionHeader(title = "Próxima Folga")
            ShiftCard(
                day   = nextOff,
                title = when {
                    nextOff.date == state.today            -> "Hoje você está de folga 🎉"
                    nextOff.date == state.today.plusDays(1)-> "Amanhã você está de folga"
                    else -> "Folga em ${java.time.temporal.ChronoUnit.DAYS.between(state.today, nextOff.date)}d"
                }
            )
        }

        // ── Dias consecutivos ───────────────────────────────────
        if (state.consecutiveWorkDays > 0) {
            ConsecutiveDaysCard(state.consecutiveWorkDays)
        }

        // ── Alertas urgentes ────────────────────────────────────
        if (state.urgentAlerts.isNotEmpty()) {
            SectionHeader(title = "Alertas da Semana")
            state.urgentAlerts.forEach { alert ->
                AlertCard(alert = alert)
            }
        }

        // Espaço para a bottom navigation
        Spacer(Modifier.height(80.dp))
    }
}

// ─────────────────────────────────────────────────────────────
//  Cabeçalho com data atual e botão de refresh
// ─────────────────────────────────────────────────────────────
@Composable
private fun HomeHeader(today: LocalDate, onRefresh: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column {
            Text(
                text  = "Escala SOC",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text  = today.format(
                    DateTimeFormatter.ofPattern("EEEE, dd 'de' MMMM", Locale("pt", "BR"))
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onRefresh) {
            Icon(
                imageVector        = Icons.Default.Refresh,
                contentDescription = "Atualizar",
                tint               = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  Card de status do dia atual
// ─────────────────────────────────────────────────────────────
@Composable
private fun TodayStatusCard(state: HomeUiState) {
    val todayShift = state.todayShift
    val bgColor    = todayShift?.let { shiftContainerColor(it.type) }
                     ?: MaterialTheme.colorScheme.surfaceVariant

    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(16.dp),
        colors    = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text  = "Hoje",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (todayShift != null) shiftOnColor(todayShift.type).copy(0.7f)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text  = todayShift?.type?.label ?: "Sem escala hoje",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (todayShift != null) shiftColor(todayShift.type)
                            else MaterialTheme.colorScheme.onSurface
                )
                if (todayShift?.startTime != null) {
                    Text(
                        text  = todayShift.horarioLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (todayShift != null) shiftOnColor(todayShift.type).copy(0.8f)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector        = if (todayShift != null) shiftIcon(todayShift.type) else Icons.Default.CalendarToday,
                contentDescription = null,
                tint               = if (todayShift != null) shiftColor(todayShift.type)
                                     else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier           = Modifier.size(40.dp)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  Card de aviso de descanso insuficiente
// ─────────────────────────────────────────────────────────────
@Composable
private fun RestWarningCard(restMinutes: Long) {
    val hours = restMinutes / 60
    val mins  = restMinutes % 60
    val label = if (mins > 0) "${hours}h${mins}min" else "${hours}h"

    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(12.dp),
        colors    = CardDefaults.cardColors(containerColor = AlertWarningContainer)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Warning, null,
                tint     = AlertWarning,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    "Descanso antes do próximo turno: $label",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = AlertOnWarning
                )
                if (restMinutes < 11 * 60) {
                    Text(
                        "⚠ Abaixo do mínimo de 11h exigido por lei",
                        style = MaterialTheme.typography.labelSmall,
                        color = AlertWarning
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  Card de dias consecutivos
// ─────────────────────────────────────────────────────────────
@Composable
private fun ConsecutiveDaysCard(days: Int) {
    val isWarning = days >= 5
    val isCritical = days > 6
    val containerColor = when {
        isCritical -> AlertCriticalContainer
        isWarning  -> AlertWarningContainer
        else       -> MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = when {
        isCritical -> AlertOnCritical
        isWarning  -> AlertOnWarning
        else       -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val accentColor = when {
        isCritical -> AlertCritical
        isWarning  -> AlertWarning
        else       -> MaterialTheme.colorScheme.secondary
    }

    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(12.dp),
        colors    = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Indicador numérico
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text  = "$days",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = accentColor
                )
            }
            Column {
                Text(
                    "Dias seguidos trabalhados",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = textColor
                )
                Text(
                    when {
                        isCritical -> "Regra 6x1 violada! Descanso necessário."
                        isWarning  -> "Atenção: se aproximando do limite de 6 dias."
                        else       -> "Dentro do limite legal."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor.copy(alpha = 0.75f)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  Empty state
// ─────────────────────────────────────────────────────────────
@Composable
private fun EmptyStateCard(icon: androidx.compose.ui.graphics.vector.ImageVector, message: String) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(12.dp),
        colors    = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(24.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(8.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
