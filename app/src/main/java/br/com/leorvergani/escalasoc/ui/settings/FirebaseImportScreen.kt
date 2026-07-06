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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import br.com.leorvergani.escalasoc.data.schedule.FirestoreOnCallRepository
import br.com.leorvergani.escalasoc.data.schedule.FirestoreScheduleRepository
import br.com.leorvergani.escalasoc.data.schedule.ImportJob
import br.com.leorvergani.escalasoc.data.schedule.ImportJobStatus
import br.com.leorvergani.escalasoc.data.schedule.OnCallPeriod
import br.com.leorvergani.escalasoc.data.schedule.SchedulePeriod
import br.com.leorvergani.escalasoc.data.schedule.SchedulePublishService
import br.com.leorvergani.escalasoc.data.schedule.SourceFileType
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
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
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
    val items: List<ImportJobListItem> = emptyList(),
    val errorMessage: String? = null,
    val actionMessage: ActionMessage? = null
)

private data class ImportJobListItem(
    val job: ImportJob,
    val schedulePeriod: SchedulePeriod? = null,
    val onCallPeriod: OnCallPeriod? = null
)

private data class ImportPeriodSummary(
    val periodId: String,
    val name: String,
    val startDate: String,
    val endDate: String,
    val active: Boolean
)

private data class ActionMessage(
    val text: String,
    val isError: Boolean = false
)

private enum class ImportPeriodActionType {
    PublishSchedule,
    PublishOnCall,
    DeactivateSchedule,
    DeactivateOnCall
}

private data class ImportPeriodAction(
    val type: ImportPeriodActionType,
    val periodId: String,
    val periodName: String
)

