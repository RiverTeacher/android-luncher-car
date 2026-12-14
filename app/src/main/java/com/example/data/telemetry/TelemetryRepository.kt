package com.example.data.telemetry

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Fuses high-frequency GPS location fixes with Android linear acceleration sensor readings
 * to provide smooth, responsive km/h speedometer updates and longitudinal G-force feedback.
 */
class TelemetryRepository(private val context: Context) : SensorEventListener {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)
    private val sensorManager: SensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val linearAccelSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    private val rawAccelSensor: Sensor? =
        if (linearAccelSensor == null) sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null

    private val _state = MutableStateFlow(
        TelemetryState(
            hasLocationPermission = checkLocationPermission(),
            hasAccelerometer = linearAccelSensor != null || rawAccelSensor != null,
            gpsStatus = if (checkLocationPermission()) GpsStatus.SEARCHING else GpsStatus.PERMISSION_REQUIRED
        )
    )
    val state: StateFlow<TelemetryState> = _state.asStateFlow()

    private var isTrackingLocation = false
    private var isTrackingSensor = false

    private var lastLocation: Location? = null
    private var lastBearingAnchor: Location? = null
    private var smoothedBearingDeg: Float = 0f
    private var hasValidBearing: Boolean = false
    private var lastGpsTimestampMs: Long = 0L
    private var lastSensorTimestampNs: Long = 0L
    private var fusedSpeedMps: Float = 0f
    private var lastGpsSpeedMps: Float = 0f
    private val gravity = FloatArray(3)
    private var smoothedAccelG: Float = 0f

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            handleLocationUpdate(location)
        }
    }

    fun checkLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun startTracking() {
        startSensorTracking()
        val granted = checkLocationPermission()
        if (!granted) {
            _state.update {
                it.copy(
                    hasLocationPermission = false,
                    gpsStatus = GpsStatus.PERMISSION_REQUIRED
                )
            }
            return
        }
        _state.update {
            it.copy(
                hasLocationPermission = true,
                gpsStatus = if (it.latitude != null) GpsStatus.LOCKED else GpsStatus.SEARCHING
            )
        }
        startLocationTracking()
    }

    fun stopTracking() {
        if (isTrackingLocation) {
            fusedLocationClient.removeLocationUpdates(locationCallback)
            isTrackingLocation = false
        }
        if (isTrackingSensor) {
            sensorManager.unregisterListener(this)
            isTrackingSensor = false
        }
    }

    fun resetMaxSpeed() {
        _state.update { it.copy(maxSpeedKmh = it.speedKmh) }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationTracking() {
        if (isTrackingLocation) return

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                handleLocationUpdate(location)
            }
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 500L)
            .setMinUpdateIntervalMillis(250L)
            .setWaitForAccurateLocation(false)
            .build()

        runCatching {
            fusedLocationClient.requestLocationUpdates(
                request,
                locationCallback,
                Looper.getMainLooper()
            )
            isTrackingLocation = true
        }
    }

    private fun startSensorTracking() {
        if (isTrackingSensor) return
        val sensor = linearAccelSensor ?: rawAccelSensor ?: return
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        isTrackingSensor = true
    }

    private fun handleLocationUpdate(location: Location) {
        val nowMs = System.currentTimeMillis()
        val computedSpeedMps = computeSpeedMps(location)
        lastLocation = location
        lastGpsTimestampMs = nowMs

        // Suppress minor stationary GPS jitter (< 1.5 km/h)
        val cleanGpsMps = if (computedSpeedMps < 0.42f) 0f else computedSpeedMps
        lastGpsSpeedMps = cleanGpsMps

        // Blend GPS velocity strongly with sensor-predicted velocity for crisp accuracy
        fusedSpeedMps = if (cleanGpsMps == 0f) {
            fusedSpeedMps * 0.35f
        } else {
            fusedSpeedMps * 0.25f + cleanGpsMps * 0.75f
        }
        if (fusedSpeedMps < 0.35f) fusedSpeedMps = 0f

        val speedKmh = fusedSpeedMps * 3.6f
        val rawGpsKmh = cleanGpsMps * 3.6f
        val resolvedBearing = resolveStableBearing(location, speedKmh)

        _state.update { current ->
            current.copy(
                latitude = location.latitude,
                longitude = location.longitude,
                bearing = resolvedBearing,
                accuracyMeters = if (location.hasAccuracy()) location.accuracy else current.accuracyMeters,
                speedKmh = speedKmh,
                rawGpsSpeedKmh = rawGpsKmh,
                maxSpeedKmh = max(current.maxSpeedKmh, speedKmh),
                gpsStatus = GpsStatus.LOCKED,
                hasLocationPermission = true
            )
        }
    }

    /**
     * Resolves a stable heading-up bearing in degrees [0, 360).
     * Locks heading while stationary (< 3 km/h) to avoid GPS multipath spinning,
     * falls back to displacement bearing when hardware bearing is unavailable,
     * and smooths turns along the shortest circular angular path.
     */
    private fun resolveStableBearing(location: Location, speedKmh: Float): Float {
        val anchor = lastBearingAnchor
        if (anchor == null) {
            lastBearingAnchor = location
        }

        val movedMeters = anchor?.distanceTo(location) ?: 0f
        val accuracyOk = !location.hasAccuracy() || location.accuracy <= 35f

        val candidate: Float? = when {
            speedKmh >= 3.0f && location.hasBearing() && accuracyOk -> {
                if (movedMeters >= 3.0f) {
                    lastBearingAnchor = location
                }
                normalizeDegrees(location.bearing)
            }
            speedKmh >= 3.0f && anchor != null && movedMeters >= 4.0f && accuracyOk -> {
                lastBearingAnchor = location
                normalizeDegrees(anchor.bearingTo(location))
            }
            anchor != null && movedMeters >= 7.0f && accuracyOk -> {
                lastBearingAnchor = location
                normalizeDegrees(anchor.bearingTo(location))
            }
            !hasValidBearing && location.hasBearing() -> {
                normalizeDegrees(location.bearing)
            }
            else -> null
        }

        if (candidate != null) {
            smoothedBearingDeg = if (!hasValidBearing) {
                hasValidBearing = true
                candidate
            } else {
                val delta = shortestAngleDelta(smoothedBearingDeg, candidate)
                normalizeDegrees(smoothedBearingDeg + delta * 0.45f)
            }
        }
        return smoothedBearingDeg
    }

    private fun normalizeDegrees(deg: Float): Float = ((deg % 360f) + 360f) % 360f

    private fun shortestAngleDelta(fromDeg: Float, toDeg: Float): Float {
        return ((toDeg - fromDeg + 540f) % 360f) - 180f
    }

    private fun computeSpeedMps(location: Location): Float {
        if (location.hasSpeed() && location.speed >= 0f) {
            return location.speed
        }
        val prev = lastLocation ?: return 0f
        val dtSec = (location.time - prev.time) / 1000f
        if (dtSec <= 0.2f || dtSec > 10f) return 0f
        if (location.hasAccuracy() && location.accuracy > 35f) return 0f
        val distMeters = prev.distanceTo(location)
        val speed = distMeters / dtSec
        return if (speed.isFinite() && speed in 0f..90f) speed else 0f
    }

    override fun onSensorChanged(event: SensorEvent) {
        val ax: Float
        val ay: Float
        val az: Float

        if (event.sensor.type == Sensor.TYPE_LINEAR_ACCELERATION) {
            ax = event.values[0]
            ay = event.values[1]
            az = event.values[2]
        } else {
            val alpha = 0.8f
            gravity[0] = alpha * gravity[0] + (1f - alpha) * event.values[0]
            gravity[1] = alpha * gravity[1] + (1f - alpha) * event.values[1]
            gravity[2] = alpha * gravity[2] + (1f - alpha) * event.values[2]
            ax = event.values[0] - gravity[0]
            ay = event.values[1] - gravity[1]
            az = event.values[2] - gravity[2]
        }

        // For a dashboard-mounted tablet, Z is typically fore/aft and X/Y are lateral/vertical.
        // Compute signed forward/braking component with magnitude clamping to keep G indicator stable.
        val horizontalMag = sqrt(ax * ax + az * az)
        val signedLongitudinalMps2 = if (abs(az) >= abs(ax)) -az else ax
        val rawG = (signedLongitudinalMps2 / 9.80665f).coerceIn(-1.0f, 1.0f)
        smoothedAccelG = smoothedAccelG * 0.78f + rawG * 0.22f

        val nowNs = event.timestamp
        if (lastSensorTimestampNs != 0L) {
            val dtSec = ((nowNs - lastSensorTimestampNs) / 1_000_000_000f).coerceIn(0f, 0.25f)
            val timeSinceGpsMs = System.currentTimeMillis() - lastGpsTimestampMs

            // Apply short-term sensor interpolation between GPS ticks (up to 3 seconds)
            if (lastGpsTimestampMs > 0L && timeSinceGpsMs in 150L..3000L && lastGpsSpeedMps > 0.5f) {
                val deltaMps = if (horizontalMag > 0.35f) {
                    signedLongitudinalMps2 * dtSec * 0.45f
                } else {
                    0f
                }
                fusedSpeedMps = (fusedSpeedMps + deltaMps).coerceIn(0f, 95f)
                val interpolatedKmh = fusedSpeedMps * 3.6f
                _state.update { current ->
                    current.copy(
                        speedKmh = interpolatedKmh,
                        maxSpeedKmh = max(current.maxSpeedKmh, interpolatedKmh),
                        accelerationG = if (abs(smoothedAccelG) < 0.03f) 0f else smoothedAccelG
                    )
                }
            } else {
                // Only update G indicator cleanly when stationary or awaiting GPS
                _state.update { current ->
                    current.copy(
                        accelerationG = if (abs(smoothedAccelG) < 0.03f) 0f else smoothedAccelG
                    )
                }
            }
        }
        lastSensorTimestampNs = nowNs
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }
}
