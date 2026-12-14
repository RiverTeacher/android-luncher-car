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
import kotlinx.coroutines.Job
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

enum class SettingsPage {
    MAIN,
    DRIVING_APPS_PICKER,
    MUSIC_APP_PICKER
}

data class DashboardUiState(
    val clock: ClockState = ClockState(),
    val telemetry: TelemetryState = TelemetryState(),
    val weather: WeatherState = WeatherState(),
    val media: MediaUiState = MediaUiState(),
    val mediaElapsedMs: Long = 0L,
    val allApps: List<LauncherAppItem> = emptyList(),
    val registeredDrivingPackages: List<String> = emptyList(),
    val pinnedPackageNames: List<String> = emptyList(),
    val preferredMusicPackage: String? = null,
    val isMapFollowEnabled: Boolean = true,
    val mapAutoResumeSecondsRemaining: Int? = null,
    val mapRecenterToken: Int = 0,
    val isMapFullscreen: Boolean = false,
    val isAppDrawerOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val settingsPage: SettingsPage = SettingsPage.MAIN,
    val appSearchQuery: String = "",
    val settingsSearchQuery: String = "",
    val isLoadingApps: Boolean = true
) {
    /** Only apps registered by the user in Settings for driving use. */
    val registeredDrivingApps: List<LauncherAppItem>
        get() {
            if (allApps.isEmpty() || registeredDrivingPackages.isEmpty()) return emptyList()
            val regSet = registeredDrivingPackages.toSet()
            return allApps.filter { it.packageName in regSet }
        }

    /** Filtered driving apps shown inside the App Drawer. */
    val filteredDrivingApps: List<LauncherAppItem>
        get() {
            val base = registeredDrivingApps
            val q = appSearchQuery.trim()
            if (q.isEmpty()) return base
            return base.filter {
                it.label.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }

    /** Up to 4 pinned apps shown in the right-hand quick dock (restricted to registered driving apps). */
    val pinnedApps: List<LauncherAppItem>
        get() {
            val registered = registeredDrivingApps
            if (registered.isEmpty()) return emptyList()
            val byPkg = registered.associateBy { it.packageName }
            val explicit = pinnedPackageNames.mapNotNull { byPkg[it] }
            return if (explicit.isNotEmpty()) {
                explicit.take(LauncherPreferencesRepository.MAX_PINNED_APPS)
            } else {
                registered.take(LauncherPreferencesRepository.MAX_PINNED_APPS)
            }
        }

    /** User-designated preferred music app, if installed. */
    val preferredMusicApp: LauncherAppItem?
        get() = preferredMusicPackage?.let { pkg -> allApps.firstOrNull { it.packageName == pkg } }

    /** Search-filtered list of all installed launchable apps for Settings pickers. */
    val filteredAllAppsForSettings: List<LauncherAppItem>
        get() {
            val q = settingsSearchQuery.trim()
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
    private var mapAutoResumeJob: Job? = null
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
                        ),
                        mediaElapsedMs = state.media.currentInterpolatedPositionMs()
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
                _uiState.update {
                    it.copy(
                        media = media,
                        mediaElapsedMs = media.currentInterpolatedPositionMs()
                    )
                }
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
            prefsRepository.registeredDrivingPackages.collect { registered ->
                _uiState.update { it.copy(registeredDrivingPackages = registered) }
            }
        }

        viewModelScope.launch {
            prefsRepository.pinnedPackages.collect { pinned ->
                _uiState.update { it.copy(pinnedPackageNames = pinned) }
            }
        }

        viewModelScope.launch {
            prefsRepository.preferredMusicPackage.collect { musicPkg ->
                _uiState.update { it.copy(preferredMusicPackage = musicPkg) }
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

    /**
     * Always launches the user-designated preferred music app when configured.
     * Falls back to the currently active media player package when no music app is designated;
     * if neither is available, opens the Music App Picker in Settings.
     */
    fun onMediaAppTap() {
        val state = _uiState.value
        val targetPackage = state.preferredMusicPackage ?: state.media.packageName
        if (!targetPackage.isNullOrBlank() && appsRepository.launchApp(targetPackage)) {
            return
        }
        openMusicAppPicker()
    }

    fun toggleRegisteredDrivingApp(packageName: String) {
        viewModelScope.launch {
            prefsRepository.toggleRegisteredDrivingApp(packageName)
        }
    }

    fun togglePinApp(packageName: String) {
        viewModelScope.launch {
            prefsRepository.togglePinnedPackage(packageName)
        }
    }

    fun selectPreferredMusicApp(packageName: String?) {
        viewModelScope.launch {
            prefsRepository.setPreferredMusicPackage(packageName)
        }
    }

    fun setMapFollowEnabled(enabled: Boolean) {
        if (enabled) {
            mapAutoResumeJob?.cancel()
            mapAutoResumeJob = null
            _uiState.update { state ->
                state.copy(
                    isMapFollowEnabled = true,
                    mapAutoResumeSecondsRemaining = null,
                    mapRecenterToken = state.mapRecenterToken + 1
                )
            }
        } else {
            onMapUserInteraction()
        }
    }

    /**
     * Pauses 3D chase follow mode when the driver manually pans, zooms, or rotates the map,
     * then automatically resumes 3D follow after 10 seconds of inactivity.
     */
    fun onMapUserInteraction() {
        mapAutoResumeJob?.cancel()
        _uiState.update { state ->
            state.copy(
                isMapFollowEnabled = false,
                mapAutoResumeSecondsRemaining = MAP_AUTO_RESUME_SECONDS
            )
        }
        mapAutoResumeJob = viewModelScope.launch {
            for (remaining in MAP_AUTO_RESUME_SECONDS downTo 1) {
                _uiState.update { it.copy(mapAutoResumeSecondsRemaining = remaining) }
                delay(1000L)
            }
            _uiState.update { state ->
                state.copy(
                    isMapFollowEnabled = true,
                    mapAutoResumeSecondsRemaining = null,
                    mapRecenterToken = state.mapRecenterToken + 1
                )
            }
        }
    }

    fun toggleMapFullscreen() {
        _uiState.update { it.copy(isMapFullscreen = !it.isMapFullscreen) }
    }

    fun openAppDrawer() {
        _uiState.update {
            it.copy(
                isAppDrawerOpen = true,
                isSettingsOpen = false,
                settingsPage = SettingsPage.MAIN
            )
        }
    }

    fun closeAppDrawer() {
        _uiState.update { it.copy(isAppDrawerOpen = false, appSearchQuery = "") }
    }

    fun openHome() {
        _uiState.update {
            it.copy(
                isAppDrawerOpen = false,
                isSettingsOpen = false,
                settingsPage = SettingsPage.MAIN,
                isMapFullscreen = false,
                appSearchQuery = "",
                settingsSearchQuery = ""
            )
        }
    }

    fun openSettings() {
        mediaRepository.refreshActiveSessions()
        _uiState.update {
            it.copy(
                isSettingsOpen = true,
                settingsPage = SettingsPage.MAIN,
                isAppDrawerOpen = false,
                settingsSearchQuery = ""
            )
        }
    }

    fun openDrivingAppsPicker() {
        _uiState.update {
            it.copy(
                isSettingsOpen = true,
                settingsPage = SettingsPage.DRIVING_APPS_PICKER,
                isAppDrawerOpen = false,
                settingsSearchQuery = ""
            )
        }
    }

    fun openMusicAppPicker() {
        _uiState.update {
            it.copy(
                isSettingsOpen = true,
                settingsPage = SettingsPage.MUSIC_APP_PICKER,
                isAppDrawerOpen = false,
                settingsSearchQuery = ""
            )
        }
    }

    fun navigateSettingsBack() {
        _uiState.update { state ->
            if (state.settingsPage != SettingsPage.MAIN) {
                state.copy(settingsPage = SettingsPage.MAIN, settingsSearchQuery = "")
            } else {
                state.copy(isSettingsOpen = false, settingsSearchQuery = "")
            }
        }
    }

    fun closeSettings() {
        _uiState.update {
            it.copy(
                isSettingsOpen = false,
                settingsPage = SettingsPage.MAIN,
                settingsSearchQuery = ""
            )
        }
    }

    fun updateAppSearchQuery(query: String) {
        _uiState.update { it.copy(appSearchQuery = query) }
    }

    fun updateSettingsSearchQuery(query: String) {
        _uiState.update { it.copy(settingsSearchQuery = query) }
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

    fun seekMediaTo(positionMs: Long) {
        mediaRepository.seekTo(positionMs)
        _uiState.update { it.copy(mediaElapsedMs = positionMs) }
    }

    fun setMediaVolume(fraction: Float) {
        mediaRepository.setVolumeFraction(fraction)
    }

    fun toggleMediaMute() {
        mediaRepository.toggleMute()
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
        private const val MAP_AUTO_RESUME_SECONDS = 10
    }
}
