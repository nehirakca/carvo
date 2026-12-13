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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.carvo.data.api.NetworkConfig
import com.example.carvo.data.model.User
import com.example.carvo.data.util.PhotoHelper
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel

/**
 * Ortak Profil Fotoğrafı Dairesi — Tüm roller (ADMIN, CONSULTANT, CUSTOMER) için ortak.
 * Fotoğraf varsa sunucudan veya yerel URI'den gösterir; yoksa baş harfleri altın dairede çizer.
 */
@Composable
fun ProfileAvatarCircle(
    avatarUrl: String?,
    fullName: String,
    size: Dp = 64.dp,
    showCameraBadge: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val resolvedModel = remember(avatarUrl) {
        if (avatarUrl.isNullOrBlank()) null
        else if (avatarUrl.startsWith("content://") || avatarUrl.startsWith("file://")) avatarUrl
        else NetworkConfig.resolveMediaUrl(avatarUrl)
    }

    val initials = remember(fullName) {
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        when {
            parts.isEmpty() -> "C"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts.first().first()}${parts.last().first()}".uppercase()
        }
    }

    Box(
        modifier = Modifier
            .size(size)
            .let { mod -> if (onClick != null) mod.clickable { onClick() } else mod }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(CarvoGoldAccent)
                .border(2.dp, CarvoGoldLight, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (!resolvedModel.isNullOrBlank()) {
                AsyncImage(
                    model = resolvedModel,
                    contentDescription = "Profil Fotoğrafı",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = initials,
                    color = CarvoNavyDark,
                    fontSize = (size.value * 0.36f).sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        if (showCameraBadge) {
            Surface(
                shape = CircleShape,
                color = CarvoNavyDark,
                border = BorderStroke(1.5.dp, CarvoGoldAccent),
                modifier = Modifier
                    .size(24.dp)
                    .align(Alignment.BottomEnd)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = "Fotoğraf Değiştir",
                        tint = CarvoGoldAccent,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

/**
 * Ortak Profil Düzenleme & Fotoğraf Yükleme Diyaloğu (Kamera ile Çek / Galeriden Seç)
 * Yönetici (ADMIN), Satış Danışmanı (CONSULTANT) ve Müşteri (CUSTOMER) için ortak kullanılır.
 */
@Composable
fun EditProfileDialog(
    currentUser: User?,
    viewModel: CarvoViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var fullName by remember(currentUser?.id) { mutableStateOf(currentUser?.fullName ?: "") }
    var email by remember(currentUser?.id) { mutableStateOf(currentUser?.email ?: "") }
    var phone by remember(currentUser?.id) { mutableStateOf(currentUser?.phone ?: "") }

    var selectedLocalAvatarUri by remember { mutableStateOf<String?>(null) }
    var removeAvatar by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            selectedLocalAvatarUri = uri.toString()
            removeAvatar = false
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
            Toast.makeText(context, "Fotoğraf çekmek için Kamera izni gereklidir.", Toast.LENGTH_SHORT).show()
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedLocalAvatarUri = uri.toString()
            removeAvatar = false
        }
    }

    val previewAvatarUrl = when {
        removeAvatar -> null
        selectedLocalAvatarUri != null -> selectedLocalAvatarUri
        else -> currentUser?.avatarUrl
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = CarvoCardSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Edit, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Profili Düzenle",
                    color = CarvoNavyPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Profil Fotoğrafı Önizleme
                ProfileAvatarCircle(
                    avatarUrl = previewAvatarUrl,
                    fullName = fullName.ifBlank { currentUser?.fullName ?: "Carvo" },
                    size = 86.dp,
                    showCameraBadge = false
                )

                // Kamera & Galeri Butonları
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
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
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = CarvoGoldAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Kamera", color = CarvoCardSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            galleryPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isSaving,
                        border = BorderStroke(1.2.dp, CarvoGoldAccent),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = CarvoNavyPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Galeriden Seç", color = CarvoNavyPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (!previewAvatarUrl.isNullOrBlank()) {
                    TextButton(
                        onClick = {
                            selectedLocalAvatarUri = null
                            removeAvatar = true
                        },
                        enabled = !isSaving,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = Color(0xFFC62828), modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Fotoğrafı Kaldır", color = Color(0xFFC62828), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                HorizontalDivider(color = CarvoDivider)

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Ad Soyad *") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = CarvoGoldAccent) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("E-posta *") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = CarvoGoldAccent) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Telefon") },
                    placeholder = { Text("0532 000 00 00") },
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = CarvoGoldAccent) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    if (fullName.trim().length < 2 || !email.contains("@")) {
                        Toast.makeText(context, "Geçerli bir Ad Soyad ve E-posta giriniz.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    isSaving = true
                    viewModel.updateProfile(
                        context = context,
                        fullName = fullName,
                        email = email,
                        phone = phone,
                        localAvatarUri = selectedLocalAvatarUri,
                        removeAvatar = removeAvatar
                    ) { success, msg ->
                        isSaving = false
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        if (success) onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = CarvoGoldAccent, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Text("Kaydet", color = CarvoGoldLight, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text("Vazgeç", color = CarvoTextSecondary)
            }
        }
    )
}
