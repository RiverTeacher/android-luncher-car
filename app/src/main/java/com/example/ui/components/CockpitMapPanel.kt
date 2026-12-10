package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.telemetry.GpsStatus
import com.example.data.telemetry.TelemetryState
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

private const val DEFAULT_TOKYO_LAT = 35.681236
private const val DEFAULT_TOKYO_LON = 139.767125
private const val DEFAULT_ZOOM = 15.5

private val CartoDarkMatterSource = XYTileSource(
    "CartoDarkMatter",
    0,
    19,
    256,
    ".png",
    arrayOf(
        "https://a.basemaps.cartocdn.com/dark_all/",
        "https://b.basemaps.cartocdn.com/dark_all/",
        "https://c.basemaps.cartocdn.com/dark_all/",
        "https://d.basemaps.cartocdn.com/dark_all/"
    ),
    "© OpenStreetMap contributors © CARTO"
)

@SuppressLint("ClickableViewAccessibility")
@Composable
fun CockpitMapPanel(
    telemetry: TelemetryState,
    isDarkMapStyle: Boolean,
    isFollowEnabled: Boolean,
    recenterToken: Int,
    isFullscreen: Boolean,
    onSetFollowEnabled: (Boolean) -> Unit,
    onToggleMapStyle: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember(context) {
        configureOsmdroid(context)
        MapView(context).apply {
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 4.0
            maxZoomLevel = 19.0
            setTileSource(if (isDarkMapStyle) CartoDarkMatterSource else TileSourceFactory.MAPNIK)
            controller.setZoom(DEFAULT_ZOOM)
            controller.setCenter(GeoPoint(DEFAULT_TOKYO_LAT, DEFAULT_TOKYO_LON))
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_MOVE) {
                    onSetFollowEnabled(false)
                }
                false
            }
        }
    }

    val vehicleMarker = remember(mapView) {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = createVehicleMarkerDrawable(context)
            title = context.getString(R.string.map_title)
            setInfoWindow(null)
        }.also { marker ->
            mapView.overlays.add(marker)
        }
    }

    var lastAppliedDarkStyle by remember { mutableStateOf(isDarkMapStyle) }
    var lastAppliedRecenterToken by remember { mutableStateOf(-1) }
    var hasCenteredOnce by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    CockpitPanel(
        modifier = modifier,
        cornerRadius = 24.dp,
        borderColor = MaterialTheme.colorScheme.outline
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp))
        ) {
            AndroidView(
                factory = { mapView },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("cockpit_map_view"),
                update = { view ->
                    if (lastAppliedDarkStyle != isDarkMapStyle) {
                        lastAppliedDarkStyle = isDarkMapStyle
                        view.setTileSource(
                            if (isDarkMapStyle) CartoDarkMatterSource else TileSourceFactory.MAPNIK
                        )
                        view.invalidate()
                    }

                    val lat = telemetry.latitude
                    val lon = telemetry.longitude
                    if (lat != null && lon != null) {
                        val point = GeoPoint(lat, lon)
                        vehicleMarker.position = point
                        vehicleMarker.rotation = -telemetry.bearing
                        vehicleMarker.setVisible(true)

                        val recenterRequested = lastAppliedRecenterToken != recenterToken
                        if (recenterRequested) {
                            lastAppliedRecenterToken = recenterToken
                        }

                        if (!hasCenteredOnce) {
                            hasCenteredOnce = true
                            view.controller.setZoom(16.0)
                            view.controller.setCenter(point)
                        } else if (isFollowEnabled || recenterRequested) {
                            if (recenterRequested && view.zoomLevelDouble < 15.0) {
                                view.controller.setZoom(16.0)
                            }
                            view.controller.animateTo(point)
                        }
                        view.invalidate()
                    } else {
                        vehicleMarker.setVisible(false)
                    }
                }
            )

            // Subtle dark vignette at top edge for legible HUD badges
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.42f),
                            0.18f to Color.Transparent,
                            0.84f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.36f)
                        )
                    )
            )

            // Top-left GPS Telemetry Pill
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (statusColor, statusIcon, statusText) = when (telemetry.gpsStatus) {
                    GpsStatus.LOCKED -> Triple(
                        MaterialTheme.colorScheme.tertiary,
                        Icons.Rounded.GpsFixed,
                        if (telemetry.latitude != null && telemetry.longitude != null) {
                            String.format(
                                "%.4f, %.4f",
                                telemetry.latitude,
                                telemetry.longitude
                            )
                        } else {
                            stringResource(R.string.speed_gps_locked)
                        }
                    )
                    GpsStatus.SEARCHING -> Triple(
                        MaterialTheme.colorScheme.secondary,
                        Icons.Rounded.GpsNotFixed,
                        stringResource(R.string.map_locating)
                    )
                    GpsStatus.PERMISSION_REQUIRED -> Triple(
                        MaterialTheme.colorScheme.error,
                        Icons.Rounded.LocationOff,
                        stringResource(R.string.speed_gps_denied)
                    )
                }

                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Right-side floating controls (RHD driver-friendly placement)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MapControlButton(
                    onClick = onToggleFullscreen,
                    contentDescription = stringResource(
                        if (isFullscreen) R.string.map_fullscreen_exit else R.string.map_fullscreen_enter
                    ),
                    active = isFullscreen,
                    testTag = "map_fullscreen_button"
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                        contentDescription = null
                    )
                }

                MapControlButton(
                    onClick = onToggleMapStyle,
                    contentDescription = stringResource(R.string.map_toggle_style),
                    active = false,
                    testTag = "map_style_button"
                ) {
                    Icon(
                        imageVector = if (isDarkMapStyle) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = null
                    )
                }

                MapControlButton(
                    onClick = { mapView.controller.zoomIn() },
                    contentDescription = stringResource(R.string.map_zoom_in),
                    active = false,
                    testTag = "map_zoom_in_button"
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                }

                MapControlButton(
                    onClick = { mapView.controller.zoomOut() },
                    contentDescription = stringResource(R.string.map_zoom_out),
                    active = false,
                    testTag = "map_zoom_out_button"
                ) {
                    Icon(imageVector = Icons.Rounded.Remove, contentDescription = null)
                }

                MapControlButton(
                    onClick = { onSetFollowEnabled(true) },
                    contentDescription = stringResource(R.string.map_recenter),
                    active = isFollowEnabled,
                    testTag = "map_recenter_button"
                ) {
                    Icon(imageVector = Icons.Rounded.MyLocation, contentDescription = null)
                }
            }

            // Location permission request overlay banner if needed
            if (!telemetry.hasLocationPermission) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(14.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.map_permission_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.map_permission_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onRequestLocationPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("grant_location_button")
                    ) {
                        Text(
                            text = stringResource(R.string.map_permission_button),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapControlButton(
    onClick: () -> Unit,
    contentDescription: String,
    active: Boolean,
    testTag: String,
    content: @Composable () -> Unit
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .border(
                width = 1.dp,
                color = if (active) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
                },
                shape = CircleShape
            )
            .testTag(testTag),
        shape = CircleShape,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (active) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
            },
            contentColor = if (active) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(24.dp)
        ) {
            content()
        }
    }
}

