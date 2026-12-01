package com.example.jayalakshmi.data

object MemberDirectory {
    // Replace with the real 10-digit mobile numbers used to create the accounts
    private val members = mapOf(
        "6360250191" to "Pavan",
        "9964332663" to "Charan",
        "9538255965" to "Anitha"
    )

    fun nameFor(mobile: String): String = members[mobile] ?: "Member"
}