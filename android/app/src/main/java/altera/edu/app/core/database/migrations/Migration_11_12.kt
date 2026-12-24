package altera.edu.app.core.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `tryout_questions` ADD COLUMN `parameterSource` TEXT NOT NULL DEFAULT 'SIMULATED_PROVISIONAL'")
        db.execSQL("UPDATE OR IGNORE `tryout_questions` SET `subtestCode` = 'LBI' WHERE `subtestCode` = 'LIP'")
        db.execSQL("UPDATE OR IGNORE `tryout_packages` SET `subtestCode` = 'LBI' WHERE `subtestCode` = 'LIP'")
    }
}
