package jp.amulab.glasslauncher.data

import jp.amulab.glasslauncher.model.Placement
import jp.amulab.glasslauncher.model.PlacementType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

class PlacementRepository(private val dao: PlacementDao) {

    val placements: Flow<List<Placement>> = dao.observeAll().map { entities ->
        entities.map { it.toModel() }
    }

    suspend fun all(): List<Placement> = dao.getAll().map { it.toModel() }

    suspend fun count(): Int = dao.count()

    suspend fun save(placement: Placement) {
        dao.upsert(placement.toEntity())
    }

    suspend fun saveAll(placements: List<Placement>) {
        dao.upsertAll(placements.map { it.toEntity() })
    }

    suspend fun delete(id: String) {
        dao.delete(id)
    }
}

private fun Placement.toEntity(): PlacementEntity {
    val json = JSONArray()
    folderApps.forEach { json.put(it) }
    return PlacementEntity(
        id = id,
        type = type.name,
        page = page,
        column = column,
        row = row,
        columnSpan = columnSpan,
        rowSpan = rowSpan,
        packageName = packageName,
        folderAppsJson = json.toString(),
        folderName = folderName
    )
}

private fun PlacementEntity.toModel(): Placement {
    val apps = runCatching {
        val array = JSONArray(folderAppsJson)
        buildList {
            for (index in 0 until array.length()) {
                add(array.getString(index))
            }
        }
    }.getOrDefault(emptyList())
    return Placement(
        id = id,
        type = runCatching { PlacementType.valueOf(type) }.getOrDefault(PlacementType.APP),
        page = page,
        column = column,
        row = row,
        columnSpan = columnSpan,
        rowSpan = rowSpan,
        packageName = packageName,
        folderApps = apps,
        folderName = folderName
    )
}
