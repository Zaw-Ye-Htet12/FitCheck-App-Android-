package com.example.fitcheck.data.models.api.request

data class SetGoalRequest(
    val user_id: Int,
    val target_calories: Int,
    val duration_days: Int
)
