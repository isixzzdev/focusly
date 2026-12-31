package com.focusly.app.data.repository

import com.focusly.app.core.util.DateTimeUtils
import com.focusly.app.data.local.AchievementEntity
import com.focusly.app.data.local.ExamEntity
import com.focusly.app.data.local.FlashcardDeckEntity
import com.focusly.app.data.local.FlashcardEntity
import com.focusly.app.data.local.FocuslyDatabase
import com.focusly.app.data.local.NoteEntity
import com.focusly.app.data.local.QuizEntity
import com.focusly.app.data.local.QuizResultEntity
import com.focusly.app.data.local.StudyPlanEntity
import com.focusly.app.data.local.StudySessionEntity
import com.focusly.app.data.local.SubjectEntity
import com.focusly.app.data.local.SyllabusChapterEntity
import com.focusly.app.data.local.TaskEntity
import com.focusly.app.domain.engine.AchievementEngine
import com.focusly.app.domain.engine.AnalyticsEngine
import com.focusly.app.domain.engine.PlantEngine
import com.focusly.app.domain.engine.Sm2Scheduler
import com.focusly.app.domain.engine.Sm2State
import com.focusly.app.domain.model.ReviewRating
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalTime

class StudyRepository(
    private val db: FocuslyDatabase,
    private val authRepository: AuthRepository,
    private val json: Json
) {
    val subjects: Flow<List<SubjectEntity>> = db.subjectDao().observeAll()
    val tasks: Flow<List<TaskEntity>> = db.taskDao().observeAll()
    val sessions: Flow<List<StudySessionEntity>> = db.studySessionDao().observeAll()
    val decks: Flow<List<FlashcardDeckEntity>> = db.flashcardDao().observeDecks()
    val allCards: Flow<List<FlashcardEntity>> = db.flashcardDao().observeAllCards()
    val notes: Flow<List<NoteEntity>> = db.noteDao().observeAll()
    val quizzes: Flow<List<QuizEntity>> = db.quizDao().observeQuizzes()
    val quizResults: Flow<List<QuizResultEntity>> = db.quizDao().observeResults()
    val unlockedAchievements: Flow<List<AchievementEntity>> = db.achievementDao().observeAll()
    val exams: Flow<List<ExamEntity>> = db.examDao().observeExams()
    val allChapters: Flow<List<SyllabusChapterEntity>> = db.examDao().observeAllChapters()
    val studyPlans: Flow<List<StudyPlanEntity>> = db.studyPlanDao().observePlans()

    fun cardsInDeck(deckId: Long): Flow<List<FlashcardEntity>> = db.flashcardDao().observeCardsInDeck(deckId)
    fun chaptersForExam(examId: Long): Flow<List<SyllabusChapterEntity>> = db.examDao().observeChapters(examId)

    suspend fun ensureSubject(name: String, colorHex: String = "#7950D8", isWeak: Boolean = false) {
        if (name.isNotBlank()) db.subjectDao().insert(SubjectEntity(name = name.trim(), colorHex = colorHex, isWeak = isWeak))
    }

    suspend fun addTask(
        subject: String,
        title: String,
        estimatedMinutes: Int,
        priorityLevel: Int,
        dueDateMillis: Long = System.currentTimeMillis()
    ): Long {
        ensureSubject(subject)
        return db.taskDao().insert(
            TaskEntity(
                subject = subject.ifBlank { "General" },
                title = title.trim(),
                estimatedMinutes = estimatedMinutes.coerceIn(5, 360),
                priorityLevel = priorityLevel.coerceIn(1, 3),
                dueDateMillis = dueDateMillis
            )
        )
    }

    suspend fun toggleTask(task: TaskEntity) {
        val nextCompleted = !task.isCompleted
        db.taskDao().update(task.copy(isCompleted = nextCompleted))
        if (nextCompleted) {
            authRepository.addXp(PlantEngine.XP_TASK_COMPLETED)
            evaluateAndUnlockAchievements()
        }
    }

    suspend fun postponeTask(task: TaskEntity, days: Long = 1L) {
        db.taskDao().update(task.copy(dueDateMillis = task.dueDateMillis + days * 86_400_000L))
    }

    suspend fun updateTask(task: TaskEntity) = db.taskDao().update(task)
    suspend fun deleteTask(task: TaskEntity) = db.taskDao().delete(task)

    suspend fun addTasksBulk(tasks: List<TaskEntity>) {
        tasks.map { it.subject }.distinct().forEach { ensureSubject(it) }
        db.taskDao().insertAll(tasks)
    }

    suspend fun recordFocusSession(
        subject: String,
        title: String,
        durationMinutes: Int,
        phaseType: String = "FOCUS",
        idleSeconds: Int = 0
    ) {
        val isEarlyBird = phaseType == "FOCUS" && LocalTime.now().hour < 9
        db.studySessionDao().insert(
            StudySessionEntity(
                subject = subject.ifBlank { "General Study" },
                sessionTitle = title.ifBlank { "Focus Session" },
                phaseType = phaseType,
                durationMinutes = durationMinutes.coerceAtLeast(1),
                wasEarlyBird = isEarlyBird,
                idleSeconds = idleSeconds.coerceAtLeast(0)
            )
        )
        if (phaseType == "FOCUS") {
            authRepository.addXp(PlantEngine.XP_FOCUS_SESSION)
            evaluateAndUnlockAchievements()
        }
    }

    // Flashcards & SM-2 Spaced Repetition
    suspend fun createDeck(title: String, subject: String, description: String = ""): Long {
        ensureSubject(subject)
        return db.flashcardDao().insertDeck(
            FlashcardDeckEntity(title = title.trim(), subject = subject.trim(), description = description.trim())
        )
    }

    suspend fun touchDeck(deck: FlashcardDeckEntity) {
        db.flashcardDao().updateDeck(deck.copy(lastOpenedMillis = System.currentTimeMillis()))
    }

    suspend fun deleteDeck(deck: FlashcardDeckEntity) = db.flashcardDao().deleteDeck(deck)

    suspend fun addCard(
        deckId: Long,
        question: String,
        answer: String,
        explanation: String,
        subject: String,
        difficulty: String
    ): Long = db.flashcardDao().insertCard(
        FlashcardEntity(
            deckId = deckId,
            question = question.trim(),
            answer = answer.trim(),
            explanation = explanation.trim(),
            subject = subject.trim(),
            difficulty = difficulty
        )
    )

    suspend fun addCardsBulk(cards: List<FlashcardEntity>) = db.flashcardDao().insertCards(cards)
    suspend fun updateCard(card: FlashcardEntity) = db.flashcardDao().updateCard(card)
    suspend fun deleteCard(card: FlashcardEntity) = db.flashcardDao().deleteCard(card)

    suspend fun reviewCard(card: FlashcardEntity, rating: ReviewRating): FlashcardEntity {
        val next = Sm2Scheduler.review(
            current = Sm2State(
                repetitions = card.repetitions,
                intervalDays = card.intervalDays,
                easeFactor = card.easeFactor,
                nextReviewAtMillis = card.nextReviewAtMillis,
                status = card.status
            ),
            rating = rating,
            nowMillis = System.currentTimeMillis()
        )
        val updated = card.copy(
            repetitions = next.repetitions,
            intervalDays = next.intervalDays,
            easeFactor = next.easeFactor,
            nextReviewAtMillis = next.nextReviewAtMillis,
            status = next.status,
            totalReviews = card.totalReviews + 1
        )
        db.flashcardDao().updateCard(updated)
        authRepository.addXp(PlantEngine.XP_FLASHCARD_REVIEW)
        evaluateAndUnlockAchievements()
        return updated
    }

    suspend fun exportDeckAsJson(deck: FlashcardDeckEntity): String {
        val cards = db.flashcardDao().observeCardsInDeck(deck.id).first()
        val payload = mapOf(
            "deck" to deck.title,
            "subject" to deck.subject,
            "cards" to cards.map {
                mapOf(
                    "question" to it.question,
                    "answer" to it.answer,
                    "explanation" to it.explanation,
                    "difficulty" to it.difficulty
                ).toString()
            }.joinToString(",")
        )
        return buildString {
            appendLine("{")
            appendLine("  \"deck\": ${json.encodeToString(deck.title)},")
            appendLine("  \"subject\": ${json.encodeToString(deck.subject)},")
            appendLine("  \"cards\": [")
            cards.forEachIndexed { i, c ->
                val comma = if (i < cards.lastIndex) "," else ""
                appendLine(
                    "    {\"question\": ${json.encodeToString(c.question)}, \"answer\": ${json.encodeToString(c.answer)}, \"explanation\": ${json.encodeToString(c.explanation)}, \"difficulty\": ${json.encodeToString(c.difficulty)}}$comma"
                )
            }
            appendLine("  ]")
            append("}")
        }.also { payload.size }
    }

    // Notes
    suspend fun saveNote(
        existingId: Long = 0L,
        title: String,
        content: String,
        subject: String,
        folder: String,
        tagsCsv: String,
        isPinned: Boolean = false
    ): Long {
        ensureSubject(subject)
        val note = NoteEntity(
            id = existingId,
            title = title.trim().ifBlank { "Untitled Note" },
            content = content,
            subject = subject.trim().ifBlank { "General" },
            folder = folder.trim().ifBlank { "Default" },
            tagsCsv = tagsCsv.trim(),
            isPinned = isPinned,
            updatedAtMillis = System.currentTimeMillis()
        )
        val id = if (existingId == 0L) {
            db.noteDao().insert(note)
        } else {
            db.noteDao().update(note)
            existingId
        }
        evaluateAndUnlockAchievements()
        return id
    }

    suspend fun togglePin(note: NoteEntity) =
        db.noteDao().update(note.copy(isPinned = !note.isPinned))

    suspend fun deleteNote(note: NoteEntity) = db.noteDao().delete(note)

    // Quizzes
    suspend fun saveQuiz(title: String, subject: String, questionsJson: String): Long =
        db.quizDao().insertQuiz(QuizEntity(title = title, subject = subject, questionsJson = questionsJson))

    suspend fun deleteQuiz(quiz: QuizEntity) = db.quizDao().deleteQuiz(quiz)

    suspend fun recordQuizResult(result: QuizResultEntity) {
        db.quizDao().insertResult(result)
        authRepository.addXp(PlantEngine.XP_QUIZ_COMPLETED)
        evaluateAndUnlockAchievements()
    }

    // Exams & Syllabus
    suspend fun addExam(name: String, subject: String, examDateMillis: Long, targetGrade: String = ""): Long {
        ensureSubject(subject)
        return db.examDao().insertExam(
            ExamEntity(name = name.trim(), subject = subject.trim(), examDateMillis = examDateMillis, targetGrade = targetGrade.trim())
        )
    }

    suspend fun deleteExam(exam: ExamEntity) = db.examDao().deleteExam(exam)

    suspend fun addChapter(examId: Long, title: String) =
        db.examDao().insertChapter(SyllabusChapterEntity(examId = examId, title = title.trim()))

    suspend fun toggleChapter(chapter: SyllabusChapterEntity) =
        db.examDao().updateChapter(chapter.copy(isCompleted = !chapter.isCompleted))

    suspend fun deleteChapter(chapter: SyllabusChapterEntity) =
        db.examDao().deleteChapter(chapter)

    // Study plans
    suspend fun saveStudyPlan(plan: StudyPlanEntity): Long = db.studyPlanDao().insert(plan)
    suspend fun deleteStudyPlan(plan: StudyPlanEntity) = db.studyPlanDao().delete(plan)

    // Global Smart Search
    suspend fun smartSearch(query: String): Triple<List<NoteEntity>, List<FlashcardEntity>, List<TaskEntity>> {
        val q = query.trim()
        if (q.isBlank()) return Triple(emptyList(), emptyList(), emptyList())
        val matchedNotes = db.noteDao().search(q)
        val matchedCards = db.flashcardDao().search(q)
        val matchedTasks = db.taskDao().observeAll().first().filter {
            it.title.contains(q, ignoreCase = true) || it.subject.contains(q, ignoreCase = true)
        }
        return Triple(matchedNotes, matchedCards, matchedTasks)
    }

    suspend fun evaluateAndUnlockAchievements() {
        val allSessions = db.studySessionDao().observeAll().first().filter { it.phaseType == "FOCUS" }
        val dates = allSessions.map { DateTimeUtils.toLocalDate(it.completedAtMillis) }.toSet()
        val streak = AnalyticsEngine.computeStreakDays(dates)
        val metrics = AchievementEngine.Metrics(
            totalFocusSessions = allSessions.size,
            hasEarlyBirdSession = db.studySessionDao().hasEarlyBird(),
            currentStreakDays = streak,
            totalNotes = db.noteDao().countNotes(),
            totalFlashcardReviews = db.flashcardDao().totalReviewCount(),
            totalQuizzesCompleted = db.quizDao().countResults(),
            totalStudyMinutes = db.studySessionDao().totalFocusMinutes()
        )
        val unlocks = AchievementEngine.evaluateUnlocks(metrics)
        val existing = db.achievementDao().observeAll().first().map { it.id }.toSet()
        unlocks.filter { it !in existing }.forEach { id ->
            db.achievementDao().unlock(AchievementEntity(id = id, unlockedAtMillis = System.currentTimeMillis()))
            val spec = AchievementEngine.catalog.find { it.id == id }
            if (spec != null) authRepository.addXp(spec.xpReward)
        }
    }

    suspend fun exportAllDataJson(): String {
        val taskList = db.taskDao().observeAll().first()
        val noteList = db.noteDao().observeAll().first()
        val sessionList = db.studySessionDao().observeAll().first()
        val quizList = db.quizDao().observeResults().first()
        return buildString {
            appendLine("{")
            appendLine("  \"app\": \"FOCUSLY\",")
            appendLine("  \"exportedAt\": ${System.currentTimeMillis()},")
            appendLine("  \"tasksCount\": ${taskList.size},")
            appendLine("  \"notesCount\": ${noteList.size},")
            appendLine("  \"studySessionsCount\": ${sessionList.size},")
            appendLine("  \"quizResultsCount\": ${quizList.size},")
            appendLine("  \"notes\": [")
            noteList.forEachIndexed { idx, n ->
                val c = if (idx < noteList.lastIndex) "," else ""
                appendLine("    {\"title\": ${json.encodeToString(n.title)}, \"subject\": ${json.encodeToString(n.subject)}, \"content\": ${json.encodeToString(n.content)}}$c")
            }
            appendLine("  ]")
            append("}")
        }
    }
}
