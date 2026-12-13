package com.example.carvo.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PhotoHelper {

    fun createTempCameraImageUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, "camera_photos").apply {
            if (!exists()) mkdirs()
        }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "carvo_${stamp}_${System.currentTimeMillis() % 1000}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )
        return uri to file
    }

    fun createTempCameraVideoUri(context: Context, tag: String = "exterior"): Pair<Uri, File> {
        val dir = File(context.cacheDir, "camera_videos").apply {
            if (!exists()) mkdirs()
        }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "carvo_360_${tag}_${stamp}_${System.currentTimeMillis() % 1000}.mp4")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )
        return uri to file
    }

    suspend fun readVideoBytesAndMime(
        context: Context,
        uriString: String,
        maxBytes: Long = 55L * 1024L * 1024L
    ): Pair<ByteArray, String>? = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(uriString)
            val mime = context.contentResolver.getType(uri) ?: "video/mp4"
            val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) return@withContext null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: return@withContext null
            if (bytes.isEmpty()) null else (bytes to mime)
        } catch (_: Exception) {
            null
        }
    }

    fun getVideoLabel(context: Context, uriString: String): String {
        if (uriString.startsWith("http://") || uriString.startsWith("https://")) {
            return uriString.substringAfterLast("/").take(28).ifBlank { "Harici 360° Video Linki" }
        }
        return try {
            val uri = Uri.parse(uriString)
            var name: String? = null
            var sizeBytes: Long? = null
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                    if (nameIdx >= 0) name = cursor.getString(nameIdx)
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
            val cleanName = (name ?: uri.lastPathSegment ?: "360_video.mp4").take(24)
            val sizeText = sizeBytes?.takeIf { it > 0 }?.let {
                val mb = it.toDouble() / (1024.0 * 1024.0)
                String.format(Locale.US, " (%.1f MB)", mb)
            } ?: ""
            "$cleanName$sizeText"
        } catch (_: Exception) {
            "360° Video Seçildi"
        }
    }

    suspend fun encodeUriToBase64Jpeg(
        context: Context,
        uriString: String,
        maxDimension: Int = 1024
    ): String? = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(uriString)
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }

            var inSampleSize = 1
            val maxSide = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
            if (maxSide > maxDimension) {
                inSampleSize = maxOf(1, maxSide / maxDimension)
            }

            val decodeOptions = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext null

            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 78, out)
            bitmap.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }
}
