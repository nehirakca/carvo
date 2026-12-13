package com.example.carvo.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = CarvoNavyPrimary,
    onPrimary = CarvoCardSurface,
    primaryContainer = CarvoNavyLight,
    onPrimaryContainer = CarvoCardSurface,
    secondary = CarvoGoldAccent,
    onSecondary = CarvoNavyDark,
    secondaryContainer = CarvoGoldLight,
    onSecondaryContainer = CarvoNavyDark,
    background = CarvoBackground,
    onBackground = CarvoTextPrimary,
    surface = CarvoCardSurface,
    onSurface = CarvoTextPrimary,
    surfaceVariant = CarvoBorder,
    onSurfaceVariant = CarvoTextSecondary,
    outline = CarvoBorder,
)

private val DarkColorScheme = darkColorScheme(
    primary = CarvoGoldAccent,
    onPrimary = CarvoNavyDark,
    primaryContainer = CarvoNavyPrimary,
    onPrimaryContainer = CarvoCardSurface,
    secondary = CarvoGoldAccent,
    onSecondary = CarvoNavyDark,
    background = CarvoNavyDark,
    onBackground = CarvoCardSurface,
    surface = CarvoNavyPrimary,
    onSurface = CarvoCardSurface,
    outline = CarvoNavyLight,
)

@Composable
fun CarvoTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    // Carvo kurumsal tasarımı açık kart/lacivert/altın temasını kullanır;
    // telefon Karanlık Modda olsa bile metin kutularındaki yazıların beyazlaşmaması için LightColorScheme sabitlenir.
    val colorScheme = LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = CarvoNavyPrimary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
