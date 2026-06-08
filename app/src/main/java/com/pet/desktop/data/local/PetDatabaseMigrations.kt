package com.pet.desktop.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `episodic_memory` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `timestamp` INTEGER NOT NULL,
                `dayIndex` INTEGER NOT NULL,
                `description` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `importance` REAL NOT NULL,
                `emotionalIntensity` REAL NOT NULL,
                `valence` REAL NOT NULL,
                `dominantEmotion` TEXT,
                `tags` TEXT NOT NULL,
                `accessCount` INTEGER NOT NULL,
                `lastAccessTime` INTEGER NOT NULL,
                `decayFactor` REAL NOT NULL,
                `isConsolidated` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_episodic_memory_timestamp` ON `episodic_memory` (`timestamp`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_episodic_memory_importance` ON `episodic_memory` (`importance`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_episodic_memory_category` ON `episodic_memory` (`category`)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `semantic_memory` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `category` TEXT NOT NULL,
                `subject` TEXT NOT NULL,
                `fact` TEXT NOT NULL,
                `confidence` REAL NOT NULL,
                `sourceEpisodeIds` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `lastValidated` INTEGER NOT NULL,
                `contradicted` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_semantic_memory_category` ON `semantic_memory` (`category`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_semantic_memory_confidence` ON `semantic_memory` (`confidence`)")
    }
}
