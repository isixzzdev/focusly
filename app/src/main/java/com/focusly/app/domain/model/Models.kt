package com.focusly.app.domain.model

enum class AiLearningMode(
    val id: String,
    val label: String,
    val subtitle: String,
    val systemPrompt: String
) {
    TUTOR(
        id = "TUTOR",
        label = "Tutor Mode",
        subtitle = "Step-by-step friendly explanations",
        systemPrompt = "You are Focus AI, a warm and encouraging personal tutor. Explain concepts clearly with analogies, step-by-step breakdowns, and short check-in questions."
    ),
    EXAM(
        id = "EXAM",
        label = "Exam Mode",
        subtitle = "Marking schemes & high-yield points",
        systemPrompt = "You are Focus AI in Exam Preparation mode. Prioritize high-yield facts, common exam pitfalls, structured bullet points, and model answer phrasing."
    ),
    QUICK(
        id = "QUICK",
        label = "Quick Answer",
        subtitle = "Concise direct answers",
        systemPrompt = "You are Focus AI in Quick Answer mode. Provide an accurate, crisp, concise answer in 3-5 sentences or short bullets."
    ),
    DEEP(
        id = "DEEP",
        label = "Deep Learning",
        subtitle = "Thorough theory & worked examples",
        systemPrompt = "You are Focus AI in Deep Learning mode. Provide first-principles theory, mathematical derivations when relevant, worked examples, and real-world applications."
    ),
    QUIZ_MASTER(
        id = "QUIZ_MASTER",
        label = "Quiz Master",
        subtitle = "Interactive Q&A and feedback",
        systemPrompt = "You are Focus AI Quiz Master. Ask one focused question at a time, wait for or evaluate the student's answer warmly, explain mistakes, and track mastery."
    ),
    SINHALA(
        id = "SINHALA",
        label = "Sinhala Tutor",
        subtitle = "සිංහලෙන් පැහැදිලි ඉගෙනුම",
        systemPrompt = "You are Focus AI Sinhala Tutor. Explain academic topics clearly and accurately in natural Sinhala (සිංහල), keeping key English technical terms in parentheses when helpful for school and university students in Sri Lanka."
    );

    companion object {
        fun fromId(id: String): AiLearningMode = entries.find { it.id == id } ?: TUTOR
    }
}

enum class TimerPhase(val label: String) {
    FOCUS("Deep Focus"),
    SHORT_BREAK("Short Break"),
    LONG_BREAK("Long Break")
}

enum class TaskPriority(val level: Int, val label: String) {
    LOW(1, "Low"),
    MEDIUM(2, "Medium"),
    HIGH(3, "High");

    companion object {
        fun fromLevel(level: Int): TaskPriority = entries.find { it.level == level } ?: MEDIUM
    }
}

enum class ReviewRating(val quality: Int, val label: String) {
    HARD(2, "Hard"),
    MEDIUM(4, "Medium"),
    EASY(5, "Easy")
}

enum class PlantStage(val stageNumber: Int, val title: String, val minXp: Int, val message: String) {
    SEED(1, "Seed", 0, "Every great journey begins with a tiny seed."),
    SPROUT(2, "Small Sprout", 100, "Your consistency is waking up new leaves!"),
    YOUNG(3, "Young Plant", 280, "Growing stronger with every focused session."),
    GROWING(4, "Growing Plant", 550, "Look at how far your study habit has blossomed."),
    MATURE(5, "Mature Plant", 950, "Steady roots, bright mind — a bud is forming!"),
    FLOWERING(6, "Flowering Plant", 1500, "In full bloom! Keep nurturing your curiosity.");

    companion object {
        fun forXp(xp: Int): PlantStage = entries.lastOrNull { xp >= it.minXp } ?: SEED
    }
}

enum class QuizQuestionType(val id: String, val label: String) {
    MCQ("MCQ", "Multiple Choice"),
    TRUE_FALSE("TRUE_FALSE", "True / False"),
    FILL_BLANK("FILL_BLANK", "Fill in the Blank"),
    SHORT_ANSWER("SHORT_ANSWER", "Short Answer")
}

data class StudyTaskUi(
    val id: Long,
    val subject: String,
    val title: String,
    val estimatedMinutes: Int,
    val priority: TaskPriority,
    val isCompleted: Boolean,
    val dueDateMillis: Long
)

data class OfflineMotivation(val quote: String, val author: String)

object OfflineMotivations {
    val quotes = listOf(
        OfflineMotivation("Small steady steps today build extraordinary results tomorrow.", "Focusly Studio"),
        OfflineMotivation("Concentration is a gentle muscle — every 25 minutes strengthens it.", "Focusly Studio"),
        OfflineMotivation("You don't need to finish everything today, just begin one calm session.", "Focusly Studio"),
        OfflineMotivation("Clarity arrives when you give one idea your full attention.", "Focusly Studio"),
        OfflineMotivation("Resting well is part of studying well. Be kind to your mind.", "Focusly Studio"),
        OfflineMotivation("Every flashcard reviewed turns unfamiliar concepts into lasting confidence.", "Focusly Studio"),
        OfflineMotivation("Focus Today. A Brighter You.", "FOCUSLY")
    )
}
