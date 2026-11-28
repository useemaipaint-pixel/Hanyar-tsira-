package com.example.ui.user

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadStatus
import com.example.data.local.DownloadedAudioEntity
import com.example.data.model.Announcement
import com.example.data.model.AppSettings
import com.example.data.model.AudioItem
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.Scholar
import com.example.data.model.UserLibraryItem
import com.example.data.model.VideoItem
import com.example.i18n.LocalStrings
import com.example.media.formatDurationMs
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.UserAvatar
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.IceBlueSurface
import com.example.ui.theme.LightBlueChip
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue

@Composable
fun UserHomeTopBar(
    appName: String,
    tagline: String,
    unreadNotificationsCount: Int,
    userPhotoUrl: String?,
    userDisplayName: String,
    onMenuClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
) {
    var profileMenuExpanded by remember { mutableStateOf(false) }
    val strings = LocalStrings.current

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onMenuClick,
                modifier = Modifier.testTag("user_menu_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = "Menu",
                    tint = DeepNavy,
                )
            }

            Image(
                painter = painterResource(id = R.drawable.ic_hanyar_tsira_emblem),
                contentDescription = appName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(44.dp),
            )

            Spacer(Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appName.ifBlank { strings.appName },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp,
                    ),
                    color = RoyalBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "...${tagline.ifBlank { strings.tagline }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onNotificationsClick,
                modifier = Modifier.testTag("user_notifications_bell"),
            ) {
                BadgedBox(
                    badge = {
                        if (unreadNotificationsCount > 0) {
                            Badge(containerColor = MaterialTheme.colorScheme.error) {
                                Text(
                                    text = unreadNotificationsCount.coerceAtMost(99).toString(),
                                    color = PureWhite,
                                    fontSize = 10.sp,
                                )
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = strings.notifications,
                        tint = RoyalBlue,
                    )
                }
            }

            Box {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { profileMenuExpanded = true }
                        .padding(start = 4.dp, end = 2.dp, top = 4.dp, bottom = 4.dp)
                        .testTag("user_profile_dropdown"),
                ) {
                    UserAvatar(photoUrl = userPhotoUrl, displayName = userDisplayName, size = 36.dp)
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }

                DropdownMenu(
                    expanded = profileMenuExpanded,
                    onDismissRequest = { profileMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(userDisplayName, fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Filled.Person, null) },
                        onClick = {
                            profileMenuExpanded = false
                            onOpenSettings()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(strings.adminControlPanel) },
                        leadingIcon = { Icon(Icons.Filled.AdminPanelSettings, null, tint = RoyalBlue) },
                        onClick = {
                            profileMenuExpanded = false
                            onOpenAdminPanel()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(strings.signOut, color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Outlined.Logout, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = {
                            profileMenuExpanded = false
                            onSignOut()
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun UserHomeContent(
    appSettings: AppSettings,
    isOnline: Boolean,
    banners: List<Banner>,
    announcements: List<Announcement>,
    scholars: List<Scholar>,
    audios: List<AudioItem>,
    videos: List<VideoItem>,
    categories: List<Category>,
    libraryItems: List<UserLibraryItem>,
    downloads: List<DownloadedAudioEntity>,
    onSearchBarClick: () -> Unit,
    onQuickNav: (String) -> Unit,
    onScholarClick: (Scholar) -> Unit,
    onPlayAudio: (AudioItem, List<AudioItem>) -> Unit,
    onDownloadAudio: (AudioItem) -> Unit,
    onToggleFavoriteAudio: (AudioItem) -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val hidden = appSettings.hiddenSections.toSet()
    val orderedSections = appSettings.featuredSectionOrder.ifEmpty {
        listOf("banners", "quick_strip", "scholars", "audios", "videos", "categories", "recent", "continue", "downloads")
    }
    val downloadedMap = remember(downloads) { downloads.associateBy { it.audioId } }
    val favAudioIds = remember(libraryItems) {
        libraryItems.filter { it.mediaType == "AUDIO" && it.favorite }.map { it.mediaId }.toSet()
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Search Pill Bar (matches Image 3)
            item(key = "search_bar") {
                Surface(
                    onClick = onSearchBarClick,
                    shape = RoundedCornerShape(50),
                    color = IceBlueSurface,
                    border = BorderStroke(1.dp, LightBlueChip),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("home_search_bar"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 16.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = RoyalBlue,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(RoyalBlue),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = strings.search,
                                tint = PureWhite,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            if (!isOnline) {
                item(key = "offline_banner") {
                    Surface(
                        color = AmberSoft,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.CloudOff, null, tint = DeepNavy, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.offlineModeBanner,
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepNavy,
                            )
                        }
                    }
                }
            }

            if (announcements.isNotEmpty()) {
                item(key = "announcements") {
                    val topAnnouncement = announcements.first()
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = IceBlueSurface),
                        border = BorderStroke(1.dp, LightBlueChip),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Campaign, null, tint = RoyalBlue, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(topAnnouncement.title, style = MaterialTheme.typography.titleSmall, color = DeepNavy)
                                Text(topAnnouncement.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            orderedSections.forEach { sectionKey ->
                if (sectionKey in hidden) return@forEach
                when (sectionKey) {
                    "banners" -> item(key = "sec_banners") {
                        HeroBannerCarousel(
                            banners = banners,
                            appName = appSettings.appName,
                            onExploreClick = { onQuickNav("audios") },
                        )
                    }

                    "quick_strip" -> item(key = "sec_quick_strip") {
                        QuickCategoryStrip(onQuickNav = onQuickNav)
                    }

                    "scholars" -> item(key = "sec_scholars") {
                        val featured = scholars.filter { it.featured }.ifEmpty { scholars }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(
                                icon = Icons.Filled.Star,
                                title = strings.featuredScholars,
                                onSeeAll = { onQuickNav("scholars") },
                            )
                            if (featured.isEmpty()) {
                                EmptyStateCard(
                                    icon = Icons.Filled.People,
                                    title = strings.noScholarsAvailable,
                                    subtitle = strings.emptyAdminHint,
                                )
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(featured.take(10), key = { it.id }) { scholar ->
                                        ScholarFeaturedCard(scholar = scholar, onClick = { onScholarClick(scholar) })
                                    }
                                }
                            }
                        }
                    }

                    "audios" -> item(key = "sec_audios") {
                        val featured = audios.filter { it.featured }.ifEmpty { audios }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(
                                icon = Icons.Filled.Headphones,
                                title = strings.featuredAudios,
                                onSeeAll = { onQuickNav("audios") },
                            )
                            if (featured.isEmpty()) {
                                EmptyStateCard(
                                    icon = Icons.Filled.Headphones,
                                    title = strings.noAudiosAvailable,
                                    subtitle = strings.emptyAdminHint,
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    featured.take(5).forEach { audio ->
                                        AudioCardRow(
                                            audio = audio,
                                            downloadState = downloadedMap[audio.id],
                                            isFavorite = audio.id in favAudioIds,
                                            onPlay = { onPlayAudio(audio, featured) },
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
                        }
                    }

                    "videos" -> item(key = "sec_videos") {
                        val featured = videos.filter { it.featured }.ifEmpty { videos }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(
                                icon = Icons.Filled.Videocam,
                                title = strings.featuredVideos,
                                onSeeAll = { onQuickNav("videos") },
                            )
                            if (featured.isEmpty()) {
                                EmptyStateCard(
                                    icon = Icons.Filled.Videocam,
                                    title = strings.noVideosAvailable,
                                    subtitle = strings.emptyAdminHint,
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    featured.take(4).forEach { video ->
                                        VideoCardRow(
                                            video = video,
                                            onWatch = { onPlayVideo(video) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "categories" -> item(key = "sec_categories") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(
                                icon = Icons.Filled.GridView,
                                title = strings.categories,
                                onSeeAll = { onQuickNav("categories") },
                            )
                            if (categories.isEmpty()) {
                                EmptyStateCard(
                                    icon = Icons.Filled.GridView,
                                    title = strings.noCategoriesAvailable,
                                    subtitle = strings.emptyAdminHint,
                                )
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(categories, key = { it.id }) { cat ->
                                        Surface(
                                            onClick = { onQuickNav("categories") },
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        ) {
                                            Text(
                                                text = cat.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = DeepNavy,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "continue" -> {
                        val inProgress = libraryItems.filter { it.lastPositionMs > 0L && it.mediaType == "AUDIO" }
                        if (inProgress.isNotEmpty()) {
                            item(key = "sec_continue") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SectionHeader(
                                        icon = Icons.Filled.AccessTime,
                                        title = strings.continueListening,
                                        onSeeAll = { onQuickNav("history") },
                                    )
                                    inProgress.take(3).forEach { item ->
                                        val matched = audios.firstOrNull { it.id == item.mediaId }
                                        if (matched != null) {
                                            AudioCardRow(
                                                audio = matched,
                                                downloadState = downloadedMap[matched.id],
                                                isFavorite = item.favorite,
                                                onPlay = { onPlayAudio(matched, audios) },
                                                onDownload = { onDownloadAudio(matched) },
                                                onToggleFavorite = { onToggleFavoriteAudio(matched) },
                                                onShare = {},
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "recent" -> {
                        if (audios.isNotEmpty()) {
                            item(key = "sec_recent") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SectionHeader(
                                        icon = Icons.Filled.Headphones,
                                        title = strings.recentlyAdded,
                                        onSeeAll = { onQuickNav("audios") },
                                    )
                                    audios.take(3).forEach { audio ->
                                        AudioCardRow(
                                            audio = audio,
                                            downloadState = downloadedMap[audio.id],
                                            isFavorite = audio.id in favAudioIds,
                                            onPlay = { onPlayAudio(audio, audios) },
                                            onDownload = { onDownloadAudio(audio) },
                                            onToggleFavorite = { onToggleFavoriteAudio(audio) },
                                            onShare = {},
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "downloads" -> {
                        val completedDownloads = downloads.filter { it.status == DownloadStatus.COMPLETED.name }
                        item(key = "sec_downloads") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    icon = Icons.Filled.Download,
                                    title = strings.downloads,
                                    onSeeAll = { onQuickNav("downloads") },
                                )
                                if (completedDownloads.isEmpty()) {
                                    EmptyStateCard(
                                        icon = Icons.Filled.Download,
                                        title = strings.noDownloadsYet,
                                    )
                                } else {
                                    completedDownloads.take(2).forEach { dl ->
                                        Card(
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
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
                                                    }
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(Icons.Filled.DownloadDone, null, tint = EmeraldAccent)
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(dl.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(dl.scholarName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Icon(Icons.Filled.PlayArrow, strings.play, tint = RoyalBlue)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBannerCarousel(
    banners: List<Banner>,
    appName: String,
    onExploreClick: () -> Unit,
) {
    val strings = LocalStrings.current
    val slideCount = banners.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(pageCount = { slideCount })

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val banner = banners.getOrNull(page)
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(PureWhite, IceBlueSurface, LightBlueChip)
                            )
                        )
                        .padding(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1.25f)) {
                            Text(
                                text = banner?.title ?: appName.ifBlank { strings.appName },
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepNavy,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = banner?.subtitle?.ifBlank { strings.listenWatchLearn } ?: strings.listenWatchLearn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = RoyalBlue,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = banner?.description?.ifBlank { strings.heroSubtitle } ?: strings.heroSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = DeepNavy.copy(alpha = 0.8f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = onExploreClick,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("hero_explore_button"),
                            ) {
                                Text(
                                    text = banner?.ctaLabel?.ifBlank { strings.startExploring } ?: strings.startExploring,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        if (!banner?.imageUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = banner!!.imageUrl,
                                contentDescription = banner.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(RoundedCornerShape(18.dp)),
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.ic_hanyar_tsira_emblem),
                                contentDescription = strings.appName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(110.dp),
                            )
                        }
                    }
                }
            }
        }

        if (slideCount > 1) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(slideCount) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .size(if (active) 9.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (active) RoyalBlue else LightBlueChip)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickCategoryStrip(onQuickNav: (String) -> Unit) {
    val strings = LocalStrings.current
    val items = listOf(
        Triple("audios", strings.audios, Icons.Filled.Headphones),
        Triple("videos", strings.videos, Icons.Filled.Videocam),
        Triple("scholars", strings.scholars, Icons.Filled.People),
        Triple("categories", strings.categories, Icons.Filled.GridView),
        Triple("downloads", strings.downloads, Icons.Filled.Download),
    )

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            items.forEach { (key, label, icon) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onQuickNav(key) }
                        .padding(vertical = 4.dp)
                        .testTag("quick_nav_$key"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(IceBlueSurface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, label, tint = RoyalBlue, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun ScholarFeaturedCard(
    scholar: Scholar,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .width(126.dp)
            .testTag("scholar_card_${scholar.id}"),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(modifier = Modifier.size(96.dp)) {
                if (!scholar.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = scholar.photoUrl,
                        contentDescription = scholar.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(IceBlueSurface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Person, scholar.name, tint = RoyalBlue, modifier = Modifier.size(42.dp))
                    }
                }
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Verified Scholar",
                    tint = RoyalBlue,
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.BottomEnd)
                        .background(PureWhite, CircleShape),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = scholar.name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2,
            )
        }
    }
}

@Composable
fun AudioCardRow(
    audio: AudioItem,
    downloadState: DownloadedAudioEntity?,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
) {
    val strings = LocalStrings.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audio_card_${audio.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPlay)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!audio.coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = audio.coverUrl,
                    contentDescription = audio.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 92.dp, height = 74.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 92.dp, height = 74.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(IceBlueSurface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Headphones, audio.title, tint = RoyalBlue, modifier = Modifier.size(30.dp))
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = audio.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Person, null, tint = RoyalBlue, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = audio.scholarName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!audio.categoryName.isNullOrBlank()) {
                        Surface(
                            color = IceBlueSurface,
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = audio.categoryName,
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalBlue,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AccessTime, null, tint = RoyalBlue, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = formatDurationMs(audio.durationSeconds * 1000L),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    onClick = onPlay,
                    shape = CircleShape,
                    color = DeepNavy,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.PlayArrow, strings.play, tint = PureWhite)
                    }
                }
                Row {
                    IconButton(onClick = onDownload, modifier = Modifier.size(32.dp)) {
                        val isDone = downloadState?.status == DownloadStatus.COMPLETED.name
                        Icon(
                            imageVector = if (isDone) Icons.Filled.DownloadDone else Icons.Filled.Download,
                            contentDescription = strings.download,
                            tint = if (isDone) EmeraldAccent else RoyalBlue,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = strings.favorites,
                            tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = strings.share,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VideoCardRow(
    video: VideoItem,
    onWatch: () -> Unit,
) {
    val strings = LocalStrings.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_card_${video.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onWatch)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 104.dp, height = 74.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(IceBlueSurface),
                contentAlignment = Alignment.Center,
            ) {
                if (!video.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(Icons.Filled.Videocam, video.title, tint = RoyalBlue, modifier = Modifier.size(32.dp))
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Person, null, tint = RoyalBlue, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = video.scholarName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!video.categoryName.isNullOrBlank()) {
                        Surface(color = IceBlueSurface, shape = RoundedCornerShape(50)) {
                            Text(
                                text = video.categoryName,
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalBlue,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = formatDurationMs(video.durationSeconds * 1000L),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                onClick = onWatch,
                shape = CircleShape,
                color = DeepNavy,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.PlayArrow, strings.play, tint = PureWhite)
                }
            }
        }
    }
}
