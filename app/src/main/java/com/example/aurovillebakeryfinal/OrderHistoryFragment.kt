package com.example.aurovillebakeryfinal

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import android.content.Intent
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * OrderHistoryFragment — displays past orders from Supabase.
 */
class OrderHistoryFragment : Fragment() {

    private val TAG = "OrderHistoryFragment"

    @Serializable
    private data class OrderStatusUpdate(
        val status: String
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_order_history, container, false)
        loadOrders(view)
        return view
    }

    private fun loadOrders(view: View) {
        val rvOrders = view.findViewById<RecyclerView>(R.id.rvOrders)
        val tvEmpty = view.findViewById<TextView>(R.id.tvOrdersEmpty)

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val userId = SupabaseManager.client.auth.currentUserOrNull()?.id ?: return@launch
                val orders = withContext(Dispatchers.IO) {
                    SupabaseManager.client.postgrest["orders"]
                        .select { filter { eq("user_id", userId) } }
                        .decodeList<Order>()
                        .sortedByDescending { it.createdAt }
                }

                if (orders.isEmpty()) {
                    tvEmpty.visibility = View.VISIBLE
                    rvOrders.visibility = View.GONE
                } else {
                    tvEmpty.visibility = View.GONE
                    rvOrders.visibility = View.VISIBLE
                    rvOrders.layoutManager = LinearLayoutManager(requireContext())
                    rvOrders.adapter = OrderAdapter(ArrayList(orders))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading orders: ${e.message}")
                Toast.makeText(context, "Error loading orders", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Simple adapter for order history list.
     */
    inner class OrderAdapter(
        private val orders: ArrayList<Order>
    ) : RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

        inner class OrderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val tvOrderId: TextView = itemView.findViewById(R.id.tvOrderId)
            val tvOrderDate: TextView = itemView.findViewById(R.id.tvOrderDate)
            val tvOrderTotal: TextView = itemView.findViewById(R.id.tvOrderTotal)
            val tvOrderStatus: TextView = itemView.findViewById(R.id.tvOrderStatus)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_order, parent, false)
            return OrderViewHolder(view)
        }

        override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
            val order = orders[position]
            holder.tvOrderId.text = "Order #${order.id}"
            holder.tvOrderDate.text = order.createdAt.take(10)
            holder.tvOrderTotal.text = String.format("₹%.2f", order.totalAmount)
            holder.tvOrderStatus.text = order.status.replaceFirstChar { it.uppercase() }

            if (order.status.lowercase() == "cancelled") {
                holder.tvOrderStatus.setTextColor(android.graphics.Color.parseColor("#E57373")) // Red
            } else {
                holder.tvOrderStatus.setTextColor(android.graphics.Color.parseColor("#81C784")) // Green
            }

            holder.itemView.setOnClickListener {
                val intent = Intent(requireContext(), OrderDetailActivity::class.java).apply {
                    putExtra("order_id", order.id)
                    putExtra("order_date", order.createdAt)
                    putExtra("order_total", order.totalAmount)
                    putExtra("order_status", order.status)
                }
                startActivity(intent)
            }
        }

        override fun getItemCount(): Int = orders.size
    }
}
