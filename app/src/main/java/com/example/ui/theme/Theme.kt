package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = InvoiceRoyalBlue,
    onPrimary = PaperWhite,
    primaryContainer = InvoiceBlueContainer,
    onPrimaryContainer = InvoiceOnBlueContainer,
    secondary = InvoiceAmberAccent,
    onSecondary = InkBlack,
    secondaryContainer = InvoiceAmberContainer,
    onSecondaryContainer = InkBlack,
    tertiary = WhatsAppGreen,
    onTertiary = PaperWhite,
    background = DeskBackgroundLight,
    onBackground = InkBlack,
    surface = CardSurfaceLight,
    onSurface = InkBlack,
    surfaceVariant = InvoiceBlueContainer.copy(alpha = 0.45f),
    onSurfaceVariant = InkMuted,
    outline = HairlineBorder,
    error = InvoiceRedNumber,
    onError = PaperWhite
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkTextPrimary,
    secondary = InvoiceAmberAccent,
    onSecondary = InkBlack,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = InvoiceAmberContainer,
    tertiary = WhatsAppGreen,
    onTertiary = PaperWhite,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkSurfaceVariant,
    error = InvoiceRedNumber,
    onError = PaperWhite
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun FayezInvoiceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
