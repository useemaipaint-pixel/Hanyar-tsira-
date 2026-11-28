package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ActivityLog
import com.example.data.model.AdminAccount
import com.example.data.model.AnalyticsEvent
import com.example.data.model.AudioItem
import com.example.data.model.Scholar
import com.example.data.model.UserProfile
import com.example.data.model.VideoItem
import com.example.i18n.LocalStrings
import com.example.media.formatBytes
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.UserAvatar
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.IceBlueSurface
import com.example.ui.theme.LightBlueChip
import com.example.ui.theme.NavyHeader
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.PurpleSoft
import com.example.ui.theme.RedAccent
import com.example.ui.theme.RedSoft
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueAccent
import com.example.viewmodel.AdminDashboardStats
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun AdminTopBar(
    adminAccount: AdminAccount?,
    onMenuClick: () -> Unit,
    onSwitchToUserApp: () -> Unit,
    onLockAdmin: () -> Unit,
) {
    var profileMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = NavyHeader,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.size(48.dp).testTag("admin_menu_button"),
                ) {
                    Icon(Icons.Filled.Menu, contentDescription = "Menu", tint = PureWhite)
                }
                Spacer(Modifier.width(4.dp))
                Image(
                    painter = painterResource(id = R.drawable.ic_hanyar_tsira_emblem),
                    contentDescription = "Hanyar Tsira Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(PureWhite.copy(alpha = 0.95f))
                        .padding(3.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "HANYAR TSIRA",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = PureWhite,
                        letterSpacing = 0.5.sp,
                        maxLines = 1,
                    )
                    Text(
                        text = "ADMIN",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = SkyBlueAccent,
                        maxLines = 1,
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { profileMenuExpanded = true },
                    modifier = Modifier.size(48.dp).testTag("admin_avatar_menu"),
                ) {
                    UserAvatar(
                        photoUrl = adminAccount?.photoUrl,
                        displayName = adminAccount?.displayName ?: "Admin",
                        size = 38.dp,
                        showOnlineDot = true,
                    )
                }
                DropdownMenu(
                    expanded = profileMenuExpanded,
                    onDismissRequest = { profileMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("${adminAccount?.displayName ?: "Admin"} (${adminAccount?.parsedRole()?.label ?: ""})") },
                        onClick = {},
                        enabled = false,
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(LocalStrings.current.switchToUserApp) },
                        onClick = {
                            profileMenuExpanded = false
                            onSwitchToUserApp()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Lock Admin Panel") },
                        onClick = {
                            profileMenuExpanded = false
                            onLockAdmin()
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun AdminDashboardContent(
    adminAccount: AdminAccount?,
    stats: AdminDashboardStats,
    users: List<UserProfile>,
    analyticsEvents: List<AnalyticsEvent>,
    activityLogs: List<ActivityLog>,
    onNavigate: (String) -> Unit,
) {
    val strings = LocalStrings.current
    var windowDays by remember { mutableIntStateOf(30) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Welcome Back Card matching Admin Design Image 1
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(IceBlueSurface, LightBlueChip.copy(alpha = 0.9f), SkyBlueAccent.copy(alpha = 0.25f))
                                )
                            )
                            .padding(18.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.welcomeBack,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepNavy,
                                )
                                Text(
                                    text = "${adminAccount?.parsedRole()?.label ?: "Super Admin"}!",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = RoyalBlue,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = strings.adminSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = { onNavigate("analytics") },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NavyHeader,
                                        contentColor = PureWhite,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("admin_welcome_view_analytics"),
                                ) {
                                    Icon(Icons.Filled.BarChart, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.viewAnalytics, fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.verticalGradient(listOf(RoyalBlue.copy(alpha = 0.18f), DeepNavy.copy(alpha = 0.12f)))
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Mosque,
                                    contentDescription = null,
                                    tint = RoyalBlue,
                                    modifier = Modifier.size(52.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 2x3 KPI Stat Grid (starts at 0 until real records exist)
            item {
                val fmt = remember { NumberFormat.getIntegerInstance() }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AdminKpiCard(
                            icon = Icons.Filled.People,
                            iconTint = RoyalBlue,
                            value = fmt.format(stats.totalUsers),
                            label = strings.totalUsers,
                            modifier = Modifier.weight(1f).clickable { onNavigate("users") },
                        )
                        AdminKpiCard(
                            icon = Icons.Filled.School,
                            iconTint = EmeraldAccent,
                            value = fmt.format(stats.totalScholars),
                            label = strings.totalScholars,
                            modifier = Modifier.weight(1f).clickable { onNavigate("scholars") },
                        )
                        AdminKpiCard(
                            icon = Icons.Filled.Headphones,
                            iconTint = PurpleAccent,
                            value = fmt.format(stats.totalAudios),
                            label = strings.totalAudios,
                            modifier = Modifier.weight(1f).clickable { onNavigate("audios") },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AdminKpiCard(
                            icon = Icons.Filled.Videocam,
                            iconTint = RedAccent,
                            value = fmt.format(stats.totalVideos),
                            label = strings.totalVideos,
                            modifier = Modifier.weight(1f).clickable { onNavigate("videos") },
                        )
                        AdminKpiCard(
                            icon = Icons.Filled.CloudDownload,
                            iconTint = AmberAccent,
                            value = fmt.format(stats.totalDownloads),
                            label = strings.totalDownloads,
                            modifier = Modifier.weight(1f).clickable { onNavigate("analytics") },
                        )
                        AdminKpiCard(
                            icon = Icons.Filled.Category,
                            iconTint = EmeraldAccent,
                            value = fmt.format(stats.totalCategories),
                            label = strings.totalCategories,
                            modifier = Modifier.weight(1f).clickable { onNavigate("categories") },
                        )
                    }
                }
            }

            // Platform Analytics Line Chart Card
            item {
                PlatformAnalyticsCard(
                    windowDays = windowDays,
                    onWindowChange = { windowDays = it },
                    users = users,
                    events = analyticsEvents,
                )
            }

            // Recent Activities Section
            item {
                SectionHeader(
                    icon = Icons.Filled.AccessTime,
                    title = strings.recentActivities,
                    iconTint = RoyalBlue,
                    onSeeAll = { onNavigate("analytics") },
                )
                Spacer(Modifier.height(10.dp))
                if (activityLogs.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.AccessTime,
                        title = strings.noRecentActivities,
                        subtitle = "Administrative actions, uploads, and user signups appear here in real time.",
                    )
                } else {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, BorderLight),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            activityLogs.take(6).forEachIndexed { idx, log ->
                                RecentActivityRow(log)
                                if (idx < activityLogs.take(6).lastIndex) {
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = BorderLight)
                                }
                            }
                        }
                    }
                }
            }

            // Quick Actions Section (4 action tiles matching Image 1)
            item {
                SectionHeader(
                    icon = Icons.Filled.Bolt,
                    title = strings.quickActions,
                    iconTint = RoyalBlue,
                    onSeeAll = { onNavigate("homepage") },
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val actions = listOf(
                        Triple(strings.addScholar, Icons.Filled.PersonAdd, "scholars"),
                        Triple(strings.uploadAudio, Icons.Filled.Headphones, "audios"),
                        Triple(strings.uploadVideo, Icons.Filled.PlayCircle, "videos"),
                        Triple(strings.appSettings, Icons.Filled.Settings, "settings"),
                    )
                    items(actions) { (label, icon, target) ->
                        Card(
                            onClick = { onNavigate(target) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, BorderLight),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier
                                .width(114.dp)
                                .testTag("quick_action_$target"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(icon, contentDescription = label, tint = RoyalBlue, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun AdminKpiCard(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BorderLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlatformAnalyticsCard(
    windowDays: Int,
    onWindowChange: (Int) -> Unit,
    users: List<UserProfile>,
    events: List<AnalyticsEvent>,
) {
    val strings = LocalStrings.current
    var menuExpanded by remember { mutableStateOf(false) }

    val bucketCount = 5
    val nowMs = System.currentTimeMillis()
    val windowMs = TimeUnit.DAYS.toMillis(windowDays.toLong())
    val startMs = nowMs - windowMs
    val stepMs = (windowMs / bucketCount).coerceAtLeast(1L)

    val userSeries = remember(users, windowDays) {
        FloatArray(bucketCount) { i ->
            val lo = startMs + i * stepMs
            val hi = if (i == bucketCount - 1) nowMs + 1 else startMs + (i + 1) * stepMs
            users.count { (it.createdAt?.toDate()?.time ?: 0L) in lo until hi }.toFloat()
        }
    }
    val downloadSeries = remember(events, windowDays) {
        FloatArray(bucketCount) { i ->
            val lo = startMs + i * stepMs
            val hi = if (i == bucketCount - 1) nowMs + 1 else startMs + (i + 1) * stepMs
            events.count {
                it.eventType == "AUDIO_DOWNLOAD" &&
                    (it.createdAt?.toDate()?.time ?: 0L) in lo until hi
            }.toFloat()
        }
    }
    val viewSeries = remember(events, windowDays) {
        FloatArray(bucketCount) { i ->
            val lo = startMs + i * stepMs
            val hi = if (i == bucketCount - 1) nowMs + 1 else startMs + (i + 1) * stepMs
            events.count {
                (it.eventType == "AUDIO_PLAY" || it.eventType == "VIDEO_VIEW") &&
                    (it.createdAt?.toDate()?.time ?: 0L) in lo until hi
            }.toFloat()
        }
    }

    val maxVal = remember(userSeries, downloadSeries, viewSeries) {
        maxOf(
            userSeries.maxOrNull() ?: 0f,
            downloadSeries.maxOrNull() ?: 0f,
            viewSeries.maxOrNull() ?: 0f,
            1f,
        )
    }
    val allZero = (userSeries.sum() + downloadSeries.sum() + viewSeries.sum()) == 0f

    val dateFormat = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
    val dateLabels = remember(windowDays) {
        List(bucketCount) { idx ->
            val t = startMs + (idx * windowMs / (bucketCount - 1))
            dateFormat.format(Date(t))
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BorderLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.BarChart, null, tint = RoyalBlue, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.platformAnalytics,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Box {
                    Surface(
                        onClick = { menuExpanded = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Last $windowDays Days", style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Filled.KeyboardArrowDown, null, modifier = Modifier.size(16.dp))
                        }
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        listOf(7, 30, 90).forEach { days ->
                            DropdownMenuItem(
                                text = { Text("Last $days Days") },
                                onClick = {
                                    onWindowChange(days)
                                    menuExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                LegendDot(color = RoyalBlue, label = "Users")
                Spacer(Modifier.width(16.dp))
                LegendDot(color = AmberAccent, label = "Downloads")
                Spacer(Modifier.width(16.dp))
                LegendDot(color = EmeraldAccent, label = "Plays/Views")
            }

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    val w = size.width
                    val h = size.height
                    // Horizontal reference grid lines
                    for (step in 0..3) {
                        val y = h * (step / 3f)
                        drawLine(
                            color = BorderLight,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    fun drawSeries(values: FloatArray, lineColor: Color) {
                        val path = Path()
                        val pts = values.mapIndexed { idx, v ->
                            val x = if (values.size <= 1) 0f else w * idx / (values.size - 1).toFloat()
                            val y = h - (v / maxVal) * (h * 0.85f) - (h * 0.05f)
                            Offset(x, y)
                        }
                        pts.forEachIndexed { idx, p ->
                            if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                        }
                        drawPath(
                            path = path,
                            color = lineColor,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                        pts.forEach { p ->
                            drawCircle(color = lineColor, radius = 4.dp.toPx(), center = p)
                        }
                    }

                    drawSeries(userSeries, RoyalBlue)
                    drawSeries(downloadSeries, AmberAccent)
                    drawSeries(viewSeries, EmeraldAccent)
                }
                if (allZero) {
                    Surface(
                        color = IceBlueSurface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = "All counts are currently 0",
                            style = MaterialTheme.typography.labelMedium,
                            color = DeepNavy,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                dateLabels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RecentActivityRow(log: ActivityLog) {
    val (bg, tint, icon) = when {
        log.actionType.contains("AUDIO") -> Triple(IceBlueSurface, RoyalBlue, Icons.Filled.Headphones)
        log.actionType.contains("VIDEO") -> Triple(PurpleSoft, PurpleAccent, Icons.Filled.Videocam)
        log.actionType.contains("USER") || log.actionType.contains("ADMIN") -> Triple(EmeraldSoft, EmeraldAccent, Icons.Filled.PersonAdd)
        log.actionType.contains("NOTIFICATION") -> Triple(AmberSoft, AmberAccent, Icons.Filled.Notifications)
        else -> Triple(RedSoft, RedAccent, Icons.Filled.TrendingUp)
    }
    val dateStr = remember(log.createdAt) {
        val d = log.createdAt?.toDate() ?: return@remember "Just now"
        val mins = ((System.currentTimeMillis() - d.time) / 60_000L).coerceAtLeast(0L)
        when {
            mins < 1 -> "Just now"
            mins < 60 -> "$mins min ago"
            mins < 1440 -> "${mins / 60} hr ago"
            else -> SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(d)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = log.description,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${log.actorName} • $dateStr",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun AdminAnalyticsScreen(
    stats: AdminDashboardStats,
    scholars: List<Scholar>,
    audios: List<AudioItem>,
    videos: List<VideoItem>,
    users: List<UserProfile>,
    analyticsEvents: List<AnalyticsEvent>,
) {
    val strings = LocalStrings.current
    val topAudios = remember(audios) { audios.sortedByDescending { it.playCount }.take(5) }
    val mostDownloadedAudios = remember(audios) { audios.sortedByDescending { it.downloadCount }.take(5) }
    val topVideos = remember(videos) { videos.sortedByDescending { it.viewCount }.take(5) }
    val topScholars = remember(scholars, audios, videos) {
        scholars.map { s ->
            val score = audios.filter { it.scholarId == s.id }.sumOf { it.playCount + it.downloadCount } +
                videos.filter { it.scholarId == s.id }.sumOf { it.viewCount }
            s to score
        }.sortedByDescending { it.second }.take(5)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SectionHeader(icon = Icons.Filled.TrendingUp, title = strings.analytics)
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminKpiCard(Icons.Filled.People, RoyalBlue, stats.dailyActiveUsers.toString(), "Daily Active", Modifier.weight(1f))
                    AdminKpiCard(Icons.Filled.People, EmeraldAccent, stats.monthlyActiveUsers.toString(), "Monthly Active", Modifier.weight(1f))
                    AdminKpiCard(Icons.Filled.PersonAdd, PurpleAccent, stats.newRegistrations30d.toString(), "New Users (30d)", Modifier.weight(1f))
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminKpiCard(Icons.Filled.Headphones, RoyalBlue, stats.totalAudioPlays.toString(), "Total Plays", Modifier.weight(1f))
                    AdminKpiCard(Icons.Filled.Videocam, RedAccent, stats.totalVideoViews.toString(), "Total Views", Modifier.weight(1f))
                    AdminKpiCard(Icons.Filled.Storage, AmberAccent, formatBytes(stats.totalMediaStorageBytes), "Media Size", Modifier.weight(1f))
                }
            }

            item {
                PlatformAnalyticsCard(
                    windowDays = 30,
                    onWindowChange = {},
                    users = users,
                    events = analyticsEvents,
                )
            }

            item {
                AnalyticsRankingCard(
                    title = "Most Played Audios",
                    rows = topAudios.map { "${it.title} (${it.scholarName})" to "${it.playCount} plays" },
                    emptyText = strings.noAudiosAvailable,
                )
            }
            item {
                AnalyticsRankingCard(
                    title = "Most Downloaded Audios",
                    rows = mostDownloadedAudios.map { "${it.title} (${it.scholarName})" to "${it.downloadCount} downloads" },
                    emptyText = strings.noAudiosAvailable,
                )
            }
            item {
                AnalyticsRankingCard(
                    title = "Most Viewed Videos",
                    rows = topVideos.map { "${it.title} (${it.scholarName})" to "${it.viewCount} views" },
                    emptyText = strings.noVideosAvailable,
                )
            }
            item {
                AnalyticsRankingCard(
                    title = "Most Popular Scholars",
                    rows = topScholars.map { (s, score) -> s.name to "$score interactions" },
                    emptyText = strings.noScholarsAvailable,
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun AnalyticsRankingCard(
    title: String,
    rows: List<Pair<String, String>>,
    emptyText: String,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BorderLight),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            if (rows.isEmpty()) {
                Text(emptyText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                rows.forEachIndexed { idx, (name, metric) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${idx + 1}. $name",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(metric, style = MaterialTheme.typography.labelMedium, color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
