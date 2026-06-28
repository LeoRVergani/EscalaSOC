package br.com.leorvergani.escalasoc.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import androidx.compose.ui.unit.sp
import br.com.leorvergani.escalasoc.domain.model.ShiftAlert
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import br.com.leorvergani.escalasoc.ui.components.AlertCard
import br.com.leorvergani.escalasoc.ui.components.ConsecutiveDaysCard
import br.com.leorvergani.escalasoc.ui.components.MetricIconCard
import br.com.leorvergani.escalasoc.ui.components.RestWarningCard
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SectionHeader
import br.com.leorvergani.escalasoc.ui.components.ShiftCard
import br.com.leorvergani.escalasoc.ui.components.TodayStatusCard
import br.com.leorvergani.escalasoc.ui.theme.SocGreen
import br.com.leorvergani.escalasoc.ui.theme.SocMuted
import br.com.leorvergani.escalasoc.ui.theme.SocText
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen() {
    val today = LocalDate.now()
    val todayShift = ShiftDay(
        date = today,
        type = ShiftType.MANHA,
        status = "Você trabalha pela manhã",
        label = "Manhã",
        startTime = "07:00",
        endTime = "13:00"
    )
    val nextShift = ShiftDay(
        date = today.plusDays(1),
        type = ShiftType.NOITE,
        status = "Amanhã você trabalha à noite",
        label = "Noite",
        startTime = "19:00",
        endTime = "01:00",
        crossesMidnight = true,
        alerts = listOf(
            ShiftAlert(
                title = "Vira o dia",
                message = "Plantão cruza a meia-noite.",
                severity = ShiftAlert.Severity.INFO,
                date = today.plusDays(1)
            )
        )
    )

    ScreenContainer(contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp)) {
        TodayHeader(today)

        TodayStatusCard(todayShift)

        ShiftCard(
            title = "Próximo plantão",
            day = nextShift,
            description = "Amanhã você trabalha à noite",
            tags = listOf("Noite", "Vira o dia", "Descanso: 24h")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricIconCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.BeachAccess,
                title = "Próxima folga",
                value = "Sexta",
                subtitle = "03/07",
                color = SocGreen
            )
            ConsecutiveDaysCard(
                modifier = Modifier.weight(1f),
                days = "3/6",
                status = "Regra 6x1 OK"
            )
        }

        SectionHeader("Resumo da semana", actionLabel = "Julho")
        WeekPreview()

        SectionHeader("Alertas importantes")
        RestWarningCard(
            title = "Descanso menor que 11h",
            message = "01/07 Noite → 02/07 Manhã: apenas 6h de descanso."
        )
        AlertCard(
            title = "Regra 6x1 OK",
            message = "Sequência atual dentro do limite: 3 dias trabalhados de 6.",
            severity = ShiftAlert.Severity.INFO,
            dateLabel = "Validação fake da escala"
        )
    }
}

@Composable
private fun TodayHeader(today: LocalDate) {
    Text(
        text = "Escala SOC",
        color = SocText,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold
    )
    Text(
        text = today.format(DateTimeFormatter.ofPattern("EEEE, dd 'de' MMMM", Locale.forLanguageTag("pt-BR"))),
        color = SocMuted,
        fontSize = 14.sp
    )
}
