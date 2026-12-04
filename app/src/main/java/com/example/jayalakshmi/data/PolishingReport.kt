package com.example.jayalakshmi.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ReportGivenRow(
    val batchNo: String,
    val date: String,
    val quantity: Int,
    val givenBy: String,
    val provider: String,
    val cost: Long,
    val paid: Long,          // paid up to the report date
    val outstanding: Long,
    val collected: Int,      // collected up to the report date
    val atShop: Int,
    val collectors: List<String> = emptyList()
)

data class ReportPaymentRow(
    val batchNo: String,
    val date: String,
    val amount: Long,
    val mode: String,
    val recordedBy: String,
    val note: String,
    val additional: Boolean, // false = paid at the time of giving
    val reversed: Boolean,
    val createdAt: Long
)

data class ReportCollectionRow(
    val batchNo: String,
    val date: String,
    val quantity: Int,
    val givenBy: String,
    val collectedBy: String,
    val recordedBy: String,
    val note: String,
    val reversed: Boolean,
    val createdAt: Long
)

data class ReportLoomRow(
    val loom: Int,
    val produced: Int
)

/** One line of the date-wise monthly table. Each date is separate. */
data class ReportDayRow(
    val date: String,
    val produced: Int,
    val given: Int,
    val givenBy: String,
    val cost: Long,
    val paid: Long,
    val balance: Long,
    val collected: Int,
    val collectedBy: String,
    val status: CollectStatus?   // null when nothing was given that day
)

data class PolishingMonthReport(
    val title: String,       // "December 2026"
    val asOf: String,        // report date: month end, or today for the current month
    val given: List<ReportGivenRow>,
    val payments: List<ReportPaymentRow>,
    val collections: List<ReportCollectionRow>,
    val looms: List<ReportLoomRow>,
    val totalProduced: Int,
    val totalGiven: Int,
    val totalCollected: Int,
    val totalPending: Int,
    val totalCost: Long,         // polishing expenditure for batches given this month
    val totalPaidInMonth: Long,  // all payments dated in this month
    val totalOutstanding: Long,  // everything still owed, as at the report date
    val days: List<ReportDayRow> = emptyList()
)

private val TITLE_FMT = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

