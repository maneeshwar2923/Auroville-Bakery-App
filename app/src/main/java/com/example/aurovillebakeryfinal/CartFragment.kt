package com.example.aurovillebakeryfinal

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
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
 * CartFragment — displays cart items from Supabase with checkout.
 * Creates order records on checkout.
 */
class CartFragment : Fragment() {

    private val TAG = "CartFragment"

    private lateinit var rvCartItems: RecyclerView
    private lateinit var tvCartEmpty: TextView
    private lateinit var tvCartTotal: TextView
    private lateinit var tvCheckoutTotal: TextView
    private lateinit var checkoutSection: View
    private lateinit var btnCheckout: View

    private lateinit var promoSection: View
    private lateinit var etPromoCode: android.widget.EditText
    private lateinit var btnApplyPromo: View
    private lateinit var btnRemovePromo: View
    private lateinit var tvCrumbsActive: TextView
    private lateinit var btnRedeemCrumbs: com.google.android.material.button.MaterialButton
    private lateinit var btnRemoveCrumbs: View
    private lateinit var tvDiscountApplied: TextView
    private lateinit var tvCrumbsApplied: TextView

    private var promoDiscountAmount = 0.0
    private var crumbsDiscountAmount = 0.0
    private var currentCrumbs = 0
    private var isCrumbsRedeemed = false



    override fun onAttach(context: android.content.Context) {
        super.onAttach(context)
        Log.d(TAG, "onAttach: CartFragment attached to activity")
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        Log.d(TAG, "onCreateView: Creating CartFragment view")
        val view = inflater.inflate(R.layout.fragment_cart, container, false)

        rvCartItems = view.findViewById(R.id.rvCartItems)
        tvCartEmpty = view.findViewById(R.id.tvCartEmpty)
        tvCartTotal = view.findViewById(R.id.tvCartTotal)
        tvCheckoutTotal = view.findViewById(R.id.tvCheckoutTotal)
        checkoutSection = view.findViewById(R.id.checkoutSection)
        btnCheckout = view.findViewById(R.id.btnCheckout)
        val btnCartMenu = view.findViewById<View>(R.id.btnCartMenu)

        promoSection = view.findViewById(R.id.promoSection)
        etPromoCode = view.findViewById(R.id.etPromoCode)
        btnApplyPromo = view.findViewById(R.id.btnApplyPromo)
        btnRemovePromo = view.findViewById(R.id.btnRemovePromo)
        tvCrumbsActive = view.findViewById(R.id.tvCrumbsActive)
        btnRedeemCrumbs = view.findViewById(R.id.btnRedeemCrumbs)
        btnRemoveCrumbs = view.findViewById(R.id.btnRemoveCrumbs)
        tvDiscountApplied = view.findViewById(R.id.tvDiscountApplied)
        tvCrumbsApplied = view.findViewById(R.id.tvCrumbsApplied)

        // Load cart from Supabase
        viewLifecycleOwner.lifecycleScope.launch {
            CartManager.loadCart()
            loadProfileCrumbs()
            setupCartRecyclerView()
        }

        btnCartMenu.setOnClickListener { v -> showPopupMenu(v) }

        btnApplyPromo.setOnClickListener { applyPromoCode() }
        btnRemovePromo.setOnClickListener { removePromoCode() }
        btnRedeemCrumbs.setOnClickListener { applyCrumbsRedemption() }
        btnRemoveCrumbs.setOnClickListener { removeCrumbsRedemption() }

        btnCheckout.setOnClickListener {
            val items = CartManager.getCartItems()
            if (items.isNotEmpty()) {
                val bundle = Bundle().apply {
                    putDouble("discountAmount", promoDiscountAmount + crumbsDiscountAmount)
                    putInt("currentCrumbs", currentCrumbs)
                    putBoolean("isCrumbsRedeemed", isCrumbsRedeemed)
                }
                val fragment = PreBookingFragment().apply { arguments = bundle }
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, fragment, "PreBookingFragment")
                    .addToBackStack(null)
                    .commit()
            } else {
                Toast.makeText(requireContext(), "Your cart is empty!", Toast.LENGTH_SHORT).show()
            }
        }

