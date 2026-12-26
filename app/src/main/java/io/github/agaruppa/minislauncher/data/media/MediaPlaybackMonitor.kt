package io.github.agaruppa.minislauncher.data.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.agaruppa.minislauncher.service.MediaNotificationListener
import io.github.agaruppa.minislauncher.util.AppLauncher
import io.github.agaruppa.minislauncher.util.pendingIntentStartOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Immutable
data class MediaPlaybackState(
    val packageName: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val artwork: ImageBitmap? = null,
)

data class SessionCandidate(
    val state: Int,
    val hasTitle: Boolean,
)

fun isActiveMediaState(state: Int): Boolean =
    state == PlaybackState.STATE_PLAYING ||
        state == PlaybackState.STATE_BUFFERING ||
        state == PlaybackState.STATE_PAUSED

fun selectActiveSessionIndex(candidates: List<SessionCandidate>): Int {
    val playingIdx = candidates.indexOfFirst {
        it.hasTitle && (it.state == PlaybackState.STATE_PLAYING || it.state == PlaybackState.STATE_BUFFERING)
    }
    if (playingIdx >= 0) return playingIdx

    return candidates.indexOfFirst {
        it.hasTitle && it.state == PlaybackState.STATE_PAUSED
    }
}

fun downscaleArtwork(bitmap: Bitmap, maxSizePx: Int = 160): Bitmap {
    val maxDim = maxOf(bitmap.width, bitmap.height)
    if (maxDim <= maxSizePx || maxDim <= 0) return bitmap
    val scale = maxSizePx.toFloat() / maxDim.toFloat()
    val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
    val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
}

internal data class ArtworkCacheKey(
    val packageName: String,
    val title: String,
    val artist: String,
)

internal fun shouldReuseCachedArtwork(
    forceRefresh: Boolean,
    previousKey: ArtworkCacheKey?,
    currentKey: ArtworkCacheKey,
    hasCachedArtwork: Boolean,
): Boolean = !forceRefresh && hasCachedArtwork && previousKey == currentKey

