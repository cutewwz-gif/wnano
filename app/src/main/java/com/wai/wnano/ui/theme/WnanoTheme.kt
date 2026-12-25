package com.wai.wnano.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import com.wai.wnano.ui.components.LocalHapticsEnabled

private val scheme = ColorScheme(
    primary = Color(0xFFFFB020),
    primaryDim = Color(0xFFE09A12),
    onPrimary = Color(0xFF1A1200),
    primaryContainer = Color(0xFF3A2A08),
    onPrimaryContainer = Color(0xFFFFE2A8),
    secondary = Color(0xFFD0D4DE),
    secondaryDim = Color(0xFFA8AEBC),
    onSecondary = Color(0xFF16181E),
    secondaryContainer = Color(0xFF2A2E38),
    onSecondaryContainer = Color(0xFFE6E9F2),
    tertiary = Color(0xFF8ED0FF),
    tertiaryDim = Color(0xFF6BB4E6),
    onTertiary = Color(0xFF002033),
    tertiaryContainer = Color(0xFF16344A),
    onTertiaryContainer = Color(0xFFD6ECFF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color.Black,
    onBackground = Color(0xFFE6E9F2),
    onSurface = Color(0xFFE6E9F2),
    onSurfaceVariant = Color(0xFFC3C8D8),
    outline = Color(0xFF8D94A8),
    outlineVariant = Color(0xFF454B5E),
    surfaceContainerLow = Color(0xFF151922),
    surfaceContainer = Color(0xFF1B1F29),
    surfaceContainerHigh = Color(0xFF252A36)
)

@Composable
fun WnanoTheme(
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalHapticsEnabled provides hapticsEnabled) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
