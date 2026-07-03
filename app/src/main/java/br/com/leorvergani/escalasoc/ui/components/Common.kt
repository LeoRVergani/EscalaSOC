package br.com.leorvergani.escalasoc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.leorvergani.escalasoc.domain.model.ShiftAlert
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.AlertCritical
import br.com.leorvergani.escalasoc.ui.theme.AlertInfo
import br.com.leorvergani.escalasoc.ui.theme.AlertWarning
import br.com.leorvergani.escalasoc.ui.theme.ShiftAfastamento
import br.com.leorvergani.escalasoc.ui.theme.ShiftBh
import br.com.leorvergani.escalasoc.ui.theme.ShiftFerias
import br.com.leorvergani.escalasoc.ui.theme.ShiftFolga
import br.com.leorvergani.escalasoc.ui.theme.ShiftInconsistencia
import br.com.leorvergani.escalasoc.ui.theme.ShiftMadrugada
import br.com.leorvergani.escalasoc.ui.theme.ShiftManha
import br.com.leorvergani.escalasoc.ui.theme.ShiftNoite
import br.com.leorvergani.escalasoc.ui.theme.ShiftTarde
import br.com.leorvergani.escalasoc.ui.theme.SocGray
import br.com.leorvergani.escalasoc.ui.theme.SocMuted
import br.com.leorvergani.escalasoc.ui.theme.SocOnPrimary

@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun Pill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(PremiumShapes.chip)
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.35f), PremiumShapes.chip)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun IconBadge(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.24f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(21.dp)
        )
    }
}

fun shiftColor(type: ShiftType): Color = when (type) {
    ShiftType.MANHA -> ShiftManha
    ShiftType.TARDE -> ShiftTarde
    ShiftType.NOITE -> ShiftNoite
    ShiftType.MADRUGADA -> ShiftMadrugada
    ShiftType.FOLGA -> ShiftFolga
    ShiftType.FERIAS -> ShiftFerias
    ShiftType.BH -> ShiftBh
    ShiftType.ANIVERSARIO -> Color(0xFFEC4899)
    ShiftType.HORA_EXTRA -> Color(0xFF22C55E)
    ShiftType.AFASTAMENTO -> ShiftAfastamento
    ShiftType.INCONSISTENCIA -> ShiftInconsistencia
    ShiftType.INDEFINIDO -> SocMuted
}

fun shiftColor(code: String): Color {
    return ShiftType.entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
        ?.let(::shiftColor)
        ?: when (code) {
            "!" -> ShiftInconsistencia
            else -> SocMuted
        }
}

fun shiftIcon(type: ShiftType): ImageVector = when (type) {
    ShiftType.MANHA -> Icons.Default.WbSunny
    ShiftType.TARDE -> Icons.Default.Schedule
    ShiftType.NOITE -> Icons.Default.NightsStay
    ShiftType.MADRUGADA -> Icons.Default.DarkMode
    ShiftType.FOLGA -> Icons.Default.BeachAccess
    ShiftType.FERIAS -> Icons.Default.BeachAccess
    ShiftType.BH -> Icons.Default.EventBusy
    ShiftType.ANIVERSARIO -> Icons.Default.Cake
    ShiftType.HORA_EXTRA -> Icons.Default.Schedule
    ShiftType.AFASTAMENTO -> Icons.Default.LocalHospital
    ShiftType.INCONSISTENCIA -> Icons.Default.Error
    ShiftType.INDEFINIDO -> Icons.Default.Help
}

fun alertColor(severity: ShiftAlert.Severity): Color = when (severity) {
    ShiftAlert.Severity.INFO -> AlertInfo
    ShiftAlert.Severity.ATENCAO -> AlertWarning
    ShiftAlert.Severity.CRITICO -> AlertCritical
}

fun alertIcon(severity: ShiftAlert.Severity): ImageVector = when (severity) {
    ShiftAlert.Severity.INFO -> Icons.Default.Info
    ShiftAlert.Severity.ATENCAO -> Icons.Default.Warning
    ShiftAlert.Severity.CRITICO -> Icons.Default.Error
}

fun mutedShiftColor(type: ShiftType): Color = when (type) {
    ShiftType.INDEFINIDO -> SocGray
    else -> shiftColor(type)
}

fun shiftMarkerTextColor(type: ShiftType): Color = when (type) {
    ShiftType.MANHA,
    ShiftType.TARDE,
    ShiftType.FOLGA,
    ShiftType.FERIAS,
    ShiftType.BH -> Color(0xFF07111F)
    else -> SocOnPrimary
}
