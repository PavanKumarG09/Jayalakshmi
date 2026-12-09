package com.example.jayalakshmi.presentation.sarees

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jayalakshmi.data.Saree
import com.example.jayalakshmi.data.SareeCategory
import com.example.jayalakshmi.data.SareeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SareeUiState(
    val category: SareeCategory? = null,
    val loading: Boolean = false,
    val saving: Boolean = false,
    val sarees: List<Saree> = emptyList(),
    val openId: String? = null,
    val savedTick: Int = 0,
    val message: String? = null,
    val error: String? = null
) {
    val opened: Saree? get() = sarees.firstOrNull { it.id == openId }
}

class SareeViewModel : ViewModel() {

    private val repo = SareeRepository()
    private val _state = MutableStateFlow(SareeUiState())
    val state: StateFlow<SareeUiState> = _state.asStateFlow()

    private var job: Job? = null

    /** Shows only the sarees of this one type. */
    fun openCategory(c: SareeCategory) {
        job?.cancel()
        _state.update {
            it.copy(category = c, loading = true, sarees = emptyList(), openId = null, error = null)
        }
        job = viewModelScope.launch {
            repo.observeSarees(c.key)
                .catch { e -> _state.update { it.copy(loading = false, error = e.message) } }
                .collect { list ->
                    _state.update { it.copy(loading = false, sarees = list, error = null) }
                }
        }
    }

    fun closeCategory() {
        job?.cancel()
        _state.update {
            it.copy(category = null, sarees = emptyList(), openId = null, loading = false)
        }
    }

    fun open(id: String) = _state.update { it.copy(openId = id) }
    fun closeDetail() = _state.update { it.copy(openId = null) }
    fun messageShown() = _state.update { it.copy(message = null) }

    private fun say(msg: String) = _state.update { it.copy(message = msg) }

    private fun save(success: String, block: suspend () -> Result<Unit>) {
        if (_state.value.saving) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            block()
                .onSuccess {
                    _state.update { s -> s.copy(message = success, savedTick = s.savedTick + 1) }
                }
                .onFailure { e ->
                    _state.update { s -> s.copy(message = e.message ?: "Could not save") }
                }
            _state.update { it.copy(saving = false) }
        }
    }

    fun addSaree(name: String, price: Long, stock: Int, photo: String?, userName: String) {
        val c = _state.value.category ?: return
        when {
            photo.isNullOrBlank() -> return say("Add a saree photo")
            name.isBlank() -> return say("Enter the saree name")
            price <= 0L -> return say("Enter the price")
        }
        save("Saree added") {
            repo.addSaree(c.key, name, price, stock, photo ?: "", userName)
        }
    }

    fun updateSaree(
        id: String, name: String, price: Long, stock: Int, photo: String?, userName: String
    ) {
        when {
            name.isBlank() -> return say("Enter the saree name")
            price <= 0L -> return say("Enter the price")
        }
        save("Saree updated") { repo.updateSaree(id, name, price, stock, photo, userName) }
    }

    /** Deletes only the saree with this id. */
    fun deleteSaree(id: String) {
        if (_state.value.saving) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            repo.deleteSaree(id)
                .onSuccess {
                    // The live listener removes it from the list at once, and
                    // 'opened' becomes null, so the screen returns to the list.
                    _state.update { s -> s.copy(message = "Saree deleted successfully") }
                }
                .onFailure { e ->
                    _state.update { s ->
                        s.copy(message = "Could not delete saree: ${e.message ?: "unknown error"}")
                    }
                }
            _state.update { it.copy(saving = false) }
        }
    }
}