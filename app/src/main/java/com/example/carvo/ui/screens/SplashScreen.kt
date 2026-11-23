package com.example.carvo.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.R
import com.example.carvo.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onSplashComplete: () -> Unit
) {
    // 1. Animasyon Durumları
    var startAnimation by remember { mutableStateOf(false) }

    val alphaAnim = animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "AlphaAnim"
    )

    val scaleAnim = animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0.78f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "ScaleAnim"
    )

    // Arka plan altın ışıltı nabız animasyonu
    val infiniteTransition = rememberInfiniteTransition(label = "PulseTransition")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "GlowPulse"
    )

    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "AlphaPulse"
    )

    LaunchedEffect(Unit) {
        startAnimation = true
        // 2.2 saniye sonra ana ekrana geç
        delay(2200)
        onSplashComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        CarvoNavyDark,
                        Color(0xFF14213d),
                        CarvoNavyPrimary
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Arka plandaki altın ışıltı (Glow Efekti)
        Box(
            modifier = Modifier
                .size(280.dp)
                .scale(pulseScale)
                .alpha(pulseAlpha * alphaAnim.value)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            CarvoGoldAccent.copy(alpha = 0.45f),
                            CarvoGoldAccent.copy(alpha = 0.1f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(24.dp)
                .scale(scaleAnim.value)
                .alpha(alphaAnim.value)
        ) {
            // CARVO APP LOGOSU
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(210.dp)
                    .clip(RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.carvo_app_logo),
                    contentDescription = "Carvo Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // SLOGAN
            Text(
                text = "D İ J İ T A L   O T O M O T İ V   Y Ö N E T İ M İ",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = CarvoGoldAccent,
                letterSpacing = 2.5.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Premium Araç Portföyü & CRM Ekosistemi",
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.65f),
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(36.dp))

            // Şık İlerleme Çizgisi
            Box(
                modifier = Modifier
                    .width(60.dp)
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                CarvoGoldAccent,
                                Color.Transparent
                            )
                        ),
                        RoundedCornerShape(2.dp)
                    )
            )
        }

        // Alt Bilgi
        Text(
            text = "v1.0 • Kurumsal Otomotiv Çözümleri",
            fontSize = 10.sp,
            color = Color.White.copy(alpha = 0.4f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
                .alpha(alphaAnim.value)
        )
    }
}
