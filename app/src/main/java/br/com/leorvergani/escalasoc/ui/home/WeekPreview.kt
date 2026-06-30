package br.com.leorvergani.escalasoc.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import br.com.leorvergani.escalasoc.ui.components.shiftColor
import br.com.leorvergani.escalasoc.ui.theme.SocBorder
import br.com.leorvergani.escalasoc.ui.theme.SocMuted
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocText

@Composable
fun WeekPreview() {
    val days = listOf(
        "Seg" to ShiftType.NOITE,
        "Ter" to ShiftType.MANHA,
        "Qua" to ShiftType.TARDE,
        "Qui" to ShiftType.MADRUGADA,
        "Sex" to ShiftType.FOLGA,
        "Sáb" to ShiftType.BH,
        "Dom" to ShiftType.NOITE
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = SocSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.border(1.dp, SocBorder.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { item ->
                DayBubble(day = item.first, type = item.second)
            }
        }
    }
}

@Composable
fun DayBubble(day: String, type: ShiftType) {
    val color = shiftColor(type)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.size(width = 42.dp, height = 64.dp)
    ) {
        Text(text = day, color = SocMuted, fontSize = 11.sp, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(color.copy(alpha = 0.18f))
                .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = type.code,
                color = if (type == ShiftType.TARDE || type == ShiftType.BH) SocText else color,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}
