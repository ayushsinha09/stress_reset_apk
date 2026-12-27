package com.example.data

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ai.CalmAiUiState
import com.example.ui.theme.AccentAurora
import com.example.ui.theme.AccentCabin
import com.example.ui.theme.AccentCosmos
import com.example.ui.theme.AccentDawnVillage
import com.example.ui.theme.AccentDesert
import com.example.ui.theme.AccentForest
import com.example.ui.theme.AccentHimalaya
import com.example.ui.theme.AccentLotus
import com.example.ui.theme.AccentMountain
import com.example.ui.theme.AccentOcean
import com.example.ui.theme.AccentRiverside
import com.example.ui.theme.AccentZenGarden

enum class SanctuaryScene(
    val id: String,
    @StringRes val nameRes: Int,
    @StringRes val subtitleRes: Int,
    @StringRes val badgeRes: Int,
    val accentColor: Color,
    val previewTopColor: Color,
    val previewBottomColor: Color,
    val isAddedScene: Boolean = false,
) {
    RIVERSIDE(
        id = "riverside",
        nameRes = R.string.scene_riverside_name,
        subtitleRes = R.string.scene_riverside_subtitle,
        badgeRes = R.string.scene_riverside_badge,
        accentColor = AccentRiverside,
        previewTopColor = Color(0xFF1A3A4A),
        previewBottomColor = Color(0xFF0D202A),
    ),
    PINE_FOREST(
        id = "pine_forest",
        nameRes = R.string.scene_forest_name,
        subtitleRes = R.string.scene_forest_subtitle,
        badgeRes = R.string.scene_forest_badge,
        accentColor = AccentForest,
        previewTopColor = Color(0xFF284739),
        previewBottomColor = Color(0xFF12241B),
    ),
    GOLDEN_MOUNTAIN(
        id = "golden_mountain",
        nameRes = R.string.scene_mountain_name,
        subtitleRes = R.string.scene_mountain_subtitle,
        badgeRes = R.string.scene_mountain_badge,
        accentColor = AccentMountain,
        previewTopColor = Color(0xFF6E4B3A),
        previewBottomColor = Color(0xFF292130),
    ),
    AURORA_FJORD(
        id = "aurora_fjord",
        nameRes = R.string.scene_aurora_name,
        subtitleRes = R.string.scene_aurora_subtitle,
        badgeRes = R.string.scene_aurora_badge,
        accentColor = AccentAurora,
        previewTopColor = Color(0xFF0F2D3A),
        previewBottomColor = Color(0xFF13132B),
        isAddedScene = true,
    ),
    ZEN_GARDEN(
        id = "zen_garden",
        nameRes = R.string.scene_zen_garden_name,
        subtitleRes = R.string.scene_zen_garden_subtitle,
        badgeRes = R.string.scene_zen_garden_badge,
        accentColor = AccentZenGarden,
        previewTopColor = Color(0xFF33273B),
        previewBottomColor = Color(0xFF161822),
        isAddedScene = true,
    ),
    STARLIGHT_OCEAN(
        id = "starlight_ocean",
        nameRes = R.string.scene_ocean_name,
        subtitleRes = R.string.scene_ocean_subtitle,
        badgeRes = R.string.scene_ocean_badge,
        accentColor = AccentOcean,
        previewTopColor = Color(0xFF0F2544),
        previewBottomColor = Color(0xFF071220),
        isAddedScene = true,
    ),
    SUNSET_DESERT(
        id = "sunset_desert",
        nameRes = R.string.scene_desert_name,
        subtitleRes = R.string.scene_desert_subtitle,
        badgeRes = R.string.scene_desert_badge,
        accentColor = AccentDesert,
        previewTopColor = Color(0xFF7D4334),
        previewBottomColor = Color(0xFF341A24),
        isAddedScene = true,
    ),
    LOTUS_LAGOON(
        id = "lotus_lagoon",
        nameRes = R.string.scene_lotus_name,
        subtitleRes = R.string.scene_lotus_subtitle,
        badgeRes = R.string.scene_lotus_badge,
        accentColor = AccentLotus,
        previewTopColor = Color(0xFF42294D),
        previewBottomColor = Color(0xFF142A32),
        isAddedScene = true,
    ),
    SNOWY_CABIN(
        id = "snowy_cabin",
        nameRes = R.string.scene_cabin_name,
        subtitleRes = R.string.scene_cabin_subtitle,
        badgeRes = R.string.scene_cabin_badge,
        accentColor = AccentCabin,
        previewTopColor = Color(0xFF20334A),
        previewBottomColor = Color(0xFF1A1818),
        isAddedScene = true,
    ),
    COSMIC_NEBULA(
        id = "cosmic_nebula",
        nameRes = R.string.scene_cosmos_name,
        subtitleRes = R.string.scene_cosmos_subtitle,
        badgeRes = R.string.scene_cosmos_badge,
        accentColor = AccentCosmos,
        previewTopColor = Color(0xFF251A4A),
        previewBottomColor = Color(0xFF0B0A1D),
        isAddedScene = true,
    ),
    DAWN_VILLAGE(
        id = "dawn_village",
        nameRes = R.string.scene_dawn_village_name,
        subtitleRes = R.string.scene_dawn_village_subtitle,
        badgeRes = R.string.scene_dawn_village_badge,
        accentColor = AccentDawnVillage,
        previewTopColor = Color(0xFF6B5A6E),
        previewBottomColor = Color(0xFF3A442E),
        isAddedScene = true,
    ),
    HIMALAYAN_PEAK(
        id = "himalayan_peak",
        nameRes = R.string.scene_himalaya_name,
        subtitleRes = R.string.scene_himalaya_subtitle,
        badgeRes = R.string.scene_himalaya_badge,
        accentColor = AccentHimalaya,
        previewTopColor = Color(0xFF244C7E),
        previewBottomColor = Color(0xFF142A3E),
        isAddedScene = true,
    );

    companion object {
        fun fromId(id: String?): SanctuaryScene =
            entries.firstOrNull { it.id == id } ?: RIVERSIDE

        fun recommendedForStress(score: Int): SanctuaryScene = when {
            score >= 9 -> SNOWY_CABIN
            score >= 8 -> RIVERSIDE
            score >= 7 -> ZEN_GARDEN
            score >= 6 -> LOTUS_LAGOON
            score >= 5 -> AURORA_FJORD
            score >= 4 -> PINE_FOREST
            score >= 3 -> SUNSET_DESERT
            score >= 2 -> GOLDEN_MOUNTAIN
            else -> COSMIC_NEBULA
        }
    }
}

