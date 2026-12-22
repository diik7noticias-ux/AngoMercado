package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AppThemePalette

@Immutable
data class KonexaoThemeVisualSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val lightColors: ColorScheme,
    val darkColors: ColorScheme,
    val gradientColors: List<Color>,
    val accentColor: Color,
)

private val SolarDarkColorScheme = darkColorScheme(
    primary = IndigoPrimaryDark,
    onPrimary = Color(0xFF381005),
    primaryContainer = IndigoContainerDark,
    onPrimaryContainer = Color(0xFFFFDDD4),
    secondary = SkySecondaryDark,
    onSecondary = Color(0xFF3B0610),
    secondaryContainer = SkyContainerDark,
    onSecondaryContainer = Color(0xFFFCE3E7),
    tertiary = EmeraldTertiaryDark,
    onTertiary = Color(0xFF032818),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = Color(0xFFD7F9EA),
    background = Color(0xFF0E1015),
    onBackground = Color(0xFFF6F7FA),
    surface = Color(0xFF161820),
    onSurface = Color(0xFFF6F7FA),
    surfaceVariant = Color(0xFF22252F),
    onSurfaceVariant = Color(0xFF9EA3B2),
    surfaceContainerLowest = Color(0xFF0F1117),
    surfaceContainerLow = Color(0xFF14161E),
    surfaceContainer = Color(0xFF1A1D26),
    surfaceContainerHigh = Color(0xFF232631),
    surfaceContainerHighest = Color(0xFF2C303E),
    outline = Color(0xFF3C4150),
    outlineVariant = Color(0xFF282B36),
    error = Color(0xFFF97066),
    errorContainer = Color(0xFF5A1A15),
)

private val SolarLightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = IndigoContainer,
    onPrimaryContainer = OnIndigoContainer,
    secondary = SkySecondary,
    onSecondary = Color.White,
    secondaryContainer = SkyContainer,
    onSecondaryContainer = OnSkyContainer,
    tertiary = EmeraldTertiary,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = OnEmeraldContainer,
    background = Color(0xFFF4F5F8),
    onBackground = Color(0xFF16151B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF16151B),
    surfaceVariant = Color(0xFFECEEF3),
    onSurfaceVariant = Color(0xFF646875),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F9FB),
    surfaceContainer = Color(0xFFF2F4F7),
    surfaceContainerHigh = Color(0xFFEBEEF3),
    surfaceContainerHighest = Color(0xFFE2E5EC),
    outline = Color(0xFFCDD2DC),
    outlineVariant = Color(0xFFE2E5EC),
    error = ErrorRed,
    errorContainer = ErrorContainer,
)

private val AmeixaLightColorScheme = lightColorScheme(
    primary = Color(0xFF8B0E66),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFCE4F3),
    onPrimaryContainer = Color(0xFF420430),
    secondary = Color(0xFFAD1457),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFCE4EC),
    onSecondaryContainer = Color(0xFF480620),
    tertiary = EmeraldTertiary,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = OnEmeraldContainer,
    background = Color(0xFFF7F5F8),
    onBackground = Color(0xFF1B1420),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1420),
    surfaceVariant = Color(0xFFEDE8F2),
    onSurfaceVariant = Color(0xFF675D70),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAF7FB),
    surfaceContainer = Color(0xFFF3EFF6),
    surfaceContainerHigh = Color(0xFFEDE7F0),
    surfaceContainerHighest = Color(0xFFE5DEE9),
    outline = Color(0xFFD2C7D9),
    outlineVariant = Color(0xFFE6DEEC),
    error = ErrorRed,
    errorContainer = ErrorContainer,
)

