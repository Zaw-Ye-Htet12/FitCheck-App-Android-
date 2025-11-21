package com.example.fitcheck.data.repository

import com.example.fitcheck.core.api.RetrofitClient
import com.example.fitcheck.core.utils.SharedPreferencesManager
import com.example.fitcheck.data.models.User
import com.example.fitcheck.data.models.api.request.LoginRequest
import com.example.fitcheck.data.models.api.request.RegisterRequest
import com.example.fitcheck.data.models.api.response.LoginResponse
import com.example.fitcheck.data.models.api.response.RegisterResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.awaitResponse

class AuthRepository(private val prefs: SharedPreferencesManager) {

    private val api = RetrofitClient.getApiService()

    // 🔐 LOGIN
    suspend fun login(email: String, password: String): Result<User> = withContext(Dispatchers.IO) {
        try {
            val response = api.loginUser(LoginRequest(email, password)).awaitResponse()
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.user != null) {
                val user = body.user!!
                prefs.saveUser(user)
                Result.success(user)
            } else {
                Result.failure(Exception(body?.message ?: "Login failed"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // 🧩 REGISTER
    suspend fun register(
        name: String,
        email: String,
        password: String,
        age: Int?,
        weight: Double?,
        height: Double?
    ): Result<RegisterResponse> = withContext(Dispatchers.IO) {
        try {
            val response = api.registerUser(RegisterRequest(name, email, password, age, weight, height))
                .awaitResponse()
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                Result.success(body)
            } else {
                Result.failure(Exception(body?.message ?: "Registration failed"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    fun logout() = prefs.logout()
    fun isLoggedIn() = prefs.isLoggedIn()
}
