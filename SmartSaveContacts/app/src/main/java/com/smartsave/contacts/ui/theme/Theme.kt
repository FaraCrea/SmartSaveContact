package com.smartsave.contacts.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Calm teal brand with a warm amber accent for "needs your attention" (pending).
private val LightColors =
    lightColorScheme(
        primary = Color(0xFF0B6B5D),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFBDF1E3),
        onPrimaryContainer = Color(0xFF00201A),
        secondary = Color(0xFF4A635C),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFCDE8E0),
        onSecondaryContainer = Color(0xFF06201B),
        tertiary = Color(0xFF8A5100),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFDDB5),
        onTertiaryContainer = Color(0xFF2C1600),
        background = Color(0xFFF4F9F7),
        onBackground = Color(0xFF161D1B),
        surface = Color(0xFFF4F9F7),
        onSurface = Color(0xFF161D1B),
        surfaceVariant = Color(0xFFDAE5E0),
        onSurfaceVariant = Color(0xFF3F4945),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFEDF4F1),
        surfaceContainer = Color(0xFFE8F0ED),
        surfaceContainerHigh = Color(0xFFE2EBE8),
        outline = Color(0xFF6F7975),
        outlineVariant = Color(0xFFBEC9C4),
    )

private val DarkColors =
    darkColorScheme(
        primary = Color(0xFF6FD9C3),
        onPrimary = Color(0xFF00382F),
        primaryContainer = Color(0xFF00504A),
        onPrimaryContainer = Color(0xFFBDF1E3),
        secondary = Color(0xFFB1CCC4),
        onSecondary = Color(0xFF1C352F),
        secondaryContainer = Color(0xFF334B45),
        onSecondaryContainer = Color(0xFFCDE8E0),
        tertiary = Color(0xFFFFB86B),
        onTertiary = Color(0xFF4A2800),
        tertiaryContainer = Color(0xFF6A3C00),
        onTertiaryContainer = Color(0xFFFFDDB5),
        background = Color(0xFF0E1513),
        onBackground = Color(0xFFDDE4E1),
        surface = Color(0xFF0E1513),
        onSurface = Color(0xFFDDE4E1),
        surfaceVariant = Color(0xFF3F4945),
        onSurfaceVariant = Color(0xFFBEC9C4),
        surfaceContainerLowest = Color(0xFF090F0E),
        surfaceContainerLow = Color(0xFF151D1B),
        surfaceContainer = Color(0xFF1A2220),
        surfaceContainerHigh = Color(0xFF242C2A),
        outline = Color(0xFF89938F),
        outlineVariant = Color(0xFF3F4945),
    )

private val AppShapes =
    Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(32.dp),
    )

private val AppTypography =
    Typography(
        headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold),
        titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
        titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
        bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
        labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
        labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    )

@Composable
fun SmartSaveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        shapes = AppShapes,
        typography = AppTypography,
        content = content,
    )
}
