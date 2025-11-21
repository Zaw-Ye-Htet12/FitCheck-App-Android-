package com.example.fitcheck

import android.content.Intent
import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fitcheck.ui.auth.LoginActivity
import com.example.fitcheck.core.utils.SharedPreferencesManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    private lateinit var sharedPreferencesManager: SharedPreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        sharedPreferencesManager = SharedPreferencesManager(this)

        val logo: ImageView = findViewById(R.id.splashLogo)
        val appName: TextView = findViewById(R.id.splashAppName)

        // Animations
        logo.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_in))
        appName.startAnimation(AnimationUtils.loadAnimation(this, R.anim.slide_up))

        // Delay navigation without memory leak
        lifecycleScope.launch {
            delay(3000)
            checkAuthenticationStatus()
        }
    }

    private fun checkAuthenticationStatus() {
        val next = if (sharedPreferencesManager.isLoggedIn()) {
            MainActivity::class.java
        } else {
            LoginActivity::class.java
        }
        startActivity(Intent(this, next))
        finish()
    }
}