        return view
    }

    private suspend fun loadProfileCrumbs() {
        try {
            val userId = SupabaseManager.client.auth.currentUserOrNull()?.id ?: return
            val profile = withContext(Dispatchers.IO) {
                SupabaseManager.client.postgrest["profiles"]
                    .select { filter { eq("id", userId) } }
                    .decodeSingleOrNull<UserProfile>()
            }
            if (profile != null) {
                currentCrumbs = profile.crumbs
                updateCrumbsUi()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun updateCrumbsUi() {
        tvCrumbsActive.text = "$currentCrumbs Crumbs Available (₹$currentCrumbs off)"
        if (currentCrumbs > 0 && !isCrumbsRedeemed) {
            btnRedeemCrumbs.isEnabled = true
            btnRemoveCrumbs.visibility = View.GONE
        } else if (isCrumbsRedeemed) {
            btnRedeemCrumbs.isEnabled = false
            btnRemoveCrumbs.visibility = View.VISIBLE
        } else {
            btnRedeemCrumbs.isEnabled = false
            btnRemoveCrumbs.visibility = View.GONE
        }
    }

    private fun applyPromoCode() {
        val code = etPromoCode.text.toString().trim()
        val subtotal = CartManager.getCartTotal().toDouble()
        
        viewLifecycleOwner.lifecycleScope.launch {
            if (code == "BAKE50") {
                try {
                    val userId = SupabaseManager.client.auth.currentUserOrNull()?.id ?: return@launch
                    val pastOrders = withContext(Dispatchers.IO) {
                        SupabaseManager.client.postgrest["orders"]
                            .select { filter { eq("user_id", userId) } }
                            .decodeList<Order>()
                    }
                    
                    if (pastOrders.isNotEmpty()) {
                        Toast.makeText(context, "BAKE50 is only valid for your first order!", Toast.LENGTH_LONG).show()
                        return@launch
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Promo validation error: ${e.message}")
                    Toast.makeText(context, "Could not verify promo code", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                promoDiscountAmount = subtotal * 0.5
                tvDiscountApplied.visibility = View.VISIBLE
                tvDiscountApplied.text = "Promo BAKE50 applied! 50% off."
                updateTotals()
                etPromoCode.isEnabled = false
                btnApplyPromo.isEnabled = false
                btnRemovePromo.visibility = View.VISIBLE
            } else if (code == "ORGANIC20") {
                promoDiscountAmount = subtotal * 0.2
                tvDiscountApplied.visibility = View.VISIBLE
                tvDiscountApplied.text = "Promo ORGANIC20 applied! 20% off."
                updateTotals()
                etPromoCode.isEnabled = false
                btnApplyPromo.isEnabled = false
                btnRemovePromo.visibility = View.VISIBLE
            } else {
                Toast.makeText(context, "Invalid promo code", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun removePromoCode() {
        promoDiscountAmount = 0.0
        etPromoCode.text.clear()
        etPromoCode.isEnabled = true
        btnApplyPromo.isEnabled = true
        btnRemovePromo.visibility = View.GONE
        tvDiscountApplied.visibility = View.GONE
        tvDiscountApplied.text = ""
        updateTotals()
    }

    private fun applyCrumbsRedemption() {
        if (currentCrumbs > 0 && !isCrumbsRedeemed) {
            crumbsDiscountAmount = currentCrumbs.toDouble()
            isCrumbsRedeemed = true
            updateCrumbsUi()
            tvCrumbsApplied.visibility = View.VISIBLE
            tvCrumbsApplied.text = "Redeemed $currentCrumbs Crumbs for ₹$currentCrumbs off."
            updateTotals()
        }
    }

    private fun removeCrumbsRedemption() {
        if (isCrumbsRedeemed) {
            crumbsDiscountAmount = 0.0
            isCrumbsRedeemed = false
            updateCrumbsUi()
            tvCrumbsApplied.visibility = View.GONE
            tvCrumbsApplied.text = ""
            updateTotals()
        }
    }



    private fun setupCartRecyclerView() {
        val cartItems = CartManager.getCartItems()

        if (cartItems.isEmpty()) {
            tvCartEmpty.visibility = View.VISIBLE
            rvCartItems.visibility = View.GONE
            tvCartTotal.text = ""
            checkoutSection.visibility = View.GONE
            promoSection.visibility = View.GONE
        } else {
            tvCartEmpty.visibility = View.GONE
            rvCartItems.visibility = View.VISIBLE
            checkoutSection.visibility = View.VISIBLE
            promoSection.visibility = View.VISIBLE
            updateTotals()

            val adapter = CartAdapter(
                cartItems = cartItems,
                onQuantityIncrement = { index ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        CartManager.incrementQuantity(index)
                        setupCartRecyclerView()
                    }
                },
                onQuantityDecrement = { index ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        CartManager.decrementQuantity(index)
                        setupCartRecyclerView()
                    }
                },
                onRemoveClick = { index ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        val message = CartManager.removeFromCart(index)
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                        setupCartRecyclerView()
                    }
                }
            )

            rvCartItems.layoutManager = LinearLayoutManager(requireContext())
            rvCartItems.adapter = adapter
        }
    }

    private fun updateTotals() {
        val subtotal = CartManager.getCartTotal().toDouble()
        val totalDiscount = promoDiscountAmount + crumbsDiscountAmount
        val finalTotal = Math.max(0.0, subtotal - totalDiscount)
        tvCartTotal.text = getString(R.string.cart_total, String.format("%.2f", finalTotal))
        tvCheckoutTotal.text = "₹${String.format("%.2f", finalTotal)}"
    }

    private fun showPopupMenu(anchorView: View) {
        val popupMenu = PopupMenu(requireContext(), anchorView)
        popupMenu.menuInflater.inflate(R.menu.popup_menu, popupMenu.menu)

        popupMenu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.popup_share -> {
                    Toast.makeText(requireContext(), getString(R.string.toast_share), Toast.LENGTH_SHORT).show()
                    true
                }
                R.id.popup_rate -> {
                    Toast.makeText(requireContext(), getString(R.string.toast_rate), Toast.LENGTH_SHORT).show()
                    true
                }
                R.id.popup_feedback -> {
                    Toast.makeText(requireContext(), getString(R.string.toast_feedback), Toast.LENGTH_SHORT).show()
                    true
                }
                else -> false
            }
        }

        popupMenu.show()
    }

    override fun onDetach() {
        super.onDetach()
        Log.d(TAG, "onDetach: CartFragment detached from activity")
    }
}
