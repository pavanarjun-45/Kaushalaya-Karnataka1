package com.example.kaushalyakarnataka.adapter

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.example.kaushalyakarnataka.R

class PortfolioAdapter(
    private var imageUris: List<String>
) : RecyclerView.Adapter<PortfolioAdapter.PortfolioViewHolder>() {

    inner class PortfolioViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivPortfolioPhoto: ImageView = itemView.findViewById(R.id.ivPortfolioPhoto)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PortfolioViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_portfolio_photo, parent, false)
        return PortfolioViewHolder(view)
    }

    override fun onBindViewHolder(holder: PortfolioViewHolder, position: Int) {
        val uriString = imageUris[position]
        try {
            holder.ivPortfolioPhoto.setImageURI(Uri.parse(uriString))
        } catch (e: Exception) {
            holder.ivPortfolioPhoto.setImageResource(R.drawable.ic_launcher_foreground)
        }
    }

    override fun getItemCount(): Int = imageUris.size

    fun updateData(newUris: List<String>) {
        imageUris = newUris
        notifyDataSetChanged()
    }
}
