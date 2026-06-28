package br.com.leorvergani.escalasoc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceVariant
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private val HEADERS = listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb")

/**
 * Calendário mensal colorido por tipo de turno.
 *
 * - Cada célula tem background na cor do turno
 * - Dia selecionado tem borda destacada
 * - Hoje tem indicador circular
 * - Dias fora do mês ficam transparentes
 */
@Composable
fun CalendarMonthView(
    yearMonth: YearMonth,
    days: List<ShiftDay>,
    selectedDay: ShiftDay?,
    onDayClick: (ShiftDay?) -> Unit,
    modifier: Modifier = Modifier
) {
    val today   = LocalDate.now()
    val dayMap  = days.associateBy { it.date }

    // Número do dia da semana em que cai o dia 1 do mês
    // DayOfWeek.MONDAY = 1 … SUNDAY = 7; queremos: Dom=0, Seg=1 … Sáb=6
    val firstDay = yearMonth.atDay(1)
    val startOffset = when (firstDay.dayOfWeek) {
        DayOfWeek.SUNDAY    -> 0
        DayOfWeek.MONDAY    -> 1
        DayOfWeek.TUESDAY   -> 2
        DayOfWeek.WEDNESDAY -> 3
        DayOfWeek.THURSDAY  -> 4
        DayOfWeek.FRIDAY    -> 5
        DayOfWeek.SATURDAY  -> 6
    }
    val daysInMonth = yearMonth.lengthOfMonth()

    Column(modifier = modifier) {
        // Cabeçalho dias da semana
        Row(modifier = Modifier.fillMaxWidth()) {
            HEADERS.forEach { header ->
                Text(
                    text      = header,
                    modifier  = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style     = MaterialTheme.typography.labelSmall,
                    color     = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Grade de dias (máximo 6 semanas)
        val totalCells = startOffset + daysInMonth
        val rows = (totalCells + 6) / 7

        repeat(rows) { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val cellIndex  = row * 7 + col
                    val dayNumber  = cellIndex - startOffset + 1
                    val isInMonth  = dayNumber in 1..daysInMonth
                    val date       = if (isInMonth) yearMonth.atDay(dayNumber) else null
                    val shiftDay   = date?.let { dayMap[it] }
                    val isToday    = date == today
                    val isSelected = shiftDay != null && shiftDay == selectedDay

                    DayCell(
                        dayNumber  = if (isInMonth) dayNumber else null,
                        shiftDay   = shiftDay,
                        isToday    = isToday,
                        isSelected = isSelected,
                        modifier   = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(2.dp),
                        onClick    = {
                            if (isInMonth) onDayClick(shiftDay)
                        }
                    )
                }
            }
        }

        // Legenda de cores
        Spacer(Modifier.height(12.dp))
        CalendarLegend()
    }
}

@Composable
private fun DayCell(
    dayNumber: Int?,
    shiftDay: ShiftDay?,
    isToday: Boolean,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    if (dayNumber == null) {
        Box(modifier = modifier)
        return
    }

    val bgColor   = shiftDay?.let { shiftContainerColor(it.type) } ?: Color.Transparent
    val textColor = shiftDay?.let { shiftOnColor(it.type) }
                    ?: MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    val accent    = shiftDay?.let { shiftColor(it.type) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .then(
                if (isSelected) Modifier.border(2.dp, accent ?: SocOutline, RoundedCornerShape(8.dp))
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(2.dp)
        ) {
            // Indicador "hoje"
            if (isToday) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text      = dayNumber.toString(),
                        fontSize  = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color     = MaterialTheme.colorScheme.onPrimary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Text(
                    text      = dayNumber.toString(),
                    fontSize  = 11.sp,
                    fontWeight = if (shiftDay?.type?.isWorkShift == true) FontWeight.SemiBold else FontWeight.Normal,
                    color     = textColor,
                    textAlign = TextAlign.Center
                )
            }

            // Código do turno
            shiftDay?.let { day ->
                Text(
                    text     = day.type.label.take(3).uppercase(),
                    fontSize = 7.sp,
                    color    = accent?.copy(alpha = 0.9f) ?: Color.Transparent,
                    textAlign = TextAlign.Center
                )
            }

            // Ponto de alerta
            if (shiftDay?.alerts?.isNotEmpty() == true) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            if (shiftDay.hasCriticalAlerts)
                                br.com.leorvergani.escalasoc.ui.theme.AlertCritical
                            else
                                br.com.leorvergani.escalasoc.ui.theme.AlertWarning
                        )
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  Legenda compacta de cores
// ─────────────────────────────────────────────────────────────
@Composable
private fun CalendarLegend() {
    val items = listOf(
        br.com.leorvergani.escalasoc.domain.model.ShiftType.MANHA,
        br.com.leorvergani.escalasoc.domain.model.ShiftType.TARDE,
        br.com.leorvergani.escalasoc.domain.model.ShiftType.NOITE,
        br.com.leorvergani.escalasoc.domain.model.ShiftType.MADRUGADA,
        br.com.leorvergani.escalasoc.domain.model.ShiftType.FOLGA,
        br.com.leorvergani.escalasoc.domain.model.ShiftType.FERIAS,
        br.com.leorvergani.escalasoc.domain.model.ShiftType.BH,
        br.com.leorvergani.escalasoc.domain.model.ShiftType.AFASTAMENTO,
    )

    HorizontalDivider(color = SocOutline, thickness = 1.dp)
    Spacer(Modifier.height(8.dp))
    Text(
        "Legenda",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(6.dp))

    // Duas linhas de 4 itens cada
    items.chunked(4).forEach { row ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { type ->
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(shiftColor(type))
                    )
                    Text(
                        text  = type.label.take(4),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
