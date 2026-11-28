package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Web
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.firestore.UiState
import com.example.data.model.AdminRole
import com.example.i18n.LocalStrings
import com.example.ui.theme.IceBlueSurface
import com.example.ui.theme.NavyHeader
import com.example.ui.theme.RoyalBlue
import com.example.viewmodel.AdminViewModel
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@Composable
fun AdminAppScaffold(
    currentUser: FirebaseUser,
    viewModel: AdminViewModel,
    onSwitchToUserApp: () -> Unit,
) {
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val bootstrapState by viewModel.bootstrap.collectAsStateWithLifecycle()
    val myAdminState by viewModel.myAdminAccount.collectAsStateWithLifecycle()
    val unlocked by viewModel.adminUnlocked.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val feedback by viewModel.actionFeedback.collectAsStateWithLifecycle()

    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    if (!unlocked) {
        AdminAuthGateScreen(
            currentUser = currentUser,
            bootstrapState = bootstrapState,
            myAdminState = myAdminState,
            authError = authError,
            onClaimSuperAdmin = { pass, confirm -> viewModel.claimInitialSuperAdmin(pass, confirm) },
            onUnlock = { pass, acc -> viewModel.unlockWithPasscode(pass, acc) },
            onBackToUserApp = onSwitchToUserApp,
        )
        return
    }

    val myAdmin = (myAdminState as? UiState.Success)?.data
    val myRole = myAdmin?.parsedRole() ?: AdminRole.MODERATOR
    val canEditContent = myRole == AdminRole.SUPER_ADMIN || myRole == AdminRole.CONTENT_MANAGER
    val canModerateUsers = myRole == AdminRole.SUPER_ADMIN || myRole == AdminRole.MODERATOR
    val canSendNotifications = myRole == AdminRole.SUPER_ADMIN || myRole == AdminRole.NOTIFICATION_MANAGER

    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val scholars by viewModel.scholars.collectAsStateWithLifecycle()
    val audios by viewModel.audios.collectAsStateWithLifecycle()
    val videos by viewModel.videos.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val banners by viewModel.banners.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val admins by viewModel.admins.collectAsStateWithLifecycle()
    val analyticsEvents by viewModel.analyticsEvents.collectAsStateWithLifecycle()
    val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()

    var currentSection by remember { mutableStateOf("dashboard") }

    BackHandler(enabled = currentSection != "dashboard") {
        currentSection = "dashboard"
    }

    // Bottom Navigation matches Admin Reference Design Image 1 (5 tabs)
    val bottomItems = listOf(
        Triple("dashboard", strings.adminDashboard, Icons.Filled.Home to Icons.Outlined.Home),
        Triple("users", strings.users, Icons.Filled.People to Icons.Outlined.People),
        Triple("analytics", strings.analytics, Icons.Filled.BarChart to Icons.Outlined.BarChart),
        Triple("notifications", strings.notifications, Icons.Filled.Notifications to Icons.Outlined.Notifications),
        Triple("settings", strings.settings, Icons.Filled.Settings to Icons.Outlined.Settings),
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(290.dp)) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                ) {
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
                            modifier = Modifier.size(100.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${myAdmin?.displayName ?: "Admin"} • ${myRole.label}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = NavyHeader,
                        )
                    }
                    Spacer(Modifier.height(6.dp))

                    val drawerDestinations = buildList {
                        add(Triple("dashboard", strings.adminDashboard, Icons.Filled.Home))
                        if (canEditContent) {
                            add(Triple("scholars", strings.manageScholars, Icons.Filled.School))
                            add(Triple("audios", strings.manageAudios, Icons.Filled.Headphones))
                            add(Triple("videos", strings.manageVideos, Icons.Filled.Videocam))
                            add(Triple("categories", strings.manageCategories, Icons.Filled.Category))
                            add(Triple("playlists", strings.managePlaylists, Icons.Filled.PlaylistPlay))
                            add(Triple("homepage", strings.manageHomepage, Icons.Filled.Web))
                        }
                        add(Triple("users", strings.users, Icons.Filled.People))
                        add(Triple("analytics", strings.analytics, Icons.Filled.BarChart))
                        if (canSendNotifications) {
                            add(Triple("notifications", strings.notifications, Icons.Filled.Notifications))
                        }
                        add(Triple("settings", if (myRole == AdminRole.SUPER_ADMIN) "${strings.appSettings} & Roles" else strings.appSettings, Icons.Filled.Settings))
                    }

                    drawerDestinations.forEach { (key, label, icon) ->
                        val effectiveKey = if (key == "playlists") "categories" else key
                        NavigationDrawerItem(
                            label = { Text(label) },
                            icon = { Icon(icon, null) },
                            selected = currentSection == effectiveKey && (key != "playlists"),
                            onClick = {
                                currentSection = effectiveKey
                                scope.launch { drawerState.close() }
                            },
                        )
                    }

                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        label = { Text(strings.switchToUserApp, color = RoyalBlue, fontWeight = FontWeight.Bold) },
                        icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, null, tint = RoyalBlue) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onSwitchToUserApp()
                        },
                    )
                    NavigationDrawerItem(
                        label = { Text("Lock Admin Session") },
                        icon = { Icon(Icons.Filled.AdminPanelSettings, null) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            viewModel.lockAdminPanel()
                        },
                    )
                }
            }
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTablet = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Box(
                        modifier = Modifier
                            .background(NavyHeader)
                            .statusBarsPadding(),
                    ) {
                        AdminTopBar(
                            adminAccount = myAdmin,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onSwitchToUserApp = onSwitchToUserApp,
                            onLockAdmin = { viewModel.lockAdminPanel() },
                        )
                    }
                },
                bottomBar = {
                    if (!isTablet) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            bottomItems.forEach { (key, label, icons) ->
                                val selected = currentSection == key
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentSection = key },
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
                                    modifier = Modifier.testTag("admin_nav_$key"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    if (isTablet) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            bottomItems.forEach { (key, label, icons) ->
                                val selected = currentSection == key
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentSection = key },
                                    icon = { Icon(if (selected) icons.first else icons.second, label) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (currentSection) {
                            "dashboard" -> AdminDashboardContent(
                                adminAccount = myAdmin,
                                stats = stats,
                                users = users,
                                analyticsEvents = analyticsEvents,
                                activityLogs = activityLogs,
                                onNavigate = { currentSection = it },
                            )
                            "scholars" -> AdminScholarsScreen(
                                scholars = scholars,
                                categories = categories,
                                onSaveScholar = { viewModel.saveScholar(it) },
                                onDeleteScholar = { viewModel.deleteScholar(it) },
                            )
                            "audios" -> AdminAudiosScreen(
                                audios = audios,
                                scholars = scholars,
                                categories = categories,
                                onSaveAudio = { viewModel.saveAudio(it) },
                                onDeleteAudio = { viewModel.deleteAudio(it) },
                            )
                            "videos" -> AdminVideosScreen(
                                videos = videos,
                                scholars = scholars,
                                categories = categories,
                                onSaveVideo = { viewModel.saveVideo(it) },
                                onDeleteVideo = { viewModel.deleteVideo(it) },
                            )
                            "categories" -> AdminCategoriesAndPlaylistsScreen(
                                categories = categories,
                                playlists = playlists,
                                audios = audios,
                                onSaveCategory = { viewModel.saveCategory(it) },
                                onDeleteCategory = { viewModel.deleteCategory(it) },
                                onSavePlaylist = { viewModel.savePlaylist(it) },
                                onDeletePlaylist = { viewModel.deletePlaylist(it) },
                            )
                            "homepage" -> AdminHomepageManagementScreen(
                                banners = banners,
                                announcements = announcements,
                                appSettings = appSettings,
                                onSaveBanner = { viewModel.saveBanner(it) },
                                onDeleteBanner = { viewModel.deleteBanner(it) },
                                onSaveAnnouncement = { viewModel.saveAnnouncement(it) },
                                onDeleteAnnouncement = { viewModel.deleteAnnouncement(it) },
                                onSaveSettings = { viewModel.saveAppSettings(it) },
                            )
                            "users" -> AdminUsersScreen(
                                users = users,
                                canModerate = canModerateUsers,
                                onSetUserStatus = { id, status -> viewModel.setUserStatus(id, status) },
                                onDeleteUser = { viewModel.deleteUser(it) },
                            )
                            "analytics" -> AdminAnalyticsScreen(
                                stats = stats,
                                scholars = scholars,
                                audios = audios,
                                videos = videos,
                                users = users,
                                analyticsEvents = analyticsEvents,
                            )
                            "notifications" -> AdminNotificationsScreen(
                                notifications = notifications,
                                users = users,
                                onSendNotification = { title, body, type, targetType, targetUid, refId, sched ->
                                    viewModel.sendNotification(title, body, type, targetType, targetUid, refId, sched)
                                },
                            )
                            "settings" -> AdminSettingsAndRolesScreen(
                                settings = appSettings,
                                myAccount = myAdmin,
                                admins = admins,
                                onSaveSettings = { viewModel.saveAppSettings(it) },
                                onChangeOwnPasscode = { p, c -> viewModel.changeOwnPasscode(p, c) },
                                onSaveSubAdmin = { uid, email, name, role, active, pass, isNew ->
                                    viewModel.saveSubAdmin(uid, email, name, role, active, pass, isNew)
                                },
                                onDeleteSubAdmin = { viewModel.deleteSubAdmin(it) },
                            )
                        }
                    }
                }
            }
        }
    }
}
