package com.focusly.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<UserEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    @Update
    suspend fun update(user: UserEntity)

    @Query("UPDATE users SET totalXp = totalXp + :delta WHERE id = :userId")
    suspend fun addXp(userId: Long, delta: Int)

    @Query("UPDATE users SET plantTheme = :theme WHERE id = :userId")
    suspend fun updatePlantTheme(userId: Long, theme: String)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteById(userId: Long)
}

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects ORDER BY name ASC")
    fun observeAll(): Flow<List<SubjectEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(subject: SubjectEntity): Long

    @Update
    suspend fun update(subject: SubjectEntity)

    @Delete
    suspend fun delete(subject: SubjectEntity)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, priorityLevel DESC, dueDateMillis ASC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE dueDateMillis BETWEEN :start AND :end ORDER BY isCompleted ASC, priorityLevel DESC")
    fun observeBetween(start: Long, end: Long): Flow<List<TaskEntity>>

    @Insert
    suspend fun insert(task: TaskEntity): Long

    @Insert
    suspend fun insertAll(tasks: List<TaskEntity>)

    @Update
    suspend fun update(task: TaskEntity)

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("DELETE FROM tasks")
    suspend fun clearAll()
}

@Dao
interface StudySessionDao {
    @Query("SELECT * FROM study_sessions ORDER BY completedAtMillis DESC")
    fun observeAll(): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions WHERE completedAtMillis >= :since ORDER BY completedAtMillis DESC")
    fun observeSince(since: Long): Flow<List<StudySessionEntity>>

    @Insert
    suspend fun insert(session: StudySessionEntity): Long

    @Query("SELECT COUNT(*) FROM study_sessions WHERE phaseType = 'FOCUS'")
    suspend fun countFocusSessions(): Int

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM study_sessions WHERE phaseType = 'FOCUS'")
    suspend fun totalFocusMinutes(): Int

    @Query("SELECT EXISTS(SELECT 1 FROM study_sessions WHERE wasEarlyBird = 1)")
    suspend fun hasEarlyBird(): Boolean
}

@Dao
interface FlashcardDao {
    @Query("SELECT * FROM flashcard_decks ORDER BY lastOpenedMillis DESC")
    fun observeDecks(): Flow<List<FlashcardDeckEntity>>

