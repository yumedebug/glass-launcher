package jp.amulab.glasslauncher.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.amulab.glasslauncher.model.LauncherSettings
import jp.amulab.glasslauncher.ui.theme.Gold
import jp.amulab.glasslauncher.ui.theme.Muted
import jp.amulab.glasslauncher.util.IconCache
import kotlin.math.roundToInt

val LocalGlassAccent = compositionLocalOf { Gold }

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Float = 24f,
    opacity: Float = 0.58f,
    accent: Color = Color.Unspecified,
    content: @Composable BoxScope.() -> Unit
) {
    val resolvedAccent = if (accent == Color.Unspecified) LocalGlassAccent.current else accent
    val shape = RoundedCornerShape(cornerRadius.dp)
    val top = Color(0xFF2D2922).copy(alpha = (opacity + 0.08f).coerceAtMost(0.92f))
    val bottom = Color(0xFF0D0C0A).copy(alpha = opacity)
    Box(
        modifier = modifier
            .shadow(16.dp, shape, clip = false)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.07f),
                        resolvedAccent.copy(alpha = 0.20f)
                    )
                ),
                shape = shape
            ),
        content = content
    )
}

@Composable
fun WallpaperBackdrop(bitmap: ImageBitmap?, editMode: Boolean) {
    Box(Modifier.fillMaxSize()) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF3A2D18),
                                Color(0xFF14110C),
                                Color(0xFF030303)
                            ),
                            radius = 1400f
                        )
                    )
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.18f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.48f)
                        )
                    )
                )
        )
        if (editMode) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.30f)))
        }
    }
}

@Composable
fun AppBubble(
    packageName: String,
    label: String,
    size: Dp,
    settings: LauncherSettings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val sizePx = with(density) { size.toPx().roundToInt() }
    var icon by remember(packageName) { mutableStateOf(IconCache.peek(packageName)) }

    LaunchedEffect(packageName) {
        if (icon == null) {
            icon = IconCache.load(context, packageName, sizePx.coerceAtLeast(96))
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        Color(0xFF34302A).copy(alpha = 0.90f),
                        Color(0xFF100F0D).copy(alpha = 0.94f)
                    )
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.36f),
                        Gold.copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0.06f)
                    )
                ),
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        val image = icon
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = label,
                modifier = Modifier.fillMaxSize(0.60f),
                contentScale = ContentScale.Fit,
                colorFilter = if (settings.monochromeIcons) {
                    ColorFilter.tint(Color(0xFFF6F2E8))
                } else {
                    null
                }
            )
        } else {
            Text(
                text = label.take(1).uppercase(),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = (size.value * 0.32f).sp
            )
        }
    }
}

@Composable
fun FolderBubble(
    packages: List<String>,
    label: String,
    size: Dp,
    settings: LauncherSettings,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF2B2721).copy(alpha = 0.92f),
                        Color(0xFF12100D).copy(alpha = 0.96f)
                    )
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.30f), Gold.copy(alpha = 0.22f))
                ),
                RoundedCornerShape(size * 0.28f)
            ),
        contentAlignment = Alignment.Center
    ) {
        val shown = packages.take(4)
        if (shown.isEmpty()) {
            Text("◇", color = Gold, fontSize = (size.value * 0.38f).sp)
        } else {
            Column(
                modifier = Modifier.fillMaxSize(0.72f),
                verticalArrangement = Arrangement.spacedBy(size * 0.025f)
            ) {
                val rows = shown.chunked(2)
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(size * 0.025f)
                    ) {
                        row.forEach { packageName ->
                            AppBubble(
                                packageName = packageName,
                                label = label,
                                size = size * 0.31f,
                                settings = settings,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (row.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                if (rows.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun PageDots(count: Int, current: Int, accent: Color) {
    Row(
        modifier = Modifier.height(18.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { index ->
            val width by animateDpAsState(
                targetValue = if (index == current) 18.dp else 5.dp,
                label = "pageDot"
            )
            Box(
                Modifier
                    .width(width)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(
                        if (index == current) accent else Color.White.copy(alpha = 0.26f)
                    )
            )
        }
    }
}

@Composable
fun TinyLabel(text: String, color: Color = Muted, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1
    )
}
