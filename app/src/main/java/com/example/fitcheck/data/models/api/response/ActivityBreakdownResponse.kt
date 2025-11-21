package com.example.fitcheck.data.models.api.response

data class ActivityBreakdownResponse(
    val activity_name: String,
    val total_calories: Float,
    val total_minutes: Int,
    val total_sessions: Float
)
