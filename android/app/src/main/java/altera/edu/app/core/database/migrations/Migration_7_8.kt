package altera.edu.app.core.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `daily_learning_packages` (
                `packageId` TEXT NOT NULL,
                `packageDate` TEXT NOT NULL,
                `generatedAt` INTEGER NOT NULL,
                `modelId` TEXT,
                `promptVersion` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                PRIMARY KEY(`packageId`)
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `daily_subject_contents` (
                `contentId` TEXT NOT NULL,
                `packageId` TEXT NOT NULL,
                `subjectId` TEXT NOT NULL,
                `subjectName` TEXT NOT NULL,
                `fundamentalJson` TEXT NOT NULL,
                `accelerationJson` TEXT NOT NULL,
                `generationStatus` TEXT NOT NULL,
                `generatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`contentId`)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_subject_contents_packageId` ON `daily_subject_contents` (`packageId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_subject_contents_subjectId` ON `daily_subject_contents` (`subjectId`)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_subject_contents_packageId_subjectId` ON `daily_subject_contents` (`packageId`, `subjectId`)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `learning_questions` (
                `questionId` TEXT NOT NULL,
                `contentId` TEXT NOT NULL,
                `subjectId` TEXT NOT NULL,
                `packageDate` TEXT NOT NULL,
                `number` INTEGER NOT NULL,
                `text` TEXT NOT NULL,
                `optionsJson` TEXT NOT NULL,
                `correctIndex` INTEGER NOT NULL,
                `explanation` TEXT NOT NULL,
                `difficulty` TEXT NOT NULL,
                PRIMARY KEY(`questionId`)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_learning_questions_contentId` ON `learning_questions` (`contentId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_learning_questions_subjectId` ON `learning_questions` (`subjectId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_learning_questions_packageDate` ON `learning_questions` (`packageDate`)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `learning_progress` (
                `progressId` TEXT NOT NULL,
                `subjectId` TEXT NOT NULL,
                `packageDate` TEXT NOT NULL,
                `selectedMode` TEXT,
                `materialReadFundamental` INTEGER NOT NULL,
                `materialReadAcceleration` INTEGER NOT NULL,
                `answersJson` TEXT NOT NULL,
                `startedAt` INTEGER,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`progressId`)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_learning_progress_subjectId` ON `learning_progress` (`subjectId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_learning_progress_packageDate` ON `learning_progress` (`packageDate`)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `learning_history` (
                `historyId` TEXT NOT NULL,
                `subjectId` TEXT NOT NULL,
                `subjectName` TEXT NOT NULL,
                `packageDate` TEXT NOT NULL,
                `selectedMode` TEXT NOT NULL,
                `correctCount` INTEGER NOT NULL,
                `wrongCount` INTEGER NOT NULL,
                `unansweredCount` INTEGER NOT NULL,
                `score` INTEGER NOT NULL,
                `durationSeconds` INTEGER NOT NULL,
                `completedAt` INTEGER NOT NULL,
                `answersJson` TEXT NOT NULL,
                PRIMARY KEY(`historyId`)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_learning_history_subjectId` ON `learning_history` (`subjectId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_learning_history_packageDate` ON `learning_history` (`packageDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_learning_history_completedAt` ON `learning_history` (`completedAt`)")
    }
}
