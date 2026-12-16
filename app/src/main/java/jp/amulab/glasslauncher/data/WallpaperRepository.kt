package jp.amulab.glasslauncher.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * システム状態 (電池・時刻) を Compose から読むためのヘルパー。
 * 壁紙自体は windowShowWallpaper でシステム壁紙をそのまま透かすので、
 * ここでは壁紙画像の加工はしない。
 */

/** 電池残量 % (0-100)。変化のたびに再コンポーズされる。 */
@Composable
fun rememberBatteryLevel(): Int {
    val context = LocalContext.current
    var level by remember { mutableIntStateOf(readBatteryLevel(context)) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                level = levelFromIntent(intent)
            }
        }
        val sticky = context.registerReceiver(
            receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED),
        )
        if (sticky != null) level = levelFromIntent(sticky)
        onDispose { context.unregisterReceiver(receiver) }
    }
    return level
}

private fun readBatteryLevel(context: Context): Int {
    val intent = context.registerReceiver(
        null, IntentFilter(Intent.ACTION_BATTERY_CHANGED),
    ) ?: return 0
    return levelFromIntent(intent)
}

private fun levelFromIntent(intent: Intent): Int {
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    if (level < 0 || scale <= 0) return 0
    return (level * 100 / scale).coerceIn(0, 100)
}

/** 分が変わるたびに更新される現在時刻。 */
@Composable
fun rememberNowMinute(): Calendar {
    var now by remember { mutableStateOf(Calendar.getInstance()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Calendar.getInstance()
            // 次の分の頭まで待つ (最低1秒)
            val waitMs = 60_000L - (System.currentTimeMillis() % 60_000L)
            delay(waitMs.coerceAtLeast(1000L))
        }
    }
    return now
}
