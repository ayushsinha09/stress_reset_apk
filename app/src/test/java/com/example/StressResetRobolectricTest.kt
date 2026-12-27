package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiFeatureTab
import com.example.ai.AiResetPlan
import com.example.ai.CalmAiUiState
import com.example.ai.ResetPlanUiState
import com.example.ai.SleepStoryUiState
import com.example.ai.parseAiResetPlan
import com.example.data.BreathingPattern
import com.example.data.CheckInRecord
import com.example.data.SanctuaryScene
import com.example.data.WellnessRepository
import com.example.ui.StressResetViewModel
import com.example.ui.components.CalmAiOverlay
import com.example.ui.components.CheckInSheet
import com.example.ui.components.DreamMixerOverlay
import com.example.ui.components.GroundingOverlay
import com.example.ui.components.HeartHealOverlay
import com.example.ui.components.PranaMirrorOverlay
import com.example.ui.components.SceneDock
import com.example.ui.components.TwilightGroveOverlay
import com.example.ui.components.WorryReleaseOverlay
import com.example.ui.theme.StressResetTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StressResetRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name and all ten scene string resources resolve`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Stress Reset", context.getString(R.string.app_name))
        SanctuaryScene.entries.forEach { scene ->
            assertTrue(context.getString(scene.nameRes).isNotBlank())
            assertTrue(context.getString(scene.subtitleRes).isNotBlank())
            assertTrue(context.getString(scene.badgeRes).isNotBlank())
        }
    }

    @Test
    fun `repository persists preferences and check-in history newest first`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = WellnessRepository(context)
        repo.clearHistory()

        repo.saveLastScene(SanctuaryScene.COSMIC_NEBULA)
        assertEquals(SanctuaryScene.COSMIC_NEBULA, repo.loadLastScene())

        repo.saveLastStress(99)
        assertEquals(10, repo.loadLastStress())
        repo.saveLastStress(-4)
        assertEquals(1, repo.loadLastStress())

        repo.saveHapticsEnabled(false)
        assertFalse(repo.loadHapticsEnabled())

        repo.addRecord(CheckInRecord(timestampMillis = 1000L, stressScore = 8, sceneId = "riverside"))
        val updated = repo.addRecord(CheckInRecord(timestampMillis = 2000L, stressScore = 4, sceneId = "lotus_lagoon"))
        assertEquals(2, updated.size)
        assertEquals(2000L, updated.first().timestampMillis)
        assertEquals("lotus_lagoon", updated.first().sceneId)

        repo.clearHistory()
        assertTrue(repo.loadHistory().isEmpty())
    }

    @Test
    fun `viewModel manages scenes stress check-in let go grounding and modes`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = StressResetViewModel(app)

        vm.selectScene(SanctuaryScene.SNOWY_CABIN)
        assertEquals(SanctuaryScene.SNOWY_CABIN, vm.uiState.value.activeScene)

        vm.setStressLevel(8)
        assertEquals(8, vm.uiState.value.stressLevel)
        vm.setStressLevel(0)
        assertEquals(1, vm.uiState.value.stressLevel)

        vm.toggleAudio()
        assertTrue(vm.uiState.value.audioEnabled)
        vm.toggleVrSplit()
        assertTrue(vm.uiState.value.vrSplitEnabled)
        vm.toggleZenMode()
        assertTrue(vm.uiState.value.zenMode)

        vm.setMotionAvailability(false)
        vm.toggleMotion()
        assertFalse(vm.uiState.value.motionEnabled)
        vm.setMotionAvailability(true)
        vm.toggleMotion()
        assertTrue(vm.uiState.value.motionEnabled)

        // Grounding lowers stress by 2 safely
        vm.setStressLevel(6)
        vm.openGrounding()
        assertTrue(vm.uiState.value.showGroundingSheet)
        vm.completeGrounding()
        assertFalse(vm.uiState.value.showGroundingSheet)
        assertEquals(4, vm.uiState.value.stressLevel)

        // Let Go overlay toggle
        vm.openLetGo()
        assertTrue(vm.uiState.value.showLetGoSheet)
        vm.dismissLetGo()
        assertFalse(vm.uiState.value.showLetGoSheet)

        // Check-in submission records history & switches scene
        vm.submitCheckIn(score = 5, recommendedScene = SanctuaryScene.AURORA_FJORD, isAfterSession = false)
        assertEquals(5, vm.uiState.value.stressLevel)
        assertEquals(SanctuaryScene.AURORA_FJORD, vm.uiState.value.activeScene)
        assertTrue(vm.uiState.value.history.isNotEmpty())

        // Breathing toggle & pattern change
        vm.setBreathingPattern(BreathingPattern.RELAX_478)
        assertEquals(BreathingPattern.RELAX_478, vm.uiState.value.breathing.pattern)
        vm.toggleBreathing()
        assertTrue(vm.uiState.value.breathing.isActive)
        vm.toggleBreathing()
        assertFalse(vm.uiState.value.breathing.isActive)

        // Timer start/stop
        vm.startSessionTimer(3)
        assertEquals(180, vm.uiState.value.sessionRemainingSeconds)
        vm.stopSessionTimer()
        assertNull(vm.uiState.value.sessionRemainingSeconds)
    }

    @Test
    fun `scene dock triggers calm ai twilight grove check-in breathe let go grounding and scene selection`() {
        var calmAiClicked = false
        var twilightClicked = false
        var pranaClicked = false
        var heartHealClicked = false
        var dreamMixerClicked = false
        var checkInClicked = false
        var breatheClicked = false
        var letGoClicked = false
        var groundClicked = false
        var selectedScene: SanctuaryScene? = null

        composeTestRule.setContent {
            StressResetTheme {
                SceneDock(
                    activeScene = SanctuaryScene.RIVERSIDE,
                    stressLevel = 7,
                    showStressPanel = false,
                    breathingActive = false,
                    timerActive = false,
                    onSelectScene = { selectedScene = it },
                    onStressChange = {},
                    onToggleStressPanel = {},
                    onOpenCheckIn = { checkInClicked = true },
                    onToggleBreathing = { breatheClicked = true },
                    onOpenLetGo = { letGoClicked = true },
                    onOpenGrounding = { groundClicked = true },
                    onOpenCalmAi = { calmAiClicked = true },
                    onOpenTwilightGrove = { twilightClicked = true },
                    onOpenPranaMirror = { pranaClicked = true },
                    onOpenHeartHeal = { heartHealClicked = true },
                    onOpenDreamMixer = { dreamMixerClicked = true },
                    onOpenTimer = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        listOf(
            "calm_ai_button",
            "twilight_grove_button",
            "prana_mirror_button",
            "heart_heal_button",
            "dream_mixer_button",
            "checkin_button",
            "breathe_button",
            "let_go_button",
            "grounding_button",
        ).forEach { tag ->
            composeTestRule.onNodeWithTag("quick_actions_row")
                .performScrollToNode(hasTestTag(tag))
            composeTestRule.onNodeWithTag(tag).assertIsDisplayed().performClick()
        }
        composeTestRule.onNodeWithTag("scene_card_riverside").performScrollTo().assertIsDisplayed().performClick()

        assertTrue(calmAiClicked)
        assertTrue(twilightClicked)
        assertTrue(pranaClicked)
        assertTrue(heartHealClicked)
        assertTrue(dreamMixerClicked)
        assertTrue(checkInClicked)
        assertTrue(breatheClicked)
        assertTrue(letGoClicked)
        assertTrue(groundClicked)
        assertEquals(SanctuaryScene.RIVERSIDE, selectedScene)
    }

    @Test
    fun `grounding overlay advances through all 5 steps and completes`() {
        var completed = false
        composeTestRule.setContent {
            StressResetTheme {
                GroundingOverlay(
                    accent = SanctuaryScene.LOTUS_LAGOON.accentColor,
                    onComplete = { completed = true },
                    onDismiss = {},
                )
            }
        }
        repeat(5) {
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("grounding_next_button").performClick()
        }
        assertTrue(completed)
    }

    @Test
    fun `check-in sheet submits computed score and recommended scene`() {
        var submittedScore = -1
        var submittedScene: SanctuaryScene? = null

        composeTestRule.setContent {
            StressResetTheme {
                CheckInSheet(
                    initialTab = 0,
                    initialStress = 5,
                    history = emptyList(),
                    accent = SanctuaryScene.AURORA_FJORD.accentColor,
                    onSubmit = { score, scene ->
                        submittedScore = score
                        submittedScene = scene
                    },
                    onClearHistory = {},
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("enter_recommended_scene_button").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(5, submittedScore)
        assertEquals(SanctuaryScene.AURORA_FJORD, submittedScene)
    }

    @Test
    fun `worry release overlay accepts text and starts release animation`() {
        composeTestRule.setContent {
            StressResetTheme {
                WorryReleaseOverlay(
                    accent = SanctuaryScene.COSMIC_NEBULA.accentColor,
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("let_go_input").performTextInput("Feeling stressed about deadlines")
        composeTestRule.onNodeWithTag("release_worry_button").assertIsDisplayed().performClick()
    }

    @Test
    fun `parseAiResetPlan parses structured JSON and clamps minutes`() {
        val raw = """
            {
              "recommendedSceneId": "snowy_cabin",
              "breathingPattern": "RELAX_478",
              "suggestedMinutes": 42,
              "calmTitle": "Warm Hearth Reset",
              "calmMessage": "Thoda ruk kar garam saans lo.",
              "microAffirmation": "Main ab safe aur calm hoon."
            }
        """.trimIndent()

        val plan = parseAiResetPlan(raw)
        assertEquals(SanctuaryScene.SNOWY_CABIN, plan.scene)
        assertEquals(BreathingPattern.RELAX_478, plan.breathingPattern)
        assertEquals(15, plan.suggestedMinutes)
        assertEquals("Warm Hearth Reset", plan.calmTitle)
        assertEquals("Main ab safe aur calm hoon.", plan.microAffirmation)
    }

    @Test
    fun `calm ai overlay renders reset plan and triggers apply callback`() {
        val samplePlan = AiResetPlan(
            scene = SanctuaryScene.LOTUS_LAGOON,
            breathingPattern = BreathingPattern.COHERENT,
            suggestedMinutes = 5,
            calmTitle = "Lotus Twilight Calm",
            calmMessage = "Soft ripples aur slow saans aapka mind shaant karenge.",
            microAffirmation = "Har saans ke saath tension ja rahi hai.",
        )
        var appliedPlan: AiResetPlan? = null

        composeTestRule.setContent {
            StressResetTheme {
                CalmAiOverlay(
                    aiState = CalmAiUiState(
                        activeTab = AiFeatureTab.RESET_PLAN,
                        resetPlanState = ResetPlanUiState.Success(samplePlan),
                    ),
                    activeScene = SanctuaryScene.RIVERSIDE,
                    stressLevel = 7,
                    accent = SanctuaryScene.LOTUS_LAGOON.accentColor,
                    onSelectTab = {},
                    onToggleLanguage = {},
                    onSendChat = {},
                    onClearChat = {},
                    onGenerateResetPlan = {},
                    onApplyResetPlan = { appliedPlan = it },
                    onGenerateSleepStory = {},
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ai_reset_plan_card", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("ai_apply_reset_button").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(SanctuaryScene.LOTUS_LAGOON, appliedPlan?.scene)
    }

    @Test
    fun `twilight grove overlay cycles controls and dismisses`() {
        var dismissed = false
        composeTestRule.mainClock.autoAdvance = false
        try {
            composeTestRule.setContent {
                StressResetTheme {
                    TwilightGroveOverlay(onDismiss = { dismissed = true })
                }
            }
            composeTestRule.mainClock.advanceTimeBy(100L)
            composeTestRule.onNodeWithTag("twilight_firefly_chip").assertIsDisplayed().performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)
            composeTestRule.onNodeWithTag("twilight_tone_chip").assertIsDisplayed().performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)
            composeTestRule.onNodeWithTag("twilight_flow_chip").assertIsDisplayed().performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)
            composeTestRule.onNodeWithTag("twilight_mute_button").assertIsDisplayed().performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)
            composeTestRule.onNodeWithTag("close_twilight_grove_button").assertIsDisplayed().performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)
            assertTrue(dismissed)
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun `prana mirror overlay cycles modes frequencies and dismisses`() {
        var dismissed = false
        composeTestRule.mainClock.autoAdvance = false
        try {
            composeTestRule.setContent {
                StressResetTheme {
                    PranaMirrorOverlay(onDismiss = { dismissed = true })
                }
            }
            composeTestRule.mainClock.advanceTimeBy(100L)
            composeTestRule.onNodeWithTag("prana_mode_chip").assertIsDisplayed().performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)
            composeTestRule.onNodeWithTag("prana_freq_chip").assertIsDisplayed().performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)
            composeTestRule.onNodeWithTag("prana_haptic_button").assertIsDisplayed().performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)
            composeTestRule.onNodeWithTag("prana_mute_button").assertIsDisplayed().performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)
            composeTestRule.onNodeWithTag("close_prana_mirror_button").assertIsDisplayed().performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)
            assertTrue(dismissed)
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
    fun `heart heal overlay switches tabs releases unsent letter and dismisses`() {
        var dismissed = false
        composeTestRule.mainClock.autoAdvance = false
        try {
            composeTestRule.setContent {
                StressResetTheme {
                    HeartHealOverlay(
                        comfortState = SleepStoryUiState.Idle,
                        preferHinglish = true,
                        isVoiceSpeaking = false,
                        onToggleLanguage = {},
                        onGenerateComfort = {},
                        onSpeak = {},
                        onStopVoice = {},
                        onDismiss = { dismissed = true },
                    )
                }
            }
            composeTestRule.mainClock.advanceTimeBy(100L)
            composeTestRule.onNodeWithTag("heal_letter_input").performTextInput("I miss you, wishing us both peace.")
            composeTestRule.mainClock.advanceTimeBy(32L)
            composeTestRule.onNodeWithTag("heal_release_letter_button").assertIsDisplayed().performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)

            listOf("heal_tab_urge", "heal_tab_closure", "heal_tab_comfort").forEach { tag ->
                composeTestRule.onNodeWithTag(tag).performClick()
                composeTestRule.mainClock.advanceTimeBy(32L)
            }
            composeTestRule.onNodeWithTag("heart_heal_mute_button").assertIsDisplayed().performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)
            composeTestRule.onNodeWithTag("close_heart_heal_button").assertIsDisplayed().performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)
            assertTrue(dismissed)
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
    fun `dream mixer overlay applies preset toggles sleep timer and dismisses`() {
        var dismissed = false
        var savedLevels: FloatArray? = null
        composeTestRule.mainClock.autoAdvance = false
        try {
            composeTestRule.setContent {
                StressResetTheme {
                    DreamMixerOverlay(
                        initialLevels = floatArrayOf(0.5f, 0.2f, 0f, 0f, 0f, 0.3f),
                        onSaveLevels = { savedLevels = it },
                        onDismiss = { dismissed = true },
                    )
                }
            }
            composeTestRule.mainClock.advanceTimeBy(100L)
            composeTestRule.onNodeWithTag("mixer_preset_dawn").performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)
            composeTestRule.onNodeWithTag("mixer_sleep_15m").performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)
            composeTestRule.onNodeWithTag("mixer_play_button").assertIsDisplayed().performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)
            composeTestRule.onNodeWithTag("close_dream_mixer_button").assertIsDisplayed().performClick()
            composeTestRule.mainClock.advanceTimeBy(32L)
            assertTrue(dismissed)
            assertTrue(savedLevels != null && savedLevels!![3] > 0.5f)
        } finally {
            composeTestRule.mainClock.autoAdvance = true
        }
    }
}
