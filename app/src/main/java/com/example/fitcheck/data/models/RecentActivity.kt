package com.example.fitcheck.data.models

data class RecentActivity(
    val activityName: String,   // matches how it's created in HomeFragment
    val details: String,
    val date: String,           // matches fragment variable 'date'
    val iconRes: Int
)
