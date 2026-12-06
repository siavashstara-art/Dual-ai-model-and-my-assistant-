package com.afrina.aimuse.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AfrinaDarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = DeepBlack,
    primaryContainer = AccentBronze,
    onPrimaryContainer = WarmIvory,
    secondary = ChampagneGoldLight,
    onSecondary = DeepBlack,
    background = DeepBlack,
    onBackground = WarmIvory,
    surface = SurfaceDark,
    onSurface = WarmIvory,
    surfaceVariant = CardDark,
    onSurfaceVariant = WarmIvoryMuted,
    error = ErrorRed,
    onError = DeepBlack
)

@Composable
fun AfrinaAimuseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AfrinaDarkColorScheme,
        typography = AfrinaTypography,
        content = content
    )
}
