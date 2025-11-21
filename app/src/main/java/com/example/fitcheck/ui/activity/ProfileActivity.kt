package com.example.fitcheck.ui.activity

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.example.fitcheck.R
import com.example.fitcheck.core.api.RetrofitClient
import com.example.fitcheck.core.utils.SharedPreferencesManager
import com.example.fitcheck.data.models.User
import com.example.fitcheck.data.models.api.ApiResponse
import com.example.fitcheck.data.models.api.request.UpdateProfileRequest
import com.example.fitcheck.ui.auth.LoginActivity
import com.google.android.material.snackbar.Snackbar
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ProfileActivity : AppCompatActivity() {

    private lateinit var editUsername: EditText
    private lateinit var editEmail: EditText
    private lateinit var editWeight: EditText
    private lateinit var editHeight: EditText
    private lateinit var editAge: EditText

    private lateinit var btnEditProfile: Button
    private lateinit var btnSaveProfile: Button
    private lateinit var btnCancelEdit: Button
    private lateinit var btnLogout: Button
    private lateinit var editButtonsContainer: LinearLayout

    private lateinit var prefs: SharedPreferencesManager
    private var currentUser: User? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        prefs = SharedPreferencesManager(this)
        currentUser = prefs.getUser()

        // Redirect to login if no user is logged in
        if (currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // Initialize views
        editUsername = findViewById(R.id.editUsername)
        editEmail = findViewById(R.id.editEmail)
        editWeight = findViewById(R.id.editWeight)
        editHeight = findViewById(R.id.editHeight)
        editAge = findViewById(R.id.editAge)

        btnEditProfile = findViewById(R.id.btnEditProfile)
        btnSaveProfile = findViewById(R.id.btnSaveProfile)
        btnCancelEdit = findViewById(R.id.btnCancelEdit)
        btnLogout = findViewById(R.id.btnLogout)
        editButtonsContainer = findViewById(R.id.editButtonsContainer)
        val btnBack: ImageButton = findViewById(R.id.btnBack)
        btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }


        populateFields()

        // Button click listeners
        btnEditProfile.setOnClickListener { enableEditMode(true) }
        btnCancelEdit.setOnClickListener {
            populateFields() // revert changes
            enableEditMode(false)
        }
        btnSaveProfile.setOnClickListener { updateProfile() }
        btnLogout.setOnClickListener { logoutUser() }
    }

    private fun populateFields() {
        currentUser?.let { user ->
            editUsername.setText(user.username)
            editEmail.setText(user.email)
            editWeight.setText(user.weight_kg?.toString() ?: "")
            editHeight.setText(user.height_cm?.toString() ?: "")
            editAge.setText(user.age?.toString() ?: "")
        }
    }

    private fun enableEditMode(enable: Boolean) {
        editUsername.isEnabled = enable
        // Keep email readonly
        editEmail.isEnabled = false
        editWeight.isEnabled = enable
        editHeight.isEnabled = enable
        editAge.isEnabled = enable

        editButtonsContainer.visibility = if (enable) LinearLayout.VISIBLE else LinearLayout.GONE
        btnEditProfile.visibility = if (enable) Button.GONE else Button.VISIBLE
    }


    private fun updateProfile() {
        val username = editUsername.text.toString().trim()
        val email = editEmail.text.toString().trim()
        val weight = editWeight.text.toString().toDoubleOrNull()
        val height = editHeight.text.toString().toDoubleOrNull()
        val age = editAge.text.toString().toIntOrNull()

        if (username.isEmpty() || email.isEmpty() || weight == null || height == null || age == null) {
            Snackbar.make(editUsername, "Please fill all fields correctly", Snackbar.LENGTH_SHORT).show()
            return
        }

        val request = UpdateProfileRequest(
            user_id = currentUser?.id ?: 0,
            username = username,
            weight = weight,
            height = height,
            age = age
        )

        btnSaveProfile.isEnabled = false

        RetrofitClient.getApiService().updateProfile(request)
            .enqueue(object : retrofit2.Callback<ApiResponse<User>> {
                override fun onResponse(
                    call: retrofit2.Call<ApiResponse<User>>,
                    response: retrofit2.Response<ApiResponse<User>>
                ) {
                    btnSaveProfile.isEnabled = true
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        if (apiResponse != null && apiResponse.success && apiResponse.data != null) {
                            currentUser = apiResponse.data
                            prefs.saveUser(currentUser!!)
                            populateFields()
                            enableEditMode(false)
                            Snackbar.make(editUsername, "Profile updated successfully", Snackbar.LENGTH_SHORT).show()
                        } else {
                            Snackbar.make(editUsername, apiResponse?.message ?: "Update failed", Snackbar.LENGTH_SHORT).show()
                        }
                    } else {
                        Snackbar.make(editUsername, "Server error: ${response.code()}", Snackbar.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: retrofit2.Call<ApiResponse<User>>, t: Throwable) {
                    btnSaveProfile.isEnabled = true
                    Snackbar.make(editUsername, "Network error: ${t.localizedMessage}", Snackbar.LENGTH_SHORT).show()
                }
            })
    }


    private fun logoutUser() {
        prefs.logout()
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
