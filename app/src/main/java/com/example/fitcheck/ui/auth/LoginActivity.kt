package com.example.fitcheck.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.fitcheck.MainActivity
import com.example.fitcheck.core.utils.SharedPreferencesManager
import com.example.fitcheck.data.repository.AuthRepository
import com.example.fitcheck.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var viewModel: AuthViewModel
    private lateinit var prefs: SharedPreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = SharedPreferencesManager(this)
        val repository = AuthRepository(prefs)
        viewModel = AuthViewModel(repository)

        // ✅ Skip login if already authenticated
        if (prefs.isLoggedIn()) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        binding.loginButton.setOnClickListener {
            val email = binding.emailEditText.text.toString().trim()
            val password = binding.passwordEditText.text.toString().trim()

            var hasError = false
            viewModel.validateEmail(email)?.let {
                binding.emailInputLayout.error = it; hasError = true
            }
            viewModel.validatePassword(password)?.let {
                binding.passwordInputLayout.error = it; hasError = true
            }

            if (hasError) return@setOnClickListener

            binding.loginProgressBar.visibility = View.VISIBLE
            viewModel.login(email, password)
        }

        binding.registerRedirect.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        viewModel.loginState.observe(this) { result ->
            binding.loginProgressBar.visibility = View.GONE

            result.onSuccess { user ->
                // ✅ Save user to prefs and redirect
                Toast.makeText(this, "Welcome, ${user.username}!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }

            result.onFailure {
                Toast.makeText(this, it.message ?: "Login failed", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
