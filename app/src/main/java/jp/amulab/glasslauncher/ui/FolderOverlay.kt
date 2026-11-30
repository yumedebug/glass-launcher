package jp.amulab.glasslauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import jp.amulab.glasslauncher.model.AppEntry
import jp.amulab.glasslauncher.model.LauncherSettings
import jp.amulab.glasslauncher.model.Placement
import jp.amulab.glasslauncher.ui.components.AppBubble
import jp.amulab.glasslauncher.ui.components.GlassSurface
import jp.amulab.glasslauncher.ui.theme.Gold
import jp.amulab.glasslauncher.ui.theme.GoldSoft
import jp.amulab.glasslauncher.ui.theme.Muted
import jp.amulab.glasslauncher.ui.theme.WarmWhite
import kotlin.math.roundToInt

@Composable
fun FolderOverlay(
    folder: Placement,
    apps: Map<String, AppEntry>,
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onLaunch: (String) -> Unit,
    onRename: () -> Unit,
    onTakeOut: (String, String) -> Unit
) {
    val density = LocalDensity.current
    val dragSizePx = with(density) { 58.dp.toPx() }
    val dropZonePx = with(density) { 104.dp.toPx() }

    var dragPackage by remember { mutableStateOf<String?>(null) }
    var dragPosition by remember { mutableStateOf(Offset.Zero) }
    var cardBounds by remember { mutableStateOf<Rect?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(onClick = onDismiss)
    ) {
        val screenHeightPx = constraints.maxHeight.toFloat()

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.88f)
                .onGloballyPositioned { coords ->
                    val origin = coords.positionInRoot()
                    cardBounds = Rect(
                        origin,
                        androidx.compose.ui.geometry.Size(
                            coords.size.width.toFloat(),
                            coords.size.height.toFloat()
                        )
                    )
                }
                .pointerInput(Unit) { detectTapGestures { } }
        ) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = settings.cornerRadius,
                opacity = settings.opacity + 0.05f
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = folder.folderName?.takeIf { it.isNotBlank() } ?: "フォルダ",
                                color = WarmWhite,
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 1
                            )
                            Text(
                                text = "${folder.folderApps.size} 個のアプリ",
                                color = Muted,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Text(
                            text = "名前",
                            color = GoldSoft,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onRename)
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.06f))
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "閉じる",
                                tint = Muted,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    if (folder.folderApps.isEmpty()) {
                        Text(
                            text = "空のフォルダ",
                            color = Muted,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 28.dp)
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(folder.folderApps, key = { it }) { packageName ->
                                var origin by remember(packageName) { mutableStateOf(Offset.Zero) }
                                val app = apps[packageName]
                                Box(
                                    Modifier
                                        .onGloballyPositioned { coords ->
                                            origin = coords.positionInRoot()
                                        }
                                        .pointerInput(packageName) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    dragPackage = packageName
                                                    dragPosition = origin + Offset(
                                                        dragSizePx / 2f,
                                                        dragSizePx / 2f
                                                    )
                                                },
                                                onDrag = { change, amount ->
                                                    change.consume()
                                                    dragPosition += amount
                                                },
                                                onDragEnd = {
                                                    val dropped = dragPackage
                                                    dragPackage = null
                                                    if (dropped != null) {
                                                        val inCard = cardBounds?.contains(dragPosition) == true
                                                        val inDropZone = dragPosition.y >
                                                            screenHeightPx - dropZonePx
                                                        if (!inCard || inDropZone) {
                                                            onTakeOut(folder.id, dropped)
                                                        }
                                                    }
                                                },
                                                onDragCancel = { dragPackage = null }
                                            )
                                        }
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            if (dragPackage == null) onLaunch(packageName)
                                        }
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AppBubble(
                                        packageName = packageName,
                                        label = app?.label ?: packageName,
                                        size = 58.dp,
                                        settings = settings
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "長押しして外へドラッグするとホームに戻せます",
                        color = Color.White.copy(alpha = 0.34f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        if (dragPackage != null) {
            val overZone = dragPosition.y > screenHeightPx - dropZonePx
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 34.dp)
                    .width(214.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .background(
                        if (overZone) Color(0xFF7B2A20).copy(alpha = 0.94f)
                        else Color(0xFF241A15).copy(alpha = 0.94f)
                    )
                    .border(
                        1.dp,
                        if (overZone) Color(0xFFFFA69E) else Gold.copy(alpha = 0.22f),
                        RoundedCornerShape(23.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.DriveFileMove,
                        contentDescription = null,
                        tint = if (overZone) Color(0xFFFFD6D2) else GoldSoft,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "ホームに戻す",
                        color = if (overZone) Color(0xFFFFD6D2) else GoldSoft,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (dragPosition.x - dragSizePx / 2f).roundToInt(),
                            (dragPosition.y - dragSizePx / 2f).roundToInt()
                        )
                    }
                    .size(58.dp)
                    .zIndex(30f)
            ) {
                AppBubble(
                    packageName = dragPackage ?: "",
                    label = apps[dragPackage]?.label ?: dragPackage.orEmpty(),
                    size = 58.dp,
                    settings = settings
                )
            }
        }
    }
}
