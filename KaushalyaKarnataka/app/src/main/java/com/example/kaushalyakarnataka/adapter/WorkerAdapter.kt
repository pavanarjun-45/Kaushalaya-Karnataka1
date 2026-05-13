package com.example.kaushalyakarnataka.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RatingBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.kaushalyakarnataka.R
import com.example.kaushalyakarnataka.data.Worker
import com.example.kaushalyakarnataka.util.CategoryUtils
import com.google.android.material.button.MaterialButton

class WorkerAdapter(
    private var workers: List<Worker>,
    private val onWorkerClick: (Worker) -> Unit,
    private val onHireMeClick: (Worker) -> Unit
) : RecyclerView.Adapter<WorkerAdapter.WorkerViewHolder>() {

    inner class WorkerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvAvatarInitial: TextView = itemView.findViewById(R.id.tvAvatarInitial)
        val tvWorkerName: TextView    = itemView.findViewById(R.id.tvWorkerName)
        val tvVerified: TextView      = itemView.findViewById(R.id.tvVerified)
        val tvCategory: TextView      = itemView.findViewById(R.id.tvCategory)
        val tvLocation: TextView      = itemView.findViewById(R.id.tvLocation)
        val tvBio: TextView           = itemView.findViewById(R.id.tvBio)
        val ratingBar: RatingBar      = itemView.findViewById(R.id.ratingBar)
        val tvRatingCount: TextView   = itemView.findViewById(R.id.tvRatingCount)
        val btnHireMe: MaterialButton = itemView.findViewById(R.id.btnHireMe)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WorkerViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_worker_card, parent, false)
        return WorkerViewHolder(view)
    }

    override fun onBindViewHolder(holder: WorkerViewHolder, position: Int) {
        val worker  = workers[position]
        val context = holder.itemView.context

        // Avatar initial
        holder.tvAvatarInitial.text = worker.name.firstOrNull()?.uppercase() ?: "?"

        // Basic fields
        holder.tvWorkerName.text = worker.name
        holder.tvLocation.text   = "📍 ${worker.location}"
        holder.tvBio.text        = worker.description.ifBlank { worker.price }

        // ── Category badge with icon ──────────────────────────────────────────
        holder.tvCategory.text = worker.category

        // White text on dark badge
        holder.tvCategory.setTextColor(ContextCompat.getColor(context, R.color.white))

        // drawableStart: category icon (16dp, white, already baked into the vector)
        val icon = CategoryUtils.getIcon(context, worker.category)
        icon?.setBounds(0, 0, icon.intrinsicWidth, icon.intrinsicHeight)
        holder.tvCategory.setCompoundDrawables(icon, null, null, null)
        holder.tvCategory.compoundDrawablePadding =
            context.resources.getDimensionPixelSize(R.dimen.category_icon_padding)

        // Verified badge
        holder.tvVerified.visibility = if (worker.isVerified) View.VISIBLE else View.GONE

        // Price shown next to rating bar
        holder.ratingBar.rating = 0f
        holder.tvRatingCount.text = worker.price.ifBlank { "" }

        holder.itemView.setOnClickListener { onWorkerClick(worker) }
        holder.btnHireMe.setOnClickListener { onHireMeClick(worker) }
    }

    override fun getItemCount(): Int = workers.size

    fun updateData(newWorkers: List<Worker>) {
        workers = newWorkers
        notifyDataSetChanged()
    }
}
