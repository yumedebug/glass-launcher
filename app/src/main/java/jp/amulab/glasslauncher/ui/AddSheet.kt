package jp.amulab.glasslauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.amulab.glasslauncher.model.AppEntry
import jp.amulab.glasslauncher.model.LauncherSettings
import jp.amulab.glasslauncher.model.PlacementType
import jp.amulab.glasslauncher.ui.components.AppBubble
import jp.amulab.glasslauncher.ui.theme.Gold
import jp.amulab.glasslauncher.ui.theme.GoldSoft
import jp.amulab.glasslauncher.ui.theme.Muted
import jp.amulab.glasslauncher.ui.theme.WarmWhite

data class AddTarget(
    val page: Int,
    val dockSlot: Int? = null
)

private data class WidgetChoice(
    val type: PlacementType,
    val label: String,
    val size: String,
    val icon: ImageVector
)

private val widgetChoices = listOf(
    WidgetChoice(PlacementType.CLOCK, "特大時計", "4 × 4", Icons.Rounded.AccessTime),
    WidgetChoice(PlacementType.DATE, "日付ピル", "4 × 2", Icons.Rounded.CalendarMonth),
    WidgetChoice(PlacementType.BATTERY, "電池ピル", "4 × 2", Icons.Rounded.BatteryFull),
    WidgetChoice(PlacementType.WEATHER, "天気ピル", "4 × 2", Icons.Rounded.Cloud),
    WidgetChoice(PlacementType.MUSIC, "音楽", "4 × 4", Icons.Rounded.MusicNote)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSheet(
    target: AddTarget,
    apps: List<AppEntry>,
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onAddWidget: (PlacementType) -> Unit,
    onAddApp: (String) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF12100D),
        contentColor = WarmWhite,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 8.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
            )
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (target.dockSlot == null) "ホームに追加" else "ドックに追加",
                        color = WarmWhite,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "空いているセルに配置します",
                        color = Muted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "閉じる",
                        tint = Muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (target.dockSlot == null) {
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "内蔵ウィジェット",
                    color = Gold,
                    style = MaterialTheme.typography.labelLarge,
                    letterSpacing = 1.4.sp
                )
                Spacer(Modifier.height(8.dp))
                widgetChoices.forEach { choice ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onAddWidget(choice.type) }
                            .padding(vertical = 9.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Gold.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                choice.icon,
                                contentDescription = null,
                                tint = GoldSoft,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = choice.label,
                            color = WarmWhite,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = choice.size,
                            color = Muted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "アプリ",
                color = Gold,
                style = MaterialTheme.typography.labelLarge,
                letterSpacing = 1.4.sp
            )
            Spacer(Modifier.height(8.dp))
            if (apps.isEmpty()) {
                Text(
                    text = "インストール済みアプリを取得しています…",
                    color = Muted,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 330.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        AppGridEntry(app, settings, onAddApp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppGridEntry(
    app: AppEntry,
    settings: LauncherSettings,
    onAddApp: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onAddApp(app.packageName) }
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppBubble(
            packageName = app.packageName,
            label = app.label,
            size = 46.dp,
            settings = settings
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = app.label,
            color = Color.White.copy(alpha = 0.76f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
