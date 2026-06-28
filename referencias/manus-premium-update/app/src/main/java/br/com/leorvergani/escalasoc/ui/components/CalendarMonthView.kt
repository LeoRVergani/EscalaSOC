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
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import br.com.leorvergani.escalasoc.ui.theme.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private val HEADERS = listOf("DOM", "SEG", "TER", "QUA", "QUI", "SEX", "SÁB")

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
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            HEADERS.forEach { header ->
                Text(
                    text      = header,
                    modifier  = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style     = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color     = SocOnSurfaceVariant
                )
            }
        }

        // Grade de dias
        val totalCells = startOffset + daysInMonth
        val rows = (totalCells + 6) / 7

        repeat(rows) { row ->
            // Linha horizontal suave entre semanas
            HorizontalDivider(color = SocOutline.copy(alpha = 0.2f), thickness = 0.5.dp)
            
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
                            .aspectRatio(1f),
                        onClick    = {
                            if (isInMonth) onDayClick(shiftDay)
                        }
                    )
                }
            }
        }
        HorizontalDivider(color = SocOutline.copy(alpha = 0.2f), thickness = 0.5.dp)

        // Legenda de cores Premium
        Spacer(Modifier.height(24.dp))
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

    val isWorkShift = shiftDay?.type?.isWorkShift == true
    
    Box(
        modifier = modifier
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // Círculo de seleção (Mockup: círculo azul grande)
        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize(0.8f)
                    .clip(CircleShape)
                    .background(SocPrimary)
            )
        } else if (isToday) {
            Box(
                modifier = Modifier
                    .fillMaxSize(0.8f)
                    .clip(CircleShape)
                    .border(2.dp, SocPrimary, CircleShape)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text      = dayNumber.toString(),
                style     = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                ),
                color     = if (isSelected) SocOnPrimary else SocOnSurface
            )
            
            // Ponto colorido por turno (Mockup Style)
            if (isWorkShift && shiftDay != null) {
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) SocOnPrimary else shiftColor(shiftDay.type))
                )
            }
        }
    }
}

@Composable
private fun CalendarLegend() {
    val items = listOf(
        ShiftType.NOITE to "Noite",
        ShiftType.MANHA to "Manhã",
        ShiftType.TARDE to "Tarde",
        ShiftType.FOLGA to "Folga"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        items.forEach { (type, label) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (type == ShiftType.FOLGA) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .border(1.dp, SocOnSurfaceVariant, CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(shiftColor(type))
                    )
                }
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SocOnSurface
                    )
                    if (type != ShiftType.FOLGA) {
                        Text(
                            text = when(type) {
                                ShiftType.NOITE -> "22:00 - 06:00"
                                ShiftType.MANHA -> "06:00 - 14:00"
                                ShiftType.TARDE -> "14:00 - 22:00"
                                else -> ""
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = SocOnSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
