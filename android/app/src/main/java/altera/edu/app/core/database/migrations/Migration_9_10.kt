package altera.edu.app.core.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `habit_packages` (
                `packageId` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `packageDate` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `createdAtEpochMs` INTEGER NOT NULL,
                `sourceMaterialIdsJson` TEXT NOT NULL,
                `startedAtEpochMs` INTEGER,
                `deadlineAtEpochMs` INTEGER,
                `completedAtEpochMs` INTEGER,
                `finalScore` INTEGER,
                `correctCount` INTEGER NOT NULL,
                `wrongCount` INTEGER NOT NULL,
                `unansweredCount` INTEGER NOT NULL,
                `durationSeconds` INTEGER NOT NULL,
                PRIMARY KEY(`packageId`)
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_habit_packages_category_packageDate` ON `habit_packages` (`category`, `packageDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_packages_packageDate` ON `habit_packages` (`packageDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_packages_status` ON `habit_packages` (`status`)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `habit_questions` (
                `questionId` TEXT NOT NULL,
                `packageId` TEXT NOT NULL,
                `number` INTEGER NOT NULL,
                `questionText` TEXT NOT NULL,
                `optionA` TEXT NOT NULL,
                `optionB` TEXT NOT NULL,
                `optionC` TEXT NOT NULL,
                `optionD` TEXT NOT NULL,
                `optionE` TEXT NOT NULL,
                `correctAnswer` TEXT NOT NULL,
                `explanation` TEXT NOT NULL,
                `difficulty` TEXT NOT NULL,
                PRIMARY KEY(`questionId`)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_questions_packageId` ON `habit_questions` (`packageId`)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `habit_answers` (
                `packageId` TEXT NOT NULL,
                `questionId` TEXT NOT NULL,
                `selectedAnswer` TEXT NOT NULL,
                `answeredAtEpochMs` INTEGER NOT NULL,
                PRIMARY KEY(`packageId`, `questionId`)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_answers_packageId` ON `habit_answers` (`packageId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_answers_questionId` ON `habit_answers` (`questionId`)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `habit_daily_completions` (
                `completionDate` TEXT NOT NULL,
                `completedAtEpochMs` INTEGER NOT NULL,
                PRIMARY KEY(`completionDate`)
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `habit_streak_stats` (
                `id` INTEGER NOT NULL,
                `currentStreak` INTEGER NOT NULL,
                `bestStreak` INTEGER NOT NULL,
                `lastCompletedDate` TEXT,
                `updatedAtEpochMs` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
        """.trimIndent())
    }
}
