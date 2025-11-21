package com.example.fitcheck.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fitcheck.data.models.api.request.ActivityRecordRequest
import com.example.fitcheck.data.repository.ActivityRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ActivityViewModel(
    private val repository: ActivityRepository = ActivityRepository()
) : ViewModel() {

    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status

    fun insertActivityRecord(request: ActivityRecordRequest) {
        viewModelScope.launch {
            try {
                val response = repository.insertActivityRecord(request)
                if (response.isSuccessful && response.body() != null) {
                    _status.value = response.body()!!.message
                } else {
                    _status.value = "Failed: ${response.message()}"
                }
            } catch (e: Exception) {
                _status.value = "Error: ${e.message}"
            }
        }
    }
}
