package br.com.leorvergani.escalasoc.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.admin.AdminStateStorage
import br.com.leorvergani.escalasoc.data.importer.FileImportRepository
import br.com.leorvergani.escalasoc.data.importer.ImportResult
import br.com.leorvergani.escalasoc.data.schedule.FirestoreImportJobRepository
import br.com.leorvergani.escalasoc.data.schedule.ImportJob
import br.com.leorvergani.escalasoc.data.schedule.importer.OnCallImportConverter
import br.com.leorvergani.escalasoc.data.schedule.importer.OnCallImportPreview
import br.com.leorvergani.escalasoc.data.schedule.importer.ScheduleImportConverter
import br.com.leorvergani.escalasoc.data.schedule.importer.ScheduleImportPreview
import br.com.leorvergani.escalasoc.data.schedule.importer.ScheduleImportPreviewWriter
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.theme.AlertCritical
import br.com.leorvergani.escalasoc.ui.theme.AlertWarning
import br.com.leorvergani.escalasoc.ui.theme.ShiftFolga
import br.com.leorvergani.escalasoc.ui.theme.SocOnBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TeamId = "soc"
private const val TeamName = "SOC"

private val firebaseImportMimeTypes = arrayOf(
    "application/vnd.ms-excel",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/octet-stream",
    "*/*"
)

private enum class FirebaseImportState {
    Idle,
    Loading,
    Success,
    Error
}

private data class ScheduleImportUiResult(
    val fileName: String,
    val preview: ScheduleImportPreview?,
    val job: ImportJob?,
    val errorMessage: String?
)

private data class OnCallImportUiResult(
    val fileName: String,
    val preview: OnCallImportPreview?,
    val job: ImportJob?,
    val errorMessage: String?
)

private data class ImportJobsUiState(
    val loading: Boolean = false,
    val jobs: List<ImportJob> = emptyList(),
    val errorMessage: String? = null
)

