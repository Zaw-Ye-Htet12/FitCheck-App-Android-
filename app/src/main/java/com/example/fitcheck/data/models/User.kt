package com.example.fitcheck.data.models

data class User(
    val id: Int,
    val username: String,
    val email: String,
    val age: Int? = null,
    val weight_kg: Double? = null,
    val height_cm: Double? = null,
)
