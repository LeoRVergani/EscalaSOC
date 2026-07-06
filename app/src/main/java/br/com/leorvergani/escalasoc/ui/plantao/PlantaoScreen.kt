package br.com.leorvergani.escalasoc.ui.plantao

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.parser.PlantaoWorkbookParser
import br.com.leorvergani.escalasoc.data.demo.DemoUser
import br.com.leorvergani.escalasoc.data.schedule.ActiveScheduleGateway
import br.com.leorvergani.escalasoc.data.session.UserSession
import br.com.leorvergani.escalasoc.data.storage.PlantaoLocalStorage
import br.com.leorvergani.escalasoc.domain.model.PlantaoData
import br.com.leorvergani.escalasoc.domain.model.PlantaoShift
import br.com.leorvergani.escalasoc.domain.model.getActiveShifts
import br.com.leorvergani.escalasoc.domain.model.getNextShift
import br.com.leorvergani.escalasoc.domain.model.overlapsDay
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.theme.AlertCritical
import br.com.leorvergani.escalasoc.ui.theme.AlertWarning
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.SocOnBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocOutline
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocPurple
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated
import br.com.leorvergani.escalasoc.ui.theme.SocTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val plantaoMimeTypes = arrayOf(
    "application/vnd.ms-excel",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/octet-stream",
    "*/*"
)

private enum class PlantaoFeedbackType { SUCCESS, WARNING, ERROR }
private data class PlantaoFeedback(val type: PlantaoFeedbackType, val title: String, val message: String)

@Composable
fun PlantaoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storage = remember(context) { PlantaoLocalStorage(context.applicationContext) }
    val parser = remember { PlantaoWorkbookParser() }

    var plantaoData by remember { mutableStateOf(storage.load()) }
    var firebasePlantaoData by remember { mutableStateOf<PlantaoData?>(null) }
    var loading by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var refreshMessage by remember { mutableStateOf<String?>(null) }
    var feedback by remember { mutableStateOf<PlantaoFeedback?>(null) }
    var selectedDate by remember { mutableStateOf(pickInitialDate(plantaoData)) }
    var visibleMonth by remember { mutableStateOf(YearMonth.from(selectedDate)) }

    suspend fun refreshFromFirebase(showMessage: Boolean) {
        val userEmail = UserSession.userEmail
        val isDemoUser = DemoUser.entries.any { it.email.equals(userEmail, ignoreCase = true) }
        if (isDemoUser) {
            if (showMessage) refreshMessage = "Modo Demo não usa o Firebase."
            return
        }

        isRefreshing = true
        try {
            val loaded = ActiveScheduleGateway.loadActiveOnCall(teamId = "soc")
            firebasePlantaoData = loaded
            loaded?.let { data ->
                val initial = pickInitialDate(data)
                selectedDate = initial
                visibleMonth = YearMonth.from(initial)
            }
            if (showMessage) {
                refreshMessage = if (loaded != null) {
                    "Plantão atualizado"
                } else {
                    "Não foi possível atualizar. Mantendo dados locais."
                }
            }
        } finally {
            isRefreshing = false
        }
    }

    LaunchedEffect(Unit) { refreshFromFirebase(showMessage = false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        loading = true
        feedback = null
        scope.launch {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val result = withContext(Dispatchers.IO) { importPlantaoUri(context, uri, parser) }
            loading = false
            result.onSuccess { parsed ->
                storage.save(parsed)
                plantaoData = parsed
                val initial = pickInitialDate(parsed)
                selectedDate = initial
                visibleMonth = YearMonth.from(initial)
                feedback = if (parsed.warnings.isNotEmpty()) {
                    PlantaoFeedback(
                        PlantaoFeedbackType.WARNING,
                        "Plantão importado com avisos",
                        "${parsed.shifts.size} plantão(ões) encontrados. ${parsed.warnings.size} aviso(s)."
                    )
                } else {
                    PlantaoFeedback(
                        PlantaoFeedbackType.SUCCESS,
                        "Plantão importado",
                        "${parsed.shifts.size} plantão(ões) encontrados."
                    )
                }
            }.onFailure { error ->
                Log.e("EscalaSOCPlantao", "Falha ao importar plantão", error)
                feedback = PlantaoFeedback(
                    PlantaoFeedbackType.ERROR,
                    "Erro ao importar plantão",
                    error.message ?: "Não foi possível interpretar o relatório Plantão COSI."
                )
            }
        }
    }

    val effectivePlantaoData = firebasePlantaoData ?: plantaoData
    val activeShifts = getActiveShifts(effectivePlantaoData)
    val nextShift = getNextShift(effectivePlantaoData)
    val heroTitle = plantaoHeroTitle(effectivePlantaoData, activeShifts, nextShift)
    val selectedDayShifts = effectivePlantaoData?.shifts.orEmpty().filter { overlapsDay(it, selectedDate) }

    ScreenContainer {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = SocOnSurface)
            }
            Spacer(Modifier.width(4.dp))
            Text("Plantão COSI", style = MaterialTheme.typography.titleLarge, color = SocOnBackground, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = { scope.launch { refreshFromFirebase(showMessage = true) } },
                enabled = !isRefreshing
            ) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = "Atualizar plantão",
                    tint = SocOnSurface.copy(alpha = if (isRefreshing) 0.34f else 1f)
                )
            }
        }

        refreshMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = SocOnSurfaceVariant
            )
        }

        PlantaoHeroCard(
            title = heroTitle,
            data = effectivePlantaoData,
            heroShifts = if (activeShifts.isNotEmpty()) activeShifts else listOfNotNull(nextShift),
            active = activeShifts.isNotEmpty(),
            loading = loading,
            showImportButton = effectivePlantaoData == null,
            onImportClick = { filePickerLauncher.launch(plantaoMimeTypes) }
        )

        feedback?.let { PlantaoFeedbackBanner(it) }

        val data = effectivePlantaoData
        if (data == null) {
            PlantaoEmptyStateCard(loading = loading, onImportClick = { filePickerLauncher.launch(plantaoMimeTypes) })
        } else {
            PlantaoMonthHeader(
                visibleMonth = visibleMonth,
                onPrevious = { visibleMonth = visibleMonth.minusMonths(1) },
                onNext = { visibleMonth = visibleMonth.plusMonths(1) }
            )
            PlantaoCalendarGrid(
                yearMonth = visibleMonth,
                shifts = data.shifts,
                selectedDate = selectedDate,
                onDateClick = { selectedDate = it }
            )
            PlantaoDayDetailCard(selectedDate = selectedDate, shifts = selectedDayShifts)
            PlantaoReportLoadedCard(loading = loading, onImportClick = { filePickerLauncher.launch(plantaoMimeTypes) })
        }
    }
}

