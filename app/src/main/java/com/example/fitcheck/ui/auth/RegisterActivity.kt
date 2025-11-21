package com.example.fitcheck.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.fitcheck.MainActivity
import com.example.fitcheck.core.utils.SharedPreferencesManager
import com.example.fitcheck.data.repository.AuthRepository
import com.example.fitcheck.databinding.ActivityRegisterBinding

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var viewModel: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = SharedPreferencesManager(this)
        val repository = AuthRepository(prefs)
        viewModel = AuthViewModel(repository)

        // --- Register Button Click ---
        binding.registerButton.setOnClickListener {
            val name = binding.nameEditText.text.toString().trim()
            val email = binding.emailEditText.text.toString().trim()
            val password = binding.passwordEditText.text.toString().trim()
            val confirmPassword = binding.confirmPasswordEditText.text.toString().trim()
            val age = binding.ageEditText.text.toString().toIntOrNull()
            val weight = binding.weightEditText.text.toString().toDoubleOrNull()
            val height = binding.heightEditText.text.toString().toDoubleOrNull()

            var hasError = false

            // --- Validate All Fields ---
            binding.apply {
                nameInputLayout.error = viewModel.validateName(name)?.also { hasError = true }
                ageInputLayout.error = viewModel.validateAge(age)?.also { hasError = true }
                weightInputLayout.error = viewModel.validateWeight(weight)?.also { hasError = true }
                heightInputLayout.error = viewModel.validateHeight(height)?.also { hasError = true }
                emailInputLayout.error = viewModel.validateEmail(email)?.also { hasError = true }
                passwordInputLayout.error = viewModel.validatePassword(password)?.also { hasError = true }
                confirmPasswordInputLayout.error = viewModel.validateConfirmPassword(password, confirmPassword)?.also { hasError = true }
            }

            if (hasError) return@setOnClickListener

            // --- Show progress ---
            binding.progressBar.visibility = View.VISIBLE
            binding.registerButton.isEnabled = false

            // --- Call register ---
            viewModel.register(name, email, password, age, weight, height)
        }

        // --- Redirect to Login ---
        binding.loginRedirect.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }

        // --- Observe Registration Result ---
        viewModel.registerState.observe(this) { result ->
            binding.progressBar.visibility = View.GONE
            binding.registerButton.isEnabled = true

            result.onSuccess {
                Toast.makeText(this, "Registration successful!", Toast.LENGTH_SHORT).show()
                // --- Redirect to HomeActivity ---
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }

            result.onFailure { error ->
                Toast.makeText(this, error.message ?: "Registration failed", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
