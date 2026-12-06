package com.example.data.ai

import com.example.data.wellness.WellnessExercise

data class WebSourceChip(
    val title: String,
    val domain: String,
    val uri: String
)

enum class WellnessMatchType(val jsonValue: String) {
    CATALOG("catalog"),
    AI_SUGGESTED("ai_suggested")
}

sealed interface WellnessLookupOutcome {
    data class ExerciseFound(
        val typedRequest: String,
        val routineTitle: String,
        val matchType: WellnessMatchType,
        val exercise: WellnessExercise,
        val sets: Int,
        val isTimed: Boolean,
        val durationOrReps: Int,
        val timerSeconds: Int,
        val restSeconds: Int,
        val paceTip: String,
        val webVerified: Boolean,
        val sources: List<WebSourceChip>,
        val isDemo: Boolean,
        val poseValid: Boolean
    ) : WellnessLookupOutcome

    data class NeedsClarification(
        val question: String,
        val suggestionChips: List<String>,
        val originalQuery: String,
        val isDemo: Boolean = false
    ) : WellnessLookupOutcome
}