private val AmeixaDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF072C4),
    onPrimary = Color(0xFF3F022D),
    primaryContainer = Color(0xFF5E0B46),
    onPrimaryContainer = Color(0xFFFDE4F5),
    secondary = Color(0xFFF48FB1),
    onSecondary = Color(0xFF3F051E),
    secondaryContainer = Color(0xFF5B1037),
    onSecondaryContainer = Color(0xFFFCE4F1),
    tertiary = EmeraldTertiaryDark,
    onTertiary = Color(0xFF032818),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = Color(0xFFD7F9EA),
    background = Color(0xFF100C12),
    onBackground = Color(0xFFF7F4F9),
    surface = Color(0xFF19141D),
    onSurface = Color(0xFFF7F4F9),
    surfaceVariant = Color(0xFF261F2B),
    onSurfaceVariant = Color(0xFFB5A8BE),
    surfaceContainerLowest = Color(0xFF130E16),
    surfaceContainerLow = Color(0xFF18131B),
    surfaceContainer = Color(0xFF1E1722),
    surfaceContainerHigh = Color(0xFF261E2C),
    surfaceContainerHighest = Color(0xFF312738),
    outline = Color(0xFF473A50),
    outlineVariant = Color(0xFF2E2435),
    error = Color(0xFFF97066),
    errorContainer = Color(0xFF5A1A15),
)

private val OceanoLightColorScheme = lightColorScheme(
    primary = Color(0xFF0B869C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9F4F8),
    onPrimaryContainer = Color(0xFF03353F),
    secondary = Color(0xFF4C266E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFECE3F5),
    onSecondaryContainer = Color(0xFF2A0F42),
    tertiary = EmeraldTertiary,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = OnEmeraldContainer,
    background = Color(0xFFF3F6F9),
    onBackground = Color(0xFF111A22),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111A22),
    surfaceVariant = Color(0xFFE6EFF4),
    onSurfaceVariant = Color(0xFF586774),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F8FB),
    surfaceContainer = Color(0xFFEFF3F7),
    surfaceContainerHigh = Color(0xFFE8EEF3),
    surfaceContainerHighest = Color(0xFFDFE6ED),
    outline = Color(0xFFC5D4DF),
    outlineVariant = Color(0xFFDEE8EF),
    error = ErrorRed,
    errorContainer = ErrorContainer,
)

private val OceanoDarkColorScheme = darkColorScheme(
    primary = Color(0xFF4FD1E6),
    onPrimary = Color(0xFF02313A),
    primaryContainer = Color(0xFF0B4F5E),
    onPrimaryContainer = Color(0xFFD9F5FA),
    secondary = Color(0xFFC084FC),
    onSecondary = Color(0xFF2D0D4A),
    secondaryContainer = Color(0xFF462368),
    onSecondaryContainer = Color(0xFFF1E6FC),
    tertiary = EmeraldTertiaryDark,
    onTertiary = Color(0xFF032818),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = Color(0xFFD7F9EA),
    background = Color(0xFF0B1015),
    onBackground = Color(0xFFF3F7FA),
    surface = Color(0xFF131B22),
    onSurface = Color(0xFFF3F7FA),
    surfaceVariant = Color(0xFF1E2833),
    onSurfaceVariant = Color(0xFF98A9B7),
    surfaceContainerLowest = Color(0xFF0E141B),
    surfaceContainerLow = Color(0xFF121921),
    surfaceContainer = Color(0xFF17202A),
    surfaceContainerHigh = Color(0xFF1F2B37),
    surfaceContainerHighest = Color(0xFF283645),
    outline = Color(0xFF344454),
    outlineVariant = Color(0xFF222D39),
    error = Color(0xFFF97066),
    errorContainer = Color(0xFF5A1A15),
)

private val NoiteLightColorScheme = lightColorScheme(
    primary = Color(0xFF24305E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E7F6),
    onPrimaryContainer = Color(0xFF121835),
    secondary = Color(0xFF465992),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9EDF8),
    onSecondaryContainer = Color(0xFF1A2445),
    tertiary = EmeraldTertiary,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = OnEmeraldContainer,
    background = Color(0xFFF4F5F8),
    onBackground = Color(0xFF121520),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF121520),
    surfaceVariant = Color(0xFFEBEEF4),
    onSurfaceVariant = Color(0xFF5B6276),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F8FA),
    surfaceContainer = Color(0xFFF0F2F6),
    surfaceContainerHigh = Color(0xFFE9ECF2),
    surfaceContainerHighest = Color(0xFFE1E5ED),
    outline = Color(0xFFCBD0DE),
    outlineVariant = Color(0xFFE0E4EE),
    error = ErrorRed,
    errorContainer = ErrorContainer,
)

