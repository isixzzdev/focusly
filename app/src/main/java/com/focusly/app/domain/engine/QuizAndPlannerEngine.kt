package com.focusly.app.domain.engine

import com.focusly.app.domain.model.TaskPriority
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class QuizQuestionData(
    val id: String,
    val type: String,
    val prompt: String,
    val options: List<String>,
    val correctAnswer: String,
    val explanation: String,
    val subject: String
)

data class QuizEvaluation(
    val score: Int,
    val total: Int,
    val percentage: Int,
    val correctIds: List<String>,
    val incorrectIds: List<String>,
    val weakSubjects: List<String>,
    val recommendedTopics: List<String>
)

object QuizEngine {
    fun evaluate(
        questions: List<QuizQuestionData>,
        userAnswers: Map<String, String>
    ): QuizEvaluation {
        if (questions.isEmpty()) {
            return QuizEvaluation(0, 0, 0, emptyList(), emptyList(), emptyList(), emptyList())
        }
        val correctIds = mutableListOf<String>()
        val incorrectIds = mutableListOf<String>()
        val wrongBySubject = mutableMapOf<String, Int>()
        val recommendations = mutableListOf<String>()

        questions.forEach { q ->
            val answer = userAnswers[q.id]?.trim().orEmpty()
            val expected = q.correctAnswer.trim()
            val isCorrect = when (q.type.uppercase()) {
                "SHORT_ANSWER" -> {
                    answer.equals(expected, ignoreCase = true) ||
                        (expected.length > 4 && answer.lowercase().contains(expected.lowercase()))
                }
                else -> answer.equals(expected, ignoreCase = true)
            }
            if (isCorrect) {
                correctIds += q.id
            } else {
                incorrectIds += q.id
                wrongBySubject[q.subject] = (wrongBySubject[q.subject] ?: 0) + 1
                recommendations += q.prompt.take(55)
            }
        }

        val score = correctIds.size
        val pct = ((score.toFloat() / questions.size) * 100f).toInt()
        val weak = wrongBySubject.entries.sortedByDescending { it.value }.map { it.key }
        return QuizEvaluation(
            score = score,
            total = questions.size,
            percentage = pct,
            correctIds = correctIds,
            incorrectIds = incorrectIds,
            weakSubjects = weak,
            recommendedTopics = recommendations.distinct().take(4)
        )
    }
}

data class PlannerInput(
    val subjects: List<String>,
    val weakSubjects: Set<String>,
    val dailyHours: Float,
    val startDate: LocalDate,
    val examDate: LocalDate?
)

data class GeneratedStudySlot(
    val date: LocalDate,
    val subject: String,
    val title: String,
    val durationMinutes: Int,
    val priority: TaskPriority
)

/**
 * Generates a balanced, realistic revision timetable giving extra weight to weak subjects
 * and upcoming exam proximity.
 */
object StudyPlanEngine {
    fun generateSchedule(input: PlannerInput, daysToPlan: Int = 7): List<GeneratedStudySlot> {
        val cleanSubjects = input.subjects.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanSubjects.isEmpty()) return emptyList()

        val weightedPool = buildList {
            cleanSubjects.forEach { subj ->
                add(subj)
                if (input.weakSubjects.any { it.equals(subj, ignoreCase = true) }) {
                    add(subj) // double focus frequency for weak subjects
                }
            }
        }

        val dailyMinutes = (input.dailyHours.coerceIn(0.5f, 10f) * 60f).toInt()
        val daysUntilExam = input.examDate?.let { ChronoUnit.DAYS.between(input.startDate, it) } ?: 30L
        val slots = mutableListOf<GeneratedStudySlot>()
        var pointer = 0

        repeat(daysToPlan.coerceIn(1, 30)) { dayIndex ->
            val date = input.startDate.plusDays(dayIndex.toLong())
            var remaining = dailyMinutes
            while (remaining >= 30) {
                val subject = weightedPool[pointer % weightedPool.size]
                pointer++
                val isWeak = input.weakSubjects.any { it.equals(subject, ignoreCase = true) }
                val block = when {
                    remaining >= 50 -> 50
                    else -> remaining
                }
                val sessionTitle = when {
                    daysUntilExam in 0..7 -> "Exam Revision: $subject"
                    isWeak -> "Deep Practice: $subject"
                    else -> "Active Recall: $subject"
                }
                val priority = when {
                    daysUntilExam in 0..5 || isWeak -> TaskPriority.HIGH
                    daysUntilExam in 6..14 -> TaskPriority.MEDIUM
                    else -> TaskPriority.LOW
                }
                slots += GeneratedStudySlot(
                    date = date,
                    subject = subject,
                    title = sessionTitle,
                    durationMinutes = block,
                    priority = priority
                )
                remaining -= block
            }
        }
        return slots
    }
}

data class SessionPoint(val timestampMillis: Long, val durationMinutes: Int, val subject: String)

object AnalyticsEngine {
    /**
     * Computes consecutive study day streak ending today (or yesterday so users aren't punished
     * early in the morning before studying today).
     */
    fun computeStreakDays(
        sessionDates: Set<LocalDate>,
        today: LocalDate = LocalDate.now()
    ): Int {
        if (sessionDates.isEmpty()) return 0
        var cursor = if (today in sessionDates) today else today.minusDays(1)
        if (cursor !in sessionDates) return 0
        var streak = 0
        while (cursor in sessionDates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun subjectMinutesBreakdown(sessions: List<SessionPoint>): List<Pair<String, Int>> =
        sessions.groupBy { it.subject.ifBlank { "General" } }
            .mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
}
