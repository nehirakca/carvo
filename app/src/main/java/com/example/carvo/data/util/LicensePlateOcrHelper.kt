package com.example.carvo.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class PlateOcrOutcome(
    val detectedPlate: String?,
    val alternativePlates: List<String> = emptyList(),
    val rawTextPreview: String? = null,
    val errorMessage: String? = null
)

internal data class ScoredPlateCandidate(
    val plate: String,
    val score: Double,
    val corrections: Int
)

internal data class PositionedToken(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val height: Int get() = max(1, bottom - top)
    val centerY: Float get() = (top + bottom) / 2f
}

/**
 * Cihaz içi (On-Device) Google ML Kit Text Recognition + Çok Aşamalı Görüntü İyileştirme
 * + Uzamsal Satır Gruplama (Spatial Row Grouping) kullanarak Türkiye (TR) plakalarını yüksek doğrulukla tanır.
 */
object LicensePlateOcrHelper {

    suspend fun recognizePlateFromUri(context: Context, uri: Uri): PlateOcrOutcome =
        withContext(Dispatchers.IO) {
            var baseBitmap: Bitmap? = null
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                baseBitmap = decodeOrientedBitmap(context, uri, maxDimension = 1600)
                if (baseBitmap == null) {
                    return@withContext PlateOcrOutcome(
                        detectedPlate = null,
                        errorMessage = "Fotoğraf okunamadı. Lütfen farklı bir fotoğraf deneyin."
                    )
                }

                val voteScores = linkedMapOf<String, Double>()
                val voteCounts = linkedMapOf<String, Int>()
                val bestCorrections = linkedMapOf<String, Int>()
                val rawPreviews = mutableListOf<String>()

                suspend fun runPass(bmp: Bitmap, passWeight: Double) {
                    val visionText = processBitmap(recognizer, bmp) ?: return
                    val preview = visionText.text.replace("\n", " ").trim()
                    if (preview.isNotBlank()) rawPreviews.add(preview.take(70))

                    val passCandidates = extractScoredCandidates(
                        visionText = visionText,
                        imageHeight = bmp.height.coerceAtLeast(1)
                    )
                    // Her geçişte aynı plaka için en iyi skoru al
                    val bestPerPlate = linkedMapOf<String, ScoredPlateCandidate>()
                    for (cand in passCandidates) {
                        val existing = bestPerPlate[cand.plate]
                        if (existing == null || cand.score > existing.score) {
                            bestPerPlate[cand.plate] = cand
                        }
                    }
                    for ((plate, cand) in bestPerPlate) {
                        val weighted = cand.score * passWeight
                        voteScores[plate] = (voteScores[plate] ?: 0.0) + weighted
                        voteCounts[plate] = (voteCounts[plate] ?: 0) + 1
                        val prevCorr = bestCorrections[plate] ?: Int.MAX_VALUE
                        if (cand.corrections < prevCorr) bestCorrections[plate] = cand.corrections
                    }
                }

                // Geçiş 1: Orijinal (EXIF düzeltilmiş) fotoğraf
                runPass(baseBitmap, passWeight = 1.0)

                // Geçiş 2: Yüksek kontrastlı gri tonlama (parlama, gölge ve kirli plakalar için)
                val highContrast = createHighContrastBitmap(baseBitmap)
                try {
                    runPass(highContrast, passWeight = 1.05)
                } finally {
                    if (highContrast !== baseBitmap) highContrast.recycle()
                }

                // İlk 2 geçişte 0 düzeltmeli net mutabakat yoksa plakanın sık bulunduğu bölgeleri yakınlaştırarak tara
                val hasStrongConsensus = voteCounts.any { (plate, count) ->
                    count >= 2 && (bestCorrections[plate] ?: 9) == 0 && (voteScores[plate] ?: 0.0) >= 210.0
                }

                if (!hasStrongConsensus) {
                    // Geçiş 3: Alt-orta bölge 2x yakınlaştırma (tam araç fotoğraflarında küçük plakalar için)
                    val lowerCenter = createCroppedUpscaledBitmap(
                        src = baseBitmap,
                        leftRatio = 0.08f,
                        topRatio = 0.35f,
                        rightRatio = 0.92f,
                        bottomRatio = 0.95f,
                        highContrast = true
                    )
                    if (lowerCenter != null) {
                        try {
                            runPass(lowerCenter, passWeight = 1.12)
                        } finally {
                            lowerCenter.recycle()
                        }
                    }

                    // Geçiş 4: Orta bölge 2x yakınlaştırma (yakın çekim veya ortalanmış plakalar için)
                    val centerCrop = createCroppedUpscaledBitmap(
                        src = baseBitmap,
                        leftRatio = 0.14f,
                        topRatio = 0.18f,
                        rightRatio = 0.86f,
                        bottomRatio = 0.82f,
                        highContrast = false
                    )
                    if (centerCrop != null) {
                        try {
                            runPass(centerCrop, passWeight = 1.0)
                        } finally {
                            centerCrop.recycle()
                        }
                    }
                }

                if (voteScores.isEmpty()) {
                    return@withContext PlateOcrOutcome(
                        detectedPlate = null,
                        rawTextPreview = rawPreviews.firstOrNull(),
                        errorMessage = "Fotoğrafta geçerli bir TR plakası algılanamadı. Plakayı daha yakından ve net çekip tekrar deneyin."
                    )
                }

                // Geçişler arası mutabakat bonusu ile nihai sıralama
                val ranked = voteScores.entries
                    .map { (plate, sumScore) ->
                        val count = voteCounts[plate] ?: 1
                        val corr = bestCorrections[plate] ?: 2
                        val finalScore = sumScore + (count - 1) * 35.0 - corr * 12.0
                        plate to finalScore
                    }
                    .sortedByDescending { it.second }

                val topPlate = ranked.first().first
                val alternatives = ranked.drop(1).take(3).map { it.first }

                PlateOcrOutcome(
                    detectedPlate = topPlate,
                    alternativePlates = alternatives,
                    rawTextPreview = rawPreviews.firstOrNull()
                )
            } catch (e: Exception) {
                PlateOcrOutcome(
                    detectedPlate = null,
                    errorMessage = "Plaka okuma hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}"
                )
            } finally {
                runCatching { baseBitmap?.recycle() }
                runCatching { recognizer.close() }
            }
        }

    private suspend fun processBitmap(recognizer: TextRecognizer, bitmap: Bitmap): Text? {
        val image = InputImage.fromBitmap(bitmap, 0)
        return suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }
    }

    private fun decodeOrientedBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var inSampleSize = 1
        val maxSide = max(bounds.outWidth, bounds.outHeight)
        while (maxSide / inSampleSize > maxDimension) {
            inSampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val rotationDegrees = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Exception) {
            0f
        }

        if (rotationDegrees == 0f) return decoded
        val matrix = Matrix().apply { postRotate(rotationDegrees) }
        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (rotated !== decoded) decoded.recycle()
        return rotated
    }

    private fun createHighContrastBitmap(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        val gray = ColorMatrix().apply { setSaturation(0f) }
        val contrast = 1.65f
        val translate = (-0.5f * contrast + 0.5f) * 255f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        gray.postConcat(contrastMatrix)
        paint.colorFilter = ColorMatrixColorFilter(gray)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    private fun createCroppedUpscaledBitmap(
        src: Bitmap,
        leftRatio: Float,
        topRatio: Float,
        rightRatio: Float,
        bottomRatio: Float,
        highContrast: Boolean
    ): Bitmap? {
        val x = (src.width * leftRatio).toInt().coerceIn(0, src.width - 1)
        val y = (src.height * topRatio).toInt().coerceIn(0, src.height - 1)
        val w = (src.width * (rightRatio - leftRatio)).toInt().coerceIn(1, src.width - x)
        val h = (src.height * (bottomRatio - topRatio)).toInt().coerceIn(1, src.height - y)
        if (w < 40 || h < 40) return null

        val cropped = Bitmap.createBitmap(src, x, y, w, h)
        val scale = if (max(w, h) < 900) 2.0f else 1.35f
        val targetW = (w * scale).toInt().coerceAtMost(1800)
        val targetH = (h * scale).toInt().coerceAtMost(1800)
        val scaled = Bitmap.createScaledBitmap(cropped, targetW, targetH, true)
        if (scaled !== cropped) cropped.recycle()

        return if (highContrast) {
            val hc = createHighContrastBitmap(scaled)
            if (hc !== scaled) scaled.recycle()
            hc
        } else {
            scaled
        }
    }

    internal fun extractScoredCandidates(
        visionText: Text,
        imageHeight: Int
    ): List<ScoredPlateCandidate> {
        val results = mutableListOf<ScoredPlateCandidate>()

        // 1. Uzamsal satır gruplama: Aynı yatay hizadaki ve benzer yükseklikteki kelimeleri soldan sağa birleştir
        val positionedTokens = mutableListOf<PositionedToken>()
        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                for (el in line.elements) {
                    val box: Rect = el.boundingBox ?: continue
                    val clean = el.text.trim()
                    if (clean.isNotEmpty()) {
                        positionedTokens.add(
                            PositionedToken(
                                text = clean,
                                left = box.left,
                                top = box.top,
                                right = box.right,
                                bottom = box.bottom
                            )
                        )
                    }
                }
            }
        }

        val rows = groupTokensIntoRows(positionedTokens)
        for (row in rows) {
            val avgHeight = row.map { it.height }.average().toFloat()
            val relHeight = (avgHeight / imageHeight.toFloat()).coerceIn(0f, 1f)
            val fullRowText = row.joinToString(" ") { it.text }
            val rowHasTr = containsTrBadge(fullRowText)

            // Tüm satır ve 1..5 ardışık öğelik kayan pencereler
            val maxWindow = min(5, row.size)
            for (start in row.indices) {
                val leftToken = if (start > 0) normalizeToAsciiUpper(row[start - 1].text) else ""
                val hasTrLeft = rowHasTr || isTrNoiseToken(leftToken)
                for (len in 1..maxWindow) {
                    if (start + len > row.size) break
                    val slice = row.subList(start, start + len)
                    // Vida / nokta kaynaklı tek noktalama öğelerini atla
                    val joined = slice.joinToString(" ") { it.text }
                    val sliceAvgH = slice.map { it.height }.average().toFloat()
                    val sliceRelH = (sliceAvgH / imageHeight.toFloat()).coerceIn(0f, 1f)
                    parseScoredCandidatesFromText(
                        raw = joined,
                        relativeHeight = sliceRelH,
                        hasTrHint = hasTrLeft,
                        isIsolatedRow = (start == 0 && len == row.size)
                    ).forEach { results.add(it) }
                }
            }
        }

        // 2. İki satırlı kare plakalar (üst satır "34", alt satır "ABC 123")
        for (i in 0 until rows.size - 1) {
            val upper = rows[i]
            val lower = rows[i + 1]
            val upperBottom = upper.maxOf { it.bottom }
            val lowerTop = lower.minOf { it.top }
            val avgH = max(upper.first().height, lower.first().height)
            if (lowerTop - upperBottom in (-avgH / 2)..(avgH * 2)) {
                val upperLeft = upper.minOf { it.left }
                val upperRight = upper.maxOf { it.right }
                val lowerLeft = lower.minOf { it.left }
                val lowerRight = lower.maxOf { it.right }
                val overlapsHorizontally = min(upperRight, lowerRight) > max(upperLeft, lowerLeft) - avgH
                if (overlapsHorizontally) {
                    val combined = "${upper.joinToString(" ") { it.text }} ${lower.joinToString(" ") { it.text }}"
                    val relH = (avgH.toFloat() / imageHeight.toFloat()).coerceIn(0f, 1f)
                    parseScoredCandidatesFromText(
                        raw = combined,
                        relativeHeight = relH,
                        hasTrHint = containsTrBadge(combined),
                        isIsolatedRow = true
                    ).forEach { results.add(it) }
                }
            }
        }

        // 3. Yedek: ML Kit blok ve satır metinleri
        for (block in visionText.textBlocks) {
            val blockRelH = ((block.boundingBox?.height() ?: 0).toFloat() / imageHeight.toFloat()).coerceIn(0f, 0.4f)
            for (line in block.lines) {
                val lineRelH = ((line.boundingBox?.height() ?: 0).toFloat() / imageHeight.toFloat()).coerceIn(0f, 0.4f)
                parseScoredCandidatesFromText(
                    raw = line.text,
                    relativeHeight = lineRelH,
                    hasTrHint = containsTrBadge(block.text),
                    isIsolatedRow = true
                ).forEach { results.add(it) }
            }
            parseScoredCandidatesFromText(
                raw = block.text.replace("\n", " "),
                relativeHeight = blockRelH * 0.6f,
                hasTrHint = containsTrBadge(block.text),
                isIsolatedRow = false
            ).forEach { results.add(it) }
        }

        return results
    }

    internal fun groupTokensIntoRows(tokens: List<PositionedToken>): List<List<PositionedToken>> {
        if (tokens.isEmpty()) return emptyList()
        val sorted = tokens.sortedBy { it.centerY }
        val rows = mutableListOf<MutableList<PositionedToken>>()

        for (tok in sorted) {
            var bestRow: MutableList<PositionedToken>? = null
            var bestDist = Float.MAX_VALUE
            for (row in rows) {
                val rowCenterY = row.map { it.centerY }.average().toFloat()
                val rowAvgH = row.map { it.height }.average().toFloat()
                val maxH = max(rowAvgH, tok.height.toFloat())
                val minH = min(rowAvgH, tok.height.toFloat())
                val yDist = abs(tok.centerY - rowCenterY)

                // Aynı yatay şeritte ve benzer punto boyutunda (bayi çerçeve yazısını plakadan ayırır)
                if (yDist <= maxH * 0.72f && minH >= maxH * 0.42f && yDist < bestDist) {
                    bestDist = yDist
                    bestRow = row
                }
            }
            if (bestRow != null) {
                bestRow.add(tok)
            } else {
                rows.add(mutableListOf(tok))
            }
        }

        return rows
            .map { it.sortedBy { tok -> tok.left } }
            .sortedBy { it.map { tok -> tok.centerY }.average() }
    }

    /**
     * Birim testleri ve hızlı tek-satır çözümleme için en yüksek skorlu TR plakasını döndürür.
     */
    internal fun parsePlateCandidate(raw: String, applyOcrCorrection: Boolean): String? {
        val scored = parseScoredCandidatesFromText(
            raw = raw,
            relativeHeight = 0.1f,
            hasTrHint = containsTrBadge(raw),
            isIsolatedRow = true,
            maxAllowedCorrections = if (applyOcrCorrection) 2 else 0
        )
        return scored.maxByOrNull { it.score }?.plate
    }

    internal fun parseScoredCandidatesFromText(
        raw: String,
        relativeHeight: Float,
        hasTrHint: Boolean,
        isIsolatedRow: Boolean,
        maxAllowedCorrections: Int = 2
    ): List<ScoredPlateCandidate> {
        val normalized = normalizeToAsciiUpper(raw)
        if (normalized.length < 5) return emptyList()

        val foundTr = hasTrHint || containsTrBadge(normalized)

        // Baştaki TR mavi bant gürültüsünü ve noktalama/vida karakterlerini temizle
        val cleaned = normalized
            .replace(Regex("""(^|\s)(?:T\s*R|1\s*R|I\s*R)(?=\s|\d)"""), " ")
            .replace(Regex("""[^A-Z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        if (cleaned.length < 5) return emptyList()

        val out = mutableListOf<ScoredPlateCandidate>()
        val tokens = cleaned.split(" ").filter { it.isNotBlank() }

        // A) 3 ayrı kelime grubu olarak ayrılmış plakalar: ["34", "ABC", "123"]
        for (i in 0..tokens.size - 3) {
            val cityTok = tokens[i].removePrefix("TR")
            val letTok = tokens[i + 1]
            val digTok = tokens[i + 2]
            evaluateSplit(
                cityRaw = cityTok,
                lettersRaw = letTok,
                digitsRaw = digTok,
                maxAllowedCorrections = maxAllowedCorrections,
                relativeHeight = relativeHeight,
                hasTrHint = foundTr,
                spacedBonus = 18.0 + if (isIsolatedRow && tokens.size <= 4) 10.0 else 0.0
            )?.let { out.add(it) }
        }

        // B) 2 gruba bölünmüş plakalar: ["34", "ABC123"] veya ["34ABC", "123"]
        for (i in 0..tokens.size - 2) {
            val pairJoined = (tokens[i].removePrefix("TR") + tokens[i + 1])
            scanCompactToken(
                token = pairJoined,
                maxAllowedCorrections = maxAllowedCorrections,
                relativeHeight = relativeHeight,
                hasTrHint = foundTr,
                spacedBonus = 10.0
            ).forEach { out.add(it) }
        }

        // C) Tek birleşik token veya boşluksuz metin: "34ABC123", "TR35AB1234"
        for (tok in tokens) {
            if (tok.length >= 6) {
                scanCompactToken(
                    token = tok.removePrefix("TR"),
                    maxAllowedCorrections = maxAllowedCorrections,
                    relativeHeight = relativeHeight,
                    hasTrHint = foundTr,
                    spacedBonus = 8.0
                ).forEach { out.add(it) }
            }
        }

        // D) Satır içinde harfler/rakamlar vida sebebiyle bölünmüşse (örn. "34 A B C 123")
        val allCompact = cleaned.replace(" ", "").removePrefix("TR")
        if (allCompact.length in 6..12) {
            scanCompactToken(
                token = allCompact,
                maxAllowedCorrections = maxAllowedCorrections,
                relativeHeight = relativeHeight,
                hasTrHint = foundTr,
                spacedBonus = 6.0
            ).forEach { out.add(it) }
        }

        return out
    }

    private fun scanCompactToken(
        token: String,
        maxAllowedCorrections: Int,
        relativeHeight: Float,
        hasTrHint: Boolean,
        spacedBonus: Double
    ): List<ScoredPlateCandidate> {
        val results = mutableListOf<ScoredPlateCandidate>()
        if (token.length < 6 || token.length > 16) return results

        // Geçerli TR plaka (harf sayısı, rakam sayısı) kombinasyonları
        val validSplits = listOf(
            3 to 3,
            2 to 4,
            1 to 5,
            1 to 4,
            2 to 3,
            3 to 2
        )

        for (start in token.indices) {
            for ((letterLen, digitLen) in validSplits) {
                val end = start + 2 + letterLen + digitLen
                if (end > token.length) continue
                // Çevresinde kesintisiz aynı tipte karakter devam ediyorsa (telefon no / uzun sayı içi) reddet
                if (start > 0 && token[start - 1].isDigit()) continue
                if (end < token.length && token[end].isDigit()) continue

                val cityRaw = token.substring(start, start + 2)
                val lettersRaw = token.substring(start + 2, start + 2 + letterLen)
                val digitsRaw = token.substring(start + 2 + letterLen, end)

                val exactBoundaryBonus = if (start == 0 && end == token.length) 10.0 else 0.0
                evaluateSplit(
                    cityRaw = cityRaw,
                    lettersRaw = lettersRaw,
                    digitsRaw = digitsRaw,
                    maxAllowedCorrections = maxAllowedCorrections,
                    relativeHeight = relativeHeight,
                    hasTrHint = hasTrHint,
                    spacedBonus = spacedBonus + exactBoundaryBonus
                )?.let { results.add(it) }
            }
        }
        return results
    }

    private fun evaluateSplit(
        cityRaw: String,
        lettersRaw: String,
        digitsRaw: String,
        maxAllowedCorrections: Int,
        relativeHeight: Float,
        hasTrHint: Boolean,
        spacedBonus: Double
    ): ScoredPlateCandidate? {
        if (cityRaw.length != 2 || lettersRaw.length !in 1..3 || digitsRaw.length !in 2..5) {
            return null
        }

        // Harf grubu uzunluğuna göre geçerli TR rakam uzunluğu
        val validCombo = when (lettersRaw.length) {
            1 -> digitsRaw.length in 4..5
            2 -> digitsRaw.length in 3..4
            3 -> digitsRaw.length in 2..3
            else -> false
        }
        if (!validCombo) return null

        val (city, cityCorr) = coerceDigitsWithCost(cityRaw) ?: return null
        val (letters, letterCorr) = coerceLettersWithCost(lettersRaw) ?: return null
        val (digits, digitCorr) = coerceDigitsWithCost(digitsRaw) ?: return null

        val totalCorr = cityCorr + letterCorr + digitCorr
        if (totalCorr > maxAllowedCorrections) return null

        // Sahte pozitif koruması: İl kodunun en az 1 hanesi zaten rakam, harf grubunun en az 1 karakteri zaten harf,
        // son rakam grubunun en az yarısı zaten rakam olmalı
        if (cityCorr > 1) return null
        if (lettersRaw.none { it in 'A'..'Z' }) return null
        if (digitsRaw.count { it.isDigit() } < (digitsRaw.length + 1) / 2) return null

        val cityCode = city.toIntOrNull() ?: return null
        if (cityCode !in 1..81) return null

        // Türkiye plakalarında son rakam grubu '0' ile başlamaz (01..09 yalnızca il kodunda bulunur)
        if (digits.startsWith('0')) return null

        // TR plakalarında Q, W, X harfleri kullanılmaz
        if (letters.any { it == 'Q' || it == 'W' || it == 'X' }) return null

        val heightBonus = (relativeHeight * 240.0).coerceAtMost(65.0)
        val trBonus = if (hasTrHint) 25.0 else 0.0
        val score = 100.0 - (totalCorr * 24.0) + spacedBonus + heightBonus + trBonus

        return ScoredPlateCandidate(
            plate = "$city $letters $digits",
            score = score,
            corrections = totalCorr
        )
    }

    private fun coerceDigitsWithCost(raw: String): Pair<String, Int>? {
        val sb = StringBuilder(raw.length)
        var cost = 0
        for (ch in raw) {
            if (ch.isDigit()) {
                sb.append(ch)
            } else {
                val mapped = when (ch) {
                    'O', 'Q', 'D', 'U' -> '0'
                    'I', 'L', '|', 'J' -> '1'
                    'Z' -> '2'
                    'A' -> '4'
                    'S' -> '5'
                    'G' -> '6'
                    'T' -> '7'
                    'B' -> '8'
                    else -> return null
                }
                sb.append(mapped)
                cost++
            }
        }
        return sb.toString() to cost
    }

    private fun coerceLettersWithCost(raw: String): Pair<String, Int>? {
        val sb = StringBuilder(raw.length)
        var cost = 0
        for (ch in raw) {
            if (ch in 'A'..'Z') {
                sb.append(ch)
            } else {
                val mapped = when (ch) {
                    '0' -> 'O'
                    '1' -> 'I'
                    '2' -> 'Z'
                    '4' -> 'A'
                    '5' -> 'S'
                    '6' -> 'G'
                    '7' -> 'T'
                    '8' -> 'B'
                    else -> return null
                }
                sb.append(mapped)
                cost++
            }
        }
        return sb.toString() to cost
    }

    private fun containsTrBadge(text: String): Boolean {
        val upper = normalizeToAsciiUpper(text)
        return Regex("""(^|\s)T\s*R(\s|\d|$)""").containsMatchIn(upper)
    }

    private fun isTrNoiseToken(upperToken: String): Boolean {
        val clean = upperToken.replace(Regex("""[^A-Z0-9]"""), "")
        return clean == "TR" || clean == "1R" || clean == "IR"
    }

    private fun normalizeToAsciiUpper(input: String): String {
        return input
            .replace('ı', 'I')
            .replace('İ', 'I')
            .replace('ş', 'S')
            .replace('Ş', 'S')
            .replace('ğ', 'G')
            .replace('Ğ', 'G')
            .replace('ü', 'U')
            .replace('Ü', 'U')
            .replace('ö', 'O')
            .replace('Ö', 'O')
            .replace('ç', 'C')
            .replace('Ç', 'C')
            .uppercase(Locale.US)
    }
}
