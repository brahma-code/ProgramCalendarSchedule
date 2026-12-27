package com.example.programcalendar.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Autumn Maple color palette extracted from the project theme reference:
 *   Swatch 1 (Deep Espresso): #5C2813
 *   Swatch 2 (Warm Cinnamon): #9F5818
 *   Swatch 3 (Soft Sand):     #E5BA85
 *   Swatch 4 (Golden Amber):  #EEAC32
 *   Swatch 5 (Autumn Orange): #F76D22
 */
object AutumnPalette {
    val DeepEspresso = Color(0xFF5C2813)
    val WarmCinnamon = Color(0xFF9F5818)
    val SoftSand = Color(0xFFE5BA85)
    val GoldenAmber = Color(0xFFEEAC32)
    val AutumnOrange = Color(0xFFF76D22)

    // Supporting neutral warm surfaces for crisp legibility
    val CreamBackground = Color(0xFFFDF7F0)
    val IvorySurface = Color(0xFFFFFBF6)
    val SoftSandTint = Color(0xFFF5E6D3)
    val OutlineWarm = Color(0xFFDEC3A4)
    val TextPrimary = Color(0xFF3A1A0C)
    val TextSecondary = Color(0xFF7A533E)
    val WeekendTint = Color(0xFFFAF0E4)
    val TodayHighlight = Color(0xFFFFF0DB)
}

private val AutumnLightColorScheme = lightColorScheme(
    primary = AutumnPalette.DeepEspresso,
    onPrimary = Color.White,
    primaryContainer = AutumnPalette.SoftSand,
    onPrimaryContainer = AutumnPalette.TextPrimary,
    secondary = AutumnPalette.WarmCinnamon,
    onSecondary = Color.White,
    secondaryContainer = AutumnPalette.SoftSandTint,
    onSecondaryContainer = AutumnPalette.TextPrimary,
    tertiary = AutumnPalette.AutumnOrange,
    onTertiary = Color.White,
    background = AutumnPalette.CreamBackground,
    onBackground = AutumnPalette.TextPrimary,
    surface = AutumnPalette.IvorySurface,
    onSurface = AutumnPalette.TextPrimary,
    surfaceVariant = AutumnPalette.SoftSandTint,
    onSurfaceVariant = AutumnPalette.TextSecondary,
    outline = AutumnPalette.OutlineWarm,
    outlineVariant = AutumnPalette.SoftSand
)

private val AutumnTypography = Typography(
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        letterSpacing = (-0.2).sp,
        color = AutumnPalette.TextPrimary
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        color = AutumnPalette.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        color = AutumnPalette.TextPrimary
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        color = AutumnPalette.TextSecondary
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        color = AutumnPalette.TextPrimary
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        color = AutumnPalette.TextSecondary
    )
)

@Composable
fun AutumnCalendarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AutumnLightColorScheme,
        typography = AutumnTypography,
        content = content
    )
}
