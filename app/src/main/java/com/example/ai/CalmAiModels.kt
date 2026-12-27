package com.example.ai

import com.example.data.BreathingPattern
import com.example.data.SanctuaryScene
import org.json.JSONObject

enum class AiFeatureTab {
    COACH,
    RESET_PLAN,
    SLEEP_STORY,
}

enum class ChatRole {
    USER,
    MODEL,
}

data class CalmChatMessage(
    val id: Long,
    val role: ChatRole,
    val text: String,
    val isStreaming: Boolean = false,
)

data class AiResetPlan(
    val scene: SanctuaryScene,
    val breathingPattern: BreathingPattern,
    val suggestedMinutes: Int,
    val calmTitle: String,
    val calmMessage: String,
    val microAffirmation: String,
)

sealed interface ResetPlanUiState {
    data object Idle : ResetPlanUiState
    data object Loading : ResetPlanUiState
    data class Success(val plan: AiResetPlan) : ResetPlanUiState
    data class Error(val message: String) : ResetPlanUiState
}

sealed interface SleepStoryUiState {
    data object Idle : SleepStoryUiState
    data object Loading : SleepStoryUiState
    data class Streaming(val text: String) : SleepStoryUiState
    data class Success(val text: String) : SleepStoryUiState
    data class Error(val message: String) : SleepStoryUiState
}

data class CalmAiUiState(
    val activeTab: AiFeatureTab = AiFeatureTab.COACH,
    val chatMessages: List<CalmChatMessage> = emptyList(),
    val isChatStreaming: Boolean = false,
    val chatError: String? = null,
    val resetPlanState: ResetPlanUiState = ResetPlanUiState.Idle,
    val sleepStoryState: SleepStoryUiState = SleepStoryUiState.Idle,
    val heartComfortState: SleepStoryUiState = SleepStoryUiState.Idle,
    val preferHinglish: Boolean = true,
)

/**
 * Parses raw JSON emitted under `responseMimeType = "application/json"` + `responseSchema`.
 */
fun parseAiResetPlan(jsonString: String): AiResetPlan {
    val json = JSONObject(jsonString)
    val sceneId = json.getString("recommendedSceneId")
    val patternKey = json.getString("breathingPattern")
    val suggestedMinutes = json.optInt("suggestedMinutes", 3).coerceIn(1, 15)
    val calmTitle = json.getString("calmTitle").trim()
    val calmMessage = json.getString("calmMessage").trim()
    val microAffirmation = json.getString("microAffirmation").trim()

    val scene = SanctuaryScene.entries.firstOrNull { it.id == sceneId } ?: SanctuaryScene.RIVERSIDE
    val pattern = when (patternKey.uppercase()) {
        "RELAX_478" -> BreathingPattern.RELAX_478
        "COHERENT" -> BreathingPattern.COHERENT
        else -> BreathingPattern.BOX
    }

    require(calmTitle.isNotEmpty()) { "calmTitle must not be empty" }
    require(calmMessage.isNotEmpty()) { "calmMessage must not be empty" }
    require(microAffirmation.isNotEmpty()) { "microAffirmation must not be empty" }

    return AiResetPlan(
        scene = scene,
        breathingPattern = pattern,
        suggestedMinutes = suggestedMinutes,
        calmTitle = calmTitle,
        calmMessage = calmMessage,
        microAffirmation = microAffirmation,
    )
}
