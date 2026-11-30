package jp.amulab.glasslauncher.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "placements")
data class PlacementEntity(
    @PrimaryKey val id: String,
    val type: String,
    val page: Int,
    val column: Int,
    val row: Int,
    val columnSpan: Int,
    val rowSpan: Int,
    val packageName: String?,
    val folderAppsJson: String,
    val folderName: String?
)
