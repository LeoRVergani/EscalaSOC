package br.com.leorvergani.escalasoc.ui.alerts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import br.com.leorvergani.escalasoc.domain.model.ShiftAlert
import br.com.leorvergani.escalasoc.domain.usecase.GenerateScaleAlertsUseCase
import br.com.leorvergani.escalasoc.ui.components.EmptyStateCard
import br.com.leorvergani.escalasoc.ui.components.PremiumHeader
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.components.alertColor
import br.com.leorvergani.escalasoc.ui.components.alertIcon
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.AlertCritical
import br.com.leorvergani.escalasoc.ui.theme.AlertInfo
import br.com.leorvergani.escalasoc.ui.theme.AlertWarning
import br.com.leorvergani.escalasoc.ui.theme.SocOnPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val AlertDateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
fun AlertsScreen() {
    val result = ScaleSession.lastParseResult
    val generatedAlerts = result?.let { GenerateScaleAlertsUseCase()(it) }.orEmpty()
    val hasSixByOneExceeded = generatedAlerts.any { it.title.contains("6x1", ignoreCase = true) && it.severity == ShiftAlert.Severity.CRITICO }
    val alerts = generatedAlerts.filterNot { alert ->
        hasSixByOneExceeded && alert.title.contains("6x1", ignoreCase = true) && alert.severity == ShiftAlert.Severity.INFO
    }
    var selectedFilter by rememberSaveable { mutableStateOf(AlertFilter.TODOS.name) }
    var showCriteria by rememberSaveable { mutableStateOf(false) }
    val filter = AlertFilter.valueOf(selectedFilter)
    val filteredAlerts = alerts.filter { alert -> filter.matches(alert) }

    ScreenContainer(contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 112.dp)) {
        PremiumHeader()

        if (result == null) {
            DemoAlertsEmptyState()
            return@ScreenContainer
        }

        AlertsHero(result = result, alerts = alerts)
        AlertSummaryRow(alerts = alerts)
        SeverityCriteriaCard(expanded = showCriteria, onToggle = { showCriteria = !showCriteria })
        AlertFilterRow(selected = filter, onSelect = { selectedFilter = it.name })

        if (filteredAlerts.isEmpty()) {
            EmptyStateCard(
                title = "Nenhum alerta neste filtro",
                message = "A escala real não possui alertas com esta severidade.",
                icon = Icons.Default.CheckCircle
            )
        } else {
            filteredAlerts.forEach { alert ->
                PremiumAlertCard(alert = alert, result = result)
            }
        }
    }
}

