package br.com.leorvergani.escalasoc.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.parser.DayShiftsReader
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.data.schedule.ActiveScheduleGateway
import br.com.leorvergani.escalasoc.data.schedule.AssignmentType
import br.com.leorvergani.escalasoc.data.session.LoggedScheduleState
import br.com.leorvergani.escalasoc.data.session.LoggedScheduleSyncCoordinator
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import br.com.leorvergani.escalasoc.data.trocas.TrocasCoordinator
import br.com.leorvergani.escalasoc.data.weather.WeatherRepository
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import br.com.leorvergani.escalasoc.ui.components.PremiumHeader
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.components.WeatherMiniCard
import br.com.leorvergani.escalasoc.ui.components.shiftColor
import br.com.leorvergani.escalasoc.ui.components.shiftMarkerTextColor
import br.com.leorvergani.escalasoc.ui.trocas.NovaSolicitacaoTrocaWizard
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.SocOnBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val weekHeaders = listOf("DOM", "SEG", "TER", "QUA", "QUI", "SEX", "SÁB")

@Composable
fun CalendarScreen(trocasCoordinator: TrocasCoordinator, onOpenPlantao: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val syncState = LoggedScheduleSyncCoordinator.state
    val parseResult = syncState.scale ?: ScaleSession.lastParseResult
    var diaSolicitarTroca by remember { mutableStateOf<String?>(null) }

    // "Solicitar troca" do calendário abre o MESMO assistente da aba Trocas,
    // já no Passo 2 com o dia escolhido — nenhum outro algoritmo de
    // elegibilidade para o CalendarScreen (revisão 7K-3E-R2, seção 8). Só
    // habilitado quando o coordinator já resolveu a identidade/escala
    // (mesma guarda usada em TrocasScreen).
    diaSolicitarTroca?.let { dia ->
        val trocasState = trocasCoordinator.state
        if (!trocasState.carregando && trocasState.erro == null) {
            NovaSolicitacaoTrocaWizard(
                coordinator = trocasCoordinator,
                diaPreSelecionado = dia,
                onDismiss = { diaSolicitarTroca = null },
                onEnviado = { diaSolicitarTroca = null }
            )
            return
        }
    }

    ScreenContainer(contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 112.dp)) {
        PremiumHeader(onOpenPlantao = onOpenPlantao)
        if (syncState.memberNotFound) {
            SocCard(borderColor = SocPrimary.copy(alpha = 0.30f), containerColor = SocSurfaceElevated.copy(alpha = 0.82f)) {
                Text(
                    "Não encontramos sua escala para esta conta. Verifique se seu usuário está cadastrado no time correto.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SocOnSurfaceVariant
                )
            }
        }
        if ((parseResult == null || parseResult.days.isEmpty()) && syncState.isLoading) {
            CalendarSyncLoadingCard()
        } else if (parseResult == null || parseResult.days.isEmpty()) {
            DemoCalendarContent()
        } else {
            RealCalendarContent(
                result = parseResult,
                syncState = syncState,
                isRefreshing = syncState.isLoading,
                refreshMessage = syncState.feedbackMessage ?: syncState.errorMessage,
                onRefresh = { scope.launch { LoggedScheduleSyncCoordinator.refresh(context, showMessage = true) } },
                onSolicitarTroca = { dataIso -> diaSolicitarTroca = dataIso }
            )
        }
    }
}

@Composable
private fun CalendarSyncLoadingCard() {
    SocCard(borderColor = SocPrimary.copy(alpha = 0.35f), containerColor = SocSurfaceElevated.copy(alpha = 0.82f)) {
        Text("Sincronizando escala", style = MaterialTheme.typography.titleMedium, color = SocOnSurface, fontWeight = FontWeight.Bold)
        Text(
            text = "Buscando a escala publicada para seu time.",
            style = MaterialTheme.typography.bodySmall,
            color = SocOnSurfaceVariant
        )
    }
}

