package com.example.fitcheck.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.fitcheck.R
import com.example.fitcheck.data.models.RecentActivity

class RecentActivityAdapter(
    private val items: List<RecentActivity>
) : RecyclerView.Adapter<RecentActivityAdapter.RecentActivityViewHolder>() {

    inner class RecentActivityViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val icon: ImageView = itemView.findViewById(R.id.activityIcon)
        val name: TextView = itemView.findViewById(R.id.activityName)
        val details: TextView = itemView.findViewById(R.id.activityDetails)
        val time: TextView = itemView.findViewById(R.id.activityTime)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecentActivityViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_recent_activity, parent, false)
        return RecentActivityViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecentActivityViewHolder, position: Int) {
        val item = items[position]
        holder.icon.setImageResource(item.iconRes)
        holder.name.text = item.activityName
        holder.details.text = item.details
        holder.time.text = item.date
    }

    override fun getItemCount(): Int = items.size
}
