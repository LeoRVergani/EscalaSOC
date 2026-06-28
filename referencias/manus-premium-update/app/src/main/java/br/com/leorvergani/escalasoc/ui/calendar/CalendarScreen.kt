package br.com.leorvergani.escalasoc.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ChevronLeft
import androidx.compose.material.icons.automirrored.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.leorvergani.escalasoc.ui.components.*
import br.com.leorvergani.escalasoc.ui.theme.*
import java.time.YearMonth

private val MESES_PT = listOf(
    "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
    "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
)

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SocBackground)
            .padding(horizontal = 16.dp)
    ) {
        // ── Header Premium ───────────────────────────────────
        PremiumHeader(
            title = "Escala SOC",
            onMenuClick = { /* Implementar menu lateral */ },
            onNotificationClick = { /* Abrir notificações */ }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(16.dp))

            // ── Navegação de mês Premium ────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${MESES_PT[state.currentMonth.monthValue - 1]} de ${state.currentMonth.year}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SocOnBackground
                )
                
                Row {
                    IconButton(onClick = viewModel::prevMonth) {
                        Icon(Icons.AutoMirrored.Filled.ChevronLeft, "Anterior", tint = SocOnSurface)
                    }
                    IconButton(onClick = viewModel::nextMonth) {
                        Icon(Icons.AutoMirrored.Filled.ChevronRight, "Próximo", tint = SocOnSurface)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── Calendário Premium ──────────────────────────────
            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SocPrimary)
                }
            } else {
                CalendarMonthView(
                    yearMonth = state.currentMonth,
                    days = state.days,
                    selectedDay = state.selectedDay,
                    onDayClick = { day -> viewModel.selectDay(day) }
                )
            }

            Spacer(Modifier.height(24.dp))

            // ── Detalhes do Dia Premium ─────────────────────────
            state.selectedDay?.let { selectedDay ->
                ScheduleDetailCard(day = selectedDay)
            } ?: run {
                // Estado vazio quando nada selecionado
                SocCard(borderColor = SocOutline.copy(alpha = 0.2f)) {
                    Text(
                        "Selecione um dia para ver os detalhes da escala.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SocOnSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(100.dp))
        }
    }
}
