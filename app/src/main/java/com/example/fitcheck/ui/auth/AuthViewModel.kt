package com.example.fitcheck.ui.auth

import androidx.lifecycle.*
import com.example.fitcheck.data.models.User
import com.example.fitcheck.data.repository.AuthRepository
import kotlinx.coroutines.launch

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _loginState = MutableLiveData<Result<User>>()
    val loginState: LiveData<Result<User>> = _loginState

    private val _registerState = MutableLiveData<Result<Unit>>()
    val registerState: LiveData<Result<Unit>> = _registerState

    // --- LOGIN ---
    fun login(email: String, password: String) {
        viewModelScope.launch {
            _loginState.value = repository.login(email, password)
        }
    }

    // --- REGISTER ---
    fun register(
        name: String,
        email: String,
        password: String,
        age: Int?,
        weight: Double?,
        height: Double?
    ) {
        viewModelScope.launch {
            val result = repository.register(name, email, password, age, weight, height)
            _registerState.value = if (result.isSuccess)
                Result.success(Unit)
            else
                Result.failure(result.exceptionOrNull()!!)
        }
    }

    // --- VALIDATION FUNCTIONS ---
    fun validateName(name: String): String? {
        return when {
            name.isBlank() -> "Full name is required"
            name.length < 3 -> "Name must be at least 3 characters long"
            !name.matches(Regex("^[a-zA-Z\\s]+$")) -> "Name should contain only letters"
            else -> null
        }
    }

    fun validateEmail(email: String): String? {
        return when {
            email.isBlank() -> "Email is required"
            !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Invalid email format"
            else -> null
        }
    }

    fun validatePassword(password: String): String? {
        return when {
            password.isBlank() -> "Password is required"
            password.length < 6 -> "Password must be at least 6 characters"
            !password.matches(Regex(".*[A-Z].*")) -> "Must include at least one uppercase letter"
            !password.matches(Regex(".*[a-z].*")) -> "Must include at least one lowercase letter"
            !password.matches(Regex(".*\\d.*")) -> "Must include at least one number"
            else -> null
        }
    }

    fun validateConfirmPassword(password: String, confirm: String): String? {
        return when {
            confirm.isBlank() -> "Please confirm your password"
            confirm != password -> "Passwords do not match"
            else -> null
        }
    }

    fun validateAge(age: Int?): String? {
        return when {
            age == null -> "Age is required"
            age < 10 -> "Age must be at least 10"
            age > 100 -> "Please enter a valid age"
            else -> null
        }
    }

    fun validateWeight(weight: Double?): String? {
        return when {
            weight == null -> "Weight is required"
            weight <= 0 -> "Weight must be greater than 0"
            weight > 300 -> "Weight seems too high"
            else -> null
        }
    }

    fun validateHeight(height: Double?): String? {
        return when {
            height == null -> "Height is required"
            height <= 0 -> "Height must be greater than 0"
            height > 250 -> "Height seems too high"
            else -> null
        }
    }
}
