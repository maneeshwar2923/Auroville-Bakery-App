package com.example.aurovillebakeryfinal

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * CartManager — manages cart items via Supabase `cart_items` table.
 * All operations are suspending functions for async network calls.
 */
object CartManager {

    private val supabase = SupabaseManager.client

    private val cachedItems: ArrayList<CartItem> = ArrayList()

    @Serializable
    private data class CartInsert(
        @SerialName("user_id") val userId: String,
        @SerialName("product_id") val productId: Int,
        val name: String,
        val price: Double,
        @SerialName("image_name") val imageName: String,
        val quantity: Int
    )

    @Serializable
    private data class CartUpdate(
        val quantity: Int
    )

    private fun getCurrentUserId(): String? {
        return supabase.auth.currentUserOrNull()?.id
    }

    suspend fun loadCart() = withContext(Dispatchers.IO) {
        val userId = getCurrentUserId() ?: return@withContext
        try {
            val items = supabase.postgrest["cart_items"]
                .select { filter { eq("user_id", userId) } }
                .decodeList<CartItem>()
            cachedItems.clear()
            cachedItems.addAll(items)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun addToCart(product: Product, quantity: Int = 1): String = withContext(Dispatchers.IO) {
        val userId = getCurrentUserId() ?: return@withContext "Please log in first"
        try {
            val existing = cachedItems.find { it.productId == product.id }
            if (existing != null) {
                val newQty = existing.quantity + quantity
                supabase.postgrest["cart_items"]
                    .update(CartUpdate(quantity = newQty)) {
                        filter { eq("id", existing.id) }
                    }
                existing.quantity = newQty
                return@withContext "${product.name} quantity: $newQty"
            } else {
                val insert = CartInsert(
                    userId = userId,
                    productId = product.id,
                    name = product.name,
                    price = product.price,
                    imageName = product.imageName,
                    quantity = quantity
                )
                val inserted = supabase.postgrest["cart_items"]
                    .insert(insert) { select() }
                    .decodeSingle<CartItem>()
                cachedItems.add(inserted)
                return@withContext "${product.name} added to cart!"
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext "Error adding to cart"
        }
    }

    suspend fun incrementQuantity(index: Int): String = withContext(Dispatchers.IO) {
        if (index !in cachedItems.indices) return@withContext "Item not found"
        try {
            val item = cachedItems[index]
            val newQty = item.quantity + 1
            supabase.postgrest["cart_items"]
                .update(CartUpdate(quantity = newQty)) {
                    filter { eq("id", item.id) }
                }
            item.quantity = newQty
            return@withContext "${item.name} × $newQty"
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext "Error updating quantity"
        }
    }

    suspend fun decrementQuantity(index: Int): String = withContext(Dispatchers.IO) {
        if (index !in cachedItems.indices) return@withContext "Item not found"
        try {
            val item = cachedItems[index]
            if (item.quantity <= 1) {
                supabase.postgrest["cart_items"]
                    .delete { filter { eq("id", item.id) } }
                cachedItems.removeAt(index)
                return@withContext "${item.name} removed from cart"
            } else {
                val newQty = item.quantity - 1
                supabase.postgrest["cart_items"]
                    .update(CartUpdate(quantity = newQty)) {
                        filter { eq("id", item.id) }
                    }
                item.quantity = newQty
                return@withContext "${item.name} × $newQty"
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext "Error updating quantity"
        }
    }

    suspend fun removeFromCart(index: Int): String = withContext(Dispatchers.IO) {
        if (index !in cachedItems.indices) return@withContext "Item not found"
        try {
            val item = cachedItems[index]
            supabase.postgrest["cart_items"]
                .delete { filter { eq("id", item.id) } }
            cachedItems.removeAt(index)
            return@withContext "${item.name} removed from cart"
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext "Error removing item"
        }
    }

    fun getCartItems(): ArrayList<CartItem> = cachedItems

    fun getCartTotal(): String {
        val total = cachedItems.sumOf { it.lineTotal() }
        return String.format("%.2f", total)
    }

    fun getCartCount(): Int = cachedItems.sumOf { it.quantity }

    suspend fun clearCart() = withContext(Dispatchers.IO) {
        val userId = getCurrentUserId() ?: return@withContext
        try {
            supabase.postgrest["cart_items"]
                .delete { filter { eq("user_id", userId) } }
            cachedItems.clear()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
