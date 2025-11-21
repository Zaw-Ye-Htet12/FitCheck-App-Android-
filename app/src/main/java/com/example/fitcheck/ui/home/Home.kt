package com.example.fitcheck.ui.home

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.fitcheck.R
import com.example.fitcheck.SetGoalDialog
import com.example.fitcheck.adapters.QuickStartAdapter
import com.example.fitcheck.adapters.RecentActivityAdapter
import com.example.fitcheck.core.api.RetrofitClient
import com.example.fitcheck.core.utils.AppUtils
import com.example.fitcheck.core.utils.NotificationUtils
import com.example.fitcheck.core.utils.SharedPreferencesManager
import com.example.fitcheck.data.models.Activity
import com.example.fitcheck.data.models.QuickStart
import com.example.fitcheck.data.models.RecentActivity
import com.example.fitcheck.data.models.api.ApiResponse
import com.example.fitcheck.data.models.api.request.SetGoalRequest
import com.example.fitcheck.data.models.api.response.ActivityBreakdownResponse
import com.example.fitcheck.data.models.api.response.GoalResponse
import com.example.fitcheck.data.models.api.response.RecentActivityResponse
import com.example.fitcheck.ui.activity.*
import com.example.fitcheck.ui.workouts.WorkoutsFragment
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.CircularProgressIndicator
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class HomeFragment : Fragment() {

    // View references
    private lateinit var goalCard: View
    private lateinit var progressCard: View
    private lateinit var pieChart: PieChart

    // Data
    private lateinit var prefs: SharedPreferencesManager
    private var currentGoal: GoalData? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_home, container, false)

        prefs = SharedPreferencesManager(requireContext())

        initializeViews(view)
        setupClickListeners()
        loadInitialData()

        return view
    }

    override fun onResume() {
        super.onResume()
        refreshUserGreeting()
        refreshGoalData()
        loadPieChartData()
        loadRecentActivities(view?.findViewById(R.id.recentActivityList) ?: return)
    }

    // ============================================================
    // INITIALIZATION
    // ============================================================

    private fun initializeViews(view: View) {
        // Goal cards
        goalCard = view.findViewById(R.id.goalCard)
        progressCard = view.findViewById(R.id.progressCard)

        // Greeting
        val greetingTitle: TextView = view.findViewById(R.id.greetingTitle)
        val welcomeMessage: TextView = view.findViewById(R.id.welcomeMessage)
        greetingTitle.text = AppUtils.getGreetingMessage()
        welcomeMessage.text = getUserGreeting()

        // Charts
        pieChart = view.findViewById(R.id.pieChart)
        setupPieChart()
        loadPieChartData()

        // RecyclerViews
        setupQuickStartRecycler(view.findViewById(R.id.quickStartRecycler))
        setupRecentActivitiesRecycler(view.findViewById(R.id.recentActivityList))
    }

    private fun setupClickListeners() {
        // See all workouts
        view?.findViewById<TextView>(R.id.seeAllTitle)?.setOnClickListener {
            navigateToWorkouts()
        }

        // Add goal button
        goalCard.findViewById<View>(R.id.addGoalButton).setOnClickListener {
            showSetGoalDialog()
        }

        // Update goal button
        progressCard.findViewById<MaterialButton>(R.id.updateGoalButton).setOnClickListener {
            handleUpdateGoalClick()
        }
    }

    private fun loadInitialData() {
        prefs.getUser()?.let { user ->
            fetchCurrentGoal(user.id)
        } ?: run {
            showAddGoalCard()
        }
    }

    // ============================================================
    // USER GREETING
    // ============================================================

    private fun getUserGreeting(): CharSequence {
        val userName = prefs.getUser()?.username ?: "Guest"
        return AppUtils.highlightUserName(
            requireContext(),
            "Welcome back, $userName",
            userName
        )
    }

    private fun refreshUserGreeting() {
        view?.findViewById<TextView>(R.id.welcomeMessage)?.text = getUserGreeting()
    }

    // ============================================================
    // QUICK START ACTIVITIES
    // ============================================================

    private fun setupQuickStartRecycler(recyclerView: RecyclerView) {
        recyclerView.layoutManager = LinearLayoutManager(
            requireContext(),
            LinearLayoutManager.HORIZONTAL,
            false
        )
        loadActivities(recyclerView)
    }

    private fun loadActivities(recyclerView: RecyclerView) {
        RetrofitClient.getApiService().getActivities()
            .enqueue(object : Callback<ApiResponse<List<Activity>>> {
                override fun onResponse(
                    call: Call<ApiResponse<List<Activity>>>,
                    response: Response<ApiResponse<List<Activity>>>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        val activities = response.body()?.data ?: emptyList()
                        displayQuickStartActivities(recyclerView, activities)
                    } else {
                        showError("No activities found")
                    }
                }

                override fun onFailure(call: Call<ApiResponse<List<Activity>>>, t: Throwable) {
                    showError("Failed to load activities: ${t.localizedMessage}")
                }
            })
    }

    private fun displayQuickStartActivities(
        recyclerView: RecyclerView,
        activities: List<Activity>
    ) {
        val quickStartItems = activities.map {
            QuickStart(it.name, getActivityDrawable(it.name))
        }
        recyclerView.adapter = QuickStartAdapter(quickStartItems) { clicked ->
            navigateToActivityDetail(clicked.name)
        }
    }

    private fun navigateToActivityDetail(activityName: String) {
        val intent = when (activityName.lowercase()) {
            "running" -> Intent(requireContext(), RunningActivity::class.java)
            "walking" -> Intent(requireContext(), WalkingActivity::class.java)
            "cycling" -> Intent(requireContext(), CyclingActivity::class.java)
            "weightlift" -> Intent(requireContext(), WeightliftingActivity::class.java)
            "yoga" -> Intent(requireContext(), YogaActivity::class.java)
            else -> null
        }

        intent?.let { startActivity(it) }
            ?: showError("No detailed page for $activityName")
    }

    private fun getActivityDrawable(name: String): Int {
        return when (name.lowercase()) {
            "running" -> R.drawable.speed
            "walking" -> R.drawable.walk
            "cycling" -> R.drawable.bicycle
            "weightlift" -> R.drawable.weightlifting
            "yoga" -> R.drawable.yoga_position
            else -> R.drawable.circle_accent
        }
    }

    // ============================================================
    // RECENT ACTIVITIES
    // ============================================================

    private fun setupRecentActivitiesRecycler(recyclerView: RecyclerView) {
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        loadRecentActivities(recyclerView)
    }

    private fun loadRecentActivities(recyclerView: RecyclerView) {
        val user = prefs.getUser() ?: return

        RetrofitClient.getApiService().getRecentActivities(user.id)
            .enqueue(object : Callback<ApiResponse<List<RecentActivityResponse>>> {
                override fun onResponse(
                    call: Call<ApiResponse<List<RecentActivityResponse>>>,
                    response: Response<ApiResponse<List<RecentActivityResponse>>>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        val activityList = response.body()?.data?.map { activity ->
                            RecentActivity(
                                activityName = activity.activity_name,
                                details = buildActivitySubtitle(activity),
                                date = formatDate(activity.created_at),
                                iconRes = getActivityDrawable(activity.activity_name)
                            )
                        } ?: emptyList()

                        recyclerView.adapter = RecentActivityAdapter(activityList)
                    } else {
                        showError("No recent activities found")
                    }
                }

                override fun onFailure(call: Call<ApiResponse<List<RecentActivityResponse>>>, t: Throwable) {
                    showError("Failed to load recent activities: ${t.localizedMessage}")
                }
            })
    }

    private fun buildActivitySubtitle(activity: RecentActivityResponse): String {
        val details = StringBuilder()

        when (activity.activity_name.lowercase()) {
            "running", "walking", "cycling" -> {
                // Cardio activities
                if (activity.distance_km != null && activity.distance_km > 0)
                    details.append("${activity.distance_km} km")

                if (activity.pace_min_per_km != null)
                    details.append(" • Pace: ${activity.pace_min_per_km}")

                if (activity.avg_speed_kmh != null && activity.avg_speed_kmh > 0)
                    details.append(" • ${activity.avg_speed_kmh} km/h")

                if (activity.steps != null && activity.steps > 0)
                    details.append(" • ${activity.steps} steps")

                details.append(" • ${activity.calories_burned} kcal • ${activity.duration_minutes} min")
            }

            "weightlift", "weightlifting" -> {
                // Strength training
                details.append("${activity.sets ?: 0} sets • ${activity.reps ?: 0} reps")

                if (activity.weight_kg != null && activity.weight_kg > 0)
                    details.append(" • ${activity.weight_kg} kg")

                if (!activity.intensity_level.isNullOrBlank())
                    details.append(" • ${activity.intensity_level} intensity")

                details.append(" • ${activity.calories_burned} kcal • ${activity.duration_minutes} min")
            }

            "yoga" -> {
                // Yoga and mindfulness
                if (!activity.pose_name.isNullOrBlank())
                    details.append("Pose: ${activity.pose_name} • ")

                if (activity.mindfulness_level != null)
                    details.append("Mindfulness: ${activity.mindfulness_level}/10 • ")

                if (!activity.intensity_level.isNullOrBlank())
                    details.append("${activity.intensity_level} • ")

                details.append("${activity.calories_burned} kcal • ${activity.duration_minutes} min")

                if (!activity.notes.isNullOrBlank())
                    details.append("\nNotes: ${activity.notes}")
            }

            else -> {
                // Default fallback for any new or unknown activities
                details.append("${activity.duration_minutes} min • ${activity.calories_burned} kcal")
                if (!activity.intensity_level.isNullOrBlank())
                    details.append(" • ${activity.intensity_level}")
            }
        }

        return details.toString()
    }


    private fun formatDate(dateString: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val date = sdf.parse(dateString)
            val now = Calendar.getInstance()
            val diff = now.timeInMillis - (date?.time ?: 0)
            val minutes = diff / 60000
            val hours = minutes / 60
            val days = hours / 24

            when {
                days == 0L && hours < 1 -> "Just now"
                days == 0L -> "${hours}h ago"
                days == 1L -> "Yesterday"
                else -> "${days} days ago"
            }
        } catch (e: Exception) {
            dateString
        }
    }



    // ============================================================
    // PIE CHART
    // ============================================================

    private fun setupPieChart() {
        pieChart.apply {
            isDrawHoleEnabled = true
            setUsePercentValues(true)
            setEntryLabelTextSize(12f)
            setEntryLabelColor(Color.WHITE)
            centerText = "Workout Breakdown"
            setCenterTextSize(16f)
            description.isEnabled = false

            legend.apply {
                verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
                horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
                orientation = Legend.LegendOrientation.HORIZONTAL
                setDrawInside(false)
                textSize = 12f
                form = Legend.LegendForm.CIRCLE
            }
        }
    }

    private fun loadPieChartData() {
        val user = prefs.getUser() ?: return

        RetrofitClient.getApiService().getActivityBreakdown(user.id)
            .enqueue(object : Callback<ApiResponse<List<ActivityBreakdownResponse>>> {
                override fun onResponse(
                    call: Call<ApiResponse<List<ActivityBreakdownResponse>>>,
                    response: Response<ApiResponse<List<ActivityBreakdownResponse>>>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        val breakdownList = response.body()?.data ?: emptyList()
                        if (breakdownList.isEmpty()) {
                            showError("No activity records found")
                            pieChart.clear()
                            return
                        }

                        val entries = breakdownList.map {
                            PieEntry(it.total_sessions, it.activity_name)
                        }

                        val dataSet = PieDataSet(entries, "Activity Breakdown").apply {
                            colors = listOf(
                                Color.parseColor("#FF6F61"), // Running
                                Color.parseColor("#6BCB77"), // Cycling
                                Color.parseColor("#4D96FF"), // Walking
                                Color.parseColor("#FFD93D"), // Weightlifting
                                Color.parseColor("#9B5DE5")  // Yoga
                            )
                            sliceSpace = 3f
                            selectionShift = 5f
                        }

                        val pieData = PieData(dataSet).apply {
                            setDrawValues(true)
                            setValueTextSize(12f)
                            setValueTextColor(Color.WHITE)
                        }

                        pieChart.apply {
                            this.data = pieData
                            centerText = "Calories Burned Breakdown"
                            animateY(1000)
                            invalidate()
                        }
                    } else {
                        showError("Failed to load breakdown data")
                    }
                }

                override fun onFailure(call: Call<ApiResponse<List<ActivityBreakdownResponse>>>, t: Throwable) {
                    showError("Error loading chart: ${t.localizedMessage}")
                }
            })

    }


    // ============================================================
    // GOAL MANAGEMENT
    // ============================================================

    private fun showSetGoalDialog(existingGoal: GoalData? = null) {
        val user = prefs.getUser()
        if (user == null) {
            showError("Please log in first")
            return
        }

        SetGoalDialog { targetCalories, duration ->
            saveGoal(user.id, targetCalories, duration)
        }.apply {
            existingGoal?.let {
                arguments = Bundle().apply {
                    putInt("targetCalories", it.targetCalories)
                    putInt("durationDays", it.durationDays)
                }
            }
        }.show(parentFragmentManager, "SetGoalDialog")
    }

    private fun saveGoal(userId: Int, targetCalories: Int, durationDays: Int) {
        val request = SetGoalRequest(
            user_id = userId,
            target_calories = targetCalories,
            duration_days = durationDays
        )

        RetrofitClient.getApiService().setGoal(request)
            .enqueue(object : Callback<ApiResponse<GoalResponse>> {
                override fun onResponse(
                    call: Call<ApiResponse<GoalResponse>>,
                    response: Response<ApiResponse<GoalResponse>>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        showSuccess("Goal saved successfully!")

                        // 🔔 Show notification for new goal
                        NotificationUtils.showGoalProgressNotification(
                            requireContext(),
                            0,
                            targetCalories
                        )

                        fetchCurrentGoal(userId)
                    } else {
                        showError("Failed to save goal")
                    }
                }

                override fun onFailure(call: Call<ApiResponse<GoalResponse>>, t: Throwable) {
                    showError("Error: ${t.localizedMessage}")
                }
            })
    }

    private fun fetchCurrentGoal(userId: Int) {
        RetrofitClient.getApiService().getCurrentGoal(userId)
            .enqueue(object : Callback<ApiResponse<GoalResponse>> {
                override fun onResponse(
                    call: Call<ApiResponse<GoalResponse>>,
                    response: Response<ApiResponse<GoalResponse>>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        val goalResponse = response.body()?.data
                        if (goalResponse != null) {
                            currentGoal = GoalData.from(goalResponse)
                            showProgressCard()
                        } else {
                            showAddGoalCard()
                        }
                    } else {
                        showAddGoalCard()
                    }
                }

                override fun onFailure(call: Call<ApiResponse<GoalResponse>>, t: Throwable) {
                    showError("Failed to fetch goal: ${t.localizedMessage}")
                    showAddGoalCard()
                }
            })
    }

    private fun refreshGoalData() {
        prefs.getUser()?.let { user ->
            fetchCurrentGoal(user.id)
        }
    }

    private fun handleUpdateGoalClick() {
        val user = prefs.getUser()
        if (user == null) {
            showError("Please log in first")
            return
        }

        currentGoal?.let { goal ->
            if (goal.isCompleted) {
                markGoalAsDone(user.id)
            } else {
                showSetGoalDialog(goal)
            }
        }
    }

    private fun markGoalAsDone(userId: Int) {
        RetrofitClient.getApiService().markGoalAsDone(userId)
            .enqueue(object : Callback<ApiResponse<Void>> {
                override fun onResponse(
                    call: Call<ApiResponse<Void>>,
                    response: Response<ApiResponse<Void>>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        showSuccess("Goal marked as done! 🎉")
                        currentGoal = null
                        showAddGoalCard()
                        fetchCurrentGoal(userId)
                    } else {
                        showError("Failed to update goal")
                    }
                }

                override fun onFailure(call: Call<ApiResponse<Void>>, t: Throwable) {
                    showError("Error: ${t.localizedMessage}")
                }
            })
    }

    // ============================================================
    // UI UPDATES
    // ============================================================

    private fun showAddGoalCard() {
        goalCard.visibility = View.VISIBLE
        progressCard.visibility = View.GONE
    }

    private fun showProgressCard() {
        goalCard.visibility = View.GONE
        progressCard.visibility = View.VISIBLE
        currentGoal?.let { updateProgressCardUI(it) }
    }

    private fun updateProgressCardUI(goal: GoalData) {
        // Find views
        val statusBadge: TextView = progressCard.findViewById(R.id.statusBadge)
        val goalTitle: TextView = progressCard.findViewById(R.id.goalTitle)
        val timelineInfo: TextView = progressCard.findViewById(R.id.timelineInfo)
        val progressPercentageText: TextView = progressCard.findViewById(R.id.progressPercentage)
        val progressText: TextView = progressCard.findViewById(R.id.progressText)
        val progressCircle: CircularProgressIndicator = progressCard.findViewById(R.id.progressCircle)
        val caloriesBurnedText: TextView = progressCard.findViewById(R.id.caloriesBurned)
        val caloriesGoalText: TextView = progressCard.findViewById(R.id.caloriesGoal)
        val caloriesRemainingText: TextView = progressCard.findViewById(R.id.caloriesRemaining)
        val dailyAverageText: TextView = progressCard.findViewById(R.id.dailyAverage)
        val linearProgress: ProgressBar = progressCard.findViewById(R.id.linearProgress)
        val updateGoalButton: MaterialButton = progressCard.findViewById(R.id.updateGoalButton)

        // Update values
        statusBadge.text = if (goal.isCompleted) "Completed" else "In Progress"
        goalTitle.text = "Calorie Burn Goal"
        timelineInfo.text = "${goal.durationDays} days remaining • Ends ${goal.endDateFormatted}"

        progressPercentageText.text = "${goal.progressPercentage}%"
        progressText.text = if (goal.isCompleted) "Completed" else "In Progress"
        progressCircle.progress = goal.progressPercentage

        caloriesBurnedText.text = goal.caloriesBurned.toString()
        caloriesGoalText.text = goal.targetCalories.toString()
        caloriesRemainingText.text = goal.caloriesRemaining.toString()
        dailyAverageText.text = goal.dailyAverageNeeded.toString()
        linearProgress.progress = goal.progressPercentage

        // Update button
        updateGoalButton.apply {
            if (goal.isCompleted) {
                text = "Set as Done"
                setBackgroundColor(resources.getColor(R.color.colorPrimaryLight))
                setTextColor(Color.BLACK)
            } else {
                text = "Update Goal"
                setBackgroundColor(resources.getColor(R.color.colorPrimaryLight))
                setTextColor(Color.WHITE)
            }
        }

        if (goal.isCompleted && !hasShownCompletionNotification(goal)) {
            NotificationUtils.showGoalCompletedNotification(requireContext())
            markCompletionNotificationShown(goal)
        }
    }

    private fun hasShownCompletionNotification(goal: GoalData): Boolean {
        val prefs = requireContext().getSharedPreferences("notifications", Context.MODE_PRIVATE)
        return prefs.getBoolean("goal_${goal.targetCalories}_completed", false)
    }

    private fun markCompletionNotificationShown(goal: GoalData) {
        requireContext().getSharedPreferences("notifications", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("goal_${goal.targetCalories}_completed", true)
            .apply()
    }

    // ============================================================
    // NAVIGATION
    // ============================================================

    private fun navigateToWorkouts() {
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, WorkoutsFragment())
            .addToBackStack(null)
            .commit()

        activity?.findViewById<BottomNavigationView>(R.id.bottomNavigationView)
            ?.selectedItemId = R.id.nav_workouts
    }

    // ============================================================
    // UTILITY METHODS
    // ============================================================

    private fun showSuccess(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    private fun showError(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    // ============================================================
    // DATA CLASS
    // ============================================================

    private data class GoalData(
        val targetCalories: Int,
        val durationDays: Int,
        val caloriesBurned: Int,
        val startDate: Calendar
    ) {
        val caloriesRemaining: Int
            get() = (targetCalories - caloriesBurned).coerceAtLeast(0)

        val progressPercentage: Int
            get() = if (targetCalories > 0) {
                (caloriesBurned * 100 / targetCalories).coerceAtMost(100)
            } else 0

        val isCompleted: Boolean
            get() = progressPercentage >= 100

        val dailyAverageNeeded: Int
            get() = if (durationDays > 0) {
                (caloriesRemaining / durationDays.toFloat()).toInt()
            } else caloriesRemaining

        val endDate: Calendar
            get() = Calendar.getInstance().apply {
                timeInMillis = startDate.timeInMillis
                add(Calendar.DAY_OF_YEAR, durationDays)
            }

        val endDateFormatted: String
            get() = SimpleDateFormat("MMM dd", Locale.getDefault()).format(endDate.time)

        companion object {
            fun from(response: GoalResponse): GoalData {
                val startDate = Calendar.getInstance().apply {
                    response.start_date?.let {
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        time = sdf.parse(it) ?: Date()
                    }
                }

                return GoalData(
                    targetCalories = response.target_calories,
                    durationDays = response.duration_days,
                    caloriesBurned = response.total_calories_burned,
                    startDate = startDate
                )
            }
        }
    }
}