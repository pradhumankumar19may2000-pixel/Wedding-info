package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonSoft,
    onPrimaryContainer = CrimsonDark,
    secondary = MarigoldGold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3D6),
    onSecondaryContainer = Color(0xFF543700),
    tertiary = ConfirmedEmerald,
    onTertiary = Color.White,
    tertiaryContainer = ConfirmedEmeraldSoft,
    onTertiaryContainer = Color(0xFF0A3D24),
    background = IvoryBackground,
    onBackground = InkCharcoal,
    surface = Color.White,
    onSurface = InkCharcoal,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = MutedPlumGray,
    outline = GoldHairline.copy(alpha = 0.55f),
    outlineVariant = Color(0xFFE6D8CA)
)

private val DarkColorScheme = darkColorScheme(
    primary = VelvetRoseLight,
    onPrimary = Color(0xFF560A1B),
    primaryContainer = Color(0xFF6B1326),
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = VelvetGoldLight,
    onSecondary = Color(0xFF422C00),
    secondaryContainer = Color(0xFF5F4100),
    onSecondaryContainer = Color(0xFFFFE5AE),
    tertiary = Color(0xFF7AD9A8),
    onTertiary = Color(0xFF003821),
    tertiaryContainer = Color(0xFF0B5133),
    onTertiaryContainer = Color(0xFF9DF5C5),
    background = VelvetBackground,
    onBackground = VelvetOnDark,
    surface = VelvetSurface,
    onSurface = VelvetOnDark,
    surfaceVariant = VelvetSurfaceVariant,
    onSurfaceVariant = Color(0xFFD5C1C6),
    outline = ChampagneGold.copy(alpha = 0.35f),
    outlineVariant = Color(0xFF473339)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun WeddingFinderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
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
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
