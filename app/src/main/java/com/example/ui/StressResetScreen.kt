package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.BreathingOverlay
import com.example.ui.components.CalmAiOverlay
import com.example.ui.components.CalmRippleCanvas
import com.example.ui.components.CheckInSheet
import com.example.ui.components.DreamMixerOverlay
import com.example.ui.components.GroundingOverlay
import com.example.ui.components.HeartHealOverlay
import com.example.ui.components.PranaMirrorOverlay
import com.example.ui.components.SceneDock
import com.example.ui.components.TapRipple
import com.example.ui.components.TwilightGroveOverlay
import com.example.ui.components.WorryReleaseOverlay
import com.example.engine.AmbientAudioEngine
import com.example.engine.CalmVoiceController
import com.example.engine.MotionLookController
import com.example.engine.NatureGLRenderer
import com.example.engine.NatureGLSurfaceView
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MistMuted
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.MistWhite
import com.example.ui.theme.ObsidianBg
import java.util.Locale

@Composable
fun StressResetScreen(
    vm: StressResetViewModel = viewModel(),
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val renderer = remember { NatureGLRenderer() }
    val glView = remember { NatureGLSurfaceView(context, renderer) }
    val audioEngine = remember { AmbientAudioEngine() }
    val voiceController = remember { CalmVoiceController(context) }
    val isVoiceSpeaking by voiceController.isSpeaking.collectAsStateWithLifecycle()
    val voiceGuideEnabled = remember { androidx.compose.runtime.mutableStateOf(false) }
    val ripples = remember { androidx.compose.runtime.mutableStateListOf<TapRipple>() }
    val motionController = remember {
        MotionLookController(context) { yaw, pitch ->
            renderer.updateMotionAngles(yaw, pitch)
        }
    }

    LaunchedEffect(glView) {
        var nextRippleId = 1L
        glView.onCalmTap = { x, y ->
            ripples.add(TapRipple(nextRippleId++, x, y, System.nanoTime()))
            if (ripples.size > 6) ripples.removeAt(0)
        }
    }

    LaunchedEffect(Unit) {
        vm.setMotionAvailability(motionController.isAvailable)
    }

    // Sync state into 3D renderer & audio synthesizer
    val breathPulse = vm.breathPulseValue(state)
    LaunchedEffect(state.activeScene) {
        renderer.targetScene = state.activeScene
        audioEngine.setScene(state.activeScene)
    }
    LaunchedEffect(state.stressLevel) {
        renderer.stressLevel = state.stressLevel
        audioEngine.setStressLevel(state.stressLevel)
    }
    LaunchedEffect(state.vrSplitEnabled) {
        renderer.vrSplitEnabled = state.vrSplitEnabled
    }
    LaunchedEffect(breathPulse) {
        renderer.breathPulse = breathPulse
    }
    LaunchedEffect(state.motionEnabled) {
        renderer.motionActive = state.motionEnabled
        if (state.motionEnabled) motionController.start() else motionController.stop()
    }
    LaunchedEffect(state.audioEnabled, state.showTwilightGrove, state.showPranaMirror, state.showHeartHeal, state.showDreamMixer) {
        if (state.audioEnabled && !state.showTwilightGrove && !state.showPranaMirror && !state.showHeartHeal && !state.showDreamMixer) {
            audioEngine.start()
        } else {
            audioEngine.stop()
        }
    }
    val currentPhaseLabel = stringResource(state.breathing.phase.labelRes)
    LaunchedEffect(state.breathing.isActive, state.breathing.phase, state.breathing.cycleCount, voiceGuideEnabled.value) {
        if (state.breathing.isActive && voiceGuideEnabled.value) {
            voiceController.speakCue(currentPhaseLabel)
        }
    }

    // Proper lifecycle handling for OpenGL, Sensors, AudioTrack, and TTS
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    glView.onResume()
                    if (vm.uiState.value.motionEnabled) motionController.start()
                    if (vm.uiState.value.audioEnabled &&
                        !vm.uiState.value.showTwilightGrove &&
                        !vm.uiState.value.showPranaMirror &&
                        !vm.uiState.value.showHeartHeal &&
                        !vm.uiState.value.showDreamMixer
                    ) audioEngine.start()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    glView.onPause()
                    motionController.stop()
                    audioEngine.stop()
                    voiceController.stop()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            motionController.stop()
            audioEngine.stop()
            voiceController.release()
        }
    }

    // Back exits Zen mode gracefully
    BackHandler(
        enabled = state.zenMode &&
            !state.showCheckInSheet &&
            !state.showTimerSheet &&
            !state.showCalmAiSheet &&
            !state.showTwilightGrove &&
            !state.showPranaMirror &&
            !state.showHeartHeal &&
            !state.showDreamMixer
    ) {
        vm.toggleZenMode()
    }

    val accent = state.activeScene.accentColor

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        // Full-bleed live OpenGL ES 2.0 3D Nature World
        AndroidView(
            factory = { glView },
            modifier = Modifier.fillMaxSize(),
        )

        // Tactile luminous ripple bursts when user taps anywhere in the 3D scene
        CalmRippleCanvas(
            ripples = ripples,
            accent = accent,
            onPrune = { now ->
                ripples.removeAll { (now - it.startNanos) > 1_600_000_000L }
            },
        )

        // Subtle top & bottom gradient scrims so glass text stays effortlessly legible
        if (!state.zenMode && !state.vrSplitEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.56f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
                        )
                    )
            )
        }

        // Subtle center divider line when in VR Split-Screen mode
        if (state.vrSplitEnabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(2.dp)
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
            )
        }

        // Top Bar Controls
        AnimatedVisibility(
            visible = !state.zenMode,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
            ) {
                // Active Scene Title & Hint
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(state.activeScene.nameRes),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MistWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (state.sessionRemainingSeconds != null) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accent.copy(alpha = 0.24f),
                                border = BorderStroke(1.dp, accent),
                                modifier = Modifier.clickable { vm.stopSessionTimer() },
                            ) {
                                Text(
                                    text = formatSeconds(state.sessionRemainingSeconds!!),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MistWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = if (state.motionEnabled) {
                            stringResource(R.string.motion_hint_gyro)
                        } else {
                            stringResource(R.string.motion_hint_drag)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MistSecondary.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Compact Glass Icon Controls (all >= 48dp touch target)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassIconToggle(
                        icon = if (state.audioEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                        contentDescription = stringResource(
                            if (state.audioEnabled) R.string.action_sound_on else R.string.action_sound_off
                        ),
                        active = state.audioEnabled,
                        accent = accent,
                        onClick = vm::toggleAudio,
                        testTag = "toggle_audio_button",
                    )
                    GlassIconToggle(
                        icon = Icons.Rounded.Explore,
                        contentDescription = stringResource(
                            if (state.motionEnabled) R.string.action_motion_on else R.string.action_enable_motion
                        ),
                        active = state.motionEnabled,
                        accent = accent,
                        enabled = state.motionAvailable,
                        onClick = vm::toggleMotion,
                        testTag = "toggle_motion_button",
                    )
                    GlassIconToggle(
                        icon = Icons.Rounded.ViewInAr,
                        contentDescription = stringResource(
                            if (state.vrSplitEnabled) R.string.action_vr_split else R.string.action_mono_view
                        ),
                        active = state.vrSplitEnabled,
                        accent = accent,
                        onClick = vm::toggleVrSplit,
                        testTag = "toggle_vr_button",
                    )
                    GlassIconToggle(
                        icon = Icons.Rounded.VisibilityOff,
                        contentDescription = stringResource(R.string.action_zen_mode),
                        active = false,
                        accent = accent,
                        onClick = vm::toggleZenMode,
                        testTag = "toggle_zen_button",
                    )
                }
            }
        }

        // Floating Recenter Pill (when motion is on)
        AnimatedVisibility(
            visible = state.motionEnabled && !state.zenMode && !state.breathing.isActive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 74.dp, end = 16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = GlassSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .height(48.dp)
                    .clickable {
                        motionController.recenter()
                        renderer.recenterCamera()
                    }
                    .testTag("recenter_view_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_recenter),
                        style = MaterialTheme.typography.labelMedium,
                        color = MistWhite,
                    )
                }
            }
        }

        // Floating Exit Zen button when in Zen Mode
        AnimatedVisibility(
            visible = state.zenMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(14.dp),
        ) {
            GlassIconToggle(
                icon = Icons.Rounded.Visibility,
                contentDescription = stringResource(R.string.action_exit_zen),
                active = true,
                accent = accent,
                onClick = vm::toggleZenMode,
                testTag = "exit_zen_button",
            )
        }

        // Floating AI Personalized Affirmation Pill
        val activeAffirmation = state.activeAffirmation
        AnimatedVisibility(
            visible = !activeAffirmation.isNullOrBlank() && !state.zenMode && !state.showCalmAiSheet,
            enter = fadeIn() + slideInVertically { -it / 3 },
            exit = fadeOut() + slideOutVertically { -it / 3 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 74.dp, start = 18.dp, end = 18.dp),
        ) {
            if (!activeAffirmation.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = GlassSurfaceElevated,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .testTag("active_affirmation_pill"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    ) {
                        Text(
                            text = activeAffirmation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MistWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = vm::clearAffirmation,
                            modifier = Modifier.testTag("dismiss_affirmation_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.ai_dismiss_affirmation),
                                tint = MistSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // Centered Breathing Pacer Overlay
        BreathingOverlay(
            state = state.breathing,
            pulse = breathPulse,
            accent = accent,
            zenMode = state.zenMode,
            onSelectPattern = vm::setBreathingPattern,
            onToggleHaptics = vm::toggleHaptics,
            onClose = {
                voiceController.stop()
                vm.toggleBreathing()
            },
            voiceCueEnabled = voiceGuideEnabled.value,
            onToggleVoiceCue = {
                val next = !voiceGuideEnabled.value
                voiceGuideEnabled.value = next
                if (!next) voiceController.stop()
            },
            modifier = Modifier.align(Alignment.Center).padding(bottom = 36.dp),
        )

        // Bottom Frosted Scene & Controls Dock
        AnimatedVisibility(
            visible = !state.zenMode,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            SceneDock(
                activeScene = state.activeScene,
                stressLevel = state.stressLevel,
                showStressPanel = state.showStressPanel,
                breathingActive = state.breathing.isActive,
                timerActive = state.sessionRemainingSeconds != null,
                onSelectScene = vm::selectScene,
                onStressChange = vm::setStressLevel,
                onToggleStressPanel = vm::toggleStressPanel,
                onOpenCheckIn = { vm.openCheckIn(initialTab = 0) },
                onToggleBreathing = vm::toggleBreathing,
                onOpenLetGo = vm::openLetGo,
                onOpenGrounding = vm::openGrounding,
                onOpenCalmAi = { vm.openCalmAi() },
                onOpenTwilightGrove = vm::openTwilightGrove,
                onOpenPranaMirror = vm::openPranaMirror,
                onOpenHeartHeal = vm::openHeartHeal,
                onOpenDreamMixer = vm::openDreamMixer,
                onOpenTimer = vm::openTimerSheet,
            )
        }

        // Ephemeral Worry Release Overlay ("Let Go")
        if (state.showLetGoSheet) {
            WorryReleaseOverlay(
                accent = accent,
                onDismiss = vm::dismissLetGo,
            )
        }

        // 5-4-3-2-1 Sensory Grounding Mode
        if (state.showGroundingSheet) {
            GroundingOverlay(
                accent = accent,
                onComplete = vm::completeGrounding,
                onDismiss = vm::dismissGrounding,
            )
        }

        // Calm AI Companion (Coach Chat, Personalized 3D Reset, Sleep Visualization)
        if (state.showCalmAiSheet) {
            CalmAiOverlay(
                aiState = state.calmAi,
                activeScene = state.activeScene,
                stressLevel = state.stressLevel,
                accent = accent,
                onSelectTab = vm::selectAiTab,
                onToggleLanguage = vm::setAiPreferHinglish,
                onSendChat = vm::sendCalmChatMessage,
                onClearChat = vm::clearAiChat,
                onGenerateResetPlan = vm::generateResetPlan,
                onApplyResetPlan = vm::applyResetPlan,
                onGenerateSleepStory = vm::generateSleepStory,
                onDismiss = {
                    voiceController.stop()
                    vm.dismissCalmAi()
                },
                isVoiceSpeaking = isVoiceSpeaking,
                onSpeakText = { text ->
                    voiceController.speak(text, preferHinglish = state.calmAi.preferHinglish)
                },
                onStopVoice = voiceController::stop,
            )
        }

        // Interactive Twilight Grove (Light-Weaving Fireflies & Wind Chimes)
        if (state.showTwilightGrove) {
            TwilightGroveOverlay(onDismiss = vm::dismissTwilightGrove)
        }

        // Interactive Prana Mirror (Live Breath/Hum + Tilt Gravity + Sacred Cymatics)
        if (state.showPranaMirror) {
            PranaMirrorOverlay(onDismiss = vm::dismissPranaMirror)
        }

        // Heart Heal Sanctuary (Breakup Recovery, Unsent Letter, 60s No-Contact, Closure & Comfort AI)
        if (state.showHeartHeal) {
            HeartHealOverlay(
                comfortState = state.calmAi.heartComfortState,
                preferHinglish = state.calmAi.preferHinglish,
                isVoiceSpeaking = isVoiceSpeaking,
                onToggleLanguage = vm::setAiPreferHinglish,
                onGenerateComfort = vm::generateHeartComfortNote,
                onSpeak = { text ->
                    voiceController.speak(text, preferHinglish = state.calmAi.preferHinglish)
                },
                onStopVoice = voiceController::stop,
                onDismiss = {
                    voiceController.stop()
                    vm.dismissHeartHeal()
                },
            )
        }

        // Dream Mixer (6-Layer Custom Nature & Sleep Sound Studio with Sleep Fade-Out)
        if (state.showDreamMixer) {
            DreamMixerOverlay(
                initialLevels = remember { vm.loadMixerLevels() },
                onSaveLevels = vm::saveMixerLevels,
                onDismiss = vm::dismissDreamMixer,
            )
        }

        // Timer Selection Dialog Overlay
        if (state.showTimerSheet) {
            TimerPickerOverlay(
                selectedMinutes = state.selectedSessionMinutes,
                remainingSeconds = state.sessionRemainingSeconds,
                accent = accent,
                onStart = vm::startSessionTimer,
                onStop = vm::stopSessionTimer,
                onDismiss = vm::dismissTimerSheet,
            )
        }

        // Session Complete Overlay
        if (state.showSessionComplete) {
            SessionCompleteOverlay(
                minutes = state.completedSessionMinutes,
                accent = accent,
                onCheckIn = { vm.openCheckIn(initialTab = 0) },
                onDismiss = vm::dismissSessionComplete,
            )
        }

        // On-Device Wellness Check-In & Local History Modal
        if (state.showCheckInSheet) {
            CheckInSheet(
                initialTab = state.checkInInitialTab,
                initialStress = state.stressLevel,
                history = state.history,
                accent = accent,
                isAfterSession = state.completedSessionMinutes > 0,
                onSubmit = { score, recScene ->
                    vm.submitCheckIn(score, recScene, isAfterSession = state.completedSessionMinutes > 0)
                },
                onClearHistory = vm::clearHistory,
                onDismiss = vm::dismissCheckIn,
            )
        }
    }
}

@Composable
private fun GlassIconToggle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    accent: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = CircleShape,
        color = if (active) accent.copy(alpha = 0.25f) else GlassSurface,
        border = BorderStroke(1.dp, if (active) accent else GlassBorder),
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.testTag(testTag),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = when {
                    !enabled -> MistMuted.copy(alpha = 0.5f)
                    active -> accent
                    else -> MistWhite
                },
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun TimerPickerOverlay(
    selectedMinutes: Int,
    remainingSeconds: Int?,
    accent: Color,
    onStart: (Int) -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val options = listOf(1, 3, 5, 10, 15)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onDismiss),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = GlassSurfaceElevated,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {},
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = accent)
                        Spacer(Modifier.width(8.dp))
                        Text("Reset Session Timer", style = MaterialTheme.typography.titleLarge, color = MistWhite)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = MistSecondary)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    options.forEach { mins ->
                        val active = mins == selectedMinutes
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(1.dp, if (active) accent else GlassBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { onStart(mins) }
                                .testTag("timer_option_${mins}m"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${mins}m",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MistWhite,
                                )
                            }
                        }
                    }
                }
                if (remainingSeconds != null) {
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onStop()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White.copy(alpha = 0.14f),
                            contentColor = MistWhite,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text("${stringResource(R.string.action_stop_session)} (${formatSeconds(remainingSeconds)})")
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionCompleteOverlay(
    minutes: Int,
    accent: Color,
    onCheckIn: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.58f))
            .clickable(onClick = onDismiss),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = GlassSurfaceElevated,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {},
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp),
            ) {
                Text(
                    text = stringResource(R.string.session_complete_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MistWhite,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$minutes min calm session saved locally",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.session_complete_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistSecondary,
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onCheckIn,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Text(stringResource(R.string.session_complete_checkin), style = MaterialTheme.typography.labelLarge)
                }
                TextButton(onClick = onDismiss) {
                    Text("Stay in Scene", color = MistSecondary)
                }
            }
        }
    }
}

private fun formatSeconds(total: Int): String {
    val mins = total / 60
    val secs = total % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
}
