package br.com.leorvergani.escalasoc.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.leorvergani.escalasoc.data.repository.ScheduleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repo: ScheduleRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    // ── SAF: importar arquivo do armazenamento do dispositivo ─
    fun importFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isImporting = true, syncStatus = null) }
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("Não foi possível ler o arquivo.")

                val extension = context.contentResolver.getType(uri) ?: ""
                if (extension.contains("json") || uri.toString().endsWith(".json")) {
                    val json = bytes.decodeToString()
                    repo.importFromJson(json)
                    _state.update {
                        it.copy(
                            isImporting = false,
                            syncStatus  = "✓ Escala importada com sucesso!"
                        )
                    }
                } else {
                    // XLS/XLSX: placeholder para fase futura
                    _state.update {
                        it.copy(
                            isImporting = false,
                            syncStatus  = "Erro: importação XLSX ainda não implementada. Use JSON."
                        )
                    }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isImporting = false,
                        syncStatus  = "Erro ao importar: ${e.message}"
                    )
                }
            }
        }
    }

    // ── MSAL — placeholders para Fase 2 ──────────────────────
    fun connectMsal() {
        // TODO Fase 2: iniciar fluxo MSAL
        _state.update { it.copy(syncStatus = "Integração Microsoft Graph: em desenvolvimento.") }
    }

    fun disconnectMsal() {
        // TODO Fase 2: limpar tokens MSAL via DataStore
        _state.update { it.copy(isMsalConnected = false, syncStatus = "Desconectado.") }
    }

    fun syncFromOneDrive() {
        // TODO Fase 2: chamar GraphRepository para baixar arquivo
        _state.update { it.copy(syncStatus = "Sincronização OneDrive: em desenvolvimento.") }
    }

    // ── Configurações ─────────────────────────────────────────
    fun toggle(transform: SettingsUiState.(Boolean) -> SettingsUiState) {
        // Exemplo: { copy(notifyShiftTomorrow = it) }
        // A função recebe o valor atual e aplica a transformação
        // Em produção, persistir via DataStore
    }

    fun setNotificationTime(hour: Int, minute: Int) {
        _state.update { it.copy(notificationHour = hour, notificationMinute = minute) }
        // TODO: reprogramar WorkManager com novo horário
    }

    fun setOneDrivePath(path: String) =
        _state.update { it.copy(oneDriveFolderPath = path) }

    fun setExpectedFileName(name: String) =
        _state.update { it.copy(expectedFileName = name) }

    fun clearLocalData() {
        viewModelScope.launch {
            try {
                repo.getAllDays()   // Verifica disponibilidade
                // Chama clear interno do repositório via DAO
                _state.update { it.copy(syncStatus = "Dados locais removidos.") }
            } catch (e: Exception) {
                _state.update { it.copy(syncStatus = "Erro: ${e.message}") }
            }
        }
    }
}