@Composable
private fun DemoAlertsEmptyState() {
    SocCard(borderColor = SocPrimary.copy(alpha = 0.35f), containerColor = SocSurface.copy(alpha = 0.88f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier.size(46.dp).clip(PremiumShapes.cardMedium).background(SocPrimary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Analytics, contentDescription = null, tint = SocPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Alertas da escala", color = SocOnSurface, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Demonstração", color = SocPrimary, style = MaterialTheme.typography.labelMedium)
            }
        }
        Text("Importe uma escala para gerar alertas reais.", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
        Text("Os alertas serão calculados a partir do arquivo processado e do técnico/analista selecionado.", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun AlertsHero(result: ScaleParseResult, alerts: List<ShiftAlert>) {
    Surface(
        shape = PremiumShapes.cardLarge,
        color = Color.Transparent,
        border = BorderStroke(1.dp, SocPrimary.copy(alpha = 0.34f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(Color(0xFF0B2A61), Color(0xFF111827), Color(0xFF25115A))))
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Alertas da escala", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                        Text("${alerts.size} itens gerados pela escala real", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
                    }
                    CountBadge(alerts.size)
                }
                Text("Técnico: ${result.selectedCollaborator.orEmpty()}", color = Color.White.copy(alpha = 0.82f), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Período: ${result.periodStart} a ${result.periodEnd}", color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun CountBadge(count: Int) {
    Box(
        modifier = Modifier.clip(PremiumShapes.chip).background(Color.White.copy(alpha = 0.12f)).border(1.dp, Color.White.copy(alpha = 0.22f), PremiumShapes.chip).padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text("$count", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun AlertSummaryRow(alerts: List<ShiftAlert>) {
    val items = listOf(
        SummarySpec("Críticos", alerts.count { it.severity == ShiftAlert.Severity.CRITICO }, AlertCritical),
        SummarySpec("Atenção", alerts.count { it.severity == ShiftAlert.Severity.ATENCAO }, AlertWarning),
        SummarySpec("Info", alerts.count { it.severity == ShiftAlert.Severity.INFO }, AlertInfo)
    )
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth >= 360.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                items.forEach { item ->
                    AlertSummaryCard(item = item, modifier = Modifier.weight(1f))
                }
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                items(items) { item ->
                    AlertSummaryCard(item = item, modifier = Modifier.width(112.dp))
                }
            }
        }
    }
}

@Composable
private fun AlertSummaryCard(item: SummarySpec, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(PremiumShapes.cardMedium).background(SocSurfaceElevated.copy(alpha = 0.90f)).border(1.dp, item.color.copy(alpha = 0.32f), PremiumShapes.cardMedium).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.size(30.dp).clip(CircleShape).background(item.color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Text(item.count.toString(), color = item.color, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
        }
        Text(item.label, color = SocOnSurface, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}


@Composable
private fun SeverityCriteriaCard(expanded: Boolean, onToggle: () -> Unit) {
    SocCard(borderColor = SocOutline.copy(alpha = 0.34f), containerColor = SocSurface.copy(alpha = 0.82f)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Como os alertas são classificados", color = SocOnSurface, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Critérios usados para priorizar a escala real.", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onToggle) {
                Text(if (expanded) "Ocultar" else "Ver critérios", color = SocPrimary, style = MaterialTheme.typography.labelMedium)
            }
        }
        if (expanded) {
            CriteriaLine("Crítico", AlertCritical, "Descanso < 11h, 6x1 excedida ou inconsistência grave.")
            CriteriaLine("Atenção", AlertWarning, "Alteração de escala, observação relevante, BH/HE para revisar ou arquivo antigo.")
            CriteriaLine("Info", AlertInfo, "Escala carregada, fonte da escala, regra dentro do limite ou técnico selecionado.")
        }
    }
}

@Composable
private fun CriteriaLine(label: String, color: Color, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color).padding(top = 2.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Text(text, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun AlertFilterRow(selected: AlertFilter, onSelect: (AlertFilter) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(AlertFilter.entries) { filter ->
            val active = filter == selected
            val color = filter.color
            Row(
                modifier = Modifier
                    .clip(PremiumShapes.chip)
                    .background(color.copy(alpha = if (active) 0.20f else 0.08f))
                    .border(1.dp, color.copy(alpha = if (active) 0.48f else 0.22f), PremiumShapes.chip)
                    .clickable { onSelect(filter) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (filter == AlertFilter.TODOS) Icon(Icons.Default.FilterAlt, contentDescription = null, tint = color, modifier = Modifier.size(15.dp))
                Text(filter.label, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun PremiumAlertCard(alert: ShiftAlert, result: ScaleParseResult) {
    val color = alertColor(alert.severity)
    SocCard(borderColor = color.copy(alpha = 0.42f), containerColor = SocSurface.copy(alpha = 0.88f)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(color.copy(alpha = 0.16f)).border(1.dp, color.copy(alpha = 0.30f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(alertIcon(alert.severity), contentDescription = null, tint = color, modifier = Modifier.size(21.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Text(alert.title, color = SocOnSurface, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Spacer(Modifier.size(8.dp))
                    SeverityBadge(alert.severity)
                }
                Text(formatAlertMessage(alert), color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                AlertContextLine(alert = alert, result = result)
                alert.date?.let { date ->
                    Text(date.format(AlertDateFormatter), color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}


@Composable
private fun AlertContextLine(alert: ShiftAlert, result: ScaleParseResult) {
    val text = if (alert.title.contains("Fonte", ignoreCase = true)) {
        "${result.periodStart} a ${result.periodEnd} • Técnico: ${result.selectedCollaborator.orEmpty()}"
    } else {
        "Fonte: ${result.fileName}"
    }
    Text(
        text,
        color = SocOnSurfaceVariant.copy(alpha = 0.72f),
        style = MaterialTheme.typography.labelSmall,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun SeverityBadge(severity: ShiftAlert.Severity) {
    val color = alertColor(severity)
    Box(modifier = Modifier.clip(PremiumShapes.chip).background(color.copy(alpha = 0.15f)).border(1.dp, color.copy(alpha = 0.34f), PremiumShapes.chip).padding(horizontal = 8.dp, vertical = 4.dp)) {
        Text(severity.label, color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}

private fun formatAlertMessage(alert: ShiftAlert): String {
    if (alert.title.contains("Descanso", ignoreCase = true)) {
        val parts = alert.message.split(":", limit = 2)
        if (parts.size == 2) {
            val rest = Regex("(\\d+)h").find(parts[1])?.groupValues?.getOrNull(1)
            return if (rest != null) {
                "${parts[0]}\nDescanso calculado: ${rest}h. Mínimo recomendado: 11h."
            } else alert.message
        }
    }
    if (alert.title.contains("6x1", ignoreCase = true)) {
        val isoDate = Regex("desde (\\d{4}-\\d{2}-\\d{2})").find(alert.message)?.groupValues?.getOrNull(1)
        return isoDate?.let { rawDate ->
            runCatching {
                alert.message.replace(rawDate, LocalDate.parse(rawDate).format(DateTimeFormatter.ofPattern("dd/MM")))
            }.getOrDefault(alert.message)
        } ?: alert.message
    }
    if (alert.title.contains("Fonte", ignoreCase = true)) {
        return alert.message.split(" • ").firstOrNull().orEmpty().ifBlank { alert.message }
    }
    return alert.message
}

private data class SummarySpec(val label: String, val count: Int, val color: Color)

private enum class AlertFilter(val label: String, val color: Color) {
    TODOS("Todos", SocPrimary),
    CRITICO("Crítico", AlertCritical),
    ATENCAO("Atenção", AlertWarning),
    INFO("Info", AlertInfo);

    fun matches(alert: ShiftAlert): Boolean = when (this) {
        TODOS -> true
        CRITICO -> alert.severity == ShiftAlert.Severity.CRITICO
        ATENCAO -> alert.severity == ShiftAlert.Severity.ATENCAO
        INFO -> alert.severity == ShiftAlert.Severity.INFO
    }
}
