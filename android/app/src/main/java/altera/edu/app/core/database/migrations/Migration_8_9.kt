package altera.edu.app.core.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `daily_materials` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `subtestId` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `topic` TEXT NOT NULL,
                `contentMarkdown` TEXT NOT NULL,
                `summary` TEXT NOT NULL,
                `learningObjectivesJson` TEXT NOT NULL,
                `createdAtEpochMs` INTEGER NOT NULL,
                `materialDate` TEXT NOT NULL,
                `generationStatus` TEXT NOT NULL,
                `modelUsed` TEXT,
                `estimatedReadingMinutes` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_materials_materialDate_subtestId` ON `daily_materials` (`materialDate`, `subtestId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_materials_subtestId` ON `daily_materials` (`subtestId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_materials_materialDate` ON `daily_materials` (`materialDate`)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `daily_additional_materials` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `parentMaterialId` INTEGER NOT NULL,
                `subtestId` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `contentMarkdown` TEXT NOT NULL,
                `createdAtEpochMs` INTEGER NOT NULL,
                `approvalStatus` TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_additional_materials_parentMaterialId` ON `daily_additional_materials` (`parentMaterialId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_additional_materials_subtestId` ON `daily_additional_materials` (`subtestId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_additional_materials_approvalStatus` ON `daily_additional_materials` (`approvalStatus`)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `daily_topic_history` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `subtestId` TEXT NOT NULL,
                `topic` TEXT NOT NULL,
                `materialDate` TEXT NOT NULL,
                `materialId` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_topic_history_subtestId_topic` ON `daily_topic_history` (`subtestId`, `topic`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_topic_history_subtestId` ON `daily_topic_history` (`subtestId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_topic_history_materialDate` ON `daily_topic_history` (`materialDate`)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `daily_generation_state` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `materialDate` TEXT NOT NULL,
                `subtestId` TEXT NOT NULL,
                `generationStatus` TEXT NOT NULL,
                `retryCount` INTEGER NOT NULL,
                `lastError` TEXT,
                `updatedAtEpochMs` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_generation_state_materialDate_subtestId` ON `daily_generation_state` (`materialDate`, `subtestId`)")
    }
}