@Composable
private fun RealCalendarContent(
    result: ScaleParseResult,
    syncState: LoggedScheduleState,
    isRefreshing: Boolean,
    refreshMessage: String?,
    onRefresh: () -> Unit,
    onSolicitarTroca: (String) -> Unit
) {
    var selectedDay by remember(result) { mutableStateOf(result.bestInitialSelectedDay()) }
    var selectedDate by remember(result) { mutableStateOf(selectedDay?.date ?: result.periodStart ?: LocalDate.now()) }
    var visibleMonth by remember(result) { mutableStateOf(YearMonth.from(selectedDate)) }
    var showLegend by remember { mutableStateOf(false) }
    val daysByDate = remember(result) { result.days.associateBy { it.date } }
    val firstMonth = result.periodStart?.let { YearMonth.from(it) } ?: visibleMonth
    val lastMonth = result.periodEnd?.let { YearMonth.from(it) } ?: visibleMonth

    CalendarMonthHeader(
        visibleMonth = visibleMonth,
        period = result.periodRangeLabel(),
        canGoPrevious = visibleMonth.isAfter(firstMonth),
        canGoNext = visibleMonth.isBefore(lastMonth),
        onPrevious = { visibleMonth = visibleMonth.minusMonths(1) },
        onNext = { visibleMonth = visibleMonth.plusMonths(1) },
        isRefreshing = isRefreshing,
        onRefresh = onRefresh
    )
    refreshMessage?.let { message ->
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = SocOnSurfaceVariant
        )
    }
    PeriodCalendarView(
        yearMonth = visibleMonth,
        daysByDate = daysByDate,
        selectedDate = selectedDate,
        onDateClick = { date ->
            selectedDate = date
            selectedDay = daysByDate[date]
        }
    )
    LegendChip(expanded = showLegend, onClick = { showLegend = !showLegend })
    if (showLegend) {
        InlineLegendCard()
    }
    selectedDay?.let { RealDayDetailCard(day = it, onSolicitarTroca = onSolicitarTroca) }
    selectedDay?.let { TeamOnDutyCard(day = it, syncState = syncState, result = result) }
}