@Singleton
class MediaPlaybackMonitor @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val sessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _playbackState = MutableStateFlow<MediaPlaybackState?>(null)
    val playbackState: StateFlow<MediaPlaybackState?> = _playbackState.asStateFlow()

    private val artworkScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var artworkJob: Job? = null
    private val trackedControllers = mutableListOf<Pair<MediaController, MediaController.Callback>>()
    private var activeController: MediaController? = null
    private var isListening = false
    private var cachedArtworkKey: ArtworkCacheKey? = null
    private var cachedArtwork: ImageBitmap? = null

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindControllers(controllers.orEmpty())
    }

    fun start() {
        if (!MediaNotificationListener.isEnabled(context)) {
            stop()
            return
        }
        val manager = sessionManager ?: return
        val listenerComponent = MediaNotificationListener.componentName(context)
        try {
            if (!isListening) {
                manager.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent, mainHandler)
                isListening = true
            }
            val current = manager.getActiveSessions(listenerComponent)
            bindControllers(current)
        } catch (_: SecurityException) {
            stop()
        }
    }

    fun stop() {
        artworkJob?.cancel()
        artworkJob = null
        clearControllerCallbacks()
        if (isListening) {
            runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
            isListening = false
        }
        activeController = null
        cachedArtworkKey = null
        cachedArtwork = null
        _playbackState.value = null
    }

    fun togglePlayPause() {
        val controller = activeController ?: return
        val state = controller.playbackState?.state ?: PlaybackState.STATE_NONE
        if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    fun skipToNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipToPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    /**
     * Opens the app behind the media widget on the screen its session launch intent targets.
     * Sends with [pendingIntentStartOptions] (API 34+ blocks it otherwise) and falls back to
     * launching the package's main activity.
     */
    fun openMediaApp(launchContext: Context) {
        val controller = activeController
        val pendingIntent = controller?.sessionActivity
        if (pendingIntent != null) {
            try {
                pendingIntent.send(
                    launchContext,
                    0,
                    null,
                    null,
                    null,
                    null,
                    pendingIntentStartOptions(),
                )
                return
            } catch (_: Exception) { }
        }
        val pkg = controller?.packageName ?: _playbackState.value?.packageName ?: return
        AppLauncher.launch(launchContext, pkg)
    }

    private fun bindControllers(controllers: List<MediaController>) {
        clearControllerCallbacks()
        for (controller in controllers) {
            val cb = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    refreshFromControllers(currentTrackedControllers(), forceArtworkRefresh = false)
                }

                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    refreshFromControllers(currentTrackedControllers(), forceArtworkRefresh = true)
                }

                override fun onSessionDestroyed() {
                    removeTrackedController(controller)
                    refreshFromControllers(currentTrackedControllers(), forceArtworkRefresh = false)
                }
            }
            controller.registerCallback(cb, mainHandler)
            trackedControllers.add(controller to cb)
        }
        refreshFromControllers(currentTrackedControllers(), forceArtworkRefresh = false)
    }

    private fun currentTrackedControllers(): List<MediaController> =
        trackedControllers.map { it.first }

    private fun removeTrackedController(controller: MediaController) {
        val iter = trackedControllers.iterator()
        while (iter.hasNext()) {
            val (tracked, cb) = iter.next()
            if (tracked.sessionToken == controller.sessionToken) {
                runCatching { tracked.unregisterCallback(cb) }
                iter.remove()
            }
        }
    }

    private fun refreshFromControllers(
        controllers: List<MediaController>,
        forceArtworkRefresh: Boolean = false,
    ) {
        val candidates = controllers.map { controller ->
            val state = controller.playbackState?.state ?: PlaybackState.STATE_NONE
            val title = extractTitle(controller.metadata)
            SessionCandidate(state = state, hasTitle = title.isNotBlank())
        }
        val idx = selectActiveSessionIndex(candidates)
        if (idx !in controllers.indices) {
            activeController = null
            cachedArtworkKey = null
            cachedArtwork = null
            _playbackState.value = null
            return
        }

        val chosen = controllers[idx]
        activeController = chosen
        val metadata = chosen.metadata
        val state = chosen.playbackState?.state ?: PlaybackState.STATE_NONE
        val title = extractTitle(metadata)
        val artist = extractArtist(metadata)

        val artKey = ArtworkCacheKey(chosen.packageName, title, artist)
        val reuseCached = shouldReuseCachedArtwork(
            forceRefresh = forceArtworkRefresh,
            previousKey = cachedArtworkKey,
            currentKey = artKey,
            hasCachedArtwork = cachedArtwork != null,
        )
        val initialArtwork = if (reuseCached) cachedArtwork else null

        _playbackState.value = MediaPlaybackState(
            packageName = chosen.packageName,
            title = title,
            artist = artist,
            isPlaying = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING,
            artwork = initialArtwork,
        )

        if (!reuseCached) {
            artworkJob?.cancel()
            val rawArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            if (rawArt == null) {
                cachedArtworkKey = artKey
                cachedArtwork = null
            } else {
                artworkJob = artworkScope.launch {
                    val scaled = runCatching {
                        downscaleArtwork(rawArt, maxSizePx = 160).asImageBitmap()
                    }.getOrNull()
                    mainHandler.post {
                        val current = _playbackState.value ?: return@post
                        if (ArtworkCacheKey(current.packageName, current.title, current.artist) == artKey) {
                            cachedArtworkKey = artKey
                            cachedArtwork = scaled
                            _playbackState.value = current.copy(artwork = scaled)
                        }
                    }
                }
            }
        }
    }

    private fun extractTitle(metadata: MediaMetadata?): String =
        (metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: metadata?.description?.title?.toString())
            .orEmpty()
            .trim()

    private fun extractArtist(metadata: MediaMetadata?): String =
        (metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: metadata?.description?.subtitle?.toString())
            .orEmpty()
            .trim()

    private fun clearControllerCallbacks() {
        for ((controller, cb) in trackedControllers) {
            runCatching { controller.unregisterCallback(cb) }
        }
        trackedControllers.clear()
    }
}
