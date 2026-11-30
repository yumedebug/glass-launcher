package jp.amulab.glasslauncher.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import jp.amulab.glasslauncher.model.AppEntry
import jp.amulab.glasslauncher.model.LauncherSettings
import jp.amulab.glasslauncher.model.MediaData
import jp.amulab.glasslauncher.model.Placement
import jp.amulab.glasslauncher.model.PlacementType
import jp.amulab.glasslauncher.model.WeatherData
import jp.amulab.glasslauncher.ui.theme.GoldSoft
import jp.amulab.glasslauncher.ui.theme.Muted
import kotlin.math.min

@Composable
fun LauncherItemContent(
    placement: Placement,
    settings: LauncherSettings,
    apps: Map<String, AppEntry>,
    weather: WeatherData?,
    media: MediaData,
    onToggleMedia: () -> Unit,
    dock: Boolean = false,
    modifier: Modifier = Modifier
) {
    when (placement.type) {
        PlacementType.APP -> {
            val packageName = placement.packageName
            if (packageName != null) {
                val label = apps[packageName]?.label ?: packageName
                BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val side = min(maxWidth.value, maxHeight.value)
                    AppBubble(
                        packageName = packageName,
                        label = label,
                        size = (side * if (dock) 0.82f else 0.66f).dp,
                        settings = settings
                    )
                }
            }
        }

        PlacementType.FOLDER -> {
            BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val side = min(maxWidth.value, maxHeight.value)
                if (dock) {
                    FolderBubble(
                        packages = placement.folderApps,
                        label = placement.folderName.orEmpty(),
                        size = (side * 0.82f).dp,
                        settings = settings
                    )
                } else {
                    GlassSurface(
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = settings.cornerRadius * 0.85f,
                        opacity = settings.opacity
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            FolderBubble(
                                packages = placement.folderApps,
                                label = placement.folderName.orEmpty(),
                                size = (side * 0.56f).dp,
                                settings = settings
                            )
                            if (!placement.folderName.isNullOrBlank()) {
                                Text(
                                    text = placement.folderName,
                                    color = GoldSoft,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        PlacementType.CLOCK -> ClockWidget(placement, settings)
        PlacementType.DATE -> DateWidget(placement, settings)
        PlacementType.BATTERY -> BatteryWidget(placement, settings)
        PlacementType.WEATHER -> WeatherWidget(placement, settings, weather)
        PlacementType.MUSIC -> MusicWidget(placement, settings, media, onToggleMedia)
    }
}

@Composable
fun EmptyDockSlot(
    editMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (editMode) "＋" else "",
            color = Color.White.copy(alpha = 0.18f),
            style = MaterialTheme.typography.titleMedium
        )
    }
}
