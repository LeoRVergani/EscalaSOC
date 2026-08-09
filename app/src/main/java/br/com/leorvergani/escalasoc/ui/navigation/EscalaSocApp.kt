package br.com.leorvergani.escalasoc.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import br.com.leorvergani.escalasoc.data.session.UserSession
import br.com.leorvergani.escalasoc.data.trocas.TrocasCoordinator
import br.com.leorvergani.escalasoc.data.trocas.TrocasNotificacoesBadge
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.ui.alerts.AlertsScreen
import br.com.leorvergani.escalasoc.ui.calendar.CalendarScreen
import br.com.leorvergani.escalasoc.ui.home.TodayScreen
import br.com.leorvergani.escalasoc.ui.plantao.PlantaoScreen
import br.com.leorvergani.escalasoc.ui.settings.FirebaseImportScreen
import br.com.leorvergani.escalasoc.ui.settings.ImportScaleScreen
import br.com.leorvergani.escalasoc.ui.settings.SettingsScreen
import br.com.leorvergani.escalasoc.ui.trocas.TrocasScreen
import br.com.leorvergani.escalasoc.ui.theme.EscalaSocTheme
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.SocBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurface

private data class NavTab(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon
)

/** 1-9 mostra o número exato; acima disso satura em "9+" para não crescer indefinidamente (seção 20/31 da revisão 7K-3E-R2). */
internal fun formatarBadgeTrocas(naoLidas: Int): String = if (naoLidas > 9) "9+" else naoLidas.toString()

@Composable
fun EscalaSocApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var plantaoOpen by remember { mutableStateOf(false) }
    var importOpen by remember { mutableStateOf(false) }
    var firebaseImportOpen by remember { mutableStateOf(false) }

    // Hoisted (não criado dentro de TrocasScreen) para o badge de
    // notificações ficar "always-on" — inicia junto com a sessão logada, não
    // só quando a aba Trocas é aberta (revisão 7K-3E-R2, seção 19). Também é
    // reaproveitado pelo "Solicitar troca" do calendário, para não duplicar
    // a leitura de equipe/catálogo/escala feita por `iniciar()`.
    val trocasCoordinator = remember { TrocasCoordinator() }
    LaunchedEffect(UserSession.userEmail) {
        if (UserSession.isLoggedIn) trocasCoordinator.iniciar()
    }
    DisposableEffect(Unit) {
        onDispose { trocasCoordinator.pararListeners() }
    }

    val tabs = listOf(
        NavTab("Hoje", Icons.Outlined.Home, Icons.Filled.Home),
        NavTab("Escala", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
        NavTab("Trocas", Icons.Outlined.SwapHoriz, Icons.Filled.SwapHoriz),
        NavTab("Alertas", Icons.Outlined.Warning, Icons.Filled.Warning),
        NavTab("Perfil", Icons.Outlined.Person, Icons.Filled.Person)
    )

    Scaffold(
        containerColor = SocBackground,
        bottomBar = {
            Surface(
                color = SocSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, SocOutline.copy(alpha = 0.35f)),
                tonalElevation = 0.dp
            ) {
                NavigationBar(
                    containerColor = SocSurface.copy(alpha = 0.94f),
                    tonalElevation = 0.dp
                ) {
                    tabs.forEachIndexed { index, item ->
                        val selected = selectedTab == index
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                selectedTab = index
                                plantaoOpen = false
                                importOpen = false
                                firebaseImportOpen = false
                            },
                            icon = {
                                val naoLidas = if (item.label == "Trocas") TrocasNotificacoesBadge.naoLidas else 0
                                // BadgedBox precisa envolver o Box de FORA para dentro — o badge
                                // é desenhado fora dos limites do ícone (canto superior-direito);
                                // se ficasse dentro do Box com .clip(), o próprio clip cortava o
                                // badge pela metade (bug real reportado em teste físico, seção 20
                                // da revisão 7K-3E-R2).
                                BadgedBox(
                                    badge = {
                                        if (naoLidas > 0) {
                                            Badge { Text(formatarBadgeTrocas(naoLidas)) }
                                        }
                                    }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (selected) 36.dp else 24.dp)
                                            .clip(PremiumShapes.navPill)
                                            .background(if (selected) SocPrimary.copy(alpha = 0.14f) else androidx.compose.ui.graphics.Color.Transparent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.icon,
                                            contentDescription = item.label,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            },
                            label = {
                                Text(text = item.label, style = MaterialTheme.typography.labelSmall)
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = SocPrimary,
                                selectedTextColor = SocPrimary,
                                indicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                                unselectedIconColor = SocOnSurfaceVariant,
                                unselectedTextColor = SocOnSurfaceVariant
                            )
                        )
                    }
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
            if (plantaoOpen) {
                PlantaoScreen(onBack = { plantaoOpen = false })
            } else if (importOpen) {
                ImportScaleScreen(onOpenPlantao = {
                    importOpen = false
                    plantaoOpen = true
                }, onBack = { importOpen = false })
            } else if (firebaseImportOpen) {
                FirebaseImportScreen(onBack = { firebaseImportOpen = false })
            } else {
                when (selectedTab) {
                    0 -> TodayScreen(onImportClick = { importOpen = true }, onOpenPlantao = {
                        importOpen = false
                        plantaoOpen = true
                    })
                    1 -> CalendarScreen(
                        trocasCoordinator = trocasCoordinator,
                        onOpenPlantao = {
                            importOpen = false
                            plantaoOpen = true
                        }
                    )
                    2 -> TrocasScreen(
                        coordinator = trocasCoordinator,
                        onOpenPlantao = {
                            importOpen = false
                            plantaoOpen = true
                        }
                    )
                    3 -> AlertsScreen(onOpenPlantao = {
                        importOpen = false
                        plantaoOpen = true
                    })
                    4 -> SettingsScreen(
                        onOpenPlantao = {
                            importOpen = false
                            plantaoOpen = true
                        },
                        onOpenImport = {
                            plantaoOpen = false
                            importOpen = true
                        },
                        onOpenFirebaseImport = {
                            plantaoOpen = false
                            importOpen = false
                            firebaseImportOpen = true
                        }
                    )
                }
            }
        }
    }
}

@Preview(
    name = "Escala SOC Preview",
    showBackground = true,
    backgroundColor = 0xFF0B0F19,
    widthDp = 390,
    heightDp = 844
)
@Composable
fun EscalaSocPreview() {
    EscalaSocTheme {
        EscalaSocApp()
    }
}
