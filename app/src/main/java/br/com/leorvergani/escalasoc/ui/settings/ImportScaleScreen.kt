package br.com.leorvergani.escalasoc.ui.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.cloud.DropboxScaleRepository
import br.com.leorvergani.escalasoc.data.importer.FileImportRepository
import br.com.leorvergani.escalasoc.data.importer.ImportResult
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.data.parser.ScaleWorkbookParser
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import br.com.leorvergani.escalasoc.data.session.ScaleSessionCoordinator
import br.com.leorvergani.escalasoc.data.session.validCollaborators
import br.com.leorvergani.escalasoc.ui.components.PremiumHeader
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.components.SuccessStatusPill
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.AlertCritical
import br.com.leorvergani.escalasoc.ui.theme.AlertWarning
import br.com.leorvergani.escalasoc.ui.theme.ShiftFolga
import br.com.leorvergani.escalasoc.ui.theme.SocOnBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val scaleMimeTypes = arrayOf(
    "application/vnd.ms-excel",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/octet-stream",
    "*/*"
)

@Composable
fun ImportScaleScreen(onOpenPlantao: () -> Unit = {}, onBack: (() -> Unit)? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember(context) { FileImportRepository(context.applicationContext) }
    val scaleParser = remember { ScaleWorkbookParser() }
    val coordinator = remember(context) { ScaleSessionCoordinator(context) }
    var localState by rememberSaveable { mutableStateOf(if (ScaleSession.lastParseResult != null) LocalImportState.Success.name else LocalImportState.Idle.name) }
    var fileName by rememberSaveable { mutableStateOf(ScaleSession.originalFileName.orEmpty()) }
    var fileSize by rememberSaveable { mutableStateOf(ScaleSession.fileSizeBytes ?: 0L) }
    var cachePath by rememberSaveable { mutableStateOf(ScaleSession.persistedFilePath ?: ScaleSession.cachePath.orEmpty()) }
    var errorMessage by rememberSaveable { mutableStateOf("") }
    var selectedTechnician by rememberSaveable { mutableStateOf(ScaleSession.selectedCollaborator.orEmpty()) }
    var fileExtension by rememberSaveable { mutableStateOf(ScaleSession.fileExtension.orEmpty()) }
    var parseResult by remember { mutableStateOf<ScaleParseResult?>(ScaleSession.lastParseResult) }

    fun importSelectedUri(
        uri: Uri,
        successMessage: String? = null,
        showLocalError: Boolean = true,
        onSuccessMessage: ((String) -> Unit)? = null
    ) {
        if (showLocalError) localState = LocalImportState.Loading.name
        errorMessage = ""
        val preferredCollaborator = ScaleSession.selectedCollaborator ?: selectedTechnician.takeIf { it.isNotBlank() }
        parseResult = null
        scope.launch {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            when (val result = repository.importLocalFile(uri)) {
                is ImportResult.Success -> {
                    fileName = result.file.fileName
                    fileSize = result.file.sizeBytes
                    cachePath = result.file.cachePath
                    fileExtension = result.file.extension
                    val parsed = runCatching {
                        scaleParser.parse(
                            file = File(result.file.cachePath),
                            fileName = result.file.fileName,
                            extension = result.file.extension,
                            selectedCollaborator = preferredCollaborator
                        )
                    }.onFailure { error ->
                        Log.e("EscalaSOCImport", "Exceção completa do parser para ${result.file.fileName}", error)
                    }.getOrElse {
                        val message = "Falha ao ler arquivo selecionado: ${result.file.fileName} (${result.file.sizeBytes} bytes). Verifique o Logcat: EscalaSOCImport."
                        if (showLocalError) {
                            errorMessage = message
                            localState = LocalImportState.Error.name
                        }
                        onSuccessMessage?.invoke(message)
                        return@launch
                    }
                    selectedTechnician = parsed.selectedCollaborator.orEmpty()
                    val saved = coordinator.saveImportedScale(
                        sourceUri = uri,
                        result = parsed,
                        originalFileName = result.file.fileName,
                        extension = result.file.extension
                    )
                    if (saved == null) {
                        val detail = (parsed.errors + parsed.warnings).joinToString("; ")
                            .ifBlank { "colaborador ou período não identificado" }
                        val message = "Não foi possível validar a escala selecionada ($detail). A escala anterior foi mantida."
                        parseResult = parsed
                        if (showLocalError) {
                            errorMessage = message
                            localState = LocalImportState.Error.name
                        }
                        onSuccessMessage?.invoke(message)
                        return@launch
                    }
                    Log.d(
                        "EscalaSOCImport",
                        "Arquivo persistido filesDirPath=${saved.persistedFilePath} size=${saved.sizeBytes} originalFileName=${saved.originalFileName}"
                    )
                    parseResult = ScaleSession.lastParseResult ?: parsed
                    cachePath = saved.persistedFilePath
                    localState = LocalImportState.Success.name
                    errorMessage = ""
                    onSuccessMessage?.invoke(successMessage ?: "Escala importada com sucesso.")
                }
                is ImportResult.Failure -> {
                    if (showLocalError) {
                        errorMessage = result.message
                        localState = LocalImportState.Error.name
                    }
                    onSuccessMessage?.invoke(result.message)
                }
            }
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) importSelectedUri(uri)
    }

    var oneDriveMessage by rememberSaveable { mutableStateOf("") }
    val oneDriveFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            importSelectedUri(
                uri = uri,
                successMessage = "Escala importada pelo seletor de arquivos com sucesso.",
                showLocalError = false,
                onSuccessMessage = { oneDriveMessage = it }
            )
        }
    }

    ScreenContainer(contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 112.dp)) {
        PremiumHeader(onOpenPlantao = onOpenPlantao)

        if (onBack != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = SocOnSurface
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text("Voltar ao Perfil", style = MaterialTheme.typography.labelLarge, color = SocOnSurfaceVariant)
            }
        }

        Text(
                text = "Importar escala",
                style = MaterialTheme.typography.titleLarge,
                color = SocOnBackground,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Escolha a origem do arquivo da escala que deseja analisar.",
                style = MaterialTheme.typography.bodyMedium,
                color = SocOnSurfaceVariant
            )

            Spacer(Modifier.height(14.dp))
            LocalFileCard(
                state = LocalImportState.valueOf(localState),
                fileName = fileName,
                fileSizeBytes = fileSize,
                cachePath = cachePath,
                errorMessage = errorMessage,
                onClick = { filePickerLauncher.launch(scaleMimeTypes) }
            )

            parseResult?.let { result ->
                Spacer(Modifier.height(16.dp))
                ScaleSummaryCard(result = result)

                if (result.validCollaborators().isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    IdentifiedCollaboratorCard()
                }
            }

            Spacer(Modifier.height(16.dp))
            CloudFileCard(
                coordinator = coordinator,
                manualImportMessage = oneDriveMessage,
                onChooseFile = {
                    oneDriveMessage = ""
                    oneDriveFilePickerLauncher.launch(scaleMimeTypes)
                },
                onDownloaded = { downloaded ->
                    parseResult = downloaded
                    localState = LocalImportState.Success.name
                    errorMessage = ""
                    oneDriveMessage = ""
                    fileName = ScaleSession.originalFileName ?: downloaded.fileName
                    fileSize = ScaleSession.fileSizeBytes ?: 0L
                    cachePath = ScaleSession.persistedFilePath.orEmpty()
                    fileExtension = ScaleSession.fileExtension.orEmpty()
                    selectedTechnician = downloaded.selectedCollaborator.orEmpty()
                }
            )
    }
}

