package com.example.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import com.example.data.local.dao.AppSettingsDao
import com.example.data.local.dao.LocalMediaDao
import com.example.data.local.dao.OnboardingStateDao
import com.example.data.local.dao.PetDao
import com.example.data.local.entity.AppSettingsEntity
import com.example.data.local.entity.LocalMediaEntity
import com.example.data.local.entity.OnboardingStateEntity
import com.example.data.local.entity.PetProfileEntity

/**
 * Migration registry for PawLife SQLite schema evolution.
 * Phase 1 starts at version 1; Phase 2+ tables (health records, care tasks, calendar events,
 * nutrition logs, budget records) will be added via explicit Migration(1, 2) entries linked to petId.
 */
object PawLifeDatabaseMigrations {
    val ALL_MIGRATIONS: Array<Migration> = emptyArray()
}

@Database(
    entities = [
        PetProfileEntity::class,
        LocalMediaEntity::class,
        AppSettingsEntity::class,
        OnboardingStateEntity::class
    ],
    version = PawLifeDatabase.DATABASE_VERSION,
    exportSchema = true
)
abstract class PawLifeDatabase : RoomDatabase() {
    abstract fun petDao(): PetDao
    abstract fun localMediaDao(): LocalMediaDao
    abstract fun appSettingsDao(): AppSettingsDao
    abstract fun onboardingStateDao(): OnboardingStateDao

    companion object {
        const val DATABASE_NAME = "pawlife.db"
        const val DATABASE_VERSION = 1

        fun create(context: Context): PawLifeDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                PawLifeDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(*PawLifeDatabaseMigrations.ALL_MIGRATIONS)
                .build()
        }
    }
}
