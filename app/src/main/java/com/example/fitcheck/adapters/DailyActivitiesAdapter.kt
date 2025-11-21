package com.example.fitcheck.ui.progress

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.fitcheck.R

data class DailyActivity(
    val name: String,
    val details: String,
    val time: String,
    val iconResId: Int
)

class DailyActivitiesAdapter(
    private val activities: List<DailyActivity>
) : RecyclerView.Adapter<DailyActivitiesAdapter.ActivityViewHolder>() {

    class ActivityViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.activityIcon)
        val name: TextView = view.findViewById(R.id.activityName)
        val details: TextView = view.findViewById(R.id.activityDetails)
        val time: TextView = view.findViewById(R.id.activityTime)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ActivityViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_recent_activity, parent, false)
        return ActivityViewHolder(view)
    }

    override fun onBindViewHolder(holder: ActivityViewHolder, position: Int) {
        val activity = activities[position]
        holder.icon.setImageResource(activity.iconResId)
        holder.name.text = activity.name
        holder.details.text = activity.details
        holder.time.text = activity.time
    }

    override fun getItemCount(): Int = activities.size
}
