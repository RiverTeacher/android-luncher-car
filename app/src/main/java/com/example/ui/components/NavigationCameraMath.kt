package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.abs

/**
 * Pure navigation camera math for the third-person aerial 3D chase view:
 * - Speed-based dynamic auto-zoom with smooth damping
 * - Shortest-arc heading interpolation
 * - Lower-third viewport focal padding so the driver sees far ahead
 * - Ground-plane glowing 3D-feel vehicle triangle marker bitmap
 */
object NavigationCameraMath {

    const val CHASE_TILT_DEGREES = 60.0
    const val MIN_SPEED_ZOOM = 14.3
    const val MAX_SPEED_ZOOM = 17.5

    /**
     * Maps current driving speed (km/h) to a smooth, continuous target zoom level:
     * - 0..20 km/h   -> 17.5 (close street & 3D building detail)
     * - 20..50 km/h  -> 17.5 .. 16.4 (urban driving)
     * - 50..80 km/h  -> 16.4 .. 15.3 (arterial / bypass)
     * - 80..120 km/h -> 15.3 .. 14.3 (expressway horizon)
     */
    fun targetZoomForSpeed(speedKmh: Float): Double {
        val v = speedKmh.coerceAtLeast(0f).toDouble()
        return when {
            v <= 20.0 -> 17.5
            v <= 50.0 -> lerp(17.5, 16.4, (v - 20.0) / 30.0)
            v <= 80.0 -> lerp(16.4, 15.3, (v - 50.0) / 30.0)
            v <= 120.0 -> lerp(15.3, 14.3, (v - 80.0) / 40.0)
            else -> MIN_SPEED_ZOOM
        }
    }

    /**
     * Computes top viewport padding (in pixels) that pushes the camera focal point into
     * the lower third of the map view, giving a sweeping third-person forward view.
     */
    fun chaseTopPaddingPx(mapHeightPx: Int): Double {
        if (mapHeightPx <= 0) return 0.0
        return (mapHeightPx * 0.36).coerceIn(32.0, mapHeightPx * 0.44)
    }

    /**
     * Normalizes an angle to [0, 360).
     */
    fun normalizeBearing(deg: Double): Double = ((deg % 360.0) + 360.0) % 360.0

    /**
     * Shortest signed angular delta in [-180, 180] from [fromDeg] to [toDeg].
     */
    fun shortestAngleDelta(fromDeg: Double, toDeg: Double): Double {
        return ((toDeg - fromDeg + 540.0) % 360.0) - 180.0
    }

    private fun lerp(start: Double, end: Double, fraction: Double): Double {
        val t = fraction.coerceIn(0.0, 1.0)
        return start + (end - start) * t
    }

    /**
     * Renders a crisp, high-contrast directional vehicle triangle chevron designed to lie
     * flush on the 3D ground plane (ICON_PITCH_ALIGNMENT_MAP) under a 60° chase camera.
     */
    fun createGroundVehicleTriangleBitmap(): Bitmap {
        val size = 160
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = size / 2f
        val cy = size / 2f

        // 1. Soft emerald-cyan ambient ground halo
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                size * 0.46f,
                intArrayOf(
                    AndroidColor.argb(120, 34, 197, 94),
                    AndroidColor.argb(65, 56, 189, 248),
                    AndroidColor.argb(0, 56, 189, 248)
                ),
                floatArrayOf(0.0f, 0.45f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, size * 0.46f, haloPaint)

        // 2. Subtle precision ground ring
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(135, 34, 197, 94)
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }
        canvas.drawCircle(cx, cy, size * 0.34f, ringPaint)

        // 3. Elevated drop shadow under the chevron for 3D hover depth
        val shadowPath = buildChevronPath(cx, cy + 7f, size * 0.31f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(175, 4, 7, 13)
            style = Paint.Style.FILL
        }
        canvas.drawPath(shadowPath, shadowPaint)

        // 4. Outer dark carbon bevel stroke so white chevron pops over any road color
        val chevronPath = buildChevronPath(cx, cy, size * 0.31f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(7, 11, 18)
            style = Paint.Style.STROKE
            strokeWidth = 9f
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(chevronPath, borderPaint)

        // 5. Crisp pure-white to icy-silver metallic main triangle body
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx,
                cy - size * 0.31f,
                cx,
                cy + size * 0.28f,
                AndroidColor.rgb(255, 255, 255),
                AndroidColor.rgb(218, 232, 245),
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        canvas.drawPath(chevronPath, fillPaint)

        // 6. Emerald glowing center spine pointing forward
        val innerPath = buildChevronPath(cx, cy + 4f, size * 0.16f)
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx,
                cy - size * 0.16f,
                cx,
                cy + size * 0.16f,
                AndroidColor.rgb(52, 211, 153),
                AndroidColor.rgb(34, 197, 94),
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        canvas.drawPath(innerPath, innerPaint)

        return bitmap
    }

    private fun buildChevronPath(cx: Float, cy: Float, radius: Float): Path {
        return Path().apply {
            moveTo(cx, cy - radius * 1.12f)               // Sharp nose pointing forward (Up = 0°)
            lineTo(cx + radius * 0.88f, cy + radius * 0.85f) // Right wing tip
            lineTo(cx, cy + radius * 0.38f)               // Recessed tail notch
            lineTo(cx - radius * 0.88f, cy + radius * 0.85f) // Left wing tip
            close()
        }
    }
}

/**
 * Stateful smoother for chase-camera zoom and bearing so speed fluctuations never cause
 * jarring camera pulsing while driving.
 */
class ChaseCameraSmoother {
    var smoothedZoom: Double = NavigationCameraMath.MAX_SPEED_ZOOM
        private set
    var smoothedBearing: Double = 0.0
        private set
    private var initialized: Boolean = false

    fun update(speedKmh: Float, rawBearingDeg: Float, snapImmediately: Boolean = false): Pair<Double, Double> {
        val targetZoom = NavigationCameraMath.targetZoomForSpeed(speedKmh)
        val targetBearing = NavigationCameraMath.normalizeBearing(rawBearingDeg.toDouble())

        if (!initialized || snapImmediately) {
            initialized = true
            smoothedZoom = targetZoom
            smoothedBearing = targetBearing
            return smoothedZoom to smoothedBearing
        }

        // Low-pass filter with small deadband on zoom to eliminate speed-noise pulsing
        val zoomDiff = targetZoom - smoothedZoom
        if (abs(zoomDiff) > 0.03) {
            smoothedZoom += zoomDiff * 0.22
        }

        val bearingDelta = NavigationCameraMath.shortestAngleDelta(smoothedBearing, targetBearing)
        if (abs(bearingDelta) > 0.8) {
            smoothedBearing = NavigationCameraMath.normalizeBearing(smoothedBearing + bearingDelta * 0.45)
        }

        return smoothedZoom to smoothedBearing
    }
}
