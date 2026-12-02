package com.example.aurovillebakeryfinal

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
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
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.Calendar

class CustomCakeFragment : Fragment() {

    private val TAG = "CustomCakeFragment"

    private lateinit var spinnerFlavor: Spinner
    private lateinit var spinnerWeight: Spinner
    private lateinit var cbEggless: CheckBox
    private lateinit var etCakeMessage: EditText
    private lateinit var tvPickupDate: TextView
    private lateinit var tvPickupTime: TextView
    private lateinit var tvCakeTotal: TextView
    private lateinit var rgCakePayment: RadioGroup
    private lateinit var rbCakeUpi: RadioButton
    private lateinit var btnPrebookCake: Button

    private var currentTotal = 800.0

    @Serializable
    private data class OrderInsert(
        @SerialName("user_id") val userId: String,
        @SerialName("total_amount") val totalAmount: Double,
        val status: String = "placed",
        @SerialName("payment_method") val paymentMethod: String,
        @SerialName("pickup_time") val pickupTime: String,
        @SerialName("special_instructions") val specialInstructions: String
    )



    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_custom_cake, container, false)

        spinnerFlavor = view.findViewById(R.id.spinnerFlavor)
        spinnerWeight = view.findViewById(R.id.spinnerWeight)
        cbEggless = view.findViewById(R.id.cbEggless)
        etCakeMessage = view.findViewById(R.id.etCakeMessage)
        tvPickupDate = view.findViewById(R.id.tvPickupDate)
        tvPickupTime = view.findViewById(R.id.tvPickupTime)
        tvCakeTotal = view.findViewById(R.id.tvCakeTotal)
        rgCakePayment = view.findViewById(R.id.rgCakePayment)
        rbCakeUpi = view.findViewById(R.id.rbCakeUpi)
        btnPrebookCake = view.findViewById(R.id.btnPrebookCake)

        setupSpinners()
        setupListeners(view)

        return view
    }

    private fun setupSpinners() {
        val flavors = arrayOf("Chocolate Cake", "Red Velvet Cake", "Blueberry Cheesecake", "Carrot Cake", "Black Forest")
        val flavorAdapter = ArrayAdapter(requireContext(), R.layout.spinner_item, flavors)
        flavorAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item)
        spinnerFlavor.adapter = flavorAdapter

        val weights = arrayOf("0.5 kg", "1.0 kg", "1.5 kg", "2.0 kg", "3.0 kg")
        val weightAdapter = ArrayAdapter(requireContext(), R.layout.spinner_item, weights)
        weightAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item)
        spinnerWeight.adapter = weightAdapter
    }

    private fun setupListeners(view: View) {
        val updatePriceListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                calculatePrice()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        spinnerWeight.onItemSelectedListener = updatePriceListener
        cbEggless.setOnCheckedChangeListener { _, _ -> calculatePrice() }

        val btnCakeBack = view.findViewById<ImageButton>(R.id.btnCakeBack)
        btnCakeBack?.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        tvPickupDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            // Add 1 day buffer for custom cakes
            calendar.add(Calendar.DAY_OF_YEAR, 1)

            val datePickerDialog = DatePickerDialog(
                requireContext(),
                R.style.BakeryDatePickerTheme,
                { _, year, month, dayOfMonth ->
                    tvPickupDate.text = "$dayOfMonth/${month + 1}/$year"
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )
            datePickerDialog.datePicker.minDate = calendar.timeInMillis
            datePickerDialog.show()
        }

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

        btnPrebookCake.setOnClickListener {
            val dateText = tvPickupDate.text.toString()
            val timeText = tvPickupTime.text.toString()
            if (dateText == "Select Pickup Date" || dateText.isEmpty() ||
                timeText.isEmpty() || timeText == "Tap to select pickup time") {
                Toast.makeText(context, "Please select a valid pickup date and time", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val isUpi = rbCakeUpi.isChecked
            if (isUpi) {
                try {
                    val uri = Uri.parse("upi://pay?pa=bakery@upi&pn=Auroville+Bakery&am=$currentTotal&cu=INR")
                    val intent = Intent(Intent.ACTION_VIEW, uri)
                    startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(context, "No UPI app found. Please use Cash.", Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
            }

            btnPrebookCake.isEnabled = false
            lifecycleScope.launch {
                SessionHelper.restoreSession(requireContext())
                submitCustomOrder(if (isUpi) "upi" else "cash")
            }
        }
    }

    private fun calculatePrice() {
        val basePrice = 800.0 // 1kg base
        val weightMultiplier = when (spinnerWeight.selectedItemPosition) {
            0 -> 0.5 // 0.5kg
            1 -> 1.0 // 1.0kg
            2 -> 1.5 // 1.5kg
            3 -> 2.0 // 2.0kg
            4 -> 3.0 // 3.0kg
            else -> 1.0
        }
        
        var total = basePrice * weightMultiplier
        if (cbEggless.isChecked) {
            total += 100.0
        }
        
        currentTotal = total
        tvCakeTotal.text = "₹${String.format("%.2f", total)}"
    }

    private suspend fun submitCustomOrder(paymentMethod: String) {
        try {
            val userId = SupabaseManager.client.auth.currentUserOrNull()?.id ?: return

            val flavor = spinnerFlavor.selectedItem.toString()
            val weight = spinnerWeight.selectedItem.toString()
            val isEggless = cbEggless.isChecked
            val message = etCakeMessage.text.toString().trim()
            val pickup = "${tvPickupDate.text} at ${tvPickupTime.text}"
            
            val egglessText = if (isEggless) "(Eggless)" else "(With Egg)"
            val fullProductName = "Custom Cake: $flavor $weight $egglessText"
            
            val instructions = "$fullProductName | ${if (message.isNotEmpty()) "Msg: $message" else "No special message"}"

            // Insert custom order into orders table (no order_items — custom cakes don't map to a product)
            SupabaseManager.client.postgrest["orders"]
                .insert(OrderInsert(
                    userId = userId,
                    totalAmount = currentTotal,
                    paymentMethod = paymentMethod,
                    pickupTime = pickup,
                    specialInstructions = instructions
                ))

            Toast.makeText(requireContext(), "Custom Cake Pre-booked Successfully! 🎉", Toast.LENGTH_LONG).show()
            
            // Navigate to Order History
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, OrderHistoryFragment())
                .commitAllowingStateLoss()

        } catch (e: Exception) {
            Log.e(TAG, "Error submitting custom cake: ${e.message}")
            Toast.makeText(requireContext(), "Failed to book cake. Try again.", Toast.LENGTH_SHORT).show()
            btnPrebookCake.isEnabled = true
        }
    }
}
