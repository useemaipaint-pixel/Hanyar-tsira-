package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.firestore.UiState
import com.example.data.model.ActivityLog
import com.example.data.model.AdminAccount
import com.example.data.model.AdminRole
import com.example.data.model.AnalyticsEvent
import com.example.data.model.Announcement
import com.example.data.model.AppSettings
import com.example.data.model.AudioItem
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.NotificationItem
import com.example.data.model.PlatformBootstrap
import com.example.data.model.Playlist
import com.example.data.model.Scholar
import com.example.data.model.UserProfile
import com.example.data.model.VideoItem
import com.example.data.repository.AdminRepository
import com.example.data.repository.CatalogRepository
import com.example.security.PasscodeHasher
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

data class AdminDashboardStats(
    val totalUsers: Int = 0,
    val totalScholars: Int = 0,
    val totalAudios: Int = 0,
    val totalVideos: Int = 0,
    val totalCategories: Int = 0,
    val totalDownloads: Long = 0L,
    val totalAudioPlays: Long = 0L,
    val totalVideoViews: Long = 0L,
    val totalMediaStorageBytes: Long = 0L,
    val dailyActiveUsers: Int = 0,
    val monthlyActiveUsers: Int = 0,
    val newRegistrations30d: Int = 0,
)

class AdminViewModel(
    private val adminRepo: AdminRepository,
    private val catalogRepo: CatalogRepository,
    private val currentUid: String,
) : ViewModel() {

    private fun <T> Flow<T>.asAdminUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fe == null && error is CancellationException) throw error
                val root = fe ?: error
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private fun <T> Flow<List<T>>.safeList(): Flow<List<T>> =
        this.catch { error ->
            val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }

    val bootstrap: StateFlow<UiState<PlatformBootstrap?>> = adminRepo.observeBootstrap().asAdminUiState("bootstrap")
    val myAdminAccount: StateFlow<UiState<AdminAccount?>> = adminRepo.observeMyAdminAccount(currentUid).asAdminUiState("admin account")

    private val _adminUnlocked = MutableStateFlow(false)
    val adminUnlocked: StateFlow<Boolean> = _adminUnlocked.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback: StateFlow<String?> = _actionFeedback.asStateFlow()

    private var failedAttempts = 0
    private var lockoutUntilMs = 0L

    val users: StateFlow<List<UserProfile>> = adminRepo.observeAllUsers().safeList()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val scholars: StateFlow<List<Scholar>> = catalogRepo.observeAllScholarsAdmin().safeList()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val audios: StateFlow<List<AudioItem>> = catalogRepo.observeAllAudiosAdmin().safeList()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val videos: StateFlow<List<VideoItem>> = catalogRepo.observeAllVideosAdmin().safeList()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val categories: StateFlow<List<Category>> = catalogRepo.observeAllCategoriesAdmin().safeList()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val playlists: StateFlow<List<Playlist>> = catalogRepo.observeAllPlaylistsAdmin().safeList()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val banners: StateFlow<List<Banner>> = catalogRepo.observeAllBannersAdmin().safeList()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val announcements: StateFlow<List<Announcement>> = catalogRepo.observeAllAnnouncementsAdmin().safeList()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val notifications: StateFlow<List<NotificationItem>> = catalogRepo.observeAllNotificationsAdmin().safeList()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val admins: StateFlow<List<AdminAccount>> = adminRepo.observeAllAdmins().safeList()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val analyticsEvents: StateFlow<List<AnalyticsEvent>> = adminRepo.observeAllAnalyticsEvents().safeList()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val activityLogs: StateFlow<List<ActivityLog>> = adminRepo.observeActivityLogs().safeList()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val appSettings: StateFlow<AppSettings> = catalogRepo.observeAppSettings()
        .catch { error ->
            val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(AppSettings())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    val dashboardStats: StateFlow<AdminDashboardStats> = combine(
        users, scholars, audios, videos, combine(categories, analyticsEvents) { c, e -> c to e }
    ) { userList, scholarList, audioList, videoList, catEvents ->
        val (catList, eventList) = catEvents
        val nowMs = System.currentTimeMillis()
        val dayAgoMs = nowMs - TimeUnit.DAYS.toMillis(1)
        val monthAgoMs = nowMs - TimeUnit.DAYS.toMillis(30)

        val dau = eventList.filter { (it.createdAt?.toDate()?.time ?: 0L) >= dayAgoMs }.map { it.userId }.distinct().size
        val mau = eventList.filter { (it.createdAt?.toDate()?.time ?: 0L) >= monthAgoMs }.map { it.userId }.distinct().size
        val newRegs = userList.count { (it.createdAt?.toDate()?.time ?: 0L) >= monthAgoMs }

        AdminDashboardStats(
            totalUsers = userList.size,
            totalScholars = scholarList.size,
            totalAudios = audioList.size,
            totalVideos = videoList.size,
            totalCategories = catList.size,
            totalDownloads = audioList.sumOf { it.downloadCount },
            totalAudioPlays = audioList.sumOf { it.playCount },
            totalVideoViews = videoList.sumOf { it.viewCount },
            totalMediaStorageBytes = audioList.sumOf { it.fileSizeBytes } + videoList.sumOf { it.fileSizeBytes },
            dailyActiveUsers = dau,
            monthlyActiveUsers = mau,
            newRegistrations30d = newRegs,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminDashboardStats())

    fun clearFeedback() {
        _actionFeedback.value = null
        _authError.value = null
    }

    fun claimInitialSuperAdmin(passcode: String, confirmPasscode: String) {
        if (passcode.length < 6) {
            _authError.value = "Passcode must be at least 6 characters."
            return
        }
        if (passcode != confirmPasscode) {
            _authError.value = "Passcodes do not match."
            return
        }
        viewModelScope.launch {
            _authError.value = null
            val res = adminRepo.claimInitialSuperAdmin(passcode)
            res.onSuccess {
                _adminUnlocked.value = true
                _actionFeedback.value = "Super Admin account initialized."
            }.onFailure { err ->
                _authError.value = err.localizedMessage ?: "Failed to claim Super Admin"
            }
        }
    }

    fun unlockWithPasscode(passcode: String, account: AdminAccount) {
        val now = System.currentTimeMillis()
        if (now < lockoutUntilMs) {
            val secs = ((lockoutUntilMs - now) / 1000L).coerceAtLeast(1L)
            _authError.value = "Too many failed attempts. Try again in ${secs}s."
            return
        }
        if (!account.active) {
            _authError.value = "This admin account is deactivated."
            return
        }
        val ok = PasscodeHasher.verify(passcode, account.passcodeHash, account.passcodeSalt)
        if (ok) {
            failedAttempts = 0
            lockoutUntilMs = 0L
            _authError.value = null
            _adminUnlocked.value = true
            viewModelScope.launch {
                adminRepo.logActivity("ADMIN_LOGIN", "${account.displayName} signed in to Control Panel", account.uid)
            }
        } else {
            failedAttempts++
            if (failedAttempts >= 5) {
                lockoutUntilMs = now + 60_000L
                failedAttempts = 0
                _authError.value = "Too many failed attempts. Locked for 60 seconds."
            } else {
                _authError.value = "Invalid passcode (${5 - failedAttempts} attempts left)."
            }
        }
    }

    fun lockAdminPanel() {
        _adminUnlocked.value = false
    }

    fun changeOwnPasscode(newPasscode: String, confirmPasscode: String) {
        if (newPasscode.length < 6 || newPasscode != confirmPasscode) {
            _actionFeedback.value = "Passcode must be >= 6 characters and match confirmation."
            return
        }
        viewModelScope.launch {
            adminRepo.changeOwnPasscode(newPasscode)
                .onSuccess { _actionFeedback.value = "Admin passcode updated." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to update passcode" }
        }
    }

    fun saveSubAdmin(uid: String, email: String, name: String, role: AdminRole, active: Boolean, passcode: String?, isNew: Boolean) {
        viewModelScope.launch {
            adminRepo.saveSubAdmin(uid, email, name, role, active, passcode, isNew)
                .onSuccess { _actionFeedback.value = "Admin saved." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to save admin" }
        }
    }

    fun deleteSubAdmin(uid: String) {
        viewModelScope.launch {
            adminRepo.deleteSubAdmin(uid)
                .onSuccess { _actionFeedback.value = "Admin removed." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to remove admin" }
        }
    }

    fun saveScholar(scholar: Scholar) {
        viewModelScope.launch {
            adminRepo.saveScholar(scholar)
                .onSuccess { _actionFeedback.value = "Scholar saved." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to save scholar" }
        }
    }

    fun deleteScholar(scholar: Scholar) {
        viewModelScope.launch {
            adminRepo.deleteScholar(scholar.id, scholar.name)
                .onSuccess { _actionFeedback.value = "Scholar deleted." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to delete scholar" }
        }
    }

    fun saveCategory(category: Category) {
        viewModelScope.launch {
            adminRepo.saveCategory(category)
                .onSuccess { _actionFeedback.value = "Category saved." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to save category" }
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            adminRepo.deleteCategory(category.id, category.name)
                .onSuccess { _actionFeedback.value = "Category deleted." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to delete category" }
        }
    }

    fun saveAudio(audio: AudioItem) {
        viewModelScope.launch {
            adminRepo.saveAudio(audio)
                .onSuccess { _actionFeedback.value = "Audio saved." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to save audio" }
        }
    }

    fun deleteAudio(audio: AudioItem) {
        viewModelScope.launch {
            adminRepo.deleteAudio(audio.id, audio.title)
                .onSuccess { _actionFeedback.value = "Audio deleted." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to delete audio" }
        }
    }

    fun saveVideo(video: VideoItem) {
        viewModelScope.launch {
            adminRepo.saveVideo(video)
                .onSuccess { _actionFeedback.value = "Video saved." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to save video" }
        }
    }

    fun deleteVideo(video: VideoItem) {
        viewModelScope.launch {
            adminRepo.deleteVideo(video.id, video.title)
                .onSuccess { _actionFeedback.value = "Video deleted." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to delete video" }
        }
    }

    fun savePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            adminRepo.savePlaylist(playlist)
                .onSuccess { _actionFeedback.value = "Playlist saved." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to save playlist" }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            adminRepo.deletePlaylist(playlistId)
                .onSuccess { _actionFeedback.value = "Playlist deleted." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to delete playlist" }
        }
    }

    fun saveBanner(banner: Banner) {
        viewModelScope.launch {
            adminRepo.saveBanner(banner)
                .onSuccess { _actionFeedback.value = "Banner saved." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to save banner" }
        }
    }

    fun deleteBanner(bannerId: String) {
        viewModelScope.launch {
            adminRepo.deleteBanner(bannerId)
                .onSuccess { _actionFeedback.value = "Banner deleted." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to delete banner" }
        }
    }

    fun saveAnnouncement(announcement: Announcement) {
        viewModelScope.launch {
            adminRepo.saveAnnouncement(announcement)
                .onSuccess { _actionFeedback.value = "Announcement saved." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to save announcement" }
        }
    }

    fun deleteAnnouncement(id: String) {
        viewModelScope.launch { adminRepo.deleteAnnouncement(id) }
    }

    fun sendNotification(
        title: String,
        body: String,
        type: String,
        targetType: String,
        targetUserId: String?,
        referenceId: String?,
        scheduledAt: Timestamp?,
    ) {
        viewModelScope.launch {
            adminRepo.sendNotification(title, body, type, targetType, targetUserId, referenceId, scheduledAt)
                .onSuccess { _actionFeedback.value = if (scheduledAt != null) "Notification scheduled." else "Notification sent." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to send notification" }
        }
    }

    fun setUserStatus(userId: String, status: String) {
        viewModelScope.launch {
            adminRepo.setUserStatus(userId, status)
                .onSuccess { _actionFeedback.value = "User status updated to $status." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to update user" }
        }
    }

    fun deleteUser(userId: String) {
        viewModelScope.launch {
            adminRepo.deleteUserAccount(userId)
                .onSuccess { _actionFeedback.value = "User removed." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to delete user" }
        }
    }

    fun saveAppSettings(settings: AppSettings) {
        viewModelScope.launch {
            adminRepo.saveAppSettings(settings)
                .onSuccess { _actionFeedback.value = "Platform settings saved." }
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to save settings" }
        }
    }

    companion object {
        fun create(appContext: Context, currentUid: String): AdminViewModel {
            val dbId = appContext.getString(R.string.firestore_database_id)
            val firestore = FirebaseFirestore.getInstance(dbId)
            return AdminViewModel(
                adminRepo = AdminRepository(firestore),
                catalogRepo = CatalogRepository(firestore),
                currentUid = currentUid,
            )
        }
    }
}
