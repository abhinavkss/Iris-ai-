package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val IrisDarkColorScheme = darkColorScheme(
    primary = IrisCyan,
    onPrimary = IrisVoid,
    primaryContainer = IrisCobalt,
    onPrimaryContainer = IrisCyanBright,
    secondary = IrisElectricBlue,
    onSecondary = IrisTextPrimary,
    secondaryContainer = IrisSurfaceHigh,
    onSecondaryContainer = IrisCyanBright,
    tertiary = IrisIceTeal,
    onTertiary = IrisVoid,
    background = IrisVoid,
    onBackground = IrisTextPrimary,
    surface = IrisSurface,
    onSurface = IrisTextPrimary,
    surfaceVariant = IrisSurfaceHigh,
    onSurfaceVariant = IrisTextSecondary,
    surfaceContainerLowest = IrisVoid,
    surfaceContainerLow = IrisDeepSpace,
    surfaceContainer = IrisSurface,
    surfaceContainerHigh = IrisSurfaceHigh,
    surfaceContainerHighest = IrisSurfaceHighest,
    outline = IrisBorder,
    outlineVariant = IrisBorderSubtle,
    error = IrisCrimson,
    onError = IrisVoid,
    errorContainer = IrisCrimsonSurface,
    onErrorContainer = IrisCrimson
)

val IrisShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun IrisAiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = IrisDarkColorScheme,
        typography = IrisTypography,
        shapes = IrisShapes,
        content = content
    )
}
