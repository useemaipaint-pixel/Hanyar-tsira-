package com.example.media

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.local.DownloadStatus
import com.example.data.local.DownloadedAudioDao
import com.example.data.local.DownloadedAudioEntity
import com.example.data.local.StreamCacheDao
import com.example.data.local.StreamCacheEntity
import com.example.data.model.AudioItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class StorageStats(
    val downloadedFilesCount: Int = 0,
    val downloadedBytes: Long = 0L,
    val cacheFilesCount: Int = 0,
    val cacheBytes: Long = 0L,
)

class DownloadAndCacheManager(
    private val context: Context,
    private val downloadedDao: DownloadedAudioDao,
    private val streamCacheDao: StreamCacheDao,
    private val connectivityObserver: NetworkConnectivityObserver,
    private val onDownloadCompleted: suspend (AudioItem) -> Unit = {},
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val downloadsDir = File(context.filesDir, "downloads").apply { mkdirs() }
    private val cacheDir = File(context.cacheDir, "stream_cache").apply { mkdirs() }

    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val pausedIds = ConcurrentHashMap.newKeySet<String>()
    private val cancelledIds = ConcurrentHashMap.newKeySet<String>()

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val downloadsFlow: Flow<List<DownloadedAudioEntity>> = downloadedDao.observeAll()
    val streamCacheFlow: Flow<List<StreamCacheEntity>> = streamCacheDao.observeAll()

    init {
        scope.launch { refreshStorageStats() }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    suspend fun getCompletedDownloadPath(audioId: String): String? = withContext(Dispatchers.IO) {
        val entity = downloadedDao.getById(audioId) ?: return@withContext null
        if (entity.status == DownloadStatus.COMPLETED.name && File(entity.localFilePath).exists()) {
            entity.localFilePath
        } else null
    }

    suspend fun getCachedStreamPath(audioId: String): String? = withContext(Dispatchers.IO) {
        val entity = streamCacheDao.getById(audioId) ?: return@withContext null
        val file = File(entity.cacheFilePath)
        if (file.exists() && file.length() > 0L) entity.cacheFilePath else null
    }

    fun enqueueDownload(audio: AudioItem, wifiOnly: Boolean) {
        scope.launch {
            if (wifiOnly && !connectivityObserver.isWifiConnected()) {
                _statusBanner.value = "Wi-Fi only downloads enabled. Connect to Wi-Fi to download."
                return@launch
            }
            // Duplicate detection
            val existing = downloadedDao.getById(audio.id)
            if (existing != null && existing.status == DownloadStatus.COMPLETED.name && File(existing.localFilePath).exists()) {
                _statusBanner.value = "Already downloaded: ${audio.title}"
                return@launch
            }
            if (activeJobs[audio.id]?.isActive == true) return@launch

            pausedIds.remove(audio.id)
            cancelledIds.remove(audio.id)
            val destFile = File(downloadsDir, "${audio.id}.audio")

            downloadedDao.upsert(
                DownloadedAudioEntity(
                    audioId = audio.id,
                    title = audio.title,
                    scholarName = audio.scholarName,
                    categoryName = audio.categoryName ?: "",
                    coverUrl = audio.coverUrl,
                    audioUrl = audio.audioUrl,
                    localFilePath = destFile.absolutePath,
                    durationSeconds = audio.durationSeconds,
                    totalBytes = audio.fileSizeBytes,
                    downloadedBytes = if (destFile.exists()) destFile.length() else 0L,
                    progressPercent = 0,
                    status = DownloadStatus.QUEUED.name,
                )
            )
            startDownloadJob(audio, destFile)
        }
    }

    fun downloadAll(audios: List<AudioItem>, wifiOnly: Boolean) {
        audios.forEach { enqueueDownload(it, wifiOnly) }
    }

    fun pauseDownload(audioId: String) {
        pausedIds.add(audioId)
        activeJobs[audioId]?.cancel()
        scope.launch {
            downloadedDao.getById(audioId)?.let {
                downloadedDao.upsert(it.copy(status = DownloadStatus.PAUSED.name))
            }
        }
    }

    fun resumeDownload(audio: AudioItem, wifiOnly: Boolean) {
        pausedIds.remove(audio.id)
        enqueueDownload(audio, wifiOnly)
    }

    fun cancelDownload(audioId: String) {
        cancelledIds.add(audioId)
        activeJobs[audioId]?.cancel()
        scope.launch {
            downloadedDao.getById(audioId)?.let {
                File(it.localFilePath).delete()
            }
            downloadedDao.deleteById(audioId)
            refreshStorageStats()
        }
    }

    fun deleteDownloadedAudio(audioId: String) {
        activeJobs[audioId]?.cancel()
        scope.launch {
            downloadedDao.getById(audioId)?.let {
                File(it.localFilePath).delete()
            }
            downloadedDao.deleteById(audioId)
            refreshStorageStats()
        }
    }

    private fun startDownloadJob(audio: AudioItem, destFile: File) {
        val job = scope.launch {
            try {
                val url = audio.audioUrl
                if (url.startsWith("content://")) {
                    // Copy local SAF file into app-private offline storage
                    val entity = downloadedDao.getById(audio.id) ?: return@launch
                    downloadedDao.upsert(entity.copy(status = DownloadStatus.DOWNLOADING.name))
                    context.contentResolver.openInputStream(Uri.parse(url))?.use { input ->
                        FileOutputStream(destFile).use { output ->
                            val buf = ByteArray(16 * 1024)
                            var total = 0L
                            while (true) {
                                if (pausedIds.contains(audio.id) || cancelledIds.contains(audio.id)) break
                                val read = input.read(buf)
                                if (read <= 0) break
                                output.write(buf, 0, read)
                                total += read
                            }
                            if (!pausedIds.contains(audio.id) && !cancelledIds.contains(audio.id)) {
                                downloadedDao.upsert(
                                    entity.copy(
                                        downloadedBytes = total,
                                        totalBytes = total,
                                        progressPercent = 100,
                                        status = DownloadStatus.COMPLETED.name,
                                        downloadedAtMillis = System.currentTimeMillis(),
                                    )
                                )
                                onDownloadCompleted(audio)
                            }
                        }
                    } ?: run {
                        downloadedDao.upsert(entity.copy(status = DownloadStatus.FAILED.name))
                    }
                    refreshStorageStats()
                    return@launch
                }

                val existingBytes = if (destFile.exists()) destFile.length() else 0L
                val reqBuilder = Request.Builder().url(url)
                if (existingBytes > 0L) {
                    reqBuilder.addHeader("Range", "bytes=$existingBytes-")
                }
                val response = okHttp.newCall(reqBuilder.build()).execute()
                if (!response.isSuccessful && response.code != 206) {
                    downloadedDao.getById(audio.id)?.let {
                        downloadedDao.upsert(it.copy(status = DownloadStatus.FAILED.name))
                    }
                    response.close()
                    return@launch
                }

                val isPartial = response.code == 206
                val contentLength = response.body?.contentLength() ?: -1L
                val totalBytes = if (isPartial && contentLength > 0) existingBytes + contentLength else contentLength.coerceAtLeast(audio.fileSizeBytes)
                val bodyStream = response.body?.byteStream() ?: run {
                    response.close()
                    return@launch
                }

                val entity = downloadedDao.getById(audio.id) ?: return@launch
                downloadedDao.upsert(
                    entity.copy(
                        totalBytes = totalBytes.coerceAtLeast(0L),
                        status = DownloadStatus.DOWNLOADING.name,
                    )
                )

                var downloadedSoFar = if (isPartial) existingBytes else 0L
                RandomAccessFile(destFile, "rw").use { raf ->
                    if (isPartial) raf.seek(existingBytes) else raf.setLength(0L)
                    val buffer = ByteArray(16 * 1024)
                    var lastProgressUpdate = 0L
                    bodyStream.use { input ->
                        while (true) {
                            if (pausedIds.contains(audio.id) || cancelledIds.contains(audio.id)) break
                            val read = input.read(buffer)
                            if (read <= 0) break
                            raf.write(buffer, 0, read)
                            downloadedSoFar += read
                            val now = System.currentTimeMillis()
                            if (now - lastProgressUpdate >= 350L) {
                                lastProgressUpdate = now
                                val pct = if (totalBytes > 0L) ((downloadedSoFar * 100) / totalBytes).toInt().coerceIn(0, 99) else 0
                                downloadedDao.upsert(
                                    entity.copy(
                                        downloadedBytes = downloadedSoFar,
                                        totalBytes = totalBytes.coerceAtLeast(downloadedSoFar),
                                        progressPercent = pct,
                                        status = DownloadStatus.DOWNLOADING.name,
                                    )
                                )
                            }
                        }
                    }
                }
                response.close()

                if (!pausedIds.contains(audio.id) && !cancelledIds.contains(audio.id)) {
                    downloadedDao.upsert(
                        entity.copy(
                            downloadedBytes = downloadedSoFar,
                            totalBytes = totalBytes.coerceAtLeast(downloadedSoFar),
                            progressPercent = 100,
                            status = DownloadStatus.COMPLETED.name,
                            downloadedAtMillis = System.currentTimeMillis(),
                        )
                    )
                    onDownloadCompleted(audio)
                }
                refreshStorageStats()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("DownloadManager", "Download error for ${audio.id}: ${e.message}")
                if (!pausedIds.contains(audio.id) && !cancelledIds.contains(audio.id)) {
                    downloadedDao.getById(audio.id)?.let {
                        downloadedDao.upsert(it.copy(status = DownloadStatus.FAILED.name))
                    }
                }
                refreshStorageStats()
            } finally {
                activeJobs.remove(audio.id)
            }
        }
        activeJobs[audio.id] = job
    }

    /**
     * Caches an online audio stream temporarily in app cacheDir for offline continuity (up to 30 mins).
     * Never registers this as a permanent download.
     */
    fun cacheStreamInBackground(audio: AudioItem) {
        if (!audio.audioUrl.startsWith("http")) return
        if (!connectivityObserver.isOnline.value) return
        scope.launch {
            val existing = streamCacheDao.getById(audio.id)
            val cacheFile = File(cacheDir, "${audio.id}.cache")
            if (existing != null && existing.completeStreamCached && cacheFile.exists() && cacheFile.length() > 0L) {
                streamCacheDao.upsert(existing.copy(lastAccessedMillis = System.currentTimeMillis()))
                return@launch
            }
            try {
                val request = Request.Builder().url(audio.audioUrl).build()
                okHttp.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use
                    val stream = response.body?.byteStream() ?: return@use
                    var total = 0L
                    FileOutputStream(cacheFile).use { out ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val read = stream.read(buf)
                            if (read <= 0) break
                            out.write(buf, 0, read)
                            total += read
                        }
                    }
                    streamCacheDao.upsert(
                        StreamCacheEntity(
                            audioId = audio.id,
                            title = audio.title,
                            cacheFilePath = cacheFile.absolutePath,
                            cachedBytes = total,
                            completeStreamCached = true,
                            lastAccessedMillis = System.currentTimeMillis(),
                        )
                    )
                    refreshStorageStats()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("StreamCache", "Failed to cache stream for ${audio.id}: ${e.message}")
            }
        }
    }

    suspend fun clearTemporaryCache() = withContext(Dispatchers.IO) {
        cacheDir.listFiles()?.forEach { it.delete() }
        streamCacheDao.clearAll()
        refreshStorageStats()
    }

    suspend fun refreshStorageStats() = withContext(Dispatchers.IO) {
        val dFiles = downloadsDir.listFiles()?.filter { it.isFile } ?: emptyList()
        val cFiles = cacheDir.listFiles()?.filter { it.isFile } ?: emptyList()
        _storageStats.value = StorageStats(
            downloadedFilesCount = dFiles.size,
            downloadedBytes = dFiles.sumOf { it.length() },
            cacheFilesCount = cFiles.size,
            cacheBytes = cFiles.sumOf { it.length() },
        )
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format("%.2f GB", gb)
        mb >= 1.0 -> String.format("%.1f MB", mb)
        kb >= 1.0 -> String.format("%.0f KB", kb)
        else -> "$bytes B"
    }
}
