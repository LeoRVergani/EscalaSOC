package br.com.leorvergani.escalasoc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.SocOnPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private val weekHeaders = listOf("DOM", "SEG", "TER", "QUA", "QUI", "SEX", "SÁB")

@Composable
fun CalendarMonthView(
    yearMonth: YearMonth,
    days: List<ShiftDay>,
    selectedDay: ShiftDay?,
    onDayClick: (ShiftDay?) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val dayMap = days.associateBy { it.date }
    val firstDay = yearMonth.atDay(1)
    val startOffset = when (firstDay.dayOfWeek) {
        DayOfWeek.SUNDAY -> 0
        DayOfWeek.MONDAY -> 1
        DayOfWeek.TUESDAY -> 2
        DayOfWeek.WEDNESDAY -> 3
        DayOfWeek.THURSDAY -> 4
        DayOfWeek.FRIDAY -> 5
        DayOfWeek.SATURDAY -> 6
    }
    val daysInMonth = yearMonth.lengthOfMonth()
    val rows = (startOffset + daysInMonth + 6) / 7

    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            weekHeaders.forEach { header ->
                Text(
                    text = header,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = SocOnSurfaceVariant
                )
            }
        }

        repeat(rows) { row ->
            HorizontalDivider(color = SocOutline.copy(alpha = 0.22f), thickness = 0.5.dp)
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val cellIndex = row * 7 + col
                    val dayNumber = cellIndex - startOffset + 1
                    val isInMonth = dayNumber in 1..daysInMonth
                    val date = if (isInMonth) yearMonth.atDay(dayNumber) else null
                    val shiftDay = date?.let { dayMap[it] }

                    DayCell(
                        dayNumber = if (isInMonth) dayNumber else null,
                        shiftDay = shiftDay,
                        isToday = date == today,
                        isSelected = selectedDay?.date == date,
                        modifier = Modifier.weight(1f).aspectRatio(1f),
                        onClick = { if (isInMonth) onDayClick(shiftDay) }
                    )
                }
            }
        }
        HorizontalDivider(color = SocOutline.copy(alpha = 0.22f), thickness = 0.5.dp)

        Spacer(Modifier.height(14.dp))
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

    Box(
        modifier = modifier.clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize(0.78f)
                    .clip(CircleShape)
                    .background(SocPrimary)
            )
        } else if (isToday) {
            Box(
                modifier = Modifier
                    .fillMaxSize(0.78f)
                    .clip(CircleShape)
                    .border(2.dp, SocPrimary, CircleShape)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                ),
                color = if (isSelected) SocOnPrimary else SocOnSurface
            )
            if (shiftDay != null) {
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = PremiumShapes.chip,
                    color = if (isSelected) SocOnPrimary else shiftColor(shiftDay.type),
                    modifier = Modifier.height(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = shiftDay.type.code,
                            modifier = Modifier.padding(horizontal = 7.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) SocPrimary else shiftMarkerTextColor(shiftDay.type),
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarLegend() {
    val items = listOf(
        ShiftType.NOITE to ("Noite" to "19:00 - 01:00"),
        ShiftType.MANHA to ("Manhã" to "07:00 - 13:00"),
        ShiftType.TARDE to ("Tarde" to "13:00 - 19:00"),
        ShiftType.FOLGA to ("Folga" to "—")
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                rowItems.forEach { (type, labels) ->
                    LegendItem(
                        type = type,
                        title = labels.first,
                        subtitle = labels.second,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LegendItem(
    type: ShiftType,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(shiftColor(type)))
        Spacer(Modifier.width(7.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = SocOnSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = SocOnSurfaceVariant
            )
        }
    }
}
