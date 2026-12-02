package com.example.aurovillebakeryfinal

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView

/**
 * ProductAdapter — displays products from Supabase.
 * Uses DiffUtil for efficient, jank-free list updates.
 * Image resource IDs are resolved once per ViewHolder creation (not per bind).
 */
class ProductAdapter(
    private val products: ArrayList<Product>,
    private val onAddToCart: (Product, Int) -> Unit,
    private val onItemClick: (Product) -> Unit,
    private val onItemLongClick: (Product, View) -> Unit
) : RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    private val quantities = HashMap<Int, Int>()

    inner class ProductViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgProduct: ImageView    = itemView.findViewById(R.id.imgProduct)
        val tvProductName: TextView  = itemView.findViewById(R.id.tvProductName)
        val tvProductPrice: TextView = itemView.findViewById(R.id.tvProductPrice)
        val btnAddToCart: Button     = itemView.findViewById(R.id.btnAddToCart)
        val btnMinus: ImageButton    = itemView.findViewById(R.id.btnMinus)
        val btnPlus: ImageButton     = itemView.findViewById(R.id.btnPlus)
        val tvQuantity: TextView     = itemView.findViewById(R.id.tvQuantity)
        val tvProductStock: TextView = itemView.findViewById(R.id.tvProductStock)
        // Cache the last resolved resId so we skip the lookup on re-binds of the same product
        var cachedProductId: Int = -1
        var cachedResId: Int = 0
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_product, parent, false)
        return ProductViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val product = products[position]

        // Only resolve drawable when product changes (avoids repeated context.resources lookup)
        if (holder.cachedProductId != product.id) {
            holder.cachedResId = product.getImageResId(holder.itemView.context)
            holder.cachedProductId = product.id
        }
        holder.imgProduct.setImageResource(holder.cachedResId)
        holder.tvProductName.text = product.name
        holder.tvProductPrice.text = String.format("₹%.2f", product.price)

        val currentStock = product.currentStock

        if (currentStock <= 0) {
            holder.tvProductStock.text = "Sold Out Today"
            holder.tvProductStock.setTextColor(android.graphics.Color.parseColor("#E57373"))
            holder.btnAddToCart.isEnabled = false
            holder.btnAddToCart.text = "Sold Out"
            holder.btnMinus.isEnabled = false
            holder.btnPlus.isEnabled = false
            holder.tvQuantity.text = "0"
        } else {
            holder.btnAddToCart.isEnabled = true
            holder.btnAddToCart.text = holder.itemView.context.getString(R.string.btn_add_to_cart)
            holder.btnMinus.isEnabled = true
            holder.btnPlus.isEnabled = true

            if (currentStock < 15) {
                holder.tvProductStock.text = "Only $currentStock left today!"
                holder.tvProductStock.setTextColor(android.graphics.Color.parseColor("#FFCC80"))
            } else {
                holder.tvProductStock.text = "Available: $currentStock"
                holder.tvProductStock.setTextColor(android.graphics.Color.parseColor("#81C784"))
            }

            val qty = quantities.getOrDefault(product.id, 1)
            val safeQty = qty.coerceIn(1, currentStock)
            holder.tvQuantity.text = safeQty.toString()
            quantities[product.id] = safeQty

            holder.btnMinus.setOnClickListener {
                val current = quantities.getOrDefault(product.id, 1)
                if (current > 1) {
                    quantities[product.id] = current - 1
                    holder.tvQuantity.text = (current - 1).toString()
                }
            }

            holder.btnPlus.setOnClickListener {
                val current = quantities.getOrDefault(product.id, 1)
                if (current < currentStock) {
                    quantities[product.id] = current + 1
                    holder.tvQuantity.text = (current + 1).toString()
                } else {
                    android.widget.Toast.makeText(
                        holder.itemView.context,
                        "Max stock limit ($currentStock) reached.",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }

            holder.btnAddToCart.setOnClickListener {
                val currentQty = quantities.getOrDefault(product.id, 1)
                onAddToCart(product, currentQty)
                quantities[product.id] = 1
                holder.tvQuantity.text = "1"
            }
        }

        holder.itemView.setOnClickListener { onItemClick(product) }
        holder.itemView.setOnLongClickListener { view ->
            onItemLongClick(product, view)
            true
        }
    }

    override fun getItemCount(): Int = products.size

    /** DiffUtil-powered update — only notifies changed rows, no full-list flash. */
    fun updateData(newProducts: List<Product>) {
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = products.size
            override fun getNewListSize() = newProducts.size
            override fun areItemsTheSame(oldPos: Int, newPos: Int) =
                products[oldPos].id == newProducts[newPos].id
            override fun areContentsTheSame(oldPos: Int, newPos: Int): Boolean {
                val old = products[oldPos]; val new = newProducts[newPos]
                return old.currentStock == new.currentStock &&
                       old.price == new.price &&
                       old.isAvailable == new.isAvailable
            }
        })
        products.clear()
        products.addAll(newProducts)
        diff.dispatchUpdatesTo(this)
    }

    fun updateList(newProducts: List<Product>) = updateData(newProducts)

    fun syncWithCart() {
        quantities.clear()
        CartManager.getCartItems().forEach { quantities[it.productId] = it.quantity }
        notifyItemRangeChanged(0, products.size)
    }
}


