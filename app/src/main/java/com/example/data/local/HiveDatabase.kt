package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DropEntity::class,
        VisitedUrlEntity::class,
        AuditEventEntity::class,
        HiveSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HiveDatabase : RoomDatabase() {
    abstract fun hiveDao(): HiveDao

    companion object {
        @Volatile
        private var INSTANCE: HiveDatabase? = null

        fun getInstance(context: Context): HiveDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HiveDatabase::class.java,
                    "hunt_peck_hive.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
