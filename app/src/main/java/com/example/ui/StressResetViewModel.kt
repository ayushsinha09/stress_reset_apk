package com.example.ui

import android.app.Application
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiFeatureTab
import com.example.ai.AiResetPlan
import com.example.ai.CalmAiRepository
import com.example.ai.CalmChatMessage
import com.example.ai.ChatRole
import com.example.ai.ResetPlanUiState
import com.example.ai.SleepStoryUiState
import com.example.data.AppUiState
import com.example.data.BreathPhase
import com.example.data.BreathingPattern
import com.example.data.CheckInRecord
import com.example.data.SanctuaryScene
import com.example.data.WellnessRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val AI_VM_TAG = "StressResetAI"

class StressResetViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WellnessRepository(application.applicationContext)
    private val aiRepository = CalmAiRepository()

    private val _uiState = MutableStateFlow(
        AppUiState(
            activeScene = repository.loadLastScene(),
            stressLevel = repository.loadLastStress(),
            history = repository.loadHistory(),
            breathing = AppUiState().breathing.copy(
                hapticsEnabled = repository.loadHapticsEnabled()
            ),
        )
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private var breathingJob: Job? = null
    private var timerJob: Job? = null
    private var chatJob: Job? = null
    private var resetPlanJob: Job? = null
    private var storyJob: Job? = null
    private var heartComfortJob: Job? = null
    private var nextChatId = 1L

    fun selectScene(scene: SanctuaryScene) {
        repository.saveLastScene(scene)
        _uiState.update { it.copy(activeScene = scene) }
    }

    fun setStressLevel(level: Int) {
        val clamped = level.coerceIn(1, 10)
        repository.saveLastStress(clamped)
        _uiState.update { it.copy(stressLevel = clamped) }
    }

    fun setMotionAvailability(available: Boolean) {
        _uiState.update {
            it.copy(
                motionAvailable = available,
                motionEnabled = if (available) it.motionEnabled else false,
            )
        }
    }

    fun toggleMotion() {
        _uiState.update {
            if (!it.motionAvailable) it
            else it.copy(motionEnabled = !it.motionEnabled)
        }
    }

    fun toggleAudio() {
        _uiState.update { it.copy(audioEnabled = !it.audioEnabled) }
    }

    fun toggleVrSplit() {
        _uiState.update { it.copy(vrSplitEnabled = !it.vrSplitEnabled) }
    }

    fun toggleZenMode() {
        _uiState.update {
            it.copy(
                zenMode = !it.zenMode,
                showStressPanel = false,
            )
        }
    }

    fun toggleStressPanel() {
        _uiState.update { it.copy(showStressPanel = !it.showStressPanel) }
    }

    fun openCheckIn(initialTab: Int = 0) {
        _uiState.update {
            it.copy(
                showCheckInSheet = true,
                checkInInitialTab = initialTab,
                showStressPanel = false,
                showTimerSheet = false,
                showSessionComplete = false,
            )
        }
    }

    fun dismissCheckIn() {
        _uiState.update { it.copy(showCheckInSheet = false) }
    }

    fun openLetGo() {
        _uiState.update {
            it.copy(
                showLetGoSheet = true,
                showGroundingSheet = false,
                showCheckInSheet = false,
                showTimerSheet = false,
                showStressPanel = false,
            )
        }
    }

    fun dismissLetGo() {
        _uiState.update { it.copy(showLetGoSheet = false) }
    }

    fun openGrounding() {
        _uiState.update {
            it.copy(
                showGroundingSheet = true,
                showLetGoSheet = false,
                showCheckInSheet = false,
                showTimerSheet = false,
                showStressPanel = false,
            )
        }
    }

    fun dismissGrounding() {
        _uiState.update { it.copy(showGroundingSheet = false) }
    }

    fun completeGrounding() {
        val nextStress = (_uiState.value.stressLevel - 2).coerceAtLeast(1)
        repository.saveLastStress(nextStress)
        _uiState.update {
            it.copy(
                stressLevel = nextStress,
                showGroundingSheet = false,
            )
        }
    }

    // Calm AI Companion (Firebase AI Logic)
    fun openCalmAi(initialTab: AiFeatureTab? = null) {
        _uiState.update {
            it.copy(
                showCalmAiSheet = true,
                showCheckInSheet = false,
                showLetGoSheet = false,
                showGroundingSheet = false,
                showTimerSheet = false,
                showStressPanel = false,
                calmAi = if (initialTab != null) it.calmAi.copy(activeTab = initialTab) else it.calmAi,
            )
        }
    }

    fun dismissCalmAi() {
        _uiState.update { it.copy(showCalmAiSheet = false) }
    }

    fun openTwilightGrove() {
        _uiState.update {
            it.copy(
                showTwilightGrove = true,
                showPranaMirror = false,
                showHeartHeal = false,
                showDreamMixer = false,
                showCalmAiSheet = false,
                showCheckInSheet = false,
                showLetGoSheet = false,
                showGroundingSheet = false,
                showTimerSheet = false,
                showStressPanel = false,
            )
        }
    }

    fun dismissTwilightGrove() {
        _uiState.update { it.copy(showTwilightGrove = false) }
    }

    fun openPranaMirror() {
        _uiState.update {
            it.copy(
                showPranaMirror = true,
                showTwilightGrove = false,
                showHeartHeal = false,
                showDreamMixer = false,
                showCalmAiSheet = false,
                showCheckInSheet = false,
                showLetGoSheet = false,
                showGroundingSheet = false,
                showTimerSheet = false,
                showStressPanel = false,
            )
        }
    }

    fun dismissPranaMirror() {
        _uiState.update { it.copy(showPranaMirror = false) }
    }

    fun openHeartHeal() {
        _uiState.update {
            it.copy(
                showHeartHeal = true,
                showTwilightGrove = false,
                showPranaMirror = false,
                showDreamMixer = false,
                showCalmAiSheet = false,
                showCheckInSheet = false,
                showLetGoSheet = false,
                showGroundingSheet = false,
                showTimerSheet = false,
                showStressPanel = false,
            )
        }
    }

    fun dismissHeartHeal() {
        _uiState.update { it.copy(showHeartHeal = false) }
    }

    fun openDreamMixer() {
        _uiState.update {
            it.copy(
                showDreamMixer = true,
                showTwilightGrove = false,
                showPranaMirror = false,
                showHeartHeal = false,
                showCalmAiSheet = false,
                showCheckInSheet = false,
                showLetGoSheet = false,
                showGroundingSheet = false,
                showTimerSheet = false,
                showStressPanel = false,
            )
        }
    }

    fun dismissDreamMixer() {
        _uiState.update { it.copy(showDreamMixer = false) }
    }

    fun loadMixerLevels(): FloatArray = repository.loadMixerLevels()

    fun saveMixerLevels(levels: FloatArray) = repository.saveMixerLevels(levels)

    fun selectAiTab(tab: AiFeatureTab) {
        _uiState.update { it.copy(calmAi = it.calmAi.copy(activeTab = tab)) }
    }

    fun setAiPreferHinglish(preferHinglish: Boolean) {
        _uiState.update { it.copy(calmAi = it.calmAi.copy(preferHinglish = preferHinglish)) }
    }

    fun clearAffirmation() {
        _uiState.update { it.copy(activeAffirmation = null) }
    }

    fun clearAiChat() {
        chatJob?.cancel()
        _uiState.update {
            it.copy(
                calmAi = it.calmAi.copy(
                    chatMessages = emptyList(),
                    isChatStreaming = false,
                    chatError = null,
                )
            )
        }
    }

    fun sendCalmChatMessage(rawText: String) {
        val message = rawText.trim()
        if (message.isEmpty() || _uiState.value.calmAi.isChatStreaming) return

        val snapshot = _uiState.value
        val historyBefore = snapshot.calmAi.chatMessages
        val userMsg = CalmChatMessage(id = nextChatId++, role = ChatRole.USER, text = message)
        val modelMsgId = nextChatId++
        val placeholder = CalmChatMessage(id = modelMsgId, role = ChatRole.MODEL, text = "", isStreaming = true)

        _uiState.update {
            it.copy(
                calmAi = it.calmAi.copy(
                    chatMessages = it.calmAi.chatMessages + userMsg + placeholder,
                    isChatStreaming = true,
                    chatError = null,
                )
            )
        }

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            try {
                val finalText = aiRepository.streamCoachReply(
                    historyMessages = historyBefore,
                    userMessage = message,
                    activeSceneId = snapshot.activeScene.id,
                    stressLevel = snapshot.stressLevel,
                    onPartial = { partial ->
                        _uiState.update { state ->
                            state.copy(
                                calmAi = state.calmAi.copy(
                                    chatMessages = state.calmAi.chatMessages.map { item ->
                                        if (item.id == modelMsgId) item.copy(text = partial, isStreaming = true) else item
                                    }
                                )
                            )
                        }
                    },
                )
                if (finalText.isBlank()) {
                    _uiState.update { state ->
                        state.copy(
                            calmAi = state.calmAi.copy(
                                chatMessages = state.calmAi.chatMessages.filterNot { it.id == modelMsgId },
                                isChatStreaming = false,
                                chatError = "Calm AI returned an empty reply. Please try again.",
                            )
                        )
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            calmAi = state.calmAi.copy(
                                chatMessages = state.calmAi.chatMessages.map { item ->
                                    if (item.id == modelMsgId) item.copy(text = finalText, isStreaming = false) else item
                                },
                                isChatStreaming = false,
                            )
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Calm AI chat timed out", e)
                _uiState.update { state ->
                    state.copy(
                        calmAi = state.calmAi.copy(
                            chatMessages = state.calmAi.chatMessages.filterNot { it.id == modelMsgId && it.text.isBlank() }
                                .map { if (it.id == modelMsgId) it.copy(isStreaming = false) else it },
                            isChatStreaming = false,
                            chatError = "Response timed out. Please check your connection and try again.",
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Calm AI chat failed", e)
                _uiState.update { state ->
                    state.copy(
                        calmAi = state.calmAi.copy(
                            chatMessages = state.calmAi.chatMessages.filterNot { it.id == modelMsgId && it.text.isBlank() }
                                .map { if (it.id == modelMsgId) it.copy(isStreaming = false) else it },
                            isChatStreaming = false,
                            chatError = e.localizedMessage ?: "Unable to reach Calm AI right now.",
                        )
                    )
                }
            }
        }
    }

    fun generateResetPlan(moodInput: String) {
        val snapshot = _uiState.value
        _uiState.update { it.copy(calmAi = it.calmAi.copy(resetPlanState = ResetPlanUiState.Loading)) }

        resetPlanJob?.cancel()
        resetPlanJob = viewModelScope.launch {
            try {
                val plan = aiRepository.generateResetPlan(
                    moodInput = moodInput,
                    stressLevel = snapshot.stressLevel,
                    recentHistory = snapshot.history,
                    preferHinglish = snapshot.calmAi.preferHinglish,
                )
                _uiState.update { it.copy(calmAi = it.calmAi.copy(resetPlanState = ResetPlanUiState.Success(plan))) }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Reset plan timed out", e)
                _uiState.update {
                    it.copy(
                        calmAi = it.calmAi.copy(
                            resetPlanState = ResetPlanUiState.Error("Plan generation timed out. Please try again.")
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Reset plan generation failed", e)
                _uiState.update {
                    it.copy(
                        calmAi = it.calmAi.copy(
                            resetPlanState = ResetPlanUiState.Error(
                                e.localizedMessage ?: "Could not generate your reset plan."
                            )
                        )
                    )
                }
            }
        }
    }

    fun applyResetPlan(plan: AiResetPlan) {
        repository.saveLastScene(plan.scene)
        _uiState.update {
            it.copy(
                activeScene = plan.scene,
                audioEnabled = true,
                showCalmAiSheet = false,
                activeAffirmation = plan.microAffirmation,
            )
        }
        startBreathing(plan.breathingPattern)
        startSessionTimer(plan.suggestedMinutes)
    }

    fun generateSleepStory(theme: String) {
        val snapshot = _uiState.value
        _uiState.update { it.copy(calmAi = it.calmAi.copy(sleepStoryState = SleepStoryUiState.Loading)) }

        storyJob?.cancel()
        storyJob = viewModelScope.launch {
            try {
                val text = aiRepository.streamSleepStory(
                    theme = theme,
                    sceneId = snapshot.activeScene.id,
                    preferHinglish = snapshot.calmAi.preferHinglish,
                    onPartial = { partial ->
                        _uiState.update {
                            it.copy(calmAi = it.calmAi.copy(sleepStoryState = SleepStoryUiState.Streaming(partial)))
                        }
                    },
                )
                if (text.isBlank()) {
                    _uiState.update {
                        it.copy(
                            calmAi = it.calmAi.copy(
                                sleepStoryState = SleepStoryUiState.Error("Visualization came back empty. Try again.")
                            )
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(calmAi = it.calmAi.copy(sleepStoryState = SleepStoryUiState.Success(text)))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Sleep story timed out", e)
                _uiState.update {
                    it.copy(
                        calmAi = it.calmAi.copy(
                            sleepStoryState = SleepStoryUiState.Error("Story generation timed out. Please try again.")
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Sleep story failed", e)
                _uiState.update {
                    it.copy(
                        calmAi = it.calmAi.copy(
                            sleepStoryState = SleepStoryUiState.Error(
                                e.localizedMessage ?: "Could not generate visualization."
                            )
                        )
                    )
                }
            }
        }
    }

    fun generateHeartComfortNote(feelingPrompt: String) {
        val preferHinglish = _uiState.value.calmAi.preferHinglish
        _uiState.update {
            it.copy(calmAi = it.calmAi.copy(heartComfortState = SleepStoryUiState.Loading))
        }
        heartComfortJob?.cancel()
        heartComfortJob = viewModelScope.launch {
            try {
                val text = aiRepository.streamHeartComfortNote(
                    feelingPrompt = feelingPrompt,
                    preferHinglish = preferHinglish,
                    onPartial = { partial ->
                        _uiState.update {
                            it.copy(
                                calmAi = it.calmAi.copy(
                                    heartComfortState = SleepStoryUiState.Streaming(partial)
                                )
                            )
                        }
                    },
                )
                if (text.isBlank()) {
                    _uiState.update {
                        it.copy(
                            calmAi = it.calmAi.copy(
                                heartComfortState = SleepStoryUiState.Error(
                                    "Could not generate a comfort note right now. Please try again."
                                )
                            )
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            calmAi = it.calmAi.copy(
                                heartComfortState = SleepStoryUiState.Success(text)
                            )
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Heart comfort note timed out", e)
                _uiState.update {
                    it.copy(
                        calmAi = it.calmAi.copy(
                            heartComfortState = SleepStoryUiState.Error(
                                "Connection felt slow. Breathe gently with the rain and try again."
                            )
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Heart comfort note failed", e)
                _uiState.update {
                    it.copy(
                        calmAi = it.calmAi.copy(
                            heartComfortState = SleepStoryUiState.Error(
                                e.localizedMessage ?: "Could not reach Calm AI right now."
                            )
                        )
                    )
                }
            }
        }
    }

    fun submitCheckIn(score: Int, recommendedScene: SanctuaryScene, isAfterSession: Boolean) {
        val clamped = score.coerceIn(1, 10)
        val record = CheckInRecord(
            timestampMillis = System.currentTimeMillis(),
            stressScore = clamped,
            sceneId = recommendedScene.id,
            sessionMinutes = if (isAfterSession) _uiState.value.completedSessionMinutes else 0,
            isAfterSession = isAfterSession,
        )
        val updatedHistory = repository.addRecord(record)
        repository.saveLastStress(clamped)
        repository.saveLastScene(recommendedScene)
        _uiState.update {
            it.copy(
                stressLevel = clamped,
                activeScene = recommendedScene,
                history = updatedHistory,
                showCheckInSheet = false,
            )
        }
    }

    fun clearHistory() {
        repository.clearHistory()
        _uiState.update { it.copy(history = emptyList()) }
    }

    // Breathing pacer
    fun toggleBreathing() {
        if (_uiState.value.breathing.isActive) {
            stopBreathing()
        } else {
            startBreathing(_uiState.value.breathing.pattern)
        }
    }

    fun setBreathingPattern(pattern: BreathingPattern) {
        _uiState.update { it.copy(breathing = it.breathing.copy(pattern = pattern)) }
        if (_uiState.value.breathing.isActive) {
            startBreathing(pattern)
        }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.breathing.hapticsEnabled
        repository.saveHapticsEnabled(next)
        _uiState.update { it.copy(breathing = it.breathing.copy(hapticsEnabled = next)) }
    }

    private fun startBreathing(pattern: BreathingPattern) {
        breathingJob?.cancel()
        _uiState.update {
            it.copy(
                showStressPanel = false,
                breathing = it.breathing.copy(
                    isActive = true,
                    pattern = pattern,
                    phase = BreathPhase.INHALE,
                    phaseProgress = 0f,
                    secondsLeftInPhase = pattern.inhaleSec,
                    cycleCount = 0,
                ),
            )
        }
        breathingJob = viewModelScope.launch {
            val phases = buildList {
                add(BreathPhase.INHALE to pattern.inhaleSec)
                if (pattern.holdAfterInhaleSec > 0) add(BreathPhase.HOLD to pattern.holdAfterInhaleSec)
                add(BreathPhase.EXHALE to pattern.exhaleSec)
                if (pattern.holdAfterExhaleSec > 0) add(BreathPhase.REST to pattern.holdAfterExhaleSec)
            }
            var cycle = 0
            while (true) {
                for ((phase, durationSec) in phases) {
                    pulseHaptic(phase)
                    val totalMs = durationSec * 1000L
                    var elapsed = 0L
                    val stepMs = 40L
                    while (elapsed < totalMs) {
                        val progress = (elapsed.toFloat() / totalMs).coerceIn(0f, 1f)
                        val secsLeft = ((totalMs - elapsed + 999L) / 1000L).toInt().coerceAtLeast(1)
                        _uiState.update {
                            it.copy(
                                breathing = it.breathing.copy(
                                    phase = phase,
                                    phaseProgress = progress,
                                    secondsLeftInPhase = secsLeft,
                                    cycleCount = cycle,
                                )
                            )
                        }
                        delay(stepMs)
                        elapsed += stepMs
                    }
                }
                cycle++
            }
        }
    }

    private fun stopBreathing() {
        breathingJob?.cancel()
        breathingJob = null
        _uiState.update {
            it.copy(
                breathing = it.breathing.copy(
                    isActive = false,
                    phaseProgress = 0f,
                )
            )
        }
    }

    private fun pulseHaptic(phase: BreathPhase) {
        if (!_uiState.value.breathing.hapticsEnabled) return
        val ctx = getApplication<Application>().applicationContext
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Vibrator::class.java)
        }
        if (vibrator?.hasVibrator() != true) return
        val duration = when (phase) {
            BreathPhase.INHALE -> 45L
            BreathPhase.EXHALE -> 70L
            else -> 25L
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(duration, 80))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(duration)
        }
    }

    // Session Timer
    fun openTimerSheet() {
        _uiState.update { it.copy(showTimerSheet = true, showStressPanel = false) }
    }

    fun dismissTimerSheet() {
        _uiState.update { it.copy(showTimerSheet = false) }
    }

    fun startSessionTimer(minutes: Int) {
        timerJob?.cancel()
        val totalSeconds = minutes.coerceAtLeast(1) * 60
        _uiState.update {
            it.copy(
                showTimerSheet = false,
                selectedSessionMinutes = minutes,
                completedSessionMinutes = minutes,
                sessionRemainingSeconds = totalSeconds,
                showSessionComplete = false,
            )
        }
        timerJob = viewModelScope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _uiState.update { it.copy(sessionRemainingSeconds = remaining) }
            }
            val record = CheckInRecord(
                timestampMillis = System.currentTimeMillis(),
                stressScore = _uiState.value.stressLevel,
                sceneId = _uiState.value.activeScene.id,
                sessionMinutes = minutes,
                isAfterSession = true,
            )
            val updated = repository.addRecord(record)
            _uiState.update {
                it.copy(
                    sessionRemainingSeconds = null,
                    showSessionComplete = true,
                    history = updated,
                )
            }
            pulseHaptic(BreathPhase.EXHALE)
        }
    }

    fun stopSessionTimer() {
        timerJob?.cancel()
        timerJob = null
        _uiState.update { it.copy(sessionRemainingSeconds = null) }
    }

    fun dismissSessionComplete() {
        _uiState.update { it.copy(showSessionComplete = false) }
    }

    /** Normalized 0..1 visual pulse used by both Breathing Ring and 3D Camera FOV. */
    fun breathPulseValue(state: AppUiState): Float {
        if (!state.breathing.isActive) return 0f
        val p = state.breathing.phaseProgress
        return when (state.breathing.phase) {
            BreathPhase.INHALE -> p
            BreathPhase.HOLD -> 1f
            BreathPhase.EXHALE -> 1f - p
            BreathPhase.REST -> 0f
        }
    }

    override fun onCleared() {
        breathingJob?.cancel()
        timerJob?.cancel()
        chatJob?.cancel()
        resetPlanJob?.cancel()
        storyJob?.cancel()
        heartComfortJob?.cancel()
        super.onCleared()
    }
}
