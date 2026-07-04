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

private val GeometricColorScheme =
  lightColorScheme(
    primary = StudioGold,
    secondary = StudioAmber,
    tertiary = StudioAccent,
    background = StudioBlack,
    surface = StudioDarkGray,
    onPrimary = StudioBlack,
    onSecondary = StudioBlack,
    onBackground = StudioTextWhite,
    onSurface = StudioTextWhite,
    surfaceVariant = StudioCardGray,
    onSurfaceVariant = StudioTextGray
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = false, // default to geometric light theme
  dynamicColor: Boolean = false, // disable dynamic color to keep our customized aesthetic
  content: @Composable () -> Unit,
) {
  val colorScheme = GeometricColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
