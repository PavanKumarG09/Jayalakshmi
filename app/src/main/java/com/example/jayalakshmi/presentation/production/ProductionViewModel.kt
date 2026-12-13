package com.example.jayalakshmi.presentation.production

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jayalakshmi.data.LoomConfigRepository
import com.example.jayalakshmi.data.LoomEntry
import com.example.jayalakshmi.data.LoomRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class ProductionUiState(
    val loading: Boolean = true,
    val saving: Boolean = false,
    val entries: List<LoomEntry> = emptyList(),
    val loomCount: Int = LoomConfigRepository.DEFAULT_COUNT,
    val weekStart: LocalDate = ProductionCalc.weekStart(LocalDate.now()),
    val month: YearMonth = YearMonth.now(),
    val graphLoom: Int = 1,
    val filterLoom: Int? = null,
    val filterFrom: LocalDate? = null,
    val filterTo: LocalDate? = null,
    val message: String? = null,
    val error: String? = null
) {
    val weekTotals: List<Int>
        get() = ProductionCalc.weekTotals(entries, weekStart, loomCount)

    val monthTotals: List<Int>
        get() = ProductionCalc.monthTotals(entries, month, loomCount)

    val graphPoints: List<WeekPoint>
        get() = ProductionCalc.weekPoints(
            entries, graphLoom.coerceIn(1, loomCount), weekStart, 6, loomCount
        )

    /** Selected week vs the week before, for the selected loom. */
    val currentWeekTotal: Int
        get() = graphPoints.last().total

    val previousWeekTotal: Int
        get() = graphPoints[graphPoints.size - 2].total

    val history: List<LoomEntry>
        get() = entries
            .filter { filterLoom == null || it.loomNumber == filterLoom }
            .filter { e ->
                val d = runCatching { LocalDate.parse(e.date) }.getOrNull()
                    ?: return@filter false
                (filterFrom == null || !d.isBefore(filterFrom)) &&
                        (filterTo == null || !d.isAfter(filterTo))
            }
            .sortedWith(
                compareByDescending<LoomEntry> { it.date }.thenBy { it.loomNumber }
            )

    val isCurrentWeek: Boolean
        get() = weekStart >= ProductionCalc.weekStart(LocalDate.now())

    val isCurrentMonth: Boolean
        get() = month >= YearMonth.now()
}

class ProductionViewModel : ViewModel() {

    private val repo = LoomRepository()
    private val configRepo = LoomConfigRepository()
    private val _state = MutableStateFlow(ProductionUiState())
    val state: StateFlow<ProductionUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.observeAll()
                .catch { e ->
                    _state.update { it.copy(loading = false, error = e.message) }
                }
                .collect { list ->
                    _state.update { it.copy(loading = false, entries = list, error = null) }
                }
        }
        viewModelScope.launch {
            configRepo.observeCount().collect { n ->
                _state.update { it.copy(loomCount = n) }
            }
        }
    }

    // ---- Week / month navigation ----
    fun previousWeek() = _state.update { it.copy(weekStart = it.weekStart.minusWeeks(1)) }
    fun nextWeek() = _state.update {
        if (it.isCurrentWeek) it else it.copy(weekStart = it.weekStart.plusWeeks(1))
    }

    fun previousMonth() = _state.update { it.copy(month = it.month.minusMonths(1)) }
    fun nextMonth() = _state.update {
        if (it.isCurrentMonth) it else it.copy(month = it.month.plusMonths(1))
    }

    // ---- Graph ----
    fun selectGraphLoom(loom: Int) = _state.update { it.copy(graphLoom = loom) }

    // ---- History filters ----
    fun setFilterLoom(loom: Int?) = _state.update { it.copy(filterLoom = loom) }
    fun setFilterRange(from: LocalDate?, to: LocalDate?) =
        _state.update { it.copy(filterFrom = from, filterTo = to) }

    fun clearFilters() =
        _state.update { it.copy(filterLoom = null, filterFrom = null, filterTo = null) }

    // ---- Save (add or edit) ----
    fun save(loom: Int, date: LocalDate, sarees: Int, userName: String) {
        if (date.isAfter(LocalDate.now())) {
            _state.update { it.copy(message = "Future dates are not allowed") }
            return
        }
        if (sarees < 0 || sarees > 5000) {
            _state.update { it.copy(message = "Enter a number between 0 and 5000") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            repo.save(loom, date.toString(), sarees, userName)
                .onSuccess { existed ->
                    _state.update {
                        it.copy(
                            message = if (existed) "Entry updated" else "Entry saved"
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(message = "Could not save: ${e.message}") }
                }
            _state.update { it.copy(saving = false) }
        }
    }

    // ---- Delete (one entry only, members only) ----
    fun delete(entry: LoomEntry) {
        if (entry.id.isBlank()) {
            _state.update { it.copy(message = "Could not delete: entry not found") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            repo.delete(entry.id)
                .onSuccess {
                    _state.update { it.copy(message = "Entry deleted") }
                }
                .onFailure { e ->
                    _state.update { it.copy(message = "Could not delete: ${e.message}") }
                }
            _state.update { it.copy(saving = false) }
        }
    }

    // ---- Add / remove a loom (members only; the rules enforce this too) ----
    fun addLoom(userName: String) {
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            configRepo.addLoom(userName)
                .onSuccess { n -> _state.update { it.copy(message = "Loom $n added") } }
                .onFailure { e ->
                    _state.update { it.copy(message = e.message ?: "Could not add loom") }
                }
            _state.update { it.copy(saving = false) }
        }
    }

    fun removeLoom(userName: String) {
        val n = _state.value.loomCount
        if (n <= 1) {
            _state.update { it.copy(message = "At least one loom is required") }
            return
        }
        if (_state.value.entries.any { it.loomNumber == n }) {
            _state.update { it.copy(message = "Loom $n has production entries and cannot be removed") }
            return
        }
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            configRepo.removeLoom(userName)
                .onSuccess { c -> _state.update { it.copy(message = "Loom $n removed. $c looms left") } }
                .onFailure { e ->
                    _state.update { it.copy(message = e.message ?: "Could not remove loom") }
                }
            _state.update { it.copy(saving = false) }
        }
    }

    fun messageShown() = _state.update { it.copy(message = null) }
}