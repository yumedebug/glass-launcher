package jp.amulab.glasslauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.amulab.glasslauncher.data.LauncherItem
import jp.amulab.glasslauncher.data.MediaRepository
import jp.amulab.glasslauncher.data.MediaState
import jp.amulab.glasslauncher.data.WeatherRepository
import jp.amulab.glasslauncher.data.WeatherState
import jp.amulab.glasslauncher.data.rememberBatteryLevel
import jp.amulab.glasslauncher.data.rememberNowMinute
import jp.amulab.glasslauncher.model.ItemType
import jp.amulab.glasslauncher.model.LauncherSettings
import jp.amulab.glasslauncher.util.LauncherActions
import kotlinx.coroutines.delay
import java.util.Calendar

/** 内蔵ウィジェットの描画。サイズ (span) に応じてレイアウトが変わる。 */
@Composable
fun BuiltInWidget(
    item: LauncherItem,
    settings: LauncherSettings,
    modifier: Modifier = Modifier,
) {
    GlassPanel(settings = settings, modifier = modifier.padding(4.dp)) {
        when (item.type) {
            ItemType.CLOCK -> ClockWidget(item)
            ItemType.DATE -> DateWidget()
            ItemType.BATTERY -> BatteryWidget(settings)
            ItemType.WEATHER -> WeatherWidget()
            ItemType.MUSIC -> MusicWidget(settings)
            else -> Unit
        }
    }
}

@Composable
private fun ClockWidget(item: LauncherItem) {
    val now = rememberNowMinute()
    val hour = now.get(Calendar.HOUR_OF_DAY)
    val minute = now.get(Calendar.MINUTE)
    Box(modifier = Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
        if (item.spanY >= 4) {
            // 参考画像の2段表示: 時が薄く、分が白く大きい
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "%02d".format(hour),
                    color = Color(0xFFD8C7B4),
                    fontSize = 64.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 64.sp,
                )
                Text(
                    text = "%02d".format(minute),
                    color = Color.White,
                    fontSize = 64.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 64.sp,
                )
            }
        } else {
            Text(
                text = "%02d:%02d".format(hour, minute),
                color = Color.White,
                fontSize = 40.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
private fun DateWidget() {
    val now = rememberNowMinute()
    val day = now.get(Calendar.DAY_OF_MONTH)
    val month = now.get(Calendar.MONTH) + 1
    val weekday = when (now.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SUNDAY -> "日曜日"
        Calendar.MONDAY -> "月曜日"
        Calendar.TUESDAY -> "火曜日"
        Calendar.WEDNESDAY -> "水曜日"
        Calendar.THURSDAY -> "木曜日"
        Calendar.FRIDAY -> "金曜日"
        else -> "土曜日"
    }
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = day.toString(),
            color = Color(0xFFD8C7B4),
            fontSize = 44.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(text = weekday, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(text = "${month}月", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
        }
    }
}

@Composable
private fun BatteryWidget(settings: LauncherSettings) {
    val level = rememberBatteryLevel()
    Box(modifier = Modifier.fillMaxSize()) {
        // 残量ぶんだけ左から明るく塗る (参考画像の電池ピル)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(level / 100f)
                .background(Color(0xFFF2DDD5).copy(alpha = 0.85f))
        )
        Text(
            text = "$level%",
            color = Color.White,
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

@Composable
private fun WeatherWidget() {
    val context = LocalContext.current
    var weather by remember { mutableStateOf<WeatherState?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            val result = WeatherRepository.fetch(context)
            if (result != null) {
                weather = result
                failed = false
            } else if (weather == null) {
                failed = true
            }
            delay(30 * 60 * 1000L)
        }
    }
    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        val w = weather
        when {
            w != null -> {
                Column(modifier = Modifier.align(Alignment.CenterStart)) {
                    Text(
                        text = "${w.temp}°",
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${w.placeLabel}・${w.conditionLabel}",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                    )
                }
                Column(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(text = "${w.maxTemp}°", color = Color.White, fontSize = 14.sp)
                    Text(
                        text = "${w.minTemp}°",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 14.sp,
                    )
                    Text(
                        text = "Open-Meteo",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 9.sp,
                    )
                }
            }
            failed -> Text(
                text = "天気を取得できません",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.Center),
            )
            else -> Text(
                text = "天気を取得中…",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
private fun MusicWidget(settings: LauncherSettings) {
    val context = LocalContext.current
    var media by remember { mutableStateOf(MediaState()) }
    LaunchedEffect(Unit) {
        while (true) {
            media = MediaRepository.current(context)
            delay(1500L)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val art = media.art
        if (art != null) {
            Image(
                bitmap = art.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
            )
        }

        when {
            media.permissionDenied -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { LauncherActions.openNotificationAccess(context) }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "音楽",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "タップして通知アクセスを許可すると、再生中の曲を表示できます",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                    )
                }
            }
            !media.hasSession -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "音楽",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "再生中の曲はありません",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                    )
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 76.dp, bottom = 12.dp),
                ) {
                    Text(
                        text = media.title.ifBlank { "不明な曲" },
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = media.artist,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MusicButton(label = "⏮") { MediaRepository.previous(context) }
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable {
                                MediaRepository.playPause(context)
                                media = MediaRepository.current(context)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (media.isPlaying) "❚❚" else "▶",
                            color = Color.Black,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    MusicButton(label = "⏭") { MediaRepository.next(context) }
                }
            }
        }
    }
}

@Composable
private fun MusicButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = Color.White, fontSize = 13.sp)
    }
}
