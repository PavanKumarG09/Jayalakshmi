package com.example.jayalakshmi.data

/** The five saree types. key is what is saved in Firebase. */
enum class SareeCategory(val key: String, val label: String) {
    BROKET_41("broket41", "4/1 Broket"),
    BUTTA_41("butta41", "4/1 Butta"),
    SELF("self", "Self"),
    KADIYAL_BUTTA("kadiyalButta", "Kadiyal Butta"),
    KADIYAL_BROKET("kadiyalBroket", "Kadiyal Broket");

    companion object {
        fun fromKey(key: String): SareeCategory? = values().firstOrNull { it.key == key }
    }
}

data class Saree(
    val id: String = "",
    val category: String = "",     // SareeCategory.key
    val name: String = "",
    val price: Long = 0L,          // in rupees
    val stock: Int = 0,
    val photo: String = "",        // compressed photo as base64 text
    val createdBy: String = "",
    val createdAt: Long = 0L,
    val updatedBy: String = "",
    val updatedAt: Long = 0L
)

/** Largest photo text allowed in one record (Firestore limit is 1 MB per record). */
const val MAX_PHOTO_CHARS = 700_000