package com.example.aurovillebakeryfinal

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * CartItem model — maps to Supabase `cart_items` table.
 * Tracks product reference and quantity per user.
 */
@Serializable
data class CartItem(
    val id: Int = 0,
    @SerialName("user_id")
    val userId: String = "",
    @SerialName("product_id")
    val productId: Int = 0,
    val name: String = "",
    val price: Double = 0.0,
    @SerialName("image_name")
    val imageName: String = "",
    var quantity: Int = 1
) {
    fun lineTotal(): Double = price * quantity

    fun getImageResId(context: android.content.Context): Int {
        val resId = context.resources.getIdentifier(imageName, "drawable", context.packageName)
        return if (resId != 0) resId else R.drawable.croissant
    }
}
