package br.com.leorvergani.escalasoc.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.data.weather.WeatherRepository
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import br.com.leorvergani.escalasoc.ui.components.CalendarMonthView
import br.com.leorvergani.escalasoc.ui.components.PremiumHeader
import br.com.leorvergani.escalasoc.ui.components.ScheduleDetailCard
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.components.WeatherMiniCard
import br.com.leorvergani.escalasoc.ui.components.shiftColor
import br.com.leorvergani.escalasoc.ui.components.shiftMarkerTextColor
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.SocOnBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val weekHeaders = listOf("DOM", "SEG", "TER", "QUA", "QUI", "SEX", "SÁB")

@Composable
fun CalendarScreen() {
    val parseResult = ScaleSession.lastParseResult

    ScreenContainer(contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 112.dp)) {
        PremiumHeader()
        if (parseResult == null || parseResult.days.isEmpty()) {
            DemoCalendarContent()
        } else {
            RealCalendarContent(parseResult)
        }
    }
}

@Composable
private fun RealCalendarContent(result: ScaleParseResult) {
    var selectedDay by remember(result) { mutableStateOf(result.bestInitialSelectedDay()) }
    var showLegend by remember { mutableStateOf(false) }

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = result.periodTitle(),
            style = MaterialTheme.typography.headlineSmall,
            color = SocOnBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        RealBadge(result.selectedCollaborator.orEmpty())
    }

    Spacer(Modifier.height(12.dp))
    PeriodCalendarView(days = result.days, selectedDay = selectedDay, onDayClick = { selectedDay = it })
    Spacer(Modifier.height(8.dp))
    LegendChip(onClick = { showLegend = true })
    Spacer(Modifier.height(10.dp))
    selectedDay?.let { RealDayDetailCard(it) }
    if (showLegend) {
        LegendDialog(onDismiss = { showLegend = false })
    }
}

@Composable
private fun DemoCalendarContent() {
    val yearMonth = YearMonth.of(2026, 7)
    val days = remember { fakeJulyDays() }
    var selectedDay by remember { mutableStateOf(days.first { it.date.dayOfMonth == 14 }) }

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "Julho de 2026",
            style = MaterialTheme.typography.headlineSmall,
            color = SocOnBackground,
            modifier = Modifier.weight(1f)
        )
        DemoBadge()
    }

    Spacer(Modifier.height(12.dp))
    SocCard(borderColor = SocPrimary.copy(alpha = 0.35f)) {
        Text("Demonstração", style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
        Text(
            text = "Importe e analise uma escala para preencher este calendário com dados reais. Os dias abaixo são apenas um mock visual.",
            style = MaterialTheme.typography.bodySmall,
            color = SocOnSurfaceVariant
        )
    }

    Spacer(Modifier.height(16.dp))
    CalendarMonthView(yearMonth = yearMonth, days = days, selectedDay = selectedDay, onDayClick = { day -> if (day != null) selectedDay = day })
    Spacer(Modifier.height(12.dp))
    ScheduleDetailCard(day = selectedDay)
}

@Composable
private fun PeriodCalendarView(
    days: List<ShiftDay>,
    selectedDay: ShiftDay?,
    onDayClick: (ShiftDay) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            weekHeaders.forEach { header ->
                Text(header, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SocOnSurfaceVariant)
            }
        }
        val startOffset = days.firstOrNull()?.date?.dayOfWeek?.value?.rem(7) ?: 0
        val cells = List(startOffset) { null } + days
        cells.chunked(7).forEach { week ->
            HorizontalDivider(color = SocOutline.copy(alpha = 0.22f), thickness = 0.5.dp)
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    if (day == null) {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        PeriodDayCell(day = day, selected = selectedDay?.date == day.date, modifier = Modifier.weight(1f), onClick = { onDayClick(day) })
                    }
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f).aspectRatio(1f)) }
            }
        }
        HorizontalDivider(color = SocOutline.copy(alpha = 0.22f), thickness = 0.5.dp)
    }
}

