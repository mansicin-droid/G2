package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = SkyHorizon,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EEFF),
    onPrimaryContainer = CosmicNavy,
    secondary = EmeraldGrass,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5F9DF),
    onSecondaryContainer = Color(0xFF0A471A),
    tertiary = SunnyGold,
    onTertiary = InkDark,
    tertiaryContainer = Color(0xFFFFF1C2),
    onTertiaryContainer = Color(0xFF4D3400),
    background = SkyLight,
    onBackground = InkDark,
    surface = CloudWhite,
    onSurface = InkDark,
    surfaceVariant = Color(0xFFE6F0FA),
    onSurfaceVariant = InkMuted,
    outline = SoftOutline,
    error = CoralAction,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = SkyHorizon,
    onPrimary = CosmicNavyDark,
    primaryContainer = Color(0xFF1C3A70),
    onPrimaryContainer = Color(0xFFD6EEFF),
    secondary = EmeraldGrass,
    onSecondary = Color(0xFF052E11),
    secondaryContainer = Color(0xFF134D24),
    onSecondaryContainer = Color(0xFFD5F9DF),
    tertiary = SunnyGold,
    onTertiary = InkDark,
    background = CosmicNavyDark,
    onBackground = CloudWhite,
    surface = CosmicNavy,
    onSurface = CloudWhite,
    surfaceVariant = Color(0xFF203366),
    onSurfaceVariant = Color(0xFFBBD0F7),
    outline = Color(0xFF334C8A),
    error = CoralAction,
    onError = Color.White
)

val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun GokadaKasifleriTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
