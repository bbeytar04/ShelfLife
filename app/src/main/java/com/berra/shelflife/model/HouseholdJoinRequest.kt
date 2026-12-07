
package com.berra.shelflife.model

data class HouseholdJoinRequest(
    val userId: String = "",
    val householdId: String = "",
    val inviteCode: String = "",
    val status: String = "pending",
    val createdAt: Long = 0L,
    val userName: String = "",
    val userEmail: String = ""
)
