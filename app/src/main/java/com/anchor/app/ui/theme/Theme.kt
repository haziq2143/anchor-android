package com.anchor.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AnchorColors {
    // Airy, luminous porcelain-mint surfaces (no muddy gray!)
    val Bg = Color(0xFFF6FAF9)
    val BgBottom = Color(0xFFECF4F2)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceElevated = Color(0xFFEDF4F2)
    val Border = Color(0xFFE6EFED)
    val ShadowTint = Color(0x160C3D34)

    // Fresh Emerald-Teal primary + luminous highlight
    val Primary = Color(0xFF14967F)
    val PrimaryLight = Color(0xFF34C6AA)
    val PrimaryDim = Color(0xFFE2F6F2)

    // Calm Coral-Rose SOS
    val Danger = Color(0xFFDC4C52)
    val DangerLight = Color(0xFFF17278)
    val DangerDim = Color(0xFFFFECEE)

    // Sunlit Amber-Honey (no muddy brown!)
    val Warm = Color(0xFFD4881C)
    val WarmLight = Color(0xFFF0AD43)
    val WarmDim = Color(0xFFFFF4E0)

    // Crisp Serene Sky
    val Sky = Color(0xFF2D83B8)
    val SkyDim = Color(0xFFE6F4FD)

    // Crisp ink hierarchy
    val TextPrimary = Color(0xFF101D22)
    val TextSecondary = Color(0xFF566972)
    val TextMuted = Color(0xFF8CA0A8)
}

private val AnchorLightColorScheme = lightColorScheme(
    primary = AnchorColors.Primary,
    onPrimary = Color.White,
    primaryContainer = AnchorColors.PrimaryDim,
    onPrimaryContainer = AnchorColors.TextPrimary,
    secondary = AnchorColors.Warm,
    onSecondary = Color.White,
    secondaryContainer = AnchorColors.WarmDim,
    onSecondaryContainer = AnchorColors.TextPrimary,
    error = AnchorColors.Danger,
    onError = Color.White,
    errorContainer = AnchorColors.DangerDim,
    onErrorContainer = AnchorColors.TextPrimary,
    background = AnchorColors.Bg,
    onBackground = AnchorColors.TextPrimary,
    surface = AnchorColors.Surface,
    onSurface = AnchorColors.TextPrimary,
    surfaceVariant = AnchorColors.SurfaceElevated,
    onSurfaceVariant = AnchorColors.TextSecondary,
    outline = AnchorColors.Border
)

private val AnchorTypography = Typography(
    displayLarge = TextStyle(fontSize = 48.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp, color = AnchorColors.TextPrimary),
    headlineLarge = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, color = AnchorColors.TextPrimary),
    headlineMedium = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.Bold, color = AnchorColors.TextPrimary),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = AnchorColors.TextPrimary),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AnchorColors.TextPrimary),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, color = AnchorColors.TextPrimary),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 19.sp, color = AnchorColors.TextSecondary),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AnchorColors.TextSecondary),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = AnchorColors.TextMuted)
)

@Composable
fun AnchorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AnchorLightColorScheme,
        typography = AnchorTypography,
        content = content
    )
}
