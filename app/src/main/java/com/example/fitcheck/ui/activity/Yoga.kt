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
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.slider.Slider
import com.google.android.material.textfield.TextInputEditText
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import kotlin.math.roundToInt

class YogaActivity : AppCompatActivity() {

    private lateinit var apiService: ApiService
    private lateinit var prefs: SharedPreferencesManager

    // UI elements
    private lateinit var durationInput: Slider
    private lateinit var intensityInput: AutoCompleteTextView
    private lateinit var poseInput: AutoCompleteTextView
    private lateinit var mindfulnessInput: Slider
    private lateinit var notesInput: TextInputEditText
    private lateinit var estimatedCaloriesText: TextView
    private lateinit var saveButton: MaterialButton

    // Intensity levels with MET values
    private val intensityLevels = mapOf(
        "Light" to 2.5,
        "Moderate" to 3.0,
        "Vigorous" to 4.0
    )

    // Popular yoga poses
    private val popularPoses = listOf(
        "Downward Dog",
        "Tree Pose",
        "Warrior I",
        "Warrior II",
        "Triangle Pose",
        "Child's Pose",
        "Cobra Pose",
        "Seated Forward Bend",
        "Bridge Pose",
        "Cat-Cow Pose"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_yoga)

        apiService = RetrofitClient.getClient().create(ApiService::class.java)
        prefs = SharedPreferencesManager(this)

        // Bind UI
        durationInput = findViewById(R.id.durationSlider)
        intensityInput = findViewById(R.id.intensityInput)
        poseInput = findViewById(R.id.poseInput)
        mindfulnessInput = findViewById(R.id.mindfulnessSlider)
        notesInput = findViewById(R.id.notesInput)
        estimatedCaloriesText = findViewById(R.id.estimatedCaloriesText)
        saveButton = findViewById(R.id.saveButton)

        setupIntensityDropdown()
        setupPoseDropdown()
        setupCalorieCalculation()

        saveButton.setOnClickListener { saveSession() }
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

    private fun setupPoseDropdown() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            popularPoses
        )
        poseInput.setAdapter(adapter)
    }

    private fun setupCalorieCalculation() {
        val textWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                updateCalorieEstimate()
            }
        }

        durationInput.addOnChangeListener { _, _, _ -> updateCalorieEstimate() }
        mindfulnessInput.addOnChangeListener { _, _, _ -> updateCalorieEstimate() }
        intensityInput.setOnItemClickListener { _, _, _, _ -> updateCalorieEstimate() }
    }

    private fun updateCalorieEstimate() {
        val duration = durationInput.value.roundToInt()
        val intensity = intensityInput.text.toString()
        val mindfulness = mindfulnessInput.value.roundToInt()

        if (duration > 0 && intensity.isNotEmpty()) {
            val calories = calculateCalories(duration, intensity, mindfulness)
            estimatedCaloriesText.text = "$calories cal"
        } else {
            estimatedCaloriesText.text = "0 cal"
        }
    }

    private fun calculateCalories(durationMinutes: Int, intensityLevel: String, mindfulness: Int): Int {
        val currentUser = prefs.getUser()
        val bodyWeight = currentUser?.weight_kg ?: 70.0

        val met = intensityLevels[intensityLevel] ?: 3.0
        val durationHours = durationMinutes / 60.0

        // Base calories burned
        var calories = met * bodyWeight * durationHours

        // Mindfulness factor: more focus increases effectiveness slightly
        calories *= 1.0 + (mindfulness / 50.0) // mindfulness 1-10 adds 2% per point

        return calories.roundToInt()
    }

    private fun saveSession() {
        val currentUser = prefs.getUser() ?: run {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show()
            return
        }

        val userId = currentUser.id
        val activityId = 5 // Yoga

        val durationMinutes = durationInput.value.roundToInt()
        val intensityLevel = intensityInput.text.toString().trim()
        val poseName = poseInput.text.toString().trim().ifBlank { null }
        val mindfulness = mindfulnessInput.value.roundToInt()
        val notes = notesInput.text.toString().trim().ifBlank { null }

        var isValid = true

        // Intensity validation
        if (intensityLevel.isEmpty() || !intensityLevels.containsKey(intensityLevel)) {
            intensityInput.error = "Select a valid intensity"
            isValid = false
        } else {
            intensityInput.error = null
        }

        // Mindfulness validation (1-10)
        if (mindfulness !in 1..10) {
            Toast.makeText(this, "Mindfulness must be between 1 and 10", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        // Pose name validation (optional, max 50 chars)
        if (poseName != null && poseName.length > 50) {
            poseInput.error = "Pose name too long"
            isValid = false
        } else {
            poseInput.error = null
        }

        // Notes validation (optional, max 200 chars)
        if (notes != null && notes.length > 200) {
            notesInput.error = "Notes too long"
            isValid = false
        } else {
            notesInput.error = null
        }

        if (!isValid) return

        val caloriesBurned = calculateCalories(durationMinutes, intensityLevel, mindfulness)

        val request = ActivityRecordRequest(
            user_id = userId,
            activity_id = activityId,
            duration_minutes = durationMinutes,
            calories_burned = caloriesBurned,
            intensity_level = intensityLevel,
            pose_name = poseName,
            mindfulness_level = mindfulness,
            notes = notes
        )

        saveButton.isEnabled = false
        saveButton.text = "Saving..."

        apiService.insertActivityRecord(request).enqueue(object : Callback<ApiResponse<Void>> {
            override fun onResponse(call: Call<ApiResponse<Void>>, response: Response<ApiResponse<Void>>) {
                saveButton.isEnabled = true
                saveButton.text = "Save Session"

                if (response.isSuccessful && response.body()?.success == true) {
                    MaterialAlertDialogBuilder(this@YogaActivity)
                        .setTitle("Session Saved! 🧘")
                        .setMessage("You burned $caloriesBurned calories.\nKeep it up!")
                        .setPositiveButton("Done") { dialog, _ -> dialog.dismiss(); finish() }
                        .show()
                } else {
                    Toast.makeText(this@YogaActivity, "Failed: ${response.body()?.message ?: response.code()}", Toast.LENGTH_LONG).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<Void>>, t: Throwable) {
                saveButton.isEnabled = true
                saveButton.text = "Save Session"
                Toast.makeText(this@YogaActivity, "Network error: ${t.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        })
    }

}
