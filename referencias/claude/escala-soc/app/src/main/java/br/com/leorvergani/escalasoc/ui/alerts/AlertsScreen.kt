package br.com.leorvergani.escalasoc.ui.alerts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.leorvergani.escalasoc.domain.model.AlertSeverity
import br.com.leorvergani.escalasoc.domain.model.ShiftAlert
import br.com.leorvergani.escalasoc.ui.components.*
import br.com.leorvergani.escalasoc.ui.theme.*

@Composable
fun AlertsScreen(
    viewModel: AlertsViewModel = hiltViewModel()
) {
    val state         by viewModel.state.collectAsState()
    val filtered      by viewModel.filteredAlerts.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // ── Cabeçalho ─────────────────────────────────────────
        AlertsHeader(
            total         = state.alerts.size,
            criticalCount = state.alerts.count { it.severity == AlertSeverity.CRITICO },
            warningCount  = state.alerts.count { it.severity == AlertSeverity.ATENCAO }
        )

        // ── Filtros de severidade ──────────────────────────────
        SeverityFilterRow(
            selected  = state.filter,
            onSelect  = viewModel::setFilter
        )

        Spacer(Modifier.height(4.dp))

        // ── Lista de alertas ───────────────────────────────────
        if (state.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (filtered.isEmpty()) {
            EmptyAlerts()
        } else {
            LazyColumn(
                modifier            = Modifier.fillMaxSize(),
                contentPadding      = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { alert ->
                    AlertCard(alert = alert)
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  Cabeçalho de alertas com contadores
// ─────────────────────────────────────────────────────────────
@Composable
private fun AlertsHeader(total: Int, criticalCount: Int, warningCount: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color    = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Alertas",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "$total alertas encontrados",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (criticalCount > 0) {
                    CountBadge(criticalCount, AlertCritical, "Críticos")
                }
                if (warningCount > 0) {
                    CountBadge(warningCount, AlertWarning, "Atenção")
                }
            }
        }
    }
}

@Composable
private fun CountBadge(count: Int, color: androidx.compose.ui.graphics.Color, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape  = RoundedCornerShape(8.dp),
            color  = color.copy(alpha = 0.15f)
        ) {
            Text(
                text     = "$count",
                style    = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color    = color,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

// ─────────────────────────────────────────────────────────────
//  Linha de filtros por severidade
// ─────────────────────────────────────────────────────────────
@Composable
private fun SeverityFilterRow(
    selected: AlertSeverity?,
    onSelect: (AlertSeverity?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Chip "Todos"
        FilterChip(
            selected = selected == null,
            onClick  = { onSelect(null) },
            label    = { Text("Todos") },
            colors   = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor     = MaterialTheme.colorScheme.onPrimaryContainer
            )
        )

        AlertSeverity.entries.forEach { severity ->
            val accentColor = alertColor(severity)
            FilterChip(
                selected = selected == severity,
                onClick  = { onSelect(if (selected == severity) null else severity) },
                label    = { Text(severity.label) },
                colors   = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accentColor.copy(alpha = 0.2f),
                    selectedLabelColor     = accentColor,
                    labelColor             = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  Estado vazio
// ─────────────────────────────────────────────────────────────
@Composable
private fun EmptyAlerts() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint    = ShiftFolga,
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Nenhum alerta encontrado",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Sua escala está sem inconsistências.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}