/** Pure calculation. Reversed payments/collections are listed but never counted. */
fun buildPolishingReport(
    month: YearMonth,
    today: LocalDate,
    production: List<ProductionRow>,
    batches: List<PolishingBatch>,
    payments: Map<String, List<MaterialPayment>>,
    collections: Map<String, List<PolishCollection>>
): PolishingMonthReport {
    val start = month.atDay(1).toString()
    val endDate = month.atEndOfMonth()
    val end = endDate.toString()
    val asOf = (if (endDate.isAfter(today)) today else endDate).toString()
    fun inMonth(d: String) = d >= start && d <= end

    val upToEnd = batches.filter { it.date <= end }

    val payRows = ArrayList<ReportPaymentRow>()
    val paidAsOf = HashMap<String, Long>()
    val colRows = ArrayList<ReportCollectionRow>()
    val collectedAsOf = HashMap<String, Int>()
    val collectorsAsOf = HashMap<String, MutableList<String>>()

    for (b in upToEnd) {
        val pays = payments[b.id].orEmpty()
        val revPay = pays.filter { it.type == "reversal" }.map { it.reversesId }.toSet()
        for (p in pays.filter { it.type == "payment" }) {
            val reversed = p.id in revPay
            if (!reversed && p.date <= asOf) {
                paidAsOf[b.id] = (paidAsOf[b.id] ?: 0L) + p.amount
            }
            if (inMonth(p.date)) {
                payRows.add(
                    ReportPaymentRow(
                        batchNo = b.batchNo, date = p.date,
                        amount = p.amount, mode = p.mode, recordedBy = p.createdBy,
                        note = p.note, additional = p.note != INITIAL_PAYMENT_NOTE,
                        reversed = reversed, createdAt = p.createdAt
                    )
                )
            }
        }

        val cols = collections[b.id].orEmpty()
        val revCol = cols.filter { it.type == "reversal" }.map { it.reversesId }.toSet()
        for (c in cols.filter { it.type == "collection" }) {
            val reversed = c.id in revCol
            if (!reversed && c.date <= asOf) {
                collectedAsOf[b.id] = (collectedAsOf[b.id] ?: 0) + c.quantity
                collectorsAsOf.getOrPut(b.id) { ArrayList() }.add(c.collectedBy)
            }
            if (inMonth(c.date)) {
                colRows.add(
                    ReportCollectionRow(
                        batchNo = b.batchNo, date = c.date,
                        quantity = c.quantity,
                        givenBy = c.givenBy.ifBlank { b.givenBy },
                        collectedBy = c.collectedBy, recordedBy = c.createdBy,
                        note = c.note, reversed = reversed, createdAt = c.createdAt
                    )
                )
            }
        }
    }

    payRows.sortWith(compareBy<ReportPaymentRow>({ it.date }, { it.createdAt }))
    colRows.sortWith(compareBy<ReportCollectionRow>({ it.date }, { it.createdAt }))

    val givenRows = upToEnd
        .filter { inMonth(it.date) }
        .sortedWith(compareBy<PolishingBatch>({ it.date }, { it.createdAt }))
        .map { b ->
            val paid = paidAsOf[b.id] ?: 0L
            val collected = collectedAsOf[b.id] ?: 0
            ReportGivenRow(
                batchNo = b.batchNo, date = b.date,
                quantity = b.quantity, givenBy = b.givenBy, provider = b.provider,
                cost = b.totalAmount, paid = paid, outstanding = b.totalAmount - paid,
                collected = collected, atShop = b.quantity - collected,
                collectors = collectorsAsOf[b.id].orEmpty()
            )
        }

    val loomRows = (1..6).map { loom ->
        ReportLoomRow(
            loom = loom,
            produced = production.filter { it.loom == loom && inMonth(it.date) }
                .sumOf { it.sarees }
        )
    }

    // ---- Date-wise table: one separate row per date ----
    val prodByDate = production.filter { inMonth(it.date) }
        .groupBy { it.date }
        .mapValues { e -> e.value.sumOf { it.sarees } }
    val givenByDate = givenRows.groupBy { it.date }
    val dayRows = (prodByDate.keys + givenByDate.keys).toSortedSet().map { dt ->
        val g = givenByDate[dt].orEmpty()
        val qty = g.sumOf { it.quantity }
        val coll = g.sumOf { it.collected }
        ReportDayRow(
            date = dt,
            produced = prodByDate[dt] ?: 0,
            given = qty,
            givenBy = g.map { it.givenBy }.filter { it.isNotBlank() }.distinct()
                .joinToString(", "),
            cost = g.sumOf { it.cost },
            paid = g.sumOf { it.paid },
            balance = g.sumOf { it.outstanding },
            collected = coll,
            collectedBy = g.flatMap { it.collectors }.filter { it.isNotBlank() }.distinct()
                .joinToString(", "),
            status = when {
                qty == 0 -> null
                coll >= qty -> CollectStatus.COLLECTED
                coll > 0 -> CollectStatus.PARTIAL
                else -> CollectStatus.SENT
            }
        )
    }

    return PolishingMonthReport(
        title = month.format(TITLE_FMT),
        asOf = asOf,
        given = givenRows,
        payments = payRows,
        collections = colRows,
        looms = loomRows,
        totalProduced = loomRows.sumOf { it.produced },
        totalGiven = givenRows.sumOf { it.quantity },
        totalCollected = colRows.filter { !it.reversed }.sumOf { it.quantity },
        totalPending = upToEnd.sumOf { it.quantity - (collectedAsOf[it.id] ?: 0) },
        totalCost = givenRows.sumOf { it.cost },
        totalPaidInMonth = payRows.filter { !it.reversed }.sumOf { it.amount },
        totalOutstanding = upToEnd.sumOf { it.totalAmount - (paidAsOf[it.id] ?: 0L) },
        days = dayRows
    )
}