package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.data.model.AudioItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class RepeatMode {
    OFF, ONE, ALL
}

data class AudioPlayerState(
    val queue: List<AudioItem> = emptyList(),
    val currentIndex: Int = -1,
    val currentAudio: AudioItem? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val shuffleEnabled: Boolean = false,
    val playingFromDownload: Boolean = false,
    val playingFromTempCache: Boolean = false,
    val offlineGraceRemainingMs: Long? = null,
    val offlineLimitExpired: Boolean = false,
    val errorMessage: String? = null,
)

class MediaPlaybackManager(
    private val context: Context,
    private val downloadAndCacheManager: DownloadAndCacheManager,
    private val connectivityObserver: NetworkConnectivityObserver,
    private val onProgressPersist: suspend (AudioItem, Long, Long) -> Unit,
    private val onPlayStarted: suspend (AudioItem) -> Unit,
) {
    companion object {
        const val OFFLINE_CACHE_LIMIT_MS = 30L * 60L * 1000L // 30 minutes
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null
    private var lastProgressSaveAt = 0L
    private var offlineStartElapsedMs: Long? = null

    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    init {
        // React immediately when connectivity transitions between online and offline
        scope.launch {
            connectivityObserver.isOnline.collect { online ->
                val cur = _state.value
                if (online) {
                    offlineStartElapsedMs = null
                    _state.update {
                        it.copy(
                            offlineGraceRemainingMs = null,
                            offlineLimitExpired = false,
                        )
                    }
                } else if (cur.isPlaying && cur.playingFromTempCache && !cur.playingFromDownload) {
                    if (offlineStartElapsedMs == null) {
                        offlineStartElapsedMs = System.currentTimeMillis()
                        _state.update { it.copy(offlineGraceRemainingMs = OFFLINE_CACHE_LIMIT_MS) }
                    }
                }
            }
        }
    }

    fun playAudio(
        audio: AudioItem,
        queue: List<AudioItem> = listOf(audio),
        resumePositionMs: Long = 0L,
        initialSpeed: Float = _state.value.playbackSpeed,
    ) {
        val normalizedQueue = if (queue.any { it.id == audio.id }) queue else listOf(audio) + queue
        val idx = normalizedQueue.indexOfFirst { it.id == audio.id }.coerceAtLeast(0)

        scope.launch {
            val downloadedPath = downloadAndCacheManager.getCompletedDownloadPath(audio.id)
            val cachedPath = downloadAndCacheManager.getCachedStreamPath(audio.id)
            val isOnline = connectivityObserver.isOnline.value

            if (downloadedPath == null && cachedPath == null && !isOnline && !audio.audioUrl.startsWith("content://")) {
                _state.update {
                    it.copy(
                        queue = normalizedQueue,
                        currentIndex = idx,
                        currentAudio = audio,
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = "You are offline and this audio is not downloaded or cached.",
                    )
                }
                return@launch
            }

            _state.update {
                it.copy(
                    queue = normalizedQueue,
                    currentIndex = idx,
                    currentAudio = audio,
                    isBuffering = true,
                    isPlaying = false,
                    playbackSpeed = initialSpeed,
                    playingFromDownload = downloadedPath != null,
                    playingFromTempCache = downloadedPath == null && (cachedPath != null || !isOnline),
                    offlineLimitExpired = false,
                    errorMessage = null,
                )
            }

            if (isOnline && downloadedPath == null) {
                downloadAndCacheManager.cacheStreamInBackground(audio)
            }

            startPlayerInternal(
                audio = audio,
                sourcePath = downloadedPath ?: if (!isOnline) cachedPath else null,
                resumePositionMs = resumePositionMs,
                speed = initialSpeed,
                fromDownload = downloadedPath != null,
                fromTempCache = downloadedPath == null && (cachedPath != null || isOnline),
            )
        }
    }

    private fun startPlayerInternal(
        audio: AudioItem,
        sourcePath: String?,
        resumePositionMs: Long,
        speed: Float,
        fromDownload: Boolean,
        fromTempCache: Boolean,
    ) {
        releasePlayer()
        val mp = MediaPlayer()
        mediaPlayer = mp
        mp.setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .build()
        )
        mp.setOnPreparedListener { player ->
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    player.playbackParams = player.playbackParams.setSpeed(speed)
                }
            } catch (_: Exception) {
            }
            if (resumePositionMs > 0L && resumePositionMs < player.duration) {
                player.seekTo(resumePositionMs.toInt())
            }
            player.start()
            val online = connectivityObserver.isOnline.value
            if (!online && !fromDownload) {
                offlineStartElapsedMs = System.currentTimeMillis()
            } else {
                offlineStartElapsedMs = null
            }
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = true,
                    durationMs = player.duration.toLong().coerceAtLeast(audio.durationSeconds * 1000L),
                    positionMs = player.currentPosition.toLong(),
                    playingFromDownload = fromDownload,
                    playingFromTempCache = !fromDownload && fromTempCache,
                    offlineGraceRemainingMs = if (!online && !fromDownload) OFFLINE_CACHE_LIMIT_MS else null,
                    offlineLimitExpired = false,
                )
            }
            startTicker()
            scope.launch(Dispatchers.IO) { onPlayStarted(audio) }
        }
        mp.setOnCompletionListener {
            onTrackCompleted()
        }
        mp.setOnErrorListener { _, what, extra ->
            Log.e("MediaPlayback", "MediaPlayer error what=$what extra=$extra")
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "Unable to stream or decode audio (code $what).",
                )
            }
            true
        }

        try {
            when {
                sourcePath != null -> mp.setDataSource(sourcePath)
                audio.audioUrl.startsWith("content://") -> mp.setDataSource(context, Uri.parse(audio.audioUrl))
                else -> mp.setDataSource(audio.audioUrl)
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            Log.e("MediaPlayback", "setDataSource failed: ${e.message}", e)
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = e.localizedMessage ?: "Failed to open audio source",
                )
            }
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: run {
            _state.value.currentAudio?.let { playAudio(it, _state.value.queue) }
            return
        }
        if (_state.value.offlineLimitExpired && !connectivityObserver.isOnline.value && !_state.value.playingFromDownload) {
            return
        }
        try {
            if (player.isPlaying) {
                player.pause()
                _state.update { it.copy(isPlaying = false) }
            } else {
                player.start()
                _state.update { it.copy(isPlaying = true) }
                startTicker()
            }
        } catch (_: Exception) {
        }
    }

    fun pauseIfPlaying() {
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
                _state.update { it.copy(isPlaying = false) }
            }
        } catch (_: Exception) {
        }
    }

    fun seekTo(positionMs: Long) {
        val player = mediaPlayer ?: return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        try {
            player.seekTo(clamped.toInt())
            _state.update { it.copy(positionMs = clamped) }
        } catch (_: Exception) {
        }
    }

    fun seekBy(deltaMs: Long) {
        seekTo(_state.value.positionMs + deltaMs)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 2.0f)
        _state.update { it.copy(playbackSpeed = clamped) }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                mediaPlayer?.let { mp ->
                    val wasPlaying = mp.isPlaying
                    mp.playbackParams = mp.playbackParams.setSpeed(clamped)
                    if (!wasPlaying) mp.pause()
                }
            }
        } catch (_: Exception) {
        }
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    fun playNext() {
        val st = _state.value
        if (st.queue.isEmpty()) return
        val nextIndex = if (st.shuffleEnabled && st.queue.size > 1) {
            (st.queue.indices - st.currentIndex).random()
        } else {
            (st.currentIndex + 1) % st.queue.size
        }
        playAudio(st.queue[nextIndex], st.queue)
    }

    fun playPrevious() {
        val st = _state.value
        if (st.queue.isEmpty()) return
        if (st.positionMs > 5000L) {
            seekTo(0L)
            return
        }
        val prevIndex = if (st.currentIndex - 1 < 0) st.queue.lastIndex else st.currentIndex - 1
        playAudio(st.queue[prevIndex], st.queue)
    }

    private fun onTrackCompleted() {
        val st = _state.value
        val cur = st.currentAudio ?: return
        scope.launch(Dispatchers.IO) { onProgressPersist(cur, st.durationMs, st.durationMs) }
        when (st.repeatMode) {
            RepeatMode.ONE -> playAudio(cur, st.queue, resumePositionMs = 0L)
            RepeatMode.ALL -> playNext()
            RepeatMode.OFF -> {
                if (st.currentIndex + 1 < st.queue.size) {
                    playNext()
                } else {
                    _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                }
            }
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer
                val st = _state.value
                if (player != null && st.isPlaying) {
                    val pos = try { player.currentPosition.toLong() } catch (_: Exception) { st.positionMs }
                    val dur = try { player.duration.toLong().coerceAtLeast(st.durationMs) } catch (_: Exception) { st.durationMs }

                    // 30-Minute Offline Cache Rule Enforcement
                    val online = connectivityObserver.isOnline.value
                    var remaining: Long? = null
                    var expired = false
                    if (!online && !st.playingFromDownload) {
                        val startAt = offlineStartElapsedMs ?: System.currentTimeMillis().also { offlineStartElapsedMs = it }
                        val elapsed = System.currentTimeMillis() - startAt
                        remaining = (OFFLINE_CACHE_LIMIT_MS - elapsed).coerceAtLeast(0L)
                        if (remaining == 0L) {
                            expired = true
                            try { player.pause() } catch (_: Exception) {}
                        }
                    } else {
                        offlineStartElapsedMs = null
                    }

                    _state.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = dur,
                            isPlaying = if (expired) false else it.isPlaying,
                            offlineGraceRemainingMs = remaining,
                            offlineLimitExpired = expired,
                        )
                    }

                    val now = System.currentTimeMillis()
                    val curAudio = st.currentAudio
                    if (curAudio != null && now - lastProgressSaveAt >= 5000L) {
                        lastProgressSaveAt = now
                        launch(Dispatchers.IO) { onProgressPersist(curAudio, pos, dur) }
                    }
                    if (expired) break
                }
                delay(1000L)
            }
        }
    }

    fun releasePlayer() {
        tickerJob?.cancel()
        tickerJob = null
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
