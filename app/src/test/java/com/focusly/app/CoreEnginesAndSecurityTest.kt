package com.focusly.app

import com.focusly.app.core.security.SecurityUtils
import com.focusly.app.domain.engine.AchievementEngine
import com.focusly.app.domain.engine.AnalyticsEngine
import com.focusly.app.domain.engine.PlantEngine
import com.focusly.app.domain.engine.PlannerInput
import com.focusly.app.domain.engine.QuizEngine
import com.focusly.app.domain.engine.QuizQuestionData
import com.focusly.app.domain.engine.StudyPlanEngine
import com.focusly.app.domain.model.PlantStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CoreEnginesAndSecurityTest {
    @Test
    fun plantStagesAdvanceAndUnlockThemesWithXp() {
        val seed = PlantEngine.calculateProgress(0)
        assertEquals(PlantStage.SEED, seed.stage)
        assertEquals(listOf("LAVENDER"), seed.unlockedThemes)

        val blooming = PlantEngine.calculateProgress(1600)
        assertEquals(PlantStage.FLOWERING, blooming.stage)
        assertTrue("STARLIGHT" in blooming.unlockedThemes)
    }

    @Test
    fun achievementUnlocksMatchRealMetrics() {
        val unlocks = AchievementEngine.evaluateUnlocks(
            AchievementEngine.Metrics(
                totalFocusSessions = 20,
                hasEarlyBirdSession = true,
                currentStreakDays = 7,
                totalNotes = 5,
                totalFlashcardReviews = 50,
                totalQuizzesCompleted = 5,
                totalStudyMinutes = 6000
            )
        )
        assertEquals(8, unlocks.size)
    }

    @Test
    fun quizEngineEvaluatesScoreAndWeakSubjects() {
        val qs = listOf(
            QuizQuestionData("1", "MCQ", "2+2?", listOf("3", "4"), "4", "Basic sum", "Maths"),
            QuizQuestionData("2", "MCQ", "H2O is?", listOf("Water", "Salt"), "Water", "Formula", "Chemistry")
        )
        val eval = QuizEngine.evaluate(qs, mapOf("1" to "4", "2" to "Salt"))
        assertEquals(1, eval.score)
        assertEquals(50, eval.percentage)
        assertEquals(listOf("Chemistry"), eval.weakSubjects)
    }

    @Test
    fun plannerPrioritizesWeakSubjects() {
        val slots = StudyPlanEngine.generateSchedule(
            PlannerInput(listOf("Maths", "Physics"), setOf("Physics"), 3f, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5)),
            daysToPlan = 3
        )
        assertTrue(slots.isNotEmpty())
        assertTrue(slots.count { it.subject == "Physics" } > slots.count { it.subject == "Maths" })
    }

    @Test
    fun streakCountsConsecutiveDays() {
        val today = LocalDate.of(2026, 12, 30)
        val dates = setOf(today, today.minusDays(1), today.minusDays(2), today.minusDays(5))
        assertEquals(3, AnalyticsEngine.computeStreakDays(dates, today))
    }

    @Test
    fun securityUtilsHashesAndValidatesCorrectly() {
        val salt = SecurityUtils.generateSaltBase64()
        val hash = SecurityUtils.hashPassword("Focusly2026", salt)
        assertTrue(SecurityUtils.verifyPassword("Focusly2026", salt, hash))
        assertFalse(SecurityUtils.verifyPassword("WrongPass99", salt, hash))
        assertTrue(SecurityUtils.isValidEmail("student@focusly.app"))
        assertFalse(SecurityUtils.isValidEmail("not-an-email"))
        assertNotNull(SecurityUtils.validatePassword("weak"))
        assertNull(SecurityUtils.validatePassword("StrongPass1"))
        assertTrue(SecurityUtils.isSafeHttpsUrl("https://api.focusly.app"))
        assertFalse(SecurityUtils.isSafeHttpsUrl("http://evil.example.com"))
    }
}
