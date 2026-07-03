package br.com.leorvergani.escalasoc.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.leorvergani.escalasoc.domain.model.ShiftAlert
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.SocBlue
import br.com.leorvergani.escalasoc.ui.theme.SocBorder
import br.com.leorvergani.escalasoc.ui.theme.SocGreen
import br.com.leorvergani.escalasoc.ui.theme.SocMuted
import br.com.leorvergani.escalasoc.ui.theme.SocRed
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceSoft
import br.com.leorvergani.escalasoc.ui.theme.SocText
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun BaseSocCard(
    modifier: Modifier = Modifier,
    borderColor: Color = SocBorder.copy(alpha = 0.65f),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, PremiumShapes.cardMedium),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = PremiumShapes.cardMedium
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            SocSurface.copy(alpha = 0.96f),
                            SocSurfaceSoft.copy(alpha = 0.90f)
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
fun MiniMetricCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    color: Color
) {
    BaseSocCard(modifier = modifier, borderColor = color.copy(alpha = 0.35f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, color = SocMuted, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = value, color = SocText, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text(text = subtitle, color = SocMuted, fontSize = 12.sp)
            }
            StatusDot(color, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
fun TodayStatusCard(day: ShiftDay) {
    val color = shiftColor(day.type)
    BaseSocCard(borderColor = color.copy(alpha = 0.55f)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(icon = shiftIcon(day.type), color = color)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Hoje", color = SocMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(3.dp))
                Text(text = day.status, color = SocText, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(3.dp))
                Text(text = day.timeLabel, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Pill(text = day.type.label, color = color)
        }
    }
}

@Composable
fun ShiftCard(
    title: String,
    day: ShiftDay,
    modifier: Modifier = Modifier,
    description: String = day.status,
    tags: List<String> = emptyList()
) {
    val color = shiftColor(day.type)
    BaseSocCard(modifier = modifier, borderColor = color.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, color = SocMuted, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = description, color = SocText, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
            IconBadge(icon = shiftIcon(day.type), color = color)
        }

        Text(text = day.timeLabel, color = color, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Text(text = day.date.format(dateFormatter), color = SocMuted, fontSize = 13.sp)

        if (tags.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tags.forEach { tag -> Pill(text = tag, color = color) }
            }
        }
    }
}

@Composable
fun RestWarningCard(
    title: String,
    message: String
) {
    AlertCard(
        title = title,
        message = message,
        severity = ShiftAlert.Severity.CRITICO
    )
}

@Composable
fun ConsecutiveDaysCard(
    days: String,
    status: String,
    modifier: Modifier = Modifier
) {
    MetricIconCard(
        modifier = modifier,
        icon = Icons.Default.HourglassTop,
        title = "Dias seguidos",
        value = days,
        subtitle = status,
        color = SocBlue
    )
}

@Composable
fun EmptyStateCard(
    title: String,
    message: String,
    icon: ImageVector = Icons.Default.CheckCircle
) {
    BaseSocCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(icon = icon, color = SocMuted)
            Column {
                Text(text = title, color = SocText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(text = message, color = SocMuted, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun MetricIconCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    color: Color
) {
    BaseSocCard(modifier = modifier, borderColor = color.copy(alpha = 0.35f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, color = SocMuted, fontSize = 12.sp)
                Text(text = value, color = SocText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(text = subtitle, color = SocMuted, fontSize = 12.sp)
            }
            IconBadge(icon = icon, color = color)
        }
    }
}

@Composable
fun AlertCard(
    title: String,
    message: String,
    severity: ShiftAlert.Severity,
    modifier: Modifier = Modifier,
    dateLabel: String? = null
) {
    val color = alertColor(severity)
    BaseSocCard(modifier = modifier, borderColor = color.copy(alpha = 0.40f)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            IconBadge(icon = alertIcon(severity), color = color)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = title,
                        color = SocText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    SeverityBadge(severity)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = message, color = SocMuted, fontSize = 13.sp)
                if (dateLabel != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = dateLabel, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun AlertCard(
    title: String,
    message: String,
    severityColor: Color
) {
    AlertCard(
        title = title,
        message = message,
        severity = when (severityColor) {
            SocRed -> ShiftAlert.Severity.CRITICO
            SocGreen -> ShiftAlert.Severity.INFO
            else -> ShiftAlert.Severity.ATENCAO
        }
    )
}

@Composable
fun SeverityBadge(severity: ShiftAlert.Severity) {
    val color = alertColor(severity)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(text = severity.label.uppercase(), color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SettingsCard(
    title: String,
    content: String
) {
    SettingsCard(title = title, items = listOf(content))
}

@Composable
fun SettingsCard(
    title: String,
    items: List<String>,
    icon: ImageVector = Icons.Default.CheckCircle,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    BaseSocCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            IconBadge(icon = icon, color = SocBlue)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, color = SocText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                items.forEach { item ->
                    Row(verticalAlignment = Alignment.Top) {
                        StatusDot(SocBlue, modifier = Modifier.padding(top = 5.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = item, color = SocMuted, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
                if (actionText != null && onActionClick != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onActionClick,
                        colors = ButtonDefaults.buttonColors(containerColor = SocBlue, contentColor = SocText),
                        shape = PremiumShapes.cardSmall
                    ) {
                        Text(text = actionText, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun DayDetailCard(day: ShiftDay) {
    val color = shiftColor(day.type)
    BaseSocCard(borderColor = color.copy(alpha = 0.35f)) {
        Text(text = "Detalhe do dia selecionado", color = SocText, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        HorizontalDivider(color = SocBorder.copy(alpha = 0.6f))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = shiftIcon(day.type), color = color)
            Column {
                Text(text = day.date.format(dateFormatter), color = SocText, fontWeight = FontWeight.Bold)
                Text(text = "${day.label} • ${day.timeLabel}", color = SocMuted, fontSize = 13.sp)
            }
        }
    }
}

private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.forLanguageTag("pt-BR"))
