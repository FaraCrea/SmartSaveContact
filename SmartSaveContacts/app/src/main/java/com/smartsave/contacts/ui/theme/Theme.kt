package com.smartsave.contacts.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * "Emerald & Gold" — a deep emerald brand with a warm gold accent. Gold is reserved
 * for things that want attention (pending numbers, premium highlights), emerald for
 * everything the user can act on. Every color is a constant: no dynamic color, no
 * runtime palette work, nothing that costs battery.
 */

private val Emerald900 = Color(0xFF03342C)
private val Emerald800 = Color(0xFF064E42)
private val Emerald700 = Color(0xFF0A6B59)
private val Emerald600 = Color(0xFF0A7A63)
private val Emerald400 = Color(0xFF2FC49F)
private val Emerald300 = Color(0xFF4FE0BE)
private val Emerald100 = Color(0xFFCFF5EA)
private val Gold700 = Color(0xFF8F5B00)
private val Gold400 = Color(0xFFF2C14E)
private val Gold100 = Color(0xFFFFE8B8)

private val LightColors =
    lightColorScheme(
        primary = Emerald600,
        onPrimary = Color.White,
        primaryContainer = Emerald100,
        onPrimaryContainer = Color(0xFF00241D),
        secondary = Color(0xFF3F5F57),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD7EBE4),
        onSecondaryContainer = Color(0xFF0B201B),
        tertiary = Gold700,
        onTertiary = Color.White,
        tertiaryContainer = Gold100,
        onTertiaryContainer = Color(0xFF2B1A00),
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = Color(0xFFF5F8F7),
        onBackground = Color(0xFF111917),
        surface = Color(0xFFF5F8F7),
        onSurface = Color(0xFF111917),
        surfaceVariant = Color(0xFFDCE6E2),
        onSurfaceVariant = Color(0xFF475551),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFEFF4F2),
        surfaceContainer = Color(0xFFE9F0ED),
        surfaceContainerHigh = Color(0xFFE3EBE8),
        surfaceContainerHighest = Color(0xFFDCE6E2),
        outline = Color(0xFF75837F),
        outlineVariant = Color(0xFFC9D5D1),
    )

private val DarkColors =
    darkColorScheme(
        primary = Emerald300,
        onPrimary = Color(0xFF00382E),
        primaryContainer = Color(0xFF0B4F43),
        onPrimaryContainer = Emerald100,
        secondary = Color(0xFFB3CEC6),
        onSecondary = Color(0xFF1D352F),
        secondaryContainer = Color(0xFF2C443E),
        onSecondaryContainer = Color(0xFFD7EBE4),
        tertiary = Gold400,
        onTertiary = Color(0xFF3F2A00),
        tertiaryContainer = Color(0xFF5C3F00),
        onTertiaryContainer = Gold100,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = Color(0xFF070D0C),
        onBackground = Color(0xFFE1E8E5),
        surface = Color(0xFF070D0C),
        onSurface = Color(0xFFE1E8E5),
        surfaceVariant = Color(0xFF34413D),
        onSurfaceVariant = Color(0xFFB9C8C3),
        surfaceContainerLowest = Color(0xFF0F1716),
        surfaceContainerLow = Color(0xFF121B19),
        surfaceContainer = Color(0xFF16211F),
        surfaceContainerHigh = Color(0xFF1C2826),
        surfaceContainerHighest = Color(0xFF23302D),
        outline = Color(0xFF83928D),
        outlineVariant = Color(0xFF2B3734),
    )

/** Brand colors that Material's scheme has no slot for: the hero gradient and status tones. */
@Immutable
data class BrandColors(
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val onHero: Color,
    val onHeroMuted: Color,
    val gold: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
) {
    val heroBrush: Brush get() = Brush.linearGradient(listOf(heroStart, heroMid, heroEnd))
    val goldBrush: Brush get() = Brush.linearGradient(listOf(gold, Color(0xFFE09A2B)))
    val ctaBrush: Brush get() = Brush.horizontalGradient(listOf(heroMid, heroEnd))
}

private val LightBrand =
    BrandColors(
        heroStart = Emerald900,
        heroMid = Emerald700,
        heroEnd = Color(0xFF12A383),
        onHero = Color.White,
        onHeroMuted = Color(0xCCFFFFFF),
        gold = Gold400,
        success = Color(0xFF13804F),
        successContainer = Color(0xFFD3F5E2),
        warning = Gold700,
        warningContainer = Gold100,
        info = Color(0xFF2458A6),
        infoContainer = Color(0xFFDCE7FA),
    )

private val DarkBrand =
    BrandColors(
        heroStart = Color(0xFF021F1A),
        heroMid = Emerald800,
        heroEnd = Color(0xFF0B7E67),
        onHero = Color.White,
        onHeroMuted = Color(0xB3FFFFFF),
        gold = Gold400,
        success = Emerald400,
        successContainer = Color(0xFF0E3B2C),
        warning = Gold400,
        warningContainer = Color(0xFF3E2C05),
        info = Color(0xFF9DBEF5),
        infoContainer = Color(0xFF1A2B47),
    )

val LocalBrand = staticCompositionLocalOf { LightBrand }

object SmartTheme {
    val brand: BrandColors
        @Composable
        @ReadOnlyComposable
        get() = LocalBrand.current
}

private val AppShapes =
    Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(32.dp),
    )

private val AppTypography =
    Typography(
        displaySmall = TextStyle(fontSize = 40.sp, lineHeight = 46.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
        headlineLarge = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp),
        headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
        headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
        titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold),
        titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
        titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
        bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
        labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp),
        labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.3.sp),
        labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
    )

@Composable
fun SmartSaveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    CompositionLocalProvider(LocalBrand provides if (darkTheme) DarkBrand else LightBrand) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = AppShapes,
            typography = AppTypography,
            content = content,
        )
    }
}
