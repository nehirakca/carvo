package com.example.carvo.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.carvo.data.util.LicensePlateOcrHelper
import com.example.carvo.data.util.PhotoHelper
import com.example.carvo.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Araç Sorgulama ekranları için ortak "Plaka Fotoğrafı Yükle / Çek -> Otomatik Plaka Oku" bileşeni.
 * Kamera veya galeriden yüklenen fotoğraftan cihaz içi ML Kit OCR ile TR plakasını tanıyıp
 * `onPlateDetected` callback'i üzerinden plaka giriş alanını otomatik doldurur.
 */
@Composable
fun PlatePhotoScannerSection(
    onPlateDetected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isScanning by remember { mutableStateOf(false) }
    var lastPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isSuccessStatus by remember { mutableStateOf(false) }
    var alternativePlates by remember { mutableStateOf<List<String>>(emptyList()) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun scanPlatePhoto(uri: Uri) {
        lastPhotoUri = uri
        isScanning = true
        alternativePlates = emptyList()
        statusMessage = "Fotoğraftan plaka taranıyor..."
        isSuccessStatus = false
        scope.launch {
            val outcome = LicensePlateOcrHelper.recognizePlateFromUri(context, uri)
            isScanning = false
            if (!outcome.detectedPlate.isNullOrBlank()) {
                isSuccessStatus = true
                alternativePlates = outcome.alternativePlates
                statusMessage = "Plaka algılandı: ${outcome.detectedPlate}"
                onPlateDetected(outcome.detectedPlate)
                Toast.makeText(
                    context,
                    "Plaka otomatik dolduruldu: ${outcome.detectedPlate}",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                isSuccessStatus = false
                alternativePlates = emptyList()
                statusMessage = outcome.errorMessage
                    ?: "Geçerli bir TR plakası algılanamadı. Daha net bir fotoğraf deneyin."
                Toast.makeText(context, statusMessage, Toast.LENGTH_LONG).show()
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            scanPlatePhoto(uri)
        }
    }

    fun launchCameraNow() {
        try {
            val (uri, _) = PhotoHelper.createTempCameraImageUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(context, "Kamera açılamadı: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraNow()
        } else {
            Toast.makeText(context, "Plaka taramak için kamera izni gereklidir.", Toast.LENGTH_SHORT).show()
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scanPlatePhoto(uri)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val hasCam = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasCam) {
                        launchCameraNow()
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                enabled = !isScanning,
                border = BorderStroke(1.2.dp, CarvoNavyPrimary.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoCamera,
                    contentDescription = "Kamera ile Plaka Tara",
                    tint = CarvoNavyPrimary,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Plaka Çek",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = {
                    galleryPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isScanning,
                border = BorderStroke(1.2.dp, CarvoGoldAccent),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = "Galeriden Plaka Fotoğrafı Yükle",
                    tint = CarvoNavyPrimary,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Fotoğraf Yükle",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Tarama durumu / önizleme çubuğu
        if (isScanning || statusMessage != null) {
            val bgColor = when {
                isScanning -> CarvoGoldLight.copy(alpha = 0.45f)
                isSuccessStatus -> Color(0xFFE8F5E9)
                else -> Color(0xFFFFF3E0)
            }
            val borderColor = when {
                isScanning -> CarvoGoldAccent.copy(alpha = 0.7f)
                isSuccessStatus -> CarvoSuccessGreen.copy(alpha = 0.55f)
                else -> CarvoWarningOrange.copy(alpha = 0.6f)
            }
            val textColor = when {
                isScanning -> CarvoNavyDark
                isSuccessStatus -> CarvoSuccessGreen
                else -> Color(0xFFE65100)
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = bgColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (lastPhotoUri != null) {
                        AsyncImage(
                            model = lastPhotoUri,
                            contentDescription = "Yüklenen Plaka Fotoğrafı",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 48.dp, height = 34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .border(1.dp, borderColor, RoundedCornerShape(6.dp))
                                .background(Color.Black)
                        )
                    }

                    if (isScanning) {
                        CircularProgressIndicator(
                            color = CarvoNavyPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (isSuccessStatus) Icons.Default.CheckCircle else Icons.Default.Info,
                            contentDescription = null,
                            tint = textColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = statusMessage ?: "",
                        color = textColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (alternativePlates.isNotEmpty() && !isScanning) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Diğer adaylar:",
                    color = CarvoTextSecondary,
                    fontSize = 11.sp
                )
                alternativePlates.forEach { alt ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CarvoBackground,
                        border = BorderStroke(1.dp, CarvoNavyPrimary.copy(alpha = 0.4f)),
                        modifier = Modifier.clickable {
                            onPlateDetected(alt)
                            statusMessage = "Seçilen plaka: $alt"
                        }
                    ) {
                        Text(
                            text = alt,
                            color = CarvoNavyPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
