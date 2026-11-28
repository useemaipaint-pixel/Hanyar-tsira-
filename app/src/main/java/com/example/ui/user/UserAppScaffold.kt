package com.example.ui.user

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.firestore.UiState
import com.example.data.model.Scholar
import com.example.data.model.VideoItem
import com.example.i18n.LocalStrings
import com.example.notifications.LocalNotificationHelper
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.IceBlueSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.viewmodel.UserViewModel
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@Composable
fun UserAppScaffold(
    currentUser: FirebaseUser,
    viewModel: UserViewModel,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit,
) {
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
    val downloadBanner by viewModel.downloadStatusBanner.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()

    val scholarsState by viewModel.scholars.collectAsStateWithLifecycle()
    val audiosState by viewModel.audios.collectAsStateWithLifecycle()
    val videosState by viewModel.videos.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categories.collectAsStateWithLifecycle()
    val playlistsState by viewModel.playlists.collectAsStateWithLifecycle()
    val bannersState by viewModel.banners.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcements.collectAsStateWithLifecycle()
    val broadcastNotifsState by viewModel.broadcastNotifications.collectAsStateWithLifecycle()
    val userNotifsState by viewModel.userNotifications.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryItems.collectAsStateWithLifecycle()

    val scholars = (scholarsState as? UiState.Success)?.data.orEmpty()
    val audios = (audiosState as? UiState.Success)?.data.orEmpty()
    val videos = (videosState as? UiState.Success)?.data.orEmpty()
    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val playlists = (playlistsState as? UiState.Success)?.data.orEmpty()
    val banners = (bannersState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val broadcastNotifs = (broadcastNotifsState as? UiState.Success)?.data.orEmpty()
    val userNotifs = (userNotifsState as? UiState.Success)?.data.orEmpty()
    val libraryItems = (libraryState as? UiState.Success)?.data.orEmpty()

    val favoriteAudioIds = remember(libraryItems) {
        libraryItems.filter { it.mediaType == "AUDIO" && it.favorite }.map { it.mediaId }.toSet()
    }
    val unreadCount = remember(userNotifs, broadcastNotifs) {
        userNotifs.count { !it.read } + broadcastNotifs.count { it.targetType == "ALL" }
    }

    var currentTab by remember { mutableStateOf("home") }
    var libraryInitialTab by remember { mutableStateOf("audios") }
    var selectedScholar by remember { mutableStateOf<Scholar?>(null) }
    var selectedVideo by remember { mutableStateOf<VideoItem?>(null) }
    var showFullAudioPlayer by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var seenNotifIds by remember { mutableStateOf<Set<String>?>(null) }

    BackHandler(enabled = currentTab != "home") {
        currentTab = "home"
    }

    LaunchedEffect(userNotifs, preferences.notificationsEnabled, appSettings.notificationsEnabled) {
        val currentIds = userNotifs.map { it.id }.toSet()
        val prev = seenNotifIds
        if (prev == null) {
            seenNotifIds = currentIds
        } else {
            val newlyArrived = userNotifs.filter { it.id !in prev && !it.read }
            if (preferences.notificationsEnabled && appSettings.notificationsEnabled) {
                newlyArrived.forEach { n ->
                    LocalNotificationHelper.showNotification(context, n.id.hashCode(), n.title, n.body)
                }
            }
            seenNotifIds = prev + currentIds
        }
    }

    LaunchedEffect(downloadBanner) {
        downloadBanner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.dismissDownloadBanner()
        }
    }

    // Suspended user gate
    if (userProfile?.status == "SUSPENDED") {
        Surface(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Filled.Block, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(16.dp))
                Text(strings.suspendedTitle, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(strings.suspendedDesc, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(24.dp))
                Button(onClick = onSignOut) { Text(strings.signOut) }
            }
        }
        return
    }

    // Maintenance mode gate (still allows opening Admin Panel so admin can turn maintenance off!)
    if (appSettings.maintenanceMode) {
        Surface(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Filled.Build, null, tint = RoyalBlue, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(16.dp))
                Text(strings.maintenanceModeTitle, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(strings.maintenanceModeDesc, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onOpenAdminPanel,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite),
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.adminControlPanel)
                }
            }
        }
        return
    }

    // Full-screen Video Player overlay
    selectedVideo?.let { video ->
        val resumeMs = libraryItems.firstOrNull { it.mediaId == video.id && it.mediaType == "VIDEO" }?.lastPositionMs ?: 0L
        val isFav = libraryItems.any { it.mediaId == video.id && it.mediaType == "VIDEO" && it.favorite }
        VideoPlayerScreen(
            video = video,
            initialPositionMs = resumeMs,
            isFavorite = isFav,
            onToggleFavorite = { viewModel.toggleFavoriteVideo(video) },
            onSaveProgress = { pos, dur -> viewModel.saveVideoProgress(video, pos, dur) },
            onClose = { selectedVideo = null },
        )
        return
    }

    // Full-screen Audio Player overlay
    if (showFullAudioPlayer && playerState.currentAudio != null) {
        val cur = playerState.currentAudio!!
        FullAudioPlayerScreen(
            playerState = playerState,
            isFavorite = cur.id in favoriteAudioIds,
            onClose = { showFullAudioPlayer = false },
            onTogglePlayPause = { viewModel.playbackManager.togglePlayPause() },
            onSeekTo = { viewModel.playbackManager.seekTo(it) },
            onSeekBy = { viewModel.playbackManager.seekBy(it) },
            onNext = { viewModel.playbackManager.playNext() },
            onPrev = { viewModel.playbackManager.playPrevious() },
            onSpeedChange = { viewModel.playbackManager.setPlaybackSpeed(it) },
            onToggleShuffle = { viewModel.playbackManager.toggleShuffle() },
            onCycleRepeat = { viewModel.playbackManager.cycleRepeatMode() },
            onToggleFavorite = { viewModel.toggleFavoriteAudio(cur) },
            onDownload = { viewModel.downloadAudio(cur) },
            onPlayFromQueue = { viewModel.playAudio(it, playerState.queue) },
        )
        return
    }

    // Scholar Profile Detail overlay
    selectedScholar?.let { scholar ->
        ScholarProfileScreen(
            scholar = scholar,
            audios = audios,
            videos = videos,
            downloads = downloads,
            favoriteAudioIds = favoriteAudioIds,
            onBack = { selectedScholar = null },
            onPlayAudio = { audio, queue -> viewModel.playAudio(audio, queue) },
            onDownloadAudio = { viewModel.downloadAudio(it) },
            onDownloadAll = { viewModel.downloadAllAudios(it) },
            onToggleFavoriteAudio = { viewModel.toggleFavoriteAudio(it) },
            onPlayVideo = { v ->
                viewModel.playbackManager.pauseIfPlaying()
                viewModel.recordVideoStarted(v)
                selectedVideo = v
            },
        )
        return
    }

    val navItems = listOf(
        Triple("home", strings.home, Icons.Filled.Home to Icons.Outlined.Home),
        Triple("library", strings.library, Icons.Filled.LibraryMusic to Icons.Outlined.LibraryMusic),
        Triple("search", strings.search, Icons.Filled.Search to Icons.Outlined.Search),
        Triple("notifications", strings.notifications, Icons.Filled.Notifications to Icons.Outlined.Notifications),
        Triple("settings", strings.settings, Icons.Filled.Settings to Icons.Outlined.Settings),
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(290.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IceBlueSurface)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_hanyar_tsira_logo),
                        contentDescription = strings.appName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(110.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                NavigationDrawerItem(
                    label = { Text(strings.home) },
                    icon = { Icon(Icons.Filled.Home, null) },
                    selected = currentTab == "home",
                    onClick = {
                        currentTab = "home"
                        scope.launch { drawerState.close() }
                    },
                )
                NavigationDrawerItem(
                    label = { Text(strings.scholars) },
                    icon = { Icon(Icons.Filled.People, null) },
                    selected = false,
                    onClick = {
                        libraryInitialTab = "scholars"
                        currentTab = "library"
                        scope.launch { drawerState.close() }
                    },
                )
                NavigationDrawerItem(
                    label = { Text(strings.downloads) },
                    icon = { Icon(Icons.Filled.Download, null) },
                    selected = false,
                    onClick = {
                        libraryInitialTab = "downloads"
                        currentTab = "library"
                        scope.launch { drawerState.close() }
                    },
                )
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                NavigationDrawerItem(
                    label = { Text(strings.adminControlPanel, fontWeight = FontWeight.Bold, color = RoyalBlue) },
                    icon = { Icon(Icons.Filled.AdminPanelSettings, null, tint = RoyalBlue) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onOpenAdminPanel()
                    },
                )
            }
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTabletOrWide = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Box(modifier = Modifier.statusBarsPadding()) {
                        UserHomeTopBar(
                            appName = appSettings.appName,
                            tagline = appSettings.tagline,
                            unreadNotificationsCount = unreadCount,
                            userPhotoUrl = currentUser.photoUrl?.toString(),
                            userDisplayName = currentUser.displayName ?: "User",
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onNotificationsClick = { currentTab = "notifications" },
                            onOpenAdminPanel = onOpenAdminPanel,
                            onOpenSettings = { currentTab = "settings" },
                            onSignOut = onSignOut,
                        )
                    }
                },
                bottomBar = {
                    if (!isTabletOrWide) {
                        Column {
                            if (playerState.currentAudio != null) {
                                MiniAudioPlayerBar(
                                    playerState = playerState,
                                    onTogglePlayPause = { viewModel.playbackManager.togglePlayPause() },
                                    onNext = { viewModel.playbackManager.playNext() },
                                    onPrev = { viewModel.playbackManager.playPrevious() },
                                    onExpand = { showFullAudioPlayer = true },
                                )
                            }
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                navItems.forEach { (key, label, icons) ->
                                    val selected = currentTab == key
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = key },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) icons.first else icons.second,
                                                contentDescription = label,
                                            )
                                        },
                                        label = { Text(label, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = RoyalBlue,
                                            selectedTextColor = RoyalBlue,
                                            indicatorColor = IceBlueSurface,
                                        ),
                                        modifier = Modifier.testTag("user_nav_$key"),
                                    )
                                }
                            }
                        }
                    } else if (playerState.currentAudio != null) {
                        MiniAudioPlayerBar(
                            playerState = playerState,
                            onTogglePlayPause = { viewModel.playbackManager.togglePlayPause() },
                            onNext = { viewModel.playbackManager.playNext() },
                            onPrev = { viewModel.playbackManager.playPrevious() },
                            onExpand = { showFullAudioPlayer = true },
                        )
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (isTabletOrWide) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            navItems.forEach { (key, label, icons) ->
                                val selected = currentTab == key
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = key },
                                    icon = { Icon(if (selected) icons.first else icons.second, label) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (currentTab) {
                            "home" -> UserHomeContent(
                                appSettings = appSettings,
                                isOnline = isOnline,
                                banners = banners,
                                announcements = announcements,
                                scholars = scholars,
                                audios = audios,
                                videos = videos,
                                categories = categories,
                                libraryItems = libraryItems,
                                downloads = downloads,
                                onSearchBarClick = { currentTab = "search" },
                                onQuickNav = { target ->
                                    libraryInitialTab = target
                                    currentTab = "library"
                                },
                                onScholarClick = { selectedScholar = it },
                                onPlayAudio = { a, q -> viewModel.playAudio(a, q) },
                                onDownloadAudio = { viewModel.downloadAudio(it) },
                                onToggleFavoriteAudio = { viewModel.toggleFavoriteAudio(it) },
                                onPlayVideo = { v ->
                                    viewModel.playbackManager.pauseIfPlaying()
                                    viewModel.recordVideoStarted(v)
                                    selectedVideo = v
                                },
                            )
                            "library" -> UserLibraryScreen(
                                initialTab = libraryInitialTab,
                                scholars = scholars,
                                audios = audios,
                                videos = videos,
                                categories = categories,
                                playlists = playlists,
                                libraryItems = libraryItems,
                                downloads = downloads,
                                storageStats = storageStats,
                                onScholarClick = { selectedScholar = it },
                                onPlayAudio = { a, q -> viewModel.playAudio(a, q) },
                                onDownloadAudio = { viewModel.downloadAudio(it) },
                                onDownloadAll = { viewModel.downloadAllAudios(it) },
                                onPauseDownload = { viewModel.pauseDownload(it) },
                                onResumeDownload = { viewModel.resumeDownload(it) },
                                onCancelDownload = { viewModel.cancelDownload(it) },
                                onDeleteDownload = { viewModel.deleteDownload(it) },
                                onToggleFavoriteAudio = { viewModel.toggleFavoriteAudio(it) },
                                onPlayVideo = { v ->
                                    viewModel.playbackManager.pauseIfPlaying()
                                    viewModel.recordVideoStarted(v)
                                    selectedVideo = v
                                },
                            )
                            "search" -> UserSearchScreen(
                                scholars = scholars,
                                audios = audios,
                                videos = videos,
                                categories = categories,
                                downloads = downloads,
                                favoriteAudioIds = favoriteAudioIds,
                                onScholarClick = { selectedScholar = it },
                                onPlayAudio = { a, q -> viewModel.playAudio(a, q) },
                                onDownloadAudio = { viewModel.downloadAudio(it) },
                                onToggleFavoriteAudio = { viewModel.toggleFavoriteAudio(it) },
                                onPlayVideo = { v ->
                                    viewModel.playbackManager.pauseIfPlaying()
                                    viewModel.recordVideoStarted(v)
                                    selectedVideo = v
                                },
                            )
                            "notifications" -> UserNotificationsScreen(
                                userNotifications = userNotifs,
                                broadcastNotifications = broadcastNotifs,
                                onMarkRead = { viewModel.markNotificationRead(it) },
                            )
                            "settings" -> UserSettingsScreen(
                                displayName = currentUser.displayName ?: "User",
                                email = currentUser.email,
                                photoUrl = currentUser.photoUrl?.toString(),
                                preferences = preferences,
                                appSettings = appSettings,
                                storageStats = storageStats,
                                onLanguageChange = { viewModel.setLanguage(it) },
                                onThemeModeChange = { viewModel.setThemeMode(it) },
                                onSpeedChange = { viewModel.setDefaultPlaybackSpeed(it) },
                                onWifiOnlyChange = { viewModel.setWifiOnlyDownloads(it) },
                                onNotificationsChange = { viewModel.setNotificationsEnabled(it) },
                                onClearCache = { viewModel.clearCache() },
                                onClearHistory = { viewModel.clearHistory() },
                                onOpenAdminPanel = onOpenAdminPanel,
                                onSignOut = onSignOut,
                            )
                        }
                    }
                }
            }
        }
    }
}
