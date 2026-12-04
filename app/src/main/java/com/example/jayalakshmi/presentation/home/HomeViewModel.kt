package com.example.jayalakshmi.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jayalakshmi.data.HomeOverview
import com.example.jayalakshmi.data.HomeRepository
import com.example.jayalakshmi.data.buildHomeOverview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

class HomeViewModel : ViewModel() {

    private val repo = HomeRepository()

    /** Emits today's date, and again after midnight, so "today" figures roll over. */
    private val todayFlow: Flow<LocalDate> = flow {
        var last = LocalDate.now()
        emit(last)
        while (true) {
            delay(20_000)
            val now = LocalDate.now()
            if (now != last) {
                last = now
                emit(now)
            }
        }
    }

    val overview: StateFlow<HomeOverview> = combine(
        repo.production(),
        repo.materials(),
        repo.polishing(),
        repo.designCount(),
        todayFlow
    ) { prod, mats, pols, designs, today ->
        buildHomeOverview(prod, mats, pols, designs, today)
    }.stateIn(viewModelScope, SharingStarted.Lazily, HomeOverview())
}