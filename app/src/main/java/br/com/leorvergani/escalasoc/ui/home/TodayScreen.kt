package br.com.leorvergani.escalasoc.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.leorvergani.escalasoc.data.notifications.ScheduledPause
import br.com.leorvergani.escalasoc.data.notifications.NotificationPreferences
import br.com.leorvergani.escalasoc.data.notifications.scheduleFor
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.data.weather.WeatherForecastResult
import br.com.leorvergani.escalasoc.data.weather.WeatherRepository
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import br.com.leorvergani.escalasoc.data.session.ScaleSessionCoordinator
import br.com.leorvergani.escalasoc.data.session.validCollaborators
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.ui.components.CollaboratorAvatar
import br.com.leorvergani.escalasoc.ui.components.CollaboratorPickerDialog
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SocAppTitle
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.components.demoWeekSummaryDays
import br.com.leorvergani.escalasoc.ui.components.weekSummaryDaysFor
import br.com.leorvergani.escalasoc.ui.components.shiftColor
import br.com.leorvergani.escalasoc.ui.components.shiftMarkerTextColor
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.SocOnBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated
import br.com.leorvergani.escalasoc.ui.theme.SocTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(onImportClick: () -> Unit = {}) {
    val parseResult = ScaleSession.lastParseResult
    ScreenContainer(contentPadding = PaddingValues(start = 14.dp, top = 10.dp, end = 14.dp, bottom = 108.dp)) {
        TodayCompactHeader()
        if (parseResult == null || parseResult.days.isEmpty()) {
            val demoDays = demoWeekSummaryDays()
            val demoShift = demoDays.firstOrNull { it.type.isWorkShift }
            val demoRest = demoDays.firstOrNull { !it.type.isWorkShift }
            NextTurnHeroCard(day = null, result = null, outOfPeriod = false, onImportClick = onImportClick)
            TodayWeekSummaryCard(days = demoDays, demo = true, outOfPeriod = false, selectedDate = demoShift?.date)
            QuickEventsCard(nextShift = demoShift, nextRest = demoRest, consecutive = 0)
            DemoPeriodSummary()
        } else {
            RealDashboard(parseResult)
        }
    }
}

