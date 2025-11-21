package com.example.fitcheck.core.api

import com.example.fitcheck.data.models.Activity
import com.example.fitcheck.data.models.User
import com.example.fitcheck.data.models.api.ApiResponse
import com.example.fitcheck.data.models.api.request.ActivityRecordRequest
import com.example.fitcheck.data.models.api.response.LoginResponse
import com.example.fitcheck.data.models.api.response.RegisterResponse
import com.example.fitcheck.data.models.api.request.LoginRequest
import com.example.fitcheck.data.models.api.request.RegisterRequest
import com.example.fitcheck.data.models.api.request.SetGoalRequest
import com.example.fitcheck.data.models.api.request.UpdateProfileRequest
import com.example.fitcheck.data.models.api.response.ActivityBreakdownResponse
import com.example.fitcheck.data.models.api.response.GoalResponse
import com.example.fitcheck.data.models.api.response.RecentActivityResponse
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query

interface ApiService {
    @Headers("Content-Type: application/json")
    @POST("login.php")
    fun loginUser(@Body loginRequest: LoginRequest): Call<LoginResponse>

    @Headers("Content-Type: application/json")
    @POST("register.php")
    fun registerUser(@Body registerRequest: RegisterRequest): Call<RegisterResponse>

    @Headers("Content-Type: application/json")
    @POST("update_profile.php")
    fun updateProfile(@Body updateProfileRequest: UpdateProfileRequest): Call<ApiResponse<User>>

    @GET("activities.php")
    fun getActivities(): Call<ApiResponse<List<Activity>>>

    @POST("goals.php")
    fun setGoal(@Body goal: SetGoalRequest): Call<ApiResponse<GoalResponse>>

    @GET("get_current_goal.php")
    fun getCurrentGoal(@Query("user_id") userId: Int): Call<ApiResponse<GoalResponse>>

    @GET("mark_goal_done.php")
    fun markGoalAsDone(
        @Query("user_id") userId: Int
    ): Call<ApiResponse<Void>>

    @POST("activity_records.php")
    fun insertActivityRecord(
        @Body activity: ActivityRecordRequest
    ): Call<ApiResponse<Void>>

    @GET("get_recent_activities.php")
    fun getRecentActivities(@Query("user_id") userId: Int): Call<ApiResponse<List<RecentActivityResponse>>>

    @GET("get_activity_breakdown.php")
    fun getActivityBreakdown(
        @Query("user_id") userId: Int
    ): Call<ApiResponse<List<ActivityBreakdownResponse>>>

}
