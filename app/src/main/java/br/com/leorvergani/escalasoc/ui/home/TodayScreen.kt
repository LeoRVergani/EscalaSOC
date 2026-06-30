package br.com.leorvergani.escalasoc.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.notifications.NotificationPreferences
import br.com.leorvergani.escalasoc.data.notifications.offsetLabel
import br.com.leorvergani.escalasoc.data.notifications.scheduleFor
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.data.weather.WeatherForecastResult
import br.com.leorvergani.escalasoc.data.weather.WeatherRepository
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import br.com.leorvergani.escalasoc.ui.components.PremiumHeader
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.components.WeekSummaryCard
import br.com.leorvergani.escalasoc.ui.components.demoWeekSummaryDays
import br.com.leorvergani.escalasoc.ui.components.weekSummaryDaysFor
import br.com.leorvergani.escalasoc.ui.components.SocShieldLogo
import br.com.leorvergani.escalasoc.ui.components.shiftColor
import br.com.leorvergani.escalasoc.ui.theme.SocOnBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnPrimary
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
fun TodayScreen() {
    val parseResult = ScaleSession.lastParseResult
    ScreenContainer(contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 108.dp)) {
        PremiumHeader()
        if (parseResult == null || parseResult.days.isEmpty()) {
            NextTurnHeroCard(day = null, result = null, outOfPeriod = false)
            WeekSummaryCard(days = demoWeekSummaryDays(), demo = true, outOfPeriod = false)
            DemoPeriodSummary()
        } else {
            RealDashboard(parseResult)
        }
        SafetyCard()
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
    NextTurnHeroCard(day = nextShift ?: todayShift, result = result, outOfPeriod = !inPeriod)
    WeekSummaryCard(days = weekDays, demo = false, outOfPeriod = weekOutOfPeriod)
    QuickEventsCard(todayShift = todayShift, nextShift = nextShift, nextRest = nextRest, consecutive = consecutive)
    NextPauseCard(nextShift = nextShift, pauseReminder = pauseReminder)
    ObservationsCard(day = listOf(nextShift, todayShift).firstOrNull { !it?.notes.isNullOrBlank() })
    RealPeriodSummary(result)
}

