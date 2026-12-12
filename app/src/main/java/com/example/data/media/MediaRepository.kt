package com.example.data.media

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

data class MediaUiState(
    val title: String? = null,
    val artist: String? = null,
    val appName: String? = null,
    val packageName: String? = null,
    val artwork: Bitmap? = null,
    val isPlaying: Boolean = false,
    val hasActiveSession: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val lastPositionUpdateElapsedMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val canSeek: Boolean = false,
    val volumeFraction: Float = 0.5f,
    val isMuted: Boolean = false
) {
    fun currentInterpolatedPositionMs(nowElapsedRealtimeMs: Long = SystemClock.elapsedRealtime()): Long {
        if (durationMs <= 0L) return 0L
        if (!isPlaying || lastPositionUpdateElapsedMs <= 0L) {
            return positionMs.coerceIn(0L, durationMs)
        }
        val deltaMs = (nowElapsedRealtimeMs - lastPositionUpdateElapsedMs).coerceAtLeast(0L)
        val extrapolated = positionMs + (deltaMs * playbackSpeed).toLong()
        return extrapolated.coerceIn(0L, durationMs)
    }
}

class MediaRepository(private val context: Context) {

    private val mediaSessionManager: MediaSessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val audioManager: AudioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val componentName = ComponentName(context, DriveMediaNotificationService::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(
        MediaUiState(
            hasNotificationAccess = hasNotificationListenerPermission(),
            volumeFraction = readCurrentVolumeFraction(),
            isMuted = readCurrentVolumeFraction() <= 0.001f
        )
    )
    val state: StateFlow<MediaUiState> = _state.asStateFlow()

    private var activeController: MediaController? = null
    private var isListening = false
    private var volumeReceiverRegistered = false
    private var lastNonZeroVolumeFraction: Float = 0.5f

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            syncVolumeState()
        }
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            syncFromController(activeController)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            syncFromController(activeController)
        }

        override fun onSessionDestroyed() {
            refreshActiveSessions()
        }
    }

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            updateControllers(controllers.orEmpty())
        }

    fun hasNotificationListenerPermission(): Boolean {
        val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
        return enabledPackages.contains(context.packageName)
    }

    fun startObserving() {
        registerVolumeReceiver()
        syncVolumeState()

        val granted = hasNotificationListenerPermission()
        _state.update { it.copy(hasNotificationAccess = granted) }
        if (!granted) {
            stopSessionObserving()
            return
        }
        if (!isListening) {
            runCatching {
                mediaSessionManager.addOnActiveSessionsChangedListener(
                    sessionsChangedListener,
                    componentName,
                    mainHandler
                )
                isListening = true
            }
        }
        refreshActiveSessions()
    }

    fun stopObserving() {
        unregisterVolumeReceiver()
        stopSessionObserving()
    }

    private fun stopSessionObserving() {
        if (isListening) {
            runCatching {
                mediaSessionManager.removeOnActiveSessionsChangedListener(sessionsChangedListener)
            }
            isListening = false
        }
        detachController()
    }

    fun refreshActiveSessions() {
        syncVolumeState()
        val granted = hasNotificationListenerPermission()
        _state.update { it.copy(hasNotificationAccess = granted) }
        if (!granted) {
            detachController()
            return
        }
        runCatching {
            val controllers = mediaSessionManager.getActiveSessions(componentName)
            updateControllers(controllers)
        }
    }

    fun togglePlayPause() {
        val controller = activeController
        if (controller != null) {
            val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            if (playing) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            _state.update { it.copy(isPlaying = !it.isPlaying) }
        }
    }

    fun skipToNext() {
        val controller = activeController
        if (controller != null) {
            controller.transportControls.skipToNext()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        }
    }

    fun skipToPrevious() {
        val controller = activeController
        if (controller != null) {
            controller.transportControls.skipToPrevious()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        activeController?.transportControls?.seekTo(clamped)
        _state.update {
            it.copy(
                positionMs = clamped,
                lastPositionUpdateElapsedMs = SystemClock.elapsedRealtime()
            )
        }
    }

    fun setVolumeFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val targetIndex = (clamped * maxVol).roundToInt().coerceIn(0, maxVol)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
        }
        if (clamped > 0.02f) {
            lastNonZeroVolumeFraction = clamped
        }
        _state.update {
            it.copy(
                volumeFraction = targetIndex.toFloat() / maxVol.toFloat(),
                isMuted = targetIndex == 0
            )
        }
    }

    fun toggleMute() {
        val current = _state.value.volumeFraction
        if (current <= 0.01f) {
            setVolumeFraction(lastNonZeroVolumeFraction.coerceAtLeast(0.35f))
        } else {
            lastNonZeroVolumeFraction = current
            setVolumeFraction(0f)
        }
    }

    private fun readCurrentVolumeFraction(): Float {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVol)
        return curVol.toFloat() / maxVol.toFloat()
    }

    private fun syncVolumeState() {
        val frac = readCurrentVolumeFraction()
        if (frac > 0.02f) {
            lastNonZeroVolumeFraction = frac
        }
        _state.update {
            it.copy(
                volumeFraction = frac,
                isMuted = frac <= 0.001f
            )
        }
    }

    private fun registerVolumeReceiver() {
        if (volumeReceiverRegistered) return
        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(volumeReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(volumeReceiver, filter)
            }
            volumeReceiverRegistered = true
        }
    }

    private fun unregisterVolumeReceiver() {
        if (!volumeReceiverRegistered) return
        runCatching { context.unregisterReceiver(volumeReceiver) }
        volumeReceiverRegistered = false
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val eventTime = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0))
    }

    private fun updateControllers(controllers: List<MediaController>) {
        val preferred = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull {
            val st = it.playbackState?.state
            st == PlaybackState.STATE_PAUSED || st == PlaybackState.STATE_BUFFERING
        } ?: controllers.firstOrNull()

        if (preferred?.sessionToken != activeController?.sessionToken) {
            detachController()
            activeController = preferred
            preferred?.registerCallback(controllerCallback, mainHandler)
        }
        syncFromController(activeController)
    }

    private fun detachController() {
        activeController?.let { controller ->
            runCatching { controller.unregisterCallback(controllerCallback) }
        }
        activeController = null
    }

    private fun syncFromController(controller: MediaController?) {
        val granted = hasNotificationListenerPermission()
        val volFrac = readCurrentVolumeFraction()
        if (controller == null) {
            _state.value = MediaUiState(
                hasNotificationAccess = granted,
                hasActiveSession = false,
                isPlaying = audioManager.isMusicActive,
                volumeFraction = volFrac,
                isMuted = volFrac <= 0.001f
            )
            return
        }

        val metadata = controller.metadata
        val playbackState = controller.playbackState
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
        val artwork = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val positionMs = playbackState?.position?.coerceAtLeast(0L) ?: 0L
        val lastUpdateMs = playbackState?.lastPositionUpdateTime?.takeIf { it > 0L }
            ?: SystemClock.elapsedRealtime()
        val speed = playbackState?.playbackSpeed?.takeIf { it > 0f } ?: 1f
        val canSeek = playbackState != null &&
            (playbackState.actions and PlaybackState.ACTION_SEEK_TO) != 0L &&
            durationMs > 0L

        val pkg = controller.packageName
        val appName = resolveAppName(pkg)
        val isPlaying = playbackState?.state == PlaybackState.STATE_PLAYING

        _state.value = MediaUiState(
            title = title?.takeIf { it.isNotBlank() },
            artist = artist?.takeIf { it.isNotBlank() },
            appName = appName,
            packageName = pkg,
            artwork = artwork,
            isPlaying = isPlaying,
            hasActiveSession = true,
            hasNotificationAccess = granted,
            positionMs = positionMs,
            durationMs = durationMs,
            lastPositionUpdateElapsedMs = lastUpdateMs,
            playbackSpeed = speed,
            canSeek = canSeek,
            volumeFraction = volFrac,
            isMuted = volFrac <= 0.001f
        )
    }

    private fun resolveAppName(packageName: String): String? = runCatching {
        val pm = context.packageManager
        val appInfo = pm.getApplicationInfo(packageName, 0)
        pm.getApplicationLabel(appInfo).toString()
    }.getOrNull()
}
