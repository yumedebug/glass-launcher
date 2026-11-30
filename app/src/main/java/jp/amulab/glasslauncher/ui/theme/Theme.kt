package jp.amulab.glasslauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Gold = Color(0xFFD6B45E)
val GoldSoft = Color(0xFFE8D49A)
val Ink = Color(0xFF050505)
val WarmWhite = Color(0xFFF3EDE1)
val Muted = Color(0xFF9C9588)

private val GlassColors = darkColorScheme(
    primary = Gold,
    onPrimary = Color(0xFF1A150B),
    primaryContainer = Color(0xFF3A2D14),
    onPrimaryContainer = GoldSoft,
    secondary = GoldSoft,
    onSecondary = Color(0xFF1A150B),
    tertiary = Color(0xFFC7B99A),
    background = Ink,
    onBackground = WarmWhite,
    surface = Color(0xFF12110E),
    onSurface = WarmWhite,
    surfaceVariant = Color(0xFF211F1A),
    onSurfaceVariant = Color(0xFFC9C2B4),
    outline = Color(0xFF5C5444),
    error = Color(0xFFE37A72),
    onError = Color(0xFF2A0806)
)

private val GlassTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Light,
        fontSize = 64.sp,
        letterSpacing = (-1).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Light,
        fontSize = 48.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 25.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        letterSpacing = 0.6.sp
    )
)

@Composable
fun GlassLauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GlassColors,
        typography = GlassTypography,
        content = content
    )
}
