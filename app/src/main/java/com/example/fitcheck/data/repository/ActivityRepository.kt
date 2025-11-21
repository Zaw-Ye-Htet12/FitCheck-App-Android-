package com.example.fitcheck.data.repository

import com.example.fitcheck.core.api.RetrofitClient
import com.example.fitcheck.data.models.api.ApiResponse
import com.example.fitcheck.data.models.api.request.ActivityRecordRequest
import retrofit2.Response
import retrofit2.awaitResponse

class ActivityRepository {
    suspend fun insertActivityRecord(request: ActivityRecordRequest): Response<ApiResponse<Void>> {
        return RetrofitClient.getApiService().insertActivityRecord(request).awaitResponse()
    }
}