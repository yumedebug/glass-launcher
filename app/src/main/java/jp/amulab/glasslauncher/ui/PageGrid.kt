package jp.amulab.glasslauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import jp.amulab.glasslauncher.model.CellRect
import jp.amulab.glasslauncher.model.GRID_COLUMNS
import jp.amulab.glasslauncher.model.GRID_ROWS
import jp.amulab.glasslauncher.model.LauncherSettings
import jp.amulab.glasslauncher.model.MediaData
import jp.amulab.glasslauncher.model.Placement
import jp.amulab.glasslauncher.model.PlacementType
import jp.amulab.glasslauncher.model.WeatherData
import jp.amulab.glasslauncher.ui.components.LauncherItemContent
import jp.amulab.glasslauncher.ui.theme.Ink
import jp.amulab.glasslauncher.util.fitsOnPage
import jp.amulab.glasslauncher.util.minSpanFor
import jp.amulab.glasslauncher.util.normalizedSpan
import kotlin.math.roundToInt

private val ErrorRed = Color(0xFFE37A72)

private data class PageDragState(
    val id: String,
    val type: PlacementType,
    val startColumn: Int,
    val startRow: Int,
    val spanColumns: Int,
    val spanRows: Int,
    val offset: Offset = Offset.Zero,
    val candidateColumn: Int = startColumn,
    val candidateRow: Int = startRow,
    val valid: Boolean = true,
    val targetId: String? = null,
    val overDelete: Boolean = false
)

private data class ResizeState(
    val id: String,
    val startColumns: Int,
    val startRows: Int,
    val columns: Int,
    val rows: Int,
    val dragX: Float = 0f,
    val dragY: Float = 0f,
    val valid: Boolean = true
)

