package com.example.fitcheck.ui.workouts

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.fitcheck.R
import com.example.fitcheck.adapters.WorkoutAdapter
import com.example.fitcheck.core.api.RetrofitClient
import com.example.fitcheck.data.models.Activity
import com.example.fitcheck.data.models.Workout
import com.example.fitcheck.data.models.api.ApiResponse
import com.example.fitcheck.ui.activity.CyclingActivity
import com.example.fitcheck.ui.activity.RunningActivity
import com.example.fitcheck.ui.activity.WalkingActivity
import com.example.fitcheck.ui.activity.WeightliftingActivity
import com.example.fitcheck.ui.activity.YogaActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class WorkoutsFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var workoutAdapter: WorkoutAdapter
    private val workoutList = mutableListOf<Workout>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_workouts, container, false)
        recyclerView = view.findViewById(R.id.workoutsRecycler)

        setupRecycler()
        fetchActivitiesFromServer()

        return view
    }

    private fun setupRecycler() {
        workoutAdapter = WorkoutAdapter(workoutList) { workout ->
            val context = requireContext()
            when (workout.title.lowercase()) {
                "running" -> startActivity(Intent(context, RunningActivity::class.java))
                "walking" -> startActivity(Intent(context, WalkingActivity::class.java))
                "cycling" -> startActivity(Intent(context, CyclingActivity::class.java))
                "weightlift", "weightlifting" -> startActivity(Intent(context, WeightliftingActivity::class.java))
                "yoga" -> startActivity(Intent(context, YogaActivity::class.java))
                else -> Toast.makeText(context, "Activity not available yet", Toast.LENGTH_SHORT).show()
            }
        }

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = workoutAdapter
    }

    private fun fetchActivitiesFromServer() {
        val call = RetrofitClient.getApiService().getActivities()

        call.enqueue(object : Callback<ApiResponse<List<Activity>>> {
            override fun onResponse(
                call: Call<ApiResponse<List<Activity>>>,
                response: Response<ApiResponse<List<Activity>>>
            ) {
                if (response.isSuccessful && response.body()?.success == true) {
                    val activities = response.body()?.data ?: emptyList()

                    workoutList.clear()
                    workoutList.addAll(activities.map { activity ->
                        Workout(
                            title = activity.name,
                            subtitle = activity.description,
                            iconResId = getDrawableForActivity(activity.name)
                        )
                    })

                    workoutAdapter.notifyDataSetChanged()
                } else {
                    Toast.makeText(requireContext(), "No activities found", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<List<Activity>>>, t: Throwable) {
                Toast.makeText(requireContext(), "Failed to load activities", Toast.LENGTH_SHORT).show()
                t.printStackTrace()
            }
        })
    }

    private fun getDrawableForActivity(name: String): Int {
        return when (name.lowercase()) {
            "running" -> R.drawable.speed
            "walking" -> R.drawable.walk
            "cycling" -> R.drawable.bicycle
            "weightlift", "weightlifting" -> R.drawable.weightlifting
            "yoga" -> R.drawable.yoga_position
            else -> R.drawable.circle_accent
        }
    }
}
