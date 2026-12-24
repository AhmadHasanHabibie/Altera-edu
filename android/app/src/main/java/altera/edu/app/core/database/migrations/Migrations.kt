package altera.edu.app.core.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `summaries` (
                `id` TEXT NOT NULL,
                `documentId` TEXT NOT NULL,
                `mode` TEXT NOT NULL,
                `contentJson` TEXT NOT NULL,
                `providerUsed` TEXT,
                `model` TEXT,
                `warnings` TEXT,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_summaries_documentId` ON `summaries` (`documentId`)"
        )
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `question_sets` (
                `id` TEXT NOT NULL,
                `documentId` TEXT NOT NULL,
                `difficulty` TEXT NOT NULL,
                `configJson` TEXT NOT NULL,
                `providerUsed` TEXT,
                `model` TEXT,
                `warnings` TEXT,
                `createdAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_question_sets_documentId` ON `question_sets` (`documentId`)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `questions` (
                `id` TEXT NOT NULL,
                `questionSetId` TEXT NOT NULL,
                `type` TEXT NOT NULL,
                `questionText` TEXT NOT NULL,
                `optionsJson` TEXT NOT NULL,
                `answer` TEXT NOT NULL,
                `explanation` TEXT NOT NULL,
                `sourceRefsJson` TEXT NOT NULL,
                `orderIndex` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_questions_questionSetId` ON `questions` (`questionSetId`)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `flashcard_decks` (
                `id` TEXT NOT NULL,
                `documentId` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `providerUsed` TEXT,
                `model` TEXT,
                `warnings` TEXT,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_flashcard_decks_documentId` ON `flashcard_decks` (`documentId`)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `flashcards` (
                `id` TEXT NOT NULL,
                `deckId` TEXT NOT NULL,
                `front` TEXT NOT NULL,
                `back` TEXT NOT NULL,
                `sourceRefsJson` TEXT NOT NULL,
                `orderIndex` INTEGER NOT NULL,
                `intervalDays` REAL NOT NULL,
                `ease` REAL NOT NULL,
                `repetitions` INTEGER NOT NULL,
                `dueAt` INTEGER NOT NULL,
                `lastGrade` TEXT,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_flashcards_deckId` ON `flashcards` (`deckId`)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `chat_sessions` (
                `id` TEXT NOT NULL,
                `documentId` TEXT,
                `title` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_sessions_documentId` ON `chat_sessions` (`documentId`)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `chat_messages` (
                `id` TEXT NOT NULL,
                `sessionId` TEXT NOT NULL,
                `role` TEXT NOT NULL,
                `content` TEXT NOT NULL,
                `citationsJson` TEXT NOT NULL,
                `sourceMode` TEXT,
                `providerUsed` TEXT,
                `model` TEXT,
                `createdAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_messages_sessionId` ON `chat_messages` (`sessionId`)")
    }
}
