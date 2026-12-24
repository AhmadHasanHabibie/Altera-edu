package altera.edu.app.core.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `tryout_packages` (
                `packageId` TEXT NOT NULL,
                `subtestCode` TEXT NOT NULL,
                `packageDate` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `targetQuestionCount` INTEGER NOT NULL,
                `generatedQuestionCount` INTEGER NOT NULL,
                `batchSize` INTEGER NOT NULL,
                `batchCount` INTEGER NOT NULL,
                `sourceMaterialIdsJson` TEXT NOT NULL,
                `lastError` TEXT,
                `createdAtEpochMs` INTEGER NOT NULL,
                `updatedAtEpochMs` INTEGER NOT NULL,
                `completedAtEpochMs` INTEGER,
                PRIMARY KEY(`packageId`)
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tryout_packages_subtestCode_packageDate` ON `tryout_packages` (`subtestCode`, `packageDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tryout_packages_packageDate` ON `tryout_packages` (`packageDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tryout_packages_status` ON `tryout_packages` (`status`)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `tryout_questions` (
                `questionId` TEXT NOT NULL,
                `packageId` TEXT NOT NULL,
                `subtestCode` TEXT NOT NULL,
                `batchIndex` INTEGER NOT NULL,
                `numberInSubtest` INTEGER NOT NULL,
                `examOrder` INTEGER NOT NULL,
                `questionType` TEXT NOT NULL,
                `stimulus` TEXT NOT NULL,
                `questionText` TEXT NOT NULL,
                `optionsJson` TEXT NOT NULL,
                `statementsJson` TEXT NOT NULL,
                `correctAnswersJson` TEXT NOT NULL,
                `explanation` TEXT NOT NULL,
                `difficultyLabel` TEXT NOT NULL,
                `difficultyB` REAL NOT NULL,
                `discriminationA` REAL NOT NULL,
                `sourceMaterialIdsJson` TEXT NOT NULL,
                `createdAtEpochMs` INTEGER NOT NULL,
                PRIMARY KEY(`questionId`)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tryout_questions_packageId` ON `tryout_questions` (`packageId`)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tryout_questions_packageId_numberInSubtest` ON `tryout_questions` (`packageId`, `numberInSubtest`)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tryout_questions_packageId_examOrder` ON `tryout_questions` (`packageId`, `examOrder`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tryout_questions_subtestCode` ON `tryout_questions` (`subtestCode`)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `tryout_sessions` (
                `sessionId` TEXT NOT NULL,
                `sessionDate` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `startedAtEpochMs` INTEGER NOT NULL,
                `deadlineAtEpochMs` INTEGER NOT NULL,
                `completedAtEpochMs` INTEGER,
                `durationSeconds` INTEGER NOT NULL,
                `currentQuestionIndex` INTEGER NOT NULL,
                `violationCount` INTEGER NOT NULL,
                `completionReason` TEXT,
                `resultJson` TEXT,
                `totalEstimatedScore` INTEGER,
                `updatedAtEpochMs` INTEGER NOT NULL,
                PRIMARY KEY(`sessionId`)
            )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tryout_sessions_sessionDate` ON `tryout_sessions` (`sessionDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tryout_sessions_status` ON `tryout_sessions` (`status`)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `tryout_answers` (
                `sessionId` TEXT NOT NULL,
                `questionId` TEXT NOT NULL,
                `selectedAnswer` TEXT NOT NULL,
                `answeredAtEpochMs` INTEGER NOT NULL,
                PRIMARY KEY(`sessionId`, `questionId`)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tryout_answers_sessionId` ON `tryout_answers` (`sessionId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tryout_answers_questionId` ON `tryout_answers` (`questionId`)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `tryout_violations` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `sessionId` TEXT NOT NULL,
                `violationType` TEXT NOT NULL,
                `detail` TEXT NOT NULL,
                `occurredAtEpochMs` INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tryout_violations_sessionId` ON `tryout_violations` (`sessionId`)")
    }
}
