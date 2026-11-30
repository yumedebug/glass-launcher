package jp.amulab.glasslauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import jp.amulab.glasslauncher.model.AppEntry
import jp.amulab.glasslauncher.model.DOCK_PAGE
import jp.amulab.glasslauncher.model.DOCK_SLOTS
import jp.amulab.glasslauncher.model.LauncherSettings
import jp.amulab.glasslauncher.model.MediaData
import jp.amulab.glasslauncher.model.Placement
import jp.amulab.glasslauncher.model.PlacementType
import jp.amulab.glasslauncher.model.WeatherData
import jp.amulab.glasslauncher.ui.components.GlassSurface
import jp.amulab.glasslauncher.ui.components.LauncherItemContent
import jp.amulab.glasslauncher.ui.theme.Muted
import kotlin.math.roundToInt

private data class DockDragState(
    val id: String,
    val type: PlacementType,
    val startSlot: Int,
    val offset: Offset = Offset.Zero,
    val targetSlot: Int = startSlot,
    val valid: Boolean = true,
    val targetId: String? = null,
    val overDelete: Boolean = false
)

@Composable
fun DockBar(
    items: List<Placement>,
    settings: LauncherSettings,
    apps: Map<String, AppEntry>,
    weather: WeatherData?,
    media: MediaData,
    editMode: Boolean,
    onToggleMedia: () -> Unit,
    onEnterEdit: () -> Unit,
    onLaunch: (String) -> Unit,
    onOpenFolder: (String) -> Unit,
    onEmptySlotClick: (Int) -> Unit,
    onCommitDrop: (String, Int, Int, Int, String?) -> Unit,
    onDelete: (String) -> Unit,
    onDragActive: (Boolean) -> Unit
) {
    var drag by remember { mutableStateOf<DockDragState?>(null) }
    val currentEdit = rememberUpdatedState(editMode)
    val density = LocalDensity.current
    val deleteThreshold = with(density) { 48.dp.toPx() }
    val accent = Color(settings.accentColor)

    LaunchedEffect(drag != null) {
        onDragActive(drag != null)
    }

    GlassSurface(
        modifier = Modifier.fillMaxSize(),
        cornerRadius = 44f,
        opacity = settings.opacity
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val slotWidthPx = constraints.maxWidth.toFloat() / DOCK_SLOTS
            val slotWidth = maxWidth / DOCK_SLOTS
            val itemHeight = 76.dp
            val baseY = (constraints.maxHeight - with(density) { itemHeight.toPx() }) / 2f

            repeat(DOCK_SLOTS) { slot ->
                val occupied = items.any { it.column == slot }
                Box(
                    modifier = Modifier
                        .offset { IntOffset((slot * slotWidthPx).roundToInt(), baseY.roundToInt()) }
                        .size(slotWidth, itemHeight)
                        .pointerInput(editMode, slot) {
                            detectTapGestures(
                                onLongPress = { onEnterEdit() },
                                onTap = {
                                    if (currentEdit.value && !occupied) {
                                        onEmptySlotClick(slot)
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (!occupied) {
                        Box(
                            Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = if (editMode) 0.04f else 0.02f))
                                .border(
                                    1.dp,
                                    Color.White.copy(alpha = if (editMode) 0.14f else 0.06f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (editMode) {
                                Text(
                                    text = "＋",
                                    color = Muted,
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        }
                    }
                }
            }

            val state = drag
            if (state != null && !state.overDelete) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset((state.targetSlot * slotWidthPx).roundToInt(), baseY.roundToInt()) }
                        .size(slotWidth, itemHeight)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.valid) accent.copy(alpha = 0.10f)
                            else Color(0xFFE37A72).copy(alpha = 0.16f)
                        )
                        .border(
                            1.5.dp,
                            if (state.valid) accent.copy(alpha = 0.50f)
                            else Color(0xFFE37A72).copy(alpha = 0.75f),
                            CircleShape
                        )
                )
            }

            items.forEach { placement ->
                val dragged = drag?.id == placement.id
                val dragOffset = if (dragged) drag?.offset ?: Offset.Zero else Offset.Zero
                val alpha = if (dragged && drag?.valid == false) 0.85f else 1f
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (placement.column * slotWidthPx + dragOffset.x).roundToInt(),
                                (baseY + dragOffset.y).roundToInt()
                            )
                        }
                        .size(slotWidth, itemHeight)
                        .zIndex(if (dragged) 20f else 1f)
                        .graphicsLayer {
                            this.alpha = alpha
                        }
                        .pointerInput(placement.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    if (!currentEdit.value) onEnterEdit()
                                    drag = DockDragState(
                                        id = placement.id,
                                        type = placement.type,
                                        startSlot = placement.column
                                    )
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    val current = drag ?: return@detectDragGesturesAfterLongPress
                                    val offset = current.offset + amount
                                    val raw = ((current.startSlot * slotWidthPx + offset.x) / slotWidthPx)
                                        .roundToInt()
                                        .coerceIn(0, DOCK_SLOTS - 1)
                                    val target = items.firstOrNull {
                                        it.id != current.id && it.column == raw
                                    }
                                    val allowFolder = current.type == PlacementType.APP &&
                                        target != null &&
                                        (target.isApp || target.isFolder)
                                    val valid = target == null || allowFolder
                                    val overDelete = offset.y < -deleteThreshold
                                    drag = current.copy(
                                        offset = offset,
                                        targetSlot = raw,
                                        valid = valid,
                                        targetId = target?.id.takeIf { allowFolder },
                                        overDelete = overDelete
                                    )
                                },
                                onDragEnd = {
                                    val current = drag
                                    drag = null
                                    if (current != null) {
                                        when {
                                            current.overDelete -> onDelete(current.id)
                                            current.valid -> onCommitDrop(
                                                current.id,
                                                DOCK_PAGE,
                                                current.targetSlot,
                                                0,
                                                current.targetId
                                            )
                                        }
                                    }
                                },
                                onDragCancel = { drag = null }
                            )
                        }
                        .clickable {
                            if (!currentEdit.value && placement.isFolder) {
                                onOpenFolder(placement.id)
                            } else if (!currentEdit.value && placement.packageName != null) {
                                onLaunch(placement.packageName)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    LauncherItemContent(
                        placement = placement,
                        settings = settings,
                        apps = apps,
                        weather = weather,
                        media = media,
                        onToggleMedia = onToggleMedia,
                        dock = true
                    )
                    if (editMode) {
                        Box(
                            Modifier
                                .matchParentSize()
                                .padding(5.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .border(
                                    1.dp,
                                    if (dragged && drag?.valid == false) {
                                        Color(0xFFE37A72)
                                    } else {
                                        Color.White.copy(alpha = 0.20f)
                                    },
                                    RoundedCornerShape(20.dp)
                                )
                        )
                    }
                }
            }
        }
    }
}
