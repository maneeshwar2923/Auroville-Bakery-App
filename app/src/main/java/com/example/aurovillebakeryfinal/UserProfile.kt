package com.example.aurovillebakeryfinal

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * UserProfile model — maps to Supabase `profiles` table.
 */
@Serializable
data class UserProfile(
    val id: String = "",
    @SerialName("full_name")
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val newsletter: Boolean = true,
    @SerialName("created_at")
    val createdAt: String = "",
    val crumbs: Int = 0
)
