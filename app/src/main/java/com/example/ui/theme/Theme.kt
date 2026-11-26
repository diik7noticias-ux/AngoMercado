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
    primary = TerracottaPrimaryDark,
    onPrimary = Color(0xFF5F1400),
    primaryContainer = TerracottaContainerDark,
    onPrimaryContainer = Color(0xFFFFDAD1),
    secondary = SaffronSecondaryDark,
    onSecondary = Color(0xFF452700),
    secondaryContainer = SaffronContainerDark,
    onSecondaryContainer = Color(0xFFFFE5C2),
    tertiary = PalmGreenTertiaryDark,
    onTertiary = Color(0xFF003828),
    tertiaryContainer = PalmGreenContainerDark,
    onTertiaryContainer = Color(0xFFC4F1DF),
    background = CharcoalBackground,
    onBackground = CreamOnSurface,
    surface = CharcoalSurface,
    onSurface = CreamOnSurface,
    surfaceVariant = CharcoalSurfaceVariant,
    onSurfaceVariant = CreamMuted,
    outline = CharcoalOutline,
    outlineVariant = Color(0xFF3A302A),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
)

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = SaffronSecondary,
    onSecondary = Color.White,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = OnSaffronContainer,
    tertiary = PalmGreenTertiary,
    onTertiary = Color.White,
    tertiaryContainer = PalmGreenContainer,
    onTertiaryContainer = OnPalmGreenContainer,
    background = WarmSandBackground,
    onBackground = EspressoOnSurface,
    surface = WarmSandSurface,
    onSurface = EspressoOnSurface,
    surfaceVariant = WarmSandSurfaceVariant,
    onSurfaceVariant = EspressoMuted,
    outline = WarmOutline,
    outlineVariant = Color(0xFFEBE1D6),
    error = ErrorRed,
    errorContainer = ErrorContainer,
)

val AngoMercadoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AngoMercadoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AngoMercadoShapes,
        content = content,
    )
}
