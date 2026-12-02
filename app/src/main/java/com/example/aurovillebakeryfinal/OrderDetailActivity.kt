package com.example.aurovillebakeryfinal

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

class OrderDetailActivity : AppCompatActivity() {

    private val TAG = "OrderDetailActivity"
    private var orderId: Int = 0

    @Serializable
    private data class OrderStatusUpdate(
        val status: String
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_detail)

        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        btnBack.setOnClickListener { finish() }

        orderId = intent.getIntExtra("order_id", 0)
        val orderDate = intent.getStringExtra("order_date") ?: ""
        val orderStatus = intent.getStringExtra("order_status") ?: ""
        val orderTotal = intent.getDoubleExtra("order_total", 0.0)

        val tvDetailOrderId = findViewById<TextView>(R.id.tvDetailOrderId)
        val tvDetailOrderDate = findViewById<TextView>(R.id.tvDetailOrderDate)
        val tvDetailOrderStatus = findViewById<TextView>(R.id.tvDetailOrderStatus)
        val tvDetailOrderTotal = findViewById<TextView>(R.id.tvDetailOrderTotal)
        val tvDetailCrumbsEarned = findViewById<TextView>(R.id.tvDetailCrumbsEarned)
        val btnDetailCancelOrder = findViewById<Button>(R.id.btnDetailCancelOrder)

        tvDetailOrderId.text = "Order #$orderId"
        tvDetailOrderDate.text = "Date: ${orderDate.replace("T", " ").take(16)}"
        tvDetailOrderStatus.text = orderStatus.replaceFirstChar { it.uppercase() }
        tvDetailOrderTotal.text = String.format("₹%.2f", orderTotal)
        
        val crumbsEarned = (orderTotal / 10).toInt()
        tvDetailCrumbsEarned.text = getString(R.string.crumbs_earned, crumbsEarned)

        if (orderStatus.lowercase() == "cancelled") {
            tvDetailOrderStatus.setTextColor(Color.parseColor("#E57373")) // Red
            btnDetailCancelOrder.visibility = View.GONE
        } else {
            tvDetailOrderStatus.setTextColor(Color.parseColor("#81C784")) // Green
            if (orderStatus.lowercase() == "placed") {
                btnDetailCancelOrder.visibility = View.VISIBLE
            } else {
                btnDetailCancelOrder.visibility = View.GONE
            }
        }

        btnDetailCancelOrder.setOnClickListener {
            cancelOrder()
        }

        loadOrderItems()
    }

    @Serializable
    private data class ProfileCrumbsUpdate(
        val crumbs: Int
    )

    private fun cancelOrder() {
        lifecycleScope.launch {
            try {
                val userId = SupabaseManager.client.auth.currentUserOrNull()?.id ?: return@launch
                withContext(Dispatchers.IO) {
                    SupabaseManager.client.postgrest["orders"]
                        .update(OrderStatusUpdate(status = "cancelled")) {
                            filter {
                                eq("id", orderId)
                                eq("user_id", userId)
                            }
                        }
                    
                    // Deduct crumbs earned for this cancelled order
                    try {
                        val profile = SupabaseManager.client.postgrest["profiles"]
                            .select { filter { eq("id", userId) } }
                            .decodeSingleOrNull<UserProfile>()
                        
                        if (profile != null) {
                            val orderTotal = intent.getDoubleExtra("order_total", 0.0)
                            val crumbsEarned = (orderTotal / 10).toInt()
                            val newCrumbs = Math.max(0, profile.crumbs - crumbsEarned)
                            
                            SupabaseManager.client.postgrest["profiles"]
                                .update(ProfileCrumbsUpdate(newCrumbs)) { filter { eq("id", userId) } }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error deducting crumbs on cancel: ${e.message}")
                    }
                }
                Toast.makeText(this@OrderDetailActivity, "Order #$orderId cancelled.", Toast.LENGTH_SHORT).show()
                findViewById<TextView>(R.id.tvDetailOrderStatus).apply {
                    text = "Cancelled"
                    setTextColor(Color.parseColor("#E57373"))
                }
                findViewById<Button>(R.id.btnDetailCancelOrder).visibility = View.GONE
            } catch (e: Exception) {
                Log.e(TAG, "Error cancelling order: ${e.message}")
                Toast.makeText(this@OrderDetailActivity, "Could not cancel order", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadOrderItems() {
        lifecycleScope.launch {
            try {
                val items = withContext(Dispatchers.IO) {
                    SupabaseManager.client.postgrest["order_items"]
                        .select { filter { eq("order_id", orderId) } }
                        .decodeList<OrderItem>()
                }

                val container = findViewById<LinearLayout>(R.id.llOrderItemsContainer)
                container.removeAllViews()

                if (items.isEmpty()) {
                    val tv = TextView(this@OrderDetailActivity).apply {
                        text = "No items found."
                        setTextColor(Color.parseColor("#999999"))
                        textSize = 14f
                    }
                    container.addView(tv)
                    return@launch
                }

                for (item in items) {
                    val row = LinearLayout(this@OrderDetailActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        setPadding(0, 8, 0, 8)
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                    }

                    val nameQtyTv = TextView(this@OrderDetailActivity).apply {
                        text = "${item.productName} (x${item.quantity})"
                        setTextColor(Color.WHITE)
                        textSize = 15f
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    }

                    val priceTv = TextView(this@OrderDetailActivity).apply {
                        text = String.format("₹%.2f", item.price * item.quantity)
                        setTextColor(Color.parseColor("#CCCCCC"))
                        textSize = 15f
                    }

                    row.addView(nameQtyTv)
                    row.addView(priceTv)
                    container.addView(row)
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error loading order items: ${e.message}")
            }
        }
    }
}
