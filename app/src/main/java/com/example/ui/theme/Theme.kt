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

private val DarkColorScheme = darkColorScheme(
    primary = MotoAmber,
    onPrimary = AsphaltDeep,
    primaryContainer = MotoAmberContainer,
    onPrimaryContainer = MotoAmberOnContainer,
    secondary = IntercomTeal,
    onSecondary = AsphaltDeep,
    secondaryContainer = IntercomTealContainer,
    onSecondaryContainer = IntercomTealOnContainer,
    tertiary = WarningGold,
    onTertiary = AsphaltDeep,
    background = AsphaltDeep,
    onBackground = CrispWhite,
    surface = CarbonSlate,
    onSurface = CrispWhite,
    surfaceVariant = VisorElevated,
    onSurfaceVariant = SteelMuted,
    outline = VisorBorder,
    error = AlertRed,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = MotoAmberDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5D6),
    onPrimaryContainer = Color(0xFF4A1900),
    secondary = IntercomTealDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAF0),
    onSecondaryContainer = Color(0xFF00382C),
    tertiary = WarningGold,
    onTertiary = Color.White,
    background = DaylightBg,
    onBackground = DaylightInk,
    surface = DaylightSurface,
    onSurface = DaylightInk,
    surfaceVariant = DaylightSurfaceVariant,
    onSurfaceVariant = DaylightMuted,
    outline = Color(0xFFCBD5E1),
    error = AlertRed,
    onError = Color.White
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RsDostTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
