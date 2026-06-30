package br.com.leorvergani.escalasoc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.SocOnPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun WeekSummaryCard(
    days: List<ShiftDay>,
    demo: Boolean,
    outOfPeriod: Boolean,
    modifier: Modifier = Modifier
) {
    val start = days.firstOrNull()?.date
    val end = days.lastOrNull()?.date
    val formatter = DateTimeFormatter.ofPattern("dd/MM")
    SocCard(modifier = modifier, borderColor = SocPrimary.copy(alpha = 0.30f), containerColor = SocSurface.copy(alpha = 0.84f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Resumo da semana", style = MaterialTheme.typography.titleMedium, color = SocOnSurface, fontWeight = FontWeight.Bold)
                Text(
                    text = if (start != null && end != null) "${start.format(formatter)} - ${end.format(formatter)}" else "Semana",
                    style = MaterialTheme.typography.bodySmall,
                    color = SocOnSurfaceVariant
                )
            }
            if (demo) DemoBadgeSmall()
        }
        if (outOfPeriod) {
            Text(
                "Data atual fora do período. Exibindo semana inicial.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFDE68A)
            )
        }
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val availableWidth = maxWidth
            if (availableWidth >= 390.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    days.forEach { day ->
                        WeekDayPill(day = day, modifier = Modifier.weight(1f), compact = availableWidth < 430.dp)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(days) { day -> WeekDayPill(day = day, modifier = Modifier.width(56.dp), compact = false) }
                    }
                    Text("Arraste para ver os 7 dias", style = MaterialTheme.typography.labelSmall, color = SocOnSurfaceVariant.copy(alpha = 0.72f))
                }
            }
        }
    }
}

@Composable
private fun WeekDayPill(
    day: ShiftDay,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val color = shiftColor(day.type)
    val badgeSize = if (compact) 22.dp else 24.dp
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.34f), RoundedCornerShape(14.dp))
            .padding(vertical = if (compact) 8.dp else 9.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("pt-BR")).take(3).replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.labelSmall,
            color = SocOnSurfaceVariant,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
        Text(day.date.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium, color = SocOnSurface, fontWeight = FontWeight.Bold)
        Box(modifier = Modifier.size(badgeSize).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Text(day.type.code, style = MaterialTheme.typography.labelSmall, color = SocOnPrimary, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }
}

@Composable
private fun DemoBadgeSmall() {
    Box(
        modifier = Modifier
            .clip(PremiumShapes.chip)
            .background(SocPrimary.copy(alpha = 0.16f))
            .border(1.dp, SocPrimary.copy(alpha = 0.32f), PremiumShapes.chip)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text("demo", style = MaterialTheme.typography.labelSmall, color = SocPrimary, fontWeight = FontWeight.Bold)
    }
}

fun weekSummaryDaysFor(result: ScaleParseResult, today: LocalDate = LocalDate.now()): Pair<List<ShiftDay>, Boolean> {
    val days = result.days.sortedBy { it.date }
    if (days.isEmpty()) return emptyList<ShiftDay>() to false

    val inPeriod = !today.isBefore(days.first().date) && !today.isAfter(days.last().date)
    val referenceDate = if (inPeriod) today else days.first().date
    val startDate = if (inPeriod) referenceDate.minusDays(1) else days.first().date
    val byDate = days.associateBy { it.date }
    val summaryDays = List(7) { index ->
        val date = startDate.plusDays(index.toLong())
        byDate[date] ?: ShiftDay(
            date = date,
            type = ShiftType.INDEFINIDO,
            status = "Sem escala",
            label = "Sem escala"
        )
    }
    return summaryDays to !inPeriod
}

fun demoWeekSummaryDays(today: LocalDate = LocalDate.now()): List<ShiftDay> {
    val start = today.minusDays(1)
    val pattern = listOf(ShiftType.MANHA, ShiftType.FOLGA, ShiftType.NOITE, ShiftType.MANHA, ShiftType.TARDE, ShiftType.MADRUGADA, ShiftType.BH)
    return pattern.mapIndexed { index, type ->
        val date = start.plusDays(index.toLong())
        val times = when (type) {
            ShiftType.MANHA -> "07:00" to "13:00"
            ShiftType.TARDE -> "13:00" to "19:00"
            ShiftType.NOITE -> "19:00" to "01:00"
            ShiftType.MADRUGADA -> "01:00" to "07:00"
            else -> null to null
        }
        ShiftDay(date = date, type = type, status = type.label, label = type.label, startTime = times.first, endTime = times.second, crossesMidnight = type == ShiftType.NOITE)
    }
}
