package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val HalchalLightColorScheme = lightColorScheme(
    primary = HalchalOrangeRed,
    onPrimary = Color.White,
    primaryContainer = HalchalOrangeSoft,
    onPrimaryContainer = HalchalOrangeRedDark,
    secondary = HalchalSaffron,
    onSecondary = TextEspresso,
    secondaryContainer = HalchalSaffronSoft,
    onSecondaryContainer = TextEspresso,
    tertiary = StatusOpenGreen,
    onTertiary = Color.White,
    tertiaryContainer = StatusOpenGreenSoft,
    onTertiaryContainer = StatusOpenGreen,
    background = CreamBackground,
    onBackground = TextEspresso,
    surface = CardWhite,
    onSurface = TextEspresso,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = TextMutedBrown,
    outline = DividerWarm,
    outlineVariant = DividerWarm,
    error = StatusClosedRed,
    onError = Color.White,
    errorContainer = StatusClosedRedSoft,
    onErrorContainer = StatusClosedRed
)

private val HalchalDarkColorScheme = darkColorScheme(
    primary = HalchalOrangeRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF5A1D0D),
    onPrimaryContainer = HalchalOrangeSoft,
    secondary = HalchalSaffron,
    onSecondary = TextEspresso,
    secondaryContainer = Color(0xFF4A3500),
    onSecondaryContainer = HalchalSaffronSoft,
    tertiary = StatusOpenGreen,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkTextCream,
    surface = DarkSurface,
    onSurface = DarkTextCream,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextMuted,
    outline = Color(0xFF4A382E),
    error = Color(0xFFF87171),
    onError = DarkBackground
)

val HalchalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HalchalTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) HalchalDarkColorScheme else HalchalLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = HalchalTypography,
        shapes = HalchalShapes,
        content = content
    )
}
