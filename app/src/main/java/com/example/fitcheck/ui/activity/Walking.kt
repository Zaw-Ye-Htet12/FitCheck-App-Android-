package com.example.fitcheck.ui.activity

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.os.Bundle
import android.os.SystemClock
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

class WalkingActivity : AppCompatActivity(), OnMapReadyCallback, SensorEventListener {

    private lateinit var apiService: ApiService
    private lateinit var prefs: SharedPreferencesManager
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private lateinit var googleMap: GoogleMap

    private lateinit var startButton: MaterialButton
    private lateinit var pauseButton: MaterialButton
    private lateinit var stopButton: MaterialButton

    private lateinit var distanceText: TextView
    private lateinit var caloriesText: TextView
    private lateinit var durationText: TextView
    private lateinit var paceText: TextView
    private lateinit var speedText: TextView
    private lateinit var stepsText: TextView

    // tracking state
    private var isTracking = false
    private var isPaused = false
    private var startTime = 0L
    private var pauseTime = 0L
    private var totalDistanceMeters = 0.0
    private var lastLocation: Location? = null
    private val pathPoints = mutableListOf<LatLng>()

    // step sensor
    private var sensorManager: SensorManager? = null
    private var stepSensor: Sensor? = null
    private var initialStepCount: Float? = null
    private var stepsDuringSession = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_walking)

        apiService = RetrofitClient.getClient().create(ApiService::class.java)
        prefs = SharedPreferencesManager(this)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // UI binds
        distanceText = findViewById(R.id.distanceText)
        caloriesText = findViewById(R.id.caloriesText)
        durationText = findViewById(R.id.durationText)
        paceText = findViewById(R.id.paceText)
        speedText = findViewById(R.id.speedText)
        stepsText = findViewById(R.id.stepsText)

        startButton = findViewById(R.id.startWalkButton)
        pauseButton = findViewById(R.id.pauseWalkButton)
        stopButton = findViewById(R.id.stopWalkButton)

        val mapFragment = supportFragmentManager.findFragmentById(R.id.mapFragment) as SupportMapFragment
        mapFragment.getMapAsync(this)

        setupLocationUpdates()
        setupStepSensor()

        startButton.setOnClickListener { if (!isTracking) startWalk() }
        pauseButton.setOnClickListener { if (isTracking) togglePause() }
        stopButton.setOnClickListener { if (isTracking) stopWalk() }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        googleMap.uiSettings.isZoomControlsEnabled = true
        googleMap.uiSettings.isMyLocationButtonEnabled = true
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED
        ) {
            googleMap.isMyLocationEnabled = true
            moveToCurrentLocation()
        }
    }

    private fun setupLocationUpdates() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000)
            .setMinUpdateDistanceMeters(3f)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                if (isTracking && !isPaused) {
                    for (location in result.locations) updateWalkPath(location)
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
    ) { granted ->
        if (!granted) {
            Toast.makeText(this, "Location permission is required.", Toast.LENGTH_LONG).show()
        } else {
            setupLocationUpdates()
        }
    }

    private fun setupStepSensor() {
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        // If no hardware step counter, we'll keep stepsAsFallback to 0 and not crash.
    }

    private fun startWalk() {
        // check permissions
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            return
        }

        isTracking = true
        isPaused = false
        startTime = SystemClock.elapsedRealtime()
        totalDistanceMeters = 0.0
        pathPoints.clear()
        lastLocation = null
        initialStepCount = null
        stepsDuringSession = 0

        googleMap.clear()
        Toast.makeText(this, "Walk started", Toast.LENGTH_SHORT).show()

        startButton.isEnabled = false
        pauseButton.isEnabled = true
        stopButton.isEnabled = true

        // register sensor listener if available
        stepSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    private fun togglePause() {
        if (isPaused) {
            // resume
            isPaused = false
            startTime += SystemClock.elapsedRealtime() - pauseTime
            pauseButton.text = "Pause"
            Toast.makeText(this, "Resumed", Toast.LENGTH_SHORT).show()
            // re-register sensor
            stepSensor?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        } else {
            // pause
            isPaused = true
            pauseTime = SystemClock.elapsedRealtime()
            pauseButton.text = "Resume"
            Toast.makeText(this, "Paused", Toast.LENGTH_SHORT).show()
            // unregister sensor to save battery
            sensorManager?.unregisterListener(this)
        }
    }

    private fun stopWalk() {
        isTracking = false
        isPaused = false
        // unregister sensor
        sensorManager?.unregisterListener(this)

        val durationMinutes = ((SystemClock.elapsedRealtime() - startTime) / 60000.0)
        val calories = calculateCalories(totalDistanceMeters, durationMinutes)
        val avgSpeedKmh = if (durationMinutes > 0) (totalDistanceMeters / 1000.0) / (durationMinutes / 60.0) else 0.0
        val paceString = formatPace(totalDistanceMeters, durationMinutes)
        val steps = stepsDuringSession

        lifecycleScope.launch {
            saveWalkRecord(durationMinutes.roundToInt(), totalDistanceMeters, calories, paceString, avgSpeedKmh, steps)
        }

        Toast.makeText(this, "Walk saved", Toast.LENGTH_SHORT).show()

        startButton.isEnabled = true
        pauseButton.isEnabled = false
        stopButton.isEnabled = false
    }

    private fun updateWalkPath(location: Location) {
        lifecycleScope.launch(Dispatchers.Default) {
            val newLatLng = LatLng(location.latitude, location.longitude)

            lastLocation?.let { last ->
                val d = last.distanceTo(location).toDouble()
                if (d > 0.5) { // filter tiny jumps
                    totalDistanceMeters += d
                }
            }

            lastLocation = location
            pathPoints.add(newLatLng)

            val durationMinutes = (SystemClock.elapsedRealtime() - startTime) / 1000.0 / 60.0
            val calories = calculateCalories(totalDistanceMeters, durationMinutes)
            val avgSpeedKmh = if (durationMinutes > 0) (totalDistanceMeters / 1000.0) / (durationMinutes / 60.0) else 0.0
            val paceString = formatPace(totalDistanceMeters, durationMinutes)

            withContext(Dispatchers.Main) {
                distanceText.text = String.format("%.2f km", totalDistanceMeters / 1000.0)
                durationText.text = String.format("%.1f min", durationMinutes)
                caloriesText.text = String.format("%.0f cal", calories)
                speedText.text = String.format("Avg: %.1f km/h", avgSpeedKmh)
                paceText.text = "Pace: $paceString min/km"
                stepsText.text = "Steps: $stepsDuringSession"

                drawPolyline()
                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(newLatLng, 16f))
            }
        }
    }

    private fun drawPolyline() {
        if (pathPoints.size < 2) return
        val polyline = PolylineOptions().addAll(pathPoints).width(8f)
        googleMap.addPolyline(polyline)
    }

    private fun calculateCalories(distanceMeters: Double, durationMinutes: Double): Double {
        // Walking calorie estimate using MET ~ 3.3 (normal walk) to 4.3 (brisk)
        val currentUser = prefs.getUser()
        val weight = currentUser?.weight_kg ?: 70.0
        val distanceKm = distanceMeters / 1000.0
        val speedKmh = if (durationMinutes > 0) (distanceKm / (durationMinutes / 60.0)) else 0.0

        val met = when {
            speedKmh < 4.8 -> 3.3   // casual walking
            speedKmh < 6.4 -> 3.8   // moderate
            else -> 4.3             // brisk
        }

        val durationHours = durationMinutes / 60.0
        return met * weight * durationHours
    }

    private fun formatPace(distanceMeters: Double, durationMinutes: Double): String {
        if (distanceMeters <= 0.0 || durationMinutes <= 0.0) return "0:00"
        val secs = (durationMinutes * 60.0)
        val paceSecPerKm = secs / (distanceMeters / 1000.0)
        val min = (paceSecPerKm / 60).toInt()
        val sec = (paceSecPerKm % 60).toInt()
        return String.format("%d:%02d", min, sec)
    }

    // SAVE record to backend (fields: duration, calories, distance, pace, avg_speed, steps)
    private suspend fun saveWalkRecord(
        durationMinutes: Int,
        distanceMeters: Double,
        calories: Double,
        pace: String,
        avgSpeedKmh: Double,
        steps: Int
    ) {
        withContext(Dispatchers.IO) {
            val currentUser = prefs.getUser() ?: return@withContext
            val request = ActivityRecordRequest(
                user_id = currentUser.id,
                activity_id = 2, // walking
                duration_minutes = durationMinutes,
                calories_burned = calories.roundToInt(),
                distance_km = (distanceMeters / 1000.0),
                pace_min_per_km = pace, // ActivityRecordRequest uses Double for pace in your model — if not, adapt to String
                avg_speed_kmh = avgSpeedKmh,
                steps = steps,
                notes = "GPS + step-count walk"
            )

            apiService.insertActivityRecord(request).enqueue(object : Callback<ApiResponse<Void>> {
                override fun onResponse(call: Call<ApiResponse<Void>>, response: Response<ApiResponse<Void>>) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        runOnUiThread {
                            Toast.makeText(this@WalkingActivity, "Walk record saved successfully", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    } else {
                        runOnUiThread {
                            Toast.makeText(this@WalkingActivity, "Failed to save walk record", Toast.LENGTH_LONG).show()
                        }
                    }
                }

                override fun onFailure(call: Call<ApiResponse<Void>>, t: Throwable) {
                    runOnUiThread {
                        Toast.makeText(this@WalkingActivity, "Network error: ${t.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }
            })
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!isTracking || isPaused) return
        if (event?.sensor?.type == Sensor.TYPE_STEP_COUNTER) {
            val count = event.values[0]
            if (initialStepCount == null) {
                initialStepCount = count
            }
            initialStepCount?.let { startCount ->
                stepsDuringSession = (count - startCount).toInt().coerceAtLeast(0)
                runOnUiThread { stepsText.text = "Steps: $stepsDuringSession" }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // no-op
    }

    override fun onDestroy() {
        super.onDestroy()
        fusedLocationClient.removeLocationUpdates(locationCallback)
        sensorManager?.unregisterListener(this)
    }

    private fun moveToCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            return
        }
        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            location?.let {
                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 16f))
            }
        }
    }
}
