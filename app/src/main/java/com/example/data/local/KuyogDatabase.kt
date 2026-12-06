package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LocalUserEntity::class,
        MoodCheckInEntity::class,
        ChatMessageEntity::class,
        PlaceBookmarkEntity::class,
        CachedOverpassEntity::class,
        WorkoutLogEntity::class,
        ScanHistoryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class KuyogDatabase : RoomDatabase() {
    abstract fun kuyogDao(): KuyogDao

    companion object {
        @Volatile
        private var INSTANCE: KuyogDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workout_logs ADD COLUMN typedRequest TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE workout_logs ADD COLUMN exerciseName TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN sessionId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE chat_messages ADD COLUMN sourcesJson TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS study_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        ownerUserId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_sessions_ownerUserId_updatedAt ON study_sessions(ownerUserId, updatedAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_chat_messages_ownerUserId_scope_sessionId ON chat_messages(ownerUserId, scope, sessionId)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS study_sessions")
                db.execSQL("DROP TABLE IF EXISTS study_deck_cards")
                db.execSQL("DROP TABLE IF EXISTS assignments")
                db.execSQL("DROP TABLE IF EXISTS exam_sprints")
            }
        }

        fun getInstance(context: Context): KuyogDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KuyogDatabase::class.java,
                    "kuyoglive.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
