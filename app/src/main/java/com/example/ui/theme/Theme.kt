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

private val DarkColorScheme = darkColorScheme(
    primary = DarkPastelBluePrimary,
    secondary = DarkPastelBlueSecondary,
    tertiary = DarkPastelBluePrimary,
    background = DarkPastelBlueBackground,
    surface = DarkPastelBlueSurface,
    surfaceVariant = DarkPastelBlueSurfaceVariant,
    onPrimary = DarkPastelBlueBackground,
    onSecondary = DarkPastelBlueBackground,
    onBackground = TextLight,
    onSurface = TextLight,
    onSurfaceVariant = TextLight
)

private val LightColorScheme = lightColorScheme(
    primary = PastelBluePrimary,
    secondary = PastelBlueSecondary,
    tertiary = PastelBlueTertiary,
    background = SoftBlueBackground,
    surface = SoftBlueSurface,
    surfaceVariant = SoftBlueSurfaceVariant,
    onPrimary = SoftBlueSurface,
    onSecondary = SoftBlueSurface,
    onBackground = TextDark,
    onSurface = TextDark,
    onSurfaceVariant = TextDark
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Set default to false to prioritize our custom pastel blue palette requested by user
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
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
        typography = Typography,
        content = content
    )
}