private fun configureOsmdroid(context: Context) {
    val config = Configuration.getInstance()
    config.userAgentValue = context.packageName
    val osmBase = File(context.cacheDir, "osmdroid").apply { mkdirs() }
    val tileCache = File(osmBase, "tiles").apply { mkdirs() }
    config.osmdroidBasePath = osmBase
    config.osmdroidTileCache = tileCache
}

private fun createVehicleMarkerDrawable(context: Context): BitmapDrawable {
    val size = 84
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f

    // Outer cyan glow halo
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(65, 56, 189, 248)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, size * 0.44f, haloPaint)

    // Dark cockpit base ring
    val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.rgb(10, 13, 18)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, size * 0.30f, basePaint)

    // Cyan stroke ring
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.rgb(56, 189, 248)
        style = Paint.Style.STROKE
        strokeWidth = 4.5f
    }
    canvas.drawCircle(cx, cy, size * 0.30f, ringPaint)

    // Upward directional chevron arrow
    val arrowPath = Path().apply {
        moveTo(cx, cy - size * 0.19f)
        lineTo(cx + size * 0.14f, cy + size * 0.14f)
        lineTo(cx, cy + size * 0.06f)
        lineTo(cx - size * 0.14f, cy + size * 0.14f)
        close()
    }
    val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.rgb(245, 158, 11) // Cockpit amber tip
        style = Paint.Style.FILL
    }
    canvas.drawPath(arrowPath, arrowPaint)

    return BitmapDrawable(context.resources, bitmap)
}
