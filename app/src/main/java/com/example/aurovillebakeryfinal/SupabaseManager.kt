package com.example.aurovillebakeryfinal

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.serialization.json.Json

object SupabaseManager {

    private const val SUPABASE_URL = "https://skthdbliavyjmwkoixhu.supabase.co"
    private const val SUPABASE_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InNrdGhkYmxpYXZ5am13a29peGh1Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzE5ODE3NDksImV4cCI6MjA4NzU1Nzc0OX0.eiDSCIW0kpEg18xs6ed1ZpgXvkMF23MbEg6SjQNAUT4"

    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = SUPABASE_URL,
            supabaseKey = SUPABASE_KEY
        ) {
            defaultSerializer = KotlinXSerializer(Json { ignoreUnknownKeys = true })
            install(Auth)
            install(Postgrest)
            install(Realtime)
        }
    }

    /**
     * Atomic RPC to place an order, update stock, award loyalty points (crumbs), 
     * and clear the user's cart in one transaction.
     */
    suspend fun placeOrderRPC(
        userId: String,
        method: String,
        pickup: String,
        items: List<OrderItemData>
    ): String? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val response = client.postgrest.rpc(
                function = "place_order",
                parameters = PlaceOrderArgs(userId, method, pickup, items)
            )
            // Expecting JSON: {"success": true, "order_id": 123, "total": 450.0}
            response.data
        } catch (e: Exception) {
            android.util.Log.e("SupabaseManager", "RPC Error: ${e.message}")
            null
        }
    }
}

@kotlinx.serialization.Serializable
data class PlaceOrderArgs(
    @kotlinx.serialization.SerialName("p_user_id") val userId: String,
    @kotlinx.serialization.SerialName("p_method") val method: String,
    @kotlinx.serialization.SerialName("p_pickup") val pickup: String,
    @kotlinx.serialization.SerialName("p_items") val items: List<OrderItemData>
)

@kotlinx.serialization.Serializable
data class OrderItemData(
    @kotlinx.serialization.SerialName("product_id") val productId: Int,
    @kotlinx.serialization.SerialName("product_name") val productName: String,
    val price: Double,
    val quantity: Int,
    @kotlinx.serialization.SerialName("image_name") val imageName: String = ""
)

/** App-wide constants — single source of truth. */
object AppConstants {
    // UPI payment
    const val UPI_VPA  = "maniiiop23@oksbi"
    const val UPI_NAME = "Auroville Bakery"

    // Promo codes
    const val PROMO_FIRST_ORDER = "BAKE50"
    const val PROMO_FIRST_DISCOUNT_PCT = 50
    const val PROMO_ORGANIC = "ORGANIC20"
    const val PROMO_ORGANIC_DISCOUNT_PCT = 20
    const val PROMO_EOD = "EOD50"
    const val PROMO_EOD_DISCOUNT_PCT = 50

    // End-of-day discount start hour (24-hr, IST)
    const val EOD_HOUR_IST = 17  // 5 PM

    // Crumbs loyalty
    const val CRUMBS_PER_100_RS = 10
    const val CRUMBS_REDEEM_VALUE_RS = 50  // 50 crumbs = ₹50 off
}

