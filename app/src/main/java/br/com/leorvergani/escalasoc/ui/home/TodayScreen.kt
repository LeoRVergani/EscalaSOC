package br.com.leorvergani.escalasoc.ui.home

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.leorvergani.escalasoc.ui.components.AlertCard
import br.com.leorvergani.escalasoc.ui.components.MiniMetricCard
import br.com.leorvergani.escalasoc.ui.components.Pill
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SectionTitle
import br.com.leorvergani.escalasoc.ui.components.StatusDot
import br.com.leorvergani.escalasoc.ui.theme.SocBlue
import br.com.leorvergani.escalasoc.ui.theme.SocBorder
import br.com.leorvergani.escalasoc.ui.theme.SocGreen
import br.com.leorvergani.escalasoc.ui.theme.SocMuted
import br.com.leorvergani.escalasoc.ui.theme.SocPurple
import br.com.leorvergani.escalasoc.ui.theme.SocRed
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocText

@Composable
fun TodayScreen() {
    ScreenContainer {
        NextShiftCard()

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MiniMetricCard(
                modifier = Modifier.weight(1f),
                title = "Próxima folga",
                value = "Sexta",
                subtitle = "03/07",
                color = SocGreen
            )

            MiniMetricCard(
                modifier = Modifier.weight(1f),
                title = "Dias seguidos",
                value = "3/6",
                subtitle = "Regra 6x1 OK",
                color = SocBlue
            )
        }

        SectionTitle("Resumo da semana")
        WeekPreview()

        SectionTitle("Alertas importantes")
        AlertCard(
            title = "Descanso menor que 11h",
            message = "01/07 Noite → 02/07 Manhã: apenas 6h de descanso.",
            severityColor = SocRed
        )
    }
}

@Composable
fun NextShiftCard() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = SocSurface
        ),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SocBorder, RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusDot(SocBlue)

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = "Próximo plantão",
                    color = SocMuted,
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Amanhã você trabalha à noite",
                color = SocText,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "19:00 → 01:00",
                color = SocBlue,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Pill("Noite", SocBlue)
                Pill("Vira o dia", SocPurple)
                Pill("Descanso: 24h", SocGreen)
            }
        }
    }
}
