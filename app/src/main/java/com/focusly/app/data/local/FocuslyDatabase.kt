package com.focusly.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserEntity::class,
        SubjectEntity::class,
        TaskEntity::class,
        StudySessionEntity::class,
        FlashcardDeckEntity::class,
        FlashcardEntity::class,
        NoteEntity::class,
        QuizEntity::class,
        QuizResultEntity::class,
        AchievementEntity::class,
        AiConversationEntity::class,
        AiMessageEntity::class,
        ExamEntity::class,
        SyllabusChapterEntity::class,
        MusicTrackEntity::class,
        MusicPlaylistEntity::class,
        StudyPlanEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class FocuslyDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun subjectDao(): SubjectDao
    abstract fun taskDao(): TaskDao
    abstract fun studySessionDao(): StudySessionDao
    abstract fun flashcardDao(): FlashcardDao
    abstract fun noteDao(): NoteDao
    abstract fun quizDao(): QuizDao
    abstract fun achievementDao(): AchievementDao
    abstract fun aiChatDao(): AiChatDao
    abstract fun examDao(): ExamDao
    abstract fun musicDao(): MusicDao
    abstract fun studyPlanDao(): StudyPlanDao

    companion object {
        private const val DB_NAME = "focusly.db"

        // Scaffolded migration example for future schema upgrades (preserves student data safely)
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Reserved for v2 schema additions
            }
        }

        @Volatile
        private var INSTANCE: FocuslyDatabase? = null

        fun getInstance(context: Context): FocuslyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FocuslyDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
