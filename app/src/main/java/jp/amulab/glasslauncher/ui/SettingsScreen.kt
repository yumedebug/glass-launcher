package jp.amulab.glasslauncher.ui

import android.app.role.RoleManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.amulab.glasslauncher.BuildConfig
import jp.amulab.glasslauncher.model.LauncherSettings
import jp.amulab.glasslauncher.ui.components.GlassSurface
import jp.amulab.glasslauncher.ui.theme.Gold
import jp.amulab.glasslauncher.ui.theme.GoldSoft
import jp.amulab.glasslauncher.ui.theme.Ink
import jp.amulab.glasslauncher.ui.theme.Muted
import jp.amulab.glasslauncher.ui.theme.WarmWhite
import java.util.Locale
import kotlin.math.roundToInt

private val accentChoices = listOf(
    "シャンパン" to 0xFFD6B45E.toInt(),
    "シルバー" to 0xFFBFC4C9.toInt(),
    "ローズ" to 0xFFD79A91.toInt(),
    "アイス" to 0xFF9DBDCF.toInt(),
    "セージ" to 0xFFA9B89A.toInt()
)

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val roleManager = remember {
        runCatching { context.getSystemService(RoleManager::class.java) }.getOrNull()
    }
    var isDefaultHome by remember {
        mutableStateOf(
            runCatching {
                roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
            }.getOrDefault(false)
        )
    }
    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultHome = runCatching {
            roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
        }.getOrDefault(false)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1A150D), Color(0xFF090806), Color(0xFF020202))
                )
            )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Gold.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        radius = 900f
                    )
                )
        )

        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().height(64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.05f))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.ArrowBack,
                        contentDescription = "戻る",
                        tint = WarmWhite.copy(alpha = 0.82f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = "設定",
                        color = WarmWhite,
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = "GLASS LAUNCHER",
                        color = Gold,
                        fontSize = 9.sp,
                        letterSpacing = 3.sp
                    )
                }
            }

            Text(
                text = "見た目",
                color = Gold,
                style = MaterialTheme.typography.labelLarge,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 8.dp)
            )
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26f,
                opacity = 0.58f
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
                    SettingSlider(
                        label = "角丸",
                        description = "カードとアイコンの丸み",
                        valueText = settings.cornerRadius.roundToInt().toString() + " dp",
                        value = settings.cornerRadius,
                        range = 8f..42f,
                        onChange = { value ->
                            onUpdate { it.copy(cornerRadius = value) }
                        }
                    )
                    SettingSlider(
                        label = "すりガラス",
                        description = "壁紙のぼかし半径",
                        valueText = settings.blurRadius.toString() + " px",
                        value = settings.blurRadius.toFloat(),
                        range = 0f..40f,
                        onChange = { value ->
                            onUpdate { it.copy(blurRadius = value.roundToInt()) }
                        }
                    )
                    SettingSlider(
                        label = "透過",
                        description = "パネルの不透明度",
                        valueText = (settings.opacity * 100f).roundToInt().toString() + "%",
                        value = settings.opacity,
                        range = 0.30f..0.88f,
                        onChange = { value ->
                            onUpdate { it.copy(opacity = value) }
                        }
                    )

                    Text(
                        text = "アクセント",
                        color = WarmWhite,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)
                    )
                    Text(
                        text = "枠線と選択状態の色",
                        color = Muted,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        accentChoices.forEach { (name, value) ->
                            val selected = settings.accentColor == value
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(value))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) WarmWhite else Color.White.copy(alpha = 0.18f),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        onUpdate { it.copy(accentColor = value) }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Box(
                                        Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Ink)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "編集",
                color = Gold,
                style = MaterialTheme.typography.labelLarge,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(top = 22.dp, bottom = 8.dp)
            )
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26f,
                opacity = 0.58f
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp)) {
                    SettingSwitch(
                        label = "グリッドを表示",
                        description = "編集時に8 × 14のセル線を表示",
                        checked = settings.showGridInEdit,
                        onCheckedChange = { checked ->
                            onUpdate { it.copy(showGridInEdit = checked) }
                        }
                    )
                    SettingSwitch(
                        label = "モノクロアイコン",
                        description = "アプリのアイコンを単色で表示",
                        checked = settings.monochromeIcons,
                        onCheckedChange = { checked ->
                            onUpdate { it.copy(monochromeIcons = checked) }
                        }
                    )
                }
            }

            Text(
                text = "システム",
                color = Gold,
                style = MaterialTheme.typography.labelLarge,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(top = 22.dp, bottom = 8.dp)
            )
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26f,
                opacity = 0.58f
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text(
                        text = if (isDefaultHome) "既定のホームに設定済み" else "既定のホーム",
                        color = WarmWhite,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "ホームボタンからGlass Launcherを開きます",
                        color = Muted,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                if (isDefaultHome) Color.White.copy(alpha = 0.06f)
                                else Gold
                            )
                            .clickable(enabled = !isDefaultHome) {
                                val available = runCatching {
                                    roleManager?.isRoleAvailable(RoleManager.ROLE_HOME) == true
                                }.getOrDefault(false)
                                if (available && roleManager != null) {
                                    runCatching {
                                        roleLauncher.launch(
                                            roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                                        )
                                    }.onFailure {
                                        Toast.makeText(
                                            context,
                                            "ホーム設定を開けません",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                } else {
                                    Toast.makeText(
                                        context,
                                        "この端末ではホーム設定を利用できません",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isDefaultHome) "設定済み" else "既定のホームに設定",
                            color = if (isDefaultHome) Muted else Ink,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
            Text(
                text = "Glass Launcher ${BuildConfig.VERSION_NAME}",
                color = Color.White.copy(alpha = 0.26f),
                fontSize = 10.sp,
                letterSpacing = 1.5.sp,
                modifier = Modifier.padding(bottom = 26.dp)
            )
        }
    }
}

@Composable
private fun SettingSlider(
    label: String,
    description: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    color = WarmWhite,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = description,
                    color = Muted,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Text(
                text = valueText,
                color = GoldSoft,
                style = MaterialTheme.typography.labelLarge
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun SettingSwitch(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                color = WarmWhite,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = description,
                color = Muted,
                style = MaterialTheme.typography.labelSmall
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
