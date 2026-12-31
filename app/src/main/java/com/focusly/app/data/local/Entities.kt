package com.focusly.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users", indices = [Index(value = ["email"], unique = true)])
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val email: String,
    val passwordHash: String,
    val passwordSalt: String,
    val academicLevel: String = "High School",
    val subjectsCsv: String = "",
    val studyGoals: String = "",
    val preferredLanguage: String = "English",
    val dailyTargetMinutes: Int = 120,
    val isGuest: Boolean = false,
    val totalXp: Int = 0,
    val plantTheme: String = "LAVENDER",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "subjects", indices = [Index(value = ["name"], unique = true)])
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: String = "#7950D8",
    val isWeak: Boolean = false
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val title: String,
    val estimatedMinutes: Int = 30,
    val priorityLevel: Int = 2,
    val isCompleted: Boolean = false,
    val dueDateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val sessionTitle: String,
    val phaseType: String = "FOCUS",
    val durationMinutes: Int,
    val completedAtMillis: Long = System.currentTimeMillis(),
    val wasEarlyBird: Boolean = false,
    val idleSeconds: Int = 0
)

@Entity(tableName = "flashcard_decks")
data class FlashcardDeckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String,
    val description: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val lastOpenedMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "flashcards",
    foreignKeys = [
        ForeignKey(
            entity = FlashcardDeckEntity::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("deckId")]
)
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckId: Long,
    val question: String,
    val answer: String,
    val explanation: String = "",
    val subject: String = "",
    val difficulty: String = "Medium",
    val isBookmarked: Boolean = false,
    val repetitions: Int = 0,
    val intervalDays: Int = 0,
    val easeFactor: Float = 2.5f,
    val nextReviewAtMillis: Long = 0L,
    val status: String = "NEW", // NEW, LEARNING, REVIEW, MASTERED
    val totalReviews: Int = 0
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val subject: String = "General",
    val folder: String = "Default",
    val tagsCsv: String = "",
    val isPinned: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "quizzes")
data class QuizEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String,
    val questionsJson: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "quiz_results")
data class QuizResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quizId: Long,
    val quizTitle: String,
    val subject: String,
    val score: Int,
    val totalQuestions: Int,
    val percentage: Int,
    val timeSpentSeconds: Int,
    val weakSubjectsCsv: String = "",
    val completedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val unlockedAtMillis: Long
)

@Entity(tableName = "ai_conversations")
data class AiConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val modeId: String = "TUTOR",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ai_messages",
    foreignKeys = [
        ForeignKey(
            entity = AiConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("conversationId")]
)
data class AiMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val role: String, // user, assistant
    val content: String,
    val attachmentName: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val subject: String,
    val examDateMillis: Long,
    val targetGrade: String = ""
)

@Entity(
    tableName = "syllabus_chapters",
    foreignKeys = [
        ForeignKey(
            entity = ExamEntity::class,
            parentColumns = ["id"],
            childColumns = ["examId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("examId")]
)
data class SyllabusChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val title: String,
    val isCompleted: Boolean = false
)

@Entity(tableName = "music_tracks")
data class MusicTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val category: String,
    val durationSeconds: Int,
    val streamUrl: String,
    val localFilePath: String? = null,
    val artworkUrl: String? = null,
    val isFavorite: Boolean = false,
    val isAmbientSynth: Boolean = false,
    val lastPlayedMillis: Long = 0L
)

@Entity(tableName = "music_playlists")
data class MusicPlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val trackIdsCsv: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_plans")
data class StudyPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val subjectsCsv: String,
    val weakSubjectsCsv: String,
    val dailyHours: Float,
    val examDateMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)
