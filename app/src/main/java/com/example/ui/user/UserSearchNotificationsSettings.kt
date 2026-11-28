package com.example.ui.user

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DownloadedAudioEntity
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.data.model.AppSettings
import com.example.data.model.AudioItem
import com.example.data.model.Category
import com.example.data.model.NotificationItem
import com.example.data.model.Scholar
import com.example.data.model.UserNotification
import com.example.data.model.VideoItem
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.media.StorageStats
import com.example.media.formatBytes
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LanguagePickerDialog
import com.example.ui.components.UserAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.IceBlueSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue

@Composable
fun UserSearchScreen(
    scholars: List<Scholar>,
    audios: List<AudioItem>,
    videos: List<VideoItem>,
    categories: List<Category>,
    downloads: List<DownloadedAudioEntity>,
    favoriteAudioIds: Set<String>,
    onScholarClick: (Scholar) -> Unit,
    onPlayAudio: (AudioItem, List<AudioItem>) -> Unit,
    onDownloadAudio: (AudioItem) -> Unit,
    onToggleFavoriteAudio: (AudioItem) -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
) {
    val strings = LocalStrings.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }
    val downloadedMap = remember(downloads) { downloads.associateBy { it.audioId } }

    val matchedScholars = remember(query, scholars) {
        if (query.isBlank()) scholars else scholars.filter {
            it.name.contains(query, ignoreCase = true) || it.bio.contains(query, ignoreCase = true)
        }
    }
    val matchedAudios = remember(query, audios) {
        if (query.isBlank()) audios else audios.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.scholarName.contains(query, ignoreCase = true) ||
                (it.categoryName?.contains(query, ignoreCase = true) == true)
        }
    }
    val matchedVideos = remember(query, videos) {
        if (query.isBlank()) videos else videos.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.scholarName.contains(query, ignoreCase = true) ||
                (it.categoryName?.contains(query, ignoreCase = true) == true)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 960.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Filled.Search, null, tint = RoyalBlue) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, strings.cancel)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().testTag("search_input_field"),
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val filters = listOf(
                        "ALL" to strings.seeAll,
                        "SCHOLARS" to strings.scholars,
                        "AUDIOS" to strings.audios,
                        "VIDEOS" to strings.videos,
                    )
                    items(filters) { (key, label) ->
                        FilterChip(
                            selected = filter == key,
                            onClick = { filter = key },
                            label = { Text(label) },
                        )
                    }
                }
            }

            val showScholars = (filter == "ALL" || filter == "SCHOLARS") && matchedScholars.isNotEmpty()
            val showAudios = (filter == "ALL" || filter == "AUDIOS") && matchedAudios.isNotEmpty()
            val showVideos = (filter == "ALL" || filter == "VIDEOS") && matchedVideos.isNotEmpty()

            if (!showScholars && !showAudios && !showVideos) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Search,
                        title = if (scholars.isEmpty() && audios.isEmpty() && videos.isEmpty()) strings.noAudiosAvailable else strings.noSearchResults,
                    )
                }
            } else {
                if (showScholars) {
                    item { Text(strings.scholars, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(matchedScholars, key = { it.id }) { scholar ->
                                ScholarFeaturedCard(scholar = scholar, onClick = { onScholarClick(scholar) })
                            }
                        }
                    }
                }
                if (showAudios) {
                    item { Text(strings.audios, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    items(matchedAudios, key = { it.id }) { audio ->
                        AudioCardRow(
                            audio = audio,
                            downloadState = downloadedMap[audio.id],
                            isFavorite = audio.id in favoriteAudioIds,
                            onPlay = { onPlayAudio(audio, matchedAudios) },
                            onDownload = { onDownloadAudio(audio) },
                            onToggleFavorite = { onToggleFavoriteAudio(audio) },
                            onShare = {},
                        )
                    }
                }
                if (showVideos) {
                    item { Text(strings.videos, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    items(matchedVideos, key = { it.id }) { video ->
                        VideoCardRow(video = video, onWatch = { onPlayVideo(video) })
                    }
                }
            }
        }
    }
}

@Composable
fun UserNotificationsScreen(
    userNotifications: List<UserNotification>,
    broadcastNotifications: List<NotificationItem>,
    onMarkRead: (String) -> Unit,
) {
    val strings = LocalStrings.current
    val allEmpty = userNotifications.isEmpty() && broadcastNotifications.isEmpty()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 960.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(strings.notifications, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            if (allEmpty) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.NotificationsNone,
                        title = strings.noNotificationsYet,
                        subtitle = strings.emptyAdminHint,
                    )
                }
            } else {
                items(userNotifications, key = { "u_${it.id}" }) { notif ->
                    Card(
                        onClick = { if (!notif.read) onMarkRead(notif.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (notif.read) MaterialTheme.colorScheme.surface else IceBlueSurface
                        ),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Filled.Notifications, null, tint = RoyalBlue)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(2.dp))
                                Text(notif.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                items(broadcastNotifications.filter { it.targetType == "ALL" }, key = { "b_${it.id}" }) { notif ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Filled.Notifications, null, tint = RoyalBlue)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(2.dp))
                                Text(notif.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserSettingsScreen(
    displayName: String,
    email: String?,
    photoUrl: String?,
    preferences: UserPreferences,
    appSettings: AppSettings,
    storageStats: StorageStats,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit,
) {
    val strings = LocalStrings.current
    var showLanguageDialog by remember { mutableStateOf(false) }
    var infoDialogContent by remember { mutableStateOf<Pair<String, String>?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> onNotificationsChange(granted) }
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 960.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        UserAvatar(photoUrl = photoUrl, displayName = displayName, size = 56.dp, showOnlineDot = true)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (!email.isNullOrBlank()) {
                                Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            if (!feedbackMessage.isNullOrBlank()) {
                item {
                    Surface(color = IceBlueSurface, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(feedbackMessage!!, style = MaterialTheme.typography.labelMedium, color = DeepNavy, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Language
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { showLanguageDialog = true }.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Language, null, tint = RoyalBlue)
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.language, style = MaterialTheme.typography.titleSmall)
                                Text(preferences.language.nativeName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider()

                        // Theme Mode
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.DarkMode, null, tint = RoyalBlue)
                                Spacer(Modifier.width(14.dp))
                                Text(strings.appearance, style = MaterialTheme.typography.titleSmall)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = preferences.themeMode == ThemeMode.LIGHT,
                                    onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                                    label = { Text(strings.lightMode) },
                                )
                                FilterChip(
                                    selected = preferences.themeMode == ThemeMode.DARK,
                                    onClick = { onThemeModeChange(ThemeMode.DARK) },
                                    label = { Text(strings.darkMode) },
                                )
                                FilterChip(
                                    selected = preferences.themeMode == ThemeMode.SYSTEM,
                                    onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                                    label = { Text(strings.systemDefault) },
                                )
                            }
                        }
                        HorizontalDivider()

                        // Playback Speed
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Speed, null, tint = RoyalBlue)
                                Spacer(Modifier.width(14.dp))
                                Text(strings.defaultPlaybackSpeed, style = MaterialTheme.typography.titleSmall)
                            }
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { spd ->
                                    FilterChip(
                                        selected = preferences.defaultPlaybackSpeed == spd,
                                        onClick = { onSpeedChange(spd) },
                                        label = { Text("${spd}x") },
                                    )
                                }
                            }
                        }
                        HorizontalDivider()

                        // Notifications toggle
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Notifications, null, tint = RoyalBlue)
                            Spacer(Modifier.width(14.dp))
                            Text(strings.enableNotifications, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Switch(
                                checked = preferences.notificationsEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onNotificationsChange(enabled)
                                    }
                                },
                            )
                        }
                        HorizontalDivider()

                        // Wi-Fi Only Downloads
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Wifi, null, tint = RoyalBlue)
                            Spacer(Modifier.width(14.dp))
                            Text(strings.downloadOverWifiOnly, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Switch(
                                checked = preferences.wifiOnlyDownloads,
                                onCheckedChange = onWifiOnlyChange,
                            )
                        }
                        HorizontalDivider()

                        // Storage & Clear Cache
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                onClearCache()
                                feedbackMessage = strings.cacheCleared
                            }.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Storage, null, tint = RoyalBlue)
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.clearCache, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${strings.downloads}: ${formatBytes(storageStats.downloadedBytes)} • Cache: ${formatBytes(storageStats.cacheBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(Icons.Filled.CleaningServices, null, tint = RoyalBlue)
                        }
                        HorizontalDivider()

                        // Clear History
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                onClearHistory()
                                feedbackMessage = "${strings.listeningHistory} cleared"
                            }.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.History, null, tint = RoyalBlue)
                            Spacer(Modifier.width(14.dp))
                            Text(strings.clearHistory, style = MaterialTheme.typography.titleSmall)
                        }
                        HorizontalDivider()

                        // Privacy Policy & Terms
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                infoDialogContent = strings.privacyPolicy to (appSettings.privacyPolicy?.ifBlank { null }
                                    ?: "Hanyar Tsira collects only your Google account display info for authentication and your listening/download preferences.")
                            }.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.PrivacyTip, null, tint = RoyalBlue)
                            Spacer(Modifier.width(14.dp))
                            Text(strings.privacyPolicy, style = MaterialTheme.typography.titleSmall)
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                infoDialogContent = strings.termsAndConditions to (appSettings.termsAndConditions?.ifBlank { null }
                                    ?: "Audio and video lectures on Hanyar Tsira are provided for authentic Islamic education and personal listening.")
                            }.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Description, null, tint = RoyalBlue)
                            Spacer(Modifier.width(14.dp))
                            Text(strings.termsAndConditions, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onOpenAdminPanel,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("open_admin_panel_button"),
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.adminControlPanel, fontWeight = FontWeight.Bold)
                }
            }

            item {
                Button(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
                ) {
                    Icon(Icons.Filled.Logout, null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOut, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            currentLanguage = preferences.language,
            supportedCodes = appSettings.supportedLanguages,
            onSelect = onLanguageChange,
            onDismiss = { showLanguageDialog = false },
        )
    }

    infoDialogContent?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { infoDialogContent = null },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = { Text(body) },
            confirmButton = {
                TextButton(onClick = { infoDialogContent = null }) { Text(strings.close) }
            },
        )
    }
}
