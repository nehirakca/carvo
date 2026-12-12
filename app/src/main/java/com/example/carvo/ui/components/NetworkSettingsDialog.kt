package com.example.carvo.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.data.api.ServerMode
import com.example.carvo.ui.theme.CarvoCardSurface
import com.example.carvo.ui.theme.CarvoGoldAccent
import com.example.carvo.ui.theme.CarvoNavyDark
import com.example.carvo.ui.theme.CarvoNavyPrimary
import com.example.carvo.ui.theme.CarvoSuccessGreen
import com.example.carvo.ui.theme.CarvoTextSecondary
import com.example.carvo.ui.theme.CarvoWarningOrange
import com.example.carvo.ui.viewmodel.CarvoViewModel

@Composable
fun NetworkSettingsDialog(
    viewModel: CarvoViewModel,
    onDismiss: () -> Unit
) {
    val activeMode by viewModel.serverMode.collectAsState()
    val activeUrl by viewModel.serverUrl.collectAsState()

    var selectedMode by remember { mutableStateOf(activeMode) }
    var urlInput by remember { mutableStateOf(activeUrl) }
    var isTesting by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Default.Dns, contentDescription = null, tint = CarvoGoldAccent)
        },
        title = {
            Text(
                text = "Sunucu & Ağ Yapılandırması",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = CarvoNavyPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Emülatör dışında fiziksel cihazda veya canlı sunucuda çalıştırmak için bağlantı adresini seçebilirsiniz.",
                    fontSize = 12.sp,
                    color = CarvoTextSecondary
                )

                ServerMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = {
                            selectedMode = mode
                            urlInput = mode.defaultUrl
                            testResult = null
                        },
                        label = { Text(mode.label, fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = {
                        urlInput = it
                        testResult = null
                    },
                    label = { Text("API Taban URL", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        isTesting = true
                        testResult = null
                        viewModel.testServerConnection(urlInput) { ok, msg ->
                            isTesting = false
                            testResult = ok to msg
                        }
                    },
                    enabled = !isTesting,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Bağlantı Test Ediliyor...", fontSize = 12.sp)
                    } else {
                        Text("Bağlantıyı Test Et (/api/health)", fontSize = 12.sp, color = CarvoNavyPrimary)
                    }
                }

                testResult?.let { (ok, msg) ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (ok) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = if (ok) CarvoSuccessGreen else CarvoWarningOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(msg, fontSize = 11.sp, color = CarvoNavyPrimary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.updateServerConfig(selectedMode, urlInput)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = CarvoNavyPrimary)
            ) {
                Text("Kaydet ve Uygula", color = CarvoCardSurface)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç", color = CarvoTextSecondary)
            }
        }
    )
}
