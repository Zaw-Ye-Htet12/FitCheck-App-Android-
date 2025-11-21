package com.example.fitcheck.data.models.api.request

data class UpdateProfileRequest (
    val user_id: Int,
    val username: String?,
    val weight: Double?,
    val height: Double?,
    val age: Int?,

)