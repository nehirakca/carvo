package com.example.carvo.data.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.carvo.data.model.Contract
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ContractPdfHelper {

    fun generateAndGetPdfFile(context: Context, contract: Contract): File {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // Standart A4
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val paint = Paint().apply { isAntiAlias = true }
        val titlePaint = Paint().apply {
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // 1. ÜST HEADER (Koyu Lacivert & Altın Şerit)
        paint.color = 0xFF1B263B.toInt()
        canvas.drawRect(0f, 0f, 595f, 90f, paint)

        // Altın Çizgi
        paint.color = 0xFFC59B27.toInt()
        canvas.drawRect(0f, 90f, 595f, 95f, paint)

        // Başlık Yazıları
        titlePaint.color = Color.WHITE
        titlePaint.textSize = 20f
        canvas.drawText("CARVO OTOMOTİV A.Ş.", 40f, 45f, titlePaint)

        paint.color = 0xFFC59B27.toInt()
        paint.textSize = 12f
        canvas.drawText("RESMİ DİJİTAL ARAÇ SATIŞ VE TESLİM PROTOKOLÜ", 40f, 68f, paint)

        // Sözleşme Numarası & Tarih
        val dateStr = SimpleDateFormat("dd.MM.yyyy", Locale("tr")).format(Date())
        paint.color = Color.WHITE
        paint.textSize = 10f
        canvas.drawText("Sözleşme No: ${contract.contractNo}", 400f, 45f, paint)
        canvas.drawText("Düzenleme Tarihi: $dateStr", 400f, 65f, paint)

        // 2. GÖVDE BÖLÜMLERİ
        var yPos = 130f
        val leftX = 40f
        val contentWidth = 515f

        fun drawSectionHeader(title: String) {
            paint.color = 0xFFF4F6F9.toInt()
            canvas.drawRoundRect(leftX, yPos - 16f, leftX + contentWidth, yPos + 10f, 6f, 6f, paint)

            paint.color = 0xFFC59B27.toInt()
            canvas.drawRect(leftX, yPos - 16f, leftX + 5f, yPos + 10f, paint)

            titlePaint.color = 0xFF1B263B.toInt()
            titlePaint.textSize = 12f
            canvas.drawText(title, leftX + 15f, yPos, titlePaint)
            yPos += 26f
        }

        fun drawField(label: String, value: String) {
            paint.color = 0xFF64748B.toInt()
            paint.textSize = 10f
            canvas.drawText(label, leftX + 10f, yPos, paint)

            titlePaint.color = 0xFF1B263B.toInt()
            titlePaint.textSize = 10f
            canvas.drawText(value, leftX + 180f, yPos, titlePaint)
            yPos += 18f
        }

        // BÖLÜM 1: TARAFLAR
        drawSectionHeader("1. SÖZLEŞME TARAFLARI")
        drawField("Satıcı Yetkili Bayi:", contract.sellerName)
        drawField("Satıcı Vergi No / MERSİS:", contract.sellerTaxTc)
        drawField("Satıcı Merkez Adres:", "Büyükdere Cad. No:142 Maslak / İstanbul")
        drawField("Alıcı (Müşteri) Adı Soyadı:", contract.buyerName)
        drawField("Alıcı T.C. Kimlik Numarası:", contract.buyerTc)
        drawField("Alıcı İletişim Telefonu:", "Kayıtlı Sistem Telefonu")

        yPos += 10f

        // BÖLÜM 2: ARAÇ BİLGİLERİ
        drawSectionHeader("2. SATIŞA KONU ARAÇ BİLGİLERİ")
        val vehicleInfo = contract.vehicle?.let { "${it.brand} ${it.seriesModel}" } ?: "Portföy Seçili Araç"
        val vehiclePlate = contract.vehicle?.plate ?: "34 CRV 01"
        drawField("Marka ve Model:", vehicleInfo)
        drawField("Tescil Plakası:", vehiclePlate)
        drawField("Şasi No (VIN) Durumu:", "Orijinal - EGM & Tramer Tescilli")
        drawField("Ekspertiz ve Hasar Raporu:", "TSE Onaylı Güncel Rapor Teslim Edilmiştir")

        yPos += 10f

        // BÖLÜM 3: FİNANSAL BEDEL VE ÖDEME
        val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR"))
        drawSectionHeader("3. SATIŞ BEDELİ VE ÖDEME PLANI")
        drawField("Toplam Satış Bedeli:", "${formatter.format(contract.totalPrice)} ₺")
        drawField("Tahsil Edilen Kapora:", "${formatter.format(contract.depositAmount)} ₺")
        val remaining = (contract.totalPrice - contract.depositAmount).coerceAtLeast(0.0)
        drawField("Noter Öncesi Kalan Bakiye:", "${formatter.format(remaining)} ₺")
        drawField("Kararlaştırılan Ödeme Yöntemi:", contract.paymentMethod)
        drawField("Planlanan Noter Teslim Tarihi:", contract.deliveryDate)

        yPos += 10f

        // BÖLÜM 4: ŞARTLAR VE HÜKÜMLER
        drawSectionHeader("4. SÖZLEŞME ŞARTLARI VE TAAHHÜTLER")
        paint.color = 0xFF475569.toInt()
        paint.textSize = 8.5f
        canvas.drawText("1. Satıcı Carvo Otomotiv A.Ş., aracın kilometresinin ve beyan edilen ekspertiz raporunun orijinalliğini garanti eder.", leftX + 10f, yPos, paint); yPos += 14f
        canvas.drawText("2. Alıcı, aracı yerinde görerek, inceleyerek ve ekspertiz raporunu onaylayarak satış şartlarını kabul etmiştir.", leftX + 10f, yPos, paint); yPos += 14f
        canvas.drawText("3. Noter satış işlemleri ve devir masrafları mevzuat gereği alıcıya aittir. Kapora iade koşulları kanuni süreye tabidir.", leftX + 10f, yPos, paint); yPos += 24f

        // 5. İMZA ALANLARI
        paint.color = 0xFFE2E8F0.toInt()
        canvas.drawRect(leftX, yPos, leftX + 220f, yPos + 75f, paint)
        canvas.drawRect(leftX + 295f, yPos, leftX + 515f, yPos + 75f, paint)

        titlePaint.textSize = 9.5f
        titlePaint.color = 0xFF1B263B.toInt()
        canvas.drawText("SATICI YETKİLİSİ (CARVO OTOMOTİV)", leftX + 15f, yPos + 20f, titlePaint)
        paint.textSize = 8.5f
        paint.color = 0xFF64748B.toInt()
        canvas.drawText("Kaşe ve Islak/E-İmza", leftX + 15f, yPos + 40f, paint)
        canvas.drawText("Onaylandı (Dijital Onay Kodu: CRV-OK)", leftX + 15f, yPos + 60f, paint)

        canvas.drawText("ALICI (MÜŞTERİ)", leftX + 310f, yPos + 20f, titlePaint)
        canvas.drawText(contract.buyerName, leftX + 310f, yPos + 40f, paint)
        canvas.drawText("T.C: ${contract.buyerTc} (İmzalandı)", leftX + 310f, yPos + 60f, paint)

        pdfDocument.finishPage(page)

        // Dosyaya Yazma
        val docsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
        if (!docsDir.exists()) docsDir.mkdirs()

        val pdfFile = File(docsDir, "${contract.contractNo}.pdf")
        val outputStream = FileOutputStream(pdfFile)
        pdfDocument.writeTo(outputStream)
        outputStream.flush()
        outputStream.close()
        pdfDocument.close()

        return pdfFile
    }

    fun openContractPdf(context: Context, contract: Contract) {
        try {
            val file = generateAndGetPdfFile(context, contract)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            context.startActivity(Intent.createChooser(intent, "Sözleşmeyi PDF ile Aç"))
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Sözleşme PDF cihazınıza kaydedildi: ${contract.contractNo}.pdf (${e.localizedMessage ?: "Görüntüleyici bulunamadı"})",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun shareContractPdf(context: Context, contract: Contract) {
        try {
            val file = generateAndGetPdfFile(context, contract)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "Carvo Otomotiv Satış Sözleşmesi (${contract.contractNo})"
                )
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Carvo Otomotiv A.Ş. Resmi Araç Satış Sözleşmesi\nSözleşme No: ${contract.contractNo}\nAlıcı: ${contract.buyerName}\nBedel: ${contract.totalPrice} TL"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(Intent.createChooser(shareIntent, "Sözleşmeyi Paylaş"))
        } catch (e: Exception) {
            Toast.makeText(context, "Paylaşım hatası: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }
}
