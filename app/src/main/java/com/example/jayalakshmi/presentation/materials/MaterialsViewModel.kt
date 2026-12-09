package com.example.jayalakshmi.presentation.materials

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jayalakshmi.data.MaterialPayment
import com.example.jayalakshmi.data.MaterialPurchase
import com.example.jayalakshmi.data.MaterialRepository
import com.example.jayalakshmi.data.PayStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class MaterialsUiState(
    val loading: Boolean = true,
    val saving: Boolean = false,
    val purchases: List<MaterialPurchase> = emptyList(),
    val prices: Map<String, Double> = emptyMap(),   // remembered price per material
    val filterMaterial: String? = null,
    val filterStatus: PayStatus? = null,
    val openId: String? = null,
    val payments: List<MaterialPayment> = emptyList(),
    val message: String? = null,
    val error: String? = null
) {
    val filtered: List<MaterialPurchase>
        get() = purchases
            .filter {
                when (filterMaterial) {
                    null -> true
                    // "Other" shows every purchase whose material is not one of the standard ones
                    MaterialPurchase.OTHER -> it.material !in MaterialPurchase.MATERIALS
                    else -> it.material == filterMaterial
                }
            }
            .filter { filterStatus == null || it.status() == filterStatus }
            .sortedWith(
                compareByDescending<MaterialPurchase> { it.date }
                    .thenByDescending { it.createdAt }
            )

    val totalPurchased: Long get() = filtered.sumOf { it.totalAmount }
    val totalPaid: Long get() = filtered.sumOf { it.paidAmount }
    val totalDue: Long get() = totalPurchased - totalPaid

    val opened: MaterialPurchase?
        get() = purchases.firstOrNull { it.id == openId }

    /** Supplier names used before, for quick suggestions. */
    val suppliers: List<String>
        get() = purchases.map { it.supplier.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()

    /** Custom material names used before, suggested only after the user starts typing. */
    val customMaterials: List<String>
        get() = purchases.map { it.material.trim() }
            .filter { it.isNotEmpty() && it !in MaterialPurchase.MATERIALS }
            .distinct()
            .sorted()
}

class MaterialsViewModel : ViewModel() {

    private val repo = MaterialRepository()
    private val _state = MutableStateFlow(MaterialsUiState())
    val state: StateFlow<MaterialsUiState> = _state.asStateFlow()

    private var paymentsJob: Job? = null

    init {
        viewModelScope.launch {
            repo.observePurchases()
                .catch { e ->
                    _state.update { it.copy(loading = false, error = e.message) }
                }
                .collect { list ->
                    _state.update { it.copy(loading = false, purchases = list, error = null) }
                }
        }
        viewModelScope.launch {
            repo.observePrices()
                .catch { /* prices are optional; don't break the purchase list */ }
                .collect { map -> _state.update { it.copy(prices = map) } }
        }
    }

    // ---- Filters ----
    fun setFilterMaterial(m: String?) = _state.update { it.copy(filterMaterial = m) }
    fun setFilterStatus(s: PayStatus?) = _state.update { it.copy(filterStatus = s) }
    fun clearFilters() =
        _state.update { it.copy(filterMaterial = null, filterStatus = null) }

    // ---- Open / close a purchase ----
    fun open(id: String) {
        paymentsJob?.cancel()
        _state.update { it.copy(openId = id, payments = emptyList()) }
        paymentsJob = viewModelScope.launch {
            repo.observePayments(id)
                .catch { e -> _state.update { it.copy(message = e.message) } }
                .collect { list ->
                    _state.update {
                        it.copy(payments = list.sortedByDescending { p -> p.createdAt })
                    }
                }
        }
    }

    fun close() {
        paymentsJob?.cancel()
        _state.update { it.copy(openId = null, payments = emptyList()) }
    }

    // ---- Saving ----
    private fun launchSave(success: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            block()
                .onSuccess { _state.update { s -> s.copy(message = success) } }
                .onFailure { e ->
                    _state.update { s -> s.copy(message = e.message ?: "Could not save") }
                }
            _state.update { it.copy(saving = false) }
        }
    }

    private fun check(
        date: LocalDate,
        material: String,
        supplier: String,
        quantity: Double,
        price: Double,
        total: Long,
        balance: Long = 0L
    ): String? = when {
        date.isAfter(LocalDate.now()) -> "Future dates are not allowed"
        material.isBlank() -> "Enter the material name"
        supplier.isBlank() -> "Enter the supplier name"
        quantity <= 0.0 -> "Enter the quantity"
        price <= 0.0 -> "Enter the price per 1 kg"
        total <= 0L -> "Total is 0. Check quantity and price"
        balance < 0L || balance > total -> "Balance cannot be more than the total"
        else -> null
    }

    fun addPurchase(
        date: LocalDate,
        material: String,
        supplier: String,
        quantity: Double,
        unit: String,
        pricePerKg: Double,
        totalAmount: Long,
        purchasedBy: String,
        note: String,
        balance: Long,
        userName: String
    ) {
        check(date, material, supplier, quantity, pricePerKg, totalAmount, balance)?.let { err ->
            _state.update { it.copy(message = err) }
            return
        }
        launchSave("Purchase saved") {
            repo.addPurchase(
                date.toString(), material.trim(), supplier.trim(), quantity, unit.trim(),
                pricePerKg, totalAmount, purchasedBy, note.trim(), balance, userName
            )
        }
    }

    fun updatePurchase(
        id: String,
        date: LocalDate,
        material: String,
        supplier: String,
        quantity: Double,
        unit: String,
        pricePerKg: Double,
        totalAmount: Long,
        purchasedBy: String,
        note: String,
        userName: String
    ) {
        check(date, material, supplier, quantity, pricePerKg, totalAmount)?.let { err ->
            _state.update { it.copy(message = err) }
            return
        }
        launchSave("Purchase updated") {
            repo.updatePurchase(
                id, date.toString(), material.trim(), supplier.trim(), quantity, unit.trim(),
                pricePerKg, totalAmount, purchasedBy, note.trim(), userName
            )
        }
    }

    /** Deletes one purchase (and its payments). Saved prices are not touched. */
    fun deletePurchase(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            repo.deletePurchase(id)
                .onSuccess {
                    if (_state.value.openId == id) close()
                    _state.update { s -> s.copy(message = "Purchase deleted") }
                }
                .onFailure { e ->
                    _state.update { s -> s.copy(message = e.message ?: "Could not delete") }
                }
            _state.update { it.copy(saving = false) }
        }
    }

    fun addPayment(
        purchaseId: String,
        amount: Long,
        date: LocalDate,
        note: String,
        userName: String
    ) {
        if (date.isAfter(LocalDate.now())) {
            _state.update { it.copy(message = "Future dates are not allowed") }
            return
        }
        launchSave("Payment recorded") {
            repo.addPayment(purchaseId, amount, date.toString(), note.trim(), userName)
        }
    }

    fun reversePayment(
        purchaseId: String,
        paymentId: String,
        note: String,
        userName: String
    ) {
        launchSave("Payment reversed") {
            repo.reversePayment(purchaseId, paymentId, note.trim(), userName)
        }
    }

    fun messageShown() = _state.update { it.copy(message = null) }
}