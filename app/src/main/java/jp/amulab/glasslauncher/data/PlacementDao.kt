package jp.amulab.glasslauncher.data

import jp.amulab.glasslauncher.model.Grid
import jp.amulab.glasslauncher.model.ItemType
import jp.amulab.glasslauncher.util.GridMath

/**
 * アイテム一覧に対する配置操作 (純粋関数)。
 * ViewModel はここを通してだけレイアウトを変更し、結果を保存する。
 * 失敗した操作は null を返し、レイアウトは変わらない。
 */
object PlacementOps {

    enum class DropOutcome { MOVED, MERGED, REJECTED }

    /**
     * アイテムを (col,row) へドロップする。
     * - 空きセルなら移動
     * - アプリをアプリ/フォルダに重ねたらフォルダ化/追加 (MERGED)
     * - それ以外重なる場合は REJECTED (元の位置のまま)
     */
    fun drop(
        items: List<LauncherItem>,
        itemId: String,
        col: Int,
        row: Int,
    ): Pair<List<LauncherItem>, DropOutcome> {
        val item = items.firstOrNull { it.id == itemId }
            ?: return items to DropOutcome.REJECTED
        if (item.page == Grid.DOCK_PAGE) return items to DropOutcome.REJECTED
        val (c, r) = GridMath.clamp(col, row, item.spanX, item.spanY)
        if (c == item.col && r == item.row) return items to DropOutcome.MOVED
        val candidate = item.copy(col = c, row = r)
        val hit = GridMath.overlapping(items, candidate)

        if (hit.isEmpty()) {
            return items.map { if (it.id == itemId) candidate else it } to DropOutcome.MOVED
        }

        // フォルダ化: ドラッグしたのがアプリで、重なったのがアプリ1個 or フォルダ1個のときだけ
        val target = hit.singleOrNull()
        if (item.type == ItemType.APP && item.app != null && target != null &&
            target.page == item.page
        ) {
            when (target.type) {
                ItemType.APP -> {
                    val targetApp = target.app ?: return items to DropOutcome.REJECTED
                    val folder = LauncherItem(
                        type = ItemType.FOLDER,
                        page = target.page, col = target.col, row = target.row,
                        spanX = 2, spanY = 2,
                        folderApps = listOf(targetApp, item.app),
                    )
                    val next = items.filter { it.id != itemId && it.id != target.id } + folder
                    return next to DropOutcome.MERGED
                }
                ItemType.FOLDER -> {
                    if (item.app in target.folderApps) {
                        return items.filter { it.id != itemId } to DropOutcome.MERGED
                    }
                    val next = items
                        .filter { it.id != itemId }
                        .map {
                            if (it.id == target.id) {
                                it.copy(folderApps = it.folderApps + item.app)
                            } else it
                        }
                    return next to DropOutcome.MERGED
                }
                else -> Unit
            }
        }
        return items to DropOutcome.REJECTED
    }

    /** リサイズ。重なる場合は null。 */
    fun resize(
        items: List<LauncherItem>,
        itemId: String,
        spanX: Int,
        spanY: Int,
    ): List<LauncherItem>? {
        val item = items.firstOrNull { it.id == itemId } ?: return null
        val (minX, minY) = Grid.minSpan(item.type)
        val sx = spanX.coerceIn(minX, Grid.COLS - item.col)
        val sy = spanY.coerceIn(minY, Grid.ROWS - item.row)
        if (sx == item.spanX && sy == item.spanY) return items
        val candidate = item.copy(spanX = sx, spanY = sy)
        if (GridMath.collides(items, candidate)) return null
        return items.map { if (it.id == itemId) candidate else it }
    }

    /** 空きセルに新規アイテムを追加。置けなければ null。 */
    fun add(
        items: List<LauncherItem>,
        newItem: LauncherItem,
    ): List<LauncherItem>? {
        if (newItem.page == Grid.DOCK_PAGE) {
            val dock = items.filter { it.page == Grid.DOCK_PAGE }
            if (dock.size >= Grid.MAX_DOCK) return null
            return items + newItem.copy(col = dock.size, row = 0)
        }
        val free = GridMath.findFree(items, newItem.page, newItem.spanX, newItem.spanY)
            ?: return null
        return items + newItem.copy(col = free.first, row = free.second)
    }

