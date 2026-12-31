package com.example.data.model

/**
 * Leitner spaced-repetition bucket metadata stored per saved word.
 * bucket 0 -> Today (interval 0 days)
 * bucket 1 -> 2 days
 * bucket 2 -> 7 days
 */
data class SrsCardState(
    val bucket: Int = 0,
    val nextReviewAt: Long = System.currentTimeMillis()
) {
    val label: String
        get() = when (bucket) {
            0 -> "Today"
            1 -> "2 days"
            else -> "7 days"
        }

    fun isDue(now: Long = System.currentTimeMillis()): Boolean =
        bucket == 0 || nextReviewAt <= now
}

enum class SrsGrade {
    AGAIN,
    GOOD,
    EASY
}

data class SprintProgress(
    val currentDay: Int = 1, // 1..40
    val streak: Int = 1,
    val wordsInspectedToday: Int = 0,
    val turnsLoggedToday: Int = 0,
    val lastActiveDate: String = "" // yyyy-MM-dd
)

data class OfflinePack(
    val id: String,
    val title: String,
    val scenarioTag: String,
    val targetLanguage: String,
    val explanationLanguage: String,
    val userPrompt: String,
    val json: String
)
