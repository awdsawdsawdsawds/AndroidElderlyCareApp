package com.example.myapplication.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = BrandBlueDark,
    onPrimary = DarkBackground,
    primaryContainer = BrandBlueContainerDark,
    onPrimaryContainer = DarkText,
    secondary = AccentTealDark,
    onSecondary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkText,
    outline = DarkOutline,
    error = AlertRedDark,
    onError = DarkBackground,
    errorContainer = AlertRedContainerDark,
    onErrorContainer = AlertRedDark
)

private val LightColorScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = WarmSurface,
    primaryContainer = BrandBlueContainer,
    onPrimaryContainer = WarmText,
    secondary = AccentTeal,
    onSecondary = WarmSurface,
    background = WarmBackground,
    onBackground = WarmText,
    surface = WarmSurface,
    onSurface = WarmText,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = WarmTextMuted,
    outline = WarmOutline,
    error = AlertRed,
    onError = WarmSurface,
    errorContainer = AlertRedContainer,
    onErrorContainer = AlertRed,
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    largeFontEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = elderCareTypography(largeFontEnabled),
        content = content
    )
}
