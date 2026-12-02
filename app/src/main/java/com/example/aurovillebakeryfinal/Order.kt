package com.example.aurovillebakeryfinal

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Order model — maps to Supabase `orders` table.
 */
@Serializable
data class Order(
    val id: Int = 0,
    @SerialName("user_id")
    val userId: String = "",
    @SerialName("total_amount")
    val totalAmount: Double = 0.0,
    val status: String = "placed",
    @SerialName("created_at")
    val createdAt: String = "",
    @SerialName("payment_method")
    val paymentMethod: String = "cash",
    @SerialName("pickup_time")
    val pickupTime: String = "",
    @SerialName("special_instructions")
    val specialInstructions: String = ""
)

/**
 * OrderItem model — maps to Supabase `order_items` table.
 */
@Serializable
data class OrderItem(
    val id: Int = 0,
    @SerialName("order_id")
    val orderId: Int = 0,
    @SerialName("product_id")
    val productId: Int = 0,
    @SerialName("product_name")
    val productName: String = "",
    val price: Double = 0.0,
    val quantity: Int = 1,
    @SerialName("image_name")
    val imageName: String = ""
)
