package jp.amulab.glasslauncher.util

import jp.amulab.glasslauncher.model.CellRect
import jp.amulab.glasslauncher.model.GRID_COLUMNS
import jp.amulab.glasslauncher.model.GRID_ROWS
import jp.amulab.glasslauncher.model.Placement
import kotlin.math.max

fun Placement.rect(): CellRect = CellRect(column, row, columnSpan, rowSpan)

fun collidesWith(
    items: List<Placement>,
    candidate: CellRect,
    exceptId: String? = null
): Boolean = items.any { item ->
    item.id != exceptId && item.cellRect().overlaps(candidate)
}

fun fitsOnPage(items: List<Placement>, candidate: CellRect, exceptId: String? = null): Boolean {
    return candidate.insideGrid() && !collidesWith(items, candidate, exceptId)
}

fun findFreeCell(
    items: List<Placement>,
    page: Int,
    columns: Int,
    rows: Int
): Pair<Int, Int>? {
    if (columns > GRID_COLUMNS || rows > GRID_ROWS) return null
    val pageItems = items.filter { it.page == page }
    for (row in 0..(GRID_ROWS - rows)) {
        for (column in 0..(GRID_COLUMNS - columns)) {
            val candidate = CellRect(column, row, columns, rows)
            if (pageItems.none { it.cellRect().overlaps(candidate) }) {
                return column to row
            }
        }
    }
    return null
}

fun findFreeCellAcrossPages(
    items: List<Placement>,
    pages: Int,
    columns: Int,
    rows: Int
): Triple<Int, Int, Int>? {
    for (page in 0 until pages) {
        val cell = findFreeCell(items, page, columns, rows) ?: continue
        return Triple(page, cell.first, cell.second)
    }
    return null
}

fun normalizedSpan(
    startSpan: Int,
    deltaPx: Float,
    cellSizePx: Float,
    minSpan: Int,
    maxSpan: Int
): Int {
    if (cellSizePx <= 0f) return startSpan
    val raw = ((startSpan * cellSizePx + deltaPx) / cellSizePx).toInt()
    return max(minSpan, raw).coerceAtMost(maxSpan)
}

fun minSpanFor(type: jp.amulab.glasslauncher.model.PlacementType): Int =
    if (type == jp.amulab.glasslauncher.model.PlacementType.CLOCK) 3 else 2
