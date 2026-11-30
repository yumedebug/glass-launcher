package jp.amulab.glasslauncher.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlacementDao {
    @Query("SELECT * FROM placements")
    fun observeAll(): Flow<List<PlacementEntity>>

    @Query("SELECT * FROM placements")
    suspend fun getAll(): List<PlacementEntity>

    @Query("SELECT COUNT(*) FROM placements")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PlacementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<PlacementEntity>)

    @Query("DELETE FROM placements WHERE id = :id")
    suspend fun delete(id: String)
}
