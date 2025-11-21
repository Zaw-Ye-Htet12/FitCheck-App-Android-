package com.example.fitcheck.ui.profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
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

class ProfileFragment : Fragment() {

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

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.activity_profile, container, false)

        prefs = SharedPreferencesManager(requireContext())
        currentUser = prefs.getUser()

        if (currentUser == null) {
            startActivity(Intent(requireContext(), LoginActivity::class.java))
            requireActivity().finish()
            return null
        }

        // Initialize views
        editUsername = view.findViewById(R.id.editUsername)
        editEmail = view.findViewById(R.id.editEmail)
        editWeight = view.findViewById(R.id.editWeight)
        editHeight = view.findViewById(R.id.editHeight)
        editAge = view.findViewById(R.id.editAge)

        btnEditProfile = view.findViewById(R.id.btnEditProfile)
        btnSaveProfile = view.findViewById(R.id.btnSaveProfile)
        btnCancelEdit = view.findViewById(R.id.btnCancelEdit)
        btnLogout = view.findViewById(R.id.btnLogout)
        editButtonsContainer = view.findViewById(R.id.editButtonsContainer)

        val btnBack: ImageButton = view.findViewById(R.id.btnBack)
        btnBack.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        populateFields()

        // Button click listeners
        btnEditProfile.setOnClickListener { enableEditMode(true) }
        btnCancelEdit.setOnClickListener {
            populateFields()
            enableEditMode(false)
        }
        btnSaveProfile.setOnClickListener { updateProfile() }
        btnLogout.setOnClickListener { logoutUser() }

        return view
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
        editEmail.isEnabled = false // keep email readonly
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
            .enqueue(object : Callback<ApiResponse<User>> {
                override fun onResponse(
                    call: Call<ApiResponse<User>>,
                    response: Response<ApiResponse<User>>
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

                override fun onFailure(call: Call<ApiResponse<User>>, t: Throwable) {
                    btnSaveProfile.isEnabled = true
                    Snackbar.make(editUsername, "Network error: ${t.localizedMessage}", Snackbar.LENGTH_SHORT).show()
                }
            })
    }

    private fun logoutUser() {
        prefs.logout()
        val intent = Intent(requireContext(), LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        requireActivity().finish()
    }
}
