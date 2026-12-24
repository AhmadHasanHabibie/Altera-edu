package altera.edu.app.core.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `study_tasks` (
                `id` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `detail` TEXT NOT NULL,
                `dueDate` INTEGER,
                `subtest` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `timerDurationMs` INTEGER NOT NULL,
                `elapsedMs` INTEGER NOT NULL,
                `runningSince` INTEGER,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_tasks_status` ON `study_tasks` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_tasks_dueDate` ON `study_tasks` (`dueDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_tasks_updatedAt` ON `study_tasks` (`updatedAt`)")
    }
}
