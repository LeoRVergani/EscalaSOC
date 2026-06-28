package br.com.leorvergani.escalasoc.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.importer.FileImportRepository
import br.com.leorvergani.escalasoc.data.importer.ImportResult
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.data.parser.ScaleWorkbookParser
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import br.com.leorvergani.escalasoc.data.session.ScaleSessionCoordinator
import br.com.leorvergani.escalasoc.data.session.validCollaborators
import br.com.leorvergani.escalasoc.ui.components.CollaboratorSelectorCard
import br.com.leorvergani.escalasoc.ui.components.ImportOptionCard
import br.com.leorvergani.escalasoc.ui.components.PremiumHeader
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.components.SocPremiumBackground
import br.com.leorvergani.escalasoc.ui.components.SuccessStatusPill
import br.com.leorvergani.escalasoc.ui.theme.AlertCritical
import br.com.leorvergani.escalasoc.ui.theme.AlertWarning
import br.com.leorvergani.escalasoc.ui.theme.ShiftFolga
import br.com.leorvergani.escalasoc.ui.theme.SocOnBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated
import kotlinx.coroutines.launch
import java.io.File

private val scaleMimeTypes = arrayOf(
    "application/vnd.ms-excel",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/octet-stream",
    "*/*"
)

@Composable
fun ImportScaleScreen() {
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

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult

        localState = LocalImportState.Loading.name
        errorMessage = ""
        selectedTechnician = ""
        parseResult = null
        scope.launch {
            when (val result = repository.importLocalFile(uri)) {
                is ImportResult.Success -> {
                    fileName = result.file.fileName
                    fileSize = result.file.sizeBytes
                    cachePath = result.file.cachePath
                    fileExtension = result.file.extension
                    localState = LocalImportState.Success.name
                    val parsed = scaleParser.parse(
                        file = File(result.file.cachePath),
                        fileName = result.file.fileName,
                        extension = result.file.extension,
                        selectedCollaborator = null
                    )
                    selectedTechnician = parsed.selectedCollaborator.orEmpty()
                    val saved = coordinator.saveImportedScale(
                        sourceUri = uri,
                        result = parsed,
                        originalFileName = result.file.fileName,
                        extension = result.file.extension
                    )
                    parseResult = ScaleSession.lastParseResult ?: parsed
                    cachePath = saved.persistedFilePath
                }
                is ImportResult.Failure -> {
                    errorMessage = result.message
                    localState = LocalImportState.Error.name
                }
            }
        }
    }

    SocPremiumBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            PremiumHeader()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
            Spacer(Modifier.height(16.dp))

            Text(
                text = "Importar Escala",
                style = MaterialTheme.typography.headlineMedium,
                color = SocOnBackground
            )
            Text(
                text = "Escolha a origem do arquivo da escala que deseja analisar.",
                style = MaterialTheme.typography.bodyMedium,
                color = SocOnSurfaceVariant
            )

            Spacer(Modifier.height(24.dp))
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
                    CollaboratorSelectorCard(
                        collaborators = result.validCollaborators(),
                        selectedCollaborator = ScaleSession.selectedCollaborator ?: selectedTechnician,
                        onSelect = { collaborator ->
                            selectedTechnician = collaborator
                            parseResult = coordinator.selectCollaborator(collaborator) ?: parseResult
                        }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            ImportOptionCard(
                title = "OneDrive / SharePoint",
                icon = Icons.Outlined.CloudQueue,
                status = "Em breve",
                isAvailable = false
            )

            Spacer(Modifier.height(24.dp))
            OfficialTemplateCard()
            if (cachePath.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                TechnicalDetailsCard(cachePath = cachePath)
            }
            Spacer(Modifier.height(100.dp))
            }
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
        shape = RoundedCornerShape(16.dp),
        color = SocSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = if (state == LocalImportState.Idle) 0.35f else 0.50f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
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
                    Text("Arquivo Local", style = MaterialTheme.typography.titleMedium, color = SocOnSurface)
                    Spacer(Modifier.height(8.dp))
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
private fun TechnicalDetailsCard(cachePath: String) {
    SocCard(containerColor = SocSurfaceElevated, borderColor = Color.Transparent) {
        Text("Detalhes técnicos", style = MaterialTheme.typography.labelLarge, color = SocOnSurface)
        Text(
            text = "Arquivo persistente: $cachePath",
            style = MaterialTheme.typography.bodySmall,
            color = SocOnSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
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
        text = "${if (ok) "✅" else "⚠️"} $label ${if (ok) "encontrada" else "não encontrada"}",
        style = MaterialTheme.typography.bodySmall,
        color = color
    )
}

@Composable
private fun OfficialTemplateCard() {
    SocCard(containerColor = SocSurfaceElevated, borderColor = Color.Transparent) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Default.Info, contentDescription = null, tint = SocPrimary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("A importação deve seguir o modelo oficial da Escala SOC.", style = MaterialTheme.typography.bodyMedium, color = SocOnSurface)
                Text("Nesta etapa o app seleciona, copia e processa a estrutura inicial da escala real.", style = MaterialTheme.typography.bodySmall, color = SocOnSurfaceVariant)
                TextButton(onClick = {}, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Text("Baixar modelo", color = SocPrimary, style = MaterialTheme.typography.labelLarge)
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SocPrimary, modifier = Modifier.size(16.dp))
                }
            }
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
