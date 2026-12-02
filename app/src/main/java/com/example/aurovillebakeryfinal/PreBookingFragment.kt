package com.example.aurovillebakeryfinal

import android.app.TimePickerDialog
import android.os.Bundle
import android.telephony.SmsManager
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Calendar

class PreBookingFragment : Fragment() {

    private val TAG = "PreBookingFragment"

    private var discountAmount = 0.0
    private var currentCrumbs = 0
    private var isCrumbsRedeemed = false

    @Serializable
    private data class OrderInsert(
        @SerialName("user_id") val userId: String,
        @SerialName("total_amount") val totalAmount: Double,
        val status: String = "placed",
        @SerialName("payment_method") val paymentMethod: String,
        @SerialName("pickup_time") val pickupTime: String = "",
        @SerialName("special_instructions") val specialInstructions: String = ""
    )

    @Serializable
    private data class ProfileCrumbsUpdate(
        val crumbs: Int
    )

    @Serializable
    private data class ProfileInsert(
        val id: String,
        @SerialName("full_name") val fullName: String,
        val email: String,
        val phone: String,
        val crumbs: Int = 0
    )

    @Serializable
    private data class ProductStockUpdate(
        @SerialName("current_stock") val currentStock: Int
    )

    @Serializable
    private data class OrderItemInsert(
        @SerialName("order_id") val orderId: Int,
        @SerialName("product_id") val productId: Int,
        @SerialName("product_name") val productName: String,
        val price: Double,
        val quantity: Int,
        @SerialName("image_name") val imageName: String
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            discountAmount = it.getDouble("discountAmount", 0.0)
            currentCrumbs = it.getInt("currentCrumbs", 0)
            isCrumbsRedeemed = it.getBoolean("isCrumbsRedeemed", false)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_pre_booking, container, false)

        val btnBack = view.findViewById<ImageButton>(R.id.btnBack)
        val tvTotal = view.findViewById<TextView>(R.id.tvPreBookingTotal)
        val tvPickupTime = view.findViewById<TextView>(R.id.tvPreBookingPickupTime)
        val rbPayUpi = view.findViewById<RadioButton>(R.id.rbPayUpi)
        val btnConfirm = view.findViewById<View>(R.id.btnConfirmPreBooking)

        val subtotal = CartManager.getCartTotal().toDouble()
        val total = Math.max(0.0, subtotal - discountAmount)
        tvTotal.text = "₹${String.format("%.2f", total)}"

        btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        // Time Picker Dialog
        tvPickupTime.setOnClickListener {
            val cal = Calendar.getInstance()
            TimePickerDialog(requireContext(), R.style.BakeryDatePickerTheme,
                { _, hour, minute ->
                    val amPm = if (hour < 12) "AM" else "PM"
                    val h = if (hour % 12 == 0) 12 else hour % 12
                    tvPickupTime.text = String.format("%d:%02d %s", h, minute, amPm)
                },
                cal.get(Calendar.HOUR_OF_DAY),
                cal.get(Calendar.MINUTE),
                false
            ).show()
        }

        btnConfirm.setOnClickListener {
            val pickupTime = tvPickupTime.text.toString().trim()
            if (pickupTime.isEmpty() || pickupTime == "Tap to select pickup time") {
                Toast.makeText(requireContext(), "Please select a pickup time.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val isUpi = rbPayUpi.isChecked

            if (isUpi) {
                try {
                    val uri = android.net.Uri.parse("upi://pay?pa=${AppConstants.UPI_VPA}&pn=${android.net.Uri.encode(AppConstants.UPI_NAME)}&am=$total&cu=INR")
                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
                    startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), "No UPI app found. Please use Cash on Pickup.", Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
            }

            viewLifecycleOwner.lifecycleScope.launch {
                btnConfirm.isEnabled = false
                SessionHelper.restoreSession(requireContext())
                
                // Ensure cart is loaded (should be already, but safety first)
                if (CartManager.getCartItems().isEmpty()) {
                    CartManager.loadCart()
                }

                if (CartManager.getCartItems().isEmpty()) {
                    Toast.makeText(requireContext(), "Cart is empty.", Toast.LENGTH_LONG).show()
                    btnConfirm.isEnabled = true
                    parentFragmentManager.popBackStack()
                    return@launch
                }

                placeOrder(if (isUpi) "upi" else "cash", pickupTime, total)
            }
        }

        return view
    }

    private suspend fun placeOrder(paymentMethod: String, pickupTime: String, total: Double) {
        try {
            val userId = SupabaseManager.client.auth.currentUserOrNull()?.id ?: return
            
            val cartItems = CartManager.getCartItems()
            val rpcItems = cartItems.map { 
                OrderItemData(
                    productId = it.productId,
                    productName = it.name,
                    price = it.price,
                    quantity = it.quantity,
                    imageName = it.imageName
                )
            }

            // Atomic RPC Call
            val resultJson = SupabaseManager.placeOrderRPC(
                userId = userId,
                method = paymentMethod,
                pickup = pickupTime,
                items = rpcItems
            )

            if (resultJson == null) {
                throw Exception("Server failed to process the order. Please check your connection.")
            }

            // Locally clear cart after successful RPC
            CartManager.clearCart()

            // Send SMS confirmation (IO thread)
            withContext(Dispatchers.IO) {
                try {
                    val userProfile = SupabaseManager.client.postgrest["profiles"]
                        .select { filter { eq("id", userId) } }
                        .decodeList<UserProfile>()
                        .firstOrNull()

                    val userPhone = userProfile?.phone
                    if (!userPhone.isNullOrBlank() && userPhone.length >= 10) {
                        val smsBody = "Order Placed! Total: ₹$total. Pickup: $pickupTime. Thank you! — Auroville Bakery"
                        @Suppress("DEPRECATION")
                        SmsManager.getDefault().sendTextMessage(userPhone, null, smsBody, null, null)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "SMS error: ${e.message}")
                }
            }

            // Finish
            withContext(Dispatchers.Main) {
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, OrderSuccessFragment(), "OrderSuccessFragment")
                    .commitAllowingStateLoss()
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error: ${e.message}")
            Toast.makeText(requireContext(), "Order Failed: ${e.message}", Toast.LENGTH_LONG).show()
            view?.findViewById<View>(R.id.btnConfirmPreBooking)?.isEnabled = true
        }
    }
}
