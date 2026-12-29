package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme = darkColorScheme(
    primary = FocusCyan,
    onPrimary = SlateVoid,
    primaryContainer = SlateElevated,
    onPrimaryContainer = TextPrimary,
    secondary = FocusTeal,
    onSecondary = SlateVoid,
    tertiary = SmashCoral,
    onTertiary = TextPrimary,
    background = SlateVoid,
    onBackground = TextPrimary,
    surface = SlateDeep,
    onSurface = TextPrimary,
    surfaceVariant = SlateSurface,
    onSurfaceVariant = TextSecondary,
    error = SmashCrimson,
    onError = TextPrimary,
    outline = GlassBorder,
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun AppSmashTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = StudioDarkColorScheme,
        typography = Typography,
        shapes = StudioShapes,
        content = content,
    )
}
