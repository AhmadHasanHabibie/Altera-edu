package altera.edu.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import altera.edu.app.core.database.dao.DocumentContentDao
import altera.edu.app.core.database.dao.DocumentDao
import altera.edu.app.core.database.dao.FolderDao
import altera.edu.app.core.database.dao.ChatMessageDao
import altera.edu.app.core.database.dao.ChatSessionDao
import altera.edu.app.core.database.dao.FlashcardDao
import altera.edu.app.core.database.dao.FlashcardDeckDao
import altera.edu.app.core.database.dao.QuestionDao
import altera.edu.app.core.database.dao.QuestionSetDao
import altera.edu.app.core.database.dao.StudyTaskDao
import altera.edu.app.core.database.dao.SubjectDao
import altera.edu.app.core.database.dao.SummaryDao
import altera.edu.app.core.database.dao.LearningDao
import altera.edu.app.feature.dailylearning.data.DailyAdditionalMaterialDao
import altera.edu.app.feature.dailylearning.data.DailyGenerationStateDao
import altera.edu.app.feature.dailylearning.data.DailyMaterialDao
import altera.edu.app.feature.dailylearning.data.DailyTopicHistoryDao
import altera.edu.app.feature.habits.data.HabitAnswerDao
import altera.edu.app.feature.habits.data.HabitDailyCompletionDao
import altera.edu.app.feature.habits.data.HabitPackageDao
import altera.edu.app.feature.habits.data.HabitQuestionDao
import altera.edu.app.feature.habits.data.HabitStreakDao
import altera.edu.app.feature.tryout.data.TryoutAnswerDao
import altera.edu.app.feature.tryout.data.TryoutAnswerEntity
import altera.edu.app.feature.tryout.data.TryoutPackageDao
import altera.edu.app.feature.tryout.data.TryoutPackageEntity
import altera.edu.app.feature.tryout.data.TryoutQuestionDao
import altera.edu.app.feature.tryout.data.TryoutQuestionEntity
import altera.edu.app.feature.tryout.data.TryoutSessionDao
import altera.edu.app.feature.tryout.data.TryoutSessionEntity
import altera.edu.app.feature.tryout.data.TryoutViolationDao
import altera.edu.app.feature.tryout.data.TryoutViolationEntity
import altera.edu.app.core.database.entity.DocumentContentEntity
import altera.edu.app.core.database.entity.DocumentEntity
import altera.edu.app.core.database.entity.FolderEntity
import altera.edu.app.core.database.entity.ChatMessageEntity
import altera.edu.app.core.database.entity.ChatSessionEntity
import altera.edu.app.core.database.entity.FlashcardDeckEntity
import altera.edu.app.core.database.entity.FlashcardEntity
import altera.edu.app.core.database.entity.QuestionEntity
import altera.edu.app.core.database.entity.QuestionSetEntity
import altera.edu.app.core.database.entity.StudyTaskEntity
import altera.edu.app.core.database.entity.SubjectEntity
import altera.edu.app.core.database.entity.SummaryEntity
import altera.edu.app.core.database.entity.DailyLearningPackageEntity
import altera.edu.app.core.database.entity.DailySubjectContentEntity
import altera.edu.app.core.database.entity.LearningQuestionEntity
import altera.edu.app.core.database.entity.LearningProgressEntity
import altera.edu.app.core.database.entity.LearningHistoryEntity
import altera.edu.app.feature.dailylearning.data.DailyAdditionalMaterialEntity
import altera.edu.app.feature.dailylearning.data.DailyGenerationStateEntity
import altera.edu.app.feature.dailylearning.data.DailyMaterialEntity
import altera.edu.app.feature.dailylearning.data.DailyTopicHistoryEntity
import altera.edu.app.feature.habits.data.HabitAnswerEntity
import altera.edu.app.feature.habits.data.HabitDailyCompletionEntity
import altera.edu.app.feature.habits.data.HabitPackageEntity
import altera.edu.app.feature.habits.data.HabitQuestionEntity
import altera.edu.app.feature.habits.data.HabitStreakStatsEntity

@Database(
    entities = [
        SubjectEntity::class, FolderEntity::class, DocumentEntity::class, DocumentContentEntity::class, SummaryEntity::class, QuestionSetEntity::class, QuestionEntity::class, FlashcardDeckEntity::class, FlashcardEntity::class, ChatSessionEntity::class, ChatMessageEntity::class, StudyTaskEntity::class,
        DailyLearningPackageEntity::class, DailySubjectContentEntity::class, LearningQuestionEntity::class, LearningProgressEntity::class, LearningHistoryEntity::class,
        DailyMaterialEntity::class, DailyAdditionalMaterialEntity::class, DailyTopicHistoryEntity::class, DailyGenerationStateEntity::class,
        HabitPackageEntity::class, HabitQuestionEntity::class, HabitAnswerEntity::class, HabitDailyCompletionEntity::class, HabitStreakStatsEntity::class,
        TryoutPackageEntity::class, TryoutQuestionEntity::class, TryoutSessionEntity::class, TryoutAnswerEntity::class, TryoutViolationEntity::class
    ],
    version = 12,
    exportSchema = false
)
abstract class AlteraDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun folderDao(): FolderDao
    abstract fun documentDao(): DocumentDao
    abstract fun documentContentDao(): DocumentContentDao
    abstract fun summaryDao(): SummaryDao
    abstract fun questionSetDao(): QuestionSetDao
    abstract fun questionDao(): QuestionDao
    abstract fun flashcardDeckDao(): FlashcardDeckDao
    abstract fun flashcardDao(): FlashcardDao
    abstract fun chatSessionDao(): ChatSessionDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun studyTaskDao(): StudyTaskDao
    abstract fun learningDao(): LearningDao
    abstract fun dailyMaterialDao(): DailyMaterialDao
    abstract fun dailyAdditionalMaterialDao(): DailyAdditionalMaterialDao
    abstract fun dailyTopicHistoryDao(): DailyTopicHistoryDao
    abstract fun dailyGenerationStateDao(): DailyGenerationStateDao
    abstract fun habitPackageDao(): HabitPackageDao
    abstract fun habitQuestionDao(): HabitQuestionDao
    abstract fun habitAnswerDao(): HabitAnswerDao
    abstract fun habitDailyCompletionDao(): HabitDailyCompletionDao
    abstract fun habitStreakDao(): HabitStreakDao
    abstract fun tryoutPackageDao(): TryoutPackageDao
    abstract fun tryoutQuestionDao(): TryoutQuestionDao
    abstract fun tryoutSessionDao(): TryoutSessionDao
    abstract fun tryoutAnswerDao(): TryoutAnswerDao
    abstract fun tryoutViolationDao(): TryoutViolationDao
}





