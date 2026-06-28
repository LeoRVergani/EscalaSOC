package br.com.leorvergani.escalasoc.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.leorvergani.escalasoc.data.repository.ScheduleRepository
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

data class CalendarUiState(
    val isLoading: Boolean = true,
    val currentMonth: YearMonth = YearMonth.now(),
    val days: List<ShiftDay> = emptyList(),
    val selectedDay: ShiftDay? = null
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val repo: ScheduleRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CalendarUiState())
    val state: StateFlow<CalendarUiState> = _state.asStateFlow()

    init { loadMonth(YearMonth.now()) }

    fun loadMonth(month: YearMonth) {
        _state.update { it.copy(currentMonth = month, isLoading = true) }
        viewModelScope.launch {
            val yearMonthStr = "%04d-%02d".format(month.year, month.monthValue)
            repo.observeDaysOfMonth(yearMonthStr).collectLatest { days ->
                _state.update { it.copy(isLoading = false, days = days) }
            }
        }
    }

    fun nextMonth() = loadMonth(_state.value.currentMonth.plusMonths(1))
    fun prevMonth() = loadMonth(_state.value.currentMonth.minusMonths(1))
    fun selectDay(day: ShiftDay?) = _state.update { it.copy(selectedDay = day) }
}
