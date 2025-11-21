package com.example.fitcheck

import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout


class SetGoalDialog(
    private val onGoalSaved: (calorieGoal: Int, durationDays: Int) -> Unit
): DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = layoutInflater.inflate(R.layout.dialog_set_goal, null)

        val calorieInputLayout: TextInputLayout = view.findViewById(R.id.calorieInputLayout)
        val durationInputLayout: TextInputLayout = view.findViewById(R.id.durationInputLayout)
        val calorieInput: TextInputEditText = view.findViewById(R.id.calorieInput)
        val durationInput: TextInputEditText = view.findViewById(R.id.durationInput)
        val saveButton: MaterialButton = view.findViewById(R.id.saveButton)
        val cancelButton: MaterialButton = view.findViewById(R.id.cancelButton)

        arguments?.let {
            val existingCalories = it.getInt("targetCalories", 0)
            val existingDuration = it.getInt("durationDays", 0)
            if (existingCalories > 0) calorieInput.setText(existingCalories.toString())
            if (existingDuration > 0) durationInput.setText(existingDuration.toString())
        }


        val dialog = AlertDialog.Builder(requireContext())
            .setView(view)
            .create()

        saveButton.setOnClickListener {
            val calorieText = calorieInput.text.toString().trim()
            val durationText = durationInput.text.toString().trim()

            var isValid = true

            if (calorieText.isEmpty()) {
                calorieInputLayout.error = "Calorie target is required"
                isValid = false
            } else {
                calorieInputLayout.error = null
            }

            if (durationText.isEmpty()) {
                durationInputLayout.error = "Duration is required"
                isValid = false
            } else {
                durationInputLayout.error = null
            }

            if (isValid) {
                try {
                    val calorieGoal = calorieText.toInt()
                    val durationDays = durationText.toInt()

                    onGoalSaved(calorieGoal, durationDays)

                    Toast.makeText(
                        requireContext(),
                        "Goal saved: $calorieGoal calories in $durationDays days",
                        Toast.LENGTH_SHORT
                    ).show()

                    dialog.dismiss()
                } catch (e: NumberFormatException) {
                    Toast.makeText(requireContext(), "Invalid number format", Toast.LENGTH_SHORT).show()
                }
            }
        }

        cancelButton.setOnClickListener { dialog.dismiss() }

        return dialog
    }
}