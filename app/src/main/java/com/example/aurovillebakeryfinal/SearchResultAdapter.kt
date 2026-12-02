package com.example.aurovillebakeryfinal

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class SearchResultAdapter(
    private val results: ArrayList<Product>,
    private val onAdd: (Product) -> Unit,
    private val onTap: (Product) -> Unit
) : RecyclerView.Adapter<SearchResultAdapter.VH>() {

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val img: ImageView = view.findViewById(R.id.imgSearchProduct)
        val name: TextView = view.findViewById(R.id.tvSearchProductName)
        val price: TextView = view.findViewById(R.id.tvSearchProductPrice)
        val btnAdd: TextView = view.findViewById(R.id.btnSearchAdd)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_search_result, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val product = results[position]
        holder.img.setImageResource(product.getImageResId(holder.itemView.context))
        holder.name.text = product.name
        holder.price.text = String.format("₹%.0f", product.price)

        holder.btnAdd.setOnClickListener { onAdd(product) }
        holder.itemView.setOnClickListener { onTap(product) }
    }

    override fun getItemCount(): Int = results.size

    fun updateResults(newResults: List<Product>) {
        results.clear()
        results.addAll(newResults)
        notifyDataSetChanged()
    }
}
