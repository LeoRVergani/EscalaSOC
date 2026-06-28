package br.com.leorvergani.escalasoc.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import br.com.leorvergani.escalasoc.ui.components.CalendarMonthView
import br.com.leorvergani.escalasoc.ui.components.PremiumHeader
import br.com.leorvergani.escalasoc.ui.components.ScheduleDetailCard
import br.com.leorvergani.escalasoc.ui.theme.SocBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnBackground
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen() {
    val yearMonth = YearMonth.of(2026, 7)
    val days = remember { fakeJulyDays() }
    var selectedDay by remember { mutableStateOf(days.first { it.date.dayOfMonth == 14 }) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SocBackground)
            .padding(horizontal = 16.dp)
    ) {
        PremiumHeader()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(16.dp))

            Text(
                text = "Julho de 2026",
                style = MaterialTheme.typography.headlineSmall,
                color = SocOnBackground
            )

            Spacer(Modifier.height(16.dp))

            CalendarMonthView(
                yearMonth = yearMonth,
                days = days,
                selectedDay = selectedDay,
                onDayClick = { day -> if (day != null) selectedDay = day }
            )

            Spacer(Modifier.height(24.dp))
            ScheduleDetailCard(day = selectedDay)
            Spacer(Modifier.height(100.dp))
        }
    }
}

private fun fakeJulyDays(): List<ShiftDay> {
    val pattern = listOf(
        ShiftType.NOITE, ShiftType.MANHA, ShiftType.TARDE, ShiftType.FOLGA,
        ShiftType.NOITE, ShiftType.MANHA, ShiftType.TARDE, ShiftType.FOLGA,
        ShiftType.NOITE, ShiftType.MANHA, ShiftType.TARDE, ShiftType.FOLGA,
        ShiftType.MANHA, ShiftType.TARDE, ShiftType.FOLGA, ShiftType.NOITE,
        ShiftType.MANHA, ShiftType.TARDE, ShiftType.FOLGA, ShiftType.NOITE,
        ShiftType.MANHA, ShiftType.TARDE, ShiftType.FOLGA, ShiftType.NOITE,
        ShiftType.MANHA, ShiftType.TARDE, ShiftType.FOLGA, ShiftType.NOITE,
        ShiftType.MANHA, ShiftType.TARDE, ShiftType.FOLGA
    )

    return pattern.mapIndexed { index, type ->
        val date = LocalDate.of(2026, 7, index + 1)
        val times = when (type) {
            ShiftType.MANHA -> "06:00" to "14:00"
            ShiftType.TARDE -> "14:00" to "22:00"
            ShiftType.NOITE -> "22:00" to "06:00"
            else -> null to null
        }
        ShiftDay(
            date = date,
            type = type,
            status = type.label,
            label = type.label,
            startTime = times.first,
            endTime = times.second,
            crossesMidnight = type == ShiftType.NOITE
        )
    }
}
