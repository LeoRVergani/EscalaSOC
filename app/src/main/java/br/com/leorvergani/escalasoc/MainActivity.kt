package br.com.leorvergani.escalasoc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SocBackground = Color(0xFF0F172A)
private val SocSurface = Color(0xFF172033)
private val SocSurfaceSoft = Color(0xFF1E293B)
private val SocBorder = Color(0xFF334155)
private val SocText = Color(0xFFF8FAFC)
private val SocMuted = Color(0xFF94A3B8)

private val SocBlue = Color(0xFF3B82F6)
private val SocGreen = Color(0xFF22C55E)
private val SocOrange = Color(0xFFF59E0B)
private val SocYellow = Color(0xFFEAB308)
private val SocRed = Color(0xFFEF4444)
private val SocPurple = Color(0xFF8B5CF6)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            EscalaSocTheme {
                EscalaSocApp()
            }
        }
    }
}

@Composable
fun EscalaSocTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = SocBackground,
            surface = SocSurface,
            primary = SocBlue,
            onPrimary = Color.White,
            onBackground = SocText,
            onSurface = SocText
        ),
        content = content
    )
}

@Composable
fun EscalaSocApp() {
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        "Hoje" to "🏠",
        "Calendário" to "📅",
        "Alertas" to "⚠️",
        "Config" to "⚙️"
    )

    Scaffold(
        containerColor = SocBackground,
        topBar = {
            SocTopBar()
        },
        bottomBar = {
            NavigationBar(
                containerColor = SocSurface,
                tonalElevation = 0.dp
            ) {
                tabs.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = {
                            Text(
                                text = item.second,
                                fontSize = 18.sp
                            )
                        },
                        label = {
                            Text(
                                text = item.first,
                                fontSize = 11.sp
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SocBlue,
                            selectedTextColor = SocText,
                            indicatorColor = SocSurfaceSoft,
                            unselectedIconColor = SocMuted,
                            unselectedTextColor = SocMuted
                        )
                    )
                }
            }
        }
    ) { padding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            color = SocBackground
        ) {
            when (selectedTab) {
                0 -> TodayScreen()
                1 -> CalendarScreen()
                2 -> AlertsScreen()
                3 -> SettingsScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocTopBar() {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = "Escala SOC",
                    color = SocText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Text(
                    text = "Calendário inteligente de plantão",
                    color = SocMuted,
                    fontSize = 12.sp
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = SocBackground
        )
    )
}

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
fun CalendarScreen() {
    ScreenContainer {
        SectionTitle("Julho de 2026")
        CalendarMock()
        LegendCard()
    }
}

@Composable
fun AlertsScreen() {
    ScreenContainer {
        SectionTitle("Alertas da escala")

        AlertCard(
            title = "Descanso menor que 11h",
            message = "01/07 Noite → 02/07 Manhã: descanso de apenas 6h.",
            severityColor = SocRed
        )

        AlertCard(
            title = "Regra 6x1 OK",
            message = "Maior sequência encontrada: 4 dias trabalhados.",
            severityColor = SocGreen
        )

        AlertCard(
            title = "Fonte da escala",
            message = "Última escala carregada: Escala-SOC-Controle-Julho.xls",
            severityColor = SocBlue
        )
    }
}

@Composable
fun SettingsScreen() {
    ScreenContainer {
        SectionTitle("Configurações")

        SettingsCard(
            title = "Fonte da escala",
            content = "Importação manual XLS/XLSX e futura conexão com OneDrive via Microsoft Graph."
        )

        SettingsCard(
            title = "Notificações",
            content = "Avisar plantão amanhã, folga amanhã, alteração na escala e inconsistências."
        )

        SettingsCard(
            title = "Segurança",
            content = "Sem usuário/senha SOC no app. Login Microsoft via MSAL e permissões mínimas no Graph."
        )

        SettingsCard(
            title = "Regras validadas",
            content = "Regra 6x1, descanso mínimo de 11h e inconsistências entre turnos."
        )
    }
}

@Composable
fun ScreenContainer(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SocBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        content()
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

@Composable
fun MiniMetricCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    color: Color
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = SocSurface
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            StatusDot(color)

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                color = SocMuted,
                fontSize = 12.sp
            )

            Text(
                text = value,
                color = SocText,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = subtitle,
                color = SocMuted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun WeekPreview() {
    val days = listOf(
        "Seg" to "N",
        "Ter" to "M",
        "Qua" to "T",
        "Qui" to "M",
        "Sex" to "F",
        "Sáb" to "F",
        "Dom" to "N"
    )

    Card(
        colors = CardDefaults.cardColors(
            containerColor = SocSurface
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { item ->
                DayBubble(
                    day = item.first,
                    code = item.second
                )
            }
        }
    }
}

@Composable
fun DayBubble(day: String, code: String) {
    val color = shiftColor(code)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = day,
            color = SocMuted,
            fontSize = 11.sp
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = code,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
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
fun AlertCard(
    title: String,
    message: String,
    severityColor: Color
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = SocSurface
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, severityColor.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            StatusDot(severityColor)

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = title,
                    color = SocText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = message,
                    color = SocMuted,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun SettingsCard(
    title: String,
    content: String
) {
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
                text = title,
                color = SocText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = content,
                color = SocMuted,
                fontSize = 13.sp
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

@Composable
fun SectionTitle(text: String) {
    Text(
        text = text,
        color = SocText,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
fun StatusDot(color: Color) {
    Box(
        modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun Pill(
    text: String,
    color: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.18f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

fun shiftColor(code: String): Color {
    return when (code) {
        "M" -> SocOrange
        "T" -> SocYellow
        "N" -> SocBlue
        "F" -> SocGreen
        "!" -> SocRed
        else -> SocMuted
    }
}

@Preview(
    name = "Escala SOC Preview",
    showBackground = true,
    backgroundColor = 0xFF0F172A,
    widthDp = 390,
    heightDp = 844
)
@Composable
fun EscalaSocPreview() {
    EscalaSocTheme {
        EscalaSocApp()
    }
}