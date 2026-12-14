package com.example.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.care.*
import com.example.data.life.*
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
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE IF NOT EXISTS care_plans (id TEXT NOT NULL PRIMARY KEY, petId TEXT NOT NULL, kind TEXT NOT NULL, title TEXT NOT NULL, amount REAL, unit TEXT NOT NULL, notes TEXT NOT NULL, startDay INTEGER NOT NULL, minute INTEGER NOT NULL, repeatRule TEXT NOT NULL, endDay INTEGER, reminder INTEGER NOT NULL, archived INTEGER NOT NULL, intervalDays INTEGER NOT NULL, details TEXT NOT NULL, photoMediaId TEXT, photoPath TEXT, FOREIGN KEY(petId) REFERENCES pet_profiles(id) ON DELETE CASCADE)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_care_plans_petId ON care_plans(petId)")
            db.execSQL("CREATE TABLE IF NOT EXISTS care_entries (id TEXT NOT NULL PRIMARY KEY, petId TEXT NOT NULL, kind TEXT NOT NULL, title TEXT NOT NULL, amount REAL, unit TEXT NOT NULL, notes TEXT NOT NULL, time INTEGER NOT NULL, planId TEXT, slot TEXT, status TEXT NOT NULL, details TEXT NOT NULL, photoMediaId TEXT, photoPath TEXT, FOREIGN KEY(petId) REFERENCES pet_profiles(id) ON DELETE CASCADE)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_care_entries_petId ON care_entries(petId)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_care_entries_slot ON care_entries(slot)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_care_entries_petId_time ON care_entries(petId,time)")
            db.execSQL("CREATE TABLE IF NOT EXISTS care_deliveries (slot TEXT NOT NULL PRIMARY KEY, petId TEXT NOT NULL, at INTEGER NOT NULL, FOREIGN KEY(petId) REFERENCES pet_profiles(id) ON DELETE CASCADE)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_care_deliveries_petId ON care_deliveries(petId)")
            db.execSQL("CREATE TABLE IF NOT EXISTS walk_sessions (id TEXT NOT NULL PRIMARY KEY, petId TEXT NOT NULL, startedAt INTEGER NOT NULL, segmentStartedAt INTEGER, durationMillis INTEGER NOT NULL, distanceMeters REAL NOT NULL, state TEXT NOT NULL, endedAt INTEGER, FOREIGN KEY(petId) REFERENCES pet_profiles(id) ON DELETE CASCADE)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_walk_sessions_petId ON walk_sessions(petId)")
            db.execSQL("CREATE TABLE IF NOT EXISTS walk_points (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, sessionId TEXT NOT NULL, lat REAL NOT NULL, lon REAL NOT NULL, at INTEGER NOT NULL, FOREIGN KEY(sessionId) REFERENCES walk_sessions(id) ON DELETE CASCADE)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_walk_points_sessionId ON walk_points(sessionId)")
        }
    }
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE IF NOT EXISTS life_records (id TEXT NOT NULL PRIMARY KEY, petId TEXT NOT NULL, kind TEXT NOT NULL, category TEXT NOT NULL, title TEXT NOT NULL, amount INTEGER NOT NULL, unit TEXT NOT NULL, day INTEGER NOT NULL, notes TEXT NOT NULL, FOREIGN KEY(petId) REFERENCES pet_profiles(id) ON DELETE CASCADE)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_life_records_petId_day ON life_records(petId,day)")
            db.execSQL("CREATE TABLE IF NOT EXISTS life_goals (petId TEXT NOT NULL, kind TEXT NOT NULL, unit TEXT NOT NULL, amount INTEGER NOT NULL, PRIMARY KEY(petId,kind,unit), FOREIGN KEY(petId) REFERENCES pet_profiles(id) ON DELETE CASCADE)")
            db.execSQL("CREATE TABLE IF NOT EXISTS pet_documents (id TEXT NOT NULL PRIMARY KEY, petId TEXT NOT NULL, kind TEXT NOT NULL, title TEXT NOT NULL, mime TEXT NOT NULL, size INTEGER NOT NULL, createdAt INTEGER NOT NULL, FOREIGN KEY(petId) REFERENCES pet_profiles(id) ON DELETE CASCADE)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_pet_documents_petId ON pet_documents(petId)")
            db.execSQL("CREATE TABLE IF NOT EXISTS pet_document_chunks (documentId TEXT NOT NULL, position INTEGER NOT NULL, bytes BLOB NOT NULL, PRIMARY KEY(documentId,position), FOREIGN KEY(documentId) REFERENCES pet_documents(id) ON DELETE CASCADE)")
        }
    }
    val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2,MIGRATION_2_3)
}

@Database(
    entities = [
        PetProfileEntity::class,
        LocalMediaEntity::class,
        AppSettingsEntity::class,
        OnboardingStateEntity::class,
        CarePlanEntity::class, CareEntryEntity::class, CareDeliveryEntity::class, WalkSessionEntity::class, WalkPointEntity::class,
        LifeRecordEntity::class, LifeGoalEntity::class, PetDocumentEntity::class, DocumentChunkEntity::class
    ],
    version = PawLifeDatabase.DATABASE_VERSION,
    exportSchema = true
)
abstract class PawLifeDatabase : RoomDatabase() {
    abstract fun lifeDao(): LifeDao
    abstract fun careDao(): CareDao
    abstract fun walkDao(): WalkDao
    abstract fun petDao(): PetDao
    abstract fun localMediaDao(): LocalMediaDao
    abstract fun appSettingsDao(): AppSettingsDao
    abstract fun onboardingStateDao(): OnboardingStateDao

    companion object {
        const val DATABASE_NAME = "pawlife.db"
        const val DATABASE_VERSION = 3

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
