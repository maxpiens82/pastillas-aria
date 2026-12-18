package com.pastillasaria.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AriaColors {
    val Coral = Color(0xFFE8735A)
    val CoralSoft = Color(0xFFFFE3DA)
    val Cream = Color(0xFFFFF7EF)
    val Sand = Color(0xFFF5E6D8)
    val Ink = Color(0xFF3B2A26)
    val InkSoft = Color(0xFF7A625A)
    val Teal = Color(0xFF2F8F83)
    val TealSoft = Color(0xFFD7F0EB)
    val Amber = Color(0xFFF4B04A)
    val AmberSoft = Color(0xFFFFEDCF)
    val Green = Color(0xFF3FA36C)
    val GreenSoft = Color(0xFFDDF3E5)
    val Line = Color(0xFFEBD8C8)
}

private val scheme = lightColorScheme(
    primary = AriaColors.Coral,
    onPrimary = Color.White,
    primaryContainer = AriaColors.CoralSoft,
    onPrimaryContainer = AriaColors.Ink,
    secondary = AriaColors.Teal,
    onSecondary = Color.White,
    secondaryContainer = AriaColors.TealSoft,
    onSecondaryContainer = AriaColors.Ink,
    background = AriaColors.Cream,
    onBackground = AriaColors.Ink,
    surface = Color.White,
    onSurface = AriaColors.Ink,
    surfaceVariant = AriaColors.Sand,
    onSurfaceVariant = AriaColors.InkSoft,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = AriaColors.Sand,
    outline = AriaColors.Line,
    outlineVariant = AriaColors.Line,
)

@Composable
fun AriaTheme(content: @Composable () -> Unit) {
    val b = Typography()
    val typo = b.copy(
        headlineLarge = b.headlineLarge.copy(fontWeight = FontWeight.Bold),
        headlineMedium = b.headlineMedium.copy(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
        headlineSmall = b.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = b.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = b.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
        bodyLarge = b.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp),
        bodyMedium = b.bodyMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
        labelLarge = b.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    )
    MaterialTheme(colorScheme = scheme, typography = typo, content = content)
}
