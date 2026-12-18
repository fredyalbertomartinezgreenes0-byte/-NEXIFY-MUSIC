package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NexifyDarkColorScheme =
  darkColorScheme(
    primary = NeonCyan,
    onPrimary = NexifyBlack,
    primaryContainer = NexifySurfaceElevated,
    onPrimaryContainer = NeonCyan,
    secondary = NeonPurple,
    onSecondary = TextPrimary,
    secondaryContainer = ColorTokens.PurpleContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = NeonBlue,
    onTertiary = TextPrimary,
    background = NexifyBlack,
    onBackground = TextPrimary,
    surface = NexifyObsidian,
    onSurface = TextPrimary,
    surfaceVariant = NexifySurface,
    onSurfaceVariant = TextSecondary,
    outline = NexifySurfaceBorder,
    outlineVariant = ColorTokens.SubtleBorder,
    error = NeonError,
    onError = TextPrimary,
  )

private object ColorTokens {
  val PurpleContainer = androidx.compose.ui.graphics.Color(0xFF231340)
  val SubtleBorder = androidx.compose.ui.graphics.Color(0xFF1A223D)
}

private val NexifyShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
  )

@Composable
fun NexifyTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = NexifyDarkColorScheme,
    typography = NexifyTypography,
    shapes = NexifyShapes,
    content = content,
  )
}