@Composable
fun FirebaseImportScreen(onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember(context) { FileImportRepository(context.applicationContext) }
    val writer = remember { ScheduleImportPreviewWriter() }
    val importJobRepository = remember { FirestoreImportJobRepository() }
    val scheduleRepository = remember { FirestoreScheduleRepository() }
    val onCallRepository = remember { FirestoreOnCallRepository() }
    val publishService = remember { SchedulePublishService() }
    val adminState = remember(context) { AdminStateStorage(context.applicationContext) }
    val adminEmail = adminState.adminEmail.orEmpty()

    var scheduleState by remember { mutableStateOf(FirebaseImportState.Idle) }
    var onCallState by remember { mutableStateOf(FirebaseImportState.Idle) }
    var scheduleResult by remember { mutableStateOf<ScheduleImportUiResult?>(null) }
    var onCallResult by remember { mutableStateOf<OnCallImportUiResult?>(null) }
    var jobsState by remember { mutableStateOf(ImportJobsUiState(loading = true)) }
    var pendingAction by remember { mutableStateOf<ImportPeriodAction?>(null) }
    var actionInProgress by remember { mutableStateOf(false) }

    fun loadImportJobs(actionMessage: ActionMessage? = null) {
        jobsState = jobsState.copy(loading = true, errorMessage = null, actionMessage = actionMessage)
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val jobs = importJobRepository.listImportJobs(TeamId).getOrThrow()
                    val schedulePeriods = scheduleRepository.listSchedulePeriods(TeamId).getOrThrow()
                    val onCallPeriods = onCallRepository.listOnCallPeriods(TeamId).getOrThrow()

                    jobs.map { job ->
                        val sourceFileId = job.sourceFileId?.takeIf { it.isNotBlank() }
                        ImportJobListItem(
                            job = job,
                            schedulePeriod = sourceFileId?.let { id ->
                                schedulePeriods.firstOrNull { it.sourceFileId == id }
                            },
                            onCallPeriod = sourceFileId?.let { id ->
                                onCallPeriods.firstOrNull { it.sourceFileId == id }
                            }
                        )
                    }
                }
            }
            jobsState = result.fold(
                onSuccess = { ImportJobsUiState(items = it, actionMessage = actionMessage) },
                onFailure = {
                    ImportJobsUiState(
                        errorMessage = it.message ?: "Não foi possível carregar as importações.",
                        actionMessage = actionMessage
                    )
                }
            )
        }
    }

    fun runPeriodAction(action: ImportPeriodAction) {
        if (actionInProgress) return

        actionInProgress = true
        jobsState = jobsState.copy(actionMessage = null, errorMessage = null)
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                when (action.type) {
                    ImportPeriodActionType.PublishSchedule ->
                        publishService.publishSchedulePeriod(TeamId, action.periodId, adminEmail)
                    ImportPeriodActionType.PublishOnCall ->
                        publishService.publishOnCallPeriod(TeamId, action.periodId, adminEmail)
                    ImportPeriodActionType.DeactivateSchedule ->
                        publishService.deactivateSchedulePeriod(TeamId, action.periodId)
                    ImportPeriodActionType.DeactivateOnCall ->
                        publishService.deactivateOnCallPeriod(TeamId, action.periodId)
                }
            }

            actionInProgress = false
            pendingAction = null
            val message = result.fold(
                onSuccess = { ActionMessage(action.successMessage()) },
                onFailure = { error ->
                    ActionMessage(
                        text = error.message ?: "Não foi possível concluir a ação.",
                        isError = true
                    )
                }
            )
            loadImportJobs(message)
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

        ImportJobsSection(
            state = jobsState,
            actionInProgress = actionInProgress,
            onActionClick = { pendingAction = it }
        )
    }

    pendingAction?.let { action ->
        PublishConfirmationDialog(
            action = action,
            inProgress = actionInProgress,
            onConfirm = { runPeriodAction(action) },
            onDismiss = {
                if (!actionInProgress) pendingAction = null
            }
        )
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
private fun ImportJobsSection(
    state: ImportJobsUiState,
    actionInProgress: Boolean,
    onActionClick: (ImportPeriodAction) -> Unit
) {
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
        state.actionMessage?.let { message ->
            Text(
                message.text,
                color = if (message.isError) AlertCritical else ShiftFolga,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
        }
        when {
            state.errorMessage != null -> Text(state.errorMessage, color = AlertWarning, style = MaterialTheme.typography.bodySmall)
            state.items.isEmpty() -> Text("Nenhuma importação encontrada.", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.items.forEach { item ->
                    ImportJobItem(
                        item = item,
                        actionInProgress = actionInProgress,
                        onActionClick = onActionClick
                    )
                }
            }
        }
    }
}

@Composable
private fun ImportJobItem(
    item: ImportJobListItem,
    actionInProgress: Boolean,
    onActionClick: (ImportPeriodAction) -> Unit
) {
    val job = item.job
    val period = item.periodForJob()
    val action = item.availableAction()

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            "${job.importType.displayName()} · ${job.status} · ${job.startedAt}",
            color = SocOnSurface,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        SummaryLine("Arquivo", job.sourceFileId ?: "Não informado")
        SummaryLine("Período", period?.let { "${it.name} (${it.startDate} - ${it.endDate})" } ?: "Não encontrado")
        SummaryLine("Assignments", job.createdAssignmentsCount.toString())
        SummaryLine("Firebase", period?.let { if (it.active) "active = true" else "active = false" } ?: "sem período correlacionado")
        Diagnostics("Warnings", job.warnings, AlertWarning)
        Diagnostics("Errors", job.errors, AlertCritical)
        action?.let {
            TextButton(
                enabled = !actionInProgress,
                onClick = { onActionClick(it) }
            ) {
                Text(it.buttonLabel(), color = SocPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PublishConfirmationDialog(
    action: ImportPeriodAction,
    inProgress: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SocSurface,
        titleContentColor = SocOnSurface,
        textContentColor = SocOnSurfaceVariant,
        title = {
            Text(action.dialogTitle(), style = MaterialTheme.typography.titleLarge, color = SocOnSurface)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    action.dialogMessage(),
                    color = SocOnSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
                SummaryLine("Período", action.periodName)
                if (inProgress) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SocPrimary, strokeWidth = 2.dp)
                        Text("Processando...", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !inProgress,
                colors = ButtonDefaults.buttonColors(containerColor = SocPrimary)
            ) {
                Text(if (inProgress) "Processando..." else action.confirmLabel())
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !inProgress) {
                Text("Cancelar", color = SocPrimary)
            }
        }
    )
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

private fun ImportJobListItem.periodForJob(): ImportPeriodSummary? = when (job.importType) {
    SourceFileType.SCALE -> schedulePeriod?.toImportPeriodSummary()
    SourceFileType.ON_CALL -> onCallPeriod?.toImportPeriodSummary()
    SourceFileType.MEMBERS,
    SourceFileType.OTHER -> null
}

private fun SchedulePeriod.toImportPeriodSummary() = ImportPeriodSummary(
    periodId = periodId,
    name = name,
    startDate = startDate.toString(),
    endDate = endDate.toString(),
    active = active
)

private fun OnCallPeriod.toImportPeriodSummary() = ImportPeriodSummary(
    periodId = periodId,
    name = name,
    startDate = startDate.toString(),
    endDate = endDate.toString(),
    active = active
)

private fun ImportJobListItem.availableAction(): ImportPeriodAction? {
    val period = periodForJob() ?: return null
    return when {
        period.active && job.importType == SourceFileType.SCALE -> ImportPeriodAction(
            type = ImportPeriodActionType.DeactivateSchedule,
            periodId = period.periodId,
            periodName = period.name
        )
        period.active && job.importType == SourceFileType.ON_CALL -> ImportPeriodAction(
            type = ImportPeriodActionType.DeactivateOnCall,
            periodId = period.periodId,
            periodName = period.name
        )
        job.status == ImportJobStatus.PREVIEW_READY &&
            !period.active &&
            job.importType == SourceFileType.SCALE -> ImportPeriodAction(
                type = ImportPeriodActionType.PublishSchedule,
                periodId = period.periodId,
                periodName = period.name
            )
        job.status == ImportJobStatus.PREVIEW_READY &&
            !period.active &&
            job.importType == SourceFileType.ON_CALL -> ImportPeriodAction(
                type = ImportPeriodActionType.PublishOnCall,
                periodId = period.periodId,
                periodName = period.name
            )
        else -> null
    }
}

private fun SourceFileType.displayName() = when (this) {
    SourceFileType.SCALE -> "Escala"
    SourceFileType.ON_CALL -> "Plantão"
    SourceFileType.MEMBERS -> "Membros"
    SourceFileType.OTHER -> "Outro"
}

private fun ImportPeriodAction.buttonLabel() = when (type) {
    ImportPeriodActionType.PublishSchedule -> "Publicar escala"
    ImportPeriodActionType.PublishOnCall -> "Publicar plantão"
    ImportPeriodActionType.DeactivateSchedule,
    ImportPeriodActionType.DeactivateOnCall -> "Desativar período"
}

private fun ImportPeriodAction.dialogTitle() = when (type) {
    ImportPeriodActionType.PublishSchedule -> "Publicar escala"
    ImportPeriodActionType.PublishOnCall -> "Publicar plantão"
    ImportPeriodActionType.DeactivateSchedule,
    ImportPeriodActionType.DeactivateOnCall -> "Desativar período"
}

private fun ImportPeriodAction.dialogMessage() = when (type) {
    ImportPeriodActionType.PublishSchedule ->
        "Publicar esta escala como ativa para o time SOC? Isso fará o app dos usuários passar a usar esta escala pelo Firebase."
    ImportPeriodActionType.PublishOnCall ->
        "Publicar este plantão como ativo para o time SOC?"
    ImportPeriodActionType.DeactivateSchedule,
    ImportPeriodActionType.DeactivateOnCall ->
        "Desativar este período? O app volta a usar o fallback local para os usuários."
}

private fun ImportPeriodAction.confirmLabel() = when (type) {
    ImportPeriodActionType.PublishSchedule -> "Publicar escala"
    ImportPeriodActionType.PublishOnCall -> "Publicar plantão"
    ImportPeriodActionType.DeactivateSchedule,
    ImportPeriodActionType.DeactivateOnCall -> "Desativar"
}

private fun ImportPeriodAction.successMessage() = when (type) {
    ImportPeriodActionType.PublishSchedule -> "Escala publicada."
    ImportPeriodActionType.PublishOnCall -> "Plantão publicado."
    ImportPeriodActionType.DeactivateSchedule,
    ImportPeriodActionType.DeactivateOnCall -> "Período desativado."
}
