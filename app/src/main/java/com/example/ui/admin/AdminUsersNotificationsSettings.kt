package com.example.ui.admin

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAccount
import com.example.data.model.AdminRole
import com.example.data.model.AppSettings
import com.example.data.model.NotificationItem
import com.example.data.model.UserProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminUsersScreen(
    users: List<UserProfile>,
    canModerate: Boolean,
    onSetUserStatus: (userId: String, status: String) -> Unit,
    onDeleteUser: (userId: String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    val filtered = remember(users, query) {
        if (query.isBlank()) users else users.filter {
            it.displayName.contains(query, ignoreCase = true) ||
                (it.email?.contains(query, ignoreCase = true) == true)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("Users Management", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search users by name or email...") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_user_search"),
                )
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.People,
                        title = "No Registered Users Yet",
                        subtitle = "Users who sign in with Google in Hanyar Tsira will appear here.",
                    )
                }
            } else {
                items(filtered, key = { it.userId }) { user ->
                    val regDate = user.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Recently"
                    val isSuspended = user.status == "SUSPENDED"
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, BorderLight),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                UserAvatar(photoUrl = user.photoUrl, displayName = user.displayName, size = 46.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.displayName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    user.email?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    Text(
                                        text = "Joined $regDate • ${user.totalPlays} plays • ${user.totalDownloads} downloads",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalBlue,
                                    )
                                }
                            }
                            if (canModerate) {
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onSetUserStatus(user.userId, if (isSuspended) "ACTIVE" else "SUSPENDED") },
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isSuspended) Icons.Filled.CheckCircle else Icons.Filled.Block,
                                            contentDescription = null,
                                            tint = if (isSuspended) EmeraldAccent else MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isSuspended) "Reactivate" else "Suspend")
                                    }
                                    OutlinedButton(
                                        onClick = { onDeleteUser(user.userId) },
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Delete", color = MaterialTheme.colorScheme.error)
                                    }
                                }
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
fun AdminNotificationsScreen(
    notifications: List<NotificationItem>,
    users: List<UserProfile>,
    onSendNotification: (
        title: String,
        body: String,
        type: String,
        targetType: String,
        targetUserId: String?,
        referenceId: String?,
        scheduledAt: Timestamp?,
    ) -> Unit,
) {
    val strings = LocalStrings.current
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("ANNOUNCEMENT") }
    var targetType by remember { mutableStateOf("ALL") }
    var selectedUser by remember { mutableStateOf<UserProfile?>(null) }
    var userMenu by remember { mutableStateOf(false) }
    var scheduleEnabled by remember { mutableStateOf(false) }
    var delayMinutes by remember { mutableStateOf("30") }

    val types = listOf("NEW_AUDIO", "NEW_VIDEO", "NEW_SCHOLAR", "ANNOUNCEMENT", "IMPORTANT_UPDATE")

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(strings.notifications, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BorderLight),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Compose Notification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Notification Title *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("notif_title_input"),
                        )
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("Message Body *") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("notif_body_input"),
                        )
                        Text("Type", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            types.take(3).forEach { t ->
                                FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.replace("_", " "), maxLines = 1) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            types.drop(3).forEach { t ->
                                FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.replace("_", " "), maxLines = 1) })
                            }
                        }

                        Text("Audience", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = targetType == "ALL", onClick = { targetType = "ALL" }, label = { Text("All Users") })
                            FilterChip(selected = targetType == "USER", onClick = { targetType = "USER" }, label = { Text("Specific User") })
                        }
                        if (targetType == "USER") {
                            Box {
                                OutlinedButton(onClick = { userMenu = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text(selectedUser?.let { "${it.displayName} (${it.email ?: it.userId})" } ?: "Choose User *")
                                }
                                DropdownMenu(expanded = userMenu, onDismissRequest = { userMenu = false }) {
                                    users.forEach { u ->
                                        DropdownMenuItem(
                                            text = { Text("${u.displayName} (${u.email ?: u.userId})") },
                                            onClick = { selectedUser = u; userMenu = false },
                                        )
                                    }
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Schedule for later")
                            Switch(checked = scheduleEnabled, onCheckedChange = { scheduleEnabled = it })
                        }
                        if (scheduleEnabled) {
                            OutlinedTextField(
                                value = delayMinutes,
                                onValueChange = { delayMinutes = it.filter { c -> c.isDigit() } },
                                label = { Text("Minutes from now") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Button(
                            onClick = {
                                val sched = if (scheduleEnabled) {
                                    val mins = delayMinutes.toLongOrNull()?.coerceAtLeast(1L) ?: 30L
                                    Timestamp(Date(System.currentTimeMillis() + mins * 60_000L))
                                } else null
                                onSendNotification(
                                    title,
                                    body,
                                    type,
                                    targetType,
                                    if (targetType == "USER") selectedUser?.userId else null,
                                    null,
                                    sched,
                                )
                                title = ""
                                body = ""
                            },
                            enabled = title.isNotBlank() && body.isNotBlank() && (targetType == "ALL" || selectedUser != null),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite),
                            modifier = Modifier.fillMaxWidth().testTag("send_notification_btn"),
                        ) {
                            Icon(Icons.Filled.Send, null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (scheduleEnabled) "Schedule Notification" else "Send Notification")
                        }
                    }
                }
            }

            item {
                Text("Notification History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (notifications.isEmpty()) {
                item {
                    EmptyStateCard(Icons.Filled.Notifications, strings.noNotificationsYet, "Sent and scheduled notifications appear here.")
                }
            } else {
                items(notifications, key = { it.id }) { n ->
                    Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, BorderLight)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(n.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(n.status, style = MaterialTheme.typography.labelSmall, color = RoyalBlue)
                            }
                            Text(n.body, style = MaterialTheme.typography.bodySmall)
                            Text("Type: ${n.type} • Target: ${n.targetType}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
fun AdminSettingsAndRolesScreen(
    settings: AppSettings,
    myAccount: AdminAccount?,
    admins: List<AdminAccount>,
    onSaveSettings: (AppSettings) -> Unit,
    onChangeOwnPasscode: (newPass: String, confirm: String) -> Unit,
    onSaveSubAdmin: (uid: String, email: String, name: String, role: AdminRole, active: Boolean, passcode: String?, isNew: Boolean) -> Unit,
    onDeleteSubAdmin: (uid: String) -> Unit,
) {
    val strings = LocalStrings.current
    val isSuperAdmin = myAccount?.parsedRole() == AdminRole.SUPER_ADMIN

    var appName by remember(settings) { mutableStateOf(settings.appName) }
    var tagline by remember(settings) { mutableStateOf(settings.tagline) }
    var description by remember(settings) { mutableStateOf(settings.description) }
    var contactEmail by remember(settings) { mutableStateOf(settings.contactEmail.orEmpty()) }
    var contactPhone by remember(settings) { mutableStateOf(settings.contactPhone.orEmpty()) }
    var websiteUrl by remember(settings) { mutableStateOf(settings.websiteUrl.orEmpty()) }
    var youtubeUrl by remember(settings) { mutableStateOf(settings.youtubeUrl.orEmpty()) }
    var telegramUrl by remember(settings) { mutableStateOf(settings.telegramUrl.orEmpty()) }
    var privacyPolicy by remember(settings) { mutableStateOf(settings.privacyPolicy.orEmpty()) }
    var termsText by remember(settings) { mutableStateOf(settings.termsAndConditions.orEmpty()) }
    var supportedLangs by remember(settings) { mutableStateOf(settings.supportedLanguages.toSet()) }
    var defaultLang by remember(settings) { mutableStateOf(settings.defaultLanguage) }
    var allowDownloads by remember(settings) { mutableStateOf(settings.allowDownloads) }
    var allowStreaming by remember(settings) { mutableStateOf(settings.allowStreaming) }
    var notificationsEnabled by remember(settings) { mutableStateOf(settings.notificationsEnabled) }
    var maintenanceMode by remember(settings) { mutableStateOf(settings.maintenanceMode) }

    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var editingAdmin by remember { mutableStateOf<Pair<AdminAccount?, Boolean>?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(strings.appSettings, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }

            item {
                Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, BorderLight)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Platform Identity & Links", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = appName, onValueChange = { appName = it }, label = { Text("App Name") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Tagline") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = contactEmail, onValueChange = { contactEmail = it }, label = { Text("Contact Email") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = contactPhone, onValueChange = { contactPhone = it }, label = { Text("Contact Phone") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = websiteUrl, onValueChange = { websiteUrl = it }, label = { Text("Website URL") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = youtubeUrl, onValueChange = { youtubeUrl = it }, label = { Text("YouTube URL") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = telegramUrl, onValueChange = { telegramUrl = it }, label = { Text("Telegram URL") }, modifier = Modifier.fillMaxWidth())

                        HorizontalDivider()
                        Text("Languages", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        AppLanguage.entries.forEach { lang ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Checkbox(
                                    checked = lang.code in supportedLangs,
                                    onCheckedChange = { checked ->
                                        supportedLangs = if (checked) supportedLangs + lang.code else (supportedLangs - lang.code).ifEmpty { setOf("en") }
                                    },
                                )
                                Text("${lang.nativeName} (${lang.code.uppercase()})", modifier = Modifier.weight(1f))
                                FilterChip(
                                    selected = defaultLang == lang.code,
                                    onClick = { defaultLang = lang.code },
                                    label = { Text("Default") },
                                )
                            }
                        }

                        HorizontalDivider()
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Allow Downloads")
                            Switch(checked = allowDownloads, onCheckedChange = { allowDownloads = it })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Allow Streaming")
                            Switch(checked = allowStreaming, onCheckedChange = { allowStreaming = it })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Enable Platform Notifications")
                            Switch(checked = notificationsEnabled, onCheckedChange = { notificationsEnabled = it })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Maintenance Mode", color = if (maintenanceMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                            Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it })
                        }

                        OutlinedTextField(value = privacyPolicy, onValueChange = { privacyPolicy = it }, label = { Text("Privacy Policy") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = termsText, onValueChange = { termsText = it }, label = { Text("Terms & Conditions") }, minLines = 3, modifier = Modifier.fillMaxWidth())

                        Button(
                            onClick = {
                                onSaveSettings(
                                    settings.copy(
                                        appName = appName.ifBlank { "HANYAR TSIRA" },
                                        tagline = tagline,
                                        description = description,
                                        contactEmail = contactEmail.ifBlank { null },
                                        contactPhone = contactPhone.ifBlank { null },
                                        websiteUrl = websiteUrl.ifBlank { null },
                                        youtubeUrl = youtubeUrl.ifBlank { null },
                                        telegramUrl = telegramUrl.ifBlank { null },
                                        supportedLanguages = supportedLangs.toList(),
                                        defaultLanguage = defaultLang,
                                        allowDownloads = allowDownloads,
                                        allowStreaming = allowStreaming,
                                        notificationsEnabled = notificationsEnabled,
                                        maintenanceMode = maintenanceMode,
                                        privacyPolicy = privacyPolicy.ifBlank { null },
                                        termsAndConditions = termsText.ifBlank { null },
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite),
                            modifier = Modifier.fillMaxWidth().testTag("save_app_settings_btn"),
                        ) {
                            Text("Save Platform Settings")
                        }
                    }
                }
            }

            // Change Own Passcode
            item {
                Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, BorderLight)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Security • Change My Passcode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = newPass,
                            onValueChange = { newPass = it },
                            label = { Text("New Passcode (min 6 chars)") },
                            visualTransformation = PasswordVisualTransformation(),
                            leadingIcon = { Icon(Icons.Filled.Lock, null) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = confirmPass,
                            onValueChange = { confirmPass = it },
                            label = { Text("Confirm Passcode") },
                            visualTransformation = PasswordVisualTransformation(),
                            leadingIcon = { Icon(Icons.Filled.Lock, null) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                onChangeOwnPasscode(newPass, confirmPass)
                                newPass = ""
                                confirmPass = ""
                            },
                            enabled = newPass.length >= 6 && newPass == confirmPass,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Update Passcode")
                        }
                    }
                }
            }

            // RBAC Admin Management (Super Admin only)
            if (isSuperAdmin) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.manageAdmins, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = { editingAdmin = null to true },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        ) {
                            Icon(Icons.Filled.Add, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Add Admin")
                        }
                    }
                }
                items(admins, key = { it.uid }) { adm ->
                    Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, BorderLight)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AdminPanelSettings, null, tint = RoyalBlue)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(adm.displayName, fontWeight = FontWeight.Bold)
                                Text("${adm.email} • ${adm.parsedRole().label}", style = MaterialTheme.typography.bodySmall)
                                Text("Status: ${if (adm.active) "Active" else "Inactive"}", style = MaterialTheme.typography.labelSmall, color = RoyalBlue)
                            }
                            IconButton(onClick = { editingAdmin = adm to false }) { Icon(Icons.Filled.Edit, null) }
                            if (adm.uid != myAccount?.uid) {
                                IconButton(onClick = { onDeleteSubAdmin(adm.uid) }) {
                                    Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    editingAdmin?.let { (adm, isNew) ->
        var uid by remember { mutableStateOf(adm?.uid.orEmpty()) }
        var name by remember { mutableStateOf(adm?.displayName.orEmpty()) }
        var email by remember { mutableStateOf(adm?.email.orEmpty()) }
        var role by remember { mutableStateOf(adm?.parsedRole() ?: AdminRole.CONTENT_MANAGER) }
        var active by remember { mutableStateOf(adm?.active ?: true) }
        var passcode by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { editingAdmin = null },
            title = { Text(if (isNew) "Add Administrator" else "Edit Administrator", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = uid, onValueChange = { uid = it }, enabled = isNew, label = { Text("Firebase User UID *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Google Email *") }, modifier = Modifier.fillMaxWidth())
                    Text("Role", style = MaterialTheme.typography.labelLarge)
                    AdminRole.entries.forEach { r ->
                        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Active")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                    OutlinedTextField(
                        value = passcode,
                        onValueChange = { passcode = it },
                        label = { Text(if (isNew) "Initial Passcode (min 6 chars) *" else "Reset Passcode (optional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveSubAdmin(uid, email, name, role, active, passcode.ifBlank { null }, isNew)
                        editingAdmin = null
                    },
                    enabled = uid.isNotBlank() && name.isNotBlank() && email.isNotBlank() && (!isNew || passcode.length >= 6),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingAdmin = null }) { Text("Cancel") } },
        )
    }
}
