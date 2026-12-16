package jp.amulab.glasslauncher.ui

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import jp.amulab.glasslauncher.data.LauncherItem
import jp.amulab.glasslauncher.data.PlacementOps
import jp.amulab.glasslauncher.model.Grid
import jp.amulab.glasslauncher.model.ItemType
import jp.amulab.glasslauncher.ui.components.AppOrFolderItem
import jp.amulab.glasslauncher.ui.components.BuiltInWidget
import jp.amulab.glasslauncher.util.GridMath
import jp.amulab.glasslauncher.util.LauncherActions
import kotlin.math.roundToInt

/**
 * 1ページ分の自由配置グリッド (8列×14行)。
 * 長押しで編集モード + そのままドラッグ、編集モードでは即ドラッグ。
 * アプリをアプリ/フォルダへ重ねるとフォルダ化、下端より下へ引くとドックへ移動。
 */
@Composable
fun PageGrid(
    viewModel: LauncherViewModel,
    page: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val settings = viewModel.settings
    val items = viewModel.pageItems(page)

    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var resizingId by remember { mutableStateOf<String?>(null) }
    var resizeOffset by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val cellW = maxWidth / Grid.COLS
        val cellH = maxHeight / Grid.ROWS
        val cellWPx = with(density) { cellW.toPx() }
        val cellHPx = with(density) { cellH.toPx() }
        val gridHeightPx = with(density) { maxHeight.toPx() }

        fun finishDrag(item: LauncherItem) {
            val centerY = (item.row + item.spanY / 2f) * cellHPx + dragOffset.y
            val wantsDock = centerY > gridHeightPx + cellHPx * 0.5f &&
                (item.type == ItemType.APP || item.type == ItemType.FOLDER)
            if (wantsDock) {
                if (!viewModel.moveToDock(item.id)) {
                    Toast.makeText(context, "ドックがいっぱいです (最大${Grid.MAX_DOCK}個)", Toast.LENGTH_SHORT).show()
                }
            } else {
                val (col, row) = GridMath.dragTargetCell(
                    item, dragOffset.x, dragOffset.y, cellWPx, cellHPx,
                )
                val outcome = viewModel.drop(item.id, col, row)
                if (outcome == PlacementOps.DropOutcome.REJECTED) {
                    Toast.makeText(context, "そこには置けません", Toast.LENGTH_SHORT).show()
                }
            }
            draggingId = null
            dragOffset = Offset.Zero
        }

        // 背景: 長押しで編集、タップで編集終了、上スワイプでドロワー
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(viewModel.editMode) {
                    detectTapGestures(
                        onTap = { if (viewModel.editMode) viewModel.editMode = false },
                        onLongPress = { viewModel.editMode = true },
                    )
                }
                .pointerInput(viewModel.editMode) {
                    if (viewModel.editMode) return@pointerInput
                    var totalY = 0f
                    detectVerticalDragGestures(
                        onDragStart = { totalY = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            totalY += dragAmount
                            change.consume()
                        },
                        onDragEnd = {
                            if (totalY < -120f) viewModel.drawerOpen = true
                        },
                    )
                }
        )

        // 編集モードのグリッド線と減光
        if (viewModel.editMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
            )
            if (settings.showGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val lineColor = Color.White.copy(alpha = 0.18f)
                    for (c in 1 until Grid.COLS) {
                        drawLine(
                            lineColor,
                            Offset(cellWPx * c, 0f),
                            Offset(cellWPx * c, size.height),
                            strokeWidth = 1f,
                        )
                    }
                    for (r in 1 until Grid.ROWS) {
                        drawLine(
                            lineColor,
                            Offset(0f, cellHPx * r),
                            Offset(size.width, cellHPx * r),
                            strokeWidth = 1f,
                        )
                    }
                }
            }
        }

        // ドラッグ中のドロップ先プレビュー
        val draggingItem = items.firstOrNull { it.id == draggingId }
        if (draggingItem != null) {
            val (col, row) = GridMath.dragTargetCell(
                draggingItem, dragOffset.x, dragOffset.y, cellWPx, cellHPx,
            )
            val candidate = draggingItem.copy(col = col, row = row)
            val hit = GridMath.overlapping(viewModel.items.toList(), candidate)
            val mergeable = draggingItem.type == ItemType.APP && hit.size == 1 &&
                (hit[0].type == ItemType.APP || hit[0].type == ItemType.FOLDER)
            val valid = hit.isEmpty() || mergeable
            Box(
                modifier = Modifier
                    .offset(x = cellW * col, y = cellH * row)
                    .size(width = cellW * draggingItem.spanX, height = cellH * draggingItem.spanY)
                    .paddingPreview()
                    .border(
                        2.dp,
                        if (valid) Color(settings.accent) else Color(0xFFFF6B6B),
                        RoundedCornerShape(settings.cornerRadius.dp),
                    )
                    .background(
                        (if (valid) Color(settings.accent) else Color(0xFFFF6B6B))
                            .copy(alpha = 0.15f),
                        RoundedCornerShape(settings.cornerRadius.dp),
                    )
            )
        }

        for (item in items) {
            key(item.id) {
                val isDragging = draggingId == item.id
                val isResizing = resizingId == item.id
                val offsetX = item.col * cellWPx + if (isDragging) dragOffset.x else 0f
                val offsetY = item.row * cellHPx + if (isDragging) dragOffset.y else 0f
                val widthPx = item.spanX * cellWPx + if (isResizing) resizeOffset.x else 0f
                val heightPx = item.spanY * cellHPx + if (isResizing) resizeOffset.y else 0f

                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                        .size(
                            width = with(density) { widthPx.coerceAtLeast(cellWPx).toDp() },
                            height = with(density) { heightPx.coerceAtLeast(cellHPx).toDp() },
                        )
                        .zIndex(if (isDragging || isResizing) 2f else 1f)
                        .pointerInput(item.id, viewModel.editMode) {
                            detectTapGestures(
                                onTap = {
                                    if (!viewModel.editMode) {
                                        when (item.type) {
                                            ItemType.APP -> item.app?.let {
                                                LauncherActions.launchApp(context, it)
                                            }
                                            ItemType.FOLDER -> viewModel.openFolderId = item.id
                                            else -> Unit
                                        }
                                    }
                                },
                            )
                        }
                        .pointerInput(item.id, viewModel.editMode) {
                            if (viewModel.editMode) {
                                detectDragGestures(
                                    onDragStart = {
                                        draggingId = item.id
                                        dragOffset = Offset.Zero
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount
                                    },
                                    onDragEnd = { finishDrag(item) },
                                    onDragCancel = {
                                        draggingId = null
                                        dragOffset = Offset.Zero
                                    },
                                )
                            } else {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        viewModel.editMode = true
                                        draggingId = item.id
                                        dragOffset = Offset.Zero
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount
                                    },
                                    onDragEnd = { finishDrag(item) },
                                    onDragCancel = {
                                        draggingId = null
                                        dragOffset = Offset.Zero
                                    },
                                )
                            }
                        }
                ) {
                    when (item.type) {
                        ItemType.APP, ItemType.FOLDER -> AppOrFolderItem(
                            item = item,
                            label = when (item.type) {
                                ItemType.APP -> item.app?.let { viewModel.appLabel(it) } ?: ""
                                else -> item.folderName
                            },
                            settings = settings,
                            modifier = Modifier.fillMaxSize(),
                        )
                        else -> BuiltInWidget(
                            item = item,
                            settings = settings,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    if (viewModel.editMode) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(
                                    1.5.dp,
                                    Color(settings.accent).copy(alpha = 0.8f),
                                    RoundedCornerShape(settings.cornerRadius.dp),
                                )
                        )
                        // 削除バッジ
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE5534B))
                                .clickable { viewModel.remove(item.id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "×",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        // リサイズハンドル
                        if (Grid.resizable(item.type)) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(settings.accent))
                                    .pointerInput(item.id) {
                                        detectDragGestures(
                                            onDragStart = {
                                                resizingId = item.id
                                                resizeOffset = Offset.Zero
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                resizeOffset += amount
                                            },
                                            onDragEnd = {
                                                val (sx, sy) = GridMath.resizeSpan(
                                                    item, resizeOffset.x, resizeOffset.y,
                                                    cellWPx, cellHPx,
                                                )
                                                if (!viewModel.resize(item.id, sx, sy)) {
                                                    Toast.makeText(
                                                        context,
                                                        "そのサイズにはできません",
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                }
                                                resizingId = null
                                                resizeOffset = Offset.Zero
                                            },
                                            onDragCancel = {
                                                resizingId = null
                                                resizeOffset = Offset.Zero
                                            },
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "⤡",
                                    color = Color.Black,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** プレビュー枠をセルより少し内側に寄せるための余白。 */
private fun Modifier.paddingPreview(): Modifier = this
