package com.example.aurovillebakeryfinal

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

/**
 * ProductDetailActivity — displays product details.
 * Receives product data via Intent extras including Supabase fields.
 */
class ProductDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_detail)

        val imgProduct = findViewById<ImageView>(R.id.imgProductDetail)
        val tvName = findViewById<TextView>(R.id.tvDetailName)
        val tvPrice = findViewById<TextView>(R.id.tvDetailPrice)
        val tvDescription = findViewById<TextView>(R.id.tvDetailDescription)
        val btnAddToCart = findViewById<Button>(R.id.btnDetailAddToCart)
        val btnBack = findViewById<ImageButton>(R.id.btnBack)

        val productId = intent.getIntExtra("product_id", -1)
        val productName = intent.getStringExtra("product_name") ?: "Unknown Product"
        val productPrice = intent.getDoubleExtra("product_price", 0.0)
        val productImageName = intent.getStringExtra("product_image_name") ?: "croissant"
        val productDescription = intent.getStringExtra("product_description")
            ?: getString(R.string.product_description)
        val productCategory = intent.getStringExtra("product_category") ?: ""

        // Resolve drawable from name
        val imageResId = resources.getIdentifier(productImageName, "drawable", packageName)
        val finalResId = if (imageResId != 0) imageResId else R.drawable.croissant

        tvName.text = productName
        tvPrice.text = formatPrice(productPrice)
        tvDescription.text = productDescription
        imgProduct.setImageResource(finalResId)

        // Quantity stepper
        val tvQuantity = findViewById<TextView>(R.id.tvDetailQuantity)
        val btnMinus = findViewById<ImageButton>(R.id.btnDetailMinus)
        val btnPlus = findViewById<ImageButton>(R.id.btnDetailPlus)
        var quantity = 1

        btnMinus.setOnClickListener {
            if (quantity > 1) {
                quantity--
                tvQuantity.text = quantity.toString()
            }
        }

        btnPlus.setOnClickListener {
            quantity++
            tvQuantity.text = quantity.toString()
        }

        btnAddToCart.setOnClickListener {
            val product = Product(
                id = productId,
                name = productName,
                price = productPrice,
                imageName = productImageName,
                description = productDescription,
                category = productCategory
            )
            lifecycleScope.launch {
                repeat(quantity) {
                    CartManager.addToCart(product)
                }
                Toast.makeText(this@ProductDetailActivity, "Added $quantity × $productName to cart", Toast.LENGTH_SHORT).show()
            }
        }

        btnBack.setOnClickListener {
            finish()
        }
    }

    private fun formatPrice(price: Double): String {
        return String.format("₹%.2f", price)
    }
}
