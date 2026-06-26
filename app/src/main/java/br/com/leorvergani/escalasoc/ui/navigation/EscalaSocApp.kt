package br.com.leorvergani.escalasoc.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.leorvergani.escalasoc.ui.alerts.AlertsScreen
import br.com.leorvergani.escalasoc.ui.calendar.CalendarScreen
import br.com.leorvergani.escalasoc.ui.home.TodayScreen
import br.com.leorvergani.escalasoc.ui.settings.SettingsScreen
import br.com.leorvergani.escalasoc.ui.theme.EscalaSocTheme
import br.com.leorvergani.escalasoc.ui.theme.SocBackground
import br.com.leorvergani.escalasoc.ui.theme.SocBlue
import br.com.leorvergani.escalasoc.ui.theme.SocMuted
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceSoft
import br.com.leorvergani.escalasoc.ui.theme.SocText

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
