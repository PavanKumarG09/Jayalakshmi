package com.example.jayalakshmi.presentation.cutting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class CuttingViewModel(
    private val repo: CuttingRepository = CuttingRepository()
) : ViewModel() {

    val selectedDate = MutableStateFlow(LocalDate.now())
    val spendMonth = MutableStateFlow(YearMonth.now())
    val message = MutableStateFlow<String?>(null)
    val saving = MutableStateFlow(false)
    val loadError = MutableStateFlow(false)

    /** Entries of the selected date. null = still loading. */
    val entries: StateFlow<List<CuttingEntry>?> = selectedDate
        .flatMapLatest { d ->
            loadError.value = false
            repo.observeByDate(d.toString())
                .map<List<CuttingEntry>, List<CuttingEntry>?> { it }
                .onStart { emit(null) }
                .catch {
                    loadError.value = true
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** All entries of the month shown in Monthly spend / Monthly report. */
    val monthEntries: StateFlow<List<CuttingEntry>> = spendMonth
        .flatMapLatest { m -> repo.observeByMonth(m).catch { emit(emptyList()) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Current calendar month, for the "DEC – ₹X SPENT" line at the bottom. */
    val currentMonthEntries: StateFlow<List<CuttingEntry>> =
        repo.observeByMonth(YearMonth.now())
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        spendMonth.value = YearMonth.from(date)
    }

    fun changeMonth(month: YearMonth) {
        spendMonth.value = month
    }

    fun observePayments(id: String): Flow<List<CuttingPayment>> =
        repo.observePayments(id).catch { emit(emptyList()) }

    fun addEntry(
        supplier: String,
        count: Long,
        price: Double,
        date: LocalDate,
        paid: Double,
        userName: String,
        onDone: (Boolean) -> Unit = {}
    ) = execute("Cutting entry saved", onDone) {
        repo.addEntry(supplier, count, price, date, paid, userName)
        selectDate(date)
    }

    fun updateEntry(
        id: String,
        supplier: String,
        count: Long,
        price: Double,
        date: LocalDate,
        onDone: (Boolean) -> Unit = {}
    ) = execute("Entry updated", onDone) {
        repo.updateEntry(id, supplier, count, price, date)
        selectDate(date)
    }

    fun addPayment(id: String, amount: Double, userName: String, onDone: (Boolean) -> Unit = {}) =
        execute("Payment recorded", onDone) {
            repo.addPayment(id, amount, LocalDate.now(), userName)
        }

    fun deleteEntry(id: String, onDone: (Boolean) -> Unit = {}) =
        execute("Entry deleted", onDone) { repo.deleteEntry(id) }

    fun messageShown() {
        message.value = null
    }

    private fun execute(
        success: String,
        onDone: (Boolean) -> Unit,
        block: suspend () -> Unit
    ) {
        viewModelScope.launch {
            saving.value = true
            try {
                block()
                message.value = success
                onDone(true)
            } catch (e: Exception) {
                val denied = (e as? FirebaseFirestoreException)?.code ==
                        FirebaseFirestoreException.Code.PERMISSION_DENIED
                message.value = if (denied) {
                    "Permission denied. Publish the updated Firestore rules."
                } else {
                    e.message ?: "Something went wrong"
                }
                onDone(false)
            } finally {
                saving.value = false
            }
        }
    }
}