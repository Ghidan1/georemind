package com.ahmed.georemind.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ahmed.georemind.R

// Redesign palette (Material 3, light, calm ocean teal)
val Teal = Color(0xFF1D637C)            // primary deep ocean teal
val TealDark = Color(0xFF14485B)        // pressed
val HeaderGradStart = Color(0xFF19546A)
val HeaderGradEnd = Color(0xFF267893)
val FabGradStart = Color(0xFF25728D)
val IceTeal = Color(0xFFE4F0F4)         // selected / icon badges
val MapCircleBorder = Color(0xFF2B82A1)
val Amber = Color(0xFFF59E0B)
val WarmBg = Color(0xFFF5F7F8)          // soft cool off-white
val Ink = Color(0xFF1A242B)
val Muted = Color(0xFF5C6B73)
val CardWhite = Color(0xFFFFFFFF)
val LineColor = Color(0xFFE6ECEF)
val SwitchOffTrack = Color(0xFFCBD5DC)
val SliderInactive = Color(0xFFD5DFE4)
val NavInactive = Color(0xFF6E7D85)
val HealthGreenBg = IceTeal
val HealthAmberBg = Color(0xFFFEF3C7)
val HealthAmberInk = Color(0xFF92400E)

// Pastel tag chips
val ChipCreamBg = Color(0xFFF9F1DC); val ChipCreamInk = Color(0xFF7A6220)
val ChipMintBg = Color(0xFFE6F2EE); val ChipMintInk = Color(0xFF256351)
val ChipGrayBg = Color(0xFFEDF1F4); val ChipGrayInk = Color(0xFF4A5860)

private val scheme = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    secondary = Teal,
    onSecondary = Color.White,
    background = WarmBg,
    onBackground = Ink,
    surface = CardWhite,
    onSurface = Ink,
    surfaceVariant = IceTeal,
    onSurfaceVariant = Muted,
    outline = LineColor,
    error = Color(0xFFDC2626)
)

val CairoFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold)
)

private val typography = Typography(
    headlineMedium = TextStyle(
        fontFamily = CairoFamily, fontSize = 24.sp, fontWeight = FontWeight.Bold
    ),
    titleLarge = TextStyle(
        fontFamily = CairoFamily, fontSize = 20.sp, fontWeight = FontWeight.Bold
    ),
    titleMedium = TextStyle(
        fontFamily = CairoFamily, fontSize = 16.sp, fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(fontFamily = CairoFamily, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = CairoFamily, fontSize = 13.sp),
    labelLarge = TextStyle(
        fontFamily = CairoFamily, fontSize = 15.sp, fontWeight = FontWeight.SemiBold
    ),
    labelSmall = TextStyle(fontFamily = CairoFamily, fontSize = 11.sp)
)

@Composable
fun GeoRemindTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
