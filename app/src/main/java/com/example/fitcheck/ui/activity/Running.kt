package com.example.fitcheck.ui.activity

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import com.example.fitcheck.R
import com.example.fitcheck.core.api.ApiService
import com.example.fitcheck.core.api.RetrofitClient
import com.example.fitcheck.core.utils.SharedPreferencesManager
import com.example.fitcheck.data.models.api.ApiResponse
import com.example.fitcheck.data.models.api.request.ActivityRecordRequest
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.PolylineOptions
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import kotlin.math.roundToInt

class RunningActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var apiService: ApiService
    private lateinit var prefs: SharedPreferencesManager
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private var googleMap: GoogleMap? = null

    private lateinit var startButton: MaterialButton
    private lateinit var pauseButton: MaterialButton
    private lateinit var stopButton: MaterialButton
    private lateinit var distanceText: TextView
    private lateinit var caloriesText: TextView
    private lateinit var durationText: TextView
    private lateinit var paceText: TextView
    private lateinit var speedText: TextView
    private lateinit var loadingProgress: ProgressBar

    private var isTracking = false
    private var isPaused = false
    private var startTime = 0L
    private var pauseTime = 0L
    private var totalPauseTime = 0L
    private var totalDistance = 0.0
    private var lastLocation: Location? = null
    private val pathPoints = mutableListOf<LatLng>()
    private var isMapReady = false

    companion object {
        private const val MAX_PATH_POINTS = 10000
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_running)

        // Initialize immediately - no blocking operations
        apiService = RetrofitClient.getClient().create(ApiService::class.java)
        prefs = SharedPreferencesManager(this)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // UI bindings
        distanceText = findViewById(R.id.distanceText)
        caloriesText = findViewById(R.id.caloriesText)
        durationText = findViewById(R.id.durationText)
        paceText = findViewById(R.id.paceText)
        speedText = findViewById(R.id.speedText)
        startButton = findViewById(R.id.startRunButton)
        pauseButton = findViewById(R.id.pauseButton)
        stopButton = findViewById(R.id.stopRunButton)
        loadingProgress = findViewById(R.id.loadingProgress)

        // Show loading state
        showLoading(true)

        // Load map asynchronously - this is what was blocking
        lifecycleScope.launch {
            withContext(Dispatchers.Main) {
                val mapFragment = supportFragmentManager.findFragmentById(R.id.mapFragment) as? SupportMapFragment
                mapFragment?.getMapAsync(this@RunningActivity)
            }
        }

        setupLocationUpdates()
        setupButtons()
    }

    private fun setupButtons() {
        // Disable buttons until map is ready
        startButton.isEnabled = false
        pauseButton.isEnabled = false
        stopButton.isEnabled = false

        startButton.setOnClickListener {
            if (!isTracking && isMapReady) startRun()
        }

        pauseButton.setOnClickListener {
            if (isTracking) togglePause()
        }

        stopButton.setOnClickListener {
            if (isTracking) stopRun()
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        isMapReady = true

        // Configure map
        googleMap?.apply {
            uiSettings.isZoomControlsEnabled = true
            uiSettings.isMyLocationButtonEnabled = true

            if (ActivityCompat.checkSelfPermission(
                    this@RunningActivity,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                isMyLocationEnabled = true
                moveToCurrentLocation()
            }
        }

        // Enable start button and hide loading
        showLoading(false)
        startButton.isEnabled = true
    }

    private fun showLoading(show: Boolean) {
        loadingProgress.visibility = if (show) View.VISIBLE else View.GONE
        startButton.visibility = if (show) View.GONE else View.VISIBLE
    }

    private fun setupLocationUpdates() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000)
            .setMinUpdateDistanceMeters(5f)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                if (isTracking && !isPaused && isMapReady) {
                    result.locations.firstOrNull()?.let { location ->
                        updateRunPath(location)
                    }
                }
            }
        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            return
        }

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, mainLooper)
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            Toast.makeText(this, "Location permission required", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun startRun() {
        if (!isMapReady) {
            Toast.makeText(this, "Please wait for map to load", Toast.LENGTH_SHORT).show()
            return
        }

        isTracking = true
        isPaused = false
        startTime = SystemClock.elapsedRealtime()
        totalPauseTime = 0L
        totalDistance = 0.0
        pathPoints.clear()
        lastLocation = null

        googleMap?.clear()
        Toast.makeText(this, "Running started!", Toast.LENGTH_SHORT).show()

        startButton.isEnabled = false
        pauseButton.isEnabled = true
        stopButton.isEnabled = true
    }

    private fun togglePause() {
        if (isPaused) {
            isPaused = false
            val pauseDuration = SystemClock.elapsedRealtime() - pauseTime
            totalPauseTime += pauseDuration
            pauseButton.text = "Pause"
        } else {
            isPaused = true
            pauseTime = SystemClock.elapsedRealtime()
            pauseButton.text = "Resume"
        }
    }

    private fun stopRun() {
        if (totalDistance < 10) {
            Toast.makeText(this, "Distance too short. Run at least 10 meters.", Toast.LENGTH_LONG).show()
            return
        }

        isTracking = false

        val totalElapsedTime = SystemClock.elapsedRealtime() - startTime
        val actualRunningTime = totalElapsedTime - totalPauseTime
        val durationMinutes = actualRunningTime / 60000.0

        val distanceKm = totalDistance / 1000.0
        val calories = calculateCalories(totalDistance, durationMinutes)
        val paceMinPerKm = if (distanceKm > 0) durationMinutes / distanceKm else 0.0
        val avgSpeedKmh = if (durationMinutes > 0) (distanceKm / (durationMinutes / 60.0)) else 0.0

        lifecycleScope.launch {
            saveRunRecord(
                duration = durationMinutes.roundToInt(),
                distance = distanceKm,
                calories = calories,
                pace = paceMinPerKm,
                speed = avgSpeedKmh
            )
        }

        startButton.isEnabled = true
        pauseButton.isEnabled = false
        stopButton.isEnabled = false
    }

    private fun updateRunPath(location: Location) {
        if (pathPoints.size >= MAX_PATH_POINTS) return

        lifecycleScope.launch(Dispatchers.Default) {
            val newLatLng = LatLng(location.latitude, location.longitude)

            if (lastLocation != null) {
                val distance = lastLocation!!.distanceTo(location)
                if (distance in 2.0..100.0) {
                    totalDistance += distance
                }
            }

            lastLocation = location
            pathPoints.add(newLatLng)

            val totalElapsedTime = SystemClock.elapsedRealtime() - startTime
            val actualRunningTime = totalElapsedTime - totalPauseTime
            val duration = actualRunningTime / 1000.0 / 60.0

            val distanceKm = totalDistance / 1000.0
            val calories = calculateCalories(totalDistance, duration)
            val pace = if (distanceKm > 0) duration / distanceKm else 0.0
            val speed = if (duration > 0) (distanceKm / (duration / 60.0)) else 0.0

            withContext(Dispatchers.Main) {
                distanceText.text = String.format("%.2f km", distanceKm)
                durationText.text = String.format("%.1f min", duration)
                caloriesText.text = String.format("%.0f cal", calories)
                paceText.text = String.format("%.2f min/km", pace)
                speedText.text = String.format("%.1f km/h", speed)

                drawPolyline()
                googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(newLatLng, 16f))
            }
        }
    }

    private fun drawPolyline() {
        if (pathPoints.size < 2 || googleMap == null) return

        googleMap?.clear()

        val polyline = PolylineOptions()
            .color(R.color.colorPrimary)
            .width(10f)
            .addAll(pathPoints)
        googleMap?.addPolyline(polyline)
    }

    private fun calculateCalories(distanceMeters: Double, durationMinutes: Double): Double {
        val currentUser = prefs.getUser()
        val weight = currentUser?.weight_kg ?: 70.0
        val distanceKm = distanceMeters / 1000.0
        val speedKmh = if (durationMinutes > 0) (distanceKm / (durationMinutes / 60.0)) else 0.0

        val met = when {
            speedKmh < 6.4 -> 6.0
            speedKmh < 8.0 -> 8.3
            speedKmh < 9.7 -> 9.8
            speedKmh < 11.3 -> 11.0
            speedKmh < 12.9 -> 11.5
            speedKmh < 14.5 -> 12.8
            speedKmh < 16.1 -> 14.5
            else -> 16.0
        }

        val durationHours = durationMinutes / 60.0
        return met * weight * durationHours
    }

    private suspend fun saveRunRecord(
        duration: Int,
        distance: Double,
        calories: Double,
        pace: Double,
        speed: Double
    ) {
        val currentUser = prefs.getUser()
        if (currentUser == null) {
            withContext(Dispatchers.Main) {
                Toast.makeText(this@RunningActivity, "User not found", Toast.LENGTH_SHORT).show()
            }
            return
        }

        val request = ActivityRecordRequest(
            user_id = currentUser.id,
            activity_id = 1,
            duration_minutes = duration,
            calories_burned = calories.roundToInt(),
            distance_km = distance,
            pace_min_per_km = String.format("%.2f", pace),
            avg_speed_kmh = speed,
            notes = "GPS-tracked running session"
        )

        withContext(Dispatchers.Main) {
            apiService.insertActivityRecord(request).enqueue(object : Callback<ApiResponse<Void>> {
                override fun onResponse(call: Call<ApiResponse<Void>>, response: Response<ApiResponse<Void>>) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        Toast.makeText(this@RunningActivity, "Run saved! 🏁", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        val errorMsg = response.body()?.message ?: "Failed to save"
                        Toast.makeText(this@RunningActivity, errorMsg, Toast.LENGTH_LONG).show()
                    }
                }

                override fun onFailure(call: Call<ApiResponse<Void>>, t: Throwable) {
                    Toast.makeText(this@RunningActivity, "Network error: ${t.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            })
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }

    private fun moveToCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            location?.let {
                val currentLatLng = LatLng(it.latitude, it.longitude)
                googleMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 16f))
            }
        }
    }
}