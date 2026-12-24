package altera.edu.app.core.database

import android.content.Context
import androidx.room.Room
import altera.edu.app.core.database.migrations.MIGRATION_2_3
import altera.edu.app.core.database.migrations.MIGRATION_3_4
import altera.edu.app.core.database.migrations.MIGRATION_4_5
import altera.edu.app.core.database.migrations.MIGRATION_5_6
import altera.edu.app.core.database.migrations.MIGRATION_6_7
import altera.edu.app.core.database.migrations.MIGRATION_7_8
import altera.edu.app.core.database.migrations.MIGRATION_8_9
import altera.edu.app.core.database.migrations.MIGRATION_9_10
import altera.edu.app.core.database.migrations.MIGRATION_10_11
import altera.edu.app.core.database.migrations.MIGRATION_11_12
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AlteraDatabase =
        Room.databaseBuilder(context, AlteraDatabase::class.java, "altera.db")
            .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12)
            .build()

    @Provides fun provideSubjectDao(db: AlteraDatabase) = db.subjectDao()
    @Provides fun provideFolderDao(db: AlteraDatabase) = db.folderDao()
    @Provides fun provideDocumentDao(db: AlteraDatabase) = db.documentDao()
    @Provides fun provideDocumentContentDao(db: AlteraDatabase) = db.documentContentDao()
    @Provides fun provideSummaryDao(db: AlteraDatabase) = db.summaryDao()
    @Provides fun provideQuestionSetDao(db: AlteraDatabase) = db.questionSetDao()
    @Provides fun provideQuestionDao(db: AlteraDatabase) = db.questionDao()
    @Provides fun provideFlashcardDeckDao(db: AlteraDatabase) = db.flashcardDeckDao()
    @Provides fun provideFlashcardDao(db: AlteraDatabase) = db.flashcardDao()
    @Provides fun provideChatSessionDao(db: AlteraDatabase) = db.chatSessionDao()
    @Provides fun provideChatMessageDao(db: AlteraDatabase) = db.chatMessageDao()
    @Provides fun provideStudyTaskDao(db: AlteraDatabase) = db.studyTaskDao()
    @Provides fun provideLearningDao(db: AlteraDatabase) = db.learningDao()
    @Provides fun provideDailyMaterialDao(db: AlteraDatabase) = db.dailyMaterialDao()
    @Provides fun provideDailyAdditionalMaterialDao(db: AlteraDatabase) = db.dailyAdditionalMaterialDao()
    @Provides fun provideDailyTopicHistoryDao(db: AlteraDatabase) = db.dailyTopicHistoryDao()
    @Provides fun provideDailyGenerationStateDao(db: AlteraDatabase) = db.dailyGenerationStateDao()
    @Provides fun provideHabitPackageDao(db: AlteraDatabase) = db.habitPackageDao()
    @Provides fun provideHabitQuestionDao(db: AlteraDatabase) = db.habitQuestionDao()
    @Provides fun provideHabitAnswerDao(db: AlteraDatabase) = db.habitAnswerDao()
    @Provides fun provideHabitDailyCompletionDao(db: AlteraDatabase) = db.habitDailyCompletionDao()
    @Provides fun provideHabitStreakDao(db: AlteraDatabase) = db.habitStreakDao()
    @Provides fun provideTryoutPackageDao(db: AlteraDatabase) = db.tryoutPackageDao()
    @Provides fun provideTryoutQuestionDao(db: AlteraDatabase) = db.tryoutQuestionDao()
    @Provides fun provideTryoutSessionDao(db: AlteraDatabase) = db.tryoutSessionDao()
    @Provides fun provideTryoutAnswerDao(db: AlteraDatabase) = db.tryoutAnswerDao()
    @Provides fun provideTryoutViolationDao(db: AlteraDatabase) = db.tryoutViolationDao()
}






