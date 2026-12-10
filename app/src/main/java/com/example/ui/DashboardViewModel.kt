package com.example.ui

import android.app.Application
import android.content.BroadcastReceiver
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.apps.InstalledAppsRepository
import com.example.data.apps.LauncherAppItem
import com.example.data.media.DriveMediaNotificationService
import com.example.data.media.MediaRepository
import com.example.data.media.MediaUiState
import com.example.data.prefs.LauncherPreferencesRepository
import com.example.data.telemetry.TelemetryRepository
import com.example.data.telemetry.TelemetryState
import com.example.data.weather.WeatherRepository
import com.example.data.weather.WeatherState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ClockState(
    val timeText: String = "--:--",
    val secondsText: String = "00",
    val dateText: String = ""
)

data class DashboardUiState(
    val clock: ClockState = ClockState(),
    val telemetry: TelemetryState = TelemetryState(),
    val weather: WeatherState = WeatherState(),
    val media: MediaUiState = MediaUiState(),
    val allApps: List<LauncherAppItem> = emptyList(),
    val pinnedPackageNames: List<String> = emptyList(),
    val isDarkMapStyle: Boolean = true,
    val isMapFollowEnabled: Boolean = true,
    val mapRecenterToken: Int = 0,
    val isMapFullscreen: Boolean = false,
    val isAppDrawerOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val appSearchQuery: String = "",
    val isLoadingApps: Boolean = true
) {
    val pinnedApps: List<LauncherAppItem>
        get() {
            if (allApps.isEmpty()) return emptyList()
            val byPkg = allApps.associateBy { it.packageName }
            val explicit = pinnedPackageNames.mapNotNull { byPkg[it] }
            return if (explicit.isNotEmpty()) {
                explicit
            } else {
                // Default quick-access selection from available user apps if none pinned yet
                allApps.take(LauncherPreferencesRepository.MAX_PINNED_APPS)
            }
        }

    val filteredApps: List<LauncherAppItem>
        get() {
            val q = appSearchQuery.trim()
            if (q.isEmpty()) return allApps
            return allApps.filter {
                it.label.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }
}

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val telemetryRepository = TelemetryRepository(application)
    private val weatherRepository = WeatherRepository()
    private val mediaRepository = MediaRepository(application)
    private val appsRepository = InstalledAppsRepository(application)
    private val prefsRepository = LauncherPreferencesRepository(application)

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private var packageReceiver: BroadcastReceiver? = null
    private var lastWeatherLat: Double? = null
    private var lastWeatherLon: Double? = null
    private var lastWeatherFetchMs: Long = 0L

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.JAPAN)
    private val secFormat = SimpleDateFormat("ss", Locale.JAPAN)
    private val dateFormat = SimpleDateFormat("M月d日 (E)", Locale.JAPAN)

    init {
        startClockTicker()
        observeRepositories()
        startPeriodicWeatherRefresh()
        refreshInstalledApps()
        packageReceiver = appsRepository.registerPackageChangeReceiver {
            refreshInstalledApps()
        }
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (isActive) {
                val now = Date()
                _uiState.update { state ->
                    state.copy(
                        clock = ClockState(
                            timeText = timeFormat.format(now),
                            secondsText = secFormat.format(now),
                            dateText = dateFormat.format(now)
                        )
                    )
                }
                delay(1000L)
            }
        }
    }

    private fun observeRepositories() {
        viewModelScope.launch {
            telemetryRepository.state.collect { telemetry ->
                _uiState.update { it.copy(telemetry = telemetry) }
                val lat = telemetry.latitude
                val lon = telemetry.longitude
                if (lat != null && lon != null) {
                    maybeFetchWeatherForLocation(lat, lon)
                }
            }
        }

        viewModelScope.launch {
            mediaRepository.state.collect { media ->
                _uiState.update { it.copy(media = media) }
            }
        }

        viewModelScope.launch {
            DriveMediaNotificationService.isConnected.collectLatest { connected ->
                if (connected) {
                    mediaRepository.startObserving()
                }
            }
        }

        viewModelScope.launch {
            prefsRepository.pinnedPackages.collect { pinned ->
                _uiState.update { it.copy(pinnedPackageNames = pinned) }
            }
        }

        viewModelScope.launch {
            prefsRepository.isDarkMapStyle.collect { isDark ->
                _uiState.update { it.copy(isDarkMapStyle = isDark) }
            }
        }
    }

    private fun startPeriodicWeatherRefresh() {
        viewModelScope.launch {
            while (isActive) {
                delay(WEATHER_REFRESH_INTERVAL_MS)
                val telemetry = _uiState.value.telemetry
                val lat = telemetry.latitude
                val lon = telemetry.longitude
                if (lat != null && lon != null) {
                    fetchWeather(lat, lon)
                }
            }
        }
    }

    private fun maybeFetchWeatherForLocation(lat: Double, lon: Double) {
        val now = System.currentTimeMillis()
        val prevLat = lastWeatherLat
        val prevLon = lastWeatherLon
        val shouldFetch = when {
            prevLat == null || prevLon == null -> true
            now - lastWeatherFetchMs >= WEATHER_REFRESH_INTERVAL_MS -> true
            else -> {
                val results = FloatArray(1)
                Location.distanceBetween(prevLat, prevLon, lat, lon, results)
                results[0] >= WEATHER_DISTANCE_THRESHOLD_METERS
            }
        }
        if (shouldFetch && !_uiState.value.weather.isLoading) {
            fetchWeather(lat, lon)
        }
    }

    fun refreshWeatherManually() {
        val lat = _uiState.value.telemetry.latitude
        val lon = _uiState.value.telemetry.longitude
        if (lat != null && lon != null) {
            fetchWeather(lat, lon)
        }
    }

    private fun fetchWeather(lat: Double, lon: Double) {
        viewModelScope.launch {
            _uiState.update { it.copy(weather = it.weather.copy(isLoading = true, hasError = false)) }
            weatherRepository.fetchCurrentWeather(lat, lon)
                .onSuccess { weather ->
                    lastWeatherLat = lat
                    lastWeatherLon = lon
                    lastWeatherFetchMs = System.currentTimeMillis()
                    _uiState.update { it.copy(weather = weather) }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(weather = it.weather.copy(isLoading = false, hasError = true))
                    }
                }
        }
    }

    fun onResume() {
        telemetryRepository.startTracking()
        mediaRepository.startObserving()
        refreshInstalledApps()
    }

    fun onPause() {
        telemetryRepository.stopTracking()
        mediaRepository.stopObserving()
    }

    fun onLocationPermissionResult() {
        telemetryRepository.startTracking()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val apps = appsRepository.loadLaunchableApps()
            _uiState.update { it.copy(allApps = apps, isLoadingApps = false) }
        }
    }

    fun launchApp(packageName: String) {
        if (appsRepository.launchApp(packageName)) {
            _uiState.update { it.copy(isAppDrawerOpen = false, appSearchQuery = "") }
        }
    }

    fun togglePinApp(packageName: String) {
        viewModelScope.launch {
            prefsRepository.togglePinnedPackage(packageName)
        }
    }

    fun toggleDarkMapStyle() {
        viewModelScope.launch {
            prefsRepository.setDarkMapStyle(!_uiState.value.isDarkMapStyle)
        }
    }

    fun setMapFollowEnabled(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                isMapFollowEnabled = enabled,
                mapRecenterToken = if (enabled) state.mapRecenterToken + 1 else state.mapRecenterToken
            )
        }
    }

    fun toggleMapFullscreen() {
        _uiState.update { it.copy(isMapFullscreen = !it.isMapFullscreen) }
    }

    fun openAppDrawer() {
        _uiState.update { it.copy(isAppDrawerOpen = true, isSettingsOpen = false) }
    }

    fun closeAppDrawer() {
        _uiState.update { it.copy(isAppDrawerOpen = false, appSearchQuery = "") }
    }

    fun openHome() {
        _uiState.update {
            it.copy(
                isAppDrawerOpen = false,
                isSettingsOpen = false,
                isMapFullscreen = false,
                appSearchQuery = ""
            )
        }
    }

    fun openSettings() {
        mediaRepository.refreshActiveSessions()
        _uiState.update { it.copy(isSettingsOpen = true, isAppDrawerOpen = false) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(isSettingsOpen = false) }
    }

    fun updateAppSearchQuery(query: String) {
        _uiState.update { it.copy(appSearchQuery = query) }
    }

    fun resetMaxSpeed() {
        telemetryRepository.resetMaxSpeed()
    }

    fun toggleMediaPlayPause() {
        mediaRepository.togglePlayPause()
    }

    fun skipMediaNext() {
        mediaRepository.skipToNext()
    }

    fun skipMediaPrevious() {
        mediaRepository.skipToPrevious()
    }

    override fun onCleared() {
        super.onCleared()
        telemetryRepository.stopTracking()
        mediaRepository.stopObserving()
        packageReceiver?.let { appsRepository.unregisterPackageChangeReceiver(it) }
    }

    companion object {
        private const val WEATHER_REFRESH_INTERVAL_MS = 15L * 60L * 1000L // 15 minutes
        private const val WEATHER_DISTANCE_THRESHOLD_METERS = 5_000f // 5 km
    }
}
