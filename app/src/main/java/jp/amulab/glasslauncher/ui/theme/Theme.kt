package jp.amulab.glasslauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val GlassColorScheme = darkColorScheme(
    primary = Color(0xFFE8C39E),
    onPrimary = Color(0xFF1A140D),
    background = Color.Transparent,
    onBackground = Color.White,
    surface = Color(0xFF171512),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF242019),
    onSurfaceVariant = Color(0xFFD8CFC2),
)

@Composable
fun GlassLauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = GlassColorScheme, content = content)
}
