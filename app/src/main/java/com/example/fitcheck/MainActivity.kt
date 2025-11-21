package com.example.fitcheck

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.PopupMenu
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.fitcheck.core.notifications.NotificationHelper
import com.example.fitcheck.core.utils.NotificationUtils
import com.example.fitcheck.core.utils.SharedPreferencesManager
import com.example.fitcheck.ui.auth.LoginActivity
import com.example.fitcheck.ui.home.HomeFragment
import com.example.fitcheck.ui.workouts.WorkoutsFragment
import com.example.fitcheck.databinding.ActivityMainBinding
import com.example.fitcheck.ui.profile.ProfileFragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var sharedPreferencesManager: SharedPreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferencesManager = SharedPreferencesManager(this)

        if (!sharedPreferencesManager.isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        if (savedInstanceState == null) loadFragment(HomeFragment())

        setupProfileMenu()
        setupBottomNavigation()

        // Create notification channels
        NotificationHelper.createChannels(this)
        requestNotificationPermission()
        NotificationUtils.showWorkoutReminderNotification(this)
    }

    private fun setupProfileMenu() {
        binding.profileIcon.setOnClickListener {
            val popup = PopupMenu(this, binding.profileIcon)
            popup.menuInflater.inflate(R.menu.top_app_bar, popup.menu)
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.menu_profile -> {
                        loadFragment(ProfileFragment())
                        true
                    }
                    R.id.menu_logout -> {
                        logout()
                        true
                    }
                    else -> false
                }
            }
            popup.show()
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigationView.setOnItemSelectedListener { item ->
            val fragment: Fragment? = when (item.itemId) {
                R.id.nav_home -> HomeFragment()
                R.id.nav_workouts -> WorkoutsFragment()
                R.id.nav_profile -> ProfileFragment()
                else -> null
            }
            fragment?.let { loadFragment(it) }
            fragment != null
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commitAllowingStateLoss()
    }

    private fun logout() {
        sharedPreferencesManager.logout()
        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }
}