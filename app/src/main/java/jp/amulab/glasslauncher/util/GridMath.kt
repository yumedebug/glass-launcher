package jp.amulab.glasslauncher.util

import jp.amulab.glasslauncher.data.LauncherItem
import jp.amulab.glasslauncher.model.Grid
import kotlin.math.roundToInt

/** グリッド座標まわりの純粋な計算。UIにも保存形式にも依存しない。 */
object GridMath {

    /** 位置とサイズをグリッド内に収める。 */
    fun clamp(col: Int, row: Int, spanX: Int, spanY: Int): Pair<Int, Int> {
        val c = col.coerceIn(0, (Grid.COLS - spanX).coerceAtLeast(0))
        val r = row.coerceIn(0, (Grid.ROWS - spanY).coerceAtLeast(0))
        return c to r
    }

    /** [candidate] が既存アイテム (ignoreId を除く) と重なるか。 */
    fun collides(
        items: List<LauncherItem>,
        candidate: LauncherItem,
        ignoreId: String? = candidate.id,
    ): Boolean = items.any { it.id != ignoreId && it.overlaps(candidate) }

    /** candidate の位置に重なっているアイテム一覧 (自分を除く)。 */
    fun overlapping(
        items: List<LauncherItem>,
        candidate: LauncherItem,
    ): List<LauncherItem> = items.filter { it.id != candidate.id && it.overlaps(candidate) }

    /**
     * 指定ページで spanX×spanY が置ける最初の空きセルを探す。
     * 上から下、左から右の順。見つからなければ null。
     */
    fun findFree(
        items: List<LauncherItem>,
        page: Int,
        spanX: Int,
        spanY: Int,
    ): Pair<Int, Int>? {
        for (row in 0..(Grid.ROWS - spanY)) {
            for (col in 0..(Grid.COLS - spanX)) {
                val probe = LauncherItem(
                    id = "__probe__",
                    type = jp.amulab.glasslauncher.model.ItemType.APP,
                    page = page, col = col, row = row, spanX = spanX, spanY = spanY,
                )
                if (!collides(items, probe, ignoreId = "__probe__")) return col to row
            }
        }
        return null
    }

    /** ドラッグ量 (px) から移動先セルを求める。 */
    fun dragTargetCell(
        item: LauncherItem,
        dragXPx: Float,
        dragYPx: Float,
        cellWPx: Float,
        cellHPx: Float,
    ): Pair<Int, Int> {
        if (cellWPx <= 0f || cellHPx <= 0f) return item.col to item.row
        val col = item.col + (dragXPx / cellWPx).roundToInt()
        val row = item.row + (dragYPx / cellHPx).roundToInt()
        return clamp(col, row, item.spanX, item.spanY)
    }

    /** リサイズのドラッグ量 (px) から新しいスパン (列数, 行数) を求める。 */
    fun resizeSpan(
        item: LauncherItem,
        dragXPx: Float,
        dragYPx: Float,
        cellWPx: Float,
        cellHPx: Float,
    ): Pair<Int, Int> {
        if (cellWPx <= 0f || cellHPx <= 0f) return item.spanX to item.spanY
        val (minX, minY) = Grid.minSpan(item.type)
        val spanX = (item.spanX + (dragXPx / cellWPx).roundToInt())
            .coerceIn(minX, Grid.COLS - item.col)
        val spanY = (item.spanY + (dragYPx / cellHPx).roundToInt())
            .coerceIn(minY, Grid.ROWS - item.row)
        return spanX to spanY
    }
}
