package br.com.leorvergani.escalasoc.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.leorvergani.escalasoc.domain.model.*
import br.com.leorvergani.escalasoc.ui.components.*
import br.com.leorvergani.escalasoc.ui.theme.*
import java.time.YearMonth
import java.util.Locale

private val MESES_PT = listOf(
    "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
    "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val showSheet  = state.selectedDay != null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // ── Navegação de mês ──────────────────────────────
            MonthNavigationHeader(
                currentMonth = state.currentMonth,
                onPrev       = viewModel::prevMonth,
                onNext       = viewModel::nextMonth
            )

            Spacer(Modifier.height(12.dp))

            // ── Calendário ────────────────────────────────────
            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                CalendarMonthView(
                    yearMonth  = state.currentMonth,
                    days       = state.days,
                    selectedDay = state.selectedDay,
                    onDayClick = { day -> viewModel.selectDay(day) }
                )
            }

            // ── Resumo do mês ─────────────────────────────────
            if (!state.isLoading && state.days.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                MonthSummarySection(state.days)
            }

            Spacer(Modifier.height(80.dp))
        }

        // ── Bottom Sheet: detalhes do dia ─────────────────────
        if (showSheet && state.selectedDay != null) {
            ModalBottomSheet(
                onDismissRequest = { viewModel.selectDay(null) },
                sheetState       = sheetState,
                containerColor   = MaterialTheme.colorScheme.surface
            ) {
                DayDetailSheet(
                    day       = state.selectedDay!!,
                    onDismiss = { viewModel.selectDay(null) }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  Cabeçalho de navegação de mês
// ─────────────────────────────────────────────────────────────
@Composable
private fun MonthNavigationHeader(
    currentMonth: YearMonth,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrev) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Mês anterior",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text  = MESES_PT[currentMonth.monthValue - 1],
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text  = currentMonth.year.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        IconButton(onClick = onNext) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Próximo mês",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  Resumo do mês: contagem por tipo de turno
// ─────────────────────────────────────────────────────────────
@Composable
private fun MonthSummarySection(days: List<ShiftDay>) {
    val countByType = days.groupBy { it.type }
        .mapValues { it.value.size }
        .entries
        .sortedByDescending { it.value }
        .filter { it.key != ShiftType.INDEFINIDO }

    SectionHeader(title = "Resumo do Mês")

    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(12.dp),
        colors    = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            countByType.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { (type, count) ->
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = androidx.compose.ui.Modifier
                                    .size(12.dp)
                                    .then(
                                        androidx.compose.ui.Modifier
                                            .background(
                                                shiftColor(type),
                                                RoundedCornerShape(3.dp)
                                            )
                                    )
                            )
                            Text(
                                text  = "${type.label}: $count",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  Bottom Sheet: detalhes completos do dia
// ─────────────────────────────────────────────────────────────
@Composable
private fun DayDetailSheet(day: ShiftDay, onDismiss: () -> Unit) {
    val accentColor = shiftColor(day.type)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp)
    ) {
        // Handle bar visual
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(4.dp)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(2.dp))
                .align(Alignment.CenterHorizontally)
        )
        Spacer(Modifier.height(16.dp))

        // Título colorido
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(shiftIcon(day.type), null, tint = accentColor, modifier = Modifier.size(32.dp))
            Column {
                Text(
                    formatDate(day.date),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    day.type.label,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = accentColor
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(16.dp))

        // Detalhes
        if (day.startTime != null) {
            InfoRow(Icons.Default.Schedule, "Horário", day.horarioLabel, accentColor)
        }
        InfoRow(Icons.Default.Category, "Status", day.type.label)
        if (day.crossesMidnight) {
            InfoRow(Icons.Default.NightlightRound, "Vira dia", "Sim, término no dia seguinte")
        }
        day.observacao?.let { obs ->
            Spacer(Modifier.height(4.dp))
            InfoRow(Icons.Default.Notes, "Observação", obs)
        }

        // Alertas do dia
        if (day.alerts.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text(
                "Alertas",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            day.alerts.forEach { alert ->
                AlertCard(alert = alert)
                Spacer(Modifier.height(6.dp))
            }
        }

        Spacer(Modifier.height(16.dp))

        OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Fechar")
        }
    }
}
