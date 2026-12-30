/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

package `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import `in`.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni.data.ThemeMode

val ShriSaffron = Color(0xFFFF8F00)
val ShriVermilion = Color(0xFFD84315)
val ShriMagenta = Color(0xFF880E4F)
val ShriGold = Color(0xFFFFD54F)
val ShriCream = Color(0xFFFFF8E1)

private val LightColors = lightColorScheme(
    primary = ShriVermilion,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE0CC),
    onPrimaryContainer = Color(0xFF4A1200),
    secondary = ShriSaffron,
    onSecondary = Color(0xFF2B1700),
    tertiary = ShriMagenta,
    background = Color(0xFFFDF8F2),
    onBackground = Color(0xFF1D1512),
    surface = Color(0xFFFDF8F2),
    onSurface = Color(0xFF1D1512),
    surfaceVariant = Color(0xFFF3E6DC),
    onSurfaceVariant = Color(0xFF53433B),
    outline = Color(0xFF8A756A)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFAB70),
    onPrimary = Color(0xFF4D1400),
    primaryContainer = Color(0xFF7A2409),
    onPrimaryContainer = ShriCream,
    secondary = ShriGold,
    onSecondary = Color(0xFF332600),
    tertiary = Color(0xFFF48FB1),
    background = Color(0xFF160E0A),
    onBackground = Color(0xFFF6ECE6),
    surface = Color(0xFF160E0A),
    onSurface = Color(0xFFF6ECE6),
    surfaceVariant = Color(0xFF281D17),
    onSurfaceVariant = Color(0xFFD7C6BC),
    outline = Color(0xFF9C887D)
)

private val GrayscaleLightColors = lightColorScheme(
    primary = Color(0xFF111111),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E0E0),
    onPrimaryContainer = Color.Black,
    secondary = Color(0xFF333333),
    onSecondary = Color.White,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color(0xFFF5F5F5),
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFE5E5E5),
    onSurfaceVariant = Color(0xFF222222),
    outline = Color(0xFF444444)
)

private val GrayscaleDarkColors = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF333333),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFD0D0D0),
    onSecondary = Color.Black,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF121212),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF242424),
    onSurfaceVariant = Color(0xFFE0E0E0),
    outline = Color(0xFFB0B0B0)
)

// Generous line heights prevent Devanagari matra clipping across mobile and tablets.
private val ShriTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 32.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 18.sp
    )
)

@Composable
fun ShriradhakrishnaAnveshakaAgniTheme(
    themeMode: ThemeMode,
    grayscale: Boolean,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colors = when {
        grayscale && isDark -> GrayscaleDarkColors
        grayscale && !isDark -> GrayscaleLightColors
        isDark -> DarkColors
        else -> LightColors
    }
    MaterialTheme(
        colorScheme = colors,
        typography = ShriTypography,
        content = content
    )
}
