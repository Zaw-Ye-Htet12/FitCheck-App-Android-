package com.example.fitcheck.data.models.api.request

data class RegisterRequest(
    val username: String,
    val email: String,
    val password: String,
    val age: Int?,
    val weight: Double?,
    val height: Double?
)