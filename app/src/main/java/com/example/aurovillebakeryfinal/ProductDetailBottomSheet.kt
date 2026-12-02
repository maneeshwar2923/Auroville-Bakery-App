package com.example.aurovillebakeryfinal

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton

class ProductDetailBottomSheet : BottomSheetDialogFragment() {

    var product: Product? = null
    var initialQuantity: Int = 1
    var onAddToCart: ((Product, Int) -> Unit)? = null

    private var currentQty = 1

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.bottom_sheet_product_detail, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val prod = product
        if (prod == null) {
            dismiss()
            return
        }

        currentQty = Math.max(1, initialQuantity)
        
        // UI References
        val imgProduct: ImageView = view.findViewById(R.id.bsImgProduct)
        val tvCategory: TextView = view.findViewById(R.id.bsTvCategory)
        val tvProductName: TextView = view.findViewById(R.id.bsTvProductName)
        val tvProductPrice: TextView = view.findViewById(R.id.bsTvProductPrice)
        val tvProductStock: TextView = view.findViewById(R.id.bsTvProductStock)
        val tvDescription: TextView = view.findViewById(R.id.bsTvDescription)
        val btnMinus: ImageButton = view.findViewById(R.id.bsBtnMinus)
        val btnPlus: ImageButton = view.findViewById(R.id.bsBtnPlus)
        val tvQuantity: TextView = view.findViewById(R.id.bsTvQuantity)
        val btnAddToCart: MaterialButton = view.findViewById(R.id.bsBtnAddToCart)

        // Bind Static Data
        tvCategory.text = prod.category
        tvProductName.text = prod.name
        tvProductPrice.text = String.format("₹%.2f", prod.price)
        tvDescription.text = if (prod.description.isNotBlank()) prod.description else "Freshly baked out of the oven every day!"
        
        context?.let { ctx ->
            imgProduct.setImageResource(prod.getImageResId(ctx))
        }

        // Bind Stock Data
        val currentStock = prod.currentStock
        if (currentStock <= 0) {
            tvProductStock.text = "Sold Out Today"
            tvProductStock.setTextColor(android.graphics.Color.parseColor("#E57373"))
            btnAddToCart.isEnabled = false
            btnAddToCart.text = "Sold Out"
            btnMinus.isEnabled = false
            btnPlus.isEnabled = false
            currentQty = 0
            tvQuantity.text = "0"
        } else {
            if (currentStock < 15) {
                tvProductStock.text = "Only $currentStock left today!"
                tvProductStock.setTextColor(android.graphics.Color.parseColor("#FFCC80"))
            } else {
                tvProductStock.text = "Available: $currentStock"
                tvProductStock.setTextColor(android.graphics.Color.parseColor("#81C784"))
            }
            
            // Adjust current qty if it exceeds stock
            currentQty = Math.min(currentQty, currentStock)
            tvQuantity.text = currentQty.toString()
            updateAddToCartText(btnAddToCart, prod.price, currentQty)

            // Stepper Logic
            btnMinus.setOnClickListener {
                if (currentQty > 1) {
                    currentQty--
                    tvQuantity.text = currentQty.toString()
                    updateAddToCartText(btnAddToCart, prod.price, currentQty)
                }
            }

            btnPlus.setOnClickListener {
                if (currentQty < currentStock) {
                    currentQty++
                    tvQuantity.text = currentQty.toString()
                    updateAddToCartText(btnAddToCart, prod.price, currentQty)
                } else {
                    Toast.makeText(context, "Max stock limit ($currentStock) reached.", Toast.LENGTH_SHORT).show()
                }
            }

            // Checkout Logic
            btnAddToCart.setOnClickListener {
                onAddToCart?.invoke(prod, currentQty)
                Toast.makeText(context, "${prod.name} added to cart", Toast.LENGTH_SHORT).show()
                dismiss()
            }
        }
    }

    private fun updateAddToCartText(btn: MaterialButton, price: Double, qty: Int) {
        val total = price * qty
        btn.text = String.format("Add to Cart · ₹%.0f", total)
    }
}
