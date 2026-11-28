package com.example.ui.user

import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.model.AudioItem
import com.example.data.model.VideoItem
import com.example.i18n.LocalStrings
import com.example.media.AudioPlayerState
import com.example.media.RepeatMode
import com.example.media.formatDurationMs
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.IceBlueSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun MiniAudioPlayerBar(
    playerState: AudioPlayerState,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val audio = playerState.currentAudio ?: return
    val strings = LocalStrings.current
    val progress = if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(modifier = modifier.fillMaxWidth()) {
        if (playerState.offlineLimitExpired) {
            Surface(color = AmberSoft, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.offlineExpiredMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepNavy,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        } else if (playerState.offlineGraceRemainingMs != null) {
            Surface(color = AmberSoft, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "${strings.offlineCachedBanner}: ${formatDurationMs(playerState.offlineGraceRemainingMs)} remaining",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepNavy,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(DeepNavy, RoyalBlue)))
                .clickable(onClick = onExpand)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("mini_audio_player"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (!audio.coverUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = audio.coverUrl,
                        contentDescription = audio.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PureWhite.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Headphones, audio.title, tint = PureWhite)
                    }
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = audio.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = audio.scholarName,
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(onClick = onPrev, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Filled.SkipPrevious, "Previous", tint = PureWhite)
                }

                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = PureWhite,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (playerState.isBuffering) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = DeepNavy, strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (playerState.isPlaying) strings.pause else strings.play,
                                tint = DeepNavy,
                            )
                        }
                    }
                }

                IconButton(onClick = onNext, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Filled.SkipNext, "Next", tint = PureWhite)
                }

                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 4.dp)) {
                    Text(
                        text = "${formatDurationMs(playerState.positionMs)} / ${formatDurationMs(playerState.durationMs)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = PureWhite,
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.width(68.dp).height(3.dp).clip(RoundedCornerShape(50)),
                        color = PureWhite,
                        trackColor = PureWhite.copy(alpha = 0.35f),
                    )
                }
            }
        }
    }
}

