package br.com.leorvergani.escalasoc.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.leorvergani.escalasoc.ui.components.*
import br.com.leorvergani.escalasoc.ui.theme.*
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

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
            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SocPrimary)
                }
            } else {
                Spacer(Modifier.height(16.dp))
                
                // Saudação e Data
                Text(
                    text = "Olá, ${state.colaborador ?: "Analista"}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SocOnBackground
                )
                Text(
                    text = state.today.format(DateTimeFormatter.ofPattern("EEEE, dd 'de' MMMM", Locale("pt", "BR"))),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SocOnSurfaceVariant
                )

                Spacer(Modifier.height(24.dp))

                // Card Próximo Turno Premium
                state.nextWorkShift?.let { nextShift ->
                    SectionHeader(title = "Próximo Plantão")
                    ShiftCard(
                        day = nextShift,
                        title = if (nextShift.date == state.today) "Seu turno hoje" else "Próximo compromisso"
                    )
                }

                Spacer(Modifier.height(24.dp))

                // Resumo Semanal (Mockup Style)
                SectionHeader(title = "Resumo da Semana")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryCard(
                        label = "Trabalho",
                        value = "${state.consecutiveWorkDays} dias",
                        icon = Icons.Default.WorkHistory,
                        color = SocPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        label = "Folgas",
                        value = "2 dias",
                        icon = Icons.Default.EventAvailable,
                        color = ShiftFolga,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (state.urgentAlerts.isNotEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    SectionHeader(title = "Alertas de Segurança")
                    state.urgentAlerts.forEach { alert ->
                        AlertCard(alert = alert)
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
            
            Spacer(Modifier.height(100.dp))
        }
    }
}

@Composable
fun SummaryCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    SocCard(modifier = modifier, borderColor = color.copy(alpha = 0.2f)) {
        Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(12.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = SocOnSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
    }
}