@Composable
private fun PlantaoHeroCard(
    title: String,
    data: PlantaoData?,
    heroShifts: List<PlantaoShift>,
    active: Boolean,
    loading: Boolean,
    showImportButton: Boolean,
    onImportClick: () -> Unit
) {
    val accent = when {
        active -> SocPrimary
        data != null && heroShifts.isNotEmpty() -> SocPurple
        else -> SocOnSurfaceVariant
    }

    SocCard(borderColor = accent.copy(alpha = 0.40f), containerColor = SocSurface.copy(alpha = 0.90f)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("PLANTÃO COSI", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                Text(title, style = MaterialTheme.typography.titleLarge, color = SocOnSurface, fontWeight = FontWeight.Black)
                Text(
                    text = if (data != null) {
                        "${data.shifts.size} plantão(ões) • ${data.startDateTime.toLocalDate().toBrDate()} a ${data.endDateTime.toLocalDate().toBrDate()}"
                    } else {
                        "Importe o relatório Plantão COSI para visualizar quem está de plantão."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SocOnSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(PremiumShapes.cardSmall)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Schedule, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }
        }

        if (heroShifts.isNotEmpty()) {
            heroShifts.forEach { shift ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PremiumShapes.cardSmall)
                        .background(SocSurfaceElevated.copy(alpha = 0.70f))
                        .padding(12.dp)
                ) {
                    Text(shift.plantonista, style = MaterialTheme.typography.titleSmall, color = SocOnSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(shift.formatRange(), style = MaterialTheme.typography.bodySmall, color = accent, fontWeight = FontWeight.SemiBold)
                    Text("${shift.durationHours.formatDuration()} de plantão", style = MaterialTheme.typography.labelSmall, color = SocOnSurfaceVariant)
                }
            }
        } else {
            Text("Nenhum plantão disponível no momento.", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
        }

        if (showImportButton) {
            Button(
                onClick = onImportClick,
                enabled = !loading,
                shape = PremiumShapes.button,
                colors = ButtonDefaults.buttonColors(containerColor = SocPrimary, contentColor = SocOnBackground)
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (loading) "Importando..." else "Importar relatório", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PlantaoFeedbackBanner(feedback: PlantaoFeedback) {
    val color = when (feedback.type) {
        PlantaoFeedbackType.SUCCESS -> SocTertiary
        PlantaoFeedbackType.WARNING -> AlertWarning
        PlantaoFeedbackType.ERROR -> AlertCritical
    }
    SocCard(borderColor = color.copy(alpha = 0.45f)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = if (feedback.type == PlantaoFeedbackType.ERROR) Icons.Default.Error else Icons.Default.Schedule,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(feedback.title, style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.Bold)
                Text(feedback.message, style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PlantaoEmptyStateCard(loading: Boolean, onImportClick: () -> Unit) {
    SocCard(borderColor = SocOutline.copy(alpha = 0.35f)) {
        Text("Nenhum plantão carregado", style = MaterialTheme.typography.titleMedium, color = SocOnSurface, fontWeight = FontWeight.Bold)
        Text(
            "Use o arquivo Relatorio-PlantaoCOSI.xls para liberar o calendário de plantão.",
            style = MaterialTheme.typography.bodySmall,
            color = SocOnSurfaceVariant
        )
        Button(
            onClick = onImportClick,
            enabled = !loading,
            shape = PremiumShapes.button,
            colors = ButtonDefaults.buttonColors(containerColor = SocPrimary, contentColor = SocOnBackground)
        ) {
            Text(if (loading) "Importando..." else "Importar relatório", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PlantaoMonthHeader(visibleMonth: YearMonth, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "Mês anterior", tint = SocOnSurface)
        }
        Text(
            text = visibleMonth.format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR")))
                .replaceFirstChar { it.uppercase(Locale.forLanguageTag("pt-BR")) },
            style = MaterialTheme.typography.titleMedium,
            color = SocOnBackground,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onNext) {
            Icon(Icons.Default.ChevronRight, contentDescription = "Próximo mês", tint = SocOnSurface)
        }
    }
}

@Composable
private fun PlantaoCalendarGrid(
    yearMonth: YearMonth,
    shifts: List<PlantaoShift>,
    selectedDate: LocalDate,
    onDateClick: (LocalDate) -> Unit
) {
    val weekHeaders = listOf("DOM", "SEG", "TER", "QUA", "QUI", "SEX", "SÁB")
    val firstDay = yearMonth.atDay(1)
    val startOffset = firstDay.dayOfWeek.value.rem(7)
    val daysInMonth = yearMonth.lengthOfMonth()
    val rows = (startOffset + daysInMonth + 6) / 7
    val today = LocalDate.now()

    SocCard(borderColor = SocOutline.copy(alpha = 0.30f)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            weekHeaders.forEach { header ->
                Text(
                    header,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = SocOnSurfaceVariant
                )
            }
        }
        repeat(rows) { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(7) { column ->
                    val dayNumber = row * 7 + column - startOffset + 1
                    val date = if (dayNumber in 1..daysInMonth) yearMonth.atDay(dayNumber) else null
                    if (date == null) {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val hasPlantao = shifts.any { overlapsDay(it, date) }
                        PlantaoDayCell(
                            date = date,
                            selected = date == selectedDate,
                            isToday = date == today,
                            hasPlantao = hasPlantao,
                            modifier = Modifier.weight(1f),
                            onClick = { onDateClick(date) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlantaoDayCell(
    date: LocalDate,
    selected: Boolean,
    isToday: Boolean,
    hasPlantao: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val background = when {
        selected -> SocPrimary
        isToday -> SocPrimary.copy(alpha = 0.16f)
        else -> androidx.compose.ui.graphics.Color.Transparent
    }
    val textColor = if (selected) SocOnBackground else SocOnSurface

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(CircleShape)
            .background(background)
            .then(if (!selected && isToday) Modifier.border(1.dp, SocPrimary.copy(alpha = 0.5f), CircleShape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.bodyMedium, color = textColor, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
            if (hasPlantao) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (selected) SocOnBackground else SocPurple)
                )
            }
        }
    }
}

@Composable
private fun PlantaoDayDetailCard(selectedDate: LocalDate, shifts: List<PlantaoShift>) {
    SocCard(borderColor = SocPrimary.copy(alpha = 0.25f)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Groups, contentDescription = null, tint = SocPrimary, modifier = Modifier.size(20.dp))
            Column {
                Text(
                    selectedDate.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.forLanguageTag("pt-BR")).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelSmall,
                    color = SocOnSurfaceVariant
                )
                Text(selectedDate.toBrDate(), style = MaterialTheme.typography.titleMedium, color = SocOnSurface, fontWeight = FontWeight.Bold)
            }
        }

        if (shifts.isEmpty()) {
            Text("Nenhum plantão registrado neste dia.", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
        } else {
            shifts.forEach { shift ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PremiumShapes.cardSmall)
                        .background(SocSurfaceElevated.copy(alpha = 0.60f))
                        .padding(10.dp)
                ) {
                    Text(shift.plantonista, style = MaterialTheme.typography.titleSmall, color = SocOnSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(shift.formatRange(), style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
                    Text("${shift.durationHours.formatDuration()} de plantão", style = MaterialTheme.typography.labelSmall, color = SocPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun PlantaoReportLoadedCard(loading: Boolean, onImportClick: () -> Unit) {
    SocCard(borderColor = SocOutline.copy(alpha = 0.30f)) {
        Text("Relatório carregado", style = MaterialTheme.typography.titleMedium, color = SocOnSurface, fontWeight = FontWeight.Bold)
        Text("Se quiser atualizar ou trocar o arquivo, importe outro relatório abaixo.", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
        Button(
            onClick = onImportClick,
            enabled = !loading,
            shape = PremiumShapes.button,
            colors = ButtonDefaults.buttonColors(containerColor = SocSurfaceElevated, contentColor = SocPrimary)
        ) {
            Text(if (loading) "Importando..." else "Importar outro relatório", fontWeight = FontWeight.Bold)
        }
    }
}

private fun pickInitialDate(data: PlantaoData?): LocalDate {
    val today = LocalDate.now()
    if (data == null) return today
    val start = data.startDateTime.toLocalDate()
    val end = data.endDateTime.toLocalDate()
    return if (!today.isBefore(start) && !today.isAfter(end)) today else start
}

private fun plantaoHeroTitle(data: PlantaoData?, active: List<PlantaoShift>, next: PlantaoShift?): String {
    if (data == null) return "Nenhum plantão carregado"
    if (active.isNotEmpty()) return "Plantão agora"
    if (next != null) return "Próximo plantão"
    return "Nenhum plantão encontrado"
}

private fun PlantaoShift.formatRange(): String {
    val sameDay = startDateTime.toLocalDate() == endDateTime.toLocalDate()
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    return if (sameDay) {
        "${startDateTime.format(timeFormatter)} → ${endDateTime.format(timeFormatter)}"
    } else {
        val fullFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
        "${startDateTime.format(fullFormatter)} → ${endDateTime.format(fullFormatter)}"
    }
}

private fun Double.formatDuration(): String {
    val fullHours = toInt()
    val minutes = Math.round((this - fullHours) * 60).toInt()
    return if (minutes == 0) "${fullHours}h" else "${fullHours}h${minutes.toString().padStart(2, '0')}"
}

private fun LocalDate.toBrDate(): String = format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

private fun importPlantaoUri(context: Context, uri: Uri, parser: PlantaoWorkbookParser): Result<PlantaoData> {
    return runCatching {
        val displayName = context.contentResolver.queryDisplayName(uri)
        val cacheDir = File(context.cacheDir, "plantao-import").apply { mkdirs() }
        val tempFile = File(cacheDir, "plantao_importado.tmp")
        if (tempFile.exists()) tempFile.delete()

        val copiedBytes = context.contentResolver.openInputStream(uri)?.use { input ->
            tempFile.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Não foi possível ler o arquivo selecionado.")

        if (copiedBytes <= 0L) {
            tempFile.delete()
            throw IllegalStateException("Arquivo selecionado está vazio.")
        }

        val extension = displayName?.substringAfterLast('.', "")?.lowercase(Locale.ROOT)?.takeIf { it in setOf("xls", "xlsx") }
            ?: tempFile.detectWorkbookExtensionBySignature()
            ?: run {
                tempFile.delete()
                throw IllegalArgumentException("Selecione um arquivo .xls ou .xlsx do relatório Plantão COSI.")
            }

        val finalFile = File(cacheDir, "plantao_importado.$extension")
        if (finalFile.exists()) finalFile.delete()
        tempFile.renameTo(finalFile)

        parser.parse(
            file = finalFile,
            extension = extension,
            source = "Plantão COSI: ${displayName ?: finalFile.name}"
        )
    }
}

private fun File.detectWorkbookExtensionBySignature(): String? {
    val header = inputStream().use { input -> ByteArray(8).also { input.read(it) } }
    return when {
        header.contentEquals(byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte(), 0xA1.toByte(), 0xB1.toByte(), 0x1A, 0xE1.toByte())) -> "xls"
        header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() -> "xlsx"
        else -> null
    }
}

private fun android.content.ContentResolver.queryDisplayName(uri: Uri): String? {
    return query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            nameIndex.takeIf { it >= 0 }?.let(cursor::getString)
        } else null
    }
}
