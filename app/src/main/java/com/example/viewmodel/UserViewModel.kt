package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.firestore.UiState
import com.example.data.local.DownloadedAudioEntity
import com.example.data.local.OfflineDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.local.ThemeMode
import com.example.data.local.UserPreferences
import com.example.data.model.Announcement
import com.example.data.model.AppSettings
import com.example.data.model.AudioItem
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.NotificationItem
import com.example.data.model.Playlist
import com.example.data.model.Scholar
import com.example.data.model.UserLibraryItem
import com.example.data.model.UserNotification
import com.example.data.model.UserProfile
import com.example.data.model.VideoItem
import com.example.data.repository.CatalogRepository
import com.example.data.repository.UserRepository
import com.example.i18n.AppLanguage
import com.example.media.AudioPlayerState
import com.example.media.DownloadAndCacheManager
import com.example.media.MediaPlaybackManager
import com.example.media.NetworkConnectivityObserver
import com.example.media.StorageStats
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class UserViewModel(
    private val catalogRepo: CatalogRepository,
    private val userRepo: UserRepository,
    private val prefsRepo: PreferencesRepository,
    private val downloadManager: DownloadAndCacheManager,
    val playbackManager: MediaPlaybackManager,
    private val connectivityObserver: NetworkConnectivityObserver,
    private val currentUser: FirebaseUser,
) : ViewModel() {

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fe == null && error is CancellationException) throw error
                val root = fe ?: error
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPreferences())

    val isOnline: StateFlow<Boolean> = connectivityObserver.isOnline
    val playerState: StateFlow<AudioPlayerState> = playbackManager.state
    val storageStats: StateFlow<StorageStats> = downloadManager.storageStats
    val downloadStatusBanner: StateFlow<String?> = downloadManager.statusBanner

    val downloads: StateFlow<List<DownloadedAudioEntity>> = downloadManager.downloadsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userProfile: StateFlow<UserProfile?> = userRepo.observeMyProfile()
        .catch { error ->
            val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val appSettings: StateFlow<AppSettings> = catalogRepo.observeAppSettings()
        .catch { error ->
            val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    val scholars: StateFlow<UiState<List<Scholar>>> = catalogRepo.observePublishedScholars().asUiState("scholars")
    val audios: StateFlow<UiState<List<AudioItem>>> = catalogRepo.observePublishedAudios().asUiState("audios")
    val videos: StateFlow<UiState<List<VideoItem>>> = catalogRepo.observePublishedVideos().asUiState("videos")
    val categories: StateFlow<UiState<List<Category>>> = catalogRepo.observePublishedCategories().asUiState("categories")
    val playlists: StateFlow<UiState<List<Playlist>>> = catalogRepo.observePublishedPlaylists().asUiState("playlists")
    val banners: StateFlow<UiState<List<Banner>>> = catalogRepo.observePublishedBanners().asUiState("banners")
    val announcements: StateFlow<UiState<List<Announcement>>> = catalogRepo.observePublishedAnnouncements().asUiState("announcements")
    val broadcastNotifications: StateFlow<UiState<List<NotificationItem>>> = catalogRepo.observeSentNotifications().asUiState("notifications")
    val userNotifications: StateFlow<UiState<List<UserNotification>>> = userRepo.observeMyNotifications().asUiState("user notifications")
    val libraryItems: StateFlow<UiState<List<UserLibraryItem>>> = userRepo.observeMyLibrary().asUiState("library")

    init {
        viewModelScope.launch {
            userRepo.syncCurrentUserProfile(currentUser, preferences.value.language.code)
        }
    }

    fun playAudio(audio: AudioItem, queue: List<AudioItem>) {
        val libList = (libraryItems.value as? UiState.Success)?.data.orEmpty()
        val resumeMs = libList.firstOrNull { it.mediaId == audio.id && it.mediaType == "AUDIO" }?.lastPositionMs ?: 0L
        val resume = if (resumeMs > 2000L && resumeMs < audio.durationSeconds * 1000L - 4000L) resumeMs else 0L
        playbackManager.playAudio(
            audio = audio,
            queue = queue,
            resumePositionMs = resume,
            initialSpeed = preferences.value.defaultPlaybackSpeed,
        )
    }

    fun downloadAudio(audio: AudioItem) {
        downloadManager.enqueueDownload(audio, preferences.value.wifiOnlyDownloads)
    }

    fun downloadAllAudios(audios: List<AudioItem>) {
        downloadManager.downloadAll(audios, preferences.value.wifiOnlyDownloads)
    }

    fun pauseDownload(audioId: String) = downloadManager.pauseDownload(audioId)
    fun resumeDownload(audio: AudioItem) = downloadManager.resumeDownload(audio, preferences.value.wifiOnlyDownloads)
    fun cancelDownload(audioId: String) = downloadManager.cancelDownload(audioId)
    fun deleteDownload(audioId: String) = downloadManager.deleteDownloadedAudio(audioId)
    fun dismissDownloadBanner() = downloadManager.clearStatusBanner()

    fun toggleFavoriteAudio(audio: AudioItem) {
        val currentFav = ((libraryItems.value as? UiState.Success)?.data.orEmpty())
            .firstOrNull { it.mediaId == audio.id && it.mediaType == "AUDIO" }?.favorite ?: false
        viewModelScope.launch {
            userRepo.upsertLibraryItem(
                mediaId = audio.id,
                mediaType = "AUDIO",
                title = audio.title,
                scholarName = audio.scholarName,
                coverUrl = audio.coverUrl,
                favorite = !currentFav,
            )
        }
    }

    fun toggleFavoriteVideo(video: VideoItem) {
        val currentFav = ((libraryItems.value as? UiState.Success)?.data.orEmpty())
            .firstOrNull { it.mediaId == video.id && it.mediaType == "VIDEO" }?.favorite ?: false
        viewModelScope.launch {
            userRepo.upsertLibraryItem(
                mediaId = video.id,
                mediaType = "VIDEO",
                title = video.title,
                scholarName = video.scholarName,
                coverUrl = video.thumbnailUrl,
                favorite = !currentFav,
            )
        }
    }

    fun recordVideoStarted(video: VideoItem) {
        viewModelScope.launch {
            catalogRepo.incrementVideoView(video.id, video.viewCount)
            userRepo.upsertLibraryItem(
                mediaId = video.id,
                mediaType = "VIDEO",
                title = video.title,
                scholarName = video.scholarName,
                coverUrl = video.thumbnailUrl,
                durationMs = video.durationSeconds * 1000L,
                incrementPlay = true,
            )
            userRepo.incrementUserStat(isDownload = false)
            userRepo.logAnalyticsEvent("VIDEO_VIEW", video.id, video.scholarId, video.title)
        }
    }

    fun saveVideoProgress(video: VideoItem, posMs: Long, durMs: Long) {
        viewModelScope.launch {
            userRepo.upsertLibraryItem(
                mediaId = video.id,
                mediaType = "VIDEO",
                title = video.title,
                scholarName = video.scholarName,
                coverUrl = video.thumbnailUrl,
                lastPositionMs = posMs,
                durationMs = durMs,
            )
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch { userRepo.markNotificationRead(notifId) }
    }

    fun clearHistory() {
        viewModelScope.launch { userRepo.clearListeningHistory() }
    }

    fun clearCache() {
        viewModelScope.launch { downloadManager.clearTemporaryCache() }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsRepo.setLanguage(language)
            userRepo.syncCurrentUserProfile(currentUser, language.code)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setDefaultPlaybackSpeed(speed: Float) {
        viewModelScope.launch {
            prefsRepo.setDefaultPlaybackSpeed(speed)
            playbackManager.setPlaybackSpeed(speed)
        }
    }

    fun setWifiOnlyDownloads(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setWifiOnlyDownloads(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setNotificationsEnabled(enabled) }
    }

    override fun onCleared() {
        super.onCleared()
        playbackManager.releasePlayer()
        connectivityObserver.unregister()
    }

    companion object {
        fun create(appContext: Context, currentUser: FirebaseUser): UserViewModel {
            val dbId = appContext.getString(R.string.firestore_database_id)
            val firestore = FirebaseFirestore.getInstance(dbId)
            val catalogRepo = CatalogRepository(firestore)
            val userRepo = UserRepository(firestore)
            val prefsRepo = PreferencesRepository(appContext)
            val offlineDb = OfflineDatabase.getInstance(appContext)
            val connectivity = NetworkConnectivityObserver(appContext)

            val downloadManager = DownloadAndCacheManager(
                context = appContext,
                downloadedDao = offlineDb.downloadedAudioDao(),
                streamCacheDao = offlineDb.streamCacheDao(),
                connectivityObserver = connectivity,
                onDownloadCompleted = { audio ->
                    catalogRepo.incrementAudioDownload(audio.id, audio.downloadCount)
                    userRepo.upsertLibraryItem(
                        mediaId = audio.id,
                        mediaType = "AUDIO",
                        title = audio.title,
                        scholarName = audio.scholarName,
                        coverUrl = audio.coverUrl,
                        downloaded = true,
                    )
                    userRepo.incrementUserStat(isDownload = true)
                    userRepo.logAnalyticsEvent("AUDIO_DOWNLOAD", audio.id, audio.scholarId, audio.title)
                },
            )

            val playbackManager = MediaPlaybackManager(
                context = appContext,
                downloadAndCacheManager = downloadManager,
                connectivityObserver = connectivity,
                onProgressPersist = { audio, posMs, durMs ->
                    userRepo.upsertLibraryItem(
                        mediaId = audio.id,
                        mediaType = "AUDIO",
                        title = audio.title,
                        scholarName = audio.scholarName,
                        coverUrl = audio.coverUrl,
                        lastPositionMs = posMs,
                        durationMs = durMs,
                    )
                },
                onPlayStarted = { audio ->
                    catalogRepo.incrementAudioPlay(audio.id, audio.playCount)
                    userRepo.upsertLibraryItem(
                        mediaId = audio.id,
                        mediaType = "AUDIO",
                        title = audio.title,
                        scholarName = audio.scholarName,
                        coverUrl = audio.coverUrl,
                        durationMs = audio.durationSeconds * 1000L,
                        incrementPlay = true,
                    )
                    userRepo.incrementUserStat(isDownload = false)
                    userRepo.logAnalyticsEvent("AUDIO_PLAY", audio.id, audio.scholarId, audio.title)
                },
            )

            return UserViewModel(
                catalogRepo = catalogRepo,
                userRepo = userRepo,
                prefsRepo = prefsRepo,
                downloadManager = downloadManager,
                playbackManager = playbackManager,
                connectivityObserver = connectivity,
                currentUser = currentUser,
            )
        }
    }
}
