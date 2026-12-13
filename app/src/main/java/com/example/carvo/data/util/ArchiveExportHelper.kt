package com.example.carvo.data.util

import android.content.ActivityNotFoundException
import android.content.ClipData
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
import org.json.JSONObject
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

data class ExportedFileResult(
    val file: File,
    val uri: Uri,
    val fileName: String,
    val mimeType: String
)

/**
 * Birleşik Arşiv, Araç Portföyü ve Müşteriler Excel (.xlsx) / PDF (.pdf) indirme & paylaşım yardımcısı.
 * Hem ADMIN (Nazife) hem CONSULTANT (Nehir) ekranlarını eksiksiz destekler.
 */
object ArchiveExportHelper {

    const val MIME_EXCEL = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    const val MIME_PDF = "application/pdf"

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private fun todayStamp(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // ==================== ADMIN (İŞLETME SAHİBİ) EXPORT METOTLARI ====================

    suspend fun downloadAdminArchiveExcel(context: Context): Result<DownloadedExportFile> =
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

    suspend fun downloadAdminArchivePdf(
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

                val saved = persistExportBytes(context, bytes, filename, mimeType)
                Result.success(DownloadedExportFile(saved.fileName, saved.uri, saved.mimeType))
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

    // ==================== CONSULTANT (DANIŞMAN) EXPORT METOTLARI ====================

    suspend fun downloadArchiveExcel(context: Context): Result<ExportedFileResult> =
        withContext(Dispatchers.IO) {
            try {
                val response = RetrofitClient.dev2Api.exportArchiveExcel()
                if (!response.isSuccessful) {
                    val errText = parseErrorBody(response.errorBody()?.string(), "Excel dosyası indirilemedi (${response.code()})")
                    return@withContext Result.failure(IllegalStateException(errText))
                }
                val bytes = response.body()?.bytes()
                    ?: return@withContext Result.failure(IllegalStateException("Sunucudan boş Excel verisi döndü."))

                val fileName = "Carvo_Arsiv_Raporu_${todayStamp()}.xlsx"
                val saved = persistExportBytes(context, bytes, fileName, MIME_EXCEL)
                Result.success(saved)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun downloadArchivePdf(
        context: Context,
        type: String,
        id: String,
        label: String
    ): Result<ExportedFileResult> = withContext(Dispatchers.IO) {
        try {
            val response = RetrofitClient.dev2Api.exportArchivePdf(type, id)
            if (!response.isSuccessful) {
                val errText = parseErrorBody(response.errorBody()?.string(), "PDF belgesi indirilemedi (${response.code()})")
                return@withContext Result.failure(IllegalStateException(errText))
            }
            val bytes = response.body()?.bytes()
                ?: return@withContext Result.failure(IllegalStateException("Sunucudan boş PDF verisi döndü."))

            val safeLabel = label.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { id.take(8) }
            val prefix = if (type.equals("contract", ignoreCase = true)) "Carvo_Sozlesme" else "Carvo_Arac"
            val fileName = "${prefix}_${safeLabel}.pdf"
            val saved = persistExportBytes(context, bytes, fileName, MIME_PDF)
            Result.success(saved)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadConsultantCustomersExcel(context: Context): Result<ExportedFileResult> =
        withContext(Dispatchers.IO) {
            try {
                val response = RetrofitClient.consultantApi.exportCustomersExcel()
                if (!response.isSuccessful) {
                    val errText = parseErrorBody(
                        response.errorBody()?.string(),
                        "Müşteri Excel dosyası indirilemedi (${response.code()})"
                    )
                    return@withContext Result.failure(IllegalStateException(errText))
                }
                val bytes = response.body()?.bytes()
                    ?: return@withContext Result.failure(IllegalStateException("Sunucudan boş Excel verisi döndü."))

                val fileName = "Carvo_Musterilerim_${todayStamp()}.xlsx"
                val saved = persistExportBytes(context, bytes, fileName, MIME_EXCEL)
                Result.success(saved)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun downloadConsultantVehiclesExcel(
        context: Context,
        scope: String
    ): Result<ExportedFileResult> = withContext(Dispatchers.IO) {
        try {
            val normalizedScope = scope.uppercase()
            val response = RetrofitClient.consultantApi.exportVehiclesExcel(scope = normalizedScope)
            if (!response.isSuccessful) {
                val errText = parseErrorBody(
                    response.errorBody()?.string(),
                    "Araç portföyü Excel dosyası indirilemedi (${response.code()})"
                )
                return@withContext Result.failure(IllegalStateException(errText))
            }
            val bytes = response.body()?.bytes()
                ?: return@withContext Result.failure(IllegalStateException("Sunucudan boş Excel verisi döndü."))

            val slug = when (normalizedScope) {
                "SOLD" -> "Satilanlar"
                "RESERVED" -> "Kaporalilar"
                else -> "Tumu"
            }
            val fileName = "Carvo_Portfoyum_${slug}_${todayStamp()}.xlsx"
            val saved = persistExportBytes(context, bytes, fileName, MIME_EXCEL)
            Result.success(saved)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadCustomerContractPdf(
        context: Context,
        contractId: String,
        contractNo: String
    ): Result<ExportedFileResult> = withContext(Dispatchers.IO) {
        try {
            val response = RetrofitClient.customerApi.downloadContractPdf(contractId)
            if (!response.isSuccessful) {
                val errText = parseErrorBody(
                    response.errorBody()?.string(),
                    "Sözleşme PDF indirilemedi (${response.code()})"
                )
                return@withContext Result.failure(IllegalStateException(errText))
            }
            val bytes = response.body()?.bytes()
                ?: return@withContext Result.failure(IllegalStateException("Sunucudan boş PDF verisi döndü."))

            val safeNo = contractNo.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { contractId.take(8) }
            val fileName = "Carvo_Sozlesme_${safeNo}.pdf"
            val saved = persistExportBytes(context, bytes, fileName, MIME_PDF)
            Result.success(saved)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun persistExportBytes(
        context: Context,
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ): ExportedFileResult {
        val exportsDir = File(context.cacheDir, "exports").apply {
            if (!exists()) mkdirs()
        }
        val cacheFile = File(exportsDir, fileName)
        cacheFile.writeBytes(bytes)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val resolver = context.contentResolver
                val downloadUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (downloadUri != null) {
                    resolver.openOutputStream(downloadUri)?.use { out ->
                        out.write(bytes)
                    }
                }
            } catch (_: Exception) {
            }
        }

        val providerUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            cacheFile
        )

        return ExportedFileResult(
            file = cacheFile,
            uri = providerUri,
            fileName = fileName,
            mimeType = mimeType
        )
    }

    fun openFile(context: Context, exported: ExportedFileResult, fallbackShareTitle: String) {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(exported.uri, exported.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(viewIntent)
        } catch (_: ActivityNotFoundException) {
            shareFile(context, exported, fallbackShareTitle)
        }
    }

    fun shareFile(context: Context, exported: ExportedFileResult, chooserTitle: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = exported.mimeType
            putExtra(Intent.EXTRA_STREAM, exported.uri)
            putExtra(Intent.EXTRA_SUBJECT, exported.fileName)
            putExtra(Intent.EXTRA_TEXT, "Carvo Arşiv Belgesi: ${exported.fileName}")
            clipData = ClipData.newRawUri(exported.fileName, exported.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun parseErrorBody(raw: String?, fallback: String): String {
        if (raw.isNullOrBlank()) return fallback
        return try {
            JSONObject(raw).optString("message", fallback)
        } catch (_: Exception) {
            fallback
        }
    }
}
