package com.example.carvo.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.carvo.R
import com.example.carvo.ui.theme.*
import com.example.carvo.ui.viewmodel.CarvoViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    viewModel: CarvoViewModel,
    onSplashComplete: (isAuthenticated: Boolean) -> Unit
) {
    var startAnimation by remember { mutableStateOf(false) }

    val alphaAnim by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "SplashAlpha"
    )

    val scaleAnim by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0.86f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "SplashScale"
    )

    val subtitleOffsetY by animateDpAsState(
        targetValue = if (startAnimation) 0.dp else 14.dp,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "SubtitleSlide"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "SplashAmbient")
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "GlowScale"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.36f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "GlowAlpha"
    )
    val progressAnim by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0.08f,
        animationSpec = tween(durationMillis = 1550, easing = FastOutSlowInEasing),
        label = "SplashProgress"
    )

    LaunchedEffect(Unit) {
        startAnimation = true
        val sessionDeferred = async { viewModel.checkSavedSession() }
        delay(1700)
        val isAuthenticated = sessionDeferred.await()
        onSplashComplete(isAuthenticated)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0C1524),
                        Color(0xFF172438),
                        Color(0xFF0F1B2E)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Yumuşak altın ortam ışığı
        Box(
            modifier = Modifier
                .size(300.dp)
                .scale(glowScale)
                .alpha(glowAlpha * alphaAnim)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            CarvoGoldAccent.copy(alpha = 0.5f),
                            CarvoGoldAccent.copy(alpha = 0.08f),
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
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .alpha(alphaAnim)
        ) {
            // Modern zarif çerçeveli şeffaf Carvo amblemi
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = Color(0xFF172438).copy(alpha = 0.72f),
                border = BorderStroke(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            CarvoGoldAccent.copy(alpha = 0.75f),
                            CarvoGoldAccent.copy(alpha = 0.18f),
                            CarvoGoldAccent.copy(alpha = 0.65f)
                        )
                    )
                ),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .size(188.dp)
                    .scale(scaleAnim)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.carvo_logo_square),
                        contentDescription = "Carvo Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Tek satır, ortalı, kırılmayan kurumsal üst başlık
            Text(
                text = "DİJİTAL OTOMOTİV YÖNETİMİ",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = CarvoGoldAccent,
                letterSpacing = 2.6.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = subtitleOffsetY)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // İnce altın ayırıcı çizgi
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                CarvoGoldAccent,
                                Color.Transparent
                            )
                        )
                    )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Alt slogan — temiz, ortalı, tek satır
            Text(
                text = "Premium Araç Portföyü & CRM Ekosistemi",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.76f),
                letterSpacing = 0.4.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = subtitleOffsetY)
            )
        }

        // Alt yükleme göstergesi & sürüm bilgisi
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .alpha(alphaAnim)
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progressAnim)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(CarvoGoldAccent.copy(alpha = 0.6f), CarvoGoldLight)
                            )
                        )
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Carvo v2.0 • Kurumsal Otomotiv Çözümleri",
                fontSize = 10.5.sp,
                color = Color.White.copy(alpha = 0.48f),
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
