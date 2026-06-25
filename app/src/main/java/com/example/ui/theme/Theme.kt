package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = ColorElectricIndigo,
    secondary = ColorAmberUrgent,
    tertiary = ColorMutedGreen,
    background = ColorNearBlack,
    surface = ColorSurfaceDark,
    surfaceVariant = ColorBriefingDark,
    onBackground = ColorSlateText,
    onSurface = ColorSlateText,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    onSecondary = androidx.compose.ui.graphics.Color.Black,
    outline = ColorSlateSecondary,
    inverseSurface = ColorConsoleDark
  )

private val LightColorScheme =
  lightColorScheme(
    primary = ColorElectricIndigo,
    secondary = ColorAmberUrgent,
    tertiary = ColorMutedGreen,
    background = androidx.compose.ui.graphics.Color.White,
    surface = androidx.compose.ui.graphics.Color(0xFFF1F5F9), // Beautiful clean slate container background
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFF8FAFC), // Soft white briefing card
    onBackground = androidx.compose.ui.graphics.Color(0xFF0F172A), // Dark slate text
    onSurface = androidx.compose.ui.graphics.Color(0xFF0F172A), // Dark slate text
    onPrimary = androidx.compose.ui.graphics.Color.White,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    outline = androidx.compose.ui.graphics.Color(0xFF64748B), // Slate-500 secondary text / outline
    inverseSurface = androidx.compose.ui.graphics.Color(0xFFE2E8F0) // Clean console card background
  )


@Composable
fun MyApplicationTheme(
  themeMode: String = "default",
  content: @Composable () -> Unit,
) {
  val colorScheme = when (themeMode) {
    "dark" -> DarkColorScheme
    "white", "default" -> LightColorScheme
    else -> LightColorScheme
  }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
