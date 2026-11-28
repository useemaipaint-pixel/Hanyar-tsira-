package com.example.data.repository

import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.AnalyticsEvent
import com.example.data.model.UserLibraryItem
import com.example.data.model.UserNotification
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    suspend fun syncCurrentUserProfile(user: FirebaseUser, preferredLanguage: String): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Hanyar Tsira User").take(120),
                    "email" to user.email?.take(160),
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "status" to "ACTIVE",
                    "preferredLanguage" to preferredLanguage,
                    "totalPlays" to 0L,
                    "totalDownloads" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
                logAnalyticsEvent(
                    eventType = "USER_REGISTER",
                    mediaId = null,
                    scholarId = null,
                    title = user.displayName ?: "New User",
                )
            } else {
                val updatePayload = mapOf(
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() }
                        ?: snap.getString("displayName") ?: "Hanyar Tsira User").take(120),
                    "email" to (user.email ?: snap.getString("email"))?.take(160),
                    "photoUrl" to (user.photoUrl?.toString() ?: snap.getString("photoUrl"))?.take(500),
                    "preferredLanguage" to preferredLanguage,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMyProfile(): Flow<UserProfile?> = flow {
        val uid = requireUid()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeMyLibrary(): Flow<List<UserLibraryItem>> = flow {
        val uid = requireUid()
        val path = "users/$uid/library"
        emitAll(
            db.collection("users").document(uid).collection("library")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserLibraryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMyNotifications(): Flow<List<UserNotification>> = flow {
        val uid = requireUid()
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun upsertLibraryItem(
        mediaId: String,
        mediaType: String,
        title: String,
        scholarName: String,
        coverUrl: String?,
        favorite: Boolean? = null,
        lastPositionMs: Long? = null,
        durationMs: Long? = null,
        downloaded: Boolean? = null,
        incrementPlay: Boolean = false,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docId = "${mediaType.lowercase()}_$mediaId"
        val docRef = db.collection("users").document(uid).collection("library").document(docId)
        return try {
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "mediaId" to mediaId,
                    "mediaType" to mediaType,
                    "title" to title.take(160),
                    "scholarName" to scholarName.take(120),
                    "coverUrl" to coverUrl?.take(500),
                    "favorite" to (favorite ?: false),
                    "lastPositionMs" to (lastPositionMs ?: 0L).coerceAtLeast(0L),
                    "durationMs" to (durationMs ?: 0L).coerceAtLeast(0L),
                    "downloaded" to (downloaded ?: false),
                    "playCount" to if (incrementPlay) 1L else 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                val currentPlays = existing.getLong("playCount") ?: 0L
                val payload = mutableMapOf<String, Any>(
                    "title" to title.take(160),
                    "scholarName" to scholarName.take(120),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                coverUrl?.let { payload["coverUrl"] = it.take(500) }
                favorite?.let { payload["favorite"] = it }
                lastPositionMs?.let { payload["lastPositionMs"] = it.coerceAtLeast(0L) }
                durationMs?.let { payload["durationMs"] = it.coerceAtLeast(0L) }
                downloaded?.let { payload["downloaded"] = it }
                if (incrementPlay) payload["playCount"] = currentPlays + 1L
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun clearListeningHistory(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/library"
        return try {
            val snap = db.collection("users").document(uid).collection("library").get().await()
            val batch = db.batch()
            snap.documents.forEach { doc ->
                batch.update(
                    doc.reference,
                    mapOf(
                        "lastPositionMs" to 0L,
                        "playCount" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docRef = db.collection("users").document(uid).collection("notifications").document(notifId)
        return try {
            docRef.update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun incrementUserStat(isDownload: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docRef = db.collection("users").document(uid)
        return try {
            val field = if (isDownload) "totalDownloads" else "totalPlays"
            docRef.update(
                mapOf(
                    field to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun logAnalyticsEvent(
        eventType: String,
        mediaId: String?,
        scholarId: String?,
        title: String?,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docRef = db.collection("analytics_events").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "eventType" to eventType,
                "mediaId" to mediaId?.take(128),
                "scholarId" to scholarId?.take(128),
                "title" to title?.take(160),
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }
}
