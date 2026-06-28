package br.com.leorvergani.escalasoc.ui.alerts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.leorvergani.escalasoc.data.repository.ScheduleRepository
import br.com.leorvergani.escalasoc.domain.model.*
import br.com.leorvergani.escalasoc.domain.usecase.BuildAlertsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AlertsUiState(
    val isLoading: Boolean = true,
    val alerts: List<ShiftAlert> = emptyList(),
    val filter: AlertSeverity? = null
)

@HiltViewModel
class AlertsViewModel @Inject constructor(
    private val repo: ScheduleRepository,
    private val buildAlerts: BuildAlertsUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(AlertsUiState())
    val state: StateFlow<AlertsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.observeAllDays().collectLatest { days ->
                val computed = buildAlerts(days)
                _state.update { it.copy(isLoading = false, alerts = computed) }
            }
        }
    }

    fun setFilter(severity: AlertSeverity?) = _state.update { it.copy(filter = severity) }

    val filteredAlerts: StateFlow<List<ShiftAlert>> = state.map { s ->
        if (s.filter == null) s.alerts else s.alerts.filter { it.severity == s.filter }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