@Composable
fun FullAudioPlayerScreen(
    playerState: AudioPlayerState,
    isFavorite: Boolean,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: () -> Unit,
    onPlayFromQueue: (AudioItem) -> Unit,
) {
    BackHandler(onBack = onClose)
    val audio = playerState.currentAudio ?: return
    val strings = LocalStrings.current
    var showQueueDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepNavy, RoyalBlue, MaterialTheme.colorScheme.background)))
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.KeyboardArrowDown, strings.close, tint = PureWhite, modifier = Modifier.size(30.dp))
            }
            Text(
                text = strings.nowPlaying,
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = { showQueueDialog = true }) {
                Icon(Icons.AutoMirrored.Filled.PlaylistPlay, strings.queue, tint = PureWhite, modifier = Modifier.size(28.dp))
            }
        }

        Spacer(Modifier.height(18.dp))

        Card(
            shape = RoundedCornerShape(26.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier.size(240.dp),
        ) {
            if (!audio.coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = audio.coverUrl,
                    contentDescription = audio.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().background(IceBlueSurface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Headphones, audio.title, tint = RoyalBlue, modifier = Modifier.size(88.dp))
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        Text(
            text = audio.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = PureWhite,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = audio.scholarName,
            style = MaterialTheme.typography.titleSmall,
            color = PureWhite.copy(alpha = 0.85f),
        )

        if (playerState.offlineGraceRemainingMs != null) {
            Spacer(Modifier.height(8.dp))
            Surface(color = AmberSoft, shape = RoundedCornerShape(50)) {
                Text(
                    text = "${strings.offlineCachedBanner}: ${formatDurationMs(playerState.offlineGraceRemainingMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = DeepNavy,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }

        if (!playerState.errorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(playerState.errorMessage, style = MaterialTheme.typography.bodySmall, color = AmberAccent)
        }

        Spacer(Modifier.height(18.dp))

        val dur = playerState.durationMs.coerceAtLeast(1L)
        Slider(
            value = playerState.positionMs.toFloat().coerceIn(0f, dur.toFloat()),
            onValueChange = { onSeekTo(it.toLong()) },
            valueRange = 0f..dur.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = PureWhite,
                activeTrackColor = PureWhite,
                inactiveTrackColor = PureWhite.copy(alpha = 0.3f),
            ),
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDurationMs(playerState.positionMs), style = MaterialTheme.typography.labelSmall, color = PureWhite)
            Text(formatDurationMs(dur), style = MaterialTheme.typography.labelSmall, color = PureWhite)
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggleShuffle) {
                Icon(
                    Icons.Filled.Shuffle,
                    strings.shuffle,
                    tint = if (playerState.shuffleEnabled) AmberAccent else PureWhite.copy(alpha = 0.7f),
                )
            }
            IconButton(onClick = onPrev) {
                Icon(Icons.Filled.SkipPrevious, "Previous", tint = PureWhite, modifier = Modifier.size(34.dp))
            }
            IconButton(onClick = { onSeekBy(-15_000L) }) {
                Icon(Icons.Filled.Replay10, "-15s", tint = PureWhite, modifier = Modifier.size(28.dp))
            }
            Surface(
                onClick = onTogglePlayPause,
                shape = CircleShape,
                color = PureWhite,
                modifier = Modifier.size(66.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playerState.isPlaying) strings.pause else strings.play,
                        tint = DeepNavy,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
            IconButton(onClick = { onSeekBy(15_000L) }) {
                Icon(Icons.Filled.Forward10, "+15s", tint = PureWhite, modifier = Modifier.size(28.dp))
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Filled.SkipNext, "Next", tint = PureWhite, modifier = Modifier.size(34.dp))
            }
            IconButton(onClick = onCycleRepeat) {
                val icon = if (playerState.repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat
                val tint = if (playerState.repeatMode == RepeatMode.OFF) PureWhite.copy(alpha = 0.7f) else AmberAccent
                Icon(icon, strings.repeat, tint = tint)
            }
        }

        Spacer(Modifier.height(18.dp))

        // Speed & Actions row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                    val selected = playerState.playbackSpeed == spd
                    Surface(
                        onClick = { onSpeedChange(spd) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) PureWhite else PureWhite.copy(alpha = 0.2f),
                    ) {
                        Text(
                            text = "${spd}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) DeepNavy else PureWhite,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Row {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = strings.favorites,
                        tint = if (isFavorite) AmberAccent else PureWhite,
                    )
                }
                IconButton(onClick = onDownload) {
                    Icon(Icons.Filled.Download, strings.download, tint = PureWhite)
                }
            }
        }
    }

    if (showQueueDialog) {
        AlertDialog(
            onDismissRequest = { showQueueDialog = false },
            title = { Text(strings.queue) },
            text = {
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    itemsIndexed(playerState.queue) { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPlayFromQueue(item)
                                    showQueueDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${idx + 1}. ", fontWeight = FontWeight.Bold, color = RoyalBlue)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                                Text(item.scholarName, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQueueDialog = false }) { Text(strings.close) }
            },
        )
    }
}

@Composable
fun VideoPlayerScreen(
    video: VideoItem,
    initialPositionMs: Long,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onSaveProgress: (Long, Long) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val strings = LocalStrings.current

    var selectedQuality by remember { mutableStateOf("Auto") }
    val activeUrl = when (selectedQuality) {
        "HD" -> video.hdVideoUrl?.takeIf { it.isNotBlank() } ?: video.videoUrl
        "SD" -> video.sdVideoUrl?.takeIf { it.isNotBlank() } ?: video.videoUrl
        else -> video.videoUrl
    }

    var isFullscreen by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var volume by remember { mutableFloatStateOf(1.0f) }
    var positionMs by remember { mutableLongStateOf(initialPositionMs) }
    var durationMs by remember { mutableLongStateOf((video.durationSeconds * 1000L).coerceAtLeast(1L)) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    LaunchedEffect(videoViewRef, isPlaying) {
        while (isActive) {
            val vv = videoViewRef
            if (vv != null && vv.isPlaying) {
                positionMs = vv.currentPosition.toLong()
                durationMs = vv.duration.toLong().coerceAtLeast(durationMs)
                onSaveProgress(positionMs, durationMs)
            }
            delay(1000L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onSaveProgress(positionMs, durationMs)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isFullscreen) Color.Black else MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        if (!isFullscreen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepNavy)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, strings.close, tint = PureWhite)
                }
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = strings.favorites,
                        tint = if (isFavorite) AmberAccent else PureWhite,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isFullscreen) Modifier.weight(1f) else Modifier.aspectRatio(16f / 9f))
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        setVideoURI(Uri.parse(activeUrl))
                        setOnPreparedListener { mp ->
                            mediaPlayerRef = mp
                            mp.setVolume(volume, volume)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                try { mp.playbackParams = mp.playbackParams.setSpeed(speed) } catch (_: Exception) {}
                            }
                            if (initialPositionMs > 0L) seekTo(initialPositionMs.toInt())
                            start()
                            isPlaying = true
                            durationMs = mp.duration.toLong().coerceAtLeast(1L)
                        }
                        setOnCompletionListener {
                            isPlaying = false
                        }
                        videoViewRef = this
                    }
                },
                update = { vv ->
                    // Handled via player refs
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Video Controls Bar
        Surface(
            color = if (isFullscreen) Color.Black.copy(alpha = 0.85f) else MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Slider(
                    value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat().coerceAtLeast(1f)),
                    onValueChange = {
                        positionMs = it.toLong()
                        videoViewRef?.seekTo(positionMs.toInt())
                    },
                    valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${formatDurationMs(positionMs)} / ${formatDurationMs(durationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isFullscreen) PureWhite else MaterialTheme.colorScheme.onSurface,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            val target = (positionMs - 10_000L).coerceAtLeast(0L)
                            videoViewRef?.seekTo(target.toInt())
                            positionMs = target
                        }) {
                            Icon(Icons.Filled.Replay10, "-10s", tint = RoyalBlue)
                        }
                        IconButton(onClick = {
                            val vv = videoViewRef ?: return@IconButton
                            if (vv.isPlaying) {
                                vv.pause()
                                isPlaying = false
                            } else {
                                vv.start()
                                isPlaying = true
                            }
                        }) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = strings.play,
                                tint = RoyalBlue,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        IconButton(onClick = {
                            val target = (positionMs + 10_000L).coerceAtMost(durationMs)
                            videoViewRef?.seekTo(target.toInt())
                            positionMs = target
                        }) {
                            Icon(Icons.Filled.Forward10, "+10s", tint = RoyalBlue)
                        }
                        IconButton(onClick = { isFullscreen = !isFullscreen }) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = "Fullscreen",
                                tint = RoyalBlue,
                            )
                        }
                    }
                }

                // Speed, Volume & Quality controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, strings.volume, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                    Slider(
                        value = volume,
                        onValueChange = { v ->
                            volume = v
                            mediaPlayerRef?.setVolume(v, v)
                        },
                        modifier = Modifier.width(100.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    listOf(1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                        FilterChip(
                            selected = speed == spd,
                            onClick = {
                                speed = spd
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                    try {
                                        mediaPlayerRef?.let { mp ->
                                            mp.playbackParams = mp.playbackParams.setSpeed(spd)
                                        }
                                    } catch (_: Exception) {}
                                }
                            },
                            label = { Text("${spd}x", fontSize = 11.sp) },
                        )
                    }
                }

                if (!video.hdVideoUrl.isNullOrBlank() || !video.sdVideoUrl.isNullOrBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${strings.quality}:", style = MaterialTheme.typography.labelMedium)
                        listOf("Auto", "HD", "SD").forEach { q ->
                            FilterChip(
                                selected = selectedQuality == q,
                                onClick = {
                                    selectedQuality = q
                                    val newUrl = when (q) {
                                        "HD" -> video.hdVideoUrl ?: video.videoUrl
                                        "SD" -> video.sdVideoUrl ?: video.videoUrl
                                        else -> video.videoUrl
                                    }
                                    videoViewRef?.setVideoURI(Uri.parse(newUrl))
                                },
                                label = { Text(q) },
                            )
                        }
                    }
                }
            }
        }

        if (!isFullscreen) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(video.scholarName, style = MaterialTheme.typography.titleSmall, color = RoyalBlue, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = video.description?.ifBlank { video.categoryName ?: "" } ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
