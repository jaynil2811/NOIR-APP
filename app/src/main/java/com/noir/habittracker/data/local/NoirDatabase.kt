package com.noir.habittracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.noir.habittracker.data.local.dao.HabitCompletionDao
import com.noir.habittracker.data.local.dao.HabitDao
import com.noir.habittracker.data.local.dao.QuickNoteDao
import com.noir.habittracker.data.local.dao.RunSessionDao
import com.noir.habittracker.data.local.entity.HabitCompletionEntity
import com.noir.habittracker.data.local.entity.HabitEntity
import com.noir.habittracker.data.local.entity.QuickNoteEntity
import com.noir.habittracker.data.local.entity.RunSessionEntity

@Database(
    entities = [
        HabitEntity::class,
        HabitCompletionEntity::class,
        QuickNoteEntity::class,
        RunSessionEntity::class
    ],
    version = 6,
    exportSchema = true
)
abstract class NoirDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun completionDao(): HabitCompletionDao
    abstract fun noteDao(): QuickNoteDao
    abstract fun runDao(): RunSessionDao

    companion object {
        const val DATABASE_NAME = "noir_habits.db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN emoji TEXT")
                db.execSQL("ALTER TABLE habits ADD COLUMN note TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN endDateEpochDay INTEGER")
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `runs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `mode` TEXT NOT NULL,
                        `startedAtMillis` INTEGER NOT NULL,
                        `durationSeconds` INTEGER NOT NULL,
                        `distanceMeters` REAL NOT NULL,
                        `caloriesKcal` INTEGER NOT NULL,
                        `steps` INTEGER NOT NULL,
                        `avgPaceSecPerKm` INTEGER NOT NULL,
                        `routeJson` TEXT NOT NULL,
                        `note` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN dailyTargetCount INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE habit_completions ADD COLUMN count INTEGER NOT NULL DEFAULT 1")
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6
        )

        fun build(context: Context): NoirDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                NoirDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(*ALL_MIGRATIONS)
                .build()
    }
}
