package br.com.leorvergani.escalasoc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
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
                "Data atual fora do período da escala. Exibindo semana inicial.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFDE68A)
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(days) { day -> WeekDayPill(day = day) }
        }
    }
}

@Composable
private fun WeekDayPill(day: ShiftDay) {
    val color = shiftColor(day.type)
    Column(
        modifier = Modifier
            .width(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.34f), RoundedCornerShape(14.dp))
            .padding(vertical = 9.dp, horizontal = 4.dp),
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
        Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Text(day.type.code, style = MaterialTheme.typography.labelSmall, color = SocOnPrimary, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }
}

@Composable
private fun DemoBadgeSmall() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(SocPrimary.copy(alpha = 0.16f))
            .border(1.dp, SocPrimary.copy(alpha = 0.32f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text("demo", style = MaterialTheme.typography.labelSmall, color = SocPrimary, fontWeight = FontWeight.Bold)
    }
}

fun weekSummaryDaysFor(result: ScaleParseResult, today: LocalDate = LocalDate.now()): Pair<List<ShiftDay>, Boolean> {
    val days = result.days.sortedBy { it.date }
    if (days.isEmpty()) return emptyList<ShiftDay>() to false
    if (days.size <= 7) return days to (today.isBefore(days.first().date) || today.isAfter(days.last().date))

    val inPeriod = !today.isBefore(days.first().date) && !today.isAfter(days.last().date)
    val referenceIndex = if (inPeriod) {
        days.indexOfFirst { it.date == today }.takeIf { it >= 0 } ?: days.indexOfFirst { !it.date.isBefore(today) }.coerceAtLeast(0)
    } else {
        days.indexOfFirst { it.type.isWorkShift }.takeIf { it >= 0 } ?: 0
    }
    val desiredStart = if (inPeriod) referenceIndex - 1 else referenceIndex
    val maxStart = days.size - 7
    val startIndex = desiredStart.coerceIn(0, maxStart)
    return days.subList(startIndex, startIndex + 7) to !inPeriod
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