enum class BreathingPattern(
    @StringRes val labelRes: Int,
    val inhaleSec: Int,
    val holdAfterInhaleSec: Int,
    val exhaleSec: Int,
    val holdAfterExhaleSec: Int,
) {
    BOX(R.string.breath_box, 4, 4, 4, 4),
    RELAX_478(R.string.breath_relax, 4, 7, 8, 0),
    COHERENT(R.string.breath_coherent, 5, 0, 5, 0),
}

enum class BreathPhase(@StringRes val labelRes: Int) {
    INHALE(R.string.breath_inhale),
    HOLD(R.string.breath_hold),
    EXHALE(R.string.breath_exhale),
    REST(R.string.breath_rest),
}

data class CheckInRecord(
    val timestampMillis: Long,
    val stressScore: Int,
    val sceneId: String,
    val sessionMinutes: Int = 0,
    val isAfterSession: Boolean = false,
)

data class BreathingUiState(
    val isActive: Boolean = false,
    val pattern: BreathingPattern = BreathingPattern.BOX,
    val phase: BreathPhase = BreathPhase.INHALE,
    val phaseProgress: Float = 0f,
    val secondsLeftInPhase: Int = 4,
    val cycleCount: Int = 0,
    val hapticsEnabled: Boolean = true,
)

data class AppUiState(
    val activeScene: SanctuaryScene = SanctuaryScene.RIVERSIDE,
    val stressLevel: Int = 7,
    val audioEnabled: Boolean = false,
    val motionEnabled: Boolean = false,
    val motionAvailable: Boolean = true,
    val vrSplitEnabled: Boolean = false,
    val zenMode: Boolean = false,
    val showStressPanel: Boolean = false,
    val showCheckInSheet: Boolean = false,
    val checkInInitialTab: Int = 0,
    val showLetGoSheet: Boolean = false,
    val showGroundingSheet: Boolean = false,
    val showCalmAiSheet: Boolean = false,
    val showTwilightGrove: Boolean = false,
    val showPranaMirror: Boolean = false,
    val showHeartHeal: Boolean = false,
    val showDreamMixer: Boolean = false,
    val showTimerSheet: Boolean = false,
    val showSessionComplete: Boolean = false,
    val sessionRemainingSeconds: Int? = null,
    val selectedSessionMinutes: Int = 3,
    val completedSessionMinutes: Int = 0,
    val activeAffirmation: String? = null,
    val breathing: BreathingUiState = BreathingUiState(),
    val history: List<CheckInRecord> = emptyList(),
    val calmAi: CalmAiUiState = CalmAiUiState(),
)