    @Query("SELECT * FROM flashcards WHERE deckId = :deckId ORDER BY id ASC")
    fun observeCardsInDeck(deckId: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards ORDER BY nextReviewAtMillis ASC")
    fun observeAllCards(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE nextReviewAtMillis <= :nowMillis ORDER BY nextReviewAtMillis ASC")
    fun observeDueCards(nowMillis: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE question LIKE '%' || :query || '%' OR answer LIKE '%' || :query || '%' OR subject LIKE '%' || :query || '%'")
    suspend fun search(query: String): List<FlashcardEntity>

    @Query("SELECT COALESCE(SUM(totalReviews), 0) FROM flashcards")
    suspend fun totalReviewCount(): Int

    @Insert
    suspend fun insertDeck(deck: FlashcardDeckEntity): Long

    @Update
    suspend fun updateDeck(deck: FlashcardDeckEntity)

    @Delete
    suspend fun deleteDeck(deck: FlashcardDeckEntity)

    @Insert
    suspend fun insertCard(card: FlashcardEntity): Long

    @Insert
    suspend fun insertCards(cards: List<FlashcardEntity>)

    @Update
    suspend fun updateCard(card: FlashcardEntity)

    @Delete
    suspend fun deleteCard(card: FlashcardEntity)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAtMillis DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' OR tagsCsv LIKE '%' || :query || '%' OR subject LIKE '%' || :query || '%'")
    suspend fun search(query: String): List<NoteEntity>

    @Query("SELECT COUNT(*) FROM notes")
    suspend fun countNotes(): Int

    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Delete
    suspend fun delete(note: NoteEntity)
}

@Dao
interface QuizDao {
    @Query("SELECT * FROM quizzes ORDER BY createdAtMillis DESC")
    fun observeQuizzes(): Flow<List<QuizEntity>>

    @Query("SELECT * FROM quiz_results ORDER BY completedAtMillis DESC")
    fun observeResults(): Flow<List<QuizResultEntity>>

    @Query("SELECT COUNT(*) FROM quiz_results")
    suspend fun countResults(): Int

    @Insert
    suspend fun insertQuiz(quiz: QuizEntity): Long

    @Delete
    suspend fun deleteQuiz(quiz: QuizEntity)

    @Insert
    suspend fun insertResult(result: QuizResultEntity): Long
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements")
    fun observeAll(): Flow<List<AchievementEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun unlock(achievement: AchievementEntity)
}

@Dao
interface AiChatDao {
    @Query("SELECT * FROM ai_conversations ORDER BY updatedAtMillis DESC")
    fun observeConversations(): Flow<List<AiConversationEntity>>

    @Query("SELECT * FROM ai_messages WHERE conversationId = :convId ORDER BY createdAtMillis ASC")
    fun observeMessages(convId: Long): Flow<List<AiMessageEntity>>

    @Insert
    suspend fun insertConversation(conv: AiConversationEntity): Long

    @Update
    suspend fun updateConversation(conv: AiConversationEntity)

    @Delete
    suspend fun deleteConversation(conv: AiConversationEntity)

    @Insert
    suspend fun insertMessage(msg: AiMessageEntity): Long

    @Query("DELETE FROM ai_messages WHERE conversationId = :convId")
    suspend fun clearMessages(convId: Long)
}

@Dao
interface ExamDao {
    @Query("SELECT * FROM exams ORDER BY examDateMillis ASC")
    fun observeExams(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM syllabus_chapters WHERE examId = :examId ORDER BY id ASC")
    fun observeChapters(examId: Long): Flow<List<SyllabusChapterEntity>>

    @Query("SELECT * FROM syllabus_chapters")
    fun observeAllChapters(): Flow<List<SyllabusChapterEntity>>

    @Insert
    suspend fun insertExam(exam: ExamEntity): Long

    @Delete
    suspend fun deleteExam(exam: ExamEntity)

    @Insert
    suspend fun insertChapter(chapter: SyllabusChapterEntity): Long

    @Update
    suspend fun updateChapter(chapter: SyllabusChapterEntity)

    @Delete
    suspend fun deleteChapter(chapter: SyllabusChapterEntity)
}

@Dao
interface MusicDao {
    @Query("SELECT * FROM music_tracks ORDER BY isFavorite DESC, title ASC")
    fun observeTracks(): Flow<List<MusicTrackEntity>>

    @Query("SELECT * FROM music_tracks WHERE lastPlayedMillis > 0 ORDER BY lastPlayedMillis DESC LIMIT 12")
    fun observeRecentlyPlayed(): Flow<List<MusicTrackEntity>>

    @Query("SELECT * FROM music_playlists ORDER BY createdAtMillis DESC")
    fun observePlaylists(): Flow<List<MusicPlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(track: MusicTrackEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTracks(tracks: List<MusicTrackEntity>)

    @Query("UPDATE music_tracks SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE music_tracks SET lastPlayedMillis = :ts WHERE id = :id")
    suspend fun markPlayed(id: String, ts: Long)

    @Delete
    suspend fun deleteTrack(track: MusicTrackEntity)

    @Insert
    suspend fun insertPlaylist(playlist: MusicPlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(playlist: MusicPlaylistEntity)

    @Delete
    suspend fun deletePlaylist(playlist: MusicPlaylistEntity)
}

@Dao
interface StudyPlanDao {
    @Query("SELECT * FROM study_plans ORDER BY createdAtMillis DESC")
    fun observePlans(): Flow<List<StudyPlanEntity>>

    @Insert
    suspend fun insert(plan: StudyPlanEntity): Long

    @Delete
    suspend fun delete(plan: StudyPlanEntity)
}
