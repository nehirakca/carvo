package com.example.carvo.data.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.carvo.data.api.NetworkConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Yüklenmiş evrak dosyalarını (PDF / JPG / PNG) cihaz önbelleğine indirip
 * Android FileProvider üzerinden sistem görüntüleyicisinde açar.
 */
object DocumentOpenHelper {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun downloadAndOpen(
        context: Context,
        fileUrl: String,
        fileName: String,
        mimeType: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val resolvedUrl = NetworkConfig.resolveMediaUrl(fileUrl)
                ?: return@withContext Result.failure(IllegalArgumentException("Geçersiz dosya adresi"))

            val req = Request.Builder().url(resolvedUrl).build()
            val response = client.newCall(req).execute()
            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("Evrak indirilemedi (HTTP ${response.code})"))
            }
            val bytes = response.body?.bytes()
                ?: return@withContext Result.failure(Exception("Evrak içeriği boş"))

            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val docsCacheDir = File(context.cacheDir, "carvo_documents")
            if (!docsCacheDir.exists()) docsCacheDir.mkdirs()

            val targetFile = File(docsCacheDir, safeName)
            targetFile.writeBytes(bytes)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetFile
            )

            withContext(Dispatchers.Main) {
                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, mimeType.ifBlank { "application/pdf" })
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(viewIntent)
                } catch (_: Exception) {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = mimeType.ifBlank { "*/*" }
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Evrakı Aç / Paylaş"))
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
