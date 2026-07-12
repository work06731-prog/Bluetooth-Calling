package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = NaturalGreenLight,
    onPrimary = NaturalGreen,
    primaryContainer = NaturalGreen,
    onPrimaryContainer = NaturalGreenLight,
    background = NaturalText,
    onBackground = NaturalBackground,
    surface = NaturalSubtext,
    onSurface = NaturalBackground,
    surfaceVariant = NaturalMuted,
    onSurfaceVariant = NaturalCard,
    secondary = NaturalGreenLight,
    onSecondary = NaturalGreen
  )

private val LightColorScheme =
  lightColorScheme(
    primary = NaturalGreen,
    onPrimary = NaturalBackground,
    primaryContainer = NaturalGreenLight,
    onPrimaryContainer = NaturalGreen,
    background = NaturalBackground,
    onBackground = NaturalText,
    surface = Color.White,
    onSurface = NaturalText,
    surfaceVariant = NaturalCard,
    onSurfaceVariant = NaturalMuted,
    secondary = NaturalSubtext,
    onSecondary = NaturalBackground,
    outline = NaturalBorder,
    outlineVariant = NaturalBorder
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Disable dynamic color to enforce Natural Tones theme
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
