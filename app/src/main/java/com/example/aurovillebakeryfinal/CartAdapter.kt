package com.example.aurovillebakeryfinal

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

/**
 * CartAdapter — displays cart items with quantity controls.
 * Uses drawable name lookup for images.
 */
class CartAdapter(
    private val cartItems: ArrayList<CartItem>,
    private val onQuantityIncrement: (Int) -> Unit,
    private val onQuantityDecrement: (Int) -> Unit,
    private val onRemoveClick: (Int) -> Unit
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    inner class CartViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgCartItem: ImageView = itemView.findViewById(R.id.imgCartItem)
        val tvCartItemName: TextView = itemView.findViewById(R.id.tvCartItemName)
        val tvCartItemPrice: TextView = itemView.findViewById(R.id.tvCartItemPrice)
        val tvCartQuantity: TextView = itemView.findViewById(R.id.tvCartQuantity)
        val tvCartLineTotal: TextView = itemView.findViewById(R.id.tvCartLineTotal)
        val btnCartMinus: Button = itemView.findViewById(R.id.btnCartMinus)
        val btnCartPlus: Button = itemView.findViewById(R.id.btnCartPlus)
        val btnRemoveFromCart: Button = itemView.findViewById(R.id.btnRemoveFromCart)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_cart, parent, false)
        return CartViewHolder(view)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        val item = cartItems[position]

        holder.imgCartItem.setImageResource(item.getImageResId(holder.itemView.context))
        holder.tvCartItemName.text = item.name
        holder.tvCartItemPrice.text = String.format("₹%.2f each", item.price)
        holder.tvCartQuantity.text = item.quantity.toString()
        holder.tvCartLineTotal.text = String.format("₹%.2f", item.lineTotal())

        holder.btnCartMinus.setOnClickListener {
            val pos = holder.adapterPosition
            if (pos != RecyclerView.NO_POSITION) {
                onQuantityDecrement(pos)
            }
        }

        holder.btnCartPlus.setOnClickListener {
            val pos = holder.adapterPosition
            if (pos != RecyclerView.NO_POSITION) {
                onQuantityIncrement(pos)
            }
        }

        holder.btnRemoveFromCart.setOnClickListener {
            val pos = holder.adapterPosition
            if (pos != RecyclerView.NO_POSITION) {
                onRemoveClick(pos)
            }
        }
    }

    override fun getItemCount(): Int = cartItems.size
}
