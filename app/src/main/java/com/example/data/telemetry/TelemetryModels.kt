package com.example.data.telemetry

enum class GpsStatus {
    PERMISSION_REQUIRED,
    SEARCHING,
    LOCKED
}

data class TelemetryState(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val bearing: Float = 0f,
    val accuracyMeters: Float? = null,
    val speedKmh: Float = 0f,
    val rawGpsSpeedKmh: Float = 0f,
    val maxSpeedKmh: Float = 0f,
    val accelerationG: Float = 0f,
    val gpsStatus: GpsStatus = GpsStatus.SEARCHING,
    val hasLocationPermission: Boolean = false,
    val hasAccelerometer: Boolean = false
)
