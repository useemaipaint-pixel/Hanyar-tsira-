package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HanyarLightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = PureWhite,
    primaryContainer = LightBlueChip,
    onPrimaryContainer = DeepNavy,
    secondary = DeepNavy,
    onSecondary = PureWhite,
    secondaryContainer = IceBlueSurface,
    onSecondaryContainer = DeepNavy,
    tertiary = EmeraldAccent,
    onTertiary = PureWhite,
    background = SoftCanvasBg,
    onBackground = TextPrimaryLight,
    surface = PureWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = IceBlueSurface,
    onSurfaceVariant = TextSecondaryLight,
    outline = BorderLight,
    outlineVariant = BorderLight,
    error = RedAccent,
    onError = PureWhite,
)

private val HanyarDarkColorScheme = darkColorScheme(
    primary = BrightBlue,
    onPrimary = PureWhite,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = SkyBlueAccent,
    secondary = SkyBlueAccent,
    onSecondary = DeepNavy,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = EmeraldAccent,
    onTertiary = PureWhite,
    background = DarkBackground,
    onBackground = TextPrimaryDark,
    surface = DarkSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = RedAccent,
    onError = PureWhite,
)

val HanyarShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun HanyarTsiraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isArabic: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) HanyarDarkColorScheme else HanyarLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildAppTypography(isArabic = isArabic),
        shapes = HanyarShapes,
        content = content,
    )
}
