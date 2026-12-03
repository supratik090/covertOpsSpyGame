package com.spygame.compose.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ScenarioEntity::class,
        GameSessionEntity::class,
        ClueEntity::class,
        PlayerScoreEntity::class,
        UserEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class ShadowProtocolDatabase : RoomDatabase() {
    abstract fun scenarioDao(): ScenarioDao
    abstract fun gameSessionDao(): GameSessionDao
    abstract fun clueDao(): ClueDao
    abstract fun playerScoreDao(): PlayerScoreDao
    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var INSTANCE: ShadowProtocolDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN score INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE users ADD COLUMN pendingScoreDelta INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE users ADD COLUMN globalRank INTEGER")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE game_sessions ADD COLUMN operatorId TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): ShadowProtocolDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ShadowProtocolDatabase::class.java,
                    "shadow_protocol.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
