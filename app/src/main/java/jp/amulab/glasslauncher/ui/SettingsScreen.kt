package jp.amulab.glasslauncher.ui

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.amulab.glasslauncher.BuildConfig
import jp.amulab.glasslauncher.ui.components.GlassPanel
import jp.amulab.glasslauncher.util.LauncherActions

private val ACCENT_CHOICES = listOf(
    0xFFE8C39EL, // ベージュ (参考画像)
    0xFFD6B45EL, // ゴールド
    0xFFFFFFFFL, // 白
    0xFF9AD1FFL, // 水色
    0xFFB7F0ADL, // 緑
    0xFFFFB3C7L, // ピンク
)

/** 設定画面。見た目の調整と、必要な許可への導線。 */
@Composable
fun SettingsScreen(viewModel: LauncherViewModel) {
    val context = LocalContext.current
    val settings = viewModel.settings
    var showResetConfirm by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* 結果は天気ウィジェット側が次回取得時に反映する */ }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable { viewModel.settingsOpen = false }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp)
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "設定",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "閉じる",
                    color = Color.White,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { viewModel.settingsOpen = false }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }

            Spacer(Modifier.height(12.dp))

            GlassPanel(settings = settings, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    SettingSlider(
                        label = "ガラスの濃さ",
                        value = settings.glassOpacity,
                        valueRange = 0.15f..0.9f,
                        onChange = { v ->
                            viewModel.updateSettings { it.copy(glassOpacity = v) }
                        },
                    )
                    SettingSlider(
                        label = "角丸",
                        value = settings.cornerRadius.toFloat(),
                        valueRange = 8f..44f,
                        onChange = { v ->
                            viewModel.updateSettings { it.copy(cornerRadius = v.toInt()) }
                        },
                    )

                    Text(
                        text = "アクセント色 (通知ドット・編集枠)",
                        color = Color.White,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(top = 10.dp, bottom = 8.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (accent in ACCENT_CHOICES) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(accent))
                                    .then(
                                        if (settings.accent == accent) {
                                            Modifier.border(2.dp, Color.White, CircleShape)
                                        } else Modifier
                                    )
                                    .clickable {
                                        viewModel.updateSettings { it.copy(accent = accent) }
                                    }
                            )
                        }
                    }

                    SettingSwitch(
                        label = "アイコンを白一色にする",
                        checked = settings.monochromeIcons,
                        onChange = { v ->
                            viewModel.updateSettings { it.copy(monochromeIcons = v) }
                        },
                    )
                    SettingSwitch(
                        label = "アイコンのラベルを表示",
                        checked = settings.showLabels,
                        onChange = { v ->
                            viewModel.updateSettings { it.copy(showLabels = v) }
                        },
                    )
                    SettingSwitch(
                        label = "編集モードでグリッド線を表示",
                        checked = settings.showGrid,
                        onChange = { v ->
                            viewModel.updateSettings { it.copy(showGrid = v) }
                        },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            GlassPanel(settings = settings, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "システム連携",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(10.dp))
                    SettingButton(
                        label = if (LauncherActions.isDefaultHome(context)) {
                            "デフォルトのホームに設定済み"
                        } else {
                            "デフォルトのホームに設定"
                        },
                    ) {
                        (context as? Activity)?.let { LauncherActions.requestHomeRole(it) }
                    }
                    SettingButton(label = "通知アクセスを許可 (音楽・通知ドット)") {
                        LauncherActions.openNotificationAccess(context)
                    }
                    SettingButton(label = "位置情報を許可 (天気を現在地に)") {
                        locationPermissionLauncher.launch(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            GlassPanel(settings = settings, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "レイアウト",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(10.dp))
                    SettingButton(label = "レイアウトを初期化") {
                        showResetConfirm = true
                    }
                    Text(
                        text = "Glass Launcher v${BuildConfig.VERSION_NAME}",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("レイアウトを初期化しますか？") },
            text = { Text("配置・フォルダ・ページがすべて初期状態に戻ります。") },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    viewModel.resetLayout()
                    viewModel.settingsOpen = false
                }) { Text("初期化") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("キャンセル") }
            },
        )
    }
}

@Composable
private fun SettingSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(text = label, color = Color.White, fontSize = 14.sp)
        Slider(value = value, onValueChange = onChange, valueRange = valueRange)
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SettingButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(text = label)
    }
}