@Composable
private fun TodayCompactHeader() {
    val context = LocalContext.current
    val coordinator = remember(context) { ScaleSessionCoordinator(context) }
    val result = ScaleSession.lastParseResult
    val collaborators = result?.validCollaborators().orEmpty()
    var showPicker by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SocAppTitle(compact = true)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Notifications,
                    contentDescription = "Notificações",
                    tint = SocOnBackground,
                    modifier = Modifier.size(17.dp)
                )
            }
            TodayCollaboratorChip(
                collaborator = ScaleSession.selectedCollaborator,
                onClick = if (collaborators.isNotEmpty()) ({ showPicker = true }) else null
            )
        }
    }

    if (showPicker) {
        CollaboratorPickerDialog(
            collaborators = collaborators,
            selectedCollaborator = ScaleSession.selectedCollaborator,
            onSelect = { collaborator ->
                coordinator.selectCollaborator(collaborator)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
private fun TodayCollaboratorChip(
    collaborator: String?,
    onClick: (() -> Unit)?
) {
    val name = collaborator.orEmpty().ifBlank { "Perfil" }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        CollaboratorAvatar(initials = name.initials(), modifier = Modifier.size(28.dp))
        Text(
            text = name,
            color = SocOnBackground,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = SocOnSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun TodayCard(
    modifier: Modifier = Modifier,
    borderColor: Color = SocPrimary.copy(alpha = 0.42f),
    gradient: List<Color> = listOf(Color(0xFF0B1B2C), Color(0xFF0D1A2D)),
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = TodayCardShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradient))
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
private fun RealDashboard(result: ScaleParseResult) {
    val context = LocalContext.current
    val notificationPreferences = remember(context) { NotificationPreferences(context.applicationContext) }
    val pauseReminder = notificationPreferences.load().pauseReminder
    val today = LocalDate.now()
    val inPeriod = result.periodStart != null && result.periodEnd != null && !today.isBefore(result.periodStart) && !today.isAfter(result.periodEnd)
    val referenceDate = if (inPeriod) today else result.periodStart ?: today
    val todayShift = result.days.firstOrNull { it.date == referenceDate }
    val nextShift = result.days.firstOrNull { !it.date.isBefore(referenceDate) && it.type.isWorkShift }
        ?: result.days.firstOrNull { it.type.isWorkShift }
    val nextRest = result.days.firstOrNull { !it.date.isBefore(referenceDate) && !it.type.isWorkShift }
    val consecutive = result.days.filter { !it.date.isAfter(referenceDate) }.takeLastWhile { it.type.isWorkShift }.size

    val (weekDays, weekOutOfPeriod) = weekSummaryDaysFor(result, today)
    val pause = nextShift?.let { pauseReminder.scheduleFor(it) }
    NextTurnHeroCard(day = nextShift ?: todayShift, result = result, outOfPeriod = !inPeriod)
    TodayWeekSummaryCard(days = weekDays, demo = false, outOfPeriod = weekOutOfPeriod, selectedDate = referenceDate)
    QuickEventsCard(nextShift = nextShift, nextRest = nextRest, consecutive = consecutive)
    PauseCard(pause = pause)
    ObservationsCard(day = listOf(nextShift, todayShift).firstOrNull { !it?.notes.isNullOrBlank() })
    RealPeriodSummary(result)
}

@Composable
private fun NextTurnHeroCard(
    day: ShiftDay?,
    result: ScaleParseResult?,
    outOfPeriod: Boolean,
    onImportClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val weatherRepository = remember(context) { WeatherRepository(context.applicationContext) }
    var weather by remember(day?.date) { mutableStateOf<WeatherForecastResult?>(null) }
    LaunchedEffect(day?.date, weatherRepository) {
        weather = day?.date?.let { date -> withContext(Dispatchers.IO) { weatherRepository.forecastFor(date) } }
    }
    val accent = day?.let { shiftColor(it.type) } ?: SocPrimary
    TodayCard(
        borderColor = Color(0xFF4B6FA8).copy(alpha = 0.72f),
        gradient = listOf(Color(0xFF102A4E), Color(0xFF121D39), Color(0xFF3A0D56)),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            NocHeroTexture()
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                if (day == null || result == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("PRÓXIMO TURNO", style = MaterialTheme.typography.labelSmall, color = Color(0xFF93C5FD), fontWeight = FontWeight.Black)
                        Text("Importe uma escala", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Black)
                        Text("A análise local mantém os dados salvos no dispositivo.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.76f))
                        ImportVisualButton(onClick = onImportClick)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("PRÓXIMO TURNO", style = MaterialTheme.typography.labelSmall, color = Color(0xFF93C5FD), fontWeight = FontWeight.Black)
                            Text(day.label, style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(day.timeLabel, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Black)
                            Text(day.date.format(DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", Locale.forLanguageTag("pt-BR"))), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.76f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Analista: ${result.selectedCollaborator.orEmpty()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.80f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HeroWeatherChip(weather = weather)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.08f))
                    )
                    HeroTeamLine(day = day)
                    if (outOfPeriod) {
                        Text(
                            "Data atual fora do período da escala. Exibindo próximo turno do período.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFDE68A)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroWeatherChip(weather: WeatherForecastResult?) {
    val icon = (weather as? WeatherForecastResult.Available)?.forecast?.icon ?: "☀️"
    val temp = (weather as? WeatherForecastResult.Available)
        ?.forecast
        ?.maxTemperatureC
        ?.let { "${it}°" }
        ?: "--°"
    Column(
        modifier = Modifier.width(58.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(icon, fontSize = 32.sp, color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text("Clima", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.82f), textAlign = TextAlign.Center)
        Text(temp, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
private fun HeroTeamLine(day: ShiftDay) {
    val text = if (day.teamMembers.isNotEmpty()) {
        "Com: ${day.teamMembers.joinToString(", ")}"
    } else {
        "Equipe não localizada na escala"
    }
    Text(text, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.72f), maxLines = 2, overflow = TextOverflow.Ellipsis)
}


@Composable
private fun TodayWeekSummaryCard(
    days: List<ShiftDay>,
    demo: Boolean,
    outOfPeriod: Boolean,
    selectedDate: LocalDate?
) {
    val start = days.firstOrNull()?.date
    val end = days.lastOrNull()?.date
    val formatter = DateTimeFormatter.ofPattern("dd/MM")

    TodayCard(
        borderColor = SocPrimary.copy(alpha = 0.44f),
        gradient = listOf(Color(0xFF0C1B2F), Color(0xFF0B1729)),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SocPrimary.copy(alpha = 0.16f))
                    .border(1.dp, SocPrimary.copy(alpha = 0.28f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = SocPrimary, modifier = Modifier.size(15.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text("Resumo da semana", style = MaterialTheme.typography.titleMedium, color = SocOnSurface, fontWeight = FontWeight.Black)
                Text(
                    text = if (start != null && end != null) "${start.format(formatter)} - ${end.format(formatter)}" else "Semana",
                    style = MaterialTheme.typography.labelSmall,
                    color = SocOnSurfaceVariant
                )
            }
            if (demo) DemoBadge()
        }
        if (outOfPeriod) {
            Text(
                "Data atual fora do período. Exibindo semana inicial.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFDE68A)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            days.take(7).forEach { day ->
                WeekSummaryDay(
                    day = day,
                    selected = selectedDate == day.date,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WeekSummaryDay(
    day: ShiftDay,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val color = shiftColor(day.type)
    Column(
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) SocPrimary.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) SocPrimary.copy(alpha = 0.44f) else Color.Transparent,
                shape = RoundedCornerShape(9.dp)
            )
            .padding(vertical = 7.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            day.date.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.forLanguageTag("pt-BR")).take(3).replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.labelSmall,
            color = SocOnSurfaceVariant,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
        Text(day.date.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium, color = SocOnSurface, fontWeight = FontWeight.Bold)
        Box(modifier = Modifier.size(25.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Text(day.type.code, style = MaterialTheme.typography.labelSmall, color = shiftMarkerTextColor(day.type), fontWeight = FontWeight.Black, maxLines = 1)
        }
    }
}

@Composable
private fun NocHeroTexture() {
    Canvas(modifier = Modifier.fillMaxWidth().height(172.dp)) {
        val grid = Color.White.copy(alpha = 0.06f)
        for (x in 0..size.width.toInt() step 42) {
            drawLine(grid, Offset(x.toFloat(), size.height * 0.12f), Offset(x.toFloat() + 72f, size.height), 0.8f)
        }
        for (i in 0..7) {
            val x = size.width * (0.12f + i * 0.11f)
            val y = size.height * (0.30f + (i % 3) * 0.16f)
            drawCircle(Color(0xFF60A5FA).copy(alpha = 0.14f), radius = 4f, center = Offset(x, y))
            drawCircle(Color.White.copy(alpha = 0.07f), radius = 16f, center = Offset(x, y), style = Stroke(width = 1f))
        }
    }
}


@Composable
private fun QuickEventsCard(
    nextShift: ShiftDay?,
    nextRest: ShiftDay?,
    consecutive: Int
) {
    TodayCard(
        borderColor = SocPrimary.copy(alpha = 0.40f),
        gradient = listOf(Color(0xFF0B1A2E), Color(0xFF0B1729)),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Icon(Icons.Default.Checklist, contentDescription = null, tint = SocOnSurfaceVariant, modifier = Modifier.size(22.dp))
            Text("Eventos da escala", style = MaterialTheme.typography.titleMedium, color = SocOnSurface, fontWeight = FontWeight.Black)
        }
        EventBullet(icon = Icons.Default.Schedule, text = nextShift.eventLabel(), color = SocTertiary)
        EventBullet(icon = Icons.Default.Schedule, text = nextRest.eventLabel(), color = SocTertiary)
        EventBullet(icon = Icons.Default.Bolt, text = "Dias seguidos: $consecutive", color = SocTertiary)
    }
}

@Composable
private fun EventBullet(icon: ImageVector, text: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = color, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PauseCard(pause: ScheduledPause?) {
    pause ?: return
    TodayCard(
        borderColor = SocTertiary.copy(alpha = 0.44f),
        gradient = listOf(Color(0xFF0B1A2E), Color(0xFF082521), Color(0xFF0B1B2C)),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(SocTertiary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Schedule, contentDescription = null, tint = SocTertiary, modifier = Modifier.size(17.dp))
            }
            Text("Pausas do próximo turno", style = MaterialTheme.typography.titleMedium, color = SocOnSurface, fontWeight = FontWeight.Black)
        }
        Text(
            "${pause.start.format(TimeFormatter)} - ${pause.end.format(TimeFormatter)}",
            style = MaterialTheme.typography.headlineSmall,
            color = Color(0xFF30F188),
            fontWeight = FontWeight.Black
        )
        Text(pause.compactOffsetLabel(), style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
    }
}

@Composable
private fun ObservationsCard(day: ShiftDay?) {
    val note = day?.notes?.takeIf { it.isNotBlank() } ?: return
    SocCard(borderColor = SocOutline.copy(alpha = 0.30f), containerColor = SocSurface.copy(alpha = 0.82f)) {
        Text("Observações da escala", style = MaterialTheme.typography.titleMedium, color = SocOnSurface, fontWeight = FontWeight.Bold)
        Text("${day.date.format(DateTimeFormatter.ofPattern("dd/MM"))} • Equipe: $note", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
    }
}

@Composable
private fun RealPeriodSummary(result: ScaleParseResult) {
    val worked = result.days.count { it.type.isWorkShift }
    val rest = result.days.size - worked
    val hours = worked * 6
    PeriodSummary(title = "RESUMO DO PERÍODO", subtitle = result.periodLabel(), demo = false, worked = worked, rest = rest, hours = hours)
}

@Composable
private fun DemoPeriodSummary() {
    PeriodSummary(title = "RESUMO DA SEMANA", subtitle = "Demonstração", demo = true, worked = 5, rest = 2, hours = 40)
}

@Composable
private fun PeriodSummary(title: String, subtitle: String, demo: Boolean, worked: Int, rest: Int, hours: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = SocOnSurfaceVariant, fontWeight = FontWeight.Black)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SocOnSurfaceVariant)
            }
            if (demo) DemoBadge()
        }
        SummaryMetricsRow(worked = worked, rest = rest, hours = hours)
    }
}

@Composable
private fun SummaryMetricsRow(worked: Int, rest: Int, hours: Int) {
    val metrics = listOf(
        SummaryMetricSpec("Trabalho", "${worked}d", Icons.Default.Work, SocPrimary),
        SummaryMetricSpec("Folga", "${rest}d", Icons.Default.BeachAccess, SocTertiary),
        SummaryMetricSpec("Horas", "${hours}h", Icons.Default.Schedule, Color(0xFFF59E0B))
    )
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth < 330.dp) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(metrics) { item ->
                    SummaryMetric(item.label, item.value, item.icon, item.color, Modifier.width(112.dp))
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                metrics.forEach { item ->
                    SummaryMetric(item.label, item.value, item.icon, item.color, Modifier.weight(1f))
                }
            }
        }
    }
}

private data class SummaryMetricSpec(val label: String, val value: String, val icon: ImageVector, val color: Color)

@Composable
private fun SummaryMetric(label: String, value: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .height(118.dp)
            .clip(TodayCardShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        color.copy(alpha = 0.12f),
                        SocSurfaceElevated.copy(alpha = 0.92f)
                    )
                )
            )
            .border(1.dp, color.copy(alpha = 0.42f), TodayCardShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        }
        Text(value, style = MaterialTheme.typography.headlineSmall, color = SocOnSurface, fontWeight = FontWeight.Black)
        Text(label, style = MaterialTheme.typography.labelSmall, color = SocOnSurfaceVariant)
    }
}

@Composable
private fun ImportVisualButton(onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Importar escala", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun DemoBadge() {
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

private val TimeFormatter = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
private val TodayCardShape = RoundedCornerShape(12.dp)

private fun ScaleParseResult.periodLabel(): String {
    val start = periodStart ?: return "Escala processada"
    val end = periodEnd ?: return "Escala processada"
    val formatter = DateTimeFormatter.ofPattern("dd MMM", Locale.forLanguageTag("pt-BR"))
    return "${start.format(formatter)} - ${end.format(formatter)} ${end.year}"
}

private fun String?.initials(): String {
    val clean = this?.trim().orEmpty()
    return if (clean.isBlank()) "LV" else clean.take(2).uppercase(Locale.forLanguageTag("pt-BR"))
}

private fun ShiftDay?.eventLabel(): String {
    return this?.let { "${it.date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))} · ${it.label}" } ?: "Não encontrado"
}

private fun ScheduledPause.compactOffsetLabel(): String {
    val minutesTotal = reminder.offsetMinutesAfterShiftStart
    val hours = minutesTotal / 60
    val minutes = minutesTotal % 60
    val prefix = when {
        hours > 0 && minutes > 0 -> "${hours}h${minutes.toString().padStart(2, '0')}"
        hours > 0 -> "${hours}h"
        else -> "${minutes} min"
    }
    return "$prefix após o início"
}
