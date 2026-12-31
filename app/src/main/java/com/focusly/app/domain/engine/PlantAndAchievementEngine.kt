package com.focusly.app.domain.engine

import com.focusly.app.domain.model.PlantStage

data class PlantProgress(
    val stage: PlantStage,
    val totalXp: Int,
    val xpInCurrentStage: Int,
    val xpToNextStage: Int,
    val stageFraction: Float,
    val unlockedThemes: List<String>
)

object PlantEngine {
    const val XP_FOCUS_SESSION = 50
    const val XP_FLASHCARD_REVIEW = 10
    const val XP_QUIZ_COMPLETED = 40
    const val XP_TASK_COMPLETED = 25

    fun calculateProgress(totalXp: Int): PlantProgress {
        val safeXp = totalXp.coerceAtLeast(0)
        val current = PlantStage.forXp(safeXp)
        val next = PlantStage.entries.getOrNull(current.ordinal + 1)

        val (inStage, toNext, fraction) = if (next == null) {
            Triple(safeXp - current.minXp, 0, 1f)
        } else {
            val span = (next.minXp - current.minXp).coerceAtLeast(1)
            val earned = (safeXp - current.minXp).coerceAtLeast(0)
            Triple(earned, (next.minXp - safeXp).coerceAtLeast(0), (earned.toFloat() / span).coerceIn(0f, 1f))
        }

        val themes = buildList {
            add("LAVENDER")
            if (safeXp >= 150) add("MINT")
            if (safeXp >= 400) add("SAKURA")
            if (safeXp >= 900) add("STARLIGHT")
        }

        return PlantProgress(
            stage = current,
            totalXp = safeXp,
            xpInCurrentStage = inStage,
            xpToNextStage = toNext,
            stageFraction = fraction,
            unlockedThemes = themes
        )
    }
}

data class AchievementSpec(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val xpReward: Int
)

object AchievementEngine {
    val catalog = listOf(
        AchievementSpec("first_focus", "First Focus", "Complete your very first focus session.", 1, 50),
        AchievementSpec("focus_master", "Focus Master", "Complete 20 Pomodoro focus sessions.", 20, 150),
        AchievementSpec("early_bird", "Early Bird", "Finish a study session before 9:00 AM.", 1, 60),
        AchievementSpec("seven_day_streak", "Seven Day Streak", "Study consistently for 7 days in a row.", 7, 200),
        AchievementSpec("knowledge_explorer", "Knowledge Explorer", "Create 5 study notes across your subjects.", 5, 80),
        AchievementSpec("flashcard_champion", "Flashcard Champion", "Review 50 flashcards with spaced repetition.", 50, 120),
        AchievementSpec("quiz_master", "Quiz Master", "Complete 5 quizzes and track your progress.", 5, 120),
        AchievementSpec("hundred_hours", "100 Hours Studied", "Accumulate 100 hours of focused study time.", 6000, 500)
    )

    data class Metrics(
        val totalFocusSessions: Int,
        val hasEarlyBirdSession: Boolean,
        val currentStreakDays: Int,
        val totalNotes: Int,
        val totalFlashcardReviews: Int,
        val totalQuizzesCompleted: Int,
        val totalStudyMinutes: Int
    )

    fun evaluateUnlocks(metrics: Metrics): Set<String> = buildSet {
        if (metrics.totalFocusSessions >= 1) add("first_focus")
        if (metrics.totalFocusSessions >= 20) add("focus_master")
        if (metrics.hasEarlyBirdSession) add("early_bird")
        if (metrics.currentStreakDays >= 7) add("seven_day_streak")
        if (metrics.totalNotes >= 5) add("knowledge_explorer")
        if (metrics.totalFlashcardReviews >= 50) add("flashcard_champion")
        if (metrics.totalQuizzesCompleted >= 5) add("quiz_master")
        if (metrics.totalStudyMinutes >= 6000) add("hundred_hours")
    }

    fun progressFor(id: String, metrics: Metrics): Int = when (id) {
        "first_focus", "focus_master" -> metrics.totalFocusSessions
        "early_bird" -> if (metrics.hasEarlyBirdSession) 1 else 0
        "seven_day_streak" -> metrics.currentStreakDays
        "knowledge_explorer" -> metrics.totalNotes
        "flashcard_champion" -> metrics.totalFlashcardReviews
        "quiz_master" -> metrics.totalQuizzesCompleted
        "hundred_hours" -> metrics.totalStudyMinutes
        else -> 0
    }
}
