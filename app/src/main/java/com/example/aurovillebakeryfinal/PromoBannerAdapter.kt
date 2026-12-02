package com.example.aurovillebakeryfinal

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView

data class PromoBanner(
    val title: String,
    val description: String,
    val bgColorHex: String,
    val titleColorHex: String,
    val descColorHex: String,
    val strokeColorHex: String,
    val bgImageRes: Int = 0     // 0 = no image, falls back to solid color
)

class PromoBannerAdapter(private val banners: List<PromoBanner>) :
    RecyclerView.Adapter<PromoBannerAdapter.BannerViewHolder>() {

    inner class BannerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val card: MaterialCardView = itemView as MaterialCardView
        val imgBg: ImageView? = itemView.findViewById(R.id.imgBannerBg)
        val tvTitle: TextView = itemView.findViewById(R.id.tvBannerTitle)
        val tvDesc: TextView = itemView.findViewById(R.id.tvBannerDesc)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BannerViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_promo_banner, parent, false)
        return BannerViewHolder(view)
    }

    override fun onBindViewHolder(holder: BannerViewHolder, position: Int) {
        val banner = banners[position]
        holder.tvTitle.text = banner.title
        holder.tvDesc.text = banner.description

        if (banner.bgImageRes != 0) {
            // Image banner — hide card background colour, show image
            holder.imgBg?.setImageResource(banner.bgImageRes)
            holder.imgBg?.visibility = View.VISIBLE
            holder.card.setCardBackgroundColor(android.graphics.Color.BLACK)
        } else {
            // Solid-color banner (fallback)
            holder.imgBg?.visibility = View.GONE
            holder.card.setCardBackgroundColor(android.graphics.Color.parseColor(banner.bgColorHex))
        }

        holder.tvTitle.setTextColor(android.graphics.Color.WHITE)
        holder.tvDesc.setTextColor(android.graphics.Color.parseColor("#E0E0E0"))
    }

    override fun getItemCount(): Int = banners.size
}
