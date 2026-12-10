package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.components.AppDrawerOverlay
import com.example.ui.components.ClockWeatherRow
import com.example.ui.components.CockpitMapPanel
import com.example.ui.components.CompactBottomQuickDock
import com.example.ui.components.MediaControlCard
import com.example.ui.components.RhdVerticalQuickDock
import com.example.ui.components.SettingsOverlay
import com.example.ui.components.SpeedometerCard

@Composable
fun DriveDeckScreen(
    uiState: DashboardUiState,
    onRequestLocationPermission: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onRefreshWeather: () -> Unit,
    onResetMaxSpeed: () -> Unit,
    onMediaPrevious: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onSetMapFollow: (Boolean) -> Unit,
    onToggleMapStyle: () -> Unit,
    onToggleMapFullscreen: () -> Unit,
    onHomeClick: () -> Unit,
    onAppDrawerClick: () -> Unit,
    onCloseAppDrawer: () -> Unit,
    onSettingsClick: () -> Unit,
    onCloseSettings: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onTogglePinApp: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit
) {
    BackHandler(enabled = uiState.isMapFullscreen && !uiState.isAppDrawerOpen && !uiState.isSettingsOpen) {
        onToggleMapFullscreen()
    }

    val backgroundBrush = Brush.radialGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.background
        ),
        radius = 1200f
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .background(backgroundBrush)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideCockpit = maxWidth >= 680.dp

            if (isWideCockpit) {
                // Tablet / Car Head-Unit Landscape Layout (Right-Hand Drive Ergonomics)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Main Content Workspace (Map + Right Dashboard Column, or App Drawer Overlay)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Hero Map Panel (Left)
                            CockpitMapPanel(
                                telemetry = uiState.telemetry,
                                isDarkMapStyle = uiState.isDarkMapStyle,
                                isFollowEnabled = uiState.isMapFollowEnabled,
                                recenterToken = uiState.mapRecenterToken,
                                isFullscreen = uiState.isMapFullscreen,
                                onSetFollowEnabled = onSetMapFollow,
                                onToggleMapStyle = onToggleMapStyle,
                                onToggleFullscreen = onToggleMapFullscreen,
                                onRequestLocationPermission = onRequestLocationPermission,
                                modifier = Modifier
                                    .weight(if (uiState.isMapFullscreen) 1f else 0.56f)
                                    .fillMaxHeight()
                            )

                            // Driver-Side Dashboard Column (Clock+Weather, Speedometer, Media)
                            if (!uiState.isMapFullscreen) {
                                Column(
                                    modifier = Modifier
                                        .weight(0.44f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ClockWeatherRow(
                                        clock = uiState.clock,
                                        weather = uiState.weather,
                                        onRefreshWeather = onRefreshWeather
                                    )

                                    SpeedometerCard(
                                        telemetry = uiState.telemetry,
                                        onResetMaxSpeed = onResetMaxSpeed,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    )

                                    MediaControlCard(
                                        media = uiState.media,
                                        onPrevious = onMediaPrevious,
                                        onPlayPause = onMediaPlayPause,
                                        onNext = onMediaNext,
                                        onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        // Slide-in App Drawer Overlay over the cockpit area
                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.isAppDrawerOpen,
                            enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)) +
                                slideInHorizontally(
                                    initialOffsetX = { it / 5 },
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                ),
                            exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                                slideOutHorizontally(
                                    targetOffsetX = { it / 5 },
                                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                                )
                        ) {
                            AppDrawerOverlay(
                                apps = uiState.filteredApps,
                                pinnedPackageNames = uiState.pinnedPackageNames,
                                searchQuery = uiState.appSearchQuery,
                                isLoading = uiState.isLoadingApps,
                                onSearchQueryChange = onSearchQueryChange,
                                onLaunchApp = onLaunchApp,
                                onTogglePin = onTogglePinApp,
                                onClose = onCloseAppDrawer
                            )
                        }
                    }

                    // Far-Right RHD Quick Dock
                    RhdVerticalQuickDock(
                        pinnedApps = uiState.pinnedApps,
                        isHomeActive = !uiState.isAppDrawerOpen && !uiState.isSettingsOpen,
                        isAppDrawerOpen = uiState.isAppDrawerOpen,
                        isSettingsOpen = uiState.isSettingsOpen,
                        onHomeClick = onHomeClick,
                        onAppDrawerClick = {
                            if (uiState.isAppDrawerOpen) onCloseAppDrawer() else onAppDrawerClick()
                        },
                        onLaunchApp = onLaunchApp,
                        onSettingsClick = {
                            if (uiState.isSettingsOpen) onCloseSettings() else onSettingsClick()
                        }
                    )
                }
            } else {
                // Compact / Portrait Adaptive Layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ClockWeatherRow(
                                clock = uiState.clock,
                                weather = uiState.weather,
                                onRefreshWeather = onRefreshWeather
                            )

                            CockpitMapPanel(
                                telemetry = uiState.telemetry,
                                isDarkMapStyle = uiState.isDarkMapStyle,
                                isFollowEnabled = uiState.isMapFollowEnabled,
                                recenterToken = uiState.mapRecenterToken,
                                isFullscreen = uiState.isMapFullscreen,
                                onSetFollowEnabled = onSetMapFollow,
                                onToggleMapStyle = onToggleMapStyle,
                                onToggleFullscreen = onToggleMapFullscreen,
                                onRequestLocationPermission = onRequestLocationPermission,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (uiState.isMapFullscreen) 520.dp else 280.dp)
                            )

                            if (!uiState.isMapFullscreen) {
                                SpeedometerCard(
                                    telemetry = uiState.telemetry,
                                    onResetMaxSpeed = onResetMaxSpeed,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(240.dp)
                                )

                                MediaControlCard(
                                    media = uiState.media,
                                    onPrevious = onMediaPrevious,
                                    onPlayPause = onMediaPlayPause,
                                    onNext = onMediaNext,
                                    onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.isAppDrawerOpen,
                            enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)),
                            exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            AppDrawerOverlay(
                                apps = uiState.filteredApps,
                                pinnedPackageNames = uiState.pinnedPackageNames,
                                searchQuery = uiState.appSearchQuery,
                                isLoading = uiState.isLoadingApps,
                                onSearchQueryChange = onSearchQueryChange,
                                onLaunchApp = onLaunchApp,
                                onTogglePin = onTogglePinApp,
                                onClose = onCloseAppDrawer
                            )
                        }
                    }

                    CompactBottomQuickDock(
                        pinnedApps = uiState.pinnedApps,
                        isHomeActive = !uiState.isAppDrawerOpen && !uiState.isSettingsOpen,
                        isAppDrawerOpen = uiState.isAppDrawerOpen,
                        isSettingsOpen = uiState.isSettingsOpen,
                        onHomeClick = onHomeClick,
                        onAppDrawerClick = {
                            if (uiState.isAppDrawerOpen) onCloseAppDrawer() else onAppDrawerClick()
                        },
                        onLaunchApp = onLaunchApp,
                        onSettingsClick = {
                            if (uiState.isSettingsOpen) onCloseSettings() else onSettingsClick()
                        }
                    )
                }
            }
        }

        // Settings Modal Overlay
        AnimatedVisibility(
            visible = uiState.isSettingsOpen,
            enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)),
            exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            SettingsOverlay(
                hasLocationPermission = uiState.telemetry.hasLocationPermission,
                hasNotificationAccess = uiState.media.hasNotificationAccess,
                isDarkMapStyle = uiState.isDarkMapStyle,
                onOpenHomeSettings = onOpenHomeSettings,
                onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                onRequestLocationPermission = onRequestLocationPermission,
                onToggleDarkMapStyle = onToggleMapStyle,
                onResetMaxSpeed = onResetMaxSpeed,
                onDismiss = onCloseSettings
            )
        }
    }
}
