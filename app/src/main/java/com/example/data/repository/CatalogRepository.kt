package com.example.data.repository

import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.Announcement
import com.example.data.model.AppSettings
import com.example.data.model.AudioItem
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.NotificationItem
import com.example.data.model.Playlist
import com.example.data.model.Scholar
import com.example.data.model.VideoItem
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CatalogRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser != null) {
            handleFirestoreError(ex, op, path)
        }
        throw error
    }

    // --- PUBLIC USER-FACING STREAMS (must match rules: status == PUBLISHED / SENT) ---

    fun observePublishedScholars(): Flow<List<Scholar>> =
        db.collection("scholars")
            .whereEqualTo("status", "PUBLISHED")
            .snapshots()
            .map { snap ->
                snap.toObjects(Scholar::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.active }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "scholars")

    fun observePublishedAudios(): Flow<List<AudioItem>> =
        db.collection("audios")
            .whereEqualTo("status", "PUBLISHED")
            .snapshots()
            .map { snap ->
                snap.toObjects(AudioItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<AudioItem> { it.sortOrder }.thenByDescending { it.createdAt ?: Timestamp(0, 0) })
            }
            .logFirestoreErrors(OperationType.LIST, "audios")

    fun observePublishedVideos(): Flow<List<VideoItem>> =
        db.collection("videos")
            .whereEqualTo("status", "PUBLISHED")
            .snapshots()
            .map { snap ->
                snap.toObjects(VideoItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "videos")

    fun observePublishedCategories(): Flow<List<Category>> =
        db.collection("categories")
            .whereEqualTo("status", "PUBLISHED")
            .snapshots()
            .map { snap ->
                snap.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .logFirestoreErrors(OperationType.LIST, "categories")

    fun observePublishedPlaylists(): Flow<List<Playlist>> =
        db.collection("playlists")
            .whereEqualTo("status", "PUBLISHED")
            .snapshots()
            .map { snap ->
                snap.toObjects(Playlist::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "playlists")

    fun observePublishedBanners(): Flow<List<Banner>> =
        db.collection("banners")
            .whereEqualTo("status", "PUBLISHED")
            .snapshots()
            .map { snap ->
                snap.toObjects(Banner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .logFirestoreErrors(OperationType.LIST, "banners")

    fun observePublishedAnnouncements(): Flow<List<Announcement>> =
        db.collection("announcements")
            .whereEqualTo("status", "PUBLISHED")
            .snapshots()
            .map { snap ->
                snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "announcements")

    fun observeSentNotifications(): Flow<List<NotificationItem>> =
        db.collection("notifications")
            .whereEqualTo("status", "SENT")
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "notifications")

    fun observeAppSettings(): Flow<AppSettings> =
        db.collection("platform_meta").document("settings")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AppSettings()
                } else {
                    AppSettings()
                }
            }
            .logFirestoreErrors(OperationType.GET, "platform_meta/settings")

    // --- ADMIN STREAMS (all statuses) ---

    fun observeAllScholarsAdmin(): Flow<List<Scholar>> =
        db.collection("scholars")
            .snapshots()
            .map { snap ->
                snap.toObjects(Scholar::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "scholars")

    fun observeAllAudiosAdmin(): Flow<List<AudioItem>> =
        db.collection("audios")
            .snapshots()
            .map { snap ->
                snap.toObjects(AudioItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<AudioItem> { it.sortOrder }.thenByDescending { it.createdAt ?: Timestamp(0, 0) })
            }
            .logFirestoreErrors(OperationType.LIST, "audios")

    fun observeAllVideosAdmin(): Flow<List<VideoItem>> =
        db.collection("videos")
            .snapshots()
            .map { snap ->
                snap.toObjects(VideoItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "videos")

    fun observeAllCategoriesAdmin(): Flow<List<Category>> =
        db.collection("categories")
            .snapshots()
            .map { snap ->
                snap.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .logFirestoreErrors(OperationType.LIST, "categories")

    fun observeAllPlaylistsAdmin(): Flow<List<Playlist>> =
        db.collection("playlists")
            .snapshots()
            .map { snap ->
                snap.toObjects(Playlist::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "playlists")

    fun observeAllBannersAdmin(): Flow<List<Banner>> =
        db.collection("banners")
            .snapshots()
            .map { snap ->
                snap.toObjects(Banner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .logFirestoreErrors(OperationType.LIST, "banners")

    fun observeAllAnnouncementsAdmin(): Flow<List<Announcement>> =
        db.collection("announcements")
            .snapshots()
            .map { snap ->
                snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "announcements")

    fun observeAllNotificationsAdmin(): Flow<List<NotificationItem>> =
        db.collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logFirestoreErrors(OperationType.LIST, "notifications")

    // --- USER COUNTER INCREMENTS (+1 only per rules) ---

    suspend fun incrementAudioPlay(audioId: String, currentCount: Long): Result<Unit> {
        val path = "audios/$audioId"
        return try {
            requireUid()
            db.collection("audios").document(audioId).update(
                mapOf(
                    "playCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementAudioDownload(audioId: String, currentCount: Long): Result<Unit> {
        val path = "audios/$audioId"
        return try {
            requireUid()
            db.collection("audios").document(audioId).update(
                mapOf(
                    "downloadCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementVideoView(videoId: String, currentCount: Long): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            requireUid()
            db.collection("videos").document(videoId).update(
                mapOf(
                    "viewCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
