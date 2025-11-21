package com.example.fitcheck.data.models.api.response

data class GoalResponse(
    val goal_id: Int,
    val user_id: Int,
    val target_calories: Int,
    val total_calories_burned: Int,
    val duration_days: Int,
    val start_date: String?,
    val end_date: String?,
    val achieved: Int?
)