private val NoiteDarkColorScheme = darkColorScheme(
    primary = Color(0xFF93A7EE),
    onPrimary = Color(0xFF10193D),
    primaryContainer = Color(0xFF273566),
    onPrimaryContainer = Color(0xFFE5EAFA),
    secondary = Color(0xFFAAB8E6),
    onSecondary = Color(0xFF172042),
    secondaryContainer = Color(0xFF313F70),
    onSecondaryContainer = Color(0xFFEAEEF9),
    tertiary = EmeraldTertiaryDark,
    onTertiary = Color(0xFF032818),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = Color(0xFFD7F9EA),
    background = Color(0xFF0A0D15),
    onBackground = Color(0xFFF4F6FB),
    surface = Color(0xFF121724),
    onSurface = Color(0xFFF4F6FB),
    surfaceVariant = Color(0xFF1C2334),
    onSurfaceVariant = Color(0xFF96A1BC),
    surfaceContainerLowest = Color(0xFF0D111C),
    surfaceContainerLow = Color(0xFF111623),
    surfaceContainer = Color(0xFF161C2C),
    surfaceContainerHigh = Color(0xFF1D2539),
    surfaceContainerHighest = Color(0xFF263048),
    outline = Color(0xFF323D5B),
    outlineVariant = Color(0xFF20283E),
    error = Color(0xFFF97066),
    errorContainer = Color(0xFF5A1A15),
)

val KonexaoThemeCatalog: List<KonexaoThemeVisualSpec> = listOf(
    KonexaoThemeVisualSpec(
        id = AppThemePalette.SOLAR,
        title = "Laranja Solar",
        subtitle = "Padrão vibrante",
        lightColors = SolarLightColorScheme,
        darkColors = SolarDarkColorScheme,
        gradientColors = listOf(Color(0xFFEB6B2C), Color(0xFFD63B2F), Color(0xFFC62839)),
        accentColor = Color(0xFFE04F26),
    ),
    KonexaoThemeVisualSpec(
        id = AppThemePalette.AMEIXA,
        title = "Ameixa Real",
        subtitle = "Magenta intenso",
        lightColors = AmeixaLightColorScheme,
        darkColors = AmeixaDarkColorScheme,
        gradientColors = listOf(Color(0xFF9E1174), Color(0xFF6E0A5A), Color(0xFF42063E)),
        accentColor = Color(0xFF8B0E66),
    ),
    KonexaoThemeVisualSpec(
        id = AppThemePalette.OCEANO,
        title = "Turquesa Oceano",
        subtitle = "Fresco & moderno",
        lightColors = OceanoLightColorScheme,
        darkColors = OceanoDarkColorScheme,
        gradientColors = listOf(Color(0xFF0D8CA3), Color(0xFF2A5988), Color(0xFF4C266E)),
        accentColor = Color(0xFF0B869C),
    ),
    KonexaoThemeVisualSpec(
        id = AppThemePalette.NOITE,
        title = "Azul-Noite",
        subtitle = "Sóbrio & executivo",
        lightColors = NoiteLightColorScheme,
        darkColors = NoiteDarkColorScheme,
        gradientColors = listOf(Color(0xFF1B2340), Color(0xFF27345E), Color(0xFF394980)),
        accentColor = Color(0xFF212D56),
    ),
)

fun resolveKonexaoThemeSpec(themeId: String): KonexaoThemeVisualSpec =
    KonexaoThemeCatalog.firstOrNull { it.id.equals(themeId, ignoreCase = true) }
        ?: KonexaoThemeCatalog.first()

val LocalKonexaoThemeGradient = staticCompositionLocalOf {
    KonexaoThemeCatalog.first().gradientColors
}

val AngoMercadoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun AngoMercadoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorTheme: String = AppThemePalette.SOLAR,
    content: @Composable () -> Unit,
) {
    val spec = resolveKonexaoThemeSpec(colorTheme)
    val colorScheme = if (darkTheme) spec.darkColors else spec.lightColors

    CompositionLocalProvider(
        LocalKonexaoThemeGradient provides spec.gradientColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AngoMercadoShapes,
            content = content,
        )
    }
}
