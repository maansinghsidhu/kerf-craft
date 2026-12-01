package io.appfactory.kerfcraft.ui.theme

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

// Replace these starter tokens with your bespoke palette from docs/DESIGN_IDENTITY.md
private val LightColors =
    lightColorScheme(
        primary = Color(0xFF1F5E5B),
        onPrimary = Color(0xFFFFFFFF),
        surface = Color(0xFFFBF9F5),
        onSurface = Color(0xFF191C1B),
    )

private val DarkColors =
    darkColorScheme(
        primary = Color(0xFF7FD5CE),
        onPrimary = Color(0xFF003734),
        surface = Color(0xFF111413),
        onSurface = Color(0xFFE1E3E1),
    )

@Composable
fun AppFactoryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> DarkColors
            else -> LightColors
        }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
