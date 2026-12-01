package com.example.jayalakshmi.presentation.production

import com.example.jayalakshmi.data.LoomEntry
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class WeekPoint(
    val start: LocalDate,
    val label: String,
    val total: Int
)

object ProductionCalc {

    private val labelFormat = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

    /** Monday of the week that contains [d]. */
    fun weekStart(d: LocalDate): LocalDate =
        d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** Totals for Loom 1..6 between two dates (inclusive). */
    fun totalsBetween(
        entries: List<LoomEntry>,
        from: LocalDate,
        to: LocalDate
    ): List<Int> {
        val totals = IntArray(LoomEntry.LOOM_COUNT)
        for (e in entries) {
            val d = runCatching { LocalDate.parse(e.date) }.getOrNull() ?: continue
            if (d.isBefore(from) || d.isAfter(to)) continue
            if (e.loomNumber !in 1..LoomEntry.LOOM_COUNT) continue
            totals[e.loomNumber - 1] += e.sarees
        }
        return totals.toList()
    }

    fun weekTotals(entries: List<LoomEntry>, weekStart: LocalDate): List<Int> =
        totalsBetween(entries, weekStart, weekStart.plusDays(6))

    fun monthTotals(entries: List<LoomEntry>, month: java.time.YearMonth): List<Int> =
        totalsBetween(entries, month.atDay(1), month.atEndOfMonth())

    /** Last [count] weeks for one loom, oldest first, ending at [endWeekStart]. */
    fun weekPoints(
        entries: List<LoomEntry>,
        loom: Int,
        endWeekStart: LocalDate,
        count: Int = 6
    ): List<WeekPoint> =
        (count - 1 downTo 0).map { i ->
            val start = endWeekStart.minusWeeks(i.toLong())
            WeekPoint(
                start = start,
                label = start.format(labelFormat),
                total = weekTotals(entries, start)[loom - 1]
            )
        }

    fun formatRange(start: LocalDate): String {
        val end = start.plusDays(6)
        return "${start.format(labelFormat)} – ${end.format(labelFormat)} ${end.year}"
    }
}

