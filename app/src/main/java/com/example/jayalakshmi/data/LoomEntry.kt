package com.example.jayalakshmi.data

/**
 * One day's production of one loom.
 * Document ID in Firestore = "loom{N}_{date}", e.g. "loom3_2026-12-01".
 * This makes duplicates for the same loom + date impossible.
 */
data class LoomEntry(
    val id: String = "",
    val loomNumber: Int = 1,          // 1..6
    val date: String = "",            // "yyyy-MM-dd"
    val sarees: Int = 0,
    val createdBy: String = "",       // member name, e.g. "Pavan"
    val createdAt: Long = 0L,         // millis
    val updatedBy: String = "",
    val updatedAt: Long = 0L
) {
    companion object {
        const val LOOM_COUNT = 6

        fun makeId(loomNumber: Int, date: String): String =
            "loom${loomNumber}_$date"
    }
}