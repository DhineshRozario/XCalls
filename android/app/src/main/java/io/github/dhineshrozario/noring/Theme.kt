package io.github.dhineshrozario.noring

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Navy = Color(0xFF1F2A5C)
private val Coral = Color(0xFFFF6B57)

private val Light = lightColorScheme(
    primary = Navy, onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE1FF), onPrimaryContainer = Color(0xFF0B1545),
    secondaryContainer = Color(0xFFDDE1FF), onSecondaryContainer = Color(0xFF0B1545),
    tertiaryContainer = Color(0xFFD5F2DF), onTertiaryContainer = Color(0xFF0B3D20),
    error = Color(0xFFB3261E), errorContainer = Color(0xFFFFDAD4), onErrorContainer = Color(0xFF410001),
    background = Color(0xFFF7F7FB), surface = Color(0xFFF7F7FB),
    surfaceContainerLow = Color.White, surfaceContainer = Color(0xFFEFEFF6),
    surfaceContainerHigh = Color(0xFFE9E9F2), surfaceContainerHighest = Color(0xFFE3E3ED),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFBAC3FF), onPrimary = Color(0xFF17235A),
    primaryContainer = Color(0xFF303C73), onPrimaryContainer = Color(0xFFDDE1FF),
    secondaryContainer = Color(0xFF303C73), onSecondaryContainer = Color(0xFFDDE1FF),
    tertiaryContainer = Color(0xFF1E5133), onTertiaryContainer = Color(0xFFD5F2DF),
    error = Coral, errorContainer = Color(0xFF7D2B20), onErrorContainer = Color(0xFFFFDAD4),
)

@Composable
fun NoRingTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
