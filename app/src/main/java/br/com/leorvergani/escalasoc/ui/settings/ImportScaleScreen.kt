package br.com.leorvergani.escalasoc.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.data.importer.FileImportRepository
import br.com.leorvergani.escalasoc.data.importer.ImportResult
import br.com.leorvergani.escalasoc.ui.components.ImportOptionCard
import br.com.leorvergani.escalasoc.ui.components.PremiumHeader
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.components.SuccessStatusPill
import br.com.leorvergani.escalasoc.ui.theme.AlertCritical
import br.com.leorvergani.escalasoc.ui.theme.ShiftFolga
import br.com.leorvergani.escalasoc.ui.theme.SocBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnBackground
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated
import kotlinx.coroutines.launch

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

    var localState by rememberSaveable { mutableStateOf(LocalImportState.Idle.name) }
    var fileName by rememberSaveable { mutableStateOf("") }
    var fileSize by rememberSaveable { mutableStateOf(0L) }
    var errorMessage by rememberSaveable { mutableStateOf("") }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult

        localState = LocalImportState.Loading.name
        errorMessage = ""
        scope.launch {
            when (val result = repository.importLocalFile(uri)) {
                is ImportResult.Success -> {
                    fileName = result.file.fileName
                    fileSize = result.file.sizeBytes
                    localState = LocalImportState.Success.name
                }
                is ImportResult.Failure -> {
                    errorMessage = result.message
                    localState = LocalImportState.Error.name
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SocBackground)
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
                text = "Escolha a origem do arquivo da escala que deseja importar.",
                style = MaterialTheme.typography.bodyMedium,
                color = SocOnSurfaceVariant
            )

            Spacer(Modifier.height(24.dp))
            LocalFileCard(
                state = LocalImportState.valueOf(localState),
                fileName = fileName,
                fileSizeBytes = fileSize,
                errorMessage = errorMessage,
                onClick = { filePickerLauncher.launch(scaleMimeTypes) }
            )
            Spacer(Modifier.height(16.dp))

            ImportOptionCard(
                title = "OneDrive / SharePoint",
                icon = Icons.Outlined.CloudQueue,
                status = "Em breve",
                isAvailable = false
            )

            Spacer(Modifier.height(24.dp))
            OfficialTemplateCard()
            Spacer(Modifier.height(100.dp))
        }
    }
}

@Composable
private fun LocalFileCard(
    state: LocalImportState,
    fileName: String,
    fileSizeBytes: Long,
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
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = if (state == LocalImportState.Idle) 0.35f else 0.50f)),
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
                            Text(
                                text = "Selecionar arquivo XLS/XLSX",
                                style = MaterialTheme.typography.titleSmall,
                                color = SocOnSurface
                            )
                            Text(
                                text = "O arquivo será validado antes de importar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SocOnSurfaceVariant
                            )
                        }
                        LocalImportState.Loading -> {
                            Text(
                                text = "Copiando arquivo...",
                                style = MaterialTheme.typography.titleSmall,
                                color = SocPrimary
                            )
                            Text(
                                text = "Aguarde a validação inicial.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SocOnSurfaceVariant
                            )
                        }
                        LocalImportState.Success -> {
                            SuccessStatusPill(text = "Arquivo selecionado com sucesso", color = ShiftFolga)
                            Spacer(Modifier.height(8.dp))
                            Text(text = fileName, style = MaterialTheme.typography.bodyMedium, color = SocOnSurface)
                            Text(
                                text = "Tamanho aproximado: ${formatBytes(fileSizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SocOnSurfaceVariant
                            )
                        }
                        LocalImportState.Error -> {
                            Text(
                                text = errorMessage.ifBlank { "Não foi possível copiar o arquivo." },
                                style = MaterialTheme.typography.titleSmall,
                                color = AlertCritical
                            )
                            Text(
                                text = "Toque para tentar novamente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SocOnSurfaceVariant
                            )
                        }
                    }
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SocOnSurfaceVariant)
            }
        }
    }
}

@Composable
private fun OfficialTemplateCard() {
    SocCard(containerColor = SocSurfaceElevated, borderColor = Color.Transparent) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Default.Info, contentDescription = null, tint = SocPrimary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "A importação deve seguir o modelo oficial da Escala SOC.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SocOnSurface
                )
                Text(
                    text = "Nesta etapa o app apenas seleciona, valida e copia o arquivo para o cache interno.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SocOnSurfaceVariant
                )
                TextButton(onClick = {}, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Text("Baixar modelo", color = SocPrimary, style = MaterialTheme.typography.labelLarge)
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = SocPrimary,
                        modifier = Modifier.size(16.dp)
                    )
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
