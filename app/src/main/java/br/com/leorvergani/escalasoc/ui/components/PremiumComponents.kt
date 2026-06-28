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
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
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
    onMenuClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMenuClick) {
                Icon(Icons.Default.Menu, contentDescription = "Menu", tint = SocOnBackground)
            }
            Spacer(Modifier.width(6.dp))
            SocLogo(modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Escala SOC",
                style = MaterialTheme.typography.titleLarge,
                color = SocOnBackground
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onNotificationClick) {
                Icon(
                    Icons.Outlined.Notifications,
                    contentDescription = "Notificações",
                    tint = SocOnBackground
                )
            }
            SelectedCollaboratorBadge(collaborator = ScaleSession.selectedCollaborator)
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
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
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
            style = MaterialTheme.typography.headlineSmall,
            color = SocOnSurface
        )

        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = SocOutline.copy(alpha = 0.5f))
        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(shiftIcon(day.type), contentDescription = null, tint = accentColor)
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
        shape = RoundedCornerShape(16.dp),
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
                    shape = RoundedCornerShape(8.dp),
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
