package com.example.jayalakshmi.presentation.polishing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jayalakshmi.data.CollectStatus
import com.example.jayalakshmi.data.DayReport
import com.example.jayalakshmi.data.LoomTracking
import com.example.jayalakshmi.data.MaterialPayment
import com.example.jayalakshmi.data.PayStatus
import com.example.jayalakshmi.data.PolishCollection
import com.example.jayalakshmi.data.PolishingBatch
import com.example.jayalakshmi.data.PolishingMonthReport
import com.example.jayalakshmi.data.PolishingRepository
import com.example.jayalakshmi.data.ProductionRow
import com.example.jayalakshmi.data.buildPolishingReport
import com.example.jayalakshmi.data.polishRate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

data class PolishingUiState(
    val loading: Boolean = true,
    val saving: Boolean = false,
    val batches: List<PolishingBatch> = emptyList(),
    val production: List<ProductionRow> = emptyList(),
    val selectedDate: LocalDate = LocalDate.now(),
    val filterPay: PayStatus? = null,
    val filterCollect: CollectStatus? = null,
    val openId: String? = null,
    val payments: List<MaterialPayment> = emptyList(),
    val collections: List<PolishCollection> = emptyList(),
    val dayCollections: Map<String, List<PolishCollection>> = emptyMap(),
    val report: PolishingMonthReport? = null,
    val reportLoading: Boolean = false,
    val message: String? = null,
    val error: String? = null
) {
    val filtered: List<PolishingBatch>
        get() = batches
            .filter { filterPay == null || it.payStatus() == filterPay }
            .filter { filterCollect == null || it.collectStatus() == filterCollect }
            .sortedWith(
                compareByDescending<PolishingBatch> { it.date }
                    .thenByDescending { it.createdAt }
            )

    val totalCost: Long get() = filtered.sumOf { it.totalAmount }
    val totalPaid: Long get() = filtered.sumOf { it.paidAmount }
    val totalDue: Long get() = totalCost - totalPaid

    val opened: PolishingBatch? get() = batches.firstOrNull { it.id == openId }

    val providers: List<String>
        get() = batches.map { it.provider.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()

    // ---- Production and polishing together (all 6 looms combined, all dates) ----
    // These are used only for display on the main Polishing screen.
    // They are NOT used by the "Give sarees for polishing" entry or its saving.
    val totalProduced: Int get() = production.sumOf { it.sarees }
    val totalGiven: Int get() = batches.sumOf { it.quantity }
    val totalYetToGive: Int get() = totalProduced - totalGiven
    val totalCollected: Int get() = batches.sumOf { it.collectedQty }
    val totalAtShop: Int get() = batches.sumOf { it.remaining() }

    /** Sarees produced but not yet given for polishing (display only). */
    fun available(): Int = totalProduced - totalGiven

    fun producedOn(date: LocalDate): Int {
        val d = date.toString()
        return production.filter { it.date == d }.sumOf { it.sarees }
    }

    fun producedTotal(loom: Int): Int =
        production.filter { it.loom == loom }.sumOf { it.sarees }

    /** Loom-wise production only. */
    fun tracking(date: LocalDate): List<LoomTracking> {
        val d = date.toString()
        return (1..6).map { loom ->
            LoomTracking(
                loom = loom,
                produced = producedTotal(loom),
                producedOnDate = production.filter { it.loom == loom && it.date == d }
                    .sumOf { it.sarees }
            )
        }
    }

    /** Date-wise view: works for today, yesterday or any older date. */
    fun dayReport(date: LocalDate): DayReport {
        val d = date.toString()
        return DayReport(
            date = d,
            produced = producedOn(date),
            batches = batches.filter { it.date == d }.sortedByDescending { it.createdAt }
        )
    }
}

class PolishingViewModel : ViewModel() {

    private val repo = PolishingRepository()
    private val _state = MutableStateFlow(PolishingUiState())
    val state: StateFlow<PolishingUiState> = _state.asStateFlow()

    private var payJob: Job? = null
    private var collectJob: Job? = null
    private var dayJob: Job? = null
    private var watchedKey: String = ""

    init {
        viewModelScope.launch {
            repo.observeBatches()
                .catch { e -> _state.update { it.copy(loading = false, error = e.message) } }
                .collect { list ->
                    _state.update { it.copy(loading = false, batches = list, error = null) }
                    watchDay()
                }
        }
        viewModelScope.launch {
            repo.observeProduction()
                .catch { e -> _state.update { it.copy(error = e.message) } }
                .collect { rows -> _state.update { it.copy(production = rows) } }
        }
    }

    /** Listens to the collection records of the selected day's batches (for "Collected by"). */
    private fun watchDay() {
        val s = _state.value
        val d = s.selectedDate.toString()
        val ids = s.batches.filter { it.date == d }.map { it.id }.sorted()
        val key = d + "|" + ids.joinToString(",")
        if (key == watchedKey) return
        watchedKey = key
        dayJob?.cancel()
        _state.update { st -> st.copy(dayCollections = st.dayCollections.filterKeys { it in ids }) }
        dayJob = viewModelScope.launch {
            ids.forEach { id ->
                launch {
                    repo.observeCollections(id)
                        .catch { }
                        .collect { list ->
                            _state.update { st ->
                                st.copy(dayCollections = st.dayCollections + (id to list))
                            }
                        }
                }
            }
        }
    }

    // ---- Date and filters ----
    fun setDate(d: LocalDate) {
        _state.update { it.copy(selectedDate = d) }
        watchDay()
    }

    fun setFilterPay(s: PayStatus?) = _state.update { it.copy(filterPay = s) }
    fun setFilterCollect(s: CollectStatus?) = _state.update { it.copy(filterCollect = s) }
    fun clearFilters() = _state.update { it.copy(filterPay = null, filterCollect = null) }

    // ---- Open / close a batch ----
    fun open(id: String) {
        payJob?.cancel()
        collectJob?.cancel()
        _state.update { it.copy(openId = id, payments = emptyList(), collections = emptyList()) }
        payJob = viewModelScope.launch {
            repo.observePayments(id)
                .catch { e -> _state.update { it.copy(message = e.message) } }
                .collect { list ->
                    _state.update { s ->
                        s.copy(payments = list.sortedByDescending { p -> p.createdAt })
                    }
                }
        }
        collectJob = viewModelScope.launch {
            repo.observeCollections(id)
                .catch { e -> _state.update { it.copy(message = e.message) } }
                .collect { list ->
                    _state.update { s ->
                        s.copy(collections = list.sortedByDescending { c -> c.createdAt })
                    }
                }
        }
    }

    fun close() {
        payJob?.cancel()
        collectJob?.cancel()
        _state.update { it.copy(openId = null, payments = emptyList(), collections = emptyList()) }
    }

    // ---- Saving (locked while one save is running, so no double entries) ----
    private fun launchSave(success: String, block: suspend () -> Result<Unit>) {
        if (_state.value.saving) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            block()
                .onSuccess { _state.update { s -> s.copy(message = success) } }
                .onFailure { e ->
                    _state.update { s -> s.copy(message = e.message ?: "Could not save") }
                }
            _state.update { it.copy(saving = false) }
        }
    }

    private fun tooLate(date: LocalDate): Boolean = date.isAfter(LocalDate.now())

    private fun say(msg: String) = _state.update { it.copy(message = msg) }

    /**
     * givenBy always comes from the logged-in user (userName).
     * The total cost is calculated from the polish type:
     * Single Polish = Rs 18 per saree, Double Polish = Rs 23 per saree.
     *
     * The quantity is whatever the user typed. It is NOT compared with loom production.
     */
    fun createBatch(
        date: LocalDate,
        quantity: Int,
        polishType: String,
        provider: String,
        paidNow: Long,
        payMode: String,
        note: String,
        userName: String,
        requestId: String = UUID.randomUUID().toString()
    ) {
        val rate = polishRate(polishType)
        val total = quantity * rate
        when {
            tooLate(date) -> return say("Future dates are not allowed")
            quantity <= 0 -> return say("Enter the number of sarees")
            rate <= 0L -> return say("Select Single Polish or Double Polish")
            provider.isBlank() -> return say("Enter the polishing shop name")
            paidNow < 0L || paidNow > total ->
                return say("Amount paid cannot be more than the polishing cost")
        }
        launchSave("Batch saved") {
            repo.createBatch(
                requestId, date.toString(), quantity, polishType, provider.trim(),
                paidNow, payMode, note.trim(), userName
            ).map { }
        }
    }

    fun updateBatch(
        batch: PolishingBatch,
        date: LocalDate,
        quantity: Int,
        provider: String,
        total: Long,
        note: String,
        userName: String
    ) {
        when {
            tooLate(date) -> return say("Future dates are not allowed")
            quantity <= 0 -> return say("Enter the number of sarees")
            provider.isBlank() -> return say("Enter the polishing shop name")
            total <= 0L -> return say("Enter the polishing cost")
        }
        launchSave("Batch updated") {
            repo.updateBatch(
                batch.id, date.toString(), provider.trim(), quantity, total, note.trim(), userName
            )
        }
    }

    /** Permanently deletes one polishing entry and goes back to the Polishing screen. */
    fun deleteBatch(batchId: String) {
        if (_state.value.saving) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            repo.deleteBatch(batchId)
                .onSuccess {
                    close()
                    _state.update { s -> s.copy(message = "Entry deleted") }
                }
                .onFailure { e ->
                    _state.update { s -> s.copy(message = e.message ?: "Could not delete") }
                }
            _state.update { it.copy(saving = false) }
        }
    }

    fun addPayment(
        batchId: String,
        amount: Long,
        date: LocalDate,
        mode: String,
        note: String,
        userName: String
    ) {
        if (tooLate(date)) return say("Future dates are not allowed")
        launchSave("Payment recorded") {
            repo.addPayment(batchId, amount, date.toString(), mode, note.trim(), userName)
        }
    }

    fun reversePayment(batchId: String, paymentId: String, note: String, userName: String) {
        launchSave("Payment reversed") {
            repo.reversePayment(batchId, paymentId, note.trim(), userName)
        }
    }

    fun setReady(batchId: String, ready: Boolean, userName: String) {
        launchSave(if (ready) "Marked ready for collection" else "Moved back to polishing") {
            repo.setReady(batchId, ready, userName)
        }
    }

    /** Collected by = who picked up. Recorded by = userName (logged-in). */
    fun recordCollection(
        batchId: String,
        quantity: Int,
        date: LocalDate,
        collectedBy: String,
        note: String,
        userName: String
    ) {
        if (tooLate(date)) return say("Future dates are not allowed")
        launchSave("Collection recorded") {
            repo.recordCollection(batchId, quantity, date.toString(), collectedBy, note.trim(), userName)
        }
    }

    fun reverseCollection(batchId: String, collectionId: String, note: String, userName: String) {
        launchSave("Collection reversed") {
            repo.reverseCollection(batchId, collectionId, note.trim(), userName)
        }
    }

    // ---- Monthly report ----
    fun loadReport(month: YearMonth) {
        _state.update { it.copy(reportLoading = true, report = null) }
        viewModelScope.launch {
            repo.loadReportData(month)
                .onSuccess { raw ->
                    val rep = buildPolishingReport(
                        month, LocalDate.now(),
                        raw.production, raw.batches, raw.payments, raw.collections
                    )
                    _state.update { it.copy(report = rep, reportLoading = false) }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(reportLoading = false, message = e.message ?: "Could not build report")
                    }
                }
        }
    }

    fun clearReport() = _state.update { it.copy(report = null) }

    fun messageShown() = _state.update { it.copy(message = null) }
}