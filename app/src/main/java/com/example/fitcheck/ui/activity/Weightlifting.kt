package com.example.fitcheck.ui.activity

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.fitcheck.R
import com.example.fitcheck.core.api.ApiService
import com.example.fitcheck.core.api.RetrofitClient
import com.example.fitcheck.core.utils.SharedPreferencesManager
import com.example.fitcheck.data.models.api.request.ActivityRecordRequest
import com.example.fitcheck.data.models.api.ApiResponse
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import kotlin.math.roundToInt

class WeightliftingActivity : AppCompatActivity() {

    private lateinit var apiService: ApiService
    private lateinit var prefs: SharedPreferencesManager

    // UI elements
    private lateinit var durationInput: TextInputEditText
    private lateinit var intensityInput: AutoCompleteTextView
    private lateinit var setsInput: TextInputEditText
    private lateinit var repsInput: TextInputEditText
    private lateinit var weightInput: TextInputEditText
    private lateinit var notesInput: TextInputEditText
    private lateinit var estimatedCaloriesText: TextView
    private lateinit var saveButton: MaterialButton

    // Intensity levels with MET values
    private val intensityLevels = mapOf(
        "Light" to 3.5,
        "Moderate" to 5.0,
        "Heavy" to 6.0,
        "Very Heavy" to 8.0
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_weightlifting)

        // Initialize
        apiService = RetrofitClient.getClient().create(ApiService::class.java)
        prefs = SharedPreferencesManager(this)


        // Bind UI components
        durationInput = findViewById(R.id.durationInput)
        intensityInput = findViewById(R.id.intensityInput)
        setsInput = findViewById(R.id.setsInput)
        repsInput = findViewById(R.id.repsInput)
        weightInput = findViewById(R.id.weightInput)
        notesInput = findViewById(R.id.notesInput)
        estimatedCaloriesText = findViewById(R.id.estimatedCaloriesText)
        saveButton = findViewById(R.id.saveButton)

        // Setup intensity dropdown
        setupIntensityDropdown()

        // Setup real-time calorie calculation
        setupCalorieCalculation()