@Composable
private fun NextTurnHeroCard(
    day: ShiftDay?,
    result: ScaleParseResult?,
    outOfPeriod: Boolean
) {
    val context = LocalContext.current
    val weatherRepository = remember(context) { WeatherRepository(context.applicationContext) }
    var weather by remember(day?.date) { mutableStateOf<WeatherForecastResult?>(null) }
    LaunchedEffect(day?.date, weatherRepository) {
        weather = day?.date?.let { date -> withContext(Dispatchers.IO) { weatherRepository.forecastFor(date) } }
    }
    val accent = day?.let { shiftColor(it.type) } ?: SocPrimary
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, SocPrimary.copy(alpha = 0.38f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF0B2A61), Color(0xFF111A3E), Color(0xFF33136B))
                    )
                )
                .padding(18.dp)
        ) {
            NocHeroTexture()
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("PRÓXIMO TURNO", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.76f), fontWeight = FontWeight.Black)
                    if (result == null) DemoBadge() else ShiftBadge(day?.type ?: ShiftType.INDEFINIDO, accent)
                }

                if (day == null || result == null) {
                    Text("Importe uma escala para ver seu próximo turno", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("A análise local da planilha mantém os dados salvos no dispositivo.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.70f))
                    ImportVisualButton()
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SocShieldLogo(modifier = Modifier.size(54.dp), accent = accent)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(day.label, style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(day.date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy, EEEE", Locale.forLanguageTag("pt-BR"))), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(day.timeLabel, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Técnico: ${result.selectedCollaborator.orEmpty()}", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        HeroWeatherChip(weather = weather)
                    }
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
    val text = when (weather) {
        null -> "Carregando previsão"
        is WeatherForecastResult.Available -> {
            val forecast = weather.forecast
            val min = forecast.minTemperatureC?.let { "${it}°" } ?: "--"
            val max = forecast.maxTemperatureC?.let { "${it}°" } ?: "--"
            val rain = forecast.precipitationProbability?.takeIf { it > 0 }?.let { " ${it}%" }.orEmpty()
            "${forecast.weatherLabel()}$rain • $min/$max"
        }
        WeatherForecastResult.Unavailable -> "Previsão offline"
    }
    val icon = (weather as? WeatherForecastResult.Available)?.forecast?.icon ?: "--"
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.13f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(icon, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
        Text(text, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.88f), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun br.com.leorvergani.escalasoc.data.weather.WeatherForecast.weatherLabel(): String = when (weatherCode) {
    0 -> "Sol"
    1, 2, 3 -> "Parcial"
    in 45..48 -> "Névoa"
    in 51..67, in 80..82 -> "Chuva"
    in 71..77, in 85..86 -> "Frio"
    in 95..99 -> "Temporal"
    else -> if ((precipitationProbability ?: 0) >= 50) "Chuva" else "Tempo"
}

@Composable
private fun HeroWeatherLine(weather: WeatherForecastResult?) {
    val text = when (weather) {
        null -> "Carregando previsão..."
        is WeatherForecastResult.Available -> {
            val forecast = weather.forecast
            val min = forecast.minTemperatureC?.let { "${it}°" } ?: "--"
            val max = forecast.maxTemperatureC?.let { "${it}°" } ?: "--"
            val rain = forecast.precipitationProbability?.let { " • chuva ${it}%" }.orEmpty()
            "$min / $max$rain"
        }
        WeatherForecastResult.Unavailable -> "Previsão indisponível offline"
    }
    val icon = (weather as? WeatherForecastResult.Available)?.forecast?.icon ?: "--"
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.size(30.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Text(icon, style = MaterialTheme.typography.labelLarge, color = Color.White)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text("Curitiba, PR", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.62f))
            Text(text, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.82f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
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
private fun NocHeroTexture() {
    Canvas(modifier = Modifier.fillMaxWidth().height(172.dp)) {
        val grid = Color.White.copy(alpha = 0.08f)
        for (x in 0..size.width.toInt() step 42) {
            drawLine(grid, Offset(x.toFloat(), size.height * 0.12f), Offset(x.toFloat() + 72f, size.height), 0.8f)
        }
        for (i in 0..7) {
            val x = size.width * (0.12f + i * 0.11f)
            val y = size.height * (0.30f + (i % 3) * 0.16f)
            drawCircle(Color(0xFF60A5FA).copy(alpha = 0.22f), radius = 4f, center = Offset(x, y))
            drawCircle(Color.White.copy(alpha = 0.10f), radius = 16f, center = Offset(x, y), style = Stroke(width = 1f))
        }
    }
}


@Composable
private fun QuickEventsCard(
    todayShift: ShiftDay?,
    nextShift: ShiftDay?,
    nextRest: ShiftDay?,
    consecutive: Int
) {
    SocCard(borderColor = SocOutline.copy(alpha = 0.38f), containerColor = SocSurface.copy(alpha = 0.84f)) {
        Text("Eventos da escala", style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
        EventLine("Próximo turno", nextShift)
        EventLine("Próxima folga", nextRest)
        Text("Dias seguidos reais: $consecutive", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
    }
}

@Composable
private fun EventLine(label: String, day: ShiftDay?) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SocOnSurfaceVariant, modifier = Modifier.weight(0.42f))
        Text(
            text = day?.let { "${it.date.format(DateTimeFormatter.ofPattern("dd/MM"))} • ${it.label}" } ?: "Não encontrado",
            style = MaterialTheme.typography.bodyMedium,
            color = day?.let { shiftColor(it.type) } ?: SocOnSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.58f)
        )
    }
}


@Composable
private fun NextPauseCard(nextShift: ShiftDay?, pauseReminder: br.com.leorvergani.escalasoc.data.notifications.PauseReminder) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SocSurface.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, SocTertiary.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Pausas do próximo turno", style = MaterialTheme.typography.titleMedium, color = SocOnSurface, fontWeight = FontWeight.Bold)
            val pause = nextShift?.let { pauseReminder.scheduleFor(it) }
            if (pause == null) {
                Text("Nenhuma pausa programada", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
            } else {
                Text(pause.reminder.label, style = MaterialTheme.typography.bodyMedium, color = SocOnSurface, fontWeight = FontWeight.SemiBold)
                Text(
                    "${pause.start.format(TimeFormatter)} - ${pause.end.format(TimeFormatter)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SocTertiary,
                    fontWeight = FontWeight.Bold
                )
                Text(pause.reminder.offsetLabel(), style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
            }
        }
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
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge, color = SocOnSurfaceVariant, fontWeight = FontWeight.Black)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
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
            .clip(RoundedCornerShape(14.dp))
            .background(SocSurfaceElevated.copy(alpha = 0.90f))
            .border(1.dp, color.copy(alpha = 0.24f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        }
        Text(value, style = MaterialTheme.typography.titleLarge, color = SocOnSurface, fontWeight = FontWeight.Black)
        Text(label, style = MaterialTheme.typography.labelSmall, color = SocOnSurfaceVariant)
        Box(modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(99.dp)).background(color))
    }
}

@Composable
private fun SafetyCard() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SocSurfaceElevated.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, SocTertiary.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(SocTertiary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Security, contentDescription = null, tint = SocTertiary)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Mantenha-se seguro", style = MaterialTheme.typography.titleMedium, color = SocOnSurface, fontWeight = FontWeight.Bold)
                Text("Fique atento aos alertas e siga as políticas de segurança.", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SocOnSurfaceVariant)
        }
    }
}

@Composable
private fun ImportVisualButton() {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Importar escala", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun ShiftBadge(type: ShiftType, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.18f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(type.label, style = MaterialTheme.typography.labelSmall, color = SocOnPrimary, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DemoBadge() {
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

private val TimeFormatter = java.time.format.DateTimeFormatter.ofPattern("HH:mm")

private fun ScaleParseResult.periodLabel(): String {
    val start = periodStart ?: return "Escala processada"
    val end = periodEnd ?: return "Escala processada"
    val formatter = DateTimeFormatter.ofPattern("dd MMM", Locale.forLanguageTag("pt-BR"))
    return "${start.format(formatter)} - ${end.format(formatter)} ${end.year}"
}
