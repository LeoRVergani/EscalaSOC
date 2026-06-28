package br.com.leorvergani.escalasoc.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.leorvergani.escalasoc.data.importer.FileImportRepository
import br.com.leorvergani.escalasoc.data.importer.ImportResult
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SectionHeader
import br.com.leorvergani.escalasoc.ui.components.SettingsCard
import br.com.leorvergani.escalasoc.ui.theme.SocGreen
import br.com.leorvergani.escalasoc.ui.theme.SocMuted
import br.com.leorvergani.escalasoc.ui.theme.SocRed
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocText
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember(context) { FileImportRepository(context.applicationContext) }
    var importState by remember { mutableStateOf<ImportUiState>(ImportUiState.Idle) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult

        importState = ImportUiState.Loading
        scope.launch {
            importState = when (val result = repository.importScale(uri)) {
                is ImportResult.Success -> ImportUiState.Success(result)
                is ImportResult.Failure -> ImportUiState.Error(result.message)
            }
        }
    }

    ScreenContainer {
        SectionHeader("Configurações")

        SettingsCard(
            title = "Fonte da escala",
            items = listOf(
                "Importar XLS/XLSX manualmente",
                "OneDrive/Graph em breve"
            ),
            icon = Icons.Default.CloudQueue,
            actionText = "Importar escala",
            onActionClick = {
                filePickerLauncher.launch(
                    arrayOf(
                        "application/vnd.ms-excel",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "application/octet-stream"
                    )
                )
            }
        )

        ImportDebugCard(importState)

        SettingsCard(
            title = "Notificações",
            items = listOf(
                "Plantão amanhã",
                "Folga amanhã",
                "Alterações na escala"
            ),
            icon = Icons.Default.Notifications
        )

        SettingsCard(
            title = "Segurança",
            items = listOf(
                "Sem senha SOC no app",
                "Login Microsoft futuro via MSAL",
                "Leitura segura do arquivo no cache interno"
            ),
            icon = Icons.Default.Security
        )

        SettingsCard(
            title = "Regras validadas",
            items = listOf(
                "6x1",
                "Descanso mínimo de 11h",
                "Inconsistências entre turnos"
            ),
            icon = Icons.AutoMirrored.Filled.Rule
        )
    }
}

@Composable
private fun ImportDebugCard(state: ImportUiState) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SocSurface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Importação da escala",
                color = SocText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            when (state) {
                ImportUiState.Idle -> DebugText("Nenhum arquivo importado ainda.")
                ImportUiState.Loading -> DebugText("Lendo arquivo selecionado...")
                is ImportUiState.Error -> DebugText(state.message, color = SocRed)
                is ImportUiState.Success -> ImportSuccessContent(state.result)
            }
        }
    }
}

@Composable
private fun ImportSuccessContent(result: ImportResult.Success) {
    DebugText("Arquivo copiado para o cache:")
    DebugText(result.file.fileName, color = SocText)
    Spacer(modifier = Modifier.height(8.dp))
    DebugText("Tamanho: ${formatBytes(result.file.sizeBytes)}")
    DebugText("Extensão: .${result.file.extension}", color = SocText)
    Spacer(modifier = Modifier.height(8.dp))
    DebugText("Caminho no cache:")
    DebugText(result.file.cachePath, color = SocText)
    Spacer(modifier = Modifier.height(8.dp))
    DebugText("Próxima fase: leitura das abas Escalistas e Escala.", color = SocGreen)
}

@Composable
private fun DebugText(
    text: String,
    color: androidx.compose.ui.graphics.Color = SocMuted
) {
    Text(text = text, color = color, fontSize = 13.sp)
}

private fun formatBytes(bytes: Long): String {
    val megabytes = bytes / (1024.0 * 1024.0)
    return "%.2f MB".format(megabytes)
}

private sealed interface ImportUiState {
    data object Idle : ImportUiState
    data object Loading : ImportUiState
    data class Success(val result: ImportResult.Success) : ImportUiState
    data class Error(val message: String) : ImportUiState
}
