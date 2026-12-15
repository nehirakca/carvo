package com.example.carvo.data.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.data.api.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Yüklenmiş evrak dosyalarını (PDF / JPG / PNG) cihaz önbelleğine indirip
 * Android FileProvider (${packageName}.provider) üzerinden sistem görüntüleyicisinde açar.
 */
object DocumentOpenHelper {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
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

            val reqBuilder = Request.Builder().url(resolvedUrl)
            // Kendi API origin'imize istek atıyorsak JWT header'ı da ekleyelim
            if (resolvedUrl.startsWith(NetworkConfig.getOriginUrl(), ignoreCase = true)) {
                RetrofitClient.authToken?.let { token ->
                    val bearer = if (token.startsWith("Bearer ")) token else "Bearer $token"
                    reqBuilder.header("Authorization", bearer)
                }
            }

            val response = client.newCall(reqBuilder.build()).execute()
            if (!response.isSuccessful) {
                return@withContext Result.failure(
                    Exception("Evrak indirilemedi (HTTP ${response.code}). Sunucu yeniden başladıysa lütfen evrağı tekrar yükleyin.")
                )
            }
            val bytes = response.body?.bytes()
                ?: return@withContext Result.failure(Exception("Evrak içeriği boş"))

            val resolvedMime = when {
                mimeType.isNotBlank() && mimeType != "application/octet-stream" -> mimeType
                fileName.endsWith(".pdf", true) || fileUrl.endsWith(".pdf", true) -> "application/pdf"
                fileName.endsWith(".png", true) || fileUrl.endsWith(".png", true) -> "image/png"
                fileName.endsWith(".webp", true) || fileUrl.endsWith(".webp", true) -> "image/webp"
                else -> "image/jpeg"
            }

            val rawSafeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "carvo_evrak" }
            val safeName = if (rawSafeName.contains(".")) rawSafeName else {
                val ext = when {
                    resolvedMime.contains("pdf", true) -> ".pdf"
                    resolvedMime.contains("png", true) -> ".png"
                    resolvedMime.contains("webp", true) -> ".webp"
                    else -> ".jpg"
                }
                "$rawSafeName$ext"
            }

            val docsCacheDir = File(context.cacheDir, "carvo_documents")
            if (!docsCacheDir.exists()) docsCacheDir.mkdirs()

            val targetFile = File(docsCacheDir, "${System.currentTimeMillis()}_$safeName")
            targetFile.writeBytes(bytes)

            // AndroidManifest.xml'de tanımlı authority: ${applicationId}.provider
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                targetFile
            )

            withContext(Dispatchers.Main) {
                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, resolvedMime)
                    clipData = ClipData.newUri(context.contentResolver, safeName, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(viewIntent)
                } catch (_: Exception) {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = resolvedMime
                        putExtra(Intent.EXTRA_STREAM, uri)
                        clipData = ClipData.newUri(context.contentResolver, safeName, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(
                        Intent.createChooser(shareIntent, "Evrakı Aç veya Paylaş").apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