    fun remove(items: List<LauncherItem>, itemId: String): List<LauncherItem> {
        val removed = items.firstOrNull { it.id == itemId } ?: return items
        val next = items.filter { it.id != itemId }
        return if (removed.page == Grid.DOCK_PAGE) renumberDock(next) else next
    }

    /** ホームのアイテムをドックへ移す。ドックが満杯なら null。 */
    fun moveToDock(items: List<LauncherItem>, itemId: String): List<LauncherItem>? {
        val item = items.firstOrNull { it.id == itemId } ?: return null
        if (item.type != ItemType.APP && item.type != ItemType.FOLDER) return null
        val dock = items.filter { it.page == Grid.DOCK_PAGE }
        if (dock.size >= Grid.MAX_DOCK) return null
        return items.map {
            if (it.id == itemId) {
                it.copy(page = Grid.DOCK_PAGE, col = dock.size, row = 0, spanX = 2, spanY = 2)
            } else it
        }
    }

    /** ドックのアイテムをホームの空きセルへ戻す。 */
    fun moveDockToHome(items: List<LauncherItem>, itemId: String, page: Int): List<LauncherItem>? {
        val item = items.firstOrNull { it.id == itemId } ?: return null
        val free = GridMath.findFree(items, page, 2, 2) ?: return null
        val next = items.map {
            if (it.id == itemId) {
                it.copy(page = page, col = free.first, row = free.second, spanX = 2, spanY = 2)
            } else it
        }
        return renumberDock(next)
    }

    /** ドック内の並び替え (左右へ1つ移動)。 */
    fun reorderDock(items: List<LauncherItem>, itemId: String, delta: Int): List<LauncherItem> {
        val dock = items.filter { it.page == Grid.DOCK_PAGE }.sortedBy { it.col }
        val index = dock.indexOfFirst { it.id == itemId }
        if (index < 0) return items
        val target = index + delta
        if (target !in dock.indices) return items
        val reordered = dock.toMutableList()
        val moved = reordered.removeAt(index)
        reordered.add(target, moved)
        val colById = reordered.mapIndexed { i, item -> item.id to i }.toMap()
        return items.map { item ->
            colById[item.id]?.let { item.copy(col = it) } ?: item
        }
    }

    /** フォルダからアプリを取り出してホームの空きセルに置く。 */
    fun takeOutOfFolder(
        items: List<LauncherItem>,
        folderId: String,
        ref: jp.amulab.glasslauncher.model.AppRef,
    ): List<LauncherItem>? {
        val folder = items.firstOrNull { it.id == folderId } ?: return null
        val page = if (folder.page == Grid.DOCK_PAGE) 0 else folder.page
        val free = GridMath.findFree(items, page, 2, 2) ?: return null
        var next = items.map {
            if (it.id == folderId) it.copy(folderApps = it.folderApps - ref) else it
        }
        // 中身が1個になったフォルダはアプリ単体に戻す、0個なら消す
        val updatedFolder = next.first { it.id == folderId }
        next = when {
            updatedFolder.folderApps.isEmpty() -> next.filter { it.id != folderId }
            updatedFolder.folderApps.size == 1 && updatedFolder.page != Grid.DOCK_PAGE -> {
                next.map {
                    if (it.id == folderId) {
                        LauncherItem(
                            id = it.id, type = ItemType.APP,
                            page = it.page, col = it.col, row = it.row,
                            spanX = 2, spanY = 2, app = updatedFolder.folderApps.first(),
                        )
                    } else it
                }
            }
            else -> next
        }
        if (folder.page == Grid.DOCK_PAGE) next = renumberDock(next)
        return next + LauncherItem(
            type = ItemType.APP, page = page, col = free.first, row = free.second,
            spanX = 2, spanY = 2, app = ref,
        )
    }

    private fun renumberDock(items: List<LauncherItem>): List<LauncherItem> {
        val dock = items.filter { it.page == Grid.DOCK_PAGE }.sortedBy { it.col }
        val colById = dock.mapIndexed { i, item -> item.id to i }.toMap()
        return items.map { item -> colById[item.id]?.let { item.copy(col = it) } ?: item }
    }
}
