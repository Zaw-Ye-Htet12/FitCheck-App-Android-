package com.example.fitcheck.data.models.api.request

data class ActivityRecordRequest(
    val user_id: Int,
    val activity_id: Int,
    val duration_minutes: Int? = null,
    val calories_burned: Int? = null,
    val distance_km: Double? = null,
    val pace_min_per_km: String? = null,
    val avg_speed_kmh: Double? = null,
    val steps: Int? = null,
    val sets: Int? = null,
    val reps: Int? = null,
    val weight_kg: Double? = null,
    val intensity_level: String? = null,
    val pose_name: String? = null,
    val mindfulness_level: Int? = null,
    val notes: String? = null
)
