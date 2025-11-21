package com.example.fitcheck.data.models.api.response

import com.example.fitcheck.data.models.User

data class LoginResponse(
    val success: Boolean,
    val message: String,
    val user: User? = null,
)