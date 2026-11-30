package com.suhood.feature.alarms

/**
 * Shared helpers for alarm wake-up challenges.
 * [challengeDifficulty] stores:
 *  - TAP: target tap count (5, 10, 15, 20, 30, or custom 3..50)
 *  - MATH / MEMORY: difficulty tier 1..3 (legacy values 1..5 still accepted)
 *  - SPEAK_TO_STOP: unused (always phrase "I am awake")
 */
object AlarmChallengeLogic {

    val TAP_PRESETS = listOf(5, 10, 15, 20, 30)

    fun resolveTapTarget(difficulty: Int): Int {
        if (difficulty in TAP_PRESETS) return difficulty
        return when {
            difficulty <= 0 -> 5
            difficulty == 1 -> 5
            difficulty == 2 -> 10
            difficulty == 3 -> 15
            difficulty == 4 -> 20
            difficulty == 5 -> 30
            else -> difficulty.coerceIn(3, 50)
        }
    }

    /** Normalize spoken text for phrase matching. */
    fun normalizeSpeech(raw: String): String =
        raw.lowercase()
            .replace(Regex("[^a-z\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    /**
     * Accepts close variants of "I am awake".
     * Requires both "awake" and a first-person cue when possible.
     */
    fun matchesAwakePhrase(spoken: String): Boolean {
        val n = normalizeSpeech(spoken)
        if (n.isBlank()) return false
        if (n == "i am awake" || n == "im awake" || n == "i'm awake") return true
        val hasAwake = n.contains("awake") || n.contains("awaken")
        val hasSelf = n.contains("i am") || n.contains("im ") || n.startsWith("im") ||
            n.contains("i'm") || n.contains("iam")
        return hasAwake && hasSelf
    }

    const val AWAKE_PHRASE = "I am awake"
}