        // Handle Save button
        saveButton.setOnClickListener {
            saveWorkout()
        }
    }

    private fun setupIntensityDropdown() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            intensityLevels.keys.toList()
        )
        intensityInput.setAdapter(adapter)
        intensityInput.setText("Moderate", false)
    }

    private fun setupCalorieCalculation() {
        val textWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                updateCalorieEstimate()
            }
        }

        durationInput.addTextChangedListener(textWatcher)
        setsInput.addTextChangedListener(textWatcher)
        repsInput.addTextChangedListener(textWatcher)
        weightInput.addTextChangedListener(textWatcher)

        intensityInput.setOnItemClickListener { _, _, _, _ ->
            updateCalorieEstimate()
        }
    }

    private fun updateCalorieEstimate() {
        val duration = durationInput.text.toString().toIntOrNull() ?: 0
        val intensity = intensityInput.text.toString()
        val sets = setsInput.text.toString().toIntOrNull() ?: 0
        val reps = repsInput.text.toString().toIntOrNull() ?: 0
        val weight = weightInput.text.toString().toDoubleOrNull() ?: 0.0

        if (duration > 0 && intensity.isNotEmpty()) {
            val calories = calculateCalories(duration, intensity, sets, reps, weight)
            estimatedCaloriesText.text = "$calories cal"
        } else {
            estimatedCaloriesText.text = "0 cal"
        }
    }

    private fun calculateCalories(
        durationMinutes: Int,
        intensityLevel: String,
        sets: Int,
        reps: Int,
        weightKgLifted: Double
    ): Int {
        val currentUser = prefs.getUser()
        val bodyWeight = currentUser?.weight_kg ?: 70.0

        // Base MET based on intensity
        val met = intensityLevels[intensityLevel] ?: 5.0

        // Duration in hours
        val durationHours = durationMinutes / 60.0

        // Base calories burned
        var calories = met * bodyWeight * durationHours

        // Adjustment for volume (sets × reps × load)
        val volumeFactor = if (sets > 0 && reps > 0 && weightKgLifted > 0) {
            val trainingVolume = sets * reps * weightKgLifted
            1.0 + (trainingVolume / 10000.0) // each 10,000 kg adds ~100% effort
        } else 1.0

        calories *= volumeFactor

        return calories.roundToInt()
    }

    private fun saveWorkout() {
        val currentUser = prefs.getUser()
        if (currentUser == null) {
            showErrorDialog("Authentication Required", "Please log in first to save your workout.")
            return
        }

        val userId = currentUser.id
        val activityId = 4  // Weightlifting

        // Collect REQUIRED input
        val durationMinutes = durationInput.text.toString().toIntOrNull()
        val intensityLevel = intensityInput.text.toString()
        val sets = setsInput.text.toString().toIntOrNull()
        val reps = repsInput.text.toString().toIntOrNull()
        val weightKg = weightInput.text.toString().toDoubleOrNull()

        // Validate mandatory fields
        if (durationMinutes == null || durationMinutes <= 0) {
            Toast.makeText(this, "Please enter workout duration", Toast.LENGTH_SHORT).show()
            durationInput.requestFocus()
            return
        }

        if (intensityLevel.isEmpty()) {
            Toast.makeText(this, "Please select intensity level", Toast.LENGTH_SHORT).show()
            return
        }

        if (sets == null || sets <= 0) {
            Toast.makeText(this, "Please enter number of sets", Toast.LENGTH_SHORT).show()
            setsInput.requestFocus()
            return
        }

        if (reps == null || reps <= 0) {
            Toast.makeText(this, "Please enter number of reps", Toast.LENGTH_SHORT).show()
            repsInput.requestFocus()
            return
        }

        if (weightKg == null || weightKg <= 0) {
            Toast.makeText(this, "Please enter weight lifted", Toast.LENGTH_SHORT).show()
            weightInput.requestFocus()
            return
        }

        // Calculate calories
        val caloriesBurned = calculateCalories(durationMinutes, intensityLevel, sets, reps, weightKg)
        val notes = notesInput.text.toString().ifBlank { null }

        // Create request object
        val request = ActivityRecordRequest(
            user_id = userId,
            activity_id = activityId,
            duration_minutes = durationMinutes,
            calories_burned = caloriesBurned,
            intensity_level = intensityLevel,
            sets = sets,
            reps = reps,
            weight_kg = weightKg,
            notes = notes
        )

        // Disable button during save
        saveButton.isEnabled = false
        saveButton.text = "Saving..."

        // API Call
        apiService.insertActivityRecord(request).enqueue(object : Callback<ApiResponse<Void>> {
            override fun onResponse(
                call: Call<ApiResponse<Void>>,
                response: Response<ApiResponse<Void>>
            ) {
                if (response.isSuccessful && response.body()?.success == true) {
                    showSuccessDialog(caloriesBurned)
                } else {
                    val errorMessage = response.body()?.message ?: "Unknown server error"
                    val errorCode = response.code()
                    showErrorDialog(
                        "Save Failed",
                        "Unable to save your workout.\n\nError: $errorMessage\nCode: $errorCode"
                    )
                    saveButton.isEnabled = true
                    saveButton.text = "Save Workout"
                }
            }

            override fun onFailure(call: Call<ApiResponse<Void>>, t: Throwable) {
                showErrorDialog(
                    "Network Error",
                    "Failed to connect to the server.\n\nPlease check your internet connection and try again.\n\nDetails: ${t.localizedMessage}"
                )
                saveButton.isEnabled = true
                saveButton.text = "Save Workout"
            }
        })
    }

    private fun showSuccessDialog(caloriesBurned: Int) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Workout Saved! 💪")
            .setMessage("Great job! You burned $caloriesBurned calories.\n\nKeep up the good work!")
            .setIcon(R.drawable.ic_check)
            .setPositiveButton("Done") { dialog, _ ->
                dialog.dismiss()
                finish()  // Go back to previous screen
            }
            .setCancelable(false)
            .show()
    }

    private fun showErrorDialog(title: String, message: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setIcon(android.R.drawable.ic_dialog_alert)
            .setPositiveButton("OK") { dialog, _ ->
                dialog.dismiss()
            }
            .setNegativeButton("Retry") { dialog, _ ->
                dialog.dismiss()
                saveWorkout()
            }
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}