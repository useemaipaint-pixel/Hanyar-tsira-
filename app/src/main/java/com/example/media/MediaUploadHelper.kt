package com.example.media

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class PickedMediaMetadata(
    val uriString: String,
    val displayName: String,
    val sizeBytes: Long,
    val durationSeconds: Long,
)

sealed interface UploadOutcome {
    data class Uploaded(val remoteUrl: String, val sizeBytes: Long, val durationSeconds: Long) : UploadOutcome
    data class LocalOnlyStorageUnconfigured(val localUriString: String, val sizeBytes: Long, val durationSeconds: Long) : UploadOutcome
    data class Failed(val message: String) : UploadOutcome
}

object MediaUploadHelper {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun isCloudStorageConfigured(): Boolean =
        BuildConfig.STORAGE_UPLOAD_ENDPOINT.isNotBlank()

    suspend fun inspectPickedUri(context: Context, uri: Uri, isMedia: Boolean): PickedMediaMetadata =
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }

            var displayName = "media_file"
            var sizeBytes = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
                }
            }

            var durationSec = 0L
            if (isMedia) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    durationSec = (durMs / 1000L).coerceAtLeast(0L)
                } catch (_: Exception) {
                } finally {
                    try { retriever.release() } catch (_: Exception) {}
                }
            }

            PickedMediaMetadata(
                uriString = uri.toString(),
                displayName = displayName,
                sizeBytes = sizeBytes,
                durationSeconds = durationSec,
            )
        }

    suspend fun uploadIfConfigured(
        context: Context,
        uri: Uri,
        isMedia: Boolean,
        folder: String,
        onProgress: (Int) -> Unit,
    ): UploadOutcome = withContext(Dispatchers.IO) {
        val meta = inspectPickedUri(context, uri, isMedia)
        val endpoint = BuildConfig.STORAGE_UPLOAD_ENDPOINT.trim()
        if (endpoint.isBlank()) {
            onProgress(100)
            return@withContext UploadOutcome.LocalOnlyStorageUnconfigured(
                localUriString = meta.uriString,
                sizeBytes = meta.sizeBytes,
                durationSeconds = meta.durationSeconds,
            )
        }

        try {
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val total = meta.sizeBytes.coerceAtLeast(1L)
            val streamingBody = object : RequestBody() {
                override fun contentType() = mime.toMediaTypeOrNull()
                override fun contentLength() = if (meta.sizeBytes > 0) meta.sizeBytes else -1L
                override fun writeTo(sink: BufferedSink) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val buf = ByteArray(16 * 1024)
                        var sent = 0L
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            sink.write(buf, 0, read)
                            sent += read
                            onProgress(((sent * 100) / total).toInt().coerceIn(0, 99))
                        }
                    } ?: throw IllegalStateException("Cannot open selected file")
                }
            }

            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("folder", folder)
                .addFormDataPart("file", meta.displayName, streamingBody)
                .build()

            val reqBuilder = Request.Builder().url(endpoint).post(multipart)
            if (BuildConfig.STORAGE_PUBLIC_KEY.isNotBlank()) {
                reqBuilder.addHeader("X-Storage-Key", BuildConfig.STORAGE_PUBLIC_KEY)
            }
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext UploadOutcome.Failed("Upload failed (HTTP ${resp.code})")
                }
                val raw = resp.body?.string().orEmpty()
                val remoteUrl = try {
                    val json = JSONObject(raw)
                    json.optString("url").ifBlank { json.optString("fileUrl") }
                } catch (_: Exception) {
                    raw.trim()
                }
                if (remoteUrl.isBlank()) {
                    return@withContext UploadOutcome.Failed("Storage endpoint did not return a file URL")
                }
                onProgress(100)
                UploadOutcome.Uploaded(
                    remoteUrl = remoteUrl,
                    sizeBytes = meta.sizeBytes,
                    durationSeconds = meta.durationSeconds,
                )
            }
        } catch (e: Exception) {
            UploadOutcome.Failed(e.localizedMessage ?: "Upload failed")
        }
    }
}
