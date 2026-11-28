package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

enum class DownloadStatus {
    QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED, CANCELLED
}

@Entity(tableName = "downloaded_audios")
data class DownloadedAudioEntity(
    @PrimaryKey val audioId: String,
    val title: String,
    val scholarName: String,
    val categoryName: String,
    val coverUrl: String?,
    val audioUrl: String,
    val localFilePath: String,
    val durationSeconds: Long,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val progressPercent: Int,
    val status: String, // DownloadStatus.name
    val downloadedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "stream_cache")
data class StreamCacheEntity(
    @PrimaryKey val audioId: String,
    val title: String,
    val cacheFilePath: String,
    val cachedBytes: Long,
    val completeStreamCached: Boolean = false,
    val lastAccessedMillis: Long = System.currentTimeMillis(),
)

@Dao
interface DownloadedAudioDao {
    @Query("SELECT * FROM downloaded_audios ORDER BY downloadedAtMillis DESC")
    fun observeAll(): Flow<List<DownloadedAudioEntity>>

    @Query("SELECT * FROM downloaded_audios WHERE status = 'COMPLETED' ORDER BY downloadedAtMillis DESC")
    fun observeCompleted(): Flow<List<DownloadedAudioEntity>>

    @Query("SELECT * FROM downloaded_audios WHERE audioId = :audioId LIMIT 1")
    suspend fun getById(audioId: String): DownloadedAudioEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadedAudioEntity)

    @Query("DELETE FROM downloaded_audios WHERE audioId = :audioId")
    suspend fun deleteById(audioId: String)

    @Query("DELETE FROM downloaded_audios")
    suspend fun deleteAll()
}

@Dao
interface StreamCacheDao {
    @Query("SELECT * FROM stream_cache ORDER BY lastAccessedMillis DESC")
    fun observeAll(): Flow<List<StreamCacheEntity>>

    @Query("SELECT * FROM stream_cache WHERE audioId = :audioId LIMIT 1")
    suspend fun getById(audioId: String): StreamCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StreamCacheEntity)

    @Query("DELETE FROM stream_cache WHERE audioId = :audioId")
    suspend fun deleteById(audioId: String)

    @Query("DELETE FROM stream_cache")
    suspend fun clearAll()
}

@Database(
    entities = [DownloadedAudioEntity::class, StreamCacheEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class OfflineDatabase : RoomDatabase() {
    abstract fun downloadedAudioDao(): DownloadedAudioDao
    abstract fun streamCacheDao(): StreamCacheDao

    companion object {
        @Volatile
        private var INSTANCE: OfflineDatabase? = null

        fun getInstance(context: Context): OfflineDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OfflineDatabase::class.java,
                    "hanyar_tsira_offline.db"
                ).build().also { INSTANCE = it }
            }
    }
}
