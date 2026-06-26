package br.com.leorvergani.escalasoc.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SectionTitle
import br.com.leorvergani.escalasoc.ui.components.shiftColor
import br.com.leorvergani.escalasoc.ui.theme.SocBlue
import br.com.leorvergani.escalasoc.ui.theme.SocGreen
import br.com.leorvergani.escalasoc.ui.theme.SocMuted
import br.com.leorvergani.escalasoc.ui.theme.SocOrange
import br.com.leorvergani.escalasoc.ui.theme.SocRed
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocText
import br.com.leorvergani.escalasoc.ui.theme.SocYellow

@Composable
fun CalendarScreen() {
    ScreenContainer {
        SectionTitle("Julho de 2026")
        CalendarMock()
        LegendCard()
    }
}

@Composable
fun CalendarMock() {
    val values = listOf(
        "1" to "N", "2" to "M", "3" to "F", "4" to "F", "5" to "T", "6" to "M", "7" to "N",
        "8" to "M", "9" to "T", "10" to "F", "11" to "N", "12" to "M", "13" to "T", "14" to "M",
        "15" to "F", "16" to "N", "17" to "M", "18" to "T", "19" to "M", "20" to "F", "21" to "N",
        "22" to "M", "23" to "T", "24" to "F", "25" to "!", "26" to "M", "27" to "T", "28" to "F"
    )

    Card(
        colors = CardDefaults.cardColors(
            containerColor = SocSurface
        ),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            values.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    week.forEach { item ->
                        CalendarDay(
                            day = item.first,
                            code = item.second
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarDay(day: String, code: String) {
    val color = shiftColor(code)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(42.dp)
    ) {
        Text(
            text = day,
            color = SocMuted,
            fontSize = 11.sp
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = code,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun LegendCard() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = SocSurface
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Legenda",
                color = SocText,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            LegendRow("M", "Manhã", SocOrange)
            LegendRow("T", "Tarde", SocYellow)
            LegendRow("N", "Noite", SocBlue)
            LegendRow("F", "Folga", SocGreen)
            LegendRow("!", "Inconsistência", SocRed)
        }
    }
}

@Composable
fun LegendRow(
    code: String,
    text: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = code,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = text,
            color = SocMuted,
            fontSize = 13.sp
        )
    }
}
