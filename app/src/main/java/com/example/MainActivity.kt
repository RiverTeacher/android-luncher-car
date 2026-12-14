package com.example

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.DashboardViewModel
import com.example.ui.DriveDeckScreen
import com.example.ui.theme.DriveDeckTheme

class MainActivity : ComponentActivity() {

    private val viewModel: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep screen awake during driving sessions
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            DriveDeckTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current

                val locationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    viewModel.onLocationPermissionResult()
                }

                LaunchedEffect(Unit) {
                    if (!uiState.telemetry.hasLocationPermission) {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> viewModel.onResume()
                            Lifecycle.Event.ON_PAUSE -> viewModel.onPause()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                DriveDeckScreen(
                    uiState = uiState,
                    onRequestLocationPermission = {
                        if (uiState.telemetry.hasLocationPermission) {
                            openAppDetailsSettings()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    onOpenNotificationAccessSettings = ::openNotificationListenerSettings,
                    onOpenHomeSettings = ::openDefaultHomeSettings,
                    onRefreshWeather = viewModel::refreshWeatherManually,
                    onResetMaxSpeed = viewModel::resetMaxSpeed,
                    onMediaAppTap = viewModel::onMediaAppTap,
                    onMediaPrevious = viewModel::skipMediaPrevious,
                    onMediaPlayPause = viewModel::toggleMediaPlayPause,
                    onMediaNext = viewModel::skipMediaNext,
                    onMediaSeekTo = viewModel::seekMediaTo,
                    onMediaVolumeChange = viewModel::setMediaVolume,
                    onMediaToggleMute = viewModel::toggleMediaMute,
                    onSetMapFollow = viewModel::setMapFollowEnabled,
                    onMapUserInteraction = viewModel::onMapUserInteraction,
                    onToggleMapFullscreen = viewModel::toggleMapFullscreen,
                    onHomeClick = viewModel::openHome,
                    onAppDrawerClick = viewModel::openAppDrawer,
                    onCloseAppDrawer = viewModel::closeAppDrawer,
                    onSettingsClick = viewModel::openSettings,
                    onOpenDrivingAppsPicker = viewModel::openDrivingAppsPicker,
                    onOpenMusicAppPicker = viewModel::openMusicAppPicker,
                    onToggleRegisteredDrivingApp = viewModel::toggleRegisteredDrivingApp,
                    onSelectPreferredMusicApp = viewModel::selectPreferredMusicApp,
                    onNavigateSettingsBack = viewModel::navigateSettingsBack,
                    onCloseSettings = viewModel::closeSettings,
                    onLaunchApp = viewModel::launchApp,
                    onTogglePinApp = viewModel::togglePinApp,
                    onSearchQueryChange = viewModel::updateAppSearchQuery,
                    onSettingsSearchQueryChange = viewModel::updateSettingsSearchQuery
                )
            }
        }
    }

    private fun openNotificationListenerSettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }.onFailure {
            openAppDetailsSettings()
        }
    }

    private fun openDefaultHomeSettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }.onFailure {
            runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }
    }

    private fun openAppDetailsSettings() {
        runCatching {
            startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", packageName, null)
                )
            )
        }
    }
}
