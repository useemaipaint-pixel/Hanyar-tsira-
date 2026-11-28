package com.example.ui.user

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.DownloadStatus
import com.example.data.local.DownloadedAudioEntity
import com.example.data.model.AudioItem
import com.example.data.model.Category
import com.example.data.model.Playlist
import com.example.data.model.Scholar
import com.example.data.model.UserLibraryItem
import com.example.data.model.VideoItem
import com.example.i18n.LocalStrings
import com.example.media.StorageStats
import com.example.media.formatBytes
import com.example.media.formatDurationMs
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.IceBlueSurface
import com.example.ui.theme.LightBlueChip
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue

@Composable
fun UserLibraryScreen(
    initialTab: String,
    scholars: List<Scholar>,
    audios: List<AudioItem>,
    videos: List<VideoItem>,
    categories: List<Category>,
    playlists: List<Playlist>,
    libraryItems: List<UserLibraryItem>,
    downloads: List<DownloadedAudioEntity>,
    storageStats: StorageStats,
    onScholarClick: (Scholar) -> Unit,
    onPlayAudio: (AudioItem, List<AudioItem>) -> Unit,
    onDownloadAudio: (AudioItem) -> Unit,
    onDownloadAll: (List<AudioItem>) -> Unit,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (AudioItem) -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onToggleFavoriteAudio: (AudioItem) -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val tabs = listOf(
        "audios" to strings.audios,
        "videos" to strings.videos,
        "scholars" to strings.scholars,
        "categories" to strings.categories,
        "playlists" to strings.playlists,
        "favorites" to strings.favorites,
        "history" to strings.history,
        "downloads" to strings.downloads,
    )

    val downloadedMap = remember(downloads) { downloads.associateBy { it.audioId } }
    val favAudioIds = remember(libraryItems) {
        libraryItems.filter { it.mediaType == "AUDIO" && it.favorite }.map { it.mediaId }.toSet()
    }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth(),
        ) {
            items(tabs, key = { it.first }) { (key, label) ->
                FilterChip(
                    selected = selectedTab == key,
                    onClick = {
                        selectedTab = key
                        if (key != "categories") selectedCategory = null
                    },
                    label = { Text(label) },
                    modifier = Modifier.testTag("library_tab_$key"),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.widthIn(max = 960.dp).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (selectedTab) {
                "audios" -> {
                    if (audios.isEmpty()) {
                        item { EmptyStateCard(Icons.Filled.Headphones, strings.noAudiosAvailable, strings.emptyAdminHint) }
                    } else {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("${audios.size} ${strings.audios}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Button(
                                    onClick = { onDownloadAll(audios) },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite),
                                    modifier = Modifier.testTag("download_all_audios_button"),
                                ) {
                                    Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.downloadAll)
                                }
                            }
                        }
                        items(audios, key = { it.id }) { audio ->
                            AudioCardRow(
                                audio = audio,
                                downloadState = downloadedMap[audio.id],
                                isFavorite = audio.id in favAudioIds,
                                onPlay = { onPlayAudio(audio, audios) },
                                onDownload = { onDownloadAudio(audio) },
                                onToggleFavorite = { onToggleFavoriteAudio(audio) },
                                onShare = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "${audio.title} - ${audio.scholarName}\n${audio.audioUrl}")
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, strings.share))
                                },
                            )
                        }
                    }
                }

                "videos" -> {
                    if (videos.isEmpty()) {
                        item { EmptyStateCard(Icons.Filled.Videocam, strings.noVideosAvailable, strings.emptyAdminHint) }
                    } else {
                        items(videos, key = { it.id }) { video ->
                            VideoCardRow(video = video, onWatch = { onPlayVideo(video) })
                        }
                    }
                }

                "scholars" -> {
                    if (scholars.isEmpty()) {
                        item { EmptyStateCard(Icons.Filled.People, strings.noScholarsAvailable, strings.emptyAdminHint) }
                    } else {
                        items(scholars, key = { it.id }) { scholar ->
                            Card(
                                onClick = { onScholarClick(scholar) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(modifier = Modifier.size(62.dp)) {
                                        if (!scholar.photoUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = scholar.photoUrl,
                                                contentDescription = scholar.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)),
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).background(IceBlueSurface),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(Icons.Filled.Person, scholar.name, tint = RoyalBlue)
                                            }
                                        }
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            null,
                                            tint = RoyalBlue,
                                            modifier = Modifier.size(18.dp).align(Alignment.BottomEnd).background(PureWhite, CircleShape),
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(scholar.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (scholar.bio.isNotBlank()) {
                                            Text(scholar.bio, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "categories" -> {
                    if (categories.isEmpty()) {
                        item { EmptyStateCard(Icons.Filled.GridView, strings.noCategoriesAvailable, strings.emptyAdminHint) }
                    } else {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(categories, key = { it.id }) { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat.name,
                                        onClick = { selectedCategory = if (selectedCategory == cat.name) null else cat.name },
                                        label = { Text(cat.name) },
                                    )
                                }
                            }
                        }
                        val filteredAudios = if (selectedCategory == null) audios else audios.filter { it.categoryName.equals(selectedCategory, ignoreCase = true) }
                        val filteredVideos = if (selectedCategory == null) videos else videos.filter { it.categoryName.equals(selectedCategory, ignoreCase = true) }
                        if (filteredAudios.isEmpty() && filteredVideos.isEmpty()) {
                            item { EmptyStateCard(Icons.Filled.GridView, strings.noAudiosAvailable) }
                        } else {
                            items(filteredAudios, key = { "cat_a_${it.id}" }) { audio ->
                                AudioCardRow(
                                    audio = audio,
                                    downloadState = downloadedMap[audio.id],
                                    isFavorite = audio.id in favAudioIds,
                                    onPlay = { onPlayAudio(audio, filteredAudios) },
                                    onDownload = { onDownloadAudio(audio) },
                                    onToggleFavorite = { onToggleFavoriteAudio(audio) },
                                    onShare = {},
                                )
                            }
                            items(filteredVideos, key = { "cat_v_${it.id}" }) { video ->
                                VideoCardRow(video = video, onWatch = { onPlayVideo(video) })
                            }
                        }
                    }
                }

                "playlists" -> {
                    if (playlists.isEmpty()) {
                        item { EmptyStateCard(Icons.AutoMirrored.Filled.QueueMusic, strings.playlists, strings.emptyAdminHint) }
                    } else {
                        items(playlists, key = { it.id }) { pl ->
                            val plAudios = audios.filter { it.id in pl.audioIds }
                            Card(
                                onClick = { if (plAudios.isNotEmpty()) onPlayAudio(plAudios.first(), plAudios) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)).background(IceBlueSurface),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.QueueMusic, pl.title, tint = RoyalBlue)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pl.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${plAudios.size} ${strings.audios}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Filled.PlayArrow, strings.play, tint = DeepNavy)
                                }
                            }
                        }
                    }
                }

                "favorites" -> {
                    val favs = libraryItems.filter { it.favorite }
                    if (favs.isEmpty()) {
                        item { EmptyStateCard(Icons.Filled.Favorite, strings.noFavoritesYet) }
                    } else {
                        items(favs, key = { it.id }) { item ->
                            val matchedAudio = audios.firstOrNull { it.id == item.mediaId }
                            val matchedVideo = videos.firstOrNull { it.id == item.mediaId }
                            if (matchedAudio != null) {
                                AudioCardRow(
                                    audio = matchedAudio,
                                    downloadState = downloadedMap[matchedAudio.id],
                                    isFavorite = true,
                                    onPlay = { onPlayAudio(matchedAudio, audios) },
                                    onDownload = { onDownloadAudio(matchedAudio) },
                                    onToggleFavorite = { onToggleFavoriteAudio(matchedAudio) },
                                    onShare = {},
                                )
                            } else if (matchedVideo != null) {
                                VideoCardRow(video = matchedVideo, onWatch = { onPlayVideo(matchedVideo) })
                            }
                        }
                    }
                }

                "history" -> {
                    val hist = libraryItems.filter { it.playCount > 0L || it.lastPositionMs > 0L }
                    if (hist.isEmpty()) {
                        item { EmptyStateCard(Icons.Filled.History, strings.noHistoryYet) }
                    } else {
                        items(hist, key = { it.id }) { item ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    audios.firstOrNull { it.id == item.mediaId }?.let { onPlayAudio(it, audios) }
                                    videos.firstOrNull { it.id == item.mediaId }?.let { onPlayVideo(it) }
                                },
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (item.mediaType == "VIDEO") Icons.Filled.Videocam else Icons.Filled.Headphones,
                                        contentDescription = null,
                                        tint = RoyalBlue,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "${item.scholarName} • ${formatDurationMs(item.lastPositionMs)} / ${formatDurationMs(item.durationMs)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(Icons.Filled.PlayArrow, strings.play, tint = DeepNavy)
                                }
                            }
                        }
                    }
                }

                "downloads" -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = IceBlueSurface),
                            border = BorderStroke(1.dp, LightBlueChip),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.Storage, null, tint = RoyalBlue)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.storageUsed, style = MaterialTheme.typography.labelLarge, color = DeepNavy)
                                    Text(
                                        text = "${strings.downloads}: ${formatBytes(storageStats.downloadedBytes)} (${storageStats.downloadedFilesCount}) • Cache: ${formatBytes(storageStats.cacheBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    if (downloads.isEmpty()) {
                        item { EmptyStateCard(Icons.Filled.Download, strings.noDownloadsYet) }
                    } else {
                        items(downloads, key = { it.audioId }) { dl ->
                            DownloadQueueCard(
                                entity = dl,
                                onPlay = {
                                    val audio = audios.firstOrNull { it.id == dl.audioId } ?: AudioItem(
                                        id = dl.audioId,
                                        title = dl.title,
                                        scholarName = dl.scholarName,
                                        categoryName = dl.categoryName,
                                        coverUrl = dl.coverUrl,
                                        audioUrl = dl.audioUrl,
                                        durationSeconds = dl.durationSeconds,
                                    )
                                    onPlayAudio(audio, listOf(audio))
                                },
                                onPause = { onPauseDownload(dl.audioId) },
                                onResume = {
                                    val audio = audios.firstOrNull { it.id == dl.audioId } ?: AudioItem(
                                        id = dl.audioId,
                                        title = dl.title,
                                        scholarName = dl.scholarName,
                                        categoryName = dl.categoryName,
                                        coverUrl = dl.coverUrl,
                                        audioUrl = dl.audioUrl,
                                        durationSeconds = dl.durationSeconds,
                                    )
                                    onResumeDownload(audio)
                                },
                                onCancel = { onCancelDownload(dl.audioId) },
                                onDelete = { onDeleteDownload(dl.audioId) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadQueueCard(
    entity: DownloadedAudioEntity,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    val strings = LocalStrings.current
    val status = DownloadStatus.entries.firstOrNull { it.name == entity.status } ?: DownloadStatus.QUEUED

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (status == DownloadStatus.COMPLETED) Icons.Filled.DownloadDone else Icons.Filled.Download,
                    contentDescription = null,
                    tint = if (status == DownloadStatus.COMPLETED) EmeraldAccent else RoyalBlue,
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(entity.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${entity.scholarName} • ${formatBytes(entity.downloadedBytes)} / ${formatBytes(entity.totalBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                when (status) {
                    DownloadStatus.COMPLETED -> {
                        IconButton(onClick = onPlay) { Icon(Icons.Filled.PlayArrow, strings.play, tint = DeepNavy) }
                        IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, strings.delete, tint = MaterialTheme.colorScheme.error) }
                    }
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                        IconButton(onClick = onPause) { Icon(Icons.Filled.Pause, strings.pause, tint = RoyalBlue) }
                        IconButton(onClick = onCancel) { Icon(Icons.Filled.Cancel, strings.cancel, tint = MaterialTheme.colorScheme.error) }
                    }
                    DownloadStatus.PAUSED, DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                        IconButton(onClick = onResume) { Icon(Icons.Filled.Refresh, strings.resume, tint = RoyalBlue) }
                        IconButton(onClick = onCancel) { Icon(Icons.Filled.Delete, strings.delete, tint = MaterialTheme.colorScheme.error) }
                    }
                }
            }
            if (status != DownloadStatus.COMPLETED) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (entity.progressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                    color = RoyalBlue,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScholarProfileScreen(
    scholar: Scholar,
    audios: List<AudioItem>,
    videos: List<VideoItem>,
    downloads: List<DownloadedAudioEntity>,
    favoriteAudioIds: Set<String>,
    onBack: () -> Unit,
    onPlayAudio: (AudioItem, List<AudioItem>) -> Unit,
    onDownloadAudio: (AudioItem) -> Unit,
    onDownloadAll: (List<AudioItem>) -> Unit,
    onToggleFavoriteAudio: (AudioItem) -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
) {
    BackHandler(onBack = onBack)
    val strings = LocalStrings.current
    val scholarAudios = remember(scholar.id, audios) { audios.filter { it.scholarId == scholar.id } }
    val scholarVideos = remember(scholar.id, videos) { videos.filter { it.scholarId == scholar.id } }
    val downloadedMap = remember(downloads) { downloads.associateBy { it.audioId } }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(color = DeepNavy, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, strings.close, tint = PureWhite)
                }
                Text(
                    text = scholar.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(modifier = Modifier.size(110.dp)) {
                            if (!scholar.photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = scholar.photoUrl,
                                    contentDescription = scholar.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize().clip(CircleShape).background(IceBlueSurface),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.Person, scholar.name, tint = RoyalBlue, modifier = Modifier.size(54.dp))
                                }
                            }
                            Icon(
                                Icons.Filled.CheckCircle,
                                null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(26.dp).align(Alignment.BottomEnd).background(PureWhite, CircleShape),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(scholar.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        if (scholar.bio.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(scholar.bio, style = MaterialTheme.typography.bodyMedium, color = RoyalBlue)
                        }
                        if (scholar.description.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(scholar.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (scholar.categories.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                scholar.categories.forEach { cat ->
                                    Surface(color = IceBlueSurface, shape = RoundedCornerShape(50)) {
                                        Text(cat, style = MaterialTheme.typography.labelMedium, color = DeepNavy, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${strings.audios} (${scholarAudios.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (scholarAudios.isNotEmpty()) {
                        Button(
                            onClick = { onDownloadAll(scholarAudios) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite),
                        ) {
                            Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.downloadAll)
                        }
                    }
                }
            }

            if (scholarAudios.isEmpty()) {
                item { EmptyStateCard(Icons.Filled.Headphones, strings.noAudiosAvailable) }
            } else {
                items(scholarAudios, key = { it.id }) { audio ->
                    AudioCardRow(
                        audio = audio,
                        downloadState = downloadedMap[audio.id],
                        isFavorite = audio.id in favoriteAudioIds,
                        onPlay = { onPlayAudio(audio, scholarAudios) },
                        onDownload = { onDownloadAudio(audio) },
                        onToggleFavorite = { onToggleFavoriteAudio(audio) },
                        onShare = {},
                    )
                }
            }

            item {
                Text("${strings.videos} (${scholarVideos.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (scholarVideos.isEmpty()) {
                item { EmptyStateCard(Icons.Filled.Videocam, strings.noVideosAvailable) }
            } else {
                items(scholarVideos, key = { it.id }) { video ->
                    VideoCardRow(video = video, onWatch = { onPlayVideo(video) })
                }
            }
        }
    }
}
