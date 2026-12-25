package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BancadaCartColorScheme = darkColorScheme(
    primary = WorkbenchCyan,
    onPrimary = WorkbenchBg,
    primaryContainer = WorkbenchCyanContainer,
    onPrimaryContainer = WorkbenchCyan,
    secondary = WorkbenchAmber,
    onSecondary = WorkbenchBg,
    secondaryContainer = WorkbenchAmberContainer,
    onSecondaryContainer = WorkbenchAmber,
    tertiary = WorkbenchGreen,
    onTertiary = WorkbenchBg,
    tertiaryContainer = WorkbenchGreenContainer,
    onTertiaryContainer = WorkbenchGreen,
    error = WorkbenchRed,
    onError = WorkbenchTextPrimary,
    errorContainer = WorkbenchRedContainer,
    onErrorContainer = WorkbenchRed,
    background = WorkbenchBg,
    onBackground = WorkbenchTextPrimary,
    surface = WorkbenchSurface,
    onSurface = WorkbenchTextPrimary,
    surfaceVariant = WorkbenchSurfaceElevated,
    onSurfaceVariant = WorkbenchTextSecondary,
    outline = WorkbenchBorder,
    outlineVariant = WorkbenchBorderBright,
)

private val BancadaCartShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun BancadaCartTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = BancadaCartColorScheme,
        typography = WorkbenchTypography,
        shapes = BancadaCartShapes,
        content = content,
    )
}
