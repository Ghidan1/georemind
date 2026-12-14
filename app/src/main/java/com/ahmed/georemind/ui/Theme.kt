package com.ahmed.georemind.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Teal = Color(0xFF0F766E)
val Amber = Color(0xFFF59E0B)
val WarmBg = Color(0xFFFFFBF2)
val Ink = Color(0xFF1C1917)
val Muted = Color(0xFF78716C)
val CardWhite = Color(0xFFFFFFFF)
val LineColor = Color(0xFFE7E0D2)
val HealthGreenBg = Color(0xFFDCFCE7)
val HealthAmberBg = Color(0xFFFEF3C7)
val HealthAmberInk = Color(0xFF92400E)

private val scheme = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    secondary = Amber,
    onSecondary = Color.White,
    background = WarmBg,
    onBackground = Ink,
    surface = CardWhite,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF5EFE3),
    onSurfaceVariant = Muted,
    outline = LineColor,
    error = Color(0xFFDC2626)
)

private val typography = Typography(
    headlineMedium = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 23.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 18.sp),
    bodyMedium = TextStyle(fontSize = 16.sp),
    labelLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
)

@Composable
fun GeoRemindTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