@Composable
private fun PeriodDayCell(day: ShiftDay, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier = modifier.aspectRatio(1f).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        if (selected) {
            Box(modifier = Modifier.fillMaxSize(0.78f).clip(CircleShape).background(SocPrimary))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(
                text = day.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal),
                color = if (selected) SocOnPrimary else SocOnSurface
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (selected) SocOnPrimary else shiftColor(day.type)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = day.type.code,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) SocPrimary else shiftMarkerTextColor(day.type),
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun RealDayDetailCard(day: ShiftDay) {
    val color = shiftColor(day.type)
    val context = LocalContext.current
    val weatherRepository = remember(context) { WeatherRepository(context.applicationContext) }
    SocCard(borderColor = color.copy(alpha = 0.42f), containerColor = br.com.leorvergani.escalasoc.ui.theme.SocSurface.copy(alpha = 0.88f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(PremiumShapes.cardSmall).background(color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                    Text(
                        text = day.type.code,
                        style = MaterialTheme.typography.labelMedium,
                        color = shiftMarkerTextColor(day.type),
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(day.dayOfWeek.uppercase(Locale.forLanguageTag("pt-BR")), style = MaterialTheme.typography.labelMedium, color = SocOnSurfaceVariant)
                Text(
                    day.date.format(DateTimeFormatter.ofPattern("dd 'de' MMM yyyy", Locale.forLanguageTag("pt-BR"))),
                    style = MaterialTheme.typography.titleMedium,
                    color = SocOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        HorizontalDivider(color = SocOutline.copy(alpha = 0.28f))
        Text(day.label, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
        Text(day.timeLabel, style = MaterialTheme.typography.bodyMedium, color = SocOnSurfaceVariant)
        Text(
            text = if (day.teamMembers.isNotEmpty()) "Com: ${day.teamMembers.joinToString(", ")}" else "Equipe não localizada na escala",
            style = MaterialTheme.typography.bodySmall,
            color = SocOnSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        day.sourceStatus?.let { status ->
            Text(
                text = if (status.matches(Regex("[1-6]"))) "Sequência 6x1: $status" else "Status origem: $status",
                style = MaterialTheme.typography.bodySmall,
                color = SocOnSurfaceVariant
            )
        }
        day.notes?.takeIf { it.isNotBlank() }?.let { note ->
            val collaborator = ScaleSession.selectedCollaborator.orEmpty()
            val label = if (collaborator.isNotBlank() && note.contains(collaborator, ignoreCase = true)) {
                "Observação do técnico"
            } else {
                "Equipe"
            }
            Text("$label: $note", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
        }
        WeatherMiniCard(date = day.date, repository = weatherRepository)
    }
}

@Composable
private fun LegendChip(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = PremiumShapes.chip,
        color = SocPrimary.copy(alpha = 0.10f),
        border = androidx.compose.foundation.BorderStroke(1.dp, SocPrimary.copy(alpha = 0.28f))
    ) {
        Text(
            text = "Ver legenda",
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelMedium,
            color = SocPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun LegendDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar", color = SocPrimary) }
        },
        title = {
            Text("Legenda", style = MaterialTheme.typography.titleMedium, color = SocOnSurface, fontWeight = FontWeight.Bold)
        },
        text = {
            ShiftLegendGrid(items = legendItems())
        },
        containerColor = br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated,
        shape = PremiumShapes.cardLarge
    )
}

private fun legendItems() = listOf(
    ShiftLegendSpec(ShiftType.MADRUGADA, "Madrugada"),
    ShiftLegendSpec(ShiftType.MANHA, "Manhã"),
    ShiftLegendSpec(ShiftType.TARDE, "Tarde"),
    ShiftLegendSpec(ShiftType.NOITE, "Noite"),
    ShiftLegendSpec(ShiftType.FOLGA, "Folga"),
    ShiftLegendSpec(ShiftType.FERIAS, "Férias"),
    ShiftLegendSpec(ShiftType.BH, "BH"),
    ShiftLegendSpec(ShiftType.AFASTAMENTO, "Afast."),
    ShiftLegendSpec(ShiftType.INCONSISTENCIA, "Incons.")
)

@Composable
private fun ShiftLegendGrid(items: List<ShiftLegendSpec>) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 420.dp -> 4
            maxWidth >= 300.dp -> 3
            else -> 2
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.chunked(columns).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    rowItems.forEach { item -> ShiftLegendItem(item = item, modifier = Modifier.weight(1f)) }
                    repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ShiftLegendItem(item: ShiftLegendSpec, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(shiftColor(item.type)))
        Text(item.label, style = MaterialTheme.typography.labelSmall, color = SocOnSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private data class ShiftLegendSpec(val type: ShiftType, val label: String)



private fun ScaleParseResult.bestInitialSelectedDay(today: LocalDate = LocalDate.now()): ShiftDay? {
    val sorted = days.sortedBy { it.date }
    if (sorted.isEmpty()) return null
    val inPeriod = periodStart != null && periodEnd != null && !today.isBefore(periodStart) && !today.isAfter(periodEnd)
    if (inPeriod) sorted.firstOrNull { it.date == today }?.let { return it }
    return sorted.firstOrNull { !it.date.isBefore(today) && it.type.isWorkShift }
        ?: sorted.firstOrNull { it.type.isWorkShift }
        ?: sorted.first()
}

private fun ScaleParseResult.periodTitle(): String {
    val start = periodStart ?: return "Escala processada"
    val end = periodEnd ?: return "Escala processada"
    val formatter = DateTimeFormatter.ofPattern("dd MMM", Locale.forLanguageTag("pt-BR"))
    return "${start.format(formatter)} - ${end.format(formatter)} ${end.year}"
}

private fun fakeJulyDays(): List<ShiftDay> {
    val pattern = listOf(
        ShiftType.NOITE, ShiftType.MANHA, ShiftType.TARDE, ShiftType.FOLGA,
        ShiftType.NOITE, ShiftType.MANHA, ShiftType.TARDE, ShiftType.FOLGA,
        ShiftType.NOITE, ShiftType.MANHA, ShiftType.TARDE, ShiftType.FOLGA,
        ShiftType.MANHA, ShiftType.TARDE, ShiftType.FOLGA, ShiftType.NOITE,
        ShiftType.MANHA, ShiftType.TARDE, ShiftType.FOLGA, ShiftType.NOITE,
        ShiftType.MANHA, ShiftType.TARDE, ShiftType.FOLGA, ShiftType.NOITE,
        ShiftType.MANHA, ShiftType.TARDE, ShiftType.FOLGA, ShiftType.NOITE,
        ShiftType.MANHA, ShiftType.TARDE, ShiftType.FOLGA
    )
    return pattern.mapIndexed { index, type ->
        val date = LocalDate.of(2026, 7, index + 1)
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

@Composable
private fun DemoBadge() {
    Box(modifier = Modifier.clip(PremiumShapes.chip).background(SocPrimary.copy(alpha = 0.14f)).border(1.dp, SocPrimary.copy(alpha = 0.30f), PremiumShapes.chip).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text("Demonstração", style = MaterialTheme.typography.labelSmall, color = SocPrimary)
    }
}

@Composable
private fun RealBadge(text: String) {
    Box(modifier = Modifier.clip(PremiumShapes.chip).background(SocPrimary.copy(alpha = 0.14f)).border(1.dp, SocPrimary.copy(alpha = 0.30f), PremiumShapes.chip).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text(text.ifBlank { "Real" }, style = MaterialTheme.typography.labelSmall, color = SocPrimary)
    }
}
