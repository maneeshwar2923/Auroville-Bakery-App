package com.example.aurovillebakeryfinal

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Product model class — maps to Supabase `products` table.
 * Uses local drawable resource IDs for images.
 */
@Serializable
data class Product(
    val id: Int = 0,
    val name: String = "",
    val price: Double = 0.0,
    val category: String = "Uncategorized",
    val description: String = "",
    @SerialName("image_name")
    val imageName: String = "",
    @SerialName("current_stock")
    val currentStock: Int = 100,
    @SerialName("max_daily_stock")
    val maxDailyStock: Int = 100,
    @SerialName("stock_date")
    val stockDate: String? = null,
    @SerialName("is_available")
    val isAvailable: Boolean = true
) {
    /** Resolve local drawable resource by name at runtime */
    fun getImageResId(context: android.content.Context): Int {
        val resId = context.resources.getIdentifier(imageName, "drawable", context.packageName)
        return if (resId != 0) resId else R.drawable.croissant
    }
}
