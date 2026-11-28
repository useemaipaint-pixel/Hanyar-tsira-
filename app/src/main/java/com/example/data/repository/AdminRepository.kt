package com.example.data.repository

import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.ActivityLog
import com.example.data.model.AdminAccount
import com.example.data.model.AdminRole
import com.example.data.model.AnalyticsEvent
import com.example.data.model.Announcement
import com.example.data.model.AppSettings
import com.example.data.model.AudioItem
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.PlatformBootstrap
import com.example.data.model.Playlist
import com.example.data.model.Scholar
import com.example.data.model.UserProfile
import com.example.data.model.VideoItem
import com.example.security.PasscodeHasher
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

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Admin must be signed in with Google.")

    private fun actorName(): String =
        auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: auth.currentUser?.email ?: "Admin"

    private fun <T> Flow<T>.logAdminErrors(op: OperationType, path: String): Flow<T> = catch { error ->
        val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (fe == null && error is CancellationException) throw error
        if (auth.currentUser != null) handleFirestoreError(fe ?: error, op, path)
        throw error
    }

    // --- BOOTSTRAP & AUTHENTICATION ---

    fun observeBootstrap(): Flow<PlatformBootstrap?> =
        db.collection("platform_meta").document("bootstrap")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(PlatformBootstrap::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logAdminErrors(OperationType.GET, "platform_meta/bootstrap")

    fun observeMyAdminAccount(uid: String): Flow<AdminAccount?> =
        db.collection("admins").document(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(AdminAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .logAdminErrors(OperationType.GET, "admins/$uid")

    fun observeAllAdmins(): Flow<List<AdminAccount>> =
        db.collection("admins")
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAdminErrors(OperationType.LIST, "admins")

    suspend fun claimInitialSuperAdmin(passcode: String): Result<AdminAccount> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        if (passcode.length < 6) return Result.failure(IllegalArgumentException("Passcode must be at least 6 characters"))
        return try {
            val uid = user.uid
            val hashed = PasscodeHasher.hash(passcode)
            val batch = db.batch()
            val bootstrapRef = db.collection("platform_meta").document("bootstrap")
            val adminRef = db.collection("admins").document(uid)
            val settingsRef = db.collection("platform_meta").document("settings")

            batch.set(
                bootstrapRef,
                mapOf(
                    "claimed" to true,
                    "superAdminUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                adminRef,
                mapOf(
                    "uid" to uid,
                    "email" to (user.email ?: "admin@hanyartsira.app").take(160),
                    "displayName" to (user.displayName ?: "Super Admin").take(100),
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "role" to AdminRole.SUPER_ADMIN.name,
                    "active" to true,
                    "passcodeHash" to hashed.hashBase64,
                    "passcodeSalt" to hashed.saltBase64,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
            )
            batch.commit().await()

            // Initialize default platform_meta/settings on first claim
            if (!settingsRef.get().await().exists()) {
                settingsRef.set(
                    mapOf(
                        "appName" to "HANYAR TSIRA",
                        "tagline" to "Guidance for a Better Life",
                        "description" to "",
                        "supportedLanguages" to listOf("en", "ha", "ar", "ig", "yo"),
                        "defaultLanguage" to "en",
                        "allowDownloads" to true,
                        "allowStreaming" to true,
                        "notificationsEnabled" to true,
                        "maintenanceMode" to false,
                        "featuredSectionOrder" to listOf("banners", "quick_strip", "scholars", "audios", "videos", "categories", "recent", "continue", "downloads"),
                        "hiddenSections" to emptyList<String>(),
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            logActivity("SUPER_ADMIN_CLAIMED", "Initial Super Admin setup completed", uid)
            val created = adminRef.get().await()
                .toObject(AdminAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Admin document missing after claim"))
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "platform_meta/bootstrap")
            Result.failure(e)
        }
    }

    suspend fun changeOwnPasscode(newPasscode: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        if (newPasscode.length < 6) return Result.failure(IllegalArgumentException("Passcode must be at least 6 characters"))
        val docRef = db.collection("admins").document(uid)
        return try {
            val hashed = PasscodeHasher.hash(newPasscode)
            docRef.update(
                mapOf(
                    "passcodeHash" to hashed.hashBase64,
                    "passcodeSalt" to hashed.saltBase64,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            logActivity("PASSCODE_CHANGED", "Admin updated access passcode", uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveSubAdmin(
        targetUid: String,
        email: String,
        displayName: String,
        role: AdminRole,
        active: Boolean,
        passcode: String?,
        isNew: Boolean,
    ): Result<Unit> {
        val actorUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docRef = db.collection("admins").document(targetUid.trim())
        return try {
            if (isNew) {
                if (passcode.isNullOrBlank() || passcode.length < 6) {
                    return Result.failure(IllegalArgumentException("Passcode must be at least 6 characters"))
                }
                val hashed = PasscodeHasher.hash(passcode)
                docRef.set(
                    mapOf(
                        "uid" to targetUid.trim(),
                        "email" to email.trim().take(160),
                        "displayName" to displayName.trim().take(100),
                        "role" to role.name,
                        "active" to active,
                        "passcodeHash" to hashed.hashBase64,
                        "passcodeSalt" to hashed.saltBase64,
                        "createdBy" to actorUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                logActivity("ADMIN_CREATED", "Added admin ${displayName.trim()} (${role.label})", targetUid.trim())
            } else {
                val updates = mutableMapOf<String, Any>(
                    "email" to email.trim().take(160),
                    "displayName" to displayName.trim().take(100),
                    "role" to role.name,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (!passcode.isNullOrBlank()) {
                    val hashed = PasscodeHasher.hash(passcode)
                    updates["passcodeHash"] = hashed.hashBase64
                    updates["passcodeSalt"] = hashed.saltBase64
                }
                docRef.update(updates).await()
                logActivity("ADMIN_UPDATED", "Updated admin ${displayName.trim()} (${role.label})", targetUid.trim())
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSubAdmin(targetUid: String): Result<Unit> {
        val docRef = db.collection("admins").document(targetUid)
        return try {
            requireUid()
            docRef.delete().await()
            logActivity("ADMIN_REMOVED", "Removed admin access", targetUid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- USERS, ANALYTICS & AUDIT LOGS ---

    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAdminErrors(OperationType.LIST, "users")

    fun observeAllAnalyticsEvents(): Flow<List<AnalyticsEvent>> =
        db.collection("analytics_events")
            .snapshots()
            .map { snap ->
                snap.toObjects(AnalyticsEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAdminErrors(OperationType.LIST, "analytics_events")

    fun observeActivityLogs(): Flow<List<ActivityLog>> =
        db.collection("activity_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAdminErrors(OperationType.LIST, "activity_logs")

    suspend fun setUserStatus(userId: String, newStatus: String): Result<Unit> {
        val docRef = db.collection("users").document(userId)
        return try {
            requireUid()
            docRef.update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            logActivity("USER_STATUS", "Changed user status to $newStatus", userId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserAccount(userId: String): Result<Unit> {
        val docRef = db.collection("users").document(userId)
        return try {
            requireUid()
            docRef.delete().await()
            logActivity("USER_DELETED", "Deleted user account record", userId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- SCHOLARS CRUD ---

    suspend fun saveScholar(scholar: Scholar): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val isNew = scholar.id.isBlank()
        val docRef = if (isNew) db.collection("scholars").document() else db.collection("scholars").document(scholar.id)
        return try {
            if (isNew) {
                val payload = mapOf(
                    "name" to scholar.name.trim().take(120),
                    "bio" to scholar.bio.trim().take(300),
                    "description" to scholar.description.trim().take(3000),
                    "photoUrl" to scholar.photoUrl?.takeIf { it.isNotBlank() }?.take(500),
                    "categories" to scholar.categories.take(20),
                    "featured" to scholar.featured,
                    "active" to scholar.active,
                    "status" to scholar.status,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
                logActivity("SCHOLAR_ADDED", "Added scholar: ${scholar.name.trim()}", docRef.id)
            } else {
                val payload = mapOf(
                    "name" to scholar.name.trim().take(120),
                    "bio" to scholar.bio.trim().take(300),
                    "description" to scholar.description.trim().take(3000),
                    "photoUrl" to scholar.photoUrl?.takeIf { it.isNotBlank() }?.take(500),
                    "categories" to scholar.categories.take(20),
                    "featured" to scholar.featured,
                    "active" to scholar.active,
                    "status" to scholar.status,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(payload).await()
                logActivity("SCHOLAR_UPDATED", "Updated scholar: ${scholar.name.trim()}", docRef.id)
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteScholar(scholarId: String, name: String): Result<Unit> {
        val docRef = db.collection("scholars").document(scholarId)
        return try {
            requireUid()
            docRef.delete().await()
            logActivity("SCHOLAR_DELETED", "Deleted scholar: $name", scholarId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- CATEGORIES CRUD ---

    suspend fun saveCategory(category: Category): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val isNew = category.id.isBlank()
        val docRef = if (isNew) db.collection("categories").document() else db.collection("categories").document(category.id)
        return try {
            if (isNew) {
                val payload = mapOf(
                    "name" to category.name.trim().take(80),
                    "description" to category.description?.takeIf { it.isNotBlank() }?.take(400),
                    "iconKey" to category.iconKey?.takeIf { it.isNotBlank() }?.take(40),
                    "status" to category.status,
                    "sortOrder" to category.sortOrder.coerceAtLeast(0L),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
                logActivity("CATEGORY_ADDED", "Added category: ${category.name.trim()}", docRef.id)
            } else {
                val payload = mapOf(
                    "name" to category.name.trim().take(80),
                    "description" to category.description?.takeIf { it.isNotBlank() }?.take(400),
                    "iconKey" to category.iconKey?.takeIf { it.isNotBlank() }?.take(40),
                    "status" to category.status,
                    "sortOrder" to category.sortOrder.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(payload).await()
                logActivity("CATEGORY_UPDATED", "Updated category: ${category.name.trim()}", docRef.id)
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String, name: String): Result<Unit> {
        val docRef = db.collection("categories").document(categoryId)
        return try {
            requireUid()
            docRef.delete().await()
            logActivity("CATEGORY_DELETED", "Deleted category: $name", categoryId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- AUDIOS CRUD ---

    suspend fun saveAudio(audio: AudioItem): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val isNew = audio.id.isBlank()
        val docRef = if (isNew) db.collection("audios").document() else db.collection("audios").document(audio.id)
        return try {
            if (isNew) {
                val payload = mapOf(
                    "title" to audio.title.trim().take(160),
                    "description" to audio.description?.takeIf { it.isNotBlank() }?.take(3000),
                    "scholarId" to audio.scholarId,
                    "scholarName" to audio.scholarName.take(120),
                    "categoryId" to audio.categoryId?.takeIf { it.isNotBlank() },
                    "categoryName" to audio.categoryName?.takeIf { it.isNotBlank() }?.take(80),
                    "coverUrl" to audio.coverUrl?.takeIf { it.isNotBlank() }?.take(500),
                    "audioUrl" to audio.audioUrl.trim().take(800),
                    "durationSeconds" to audio.durationSeconds.coerceAtLeast(0L),
                    "fileSizeBytes" to audio.fileSizeBytes.coerceAtLeast(0L),
                    "featured" to audio.featured,
                    "status" to audio.status,
                    "scheduledAt" to audio.scheduledAt,
                    "playlistName" to audio.playlistName?.takeIf { it.isNotBlank() }?.take(120),
                    "sortOrder" to audio.sortOrder.coerceAtLeast(0L),
                    "playCount" to 0L,
                    "downloadCount" to 0L,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
                logActivity("AUDIO_UPLOADED", "Uploaded audio: ${audio.title.trim()}", docRef.id)
            } else {
                val payload = mapOf(
                    "title" to audio.title.trim().take(160),
                    "description" to audio.description?.takeIf { it.isNotBlank() }?.take(3000),
                    "scholarId" to audio.scholarId,
                    "scholarName" to audio.scholarName.take(120),
                    "categoryId" to audio.categoryId?.takeIf { it.isNotBlank() },
                    "categoryName" to audio.categoryName?.takeIf { it.isNotBlank() }?.take(80),
                    "coverUrl" to audio.coverUrl?.takeIf { it.isNotBlank() }?.take(500),
                    "audioUrl" to audio.audioUrl.trim().take(800),
                    "durationSeconds" to audio.durationSeconds.coerceAtLeast(0L),
                    "fileSizeBytes" to audio.fileSizeBytes.coerceAtLeast(0L),
                    "featured" to audio.featured,
                    "status" to audio.status,
                    "scheduledAt" to audio.scheduledAt,
                    "playlistName" to audio.playlistName?.takeIf { it.isNotBlank() }?.take(120),
                    "sortOrder" to audio.sortOrder.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(payload).await()
                logActivity("AUDIO_UPDATED", "Updated audio: ${audio.title.trim()}", docRef.id)
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAudio(audioId: String, title: String): Result<Unit> {
        val docRef = db.collection("audios").document(audioId)
        return try {
            requireUid()
            docRef.delete().await()
            logActivity("AUDIO_DELETED", "Deleted audio: $title", audioId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- VIDEOS CRUD ---

    suspend fun saveVideo(video: VideoItem): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val isNew = video.id.isBlank()
        val docRef = if (isNew) db.collection("videos").document() else db.collection("videos").document(video.id)
        return try {
            if (isNew) {
                val payload = mapOf(
                    "title" to video.title.trim().take(160),
                    "description" to video.description?.takeIf { it.isNotBlank() }?.take(3000),
                    "scholarId" to video.scholarId,
                    "scholarName" to video.scholarName.take(120),
                    "categoryId" to video.categoryId?.takeIf { it.isNotBlank() },
                    "categoryName" to video.categoryName?.takeIf { it.isNotBlank() }?.take(80),
                    "thumbnailUrl" to video.thumbnailUrl?.takeIf { it.isNotBlank() }?.take(500),
                    "videoUrl" to video.videoUrl.trim().take(800),
                    "hdVideoUrl" to video.hdVideoUrl?.takeIf { it.isNotBlank() }?.take(800),
                    "sdVideoUrl" to video.sdVideoUrl?.takeIf { it.isNotBlank() }?.take(800),
                    "durationSeconds" to video.durationSeconds.coerceAtLeast(0L),
                    "fileSizeBytes" to video.fileSizeBytes.coerceAtLeast(0L),
                    "featured" to video.featured,
                    "status" to video.status,
                    "scheduledAt" to video.scheduledAt,
                    "viewCount" to 0L,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
                logActivity("VIDEO_UPLOADED", "Uploaded video: ${video.title.trim()}", docRef.id)
            } else {
                val payload = mapOf(
                    "title" to video.title.trim().take(160),
                    "description" to video.description?.takeIf { it.isNotBlank() }?.take(3000),
                    "scholarId" to video.scholarId,
                    "scholarName" to video.scholarName.take(120),
                    "categoryId" to video.categoryId?.takeIf { it.isNotBlank() },
                    "categoryName" to video.categoryName?.takeIf { it.isNotBlank() }?.take(80),
                    "thumbnailUrl" to video.thumbnailUrl?.takeIf { it.isNotBlank() }?.take(500),
                    "videoUrl" to video.videoUrl.trim().take(800),
                    "hdVideoUrl" to video.hdVideoUrl?.takeIf { it.isNotBlank() }?.take(800),
                    "sdVideoUrl" to video.sdVideoUrl?.takeIf { it.isNotBlank() }?.take(800),
                    "durationSeconds" to video.durationSeconds.coerceAtLeast(0L),
                    "fileSizeBytes" to video.fileSizeBytes.coerceAtLeast(0L),
                    "featured" to video.featured,
                    "status" to video.status,
                    "scheduledAt" to video.scheduledAt,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(payload).await()
                logActivity("VIDEO_UPDATED", "Updated video: ${video.title.trim()}", docRef.id)
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteVideo(videoId: String, title: String): Result<Unit> {
        val docRef = db.collection("videos").document(videoId)
        return try {
            requireUid()
            docRef.delete().await()
            logActivity("VIDEO_DELETED", "Deleted video: $title", videoId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- PLAYLISTS, BANNERS, ANNOUNCEMENTS, NOTIFICATIONS, SETTINGS ---

    suspend fun savePlaylist(playlist: Playlist): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val isNew = playlist.id.isBlank()
        val docRef = if (isNew) db.collection("playlists").document() else db.collection("playlists").document(playlist.id)
        return try {
            if (isNew) {
                val payload = mapOf(
                    "title" to playlist.title.trim().take(120),
                    "description" to playlist.description?.takeIf { it.isNotBlank() }?.take(500),
                    "audioIds" to playlist.audioIds.take(100),
                    "coverUrl" to playlist.coverUrl?.takeIf { it.isNotBlank() }?.take(500),
                    "status" to playlist.status,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "title" to playlist.title.trim().take(120),
                    "description" to playlist.description?.takeIf { it.isNotBlank() }?.take(500),
                    "audioIds" to playlist.audioIds.take(100),
                    "coverUrl" to playlist.coverUrl?.takeIf { it.isNotBlank() }?.take(500),
                    "status" to playlist.status,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(payload).await()
            }
            logActivity("PLAYLIST_SAVED", "Saved playlist: ${playlist.title.trim()}", docRef.id)
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        val docRef = db.collection("playlists").document(playlistId)
        return try {
            requireUid()
            docRef.delete().await()
            logActivity("PLAYLIST_DELETED", "Deleted playlist", playlistId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveBanner(banner: Banner): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val isNew = banner.id.isBlank()
        val docRef = if (isNew) db.collection("banners").document() else db.collection("banners").document(banner.id)
        return try {
            if (isNew) {
                val payload = mapOf(
                    "title" to banner.title.trim().take(120),
                    "subtitle" to banner.subtitle?.takeIf { it.isNotBlank() }?.take(200),
                    "description" to banner.description?.takeIf { it.isNotBlank() }?.take(400),
                    "imageUrl" to banner.imageUrl?.takeIf { it.isNotBlank() }?.take(500),
                    "ctaLabel" to banner.ctaLabel?.takeIf { it.isNotBlank() }?.take(50),
                    "targetRoute" to banner.targetRoute?.takeIf { it.isNotBlank() }?.take(100),
                    "sortOrder" to banner.sortOrder.coerceAtLeast(0L),
                    "status" to banner.status,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "title" to banner.title.trim().take(120),
                    "subtitle" to banner.subtitle?.takeIf { it.isNotBlank() }?.take(200),
                    "description" to banner.description?.takeIf { it.isNotBlank() }?.take(400),
                    "imageUrl" to banner.imageUrl?.takeIf { it.isNotBlank() }?.take(500),
                    "ctaLabel" to banner.ctaLabel?.takeIf { it.isNotBlank() }?.take(50),
                    "targetRoute" to banner.targetRoute?.takeIf { it.isNotBlank() }?.take(100),
                    "sortOrder" to banner.sortOrder.coerceAtLeast(0L),
                    "status" to banner.status,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(payload).await()
            }
            logActivity("BANNER_SAVED", "Saved homepage banner: ${banner.title.trim()}", docRef.id)
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteBanner(bannerId: String): Result<Unit> {
        val docRef = db.collection("banners").document(bannerId)
        return try {
            requireUid()
            docRef.delete().await()
            logActivity("BANNER_DELETED", "Deleted homepage banner", bannerId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveAnnouncement(announcement: Announcement): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val isNew = announcement.id.isBlank()
        val docRef = if (isNew) db.collection("announcements").document() else db.collection("announcements").document(announcement.id)
        return try {
            if (isNew) {
                docRef.set(
                    mapOf(
                        "title" to announcement.title.trim().take(140),
                        "message" to announcement.message.trim().take(1000),
                        "status" to announcement.status,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to announcement.title.trim().take(140),
                        "message" to announcement.message.trim().take(1000),
                        "status" to announcement.status,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            logActivity("ANNOUNCEMENT_SAVED", "Saved announcement: ${announcement.title.trim()}", docRef.id)
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(id: String): Result<Unit> {
        val docRef = db.collection("announcements").document(id)
        return try {
            requireUid()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendNotification(
        title: String,
        body: String,
        type: String,
        targetType: String,
        targetUserId: String?,
        referenceId: String?,
        scheduledAt: Timestamp?,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val status = if (scheduledAt != null) "SCHEDULED" else "SENT"
        val docRef = db.collection("notifications").document()
        return try {
            val payload = mapOf(
                "title" to title.trim().take(140),
                "body" to body.trim().take(1000),
                "type" to type,
                "targetType" to targetType,
                "targetUserId" to targetUserId?.takeIf { it.isNotBlank() },
                "referenceId" to referenceId?.takeIf { it.isNotBlank() },
                "status" to status,
                "scheduledAt" to scheduledAt,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()

            if (targetType == "USER" && !targetUserId.isNullOrBlank() && status == "SENT") {
                db.collection("users").document(targetUserId).collection("notifications")
                    .document(docRef.id)
                    .set(
                        mapOf(
                            "title" to title.trim().take(140),
                            "body" to body.trim().take(1000),
                            "type" to type,
                            "referenceId" to referenceId?.takeIf { it.isNotBlank() },
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ).filterValues { it != null } as Map<String, Any>
                    ).await()
            }

            logActivity("NOTIFICATION_SENT", "Notification ($targetType): ${title.trim()}", docRef.id)
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveAppSettings(settings: AppSettings): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docRef = db.collection("platform_meta").document("settings")
        return try {
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "appName" to settings.appName.trim().ifBlank { "HANYAR TSIRA" }.take(80),
                "tagline" to settings.tagline.trim().take(120),
                "description" to settings.description.trim().take(1000),
                "supportedLanguages" to settings.supportedLanguages.take(10),
                "defaultLanguage" to settings.defaultLanguage,
                "allowDownloads" to settings.allowDownloads,
                "allowStreaming" to settings.allowStreaming,
                "notificationsEnabled" to settings.notificationsEnabled,
                "maintenanceMode" to settings.maintenanceMode,
                "featuredSectionOrder" to settings.featuredSectionOrder.take(12),
                "hiddenSections" to settings.hiddenSections.take(12),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            settings.logoUrl?.takeIf { it.isNotBlank() }?.let { payload["logoUrl"] = it.take(500) }
            settings.contactEmail?.takeIf { it.isNotBlank() }?.let { payload["contactEmail"] = it.take(150) }
            settings.contactPhone?.takeIf { it.isNotBlank() }?.let { payload["contactPhone"] = it.take(40) }
            settings.websiteUrl?.takeIf { it.isNotBlank() }?.let { payload["websiteUrl"] = it.take(300) }
            settings.youtubeUrl?.takeIf { it.isNotBlank() }?.let { payload["youtubeUrl"] = it.take(300) }
            settings.telegramUrl?.takeIf { it.isNotBlank() }?.let { payload["telegramUrl"] = it.take(300) }
            settings.privacyPolicy?.takeIf { it.isNotBlank() }?.let { payload["privacyPolicy"] = it.take(5000) }
            settings.termsAndConditions?.takeIf { it.isNotBlank() }?.let { payload["termsAndConditions"] = it.take(5000) }

            if (!existing.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            logActivity("SETTINGS_UPDATED", "Updated platform app settings", "settings")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun logActivity(actionType: String, description: String, targetId: String? = null) {
        val uid = auth.currentUser?.uid ?: return
        val docRef = db.collection("activity_logs").document()
        try {
            val payload = mapOf(
                "actorUid" to uid,
                "actorName" to actorName().take(120),
                "actionType" to actionType.take(60),
                "description" to description.take(300),
                "targetId" to targetId?.take(128),
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
        }
    }
}
