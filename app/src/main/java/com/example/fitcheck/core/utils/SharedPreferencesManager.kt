package com.example.fitcheck.core.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.fitcheck.data.models.User
import com.google.gson.Gson

class SharedPreferencesManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("fitcheck_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun saveUser(user: User) {
        val json = gson.toJson(user)
        prefs.edit().putString("user_data", json).apply()
    }

    fun getUser(): User? {
        val json = prefs.getString("user_data", null)
        return json?.let { gson.fromJson(it, User::class.java) }
    }

    fun isLoggedIn(): Boolean {
        return prefs.contains("user_data")
    }

    fun logout() {
        prefs.edit().clear().apply()
    }
}