@Composable
private fun CalendarMonthHeader(
    visibleMonth: YearMonth,
    period: String,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        MonthNavButton(enabled = canGoPrevious, onClick = onPrevious, previous = true)
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = visibleMonth.format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR")))
                    .replaceFirstChar { it.uppercase(Locale.forLanguageTag("pt-BR")) },
                style = MaterialTheme.typography.headlineSmall,
                color = SocOnBackground,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = period,
                style = MaterialTheme.typography.labelSmall,
                color = SocOnSurfaceVariant,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
        MonthNavButton(enabled = canGoNext, onClick = onNext, previous = false)
        if (onRefresh != null) {
            IconButton(onClick = onRefresh, enabled = !isRefreshing, modifier = Modifier.size(42.dp)) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = "Atualizar escala",
                    tint = SocOnSurface.copy(alpha = if (isRefreshing) 0.34f else 0.88f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun MonthNavButton(enabled: Boolean, onClick: () -> Unit, previous: Boolean) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = SocSurface.copy(alpha = if (enabled) 0.70f else 0.24f),
        border = androidx.compose.foundation.BorderStroke(1.dp, SocOutline.copy(alpha = if (enabled) 0.42f else 0.18f)),
        modifier = Modifier.size(42.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (previous) Icons.Default.ChevronLeft else Icons.Default.ChevronRight,
                contentDescription = if (previous) "Mês anterior" else "Próximo mês",
                tint = SocOnSurface.copy(alpha = if (enabled) 0.88f else 0.34f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun DemoCalendarContent() {
    val yearMonth = remember { YearMonth.of(2026, 7) }
    val days = remember { fakeJulyDays() }
    val daysByDate = remember(days) { days.associateBy { it.date } }
    var selectedDate by remember { mutableStateOf(LocalDate.of(2026, 7, 14)) }
    var showLegend by remember { mutableStateOf(false) }

    SocCard(borderColor = SocPrimary.copy(alpha = 0.35f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Demonstração", style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
                Text(
                    text = "Importe e analise uma escala para preencher este calendário com dados reais. Os dias abaixo são apenas um mock visual.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SocOnSurfaceVariant
                )
            }
            DemoBadge()
        }
    }

    CalendarMonthHeader(
        visibleMonth = yearMonth,
        period = "Prévia sem escala importada",
        canGoPrevious = false,
        canGoNext = false,
        onPrevious = {},
        onNext = {}
    )
    PeriodCalendarView(
        yearMonth = yearMonth,
        daysByDate = daysByDate,
        selectedDate = selectedDate,
        onDateClick = { selectedDate = it }
    )
    LegendChip(expanded = showLegend, onClick = { showLegend = !showLegend })
    if (showLegend) {
        InlineLegendCard()
    }
    daysByDate[selectedDate]?.let { RealDayDetailCard(it) }
}

@Composable
private fun PeriodCalendarView(
    yearMonth: YearMonth,
    daysByDate: Map<LocalDate, ShiftDay>,
    selectedDate: LocalDate?,
    onDateClick: (LocalDate) -> Unit
) {
    val firstDay = yearMonth.atDay(1)
    val startOffset = firstDay.dayOfWeek.value.rem(7)
    val daysInMonth = yearMonth.lengthOfMonth()
    val rows = (startOffset + daysInMonth + 6) / 7

    Column {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp, top = 8.dp)) {
            weekHeaders.forEach { header ->
                Text(
                    header,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                    color = SocOnSurfaceVariant
                )
            }
        }
        repeat(rows) { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(7) { column ->
                    val dayNumber = row * 7 + column - startOffset + 1
                    val date = if (dayNumber in 1..daysInMonth) yearMonth.atDay(dayNumber) else null
                    PeriodDayCell(
                        date = date,
                        day = date?.let { daysByDate[it] },
                        selected = selectedDate == date,
                        modifier = Modifier.weight(1f),
                        onClick = { if (date != null) onDateClick(date) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodDayCell(
    date: LocalDate?,
    day: ShiftDay?,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    if (date == null) {
        Spacer(modifier = modifier.height(56.dp))
        return
    }
    val markerColor = day?.let { shiftColor(it.type) } ?: SocOnSurfaceVariant.copy(alpha = 0.46f)
    Box(modifier = modifier.height(56.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(SocPrimary)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = if (selected) SocOnPrimary else SocOnSurface
            )
            Spacer(Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .size(width = 28.dp, height = 5.dp)
                    .clip(PremiumShapes.chip)
                    .background(if (selected) SocOnPrimary else markerColor)
            )
        }
    }
}

@Composable
private fun RealDayDetailCard(day: ShiftDay, onSolicitarTroca: (String) -> Unit = {}) {
    val color = shiftColor(day.type)
    val context = LocalContext.current
    val weatherRepository = remember(context) { WeatherRepository(context.applicationContext) }
    SocCard(borderColor = color.copy(alpha = 0.40f), containerColor = SocSurface.copy(alpha = 0.88f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(PremiumShapes.cardSmall).background(color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(1.4.dp, Color.White.copy(alpha = 0.86f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = day.type.code,
                        style = MaterialTheme.typography.labelMedium.copy(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.92f),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 3.2f
                            )
                        ),
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(day.dayOfWeek.uppercase(Locale.forLanguageTag("pt-BR")), style = MaterialTheme.typography.labelSmall, color = SocOnSurfaceVariant)
                Text(
                    day.date.format(DateTimeFormatter.ofPattern("dd 'de' MMM yyyy", Locale.forLanguageTag("pt-BR"))),
                    style = MaterialTheme.typography.titleMedium,
                    color = SocOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        HorizontalDivider(color = SocOutline.copy(alpha = 0.22f))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(day.codeAndLabel, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
            if (day.hasTimeRange) {
                Text(day.timeLabel, style = MaterialTheme.typography.bodyMedium, color = SocOnSurfaceVariant)
            }
        }
        Text(
            text = comLinha(day.teamMembers),
            style = MaterialTheme.typography.bodySmall,
            color = SocOnSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        day.sourceStatus?.let { status ->
            Text(
                text = if (status.matches(Regex("[1-6]"))) "Sequência 6x1: $status" else "Status origem: $status",
                style = MaterialTheme.typography.bodySmall,
                color = SocOnSurfaceVariant
            )
        }
        day.notes?.takeIf { it.isNotBlank() }?.let { note ->
            val collaborator = LoggedScheduleSyncCoordinator.state.scaleName
                ?: ScaleSession.selectedCollaborator.orEmpty()
            val label = if (collaborator.isNotBlank() && note.contains(collaborator, ignoreCase = true)) {
                "Observação do analista"
            } else {
                "Equipe"
            }
            Text("$label: $note", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
        }
        WeatherMiniCard(date = day.date, repository = weatherRepository)
        // Só para dias reais (Firebase) — o assistente precisa de um dataIso
        // real (`Dia.c` do turnosMes), que a escala demo/XLS local não tem.
        if (day.type.isWorkShift && day.isRealData) {
            androidx.compose.material3.TextButton(onClick = { onSolicitarTroca(day.date.toString()) }) {
                Text("Solicitar troca", color = SocPrimary)
            }
        }
    }
}

/** "Com: Nome" quando só um colega; "Com: Nome +N" quando vários e não coubesse a lista inteira (seção 24 da revisão 7K-3E-R2). */
private fun comLinha(nomes: List<String>): String = when {
    nomes.isEmpty() -> "Equipe não localizada na escala"
    nomes.size == 1 -> "Com: ${nomes.first()}"
    else -> "Com: ${nomes.first()} +${nomes.size - 1}"
}

private val AllShiftTurnos = listOf(ShiftType.MADRUGADA, ShiftType.MANHA, ShiftType.TARDE, ShiftType.NOITE)

@Composable
private fun TeamOnDutyCard(day: ShiftDay, syncState: LoggedScheduleState, result: ScaleParseResult) {
    val gruposFirebase = result.teamRosterByDate[day.date]
    if (gruposFirebase != null) {
        TeamOnDutyCardFirebase(day = day, grupos = gruposFirebase)
        return
    }
    TeamOnDutyCardLegado(day = day, syncState = syncState)
}

/**
 * "Quem trabalha nesse dia" a partir do Firebase atual (`usuarios` +
 * `turnosMes` PUBLICADA da equipe) — agrupamento dinâmico por catálogo real
 * (`tiposTurno`), não por uma lista fixa de 4 [ShiftType] (FASE 7K-3E, seção 13).
 */
@Composable
private fun TeamOnDutyCardFirebase(day: ShiftDay, grupos: List<br.com.leorvergani.escalasoc.data.escalaici.GrupoTurnoDia>) {
    val selfName = (LoggedScheduleSyncCoordinator.state.scaleName ?: ScaleSession.selectedCollaborator)
        ?.trim()
        ?.takeIf { it.isNotBlank() }

    SocCard(borderColor = SocOutline.copy(alpha = 0.32f), containerColor = SocSurfaceElevated.copy(alpha = 0.85f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(PremiumShapes.cardSmall)
                    .background(SocPrimary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Groups, contentDescription = null, tint = SocPrimary, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Quem trabalha nesse dia", color = SocOnSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(day.date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")), color = SocOnSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            }
        }

        if (grupos.isEmpty()) {
            Text("Ninguém escalado nesse dia.", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            return@SocCard
        }

        grupos.chunked(4).forEach { linha ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                linha.forEach { grupo ->
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        ShiftTurnoTabDinamico(codigo = grupo.codigo, descricao = grupo.descricao, active = grupo.codigo == day.sourceCode)
                        TurnoNamesColumnDinamico(nomes = grupo.nomes, selfName = selfName)
                    }
                }
                repeat(4 - linha.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * Cor real do turno (mesmo [shiftColor] usado no Resumo da semana/
 * calendário) — nunca uma segunda paleta cinza paralela (seção 14 da
 * revisão 7K-3E-R2). `categoria=null` é seguro aqui: todos os códigos
 * padrão (MD/M/T/N/X/DF/DU/FOLGA/BH/AN/HE/AFA) já têm um `when` fixo em
 * `shiftTypeFor` que não depende da categoria — ela só entra como
 * fallback para um código totalmente desconhecido do catálogo.
 */
@Composable
private fun ShiftTurnoTabDinamico(codigo: String, descricao: String, active: Boolean, modifier: Modifier = Modifier) {
    val color = shiftColor(br.com.leorvergani.escalasoc.data.escalaici.EscalaIciScheduleMapper.shiftTypeFor(codigo, null))
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(PremiumShapes.chip)
            .background(color.copy(alpha = if (active) 0.24f else 0.12f))
            .border(1.dp, color.copy(alpha = if (active) 0.65f else 0.30f), PremiumShapes.chip)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(codigo, color = color, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
        Text(descricao.substringBefore(" - "), color = SocOnSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
private fun TurnoNamesColumnDinamico(nomes: List<String>, selfName: String?, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (nomes.isEmpty()) {
            Text("—", color = SocOnSurfaceVariant, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
        } else {
            nomes.forEach { nome ->
                Text(
                    text = if (nome.equals(selfName, ignoreCase = true)) "$nome (Você)" else nome,
                    color = SocOnSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Caminho legado (escala local/XLS) — inalterado: agrupamento fixo por [ShiftType] a partir de `scheduleAssignments`/planilha. */
@Composable
private fun TeamOnDutyCardLegado(day: ShiftDay, syncState: LoggedScheduleState) {
    val persistedPath = ScaleSession.persistedFilePath
    val extension = ScaleSession.fileExtension
    var shiftsByType by remember(day.date) { mutableStateOf<Map<ShiftType, List<String>>>(emptyMap()) }
    val firebaseShiftsByType = remember(day.date, syncState.scheduleAssignments) {
        syncState.scheduleAssignments
            .filter { assignment -> assignment.date == day.date && assignment.assignmentType == AssignmentType.WORK_SHIFT }
            .groupBy { assignment -> ActiveScheduleGateway.run { assignment.resolveShiftType() } }
            .mapValues { (_, assignments) ->
                assignments
                    .map { it.scaleName }
                    .distinctBy { it.lowercase(Locale.ROOT) }
            }
    }

    LaunchedEffect(day.date, persistedPath, extension, firebaseShiftsByType) {
        shiftsByType = if (firebaseShiftsByType.isNotEmpty()) {
            firebaseShiftsByType
        } else if (persistedPath == null || extension == null) {
            emptyMap()
        } else {
            withContext(Dispatchers.IO) {
                runCatching { DayShiftsReader().readShiftsForDate(File(persistedPath), extension, day.date) }
                    .getOrDefault(emptyMap())
            }
        }
    }

    val selfName = (syncState.scaleName ?: ScaleSession.selectedCollaborator)
        ?.trim()
        ?.takeIf { it.isNotBlank() }

    SocCard(borderColor = SocOutline.copy(alpha = 0.32f), containerColor = SocSurfaceElevated.copy(alpha = 0.85f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(PremiumShapes.cardSmall)
                    .background(SocPrimary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Groups, contentDescription = null, tint = SocPrimary, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Quem trabalha nesse dia", color = SocOnSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(day.date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")), color = SocOnSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            AllShiftTurnos.forEach { type ->
                ShiftTurnoTab(type = type, active = type == day.type, modifier = Modifier.weight(1f))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            AllShiftTurnos.forEach { type ->
                TurnoNamesColumn(
                    type = type,
                    names = shiftsByType[type].orEmpty(),
                    selfName = selfName,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ShiftTurnoTab(type: ShiftType, active: Boolean, modifier: Modifier = Modifier) {
    val color = shiftColor(type)
    Column(
        modifier = modifier
            .clip(PremiumShapes.chip)
            .background(color.copy(alpha = if (active) 0.24f else 0.12f))
            .border(1.dp, color.copy(alpha = if (active) 0.65f else 0.30f), PremiumShapes.chip)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(type.code, color = color, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
        Text(type.label, color = SocOnSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TurnoNamesColumn(type: ShiftType, names: List<String>, selfName: String?, modifier: Modifier = Modifier) {
    val color = shiftColor(type)
    Column(modifier = modifier.padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.height(4.dp))
        if (names.isEmpty()) {
            Text("—", color = SocOnSurfaceVariant, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
        } else {
            names.forEach { name ->
                Text(
                    text = if (name.equals(selfName, ignoreCase = true)) "$name (Você)" else name,
                    color = SocOnSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LegendChip(expanded: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = PremiumShapes.chip,
        color = SocPrimary.copy(alpha = 0.10f),
        border = androidx.compose.foundation.BorderStroke(1.dp, SocPrimary.copy(alpha = 0.28f))
    ) {
        Text(
            text = if (expanded) "Ocultar legenda" else "Ver legenda",
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelMedium,
            color = SocPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun InlineLegendCard() {
    SocCard(
        borderColor = SocOutline.copy(alpha = 0.32f),
        containerColor = SocSurfaceElevated.copy(alpha = 0.78f)
    ) {
        ShiftLegendGrid(items = legendItems())
    }
}

private fun legendItems() = listOf(
    ShiftLegendSpec(ShiftType.MADRUGADA, "Madrugada"),
    ShiftLegendSpec(ShiftType.MANHA, "Manhã"),
    ShiftLegendSpec(ShiftType.TARDE, "Tarde"),
    ShiftLegendSpec(ShiftType.NOITE, "Noite"),
    ShiftLegendSpec(ShiftType.FOLGA, "Folga"),
    ShiftLegendSpec(ShiftType.FERIAS, "Férias"),
    ShiftLegendSpec(ShiftType.BH, "BH"),
    ShiftLegendSpec(ShiftType.AFASTAMENTO, "Afast."),
    ShiftLegendSpec(ShiftType.INCONSISTENCIA, "Incons.")
)

@Composable
private fun ShiftLegendGrid(items: List<ShiftLegendSpec>) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 420.dp -> 4
            maxWidth >= 300.dp -> 3
            else -> 2
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.chunked(columns).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    rowItems.forEach { item -> ShiftLegendItem(item = item, modifier = Modifier.weight(1f)) }
                    repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ShiftLegendItem(item: ShiftLegendSpec, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(shiftColor(item.type)))
        Text(item.label, style = MaterialTheme.typography.labelSmall, color = SocOnSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private data class ShiftLegendSpec(val type: ShiftType, val label: String)



private fun ScaleParseResult.bestInitialSelectedDay(today: LocalDate = LocalDate.now()): ShiftDay? {
    val sorted = days.sortedBy { it.date }
    if (sorted.isEmpty()) return null
    val inPeriod = periodStart != null && periodEnd != null && !today.isBefore(periodStart) && !today.isAfter(periodEnd)
    if (inPeriod) sorted.firstOrNull { it.date == today }?.let { return it }
    return sorted.firstOrNull { !it.date.isBefore(today) && it.type.isWorkShift }
        ?: sorted.firstOrNull { it.type.isWorkShift }
        ?: sorted.first()
}

private fun ScaleParseResult.periodTitle(): String {
    val start = periodStart ?: return "Escala processada"
    val end = periodEnd ?: return "Escala processada"
    val formatter = DateTimeFormatter.ofPattern("dd MMM", Locale.forLanguageTag("pt-BR"))
    return "${start.format(formatter)} - ${end.format(formatter)} ${end.year}"
}

private fun ScaleParseResult.periodRangeLabel(): String {
    val start = periodStart ?: return "Escala processada"
    val end = periodEnd ?: return "Escala processada"
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("pt-BR"))
    return "${start.format(formatter)} a ${end.format(formatter)}"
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
            ShiftType.MANHA -> "07:00" to "13:00"
            ShiftType.TARDE -> "13:00" to "19:00"
            ShiftType.NOITE -> "19:00" to "01:00"
            ShiftType.MADRUGADA -> "01:00" to "07:00"
            else -> null to null
        }
        ShiftDay(date = date, type = type, status = type.label, label = type.label, startTime = times.first, endTime = times.second, crossesMidnight = type == ShiftType.NOITE)
    }
}

@Composable
private fun DemoBadge() {
    Box(modifier = Modifier.clip(PremiumShapes.chip).background(SocPrimary.copy(alpha = 0.14f)).border(1.dp, SocPrimary.copy(alpha = 0.30f), PremiumShapes.chip).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text("Demonstração", style = MaterialTheme.typography.labelSmall, color = SocPrimary)
    }
}

@Composable
private fun RealBadge(text: String) {
    Box(modifier = Modifier.clip(PremiumShapes.chip).background(SocPrimary.copy(alpha = 0.14f)).border(1.dp, SocPrimary.copy(alpha = 0.30f), PremiumShapes.chip).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text(text.ifBlank { "Real" }, style = MaterialTheme.typography.labelSmall, color = SocPrimary)
    }
}
