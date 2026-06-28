package br.com.leorvergani.escalasoc.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.components.SelectedCollaboratorBadge
import br.com.leorvergani.escalasoc.ui.components.SocLogo
import br.com.leorvergani.escalasoc.ui.theme.SocOnBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated
import br.com.leorvergani.escalasoc.ui.theme.SocTertiary
import br.com.leorvergani.escalasoc.ui.components.shiftColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen() {
    val parseResult = ScaleSession.lastParseResult
    ScreenContainer(contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp)) {
        DashboardHeader()
        if (parseResult == null || parseResult.days.isEmpty()) {
            NextTurnDemoCard()
            DemoWeekSummary()
        } else {
            RealDashboard(parseResult)
        }
        SafetyCard()
    }
}

@Composable
private fun RealDashboard(result: ScaleParseResult) {
    val today = LocalDate.now()
    val inPeriod = result.periodStart != null && result.periodEnd != null && !today.isBefore(result.periodStart) && !today.isAfter(result.periodEnd)
    val referenceDate = if (inPeriod) today else result.periodStart ?: today
    val todayShift = result.days.firstOrNull { it.date == referenceDate }
    val nextShift = result.days.firstOrNull { it.date.isAfter(referenceDate) && it.type.isWorkShift }
    val nextRest = result.days.firstOrNull { !it.date.isBefore(referenceDate) && !it.type.isWorkShift }
    val consecutive = result.days.filter { !it.date.isAfter(referenceDate) }.takeLastWhile { it.type.isWorkShift }.size

    SocCard(borderColor = (todayShift?.let { shiftColor(it.type) } ?: SocPrimary).copy(alpha = 0.40f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("ESCALA REAL", style = MaterialTheme.typography.labelMedium, color = SocOnSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            RealBadge(result.selectedCollaborator.orEmpty())
        }
        if (!inPeriod) {
            Text("Data atual fora do período da escala", style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
            Text("Exibindo exemplo do primeiro dia processado.", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
        }
        todayShift?.let { day ->
            Text(day.date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy, EEEE", Locale.forLanguageTag("pt-BR"))), style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
            Text(day.label, style = MaterialTheme.typography.headlineSmall, color = shiftColor(day.type))
            Text(day.timeLabel, style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
            if (!day.notes.isNullOrBlank()) Text("Obs: ${day.notes}", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
        } ?: Text("Nenhum dia encontrado para a data de referência.", style = MaterialTheme.typography.bodyMedium, color = SocOnSurfaceVariant)
    }

    SocCard(borderColor = SocOutline.copy(alpha = 0.45f)) {
        Text("Próximos eventos", style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
        EventLine("Próximo turno", nextShift)
        EventLine("Próxima folga", nextRest)
        Text("Dias seguidos reais: $consecutive", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
    }

    RealWeekSummary(result)
}

@Composable
private fun RealWeekSummary(result: ScaleParseResult) {
    val worked = result.days.count { it.type.isWorkShift }
    val rest = result.days.size - worked
    val hours = worked * 6
    SocCard(borderColor = SocOutline.copy(alpha = 0.45f)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Resumo do período", style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
            RealBadge(result.selectedCollaborator.orEmpty())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            SummaryMetric("Trabalho", "${worked}d", Modifier.weight(1f))
            SummaryMetric("Folga", "${rest}d", Modifier.weight(1f))
            SummaryMetric("Horas", "${hours}h", Modifier.weight(1f))
        }
    }
}

@Composable
private fun EventLine(label: String, day: ShiftDay?) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SocOnSurfaceVariant)
        Text(day?.let { "${it.date.format(DateTimeFormatter.ofPattern("dd/MM"))} • ${it.label}" } ?: "Não encontrado", style = MaterialTheme.typography.bodyMedium, color = day?.let { shiftColor(it.type) } ?: SocOnSurfaceVariant)
    }
}

@Composable
private fun RealBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(SocTertiary.copy(alpha = 0.14f))
            .border(1.dp, SocTertiary.copy(alpha = 0.30f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text.ifBlank { "real" }, style = MaterialTheme.typography.labelSmall, color = SocTertiary, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DashboardHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {}) {
                Icon(Icons.Default.Menu, contentDescription = "Menu", tint = SocOnBackground)
            }
            SocLogo(modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(8.dp))
            Text("ESCALA SOC", style = MaterialTheme.typography.titleLarge, color = SocOnBackground)
        }
        SelectedCollaboratorBadge(collaborator = ScaleSession.selectedCollaborator)
    }
}

@Composable
private fun NextTurnDemoCard() {
    SocCard(borderColor = SocPrimary.copy(alpha = 0.35f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("PRÓXIMO TURNO", style = MaterialTheme.typography.labelMedium, color = SocOnSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    DemoBadge()
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Importe uma escala para ver seu próximo turno",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SocOnSurface
                )
                Text(
                    text = "O arquivo já pode ser selecionado e analisado, mas os dias ainda não são convertidos em escala real.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SocOnSurfaceVariant
                )
            }
        }
        ImportVisualButton()
    }
}

@Composable
private fun ImportVisualButton() {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SocPrimary.copy(alpha = 0.16f),
        border = androidx.compose.foundation.BorderStroke(1.dp, SocPrimary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Importar escala", style = MaterialTheme.typography.labelLarge, color = SocPrimary)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SocPrimary, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun DemoWeekSummary() {
    SocCard(borderColor = SocOutline.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Resumo da semana", style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
            DemoBadge()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            SummaryMetric("Trabalho", "5d", Modifier.weight(1f))
            SummaryMetric("Folga", "2d", Modifier.weight(1f))
            SummaryMetric("Horas", "40h", Modifier.weight(1f))
        }
        Text(
            text = "Valores demonstrativos enquanto a escala real não for processada.",
            style = MaterialTheme.typography.bodySmall,
            color = SocOnSurfaceVariant
        )
    }
}

@Composable
private fun SummaryMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SocSurfaceElevated)
            .border(1.dp, SocOutline.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = SocOnSurface)
        Text(label, style = MaterialTheme.typography.labelSmall, color = SocOnSurfaceVariant)
    }
}

@Composable
private fun SafetyCard() {
    SocCard(borderColor = SocTertiary.copy(alpha = 0.35f), containerColor = SocSurfaceElevated) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SocTertiary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Security, contentDescription = null, tint = SocTertiary)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Mantenha-se seguro", style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
                Text(
                    text = "Confira descanso, viradas de turno e regras 6x1 quando a escala for processada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SocOnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DemoBadge() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(SocPrimary.copy(alpha = 0.14f))
            .border(1.dp, SocPrimary.copy(alpha = 0.30f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text("demo", style = MaterialTheme.typography.labelSmall, color = SocPrimary, fontWeight = FontWeight.Bold)
    }
}
