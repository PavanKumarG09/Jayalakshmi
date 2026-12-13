package com.example.jayalakshmi.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jayalakshmi.data.HomeMatRow
import com.example.jayalakshmi.data.HomeOverview
import com.example.jayalakshmi.data.HomePolRow
import com.example.jayalakshmi.data.HomeProdRow
import com.example.jayalakshmi.data.HomeRepository
import com.example.jayalakshmi.data.LoomConfigRepository
import com.example.jayalakshmi.data.buildHomeOverview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

private class HomeRaw(
    val prod: List<HomeProdRow>,
    val mats: List<HomeMatRow>,
    val pols: List<HomePolRow>,
    val designs: Int
)

class HomeViewModel : ViewModel() {

    private val repo = HomeRepository()
    private val looms = LoomConfigRepository()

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

    private val rawFlow: Flow<HomeRaw> = combine(
        repo.production(),
        repo.materials(),
        repo.polishing(),
        repo.designCount()
    ) { prod, mats, pols, designs ->
        HomeRaw(prod, mats, pols, designs)
    }

    val overview: StateFlow<HomeOverview> = combine(
        rawFlow,
        looms.observeCount(),
        todayFlow
    ) { raw, loomCount, today ->
        buildHomeOverview(raw.prod, raw.mats, raw.pols, raw.designs, today, loomCount)
    }.stateIn(viewModelScope, SharingStarted.Lazily, HomeOverview())
}