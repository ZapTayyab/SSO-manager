package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF10151E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7FF9E),
    onPrimaryContainer = BentoLimeInk,
    secondary = Color(0xFF6B4CE6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEAE0FF),
    onSecondaryContainer = BentoLavenderInk,
    tertiary = Color(0xFFB83B78),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE0EF),
    onTertiaryContainer = BentoPinkInk,
    error = ConflictCrimson,
    onError = Color.White,
    errorContainer = ConflictCrimsonContainer,
    onErrorContainer = ConflictCrimsonOnContainer,
    background = IvoryPaper,
    onBackground = SlateInk,
    surface = CrispSurface,
    onSurface = SlateInk,
    surfaceVariant = SoftAlabaster,
    onSurfaceVariant = SlateMuted,
    outline = SlateOutline,
    outlineVariant = Color(0xFFE2E6EE)
)

private val DarkColorScheme = darkColorScheme(
    primary = BentoLime,
    onPrimary = BentoLimeInk,
    primaryContainer = Color(0xFF26330A),
    onPrimaryContainer = BentoLime,
    secondary = BentoLavender,
    onSecondary = BentoLavenderInk,
    secondaryContainer = Color(0xFF292040),
    onSecondaryContainer = BentoLavender,
    tertiary = BentoPink,
    onTertiary = BentoPinkInk,
    tertiaryContainer = Color(0xFF3A1C2D),
    onTertiaryContainer = BentoPink,
    error = DarkCrimson,
    onError = DarkObsidian,
    errorContainer = DarkCrimsonContainer,
    onErrorContainer = Color(0xFFFEE2E2),
    background = DarkObsidian,
    onBackground = DarkIvoryInk,
    surface = DarkSurface,
    onSurface = DarkIvoryInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkSlateMuted,
    outline = Color(0xFF2D3548),
    outlineVariant = Color(0xFF1F2534)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SsoTimetableTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    // Pass static ColorScheme directly (avoids 17 root-level animateColorAsState passes for snappy frame times)
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
