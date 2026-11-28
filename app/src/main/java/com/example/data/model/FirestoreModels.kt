package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AdminRole(val label: String) {
    SUPER_ADMIN("Super Admin"),
    CONTENT_MANAGER("Content Manager"),
    NOTIFICATION_MANAGER("Notification Manager"),
    MODERATOR("Moderator");

    companion object {
        fun fromRaw(raw: String?): AdminRole =
            entries.firstOrNull { it.name == raw } ?: MODERATOR
    }
}

enum class PublishStatus {
    PUBLISHED, DRAFT, SCHEDULED;

    companion object {
        fun fromRaw(raw: String?): PublishStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

@Keep
@IgnoreExtraProperties
data class PlatformBootstrap(
    @DocumentId val id: String = "",
    val claimed: Boolean = false,
    val superAdminUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val appName: String = "HANYAR TSIRA",
    val tagline: String = "Guidance for a Better Life",
    val description: String = "",
    val logoUrl: String? = null,
    val contactEmail: String? = null,
    val contactPhone: String? = null,
    val websiteUrl: String? = null,
    val youtubeUrl: String? = null,
    val telegramUrl: String? = null,
    val supportedLanguages: List<String> = listOf("en", "ha", "ar", "ig", "yo"),
    val defaultLanguage: String = "en",
    val allowDownloads: Boolean = true,
    val allowStreaming: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    val featuredSectionOrder: List<String> = listOf(
        "banners", "quick_strip", "scholars", "audios", "videos", "categories", "recent", "continue", "downloads"
    ),
    val hiddenSections: List<String> = emptyList(),
    val privacyPolicy: String? = null,
    val termsAndConditions: String? = null,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminAccount(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val role: String = AdminRole.MODERATOR.name,
    val active: Boolean = true,
    val passcodeHash: String = "",
    val passcodeSalt: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedRole(): AdminRole = AdminRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val status: String = "ACTIVE",
    val preferredLanguage: String = "en",
    val totalPlays: Long = 0L,
    val totalDownloads: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String? = null,
    val iconKey: String? = null,
    val status: String = "PUBLISHED",
    val sortOrder: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Scholar(
    @DocumentId val id: String = "",
    val name: String = "",
    val bio: String = "",
    val description: String = "",
    val photoUrl: String? = null,
    val categories: List<String> = emptyList(),
    val featured: Boolean = false,
    val active: Boolean = true,
    val status: String = "PUBLISHED",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AudioItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String? = null,
    val scholarId: String = "",
    val scholarName: String = "",
    val categoryId: String? = null,
    val categoryName: String? = null,
    val coverUrl: String? = null,
    val audioUrl: String = "",
    val durationSeconds: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val featured: Boolean = false,
    val status: String = "PUBLISHED",
    val scheduledAt: Timestamp? = null,
    val playlistName: String? = null,
    val sortOrder: Long = 0L,
    val playCount: Long = 0L,
    val downloadCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VideoItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String? = null,
    val scholarId: String = "",
    val scholarName: String = "",
    val categoryId: String? = null,
    val categoryName: String? = null,
    val thumbnailUrl: String? = null,
    val videoUrl: String = "",
    val hdVideoUrl: String? = null,
    val sdVideoUrl: String? = null,
    val durationSeconds: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val featured: Boolean = false,
    val status: String = "PUBLISHED",
    val scheduledAt: Timestamp? = null,
    val viewCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Playlist(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String? = null,
    val audioIds: List<String> = emptyList(),
    val coverUrl: String? = null,
    val status: String = "PUBLISHED",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Banner(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String? = null,
    val description: String? = null,
    val imageUrl: String? = null,
    val ctaLabel: String? = null,
    val targetRoute: String? = null,
    val sortOrder: Long = 0L,
    val status: String = "PUBLISHED",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val status: String = "PUBLISHED",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "ANNOUNCEMENT",
    val targetType: String = "ALL",
    val targetUserId: String? = null,
    val referenceId: String? = null,
    val status: String = "SENT",
    val scheduledAt: Timestamp? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserLibraryItem(
    @DocumentId val id: String = "",
    val mediaId: String = "",
    val mediaType: String = "AUDIO",
    val title: String = "",
    val scholarName: String = "",
    val coverUrl: String? = null,
    val favorite: Boolean = false,
    val lastPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val downloaded: Boolean = false,
    val playCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "ANNOUNCEMENT",
    val referenceId: String? = null,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AnalyticsEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventType: String = "AUDIO_PLAY",
    val mediaId: String? = null,
    val scholarId: String? = null,
    val title: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actionType: String = "",
    val description: String = "",
    val targetId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)