@Composable
private fun IdentifiedCollaboratorCard() {
    val collaborator = ScaleSession.selectedCollaborator?.takeIf { it.isNotBlank() }

    SocCard(borderColor = SocPrimary.copy(alpha = 0.25f), containerColor = SocSurfaceElevated.copy(alpha = 0.88f)) {
        Text("Identidade da escala", style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
        if (collaborator == null) {
            Text(
                "Não encontramos sua escala para esta conta. Verifique se seu usuário está cadastrado no time SOC.",
                style = MaterialTheme.typography.bodySmall,
                color = AlertCritical,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            Text(
                "Colaborador identificado: $collaborator",
                style = MaterialTheme.typography.bodySmall,
                color = SocOnSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LocalFileCard(
    state: LocalImportState,
    fileName: String,
    fileSizeBytes: Long,
    cachePath: String,
    errorMessage: String,
    onClick: () -> Unit
) {
    val accent = when (state) {
        LocalImportState.Success -> ShiftFolga
        LocalImportState.Error -> AlertCritical
        else -> SocPrimary
    }

    Surface(
        onClick = onClick,
        enabled = state != LocalImportState.Loading,
        shape = PremiumShapes.cardMedium,
        color = Color.Transparent,
        border = BorderStroke(1.dp, accent.copy(alpha = if (state == LocalImportState.Idle) 0.35f else 0.50f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            SocSurface.copy(alpha = 0.96f),
                            SocSurfaceElevated.copy(alpha = 0.90f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state == LocalImportState.Error) Icons.Default.Error else Icons.Outlined.FolderOpen,
                        contentDescription = null,
                        tint = accent
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Arquivo local", style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
                    Spacer(Modifier.height(6.dp))
                    when (state) {
                        LocalImportState.Idle -> {
                            Text("Selecionar arquivo XLS/XLSX", style = MaterialTheme.typography.titleSmall, color = SocOnSurface)
                            Text("O arquivo será validado antes de importar.", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
                        }
                        LocalImportState.Loading -> {
                            Text("Copiando e analisando arquivo...", style = MaterialTheme.typography.titleSmall, color = SocPrimary)
                            Text("Aguarde a validação inicial da planilha.", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
                        }
                        LocalImportState.Success -> {
                            SuccessStatusPill(text = "Escala analisada e salva com sucesso", color = ShiftFolga)
                            Spacer(Modifier.height(8.dp))
                            Text(text = fileName, style = MaterialTheme.typography.bodyMedium, color = SocOnSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Tamanho: ${formatBytes(fileSizeBytes)}", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
                            Text("Status: Salva no dispositivo", style = MaterialTheme.typography.bodySmall, color = SocPrimary)
                        }
                        LocalImportState.Error -> {
                            Text(errorMessage.ifBlank { "Não foi possível copiar o arquivo." }, style = MaterialTheme.typography.titleSmall, color = AlertCritical)
                            Text("Toque para tentar novamente.", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
                        }
                    }
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SocOnSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ScaleSummaryCard(result: ScaleParseResult) {
    SocCard(borderColor = if (result.errors.isEmpty()) ShiftFolga.copy(alpha = 0.40f) else AlertCritical.copy(alpha = 0.45f)) {
        Text("Escala analisada e salva", style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
        Text(result.fileName, style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)

        DiagnosticLine(label = "Aba Escalistas", ok = result.hasEscalistasSheet)
        DiagnosticLine(label = "Aba Escala", ok = result.hasEscalaSheet)

        HorizontalDivider(color = SocOnSurfaceVariant.copy(alpha = 0.20f))
        Text("Abas encontradas", style = MaterialTheme.typography.labelLarge, color = SocOnSurface)
        Text(result.sheetNames.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)

        Text("Colaborador selecionado", style = MaterialTheme.typography.labelLarge, color = SocOnSurface)
        Text(result.selectedCollaborator ?: "Nenhum", style = MaterialTheme.typography.bodySmall, color = SocPrimary)

        Text("Período detectado", style = MaterialTheme.typography.labelLarge, color = SocOnSurface)
        Text(
            text = if (result.periodStart != null && result.periodEnd != null) "${result.periodStart} a ${result.periodEnd}" else "Não detectado",
            style = MaterialTheme.typography.bodySmall,
            color = SocOnSurfaceVariant
        )

        Text("Dias processados", style = MaterialTheme.typography.labelLarge, color = SocOnSurface)
        Text("${result.days.size} dias", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)

        Text("Status", style = MaterialTheme.typography.labelLarge, color = SocOnSurface)
        Text("Salva no dispositivo", style = MaterialTheme.typography.bodySmall, color = ShiftFolga)

        if (result.validCollaborators().isNotEmpty()) {
            Text("Colaboradores encontrados", style = MaterialTheme.typography.labelLarge, color = SocOnSurface)
            Text(result.validCollaborators().joinToString(", "), style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
        }

        (result.errors + result.warnings).takeIf { it.isNotEmpty() }?.let { messages ->
            Text("Avisos", style = MaterialTheme.typography.labelLarge, color = if (result.errors.isEmpty()) AlertWarning else AlertCritical)
            messages.forEach { message ->
                Text(message, style = MaterialTheme.typography.bodySmall, color = if (result.errors.isEmpty()) AlertWarning else AlertCritical)
            }
        }
    }
}

@Composable
private fun DiagnosticLine(label: String, ok: Boolean) {
    val color = if (ok) ShiftFolga else AlertWarning
    Text(
        text = "${if (ok) "OK" else "Atenção"} - $label ${if (ok) "encontrada" else "não encontrada"}",
        style = MaterialTheme.typography.bodySmall,
        color = color
    )
}

@Composable
private fun CloudFileCard(
    coordinator: ScaleSessionCoordinator,
    manualImportMessage: String,
    onChooseFile: () -> Unit,
    onDownloaded: (ScaleParseResult) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dropboxRepository = remember(context) { DropboxScaleRepository(context.applicationContext) }
    var loading by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf("") }

    SocCard(borderColor = SocPrimary.copy(alpha = 0.32f), containerColor = SocSurface.copy(alpha = 0.86f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier.size(44.dp).clip(PremiumShapes.cardSmall).background(SocPrimary.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.CloudQueue, contentDescription = null, tint = SocPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Arquivo em nuvem", style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
                Text(
                    "Importe pelo seletor Android ou baixe a escala publicada no Dropbox.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SocOnSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (loading) CircularProgressIndicator(modifier = Modifier.size(22.dp), color = SocPrimary, strokeWidth = 2.dp)
        }

        val visibleMessage = manualImportMessage.ifBlank { message }
        if (visibleMessage.isNotBlank()) {
            Text(visibleMessage, color = if (visibleMessage.contains("sucesso", ignoreCase = true)) ShiftFolga else AlertWarning, style = MaterialTheme.typography.bodySmall)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            TextButton(
                enabled = !loading,
                onClick = onChooseFile
            ) { Text("Escolher arquivo", color = SocPrimary, fontWeight = FontWeight.Bold) }

            TextButton(
                enabled = !loading,
                onClick = {
                    loading = true
                    message = "Baixando escala publicada..."
                    scope.launch {
                        runCatching {
                            val downloaded = withContext(Dispatchers.IO) { dropboxRepository.downloadCurrentScale() }
                            coordinator.saveDownloadedScale(
                                downloadedFile = downloaded,
                                originalFileName = "Escala-SOC-Controle-Atual.xls",
                                extension = "xls",
                                preferredCollaborator = ScaleSession.selectedCollaborator
                            ) ?: error("Parser não conseguiu ler a escala Dropbox.")
                        }.onSuccess { parsed ->
                            onDownloaded(parsed)
                            message = "Escala importada com sucesso do Dropbox."
                        }.onFailure { error ->
                            Log.e("EscalaSOCDropbox", "Falha na importação Dropbox: ${error.message}", error)
                            message = "Não foi possível baixar ou ler a escala publicada no Dropbox. Use Escolher arquivo."
                        }
                        loading = false
                    }
                }
            ) { Text("Procurar escalas", color = SocPrimary) }
        }
    }
}



private enum class LocalImportState {
    Idle,
    Loading,
    Success,
    Error
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kilobytes = bytes / 1024.0
    return if (kilobytes < 1024.0) {
        "%.1f KB".format(kilobytes)
    } else {
        "%.2f MB".format(kilobytes / 1024.0)
    }
}
