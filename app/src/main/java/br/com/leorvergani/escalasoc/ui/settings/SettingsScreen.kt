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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import br.com.leorvergani.escalasoc.ui.components.SectionTitle
import br.com.leorvergani.escalasoc.ui.components.SettingsCard
import br.com.leorvergani.escalasoc.ui.theme.SocBlue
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
        SectionTitle("Configurações")

        SettingsCard(
            title = "Fonte da escala",
            content = "Importação manual XLS/XLSX e futura conexão com OneDrive via Microsoft Graph."
        )

        Button(
            onClick = {
                filePickerLauncher.launch(
                    arrayOf(
                        "application/vnd.ms-excel",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "application/octet-stream"
                    )
                )
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = SocBlue,
                contentColor = SocText
            )
        ) {
            Text(
                text = "Importar escala",
                fontWeight = FontWeight.Bold
            )
        }

        ImportDebugCard(importState)

        SettingsCard(
            title = "Notificações",
            content = "Avisar plantão amanhã, folga amanhã, alteração na escala e inconsistências."
        )

        SettingsCard(
            title = "Segurança",
            content = "Sem usuário/senha SOC no app. Login Microsoft via MSAL e permissões mínimas no Graph."
        )

        SettingsCard(
            title = "Regras validadas",
            content = "Regra 6x1, descanso mínimo de 11h e inconsistências entre turnos."
        )
    }
}

@Composable
private fun ImportDebugCard(state: ImportUiState) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = SocSurface
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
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
    DebugText("Arquivo importado:")
    DebugText(result.fileName, color = SocText)

    Spacer(modifier = Modifier.height(8.dp))

    DebugText("Tamanho: ${formatBytes(result.sizeBytes)}")

    Spacer(modifier = Modifier.height(8.dp))

    DebugText("Abas encontradas:")
    if (result.sheetNames.isEmpty()) {
        DebugText("Nenhuma aba encontrada.", color = SocRed)
    } else {
        result.sheetNames.forEach { sheetName ->
            DebugText("• $sheetName", color = SocText)
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    DebugText("Status:")
    DebugText(
        text = statusText("Aba Escalistas encontrada", result.hasEscalistasSheet),
        color = if (result.hasEscalistasSheet) SocGreen else SocRed
    )
    DebugText(
        text = statusText("Aba Escala encontrada", result.hasEscalaSheet),
        color = if (result.hasEscalaSheet) SocGreen else SocRed
    )
}

@Composable
private fun DebugText(
    text: String,
    color: androidx.compose.ui.graphics.Color = SocMuted
) {
    Text(
        text = text,
        color = color,
        fontSize = 13.sp
    )
}

private fun statusText(label: String, success: Boolean): String {
    return if (success) "✅ $label" else "❌ $label"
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
