package com.example.carvo.data.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.data.api.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class DownloadedExportFile(
    val fileName: String,
    val contentUri: Uri,
    val mimeType: String
)

/**
 * Arşiv, Araç Portföyü ve Müşteriler Excel (.xlsx) / PDF (.pdf) indirme & paylaşım yardımcısı.
 * Android 10+ (API 29+) cihazlarda dosyayı doğrudan herkese açık İndirilenler (Downloads) klasörüne kaydeder.
 */
object ArchiveExportHelper {

    const val MIME_EXCEL = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    const val MIME_PDF = "application/pdf"

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private fun todayStamp(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    suspend fun downloadArchiveExcel(context: Context): Result<DownloadedExportFile> =
        withContext(Dispatchers.IO) {
            val base = NetworkConfig.getBaseUrl().trimEnd('/')
            downloadAndSaveToDownloads(
                context = context,
                url = "$base/archive/export/excel",
                filename = "Carvo_Arsiv_Raporu_${todayStamp()}.xlsx",
                mimeType = MIME_EXCEL
            )
        }

    suspend fun downloadPortfolioExcel(
        context: Context,
        scope: String // ALL | SOLD | RESERVED
    ): Result<DownloadedExportFile> = withContext(Dispatchers.IO) {
        val base = NetworkConfig.getBaseUrl().trimEnd('/')
        val prefix = when (scope.uppercase()) {
            "SOLD" -> "Carvo_Satilan_Araclar"
            "RESERVED" -> "Carvo_Kaporali_Araclar"
            else -> "Carvo_Tum_Arac_Portfoyu"
        }
        downloadAndSaveToDownloads(
            context = context,
            url = "$base/admin/export/vehicles/excel?scope=${scope.uppercase()}",
            filename = "${prefix}_${todayStamp()}.xlsx",
            mimeType = MIME_EXCEL
        )
    }

    suspend fun downloadCustomersExcel(context: Context): Result<DownloadedExportFile> =
        withContext(Dispatchers.IO) {
            val base = NetworkConfig.getBaseUrl().trimEnd('/')
            downloadAndSaveToDownloads(
                context = context,
                url = "$base/admin/export/customers/excel",
                filename = "Carvo_Musteriler_${todayStamp()}.xlsx",
                mimeType = MIME_EXCEL
            )
        }

    suspend fun downloadArchivePdf(
        context: Context,
        type: String,
        id: String,
        tag: String
    ): Result<DownloadedExportFile> = withContext(Dispatchers.IO) {
        val base = NetworkConfig.getBaseUrl().trimEnd('/')
        val safeTag = tag.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24)
        downloadAndSaveToDownloads(
            context = context,
            url = "$base/archive/export/pdf/$type/$id",
            filename = "Carvo_${type}_$safeTag.pdf",
            mimeType = MIME_PDF
        )
    }

    private fun downloadAndSaveToDownloads(
        context: Context,
        url: String,
        filename: String,
        mimeType: String
    ): Result<DownloadedExportFile> {
        return try {
            val reqBuilder = Request.Builder().url(url).get()
            RetrofitClient.authToken?.let { token ->
                val formatted = if (token.startsWith("Bearer ")) token else "Bearer $token"
                reqBuilder.header("Authorization", formatted)
            }

            client.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    return Result.failure(IllegalStateException("Sunucu hatası (${response.code})"))
                }
                val bytes = response.body?.bytes()
                    ?: return Result.failure(IllegalStateException("Boş dosya yanıtı alındı"))

                val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, filename)
                        put(MediaStore.Downloads.MIME_TYPE, mimeType)
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val insertedUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: return Result.failure(IllegalStateException("İndirilenler klasörüne yazılamadı"))

                    resolver.openOutputStream(insertedUri)?.use { out ->
                        out.write(bytes)
                        out.flush()
                    }

                    val finishValues = ContentValues().apply {
                        put(MediaStore.Downloads.IS_PENDING, 0)
                    }
                    resolver.update(insertedUri, finishValues, null, null)
                    insertedUri
                } else {
                    val exportDir = File(context.cacheDir, "exports").apply {
                        if (!exists()) mkdirs()
                    }
                    val outFile = File(exportDir, filename)
                    outFile.writeBytes(bytes)
                    FileProvider.getUriForFile(context, "${context.packageName}.provider", outFile)
                }

                Result.success(DownloadedExportFile(filename, uri, mimeType))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openFile(context: Context, exported: DownloadedExportFile) {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(exported.contentUri, exported.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(Intent.createChooser(viewIntent, "Dosyayı Aç"))
        } catch (_: Exception) {
            shareFile(context, exported)
        }
    }

    fun shareFile(context: Context, exported: DownloadedExportFile) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = exported.mimeType
            putExtra(Intent.EXTRA_STREAM, exported.contentUri)
            putExtra(Intent.EXTRA_SUBJECT, exported.fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Paylaş"))
    }
}
