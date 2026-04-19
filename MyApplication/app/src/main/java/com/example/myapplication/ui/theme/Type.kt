package com.example.myapplication.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

private fun scaled(size: Int, largeFontEnabled: Boolean): TextUnit {
    val scale = if (largeFontEnabled) 1.15f else 1f
    return (size * scale).sp
}

fun elderCareTypography(largeFontEnabled: Boolean): Typography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = scaled(30, largeFontEnabled),
        lineHeight = scaled(38, largeFontEnabled)
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = scaled(26, largeFontEnabled),
        lineHeight = scaled(34, largeFontEnabled)
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = scaled(22, largeFontEnabled),
        lineHeight = scaled(30, largeFontEnabled)
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = scaled(18, largeFontEnabled),
        lineHeight = scaled(26, largeFontEnabled)
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = scaled(16, largeFontEnabled),
        lineHeight = scaled(24, largeFontEnabled)
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = scaled(18, largeFontEnabled),
        lineHeight = scaled(28, largeFontEnabled),
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = scaled(16, largeFontEnabled),
        lineHeight = scaled(24, largeFontEnabled),
        letterSpacing = 0.2.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = scaled(15, largeFontEnabled),
        lineHeight = scaled(20, largeFontEnabled),
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = scaled(13, largeFontEnabled),
        lineHeight = scaled(18, largeFontEnabled),
        letterSpacing = 0.1.sp
    )
)
