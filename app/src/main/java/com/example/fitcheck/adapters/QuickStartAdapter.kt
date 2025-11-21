package com.example.fitcheck.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.fitcheck.R
import com.example.fitcheck.data.models.QuickStart

class QuickStartAdapter(
    private val items: List<QuickStart>,
    private val onItemClick: (QuickStart) -> Unit
) : RecyclerView.Adapter<QuickStartAdapter.QuickStartViewHolder>() {

    inner class QuickStartViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val icon: ImageView = itemView.findViewById(R.id.quickStartIcon)
        val name: TextView = itemView.findViewById(R.id.quickStartName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): QuickStartViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_quick_start, parent, false)
        return QuickStartViewHolder(view)
    }

    override fun onBindViewHolder(holder: QuickStartViewHolder, position: Int) {
        val item = items[position]
        holder.icon.setImageResource(item.iconRes)
        holder.name.text = item.name

        // 🔹 Add click listener here
        holder.itemView.setOnClickListener {
            onItemClick(item) // Calls the lambda in your fragment
        }
    }

    override fun getItemCount(): Int = items.size
}