@Composable
fun FirebaseImportScreen(onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember(context) { FileImportRepository(context.applicationContext) }
    val writer = remember { ScheduleImportPreviewWriter() }
    val importJobRepository = remember { FirestoreImportJobRepository() }
    val adminState = remember(context) { AdminStateStorage(context.applicationContext) }
    val adminEmail = adminState.adminEmail.orEmpty()

    var scheduleState by remember { mutableStateOf(FirebaseImportState.Idle) }
    var onCallState by remember { mutableStateOf(FirebaseImportState.Idle) }
    var scheduleResult by remember { mutableStateOf<ScheduleImportUiResult?>(null) }
    var onCallResult by remember { mutableStateOf<OnCallImportUiResult?>(null) }
    var jobsState by remember { mutableStateOf(ImportJobsUiState(loading = true)) }

    fun loadImportJobs() {
        jobsState = jobsState.copy(loading = true, errorMessage = null)
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                importJobRepository.listImportJobs(TeamId)
            }
            jobsState = result.fold(
                onSuccess = { ImportJobsUiState(jobs = it) },
                onFailure = {
                    ImportJobsUiState(
                        errorMessage = it.message ?: "Não foi possível carregar as importações."
                    )
                }
            )
        }
    }

    fun importSchedule(uri: Uri) {
        scheduleState = FirebaseImportState.Loading
        scheduleResult = null
        scope.launch {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val result = withContext(Dispatchers.IO) {
                when (val imported = repository.importLocalFile(uri)) {
                    is ImportResult.Failure -> ScheduleImportUiResult(
                        fileName = "",
                        preview = null,
                        job = null,
                        errorMessage = imported.message
                    )
                    is ImportResult.Success -> runCatching {
                        val preview = ScheduleImportConverter().convert(
                            file = File(imported.file.cachePath),
                            fileName = imported.file.fileName,
                            extension = imported.file.extension,
                            teamId = TeamId,
                            teamName = TeamName
                        )
                        val jobResult = writer.saveSchedulePreview(preview, importedBy = adminEmail)
                        ScheduleImportUiResult(
                            fileName = imported.file.fileName,
                            preview = preview,
                            job = jobResult.getOrNull(),
                            errorMessage = jobResult.exceptionOrNull()?.message
                        )
                    }.getOrElse { error ->
                        ScheduleImportUiResult(
                            fileName = imported.file.fileName,
                            preview = null,
                            job = null,
                            errorMessage = error.message ?: "Falha ao importar escala para o Firebase."
                        )
                    }
                }
            }
            scheduleResult = result
            scheduleState = if (result.job != null) FirebaseImportState.Success else FirebaseImportState.Error
            if (result.job != null) loadImportJobs()
        }
    }

    fun importOnCall(uri: Uri) {
        onCallState = FirebaseImportState.Loading
        onCallResult = null
        scope.launch {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val result = withContext(Dispatchers.IO) {
                when (val imported = repository.importLocalFile(uri)) {
                    is ImportResult.Failure -> OnCallImportUiResult(
                        fileName = "",
                        preview = null,
                        job = null,
                        errorMessage = imported.message
                    )
                    is ImportResult.Success -> runCatching {
                        val preview = OnCallImportConverter().convert(
                            file = File(imported.file.cachePath),
                            extension = imported.file.extension,
                            sourceFileName = imported.file.fileName,
                            teamId = TeamId,
                            teamName = TeamName
                        )
                        val jobResult = writer.saveOnCallPreview(preview, importedBy = adminEmail)
                        OnCallImportUiResult(
                            fileName = imported.file.fileName,
                            preview = preview,
                            job = jobResult.getOrNull(),
                            errorMessage = jobResult.exceptionOrNull()?.message
                        )
                    }.getOrElse { error ->
                        OnCallImportUiResult(
                            fileName = imported.file.fileName,
                            preview = null,
                            job = null,
                            errorMessage = error.message ?: "Falha ao importar plantão para o Firebase."
                        )
                    }
                }
            }
            onCallResult = result
            onCallState = if (result.job != null) FirebaseImportState.Success else FirebaseImportState.Error
            if (result.job != null) loadImportJobs()
        }
    }

    val schedulePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) importSchedule(uri)
    }

    val onCallPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) importOnCall(uri)
    }

    LaunchedEffect(Unit) {
        loadImportJobs()
    }

    ScreenContainer {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = SocOnSurface)
            }
            Spacer(Modifier.width(4.dp))
            Text(
                "Importação Firebase",
                style = MaterialTheme.typography.titleLarge,
                color = SocOnBackground,
                fontWeight = FontWeight.Bold
            )
        }

        SocCard(borderColor = AlertWarning.copy(alpha = 0.45f), containerColor = SocSurfaceElevated) {
            Text("Ferramenta de teste ADM", color = AlertWarning, style = MaterialTheme.typography.titleMedium)
            Text(
                "Grava a escala/plantão como rascunho no Firestore (active = false). Não publica nem substitui a escala em uso.",
                color = SocOnSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }

        FirebaseScheduleSection(
            state = scheduleState,
            result = scheduleResult,
            onChooseFile = { schedulePickerLauncher.launch(firebaseImportMimeTypes) }
        )

        FirebaseOnCallSection(
            state = onCallState,
            result = onCallResult,
            onChooseFile = { onCallPickerLauncher.launch(firebaseImportMimeTypes) }
        )

        ImportJobsSection(state = jobsState)
    }
}

@Composable
private fun FirebaseScheduleSection(
    state: FirebaseImportState,
    result: ScheduleImportUiResult?,
    onChooseFile: () -> Unit
) {
    SocCard(borderColor = sectionBorderColor(state)) {
        SectionTitle("Escala", state)
        TextButton(enabled = state != FirebaseImportState.Loading, onClick = onChooseFile) {
            Icon(Icons.Default.UploadFile, contentDescription = null, tint = buttonColor(state), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Selecionar planilha de escala (.xls)", color = buttonColor(state), fontWeight = FontWeight.Bold)
        }
        result?.let { ScheduleResultSummary(it) }
    }
}

@Composable
private fun FirebaseOnCallSection(
    state: FirebaseImportState,
    result: OnCallImportUiResult?,
    onChooseFile: () -> Unit
) {
    SocCard(borderColor = sectionBorderColor(state)) {
        SectionTitle("Plantão", state)
        TextButton(enabled = state != FirebaseImportState.Loading, onClick = onChooseFile) {
            Icon(Icons.Default.UploadFile, contentDescription = null, tint = buttonColor(state), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Selecionar planilha de plantão (.xls)", color = buttonColor(state), fontWeight = FontWeight.Bold)
        }
        result?.let { OnCallResultSummary(it) }
    }
}

@Composable
private fun SectionTitle(title: String, state: FirebaseImportState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = SocOnSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (state == FirebaseImportState.Loading) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = SocPrimary, strokeWidth = 2.dp)
        }
    }
}

