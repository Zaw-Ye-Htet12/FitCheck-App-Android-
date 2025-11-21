package com.example.fitcheck.data.models.api.response

data class RecentActivityResponse(
    val activity_name: String,
    val description: String?,
    val duration_minutes: Int,
    val calories_burned: Float,
    val distance_km: Float?,
    val pace_min_per_km: String?,
    val avg_speed_kmh: Float?,
    val steps: Int?,
    val sets: Int?,
    val reps: Int?,
    val weight_kg: Float?,
    val intensity_level: String?,
    val pose_name: String?,
    val mindfulness_level: Int?,
    val notes: String?,
    val created_at: String
)
