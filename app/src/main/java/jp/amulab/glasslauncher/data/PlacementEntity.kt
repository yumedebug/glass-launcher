package jp.amulab.glasslauncher.data

import jp.amulab.glasslauncher.model.AppRef
import jp.amulab.glasslauncher.model.ItemType
import java.util.UUID

/**
 * ホーム / ドックに置かれたアイテム1件。
 * 位置は 8列×14行グリッドのセル座標で持つ (ピクセル座標は保存しない)。
 * ドックのアイテムは page = Grid.DOCK_PAGE、col がドック内の並び順。
 */
data class LauncherItem(
    val id: String = UUID.randomUUID().toString(),
    val type: ItemType,
    val page: Int,
    val col: Int,
    val row: Int,
    val spanX: Int,
    val spanY: Int,
    /** type == APP のときの対象アプリ */
    val app: AppRef? = null,
    /** type == FOLDER のときの名前 (空ならラベルなし) */
    val folderName: String = "",
    /** type == FOLDER のときの中身 */
    val folderApps: List<AppRef> = emptyList(),
) {
    val right: Int get() = col + spanX
    val bottom: Int get() = row + spanY

    fun overlaps(other: LauncherItem): Boolean =
        page == other.page &&
            col < other.right && other.col < right &&
            row < other.bottom && other.row < bottom
}

/** 保存されるレイアウト全体。 */
data class LayoutData(
    val items: List<LauncherItem>,
    val pageCount: Int,
)
