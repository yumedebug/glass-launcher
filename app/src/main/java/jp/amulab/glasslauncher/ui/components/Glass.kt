package jp.amulab.glasslauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import jp.amulab.glasslauncher.model.LauncherSettings

/**
 * ガラス質感: 上が少し明るい縦グラデーション + 1dpのハイライト境界。
 * 背後の壁紙はシステム壁紙が透けて見えるので、ここでは半透明の膜だけ描く。
 */
fun Modifier.glass(settings: LauncherSettings, shape: Shape): Modifier {
    val opacity = settings.glassOpacity
    return this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.16f + opacity * 0.10f),
                    Color.Black.copy(alpha = opacity),
                    Color.Black.copy(alpha = (opacity + 0.18f).coerceAtMost(0.95f)),
                )
            )
        )
        .border(1.dp, Color.White.copy(alpha = 0.35f), shape)
}

@Composable
fun GlassPanel(
    settings: LauncherSettings,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(settings.cornerRadius.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.glass(settings, shape)) {
        content()
    }
}

@Composable
fun GlassCircle(
    settings: LauncherSettings,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.glass(settings, CircleShape)) {
        content()
    }
}
