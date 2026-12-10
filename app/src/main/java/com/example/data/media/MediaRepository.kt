package com.example.data.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class MediaUiState(
    val title: String? = null,
    val artist: String? = null,
    val appName: String? = null,
    val packageName: String? = null,
    val artwork: Bitmap? = null,
    val isPlaying: Boolean = false,
    val hasActiveSession: Boolean = false,
    val hasNotificationAccess: Boolean = false
)

class MediaRepository(private val context: Context) {

    private val mediaSessionManager: MediaSessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val audioManager: AudioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val componentName = ComponentName(context, DriveMediaNotificationService::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(
        MediaUiState(hasNotificationAccess = hasNotificationListenerPermission())
    )
    val state: StateFlow<MediaUiState> = _state.asStateFlow()

    private var activeController: MediaController? = null
    private var isListening = false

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
        val granted = hasNotificationListenerPermission()
        _state.update { it.copy(hasNotificationAccess = granted) }
        if (!granted) {
            stopObserving()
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
        if (isListening) {
            runCatching {
                mediaSessionManager.removeOnActiveSessionsChangedListener(sessionsChangedListener)
            }
            isListening = false
        }
        detachController()
    }

    fun refreshActiveSessions() {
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
        if (controller == null) {
            _state.value = MediaUiState(
                hasNotificationAccess = granted,
                hasActiveSession = false,
                isPlaying = audioManager.isMusicActive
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
            hasNotificationAccess = granted
        )
    }

    private fun resolveAppName(packageName: String): String? = runCatching {
        val pm = context.packageManager
        val appInfo = pm.getApplicationInfo(packageName, 0)
        pm.getApplicationLabel(appInfo).toString()
    }.getOrNull()
}
