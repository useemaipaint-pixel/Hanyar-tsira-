package com.example.ui.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.model.Announcement
import com.example.data.model.AppSettings
import com.example.data.model.AudioItem
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.Playlist
import com.example.data.model.Scholar
import com.example.data.model.VideoItem
import com.example.i18n.LocalStrings
import com.example.media.MediaUploadHelper
import com.example.media.UploadOutcome
import com.example.media.formatBytes
import com.example.media.formatDurationMs
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import java.util.Date

@Composable
fun AdminScholarsScreen(
    scholars: List<Scholar>,
    categories: List<Category>,
    onSaveScholar: (Scholar) -> Unit,
    onDeleteScholar: (Scholar) -> Unit,
) {
    val strings = LocalStrings.current
    var editingScholar by remember { mutableStateOf<Scholar?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingScholar = Scholar() },
                containerColor = RoyalBlue,
                contentColor = PureWhite,
                modifier = Modifier.testTag("fab_add_scholar"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = strings.addScholar)
            }
        },
    ) { pad ->
        Box(modifier = Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text(strings.manageScholars, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                if (scholars.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.School,
                            title = strings.noScholarsAvailable,
                            subtitle = "Tap + to add your first scholar with photo, bio, and categories.",
                        )
                    }
                } else {
                    items(scholars, key = { it.id }) { scholar ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, BorderLight),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                UserAvatar(photoUrl = scholar.photoUrl, displayName = scholar.name, size = 50.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(scholar.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${scholar.status}${if (scholar.featured) " • Featured" else ""}${if (!scholar.active) " • Inactive" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalBlue,
                                    )
                                    if (scholar.bio.isNotBlank()) {
                                        Text(scholar.bio, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                IconButton(onClick = { editingScholar = scholar }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Edit, contentDescription = strings.edit)
                                }
                                IconButton(onClick = { onDeleteScholar(scholar) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    editingScholar?.let { initial ->
        ScholarFormDialog(
            initial = initial,
            categories = categories,
            onDismiss = { editingScholar = null },
            onSave = {
                onSaveScholar(it)
                editingScholar = null
            },
        )
    }
}

@Composable
private fun ScholarFormDialog(
    initial: Scholar,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (Scholar) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initial.name) }
    var bio by remember { mutableStateOf(initial.bio) }
    var description by remember { mutableStateOf(initial.description) }
    var photoUrl by remember { mutableStateOf(initial.photoUrl.orEmpty()) }
    var selectedCategories by remember { mutableStateOf(initial.categories.toSet()) }
    var featured by remember { mutableStateOf(initial.featured) }
    var active by remember { mutableStateOf(initial.active) }
    var status by remember { mutableStateOf(initial.status.ifBlank { "PUBLISHED" }) }
    var uploadMsg by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            when (val res = MediaUploadHelper.uploadIfConfigured(context, uri, isMedia = false, folder = "scholars") {}) {
                is UploadOutcome.Uploaded -> {
                    photoUrl = res.remoteUrl
                    uploadMsg = "Photo uploaded."
                }
                is UploadOutcome.LocalOnlyStorageUnconfigured -> {
                    photoUrl = res.localUriString
                    uploadMsg = "Selected local URI (configure STORAGE_UPLOAD_ENDPOINT in Secrets for cloud URL)."
                }
                is UploadOutcome.Failed -> uploadMsg = res.message
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Add Scholar" else "Edit Scholar", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Short Biography") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Full Description") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = photoUrl, onValueChange = { photoUrl = it }, label = { Text("Photo URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Image, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Pick Photo from Device")
                }
                uploadMsg?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = RoyalBlue) }
                if (categories.isNotEmpty()) {
                    Text("Categories", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    categories.forEach { cat ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = cat.name in selectedCategories,
                                onCheckedChange = { checked ->
                                    selectedCategories = if (checked) selectedCategories + cat.name else selectedCategories - cat.name
                                },
                            )
                            Text(cat.name, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Featured Scholar")
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Active")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PUBLISHED", "DRAFT").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            initial.copy(
                                name = name,
                                bio = bio,
                                description = description,
                                photoUrl = photoUrl.ifBlank { null },
                                categories = selectedCategories.toList(),
                                featured = featured,
                                active = active,
                                status = status,
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun AdminAudiosScreen(
    audios: List<AudioItem>,
    scholars: List<Scholar>,
    categories: List<Category>,
    onSaveAudio: (AudioItem) -> Unit,
    onDeleteAudio: (AudioItem) -> Unit,
) {
    val strings = LocalStrings.current
    var editingAudio by remember { mutableStateOf<AudioItem?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingAudio = AudioItem() },
                containerColor = RoyalBlue,
                contentColor = PureWhite,
                modifier = Modifier.testTag("fab_add_audio"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = strings.uploadAudio)
            }
        },
    ) { pad ->
        Box(modifier = Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text(strings.manageAudios, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                if (audios.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Headphones,
                            title = strings.noAudiosAvailable,
                            subtitle = "Tap + to upload an audio lecture, assign a scholar, and publish.",
                        )
                    }
                } else {
                    items(audios, key = { it.id }) { audio ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, BorderLight),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AsyncImage(
                                    model = audio.coverUrl,
                                    contentDescription = audio.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(audio.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${audio.scholarName} • ${formatDurationMs(audio.durationSeconds * 1000L)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "${audio.status} • ${audio.playCount} plays • ${audio.downloadCount} downloads",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalBlue,
                                    )
                                }
                                IconButton(onClick = { editingAudio = audio }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Edit, contentDescription = strings.edit)
                                }
                                IconButton(onClick = { onDeleteAudio(audio) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    editingAudio?.let { initial ->
        AudioFormDialog(
            initial = initial,
            scholars = scholars,
            categories = categories,
            onDismiss = { editingAudio = null },
            onSave = {
                onSaveAudio(it)
                editingAudio = null
            },
        )
    }
}

@Composable
private fun AudioFormDialog(
    initial: AudioItem,
    scholars: List<Scholar>,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (AudioItem) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(initial.title) }
    var description by remember { mutableStateOf(initial.description.orEmpty()) }
    var audioUrl by remember { mutableStateOf(initial.audioUrl) }
    var coverUrl by remember { mutableStateOf(initial.coverUrl.orEmpty()) }
    var durationSecondsText by remember { mutableStateOf(initial.durationSeconds.toString()) }
    var fileSizeBytes by remember { mutableStateOf(initial.fileSizeBytes) }
    var playlistName by remember { mutableStateOf(initial.playlistName.orEmpty()) }
    var selectedScholar by remember {
        mutableStateOf(scholars.firstOrNull { it.id == initial.scholarId } ?: scholars.firstOrNull())
    }
    var selectedCategory by remember {
        mutableStateOf(categories.firstOrNull { it.id == initial.categoryId })
    }
    var featured by remember { mutableStateOf(initial.featured) }
    var status by remember { mutableStateOf(initial.status.ifBlank { "PUBLISHED" }) }
    var scheduleMinutesLater by remember { mutableStateOf("60") }
    var scholarMenu by remember { mutableStateOf(false) }
    var catMenu by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableStateOf<Int?>(null) }
    var uploadMsg by remember { mutableStateOf<String?>(null) }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            uploadProgress = 0
            when (val res = MediaUploadHelper.uploadIfConfigured(context, uri, isMedia = true, folder = "audios") { uploadProgress = it }) {
                is UploadOutcome.Uploaded -> {
                    audioUrl = res.remoteUrl
                    fileSizeBytes = res.sizeBytes
                    if (res.durationSeconds > 0) durationSecondsText = res.durationSeconds.toString()
                    uploadMsg = "Audio uploaded (${formatBytes(res.sizeBytes)})."
                }
                is UploadOutcome.LocalOnlyStorageUnconfigured -> {
                    audioUrl = res.localUriString
                    fileSizeBytes = res.sizeBytes
                    if (res.durationSeconds > 0) durationSecondsText = res.durationSeconds.toString()
                    uploadMsg = "Selected device file. Configure STORAGE_UPLOAD_ENDPOINT in Secrets for cloud hosting."
                }
                is UploadOutcome.Failed -> uploadMsg = res.message
            }
            uploadProgress = null
        }
    }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            when (val res = MediaUploadHelper.uploadIfConfigured(context, uri, isMedia = false, folder = "covers") {}) {
                is UploadOutcome.Uploaded -> coverUrl = res.remoteUrl
                is UploadOutcome.LocalOnlyStorageUnconfigured -> coverUrl = res.localUriString
                is UploadOutcome.Failed -> uploadMsg = res.message
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Upload Audio" else "Edit Audio", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Audio Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                // Scholar Picker
                Box {
                    OutlinedButton(onClick = { scholarMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedScholar?.name ?: "Select Scholar *")
                    }
                    DropdownMenu(expanded = scholarMenu, onDismissRequest = { scholarMenu = false }) {
                        scholars.forEach { s ->
                            DropdownMenuItem(text = { Text(s.name) }, onClick = { selectedScholar = s; scholarMenu = false })
                        }
                    }
                }
                if (scholars.isEmpty()) {
                    Text("Please add at least one scholar first.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }

                // Category Picker
                Box {
                    OutlinedButton(onClick = { catMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedCategory?.name ?: "Category (Optional)")
                    }
                    DropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }) {
                        DropdownMenuItem(text = { Text("None") }, onClick = { selectedCategory = null; catMenu = false })
                        categories.forEach { c ->
                            DropdownMenuItem(text = { Text(c.name) }, onClick = { selectedCategory = c; catMenu = false })
                        }
                    }
                }

                OutlinedTextField(value = audioUrl, onValueChange = { audioUrl = it }, label = { Text("Audio Stream URL *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.AudioFile, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Pick / Upload Audio File")
                }
                uploadProgress?.let { p ->
                    LinearProgressIndicator(progress = { p / 100f }, modifier = Modifier.fillMaxWidth())
                }
                uploadMsg?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = RoyalBlue) }

                OutlinedTextField(value = coverUrl, onValueChange = { coverUrl = it }, label = { Text("Cover Image URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Image, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Pick Cover Image")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationSecondsText,
                        onValueChange = { durationSecondsText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Duration (sec)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = playlistName,
                        onValueChange = { playlistName = it },
                        label = { Text("Playlist Tag") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Featured Audio")
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PUBLISHED", "DRAFT", "SCHEDULED").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
                if (status == "SCHEDULED") {
                    OutlinedTextField(
                        value = scheduleMinutesLater,
                        onValueChange = { scheduleMinutesLater = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Schedule delay (minutes from now)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val scholar = selectedScholar ?: return@Button
                    val schedTs = if (status == "SCHEDULED") {
                        val mins = scheduleMinutesLater.toLongOrNull()?.coerceAtLeast(1L) ?: 60L
                        Timestamp(Date(System.currentTimeMillis() + mins * 60_000L))
                    } else null
                    onSave(
                        initial.copy(
                            title = title,
                            description = description.ifBlank { null },
                            scholarId = scholar.id,
                            scholarName = scholar.name,
                            categoryId = selectedCategory?.id,
                            categoryName = selectedCategory?.name,
                            coverUrl = coverUrl.ifBlank { null },
                            audioUrl = audioUrl,
                            durationSeconds = durationSecondsText.toLongOrNull() ?: 0L,
                            fileSizeBytes = fileSizeBytes,
                            featured = featured,
                            status = status,
                            scheduledAt = schedTs,
                            playlistName = playlistName.ifBlank { null },
                        )
                    )
                },
                enabled = title.isNotBlank() && audioUrl.isNotBlank() && selectedScholar != null,
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun AdminVideosScreen(
    videos: List<VideoItem>,
    scholars: List<Scholar>,
    categories: List<Category>,
    onSaveVideo: (VideoItem) -> Unit,
    onDeleteVideo: (VideoItem) -> Unit,
) {
    val strings = LocalStrings.current
    var editingVideo by remember { mutableStateOf<VideoItem?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingVideo = VideoItem() },
                containerColor = RoyalBlue,
                contentColor = PureWhite,
                modifier = Modifier.testTag("fab_add_video"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = strings.uploadVideo)
            }
        },
    ) { pad ->
        Box(modifier = Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text(strings.manageVideos, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                if (videos.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Videocam,
                            title = strings.noVideosAvailable,
                            subtitle = "Tap + to upload or link a lecture video.",
                        )
                    }
                } else {
                    items(videos, key = { it.id }) { video ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, BorderLight),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AsyncImage(
                                    model = video.thumbnailUrl,
                                    contentDescription = video.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(width = 76.dp, height = 52.dp).clip(RoundedCornerShape(10.dp)),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(video.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${video.scholarName} • ${formatDurationMs(video.durationSeconds * 1000L)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text("${video.status} • ${video.viewCount} views", style = MaterialTheme.typography.labelSmall, color = RoyalBlue)
                                }
                                IconButton(onClick = { editingVideo = video }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Edit, contentDescription = strings.edit)
                                }
                                IconButton(onClick = { onDeleteVideo(video) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    editingVideo?.let { initial ->
        VideoFormDialog(
            initial = initial,
            scholars = scholars,
            categories = categories,
            onDismiss = { editingVideo = null },
            onSave = {
                onSaveVideo(it)
                editingVideo = null
            },
        )
    }
}

@Composable
private fun VideoFormDialog(
    initial: VideoItem,
    scholars: List<Scholar>,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (VideoItem) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(initial.title) }
    var description by remember { mutableStateOf(initial.description.orEmpty()) }
    var videoUrl by remember { mutableStateOf(initial.videoUrl) }
    var hdVideoUrl by remember { mutableStateOf(initial.hdVideoUrl.orEmpty()) }
    var sdVideoUrl by remember { mutableStateOf(initial.sdVideoUrl.orEmpty()) }
    var thumbnailUrl by remember { mutableStateOf(initial.thumbnailUrl.orEmpty()) }
    var durationSecondsText by remember { mutableStateOf(initial.durationSeconds.toString()) }
    var fileSizeBytes by remember { mutableStateOf(initial.fileSizeBytes) }
    var selectedScholar by remember { mutableStateOf(scholars.firstOrNull { it.id == initial.scholarId } ?: scholars.firstOrNull()) }
    var selectedCategory by remember { mutableStateOf(categories.firstOrNull { it.id == initial.categoryId }) }
    var featured by remember { mutableStateOf(initial.featured) }
    var status by remember { mutableStateOf(initial.status.ifBlank { "PUBLISHED" }) }
    var scholarMenu by remember { mutableStateOf(false) }
    var catMenu by remember { mutableStateOf(false) }
    var uploadMsg by remember { mutableStateOf<String?>(null) }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            when (val res = MediaUploadHelper.uploadIfConfigured(context, uri, isMedia = true, folder = "videos") {}) {
                is UploadOutcome.Uploaded -> {
                    videoUrl = res.remoteUrl
                    fileSizeBytes = res.sizeBytes
                    if (res.durationSeconds > 0) durationSecondsText = res.durationSeconds.toString()
                    uploadMsg = "Video uploaded."
                }
                is UploadOutcome.LocalOnlyStorageUnconfigured -> {
                    videoUrl = res.localUriString
                    fileSizeBytes = res.sizeBytes
                    if (res.durationSeconds > 0) durationSecondsText = res.durationSeconds.toString()
                    uploadMsg = "Picked local video URI."
                }
                is UploadOutcome.Failed -> uploadMsg = res.message
            }
        }
    }

    val thumbPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            when (val res = MediaUploadHelper.uploadIfConfigured(context, uri, isMedia = false, folder = "thumbnails") {}) {
                is UploadOutcome.Uploaded -> thumbnailUrl = res.remoteUrl
                is UploadOutcome.LocalOnlyStorageUnconfigured -> thumbnailUrl = res.localUriString
                is UploadOutcome.Failed -> uploadMsg = res.message
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Upload Video" else "Edit Video", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Video Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Box {
                    OutlinedButton(onClick = { scholarMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedScholar?.name ?: "Select Scholar *")
                    }
                    DropdownMenu(expanded = scholarMenu, onDismissRequest = { scholarMenu = false }) {
                        scholars.forEach { s ->
                            DropdownMenuItem(text = { Text(s.name) }, onClick = { selectedScholar = s; scholarMenu = false })
                        }
                    }
                }
                Box {
                    OutlinedButton(onClick = { catMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedCategory?.name ?: "Category (Optional)")
                    }
                    DropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }) {
                        DropdownMenuItem(text = { Text("None") }, onClick = { selectedCategory = null; catMenu = false })
                        categories.forEach { c ->
                            DropdownMenuItem(text = { Text(c.name) }, onClick = { selectedCategory = c; catMenu = false })
                        }
                    }
                }
                OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it }, label = { Text("Video URL *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { videoPicker.launch(arrayOf("video/*")) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.VideoFile, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Pick / Upload Video File")
                }
                uploadMsg?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = RoyalBlue) }
                OutlinedTextField(value = hdVideoUrl, onValueChange = { hdVideoUrl = it }, label = { Text("HD Quality URL (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sdVideoUrl, onValueChange = { sdVideoUrl = it }, label = { Text("SD Quality URL (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = thumbnailUrl, onValueChange = { thumbnailUrl = it }, label = { Text("Thumbnail URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = { thumbPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Image, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Pick Thumbnail Image")
                }
                OutlinedTextField(
                    value = durationSecondsText,
                    onValueChange = { durationSecondsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Duration (sec)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Featured Video")
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PUBLISHED", "DRAFT", "SCHEDULED").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val scholar = selectedScholar ?: return@Button
                    onSave(
                        initial.copy(
                            title = title,
                            description = description.ifBlank { null },
                            scholarId = scholar.id,
                            scholarName = scholar.name,
                            categoryId = selectedCategory?.id,
                            categoryName = selectedCategory?.name,
                            thumbnailUrl = thumbnailUrl.ifBlank { null },
                            videoUrl = videoUrl,
                            hdVideoUrl = hdVideoUrl.ifBlank { null },
                            sdVideoUrl = sdVideoUrl.ifBlank { null },
                            durationSeconds = durationSecondsText.toLongOrNull() ?: 0L,
                            fileSizeBytes = fileSizeBytes,
                            featured = featured,
                            status = status,
                        )
                    )
                },
                enabled = title.isNotBlank() && videoUrl.isNotBlank() && selectedScholar != null,
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun AdminCategoriesAndPlaylistsScreen(
    categories: List<Category>,
    playlists: List<Playlist>,
    audios: List<AudioItem>,
    onSaveCategory: (Category) -> Unit,
    onDeleteCategory: (Category) -> Unit,
    onSavePlaylist: (Playlist) -> Unit,
    onDeletePlaylist: (String) -> Unit,
) {
    val strings = LocalStrings.current
    var tab by remember { mutableIntStateOf(0) }
    var editingCat by remember { mutableStateOf<Category?>(null) }
    var editingPlaylist by remember { mutableStateOf<Playlist?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text(strings.categories) })
                    FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text(strings.playlists) })
                }
            }

            if (tab == 0) {
                item {
                    Button(
                        onClick = { editingCat = Category() },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    ) {
                        Icon(Icons.Filled.Add, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Create Category")
                    }
                }
                if (categories.isEmpty()) {
                    item { EmptyStateCard(Icons.Filled.Category, strings.noCategoriesAvailable, "Create categories to organize audios, videos, and scholars.") }
                } else {
                    items(categories, key = { it.id }) { cat ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, BorderLight),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.name, fontWeight = FontWeight.Bold)
                                    Text("${cat.status} • Order ${cat.sortOrder}", style = MaterialTheme.typography.labelSmall, color = RoyalBlue)
                                }
                                IconButton(onClick = { editingCat = cat }) { Icon(Icons.Filled.Edit, null) }
                                IconButton(onClick = { onDeleteCategory(cat) }) { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            } else {
                item {
                    Button(
                        onClick = { editingPlaylist = Playlist() },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    ) {
                        Icon(Icons.Filled.PlaylistAdd, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Create Playlist")
                    }
                }
                if (playlists.isEmpty()) {
                    item { EmptyStateCard(Icons.Filled.PlaylistAdd, "No Playlists Yet", "Curate playlists from published audios.") }
                } else {
                    items(playlists, key = { it.id }) { pl ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, BorderLight),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.title, fontWeight = FontWeight.Bold)
                                    Text("${pl.audioIds.size} audios • ${pl.status}", style = MaterialTheme.typography.labelSmall, color = RoyalBlue)
                                }
                                IconButton(onClick = { editingPlaylist = pl }) { Icon(Icons.Filled.Edit, null) }
                                IconButton(onClick = { onDeletePlaylist(pl.id) }) { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    editingCat?.let { init ->
        var name by remember { mutableStateOf(init.name) }
        var desc by remember { mutableStateOf(init.description.orEmpty()) }
        var sort by remember { mutableStateOf(init.sortOrder.toString()) }
        var status by remember { mutableStateOf(init.status) }
        AlertDialog(
            onDismissRequest = { editingCat = null },
            title = { Text(if (init.id.isBlank()) "Create Category" else "Edit Category", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sort, onValueChange = { sort = it.filter { c -> c.isDigit() } }, label = { Text("Sort Order") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("PUBLISHED", "DRAFT").forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCategory(init.copy(name = name, description = desc.ifBlank { null }, sortOrder = sort.toLongOrNull() ?: 0L, status = status))
                        editingCat = null
                    },
                    enabled = name.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingCat = null }) { Text("Cancel") } },
        )
    }

    editingPlaylist?.let { init ->
        var title by remember { mutableStateOf(init.title) }
        var desc by remember { mutableStateOf(init.description.orEmpty()) }
        var status by remember { mutableStateOf(init.status) }
        var selectedIds by remember { mutableStateOf(init.audioIds.toSet()) }
        AlertDialog(
            onDismissRequest = { editingPlaylist = null },
            title = { Text(if (init.id.isBlank()) "Create Playlist" else "Edit Playlist", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Playlist Title *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("PUBLISHED", "DRAFT").forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                    Text("Select Audios", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    if (audios.isEmpty()) {
                        Text("No audios available yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        audios.forEach { a ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = a.id in selectedIds,
                                    onCheckedChange = { checked -> selectedIds = if (checked) selectedIds + a.id else selectedIds - a.id },
                                )
                                Text("${a.title} (${a.scholarName})", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSavePlaylist(init.copy(title = title, description = desc.ifBlank { null }, audioIds = selectedIds.toList(), status = status))
                        editingPlaylist = null
                    },
                    enabled = title.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingPlaylist = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun AdminHomepageManagementScreen(
    banners: List<Banner>,
    announcements: List<Announcement>,
    appSettings: AppSettings,
    onSaveBanner: (Banner) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onSaveAnnouncement: (Announcement) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onSaveSettings: (AppSettings) -> Unit,
) {
    var editingBanner by remember { mutableStateOf<Banner?>(null) }
    var editingAnnouncement by remember { mutableStateOf<Announcement?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(LocalStrings.current.manageHomepage, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }

            // Banners CRUD
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Hero Banners", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Button(onClick = { editingBanner = Banner() }, colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)) {
                        Icon(Icons.Filled.Add, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add Banner")
                    }
                }
            }
            if (banners.isEmpty()) {
                item { EmptyStateCard(Icons.Filled.Image, "No Banners Created", "Add banners to display on the User App home carousel.") }
            } else {
                items(banners, key = { it.id }) { b ->
                    Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, BorderLight)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.title, fontWeight = FontWeight.Bold)
                                b.subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                Text("${b.status} • Order ${b.sortOrder}", style = MaterialTheme.typography.labelSmall, color = RoyalBlue)
                            }
                            IconButton(onClick = { editingBanner = b }) { Icon(Icons.Filled.Edit, null) }
                            IconButton(onClick = { onDeleteBanner(b.id) }) { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }

            // Announcements CRUD
            item {
                HorizontalDivider()
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Announcements", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Button(onClick = { editingAnnouncement = Announcement() }, colors = ButtonDefaults.buttonColors(containerColor = DeepNavy)) {
                        Icon(Icons.Filled.Campaign, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add Notice")
                    }
                }
            }
            if (announcements.isEmpty()) {
                item { EmptyStateCard(Icons.Filled.Campaign, "No Announcements", "Published announcements appear at the top of the User App.") }
            } else {
                items(announcements, key = { it.id }) { ann ->
                    Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, BorderLight)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ann.title, fontWeight = FontWeight.Bold)
                                Text(ann.message, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { editingAnnouncement = ann }) { Icon(Icons.Filled.Edit, null) }
                            IconButton(onClick = { onDeleteAnnouncement(ann.id) }) { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }

            // Section visibility & ordering
            item {
                HorizontalDivider()
                Spacer(Modifier.height(6.dp))
                Text("Home Section Order & Visibility", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                val order = appSettings.featuredSectionOrder
                val hidden = appSettings.hiddenSections.toSet()
                Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, BorderLight)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                        order.forEachIndexed { idx, key ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(key.replace("_", " ").uppercase(), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = {
                                        val mutable = order.toMutableList()
                                        mutable[idx] = mutable[idx - 1].also { mutable[idx - 1] = mutable[idx] }
                                        onSaveSettings(appSettings.copy(featuredSectionOrder = mutable))
                                    },
                                ) { Icon(Icons.Filled.ArrowUpward, "Move Up") }
                                IconButton(
                                    enabled = idx < order.lastIndex,
                                    onClick = {
                                        val mutable = order.toMutableList()
                                        mutable[idx] = mutable[idx + 1].also { mutable[idx + 1] = mutable[idx] }
                                        onSaveSettings(appSettings.copy(featuredSectionOrder = mutable))
                                    },
                                ) { Icon(Icons.Filled.ArrowDownward, "Move Down") }
                                Switch(
                                    checked = key !in hidden,
                                    onCheckedChange = { visible ->
                                        val nextHidden = if (visible) hidden - key else hidden + key
                                        onSaveSettings(appSettings.copy(hiddenSections = nextHidden.toList()))
                                    },
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    editingBanner?.let { init ->
        var title by remember { mutableStateOf(init.title) }
        var sub by remember { mutableStateOf(init.subtitle.orEmpty()) }
        var desc by remember { mutableStateOf(init.description.orEmpty()) }
        var img by remember { mutableStateOf(init.imageUrl.orEmpty()) }
        var cta by remember { mutableStateOf(init.ctaLabel.orEmpty()) }
        var sort by remember { mutableStateOf(init.sortOrder.toString()) }
        var status by remember { mutableStateOf(init.status) }
        AlertDialog(
            onDismissRequest = { editingBanner = null },
            title = { Text(if (init.id.isBlank()) "Add Banner" else "Edit Banner", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Headline *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sub, onValueChange = { sub = it }, label = { Text("Subtitle") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = img, onValueChange = { img = it }, label = { Text("Image URL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cta, onValueChange = { cta = it }, label = { Text("Button Label") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sort, onValueChange = { sort = it.filter { c -> c.isDigit() } }, label = { Text("Order") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("PUBLISHED", "DRAFT").forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveBanner(
                            init.copy(
                                title = title,
                                subtitle = sub.ifBlank { null },
                                description = desc.ifBlank { null },
                                imageUrl = img.ifBlank { null },
                                ctaLabel = cta.ifBlank { null },
                                sortOrder = sort.toLongOrNull() ?: 0L,
                                status = status,
                            )
                        )
                        editingBanner = null
                    },
                    enabled = title.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingBanner = null }) { Text("Cancel") } },
        )
    }

    editingAnnouncement?.let { init ->
        var title by remember { mutableStateOf(init.title) }
        var msg by remember { mutableStateOf(init.message) }
        var status by remember { mutableStateOf(init.status) }
        AlertDialog(
            onDismissRequest = { editingAnnouncement = null },
            title = { Text(if (init.id.isBlank()) "Add Announcement" else "Edit Announcement", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = msg, onValueChange = { msg = it }, label = { Text("Message *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("PUBLISHED", "DRAFT").forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveAnnouncement(init.copy(title = title, message = msg, status = status))
                        editingAnnouncement = null
                    },
                    enabled = title.isNotBlank() && msg.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingAnnouncement = null }) { Text("Cancel") } },
        )
    }
}
