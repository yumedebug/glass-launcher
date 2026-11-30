package jp.amulab.glasslauncher.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import jp.amulab.glasslauncher.model.LauncherSettings
import jp.amulab.glasslauncher.model.MediaData
import jp.amulab.glasslauncher.model.Placement
import jp.amulab.glasslauncher.model.WeatherData
import jp.amulab.glasslauncher.ui.theme.Gold
import jp.amulab.glasslauncher.ui.theme.GoldSoft
import jp.amulab.glasslauncher.ui.theme.Muted
import jp.amulab.glasslauncher.ui.theme.WarmWhite
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ClockWidget(placement: Placement, settings: LauncherSettings) {
    val now = rememberNow()
    GlassSurface(
        modifier = Modifier.fillMaxSize(),
        cornerRadius = settings.cornerRadius,
        opacity = settings.opacity
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            val twoLine = placement.columnSpan >= 4 && placement.rowSpan >= 4
            if (twoLine) {
                val numberSize = (maxHeight.value * 0.34f).coerceIn(38f, 104f).sp
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "%02d".format(Locale.US, now.hour),
                        color = WarmWhite,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Light,
                        fontSize = numberSize,
                        lineHeight = (numberSize.value * 0.86f).sp,
                        letterSpacing = (-2).sp
                    )
                    Text(
                        text = "%02d".format(Locale.US, now.minute),
                        color = GoldSoft,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Light,
                        fontSize = numberSize,
                        lineHeight = (numberSize.value * 0.86f).sp,
                        letterSpacing = (-2).sp
                    )
                }
            } else {
                Text(
                    text = "%02d:%02d".format(Locale.US, now.hour, now.minute),
                    color = GoldSoft,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Light,
                    fontSize = (maxWidth.value * 0.32f).coerceIn(22f, 56f).sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun DateWidget(placement: Placement, settings: LauncherSettings) {
    val now = rememberNow()
    val weekday = now.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.JAPAN)
    GlassSurface(
        modifier = Modifier.fillMaxSize(),
        cornerRadius = settings.cornerRadius,
        opacity = settings.opacity
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            val compact = maxWidth < 130.dp
            if (compact) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "%02d".format(Locale.US, now.dayOfMonth),
                        color = WarmWhite,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Light,
                        fontSize = 30.sp,
                        lineHeight = 30.sp
                    )
                    Text(
                        text = "$weekday ${now.monthValue}月",
                        color = GoldSoft,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "%02d".format(Locale.US, now.dayOfMonth),
                        color = WarmWhite,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Light,
                        fontSize = 42.sp,
                        lineHeight = 42.sp
                    )
                    Spacer(Modifier.width(14.dp))
                    Box(Modifier.width(1.dp).fillMaxHeight(0.58f).background(Color.White.copy(alpha = 0.16f)))
                    Spacer(Modifier.width(14.dp))
                    Column(verticalArrangement = Arrangement.Center) {
                        Text(
                            text = weekday,
                            color = GoldSoft,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                        Text(
                            text = "${now.monthValue}月",
                            color = Muted,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BatteryWidget(placement: Placement, settings: LauncherSettings) {
    val battery = rememberBatteryState()
    GlassSurface(
        modifier = Modifier.fillMaxSize(),
        cornerRadius = settings.cornerRadius,
        opacity = settings.opacity
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            val compact = maxWidth < 130.dp
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = if (battery.percent >= 0) battery.percent.toString() else "--",
                        color = WarmWhite,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Light,
                        fontSize = if (compact) 26.sp else 38.sp,
                        lineHeight = if (compact) 28.sp else 40.sp
                    )
                    Text(
                        text = "%",
                        color = GoldSoft,
                        fontFamily = FontFamily.Serif,
                        fontSize = if (compact) 14.sp else 18.sp,
                        modifier = Modifier.padding(bottom = 4.dp, start = 2.dp)
                    )
                    if (!compact) {
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = if (battery.charging) "充電中" else "BATTERY",
                            color = if (battery.charging) GoldSoft else Muted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                Spacer(Modifier.height(if (compact) 5.dp else 8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth((battery.percent.coerceIn(0, 100) / 100f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Gold.copy(alpha = 0.55f), GoldSoft)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun WeatherWidget(placement: Placement, settings: LauncherSettings, weather: WeatherData?) {
    GlassSurface(
        modifier = Modifier.fillMaxSize(),
        cornerRadius = settings.cornerRadius,
        opacity = settings.opacity
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            val compact = maxWidth < 130.dp
            if (compact) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = weather?.let { "${it.currentC.roundToInt()}" } ?: "--",
                            color = WarmWhite,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Light,
                            fontSize = 30.sp,
                            lineHeight = 32.sp
                        )
                        Text(
                            text = "°",
                            color = GoldSoft,
                            fontFamily = FontFamily.Serif,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Text(
                        text = weather?.let {
                            "H ${it.maxC.roundToInt()}°  L ${it.minC.roundToInt()}°"
                        } ?: "H --°  L --°",
                        color = Muted,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = weather?.let { "${it.currentC.roundToInt()}" } ?: "--",
                                color = WarmWhite,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Light,
                                fontSize = 40.sp,
                                lineHeight = 42.sp
                            )
                            Text(
                                text = "°",
                                color = GoldSoft,
                                fontFamily = FontFamily.Serif,
                                fontSize = 24.sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        Text(
                            text = if (weather == null) "OPEN-METEO" else "TOKYO",
                            color = Muted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Center) {
                        Text(
                            text = weather?.let { "H ${it.maxC.roundToInt()}°" } ?: "H --°",
                            color = GoldSoft,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = weather?.let { "L ${it.minC.roundToInt()}°" } ?: "L --°",
                            color = Muted,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MusicWidget(
    placement: Placement,
    settings: LauncherSettings,
    media: MediaData,
    onToggle: () -> Unit
) {
    GlassSurface(
        modifier = Modifier.fillMaxSize(),
        cornerRadius = settings.cornerRadius,
        opacity = settings.opacity
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            val wide = placement.columnSpan >= 4 && placement.rowSpan >= 3
            val compact = maxWidth < 130.dp
            val compactButton = maxWidth < 190.dp
            if (compact) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                        Text(
                            text = media.title.ifBlank { "再生中のメディア" },
                            color = WarmWhite,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                media.artist.isNotBlank() -> media.artist
                                !media.hasAccess -> "NO SESSION"
                                else -> "MEDIA"
                            },
                            color = Muted,
                            fontSize = 8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    PlayPauseButton(media.isPlaying, settings.accentColor, onToggle, compact = true)
                }
            } else if (wide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MusicArtwork(media, if (placement.rowSpan >= 4) 58.dp else 46.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                        Text(
                            text = media.title.ifBlank { "再生中のメディア" },
                            color = WarmWhite,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = when {
                                media.artist.isNotBlank() -> media.artist
                                !media.hasAccess -> "セッション情報は利用できません"
                                else -> "MEDIA SESSION"
                            },
                            color = Muted,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    PlayPauseButton(
                        media.isPlaying,
                        settings.accentColor,
                        onToggle,
                        compact = compactButton
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MusicArtwork(media, 38.dp)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                        Text(
                            text = media.title.ifBlank { "再生中のメディア" },
                            color = WarmWhite,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                media.artist.isNotBlank() -> media.artist
                                !media.hasAccess -> "NO SESSION"
                                else -> "MEDIA"
                            },
                            color = Muted,
                            fontSize = 8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    PlayPauseButton(media.isPlaying, settings.accentColor, onToggle, compact = true)
                }
            }
        }
    }
}

@Composable
private fun MusicArtwork(media: MediaData, size: androidx.compose.ui.unit.Dp) {
    val bitmap = remember(media.artwork) { media.artwork?.asImageBitmap() }
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF3B3428), Color(0xFF0E0D0B))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text("♪", color = GoldSoft, fontSize = (size.value * 0.42f).sp)
        }
    }
}

@Composable
private fun PlayPauseButton(
    isPlaying: Boolean,
    accent: Int,
    onToggle: () -> Unit,
    compact: Boolean = false
) {
    val accentColor = Color(accent)
    Box(
        modifier = Modifier
            .size(if (compact) 30.dp else 44.dp)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.17f))
            .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape)
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "一時停止" else "再生",
            tint = GoldSoft,
            modifier = Modifier.size(if (compact) 18.dp else 25.dp)
        )
    }
}

@Composable
private fun rememberNow(): LocalDateTime {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            val current = LocalDateTime.now()
            now = current
            val untilNextMinute = (60 - current.second) * 1000L - current.nano / 1_000_000L
            delay(untilNextMinute.coerceAtLeast(1_000L))
        }
    }
    return now
}

private data class BatteryState(val percent: Int, val charging: Boolean)

@Composable
private fun rememberBatteryState(): BatteryState {
    val context = LocalContext.current
    var percent by remember { mutableIntStateOf(readBattery(context).percent) }
    var charging by remember { mutableStateOf(readBattery(context).charging) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val parsed = parseBattery(intent)
                percent = parsed.percent
                charging = parsed.charging
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val sticky = runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }.getOrNull()
        sticky?.let {
            val parsed = parseBattery(it)
            percent = parsed.percent
            charging = parsed.charging
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }
    return BatteryState(percent, charging)
}

private fun readBattery(context: Context): BatteryState {
    val intent = runCatching {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }.getOrNull()
    return parseBattery(intent)
}

private fun parseBattery(intent: Intent?): BatteryState {
    if (intent == null) return BatteryState(-1, false)
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val percent = if (level >= 0 && scale > 0) (level * 100f / scale).roundToInt() else -1
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    return BatteryState(percent, charging)
}