@Composable
private fun ScheduleResultSummary(result: ScheduleImportUiResult) {
    Spacer(Modifier.height(8.dp))
    if (result.fileName.isNotBlank()) SummaryLine("Arquivo", result.fileName)
    result.preview?.let { preview ->
        SummaryLine("Período", preview.period?.let { "${it.name} (${it.startDate} - ${it.endDate})" } ?: "Não identificado")
        SummaryLine("Membros", preview.members.size.toString())
        SummaryLine("Assignments", preview.assignments.size.toString())
        Diagnostics("Warnings", preview.warnings, AlertWarning)
        Diagnostics("Errors", preview.errors, AlertCritical)
    }
    result.job?.let { job ->
        SummaryLine("Job", job.status.name)
        Text("Período gravado como rascunho (active = false)", color = ShiftFolga, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
    result.errorMessage?.takeIf { it.isNotBlank() }?.let { message ->
        Text(message, color = AlertCritical, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun OnCallResultSummary(result: OnCallImportUiResult) {
    Spacer(Modifier.height(8.dp))
    if (result.fileName.isNotBlank()) SummaryLine("Arquivo", result.fileName)
    result.preview?.let { preview ->
        SummaryLine("Período", preview.period?.let { "${it.name} (${it.startDate} - ${it.endDate})" } ?: "Não identificado")
        SummaryLine("Assignments", preview.assignments.size.toString())
        Diagnostics("Warnings", preview.warnings, AlertWarning)
        Diagnostics("Errors", preview.errors, AlertCritical)
    }
    result.job?.let { job ->
        SummaryLine("Job", job.status.name)
        Text("Período gravado como rascunho (active = false)", color = ShiftFolga, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
    result.errorMessage?.takeIf { it.isNotBlank() }?.let { message ->
        Text(message, color = AlertCritical, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ImportJobsSection(state: ImportJobsUiState) {
    SocCard(borderColor = SocPrimary.copy(alpha = 0.25f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Últimas importações do time SOC",
                color = SocOnSurface,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (state.loading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SocPrimary, strokeWidth = 2.dp)
            }
        }
        when {
            state.errorMessage != null -> Text(state.errorMessage, color = AlertWarning, style = MaterialTheme.typography.bodySmall)
            state.jobs.isEmpty() -> Text("Nenhuma importação encontrada.", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            else -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                state.jobs.forEach { job ->
                    Text(
                        "${job.importType} · ${job.status} · ${job.createdAssignmentsCount} assignments · ${job.startedAt}",
                        color = SocOnSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Text(
        "$label: $value",
        color = SocOnSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun Diagnostics(title: String, messages: List<String>, color: androidx.compose.ui.graphics.Color) {
    if (messages.isEmpty()) return
    Text(title, color = color, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    messages.forEach { message ->
        Text(message, color = color, style = MaterialTheme.typography.bodySmall)
    }
}

private fun sectionBorderColor(state: FirebaseImportState) = when (state) {
    FirebaseImportState.Success -> ShiftFolga.copy(alpha = 0.45f)
    FirebaseImportState.Error -> AlertCritical.copy(alpha = 0.45f)
    else -> SocPrimary.copy(alpha = 0.25f)
}

private fun buttonColor(state: FirebaseImportState) =
    if (state == FirebaseImportState.Loading) SocOnSurfaceVariant else SocPrimary
