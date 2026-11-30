package jp.amulab.glasslauncher.model

import android.graphics.Bitmap

const val GRID_COLUMNS = 8
const val GRID_ROWS = 14
const val DOCK_PAGE = -1
const val DOCK_SLOTS = 6
const val HOME_PAGE_COUNT = 3

enum class PlacementType {
    APP,
    FOLDER,
    CLOCK,
    DATE,
    BATTERY,
    WEATHER,
    MUSIC;

    val isWidget: Boolean
        get() = this != APP && this != FOLDER

    val isResizable: Boolean
        get() = isWidget
}

data class Placement(
    val id: String,
    val type: PlacementType,
    val page: Int,
    val column: Int,
    val row: Int,
    val columnSpan: Int,
    val rowSpan: Int,
    val packageName: String? = null,
    val folderApps: List<String> = emptyList(),
    val folderName: String? = null
) {
    val isDock: Boolean get() = page == DOCK_PAGE
    val isApp: Boolean get() = type == PlacementType.APP
    val isFolder: Boolean get() = type == PlacementType.FOLDER

    fun cellRect(): CellRect = CellRect(column, row, columnSpan, rowSpan)
}

data class CellRect(
    val column: Int,
    val row: Int,
    val columns: Int,
    val rows: Int
) {
    val endColumn: Int get() = column + columns
    val endRow: Int get() = row + rows

    fun overlaps(other: CellRect): Boolean =
        column < other.endColumn && endColumn > other.column &&
            row < other.endRow && endRow > other.row

    fun insideGrid(): Boolean =
        column >= 0 && row >= 0 && columns > 0 && rows > 0 &&
            endColumn <= GRID_COLUMNS && endRow <= GRID_ROWS
}

data class AppEntry(
    val packageName: String,
    val label: String
)

data class LauncherSettings(
    val cornerRadius: Float = 26f,
    val blurRadius: Int = 24,
    val opacity: Float = 0.58f,
    val accentColor: Int = 0xFFD6B45E.toInt(),
    val showGridInEdit: Boolean = true,
    val monochromeIcons: Boolean = false
)

data class WeatherData(
    val currentC: Double,
    val maxC: Double,
    val minC: Double,
    val fetchedAt: Long = System.currentTimeMillis()
)

data class MediaData(
    val hasSession: Boolean = false,
    val hasAccess: Boolean = true,
    val title: String = "",
    val artist: String = "",
    val artwork: Bitmap? = null,
    val isPlaying: Boolean = false,
    val packageName: String? = null
)

sealed interface LauncherEvent {
    data class FolderCreated(val placementId: String) : LauncherEvent
    data class Message(val text: String) : LauncherEvent
}
