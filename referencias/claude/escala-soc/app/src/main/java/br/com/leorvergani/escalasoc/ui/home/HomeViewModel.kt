package br.com.leorvergani.escalasoc.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.leorvergani.escalasoc.data.repository.ScheduleRepository
import br.com.leorvergani.escalasoc.domain.model.*
import br.com.leorvergani.escalasoc.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.now(),
    val todayShift: ShiftDay? = null,
    val nextWorkShift: ShiftDay? = null,
    val nextDayOff: ShiftDay? = null,
    val consecutiveWorkDays: Int = 0,
    val urgentAlerts: List<ShiftAlert> = emptyList(),
    val restMinutesBeforeNext: Long? = null,  // null = sem dados suficientes
    val error: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repo: ScheduleRepository,
    private val findNextShift: FindNextShiftUseCase,
    private val findNextDayOff: FindNextDayOffUseCase,
    private val buildAlerts: BuildAlertsUseCase,
    private val validateRest: ValidateRestRuleUseCase,
    private val validateSixOne: ValidateSixOneRuleUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        loadSchedule()

        // Reage a mudanças no banco (ex: após importação)
        viewModelScope.launch {
            repo.observeAllDays().collectLatest { days ->
                computeState(days)
            }
        }
    }

    private fun loadSchedule() {
        viewModelScope.launch {
            try {
                // Para MVP: carrega dados fake se banco estiver vazio
                val current = repo.getAllDays()
                if (current.isEmpty()) {
                    repo.loadFakeData()
                    // O Flow acima vai re-emitir automaticamente
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    private fun computeState(days: List<ShiftDay>) {
        if (days.isEmpty()) {
            _state.update { it.copy(isLoading = false) }
            return
        }

        val today         = LocalDate.now()
        val todayShift    = days.firstOrNull { it.date == today }
        val upcoming      = days.filter { it.date >= today }

        val nextWorkShift = findNextShift(upcoming, today)
        val nextDayOff    = findNextDayOff(upcoming, today)

        // Dias consecutivos até hoje
        val consecutive   = countConsecutiveDaysUntilToday(days, today)

        // Descanso antes do próximo turno
        val restMinutes   = computeRestBeforeNext(days, today)

        // Alertas urgentes (Atenção + Crítico)
        val allAlerts = buildAlerts(days)
        val urgentAlerts = allAlerts.filter { it.severity != AlertSeverity.INFO }.take(5)

        _state.update {
            HomeUiState(
                isLoading           = false,
                today               = today,
                todayShift          = todayShift,
                nextWorkShift       = nextWorkShift,
                nextDayOff          = nextDayOff,
                consecutiveWorkDays = consecutive,
                urgentAlerts        = urgentAlerts,
                restMinutesBeforeNext = restMinutes,
                error               = null
            )
        }
    }

    private fun countConsecutiveDaysUntilToday(days: List<ShiftDay>, today: LocalDate): Int {
        val sorted = days
            .filter { it.date <= today && it.type.isWorkShift }
            .sortedByDescending { it.date }

        var count = 0
        var expected = today
        for (day in sorted) {
            if (day.date == expected) {
                count++
                expected = expected.minusDays(1)
            } else break
        }
        return count
    }

    private fun computeRestBeforeNext(days: List<ShiftDay>, today: LocalDate): Long? {
        val violations = validateRest(days)
        val nextViolation = violations.firstOrNull { it.day2.date >= today }
        return nextViolation?.actualRestMinutes
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            repo.loadFakeData()
        }
    }
}