@Composable
fun PageGrid(
    page: Int,
    items: List<Placement>,
    settings: LauncherSettings,
    apps: Map<String, AppEntry>,
    weather: WeatherData?,
    media: MediaData,
    editMode: Boolean,
    onEnterEdit: () -> Unit,
    onLaunch: (String) -> Unit,
    onOpenFolder: (String) -> Unit,
    onToggleMedia: () -> Unit,
    onCommitDrop: (String, Int, Int, Int, String?) -> Unit,
    onDelete: (String) -> Unit,
    onResize: (String, Int, Int) -> Unit,
    onDragActive: (Boolean) -> Unit
) {
    val density = LocalDensity.current
    val accent = Color(settings.accentColor)
    var drag by remember { mutableStateOf<PageDragState?>(null) }
    var resize by remember { mutableStateOf<ResizeState?>(null) }

    LaunchedEffect(drag != null, resize != null) {
        onDragActive(drag != null || resize != null)
    }
    DisposableEffect(Unit) {
        onDispose { onDragActive(false) }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val pageWidthPx = constraints.maxWidth.toFloat()
        val pageHeightPx = constraints.maxHeight.toFloat()
        val cellWidthPx = pageWidthPx / GRID_COLUMNS
        val cellHeightPx = pageHeightPx / GRID_ROWS
        val gapPx = with(density) { 2.dp.toPx() }
        val deleteZonePx = with(density) { 48.dp.toPx() }
        val moveThresholdPx = with(density) { 3.dp.toPx() }

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onLongPress = { onEnterEdit() })
                }
        )

        if (editMode && settings.showGridInEdit) {
            Canvas(Modifier.fillMaxSize()) {
                val line = Color.White.copy(alpha = 0.055f)
                for (column in 0..GRID_COLUMNS) {
                    val x = size.width * column / GRID_COLUMNS
                    drawLine(line, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                }
                for (row in 0..GRID_ROWS) {
                    val y = size.height * row / GRID_ROWS
                    drawLine(line, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }
            }
        }

        val activeDrag = drag
        if (activeDrag != null && !activeDrag.overDelete) {
            val changed = activeDrag.offset.getDistance() > moveThresholdPx
            if (changed) {
                val ghostWidth = with(density) {
                    (activeDrag.spanColumns * cellWidthPx - gapPx * 2f).toDp()
                }
                val ghostHeight = with(density) {
                    (activeDrag.spanRows * cellHeightPx - gapPx * 2f).toDp()
                }
                val ghostShape = RoundedCornerShape(18.dp)
                Box(
                    Modifier
                        .offset {
                            IntOffset(
                                (activeDrag.candidateColumn * cellWidthPx + gapPx).roundToInt(),
                                (activeDrag.candidateRow * cellHeightPx + gapPx).roundToInt()
                            )
                        }
                        .size(ghostWidth, ghostHeight)
                        .clip(ghostShape)
                        .background(
                            if (activeDrag.valid) accent.copy(alpha = 0.10f)
                            else ErrorRed.copy(alpha = 0.13f)
                        )
                        .border(
                            1.5.dp,
                            if (activeDrag.valid) accent.copy(alpha = 0.72f)
                            else ErrorRed.copy(alpha = 0.85f),
                            ghostShape
                        )
                        .zIndex(1f)
                )
            }
        }

        items.forEach { placement ->
            val resizeForItem = resize?.takeIf { it.id == placement.id }
            val spanColumns = resizeForItem?.columns ?: placement.columnSpan
            val spanRows = resizeForItem?.rows ?: placement.rowSpan
            val dragged = activeDrag?.id == placement.id
            val dragOffset = if (dragged) activeDrag?.offset ?: Offset.Zero else Offset.Zero
            val widthPx = spanColumns * cellWidthPx - gapPx * 2f
            val heightPx = spanRows * cellHeightPx - gapPx * 2f
            val itemWidth = with(density) { widthPx.toDp() }
            val itemHeight = with(density) { heightPx.toDp() }
            val shapeRadius = if (placement.type.isWidget) settings.cornerRadius else 20f
            val frameShape = RoundedCornerShape(shapeRadius.dp)
            val invalid = (dragged && activeDrag?.valid == false) ||
                (resizeForItem != null && !resizeForItem.valid)
            val active = dragged || resizeForItem != null
            val frameColor = when {
                invalid -> ErrorRed
                active -> accent
                else -> Color.White.copy(alpha = 0.24f)
            }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (placement.column * cellWidthPx + gapPx + dragOffset.x).roundToInt(),
                            (placement.row * cellHeightPx + gapPx + dragOffset.y).roundToInt()
                        )
                    }
                    .size(itemWidth, itemHeight)
                    .zIndex(if (dragged) 20f else 2f)
                    .graphicsLayer {
                        alpha = if (invalid) 0.90f else 1f
                        scaleX = if (dragged) 1.02f else 1f
                        scaleY = if (dragged) 1.02f else 1f
                    }
                    .clickable {
                        if (!editMode && placement.isFolder) {
                            onOpenFolder(placement.id)
                        } else if (!editMode && placement.packageName != null) {
                            onLaunch(placement.packageName)
                        }
                    }
                    .pointerInput(
                        placement.id,
                        placement.column,
                        placement.row,
                        placement.columnSpan,
                        placement.rowSpan,
                        cellWidthPx,
                        cellHeightPx
                    ) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                onEnterEdit()
                                onDragActive(true)
                                drag = PageDragState(
                                    id = placement.id,
                                    type = placement.type,
                                    startColumn = placement.column,
                                    startRow = placement.row,
                                    spanColumns = placement.columnSpan,
                                    spanRows = placement.rowSpan
                                )
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                val current = drag
                                if (current != null) {
                                    val nextOffset = current.offset + amount
                                val column = ((current.startColumn * cellWidthPx + nextOffset.x) / cellWidthPx)
                                    .roundToInt()
                                    .coerceIn(0, GRID_COLUMNS - current.spanColumns)
                                val row = ((current.startRow * cellHeightPx + nextOffset.y) / cellHeightPx)
                                    .roundToInt()
                                    .coerceIn(0, GRID_ROWS - current.spanRows)
                                val candidate = CellRect(column, row, current.spanColumns, current.spanRows)
                                val target = items.firstOrNull {
                                    it.id != current.id &&
                                        (it.isApp || it.isFolder) &&
                                        it.cellRect().overlaps(candidate)
                                }
                                val allowFolder = current.type == PlacementType.APP &&
                                    target != null &&
                                    (target.isApp || target.isFolder)
                                val collision = items.any {
                                    it.id != current.id &&
                                        it.id != target?.id &&
                                        it.cellRect().overlaps(candidate)
                                }
                                val inside = candidate.insideGrid()
                                val valid = inside && !collision && (target == null || allowFolder)
                                val itemBottom = (current.startRow + current.spanRows) * cellHeightPx +
                                    nextOffset.y
                                val overDelete = nextOffset.y > deleteZonePx * 0.8f &&
                                    itemBottom > pageHeightPx - deleteZonePx
                                    drag = current.copy(
                                        offset = nextOffset,
                                        candidateColumn = column,
                                        candidateRow = row,
                                        valid = valid,
                                        targetId = target?.id.takeIf { allowFolder && !collision && inside },
                                        overDelete = overDelete
                                    )
                                }
                            },
                            onDragEnd = {
                                val current = drag
                                drag = null
                                onDragActive(false)
                                if (current != null &&
                                    current.offset.getDistance() > moveThresholdPx
                                ) {
                                    when {
                                        current.overDelete -> onDelete(current.id)
                                        current.valid -> onCommitDrop(
                                            current.id,
                                            page,
                                            current.candidateColumn,
                                            current.candidateRow,
                                            current.targetId
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                drag = null
                                onDragActive(false)
                            }
                        )
                    }
            ) {
                LauncherItemContent(
                    placement = placement.copy(
                        columnSpan = spanColumns,
                        rowSpan = spanRows
                    ),
                    settings = settings,
                    apps = apps,
                    weather = weather,
                    media = media,
                    onToggleMedia = onToggleMedia
                )

                if (editMode) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .padding(1.dp)
                            .border(1.dp, frameColor, frameShape)
                    )
                    if (placement.type.isResizable) {
                        Box(
                            Modifier
                                .align(Alignment.BottomEnd)
                                .padding(5.dp)
                                .size(21.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (invalid) ErrorRed else accent)
                                .border(
                                    1.dp,
                                    Color.White.copy(alpha = 0.45f),
                                    RoundedCornerShape(8.dp)
                                )
                                .pointerInput(
                                    placement.id,
                                    placement.column,
                                    placement.row,
                                    placement.columnSpan,
                                    placement.rowSpan,
                                    editMode,
                                    cellWidthPx,
                                    cellHeightPx
                                ) {
                                    detectDragGestures(
                                        onDragStart = {
                                            onDragActive(true)
                                            resize = ResizeState(
                                                id = placement.id,
                                                startColumns = placement.columnSpan,
                                                startRows = placement.rowSpan,
                                                columns = placement.columnSpan,
                                                rows = placement.rowSpan
                                            )
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            val current = resize
                                            if (current != null) {
                                                val dragX = current.dragX + amount.x
                                            val dragY = current.dragY + amount.y
                                            val minSpan = minSpanFor(placement.type)
                                            val columns = normalizedSpan(
                                                current.startColumns,
                                                dragX,
                                                cellWidthPx,
                                                minSpan,
                                                GRID_COLUMNS - placement.column
                                            )
                                            val rows = normalizedSpan(
                                                current.startRows,
                                                dragY,
                                                cellHeightPx,
                                                minSpan,
                                                GRID_ROWS - placement.row
                                            )
                                            val candidate = CellRect(
                                                placement.column,
                                                placement.row,
                                                columns,
                                                rows
                                            )
                                                resize = current.copy(
                                                    columns = columns,
                                                    rows = rows,
                                                    dragX = dragX,
                                                    dragY = dragY,
                                                    valid = fitsOnPage(
                                                        items,
                                                        candidate,
                                                        placement.id
                                                    )
                                                )
                                            }
                                        },
                                        onDragEnd = {
                                            val current = resize
                                            resize = null
                                            onDragActive(false)
                                            if (current != null &&
                                                current.valid &&
                                                (current.columns != current.startColumns ||
                                                    current.rows != current.startRows)
                                            ) {
                                                onResize(
                                                    placement.id,
                                                    current.columns,
                                                    current.rows
                                                )
                                            }
                                        },
                                        onDragCancel = {
                                            resize = null
                                            onDragActive(false)
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.OpenInFull,
                                contentDescription = "サイズ変更",
                                tint = Ink,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
