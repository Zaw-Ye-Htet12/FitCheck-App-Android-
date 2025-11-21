package com.example.fitcheck.data.models.api

data class ApiResponse<T>(
    val success: Boolean,
    val message: String,
    val data: T? = null
)
