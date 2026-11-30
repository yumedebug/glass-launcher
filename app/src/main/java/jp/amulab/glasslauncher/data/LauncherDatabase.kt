package jp.amulab.glasslauncher.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PlacementEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun placementDao(): PlacementDao

    companion object {
        @Volatile
        private var instance: LauncherDatabase? = null

        fun get(context: Context): LauncherDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LauncherDatabase::class.java,
                    "glass-launcher.db"
                ).build().also { instance = it }
            }
        }
    }
}
