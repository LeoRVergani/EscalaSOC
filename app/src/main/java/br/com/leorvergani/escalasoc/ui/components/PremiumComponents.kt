package br.com.leorvergani.escalasoc.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import br.com.leorvergani.escalasoc.data.session.ScaleSessionCoordinator
import br.com.leorvergani.escalasoc.data.session.validCollaborators
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.SocOnBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun SocLogo(
    modifier: Modifier = Modifier,
    color: Color = SocPrimary
) {
    Canvas(modifier = modifier.size(32.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.5f, 0f)
            lineTo(size.width, size.height * 0.22f)
            lineTo(size.width, size.height * 0.68f)
            quadraticTo(size.width * 0.5f, size.height, 0f, size.height * 0.68f)
            lineTo(0f, size.height * 0.22f)
            close()
        }
        drawPath(path, color)
    }
}

@Composable
fun PremiumHeader(
    modifier: Modifier = Modifier,
    showNotificationIcon: Boolean = true,
    compact: Boolean = true,
    onNotificationClick: () -> Unit = {},
    onOpenPlantao: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val coordinator = remember(context) { ScaleSessionCoordinator(context) }
    val result = ScaleSession.lastParseResult
    val collaborators = result?.validCollaborators().orEmpty()
    var showPicker by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SocAppTitle(compact = compact)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (showNotificationIcon) {
                IconButton(onClick = onNotificationClick, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Outlined.Notifications,
                        contentDescription = "Notificações",
                        tint = SocOnBackground,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (onOpenPlantao != null) {
                PlantaoHeaderButton(onClick = onOpenPlantao)
            }
            SelectedCollaboratorBadge(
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
private fun PlantaoHeaderButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = PremiumShapes.chip,
        color = SocSurface.copy(alpha = 0.70f),
        border = BorderStroke(1.dp, SocPrimary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(Icons.Default.Schedule, contentDescription = null, tint = SocPrimary, modifier = Modifier.size(15.dp))
            Text("Plantão", color = SocOnSurface, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
fun SocCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SocSurface,
    contentColor: Color = SocOnSurface,
    borderColor: Color = SocOutline.copy(alpha = 0.5f),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = PremiumShapes.cardMedium,
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent,
            contentColor = contentColor
        ),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            containerColor.copy(alpha = 0.96f),
                            SocSurfaceElevated.copy(alpha = 0.92f)
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
fun ScheduleDetailCard(day: ShiftDay) {
    val accentColor = shiftColor(day.type)

    SocCard(borderColor = accentColor.copy(alpha = 0.35f)) {
        Text(
            text = day.date.dayOfWeek
                .getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR"))
                .uppercase(Locale.forLanguageTag("pt-BR")),
            style = MaterialTheme.typography.labelMedium,
            color = SocOnSurfaceVariant
        )
        Text(
            text = day.date.fullDateLabel(),
            style = MaterialTheme.typography.titleLarge,
            color = SocOnSurface
        )

        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = SocOutline.copy(alpha = 0.5f))
        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = day.type.code,
                    style = MaterialTheme.typography.labelLarge,
                    color = shiftMarkerTextColor(day.type),
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text("Turno", style = MaterialTheme.typography.labelSmall, color = SocOnSurfaceVariant)
                Text(day.type.label, style = MaterialTheme.typography.titleMedium, color = accentColor)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.Schedule,
                contentDescription = null,
                tint = SocOnSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text("Horário", style = MaterialTheme.typography.labelSmall, color = SocOnSurfaceVariant)
                Text(day.timeLabel.replace("→", "-"), style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
            }
        }
    }
}

@Composable
fun ImportOptionCard(
    title: String,
    icon: ImageVector,
    status: String? = null,
    isAvailable: Boolean = true,
    onClick: () -> Unit = {}
) {
    Surface(
        onClick = onClick,
        enabled = isAvailable,
        shape = PremiumShapes.cardMedium,
        color = SocSurface,
        border = BorderStroke(1.dp, SocOutline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isAvailable) SocPrimary.copy(alpha = 0.12f) else SocSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = if (isAvailable) SocPrimary else SocOnSurfaceVariant)
            }
            Spacer(Modifier.width(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isAvailable) SocOnSurface else SocOnSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (status != null) {
                Surface(
                    shape = PremiumShapes.cardSmall,
                    color = SocSurfaceElevated
                ) {
                    Text(
                        text = status,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = SocOnSurfaceVariant
                    )
                }
            } else {
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SocOnSurfaceVariant)
            }
        }
    }
}

@Composable
fun SuccessStatusPill(
    text: String,
    color: Color
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.18f))
            .border(1.dp, color.copy(alpha = 0.28f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

private fun LocalDate.fullDateLabel(): String {
    val months = listOf(
        "janeiro", "fevereiro", "março", "abril", "maio", "junho",
        "julho", "agosto", "setembro", "outubro", "novembro", "dezembro"
    )
    return "${dayOfMonth} de ${months[monthValue - 1]} de $year"
}
