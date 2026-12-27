package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.ScreenRotationAlt
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.engine.PranaAudioEngine
import com.example.engine.PranaBreathSensor
import com.example.engine.PranaFrequency
import com.example.engine.PranaResonancePhase
import com.example.engine.PranaTiltSensor
import com.example.engine.classifyPranaResonance
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.MistWhite
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class PranaVisualMode(@StringRes val labelRes: Int) {
    MANDALA(R.string.prana_mode_mandala),
    LOTUS(R.string.prana_mode_lotus),
    PORTAL(R.string.prana_mode_portal),
    AURORA(R.string.prana_mode_aurora);

    fun next(): PranaVisualMode = entries[(ordinal + 1) % entries.size]
}

@Composable
fun PranaMirrorOverlay(
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current

    val breathSensor = remember { PranaBreathSensor() }
    val tiltSensor = remember { PranaTiltSensor(context) }
    val audioEngine = remember { PranaAudioEngine() }

    val vibrator: Vibrator? = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
    }

    var visualMode by remember { mutableStateOf(PranaVisualMode.MANDALA) }
    var frequency by remember { mutableStateOf(PranaFrequency.HZ_432) }
    var muted by remember { mutableStateOf(false) }
    var hapticsEnabled by remember { mutableStateOf(true) }
    var micEnabled by remember { mutableStateOf(false) }
    var micDenied by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            micDenied = false
            micEnabled = breathSensor.start()
        } else {
            micEnabled = false
            micDenied = true
        }
    }

    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var simTime by remember { mutableFloatStateOf(0f) }
    var smoothEnergy by remember { mutableFloatStateOf(0f) }
    var detectedHz by remember { mutableFloatStateOf(0f) }
    var isHum by remember { mutableStateOf(false) }
    var flowSeconds by remember { mutableIntStateOf(0) }
    var touchActive by remember { mutableStateOf(false) }
    var touchPos by remember { mutableStateOf(Offset.Zero) }
    var touchEnergy by remember { mutableFloatStateOf(0f) }
    var manualTiltX by remember { mutableFloatStateOf(0f) }
    var manualTiltY by remember { mutableFloatStateOf(0f) }

    val rng = remember { Random(9911) }
    val particles = remember {
        mutableStateListOf<PranaParticle>().apply {
            repeat(120) {
                add(
                    PranaParticle(
                        x = rng.nextFloat() * 1080f,
                        y = rng.nextFloat() * 2100f,
                        vx = (rng.nextFloat() - 0.5f) * 32f,
                        vy = (rng.nextFloat() - 0.5f) * 32f,
                        radius = 1.6f + rng.nextFloat() * 3.1f,
                        phase = rng.nextFloat() * 6.28f,
                        hueBias = rng.nextFloat(),
                    )
                )
            }
        }
    }
    val ripples = remember { mutableStateListOf<PranaRippleRing>() }
    val reusablePath = remember { Path() }

    LaunchedEffect(frequency) { audioEngine.setFrequency(frequency) }
    LaunchedEffect(muted) { if (muted) audioEngine.stop() else audioEngine.start() }

    DisposableEffect(Unit) {
        tiltSensor.start()
        if (!muted) audioEngine.start()
        // Auto-resume mic only if user already granted permission previously
        val alreadyGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (alreadyGranted) {
            micEnabled = breathSensor.start()
        }
        onDispose {
            breathSensor.stop()
            tiltSensor.stop()
            audioEngine.stop()
        }
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var rippleCooldown = 0f
        var heartbeatTimer = 0f
        var flowAccumulator = 0f
        var wasHum = false

        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) lastNanos = nanos
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                simTime += dt

                // Combine real mic energy with smooth touch breath fallback
                touchEnergy = if (touchActive) {
                    (touchEnergy + dt * 1.4f).coerceAtMost(0.88f)
                } else {
                    (touchEnergy - dt * 0.55f).coerceAtLeast(0f)
                }
                val micE = if (micEnabled) breathSensor.energy else 0f
                val targetE = maxOf(micE, touchEnergy)
                smoothEnergy += (targetE - smoothEnergy) * (1f - kotlin.math.exp(-dt * 8f))
                val humNow = micEnabled && breathSensor.isHumDetected
                isHum = humNow
                detectedHz = if (micEnabled) breathSensor.estimatedHz else 0f

                audioEngine.setResonance(
                    energy = smoothEnergy,
                    pitchNorm = if (micEnabled) breathSensor.pitchNorm else (touchPos.x / maxOf(1f, boxSize.width.toFloat())).coerceIn(0f, 1f),
                    isHum = humNow,
                )

                // Track continuous calm flow streak
                if (smoothEnergy >= 0.14f) {
                    flowAccumulator += dt
                    flowSeconds = flowAccumulator.toInt()
                } else if (flowAccumulator > 0f) {
                    flowAccumulator = (flowAccumulator - dt * 0.25f).coerceAtLeast(0f)
                }

                // Gentle heartbeat haptic pulse slowing down from 60 BPM -> 48 BPM
                val beatInterval = 1.0f + smoothEnergy * 0.25f
                heartbeatTimer += dt
                if (hapticsEnabled && vibrator?.hasVibrator() == true) {
                    if (humNow && !wasHum) {
                        pulsePranaHaptic(vibrator, 55L, 110)
                    } else if (heartbeatTimer >= beatInterval) {
                        heartbeatTimer = 0f
                        val amp = (32 + smoothEnergy * 48).toInt().coerceIn(28, 90)
                        pulsePranaHaptic(vibrator, 26L, amp)
                    }
                }
                wasHum = humNow

                val w = boxSize.width.toFloat()
                val h = boxSize.height.toFloat()
                if (w > 20f && h > 20f) {
                    val tx = if (tiltSensor.isAvailable) tiltSensor.tiltX else manualTiltX
                    val ty = if (tiltSensor.isAvailable) tiltSensor.tiltY else manualTiltY
                    val cx = w * 0.5f + tx * w * 0.08f
                    val cy = h * 0.48f + ty * h * 0.07f

                    // Spawn expanding sacred breath rings when exhaling or humming
                    rippleCooldown -= dt
                    if (smoothEnergy > 0.22f && rippleCooldown <= 0f && ripples.size < 6) {
                        rippleCooldown = 0.72f - smoothEnergy * 0.34f
                        ripples.add(
                            PranaRippleRing(
                                radius = 24f,
                                maxRadius = minOf(w, h) * 0.68f,
                                color = if (humNow) Color(0xFFFFD166) else Color(0xFF64DFDF),
                                alpha = 0.65f,
                            )
                        )
                    }
                    for (i in ripples.lastIndex downTo 0) {
                        val rp = ripples[i]
                        rp.radius += dt * (120f + smoothEnergy * 190f)
                        rp.alpha = (1f - rp.radius / rp.maxRadius).coerceIn(0f, 1f) * 0.55f
                        if (rp.radius >= rp.maxRadius) ripples.removeAt(i)
                    }

                    // Physics update for 120 living gravity-driven particles
                    for (i in particles.indices) {
                        val p = particles[i]
                        val targetX = if (touchActive) touchPos.x else cx
                        val targetY = if (touchActive) touchPos.y else cy
                        val dx = p.x - targetX
                        val dy = p.y - targetY
                        val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(18f)

                        // Gentle orbital swirl + outward breath push + real gravity tilt
                        val nx = dx / dist
                        val ny = dy / dist
                        val breathPush = smoothEnergy * 240f / (0.35f + dist / 320f)
                        val orbitForce = 26f + smoothEnergy * 42f
                        val pull = (dist - minOf(w, h) * 0.26f) * -0.14f

                        p.vx += (nx * (breathPush + pull) - ny * orbitForce + tx * 210f) * dt
                        p.vy += (ny * (breathPush + pull) + nx * orbitForce + ty * 210f) * dt
                        p.vx *= (1f - dt * 1.45f)
                        p.vy *= (1f - dt * 1.45f)
                        p.x += p.vx * dt
                        p.y += p.vy * dt

                        // Soft wrap edges
                        if (p.x < -30f) p.x = w + 20f
                        if (p.x > w + 30f) p.x = -20f
                        if (p.y < -30f) p.y = h + 20f
                        if (p.y > h + 30f) p.y = -20f
                    }
                }
            }
        }
    }

    val (primaryColor, secondaryColor) = when (visualMode) {
        PranaVisualMode.MANDALA -> Color(0xFF64DFDF) to Color(0xFF8B7CFF)
        PranaVisualMode.LOTUS -> Color(0xFFFF8FAB) to Color(0xFFFFD166)
        PranaVisualMode.PORTAL -> Color(0xFF72EFDD) to Color(0xFF5E60CE)
        PranaVisualMode.AURORA -> Color(0xFF48F0B4) to Color(0xFF6C9FFF)
    }

    val phase = classifyPranaResonance(smoothEnergy, isHum)
    val statusText = when (phase) {
        PranaResonancePhase.OM_RESONANCE -> stringResource(R.string.prana_state_hum)
        PranaResonancePhase.DEEP_EXHALE -> stringResource(R.string.prana_state_deep)
        PranaResonancePhase.GENTLE_FLOW -> stringResource(R.string.prana_state_flow)
        PranaResonancePhase.READY -> stringResource(R.string.prana_state_ready)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060914))
            .onSizeChanged { boxSize = it }
            .pointerInput(Unit) {
                var lastPingAt = 0f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    touchActive = true
                    touchPos = down.position
                    val normX = (down.position.x / maxOf(1f, boxSize.width.toFloat())).coerceIn(0f, 1f)
                    if (!muted) audioEngine.triggerHarmonicPing(normX)
                    lastPingAt = simTime
                    if (!tiltSensor.isAvailable) {
                        manualTiltX = ((down.position.x / maxOf(1f, boxSize.width.toFloat())) - 0.5f) * 1.4f
                        manualTiltY = ((down.position.y / maxOf(1f, boxSize.height.toFloat())) - 0.5f) * 1.4f
                    }
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.pressed }
                        if (change != null) {
                            touchPos = change.position
                            val u = (change.position.x / maxOf(1f, boxSize.width.toFloat())).coerceIn(0f, 1f)
                            if (!tiltSensor.isAvailable) {
                                manualTiltX = (u - 0.5f) * 1.4f
                                manualTiltY = ((change.position.y / maxOf(1f, boxSize.height.toFloat())) - 0.5f) * 1.4f
                            }
                            if (!muted && simTime - lastPingAt > 0.65f) {
                                lastPingAt = simTime
                                audioEngine.triggerHarmonicPing(u)
                            }
                        }
                    } while (event.changes.any { it.pressed })
                    touchActive = false
                }
            },
    ) {
        // Real-time 60fps Sacred Cymatics & Gravity Particle Universe
        Canvas(modifier = Modifier.fillMaxSize()) {
            val activeTiltX = if (tiltSensor.isAvailable) tiltSensor.tiltX else manualTiltX
            val activeTiltY = if (tiltSensor.isAvailable) tiltSensor.tiltY else manualTiltY
            val dynamicCenter = Offset(
                x = size.width * 0.5f + activeTiltX * size.width * 0.08f,
                y = size.height * 0.48f + activeTiltY * size.height * 0.07f,
            )

            drawPranaBackgroundAura(dynamicCenter, smoothEnergy, isHum, primaryColor, secondaryColor)
            when (visualMode) {
                PranaVisualMode.MANDALA -> drawSacredMandala(
                    dynamicCenter, simTime, smoothEnergy, activeTiltX, activeTiltY,
                    primaryColor, secondaryColor, isHum, reusablePath,
                )
                PranaVisualMode.LOTUS -> drawBloomingLotus(
                    dynamicCenter, simTime, smoothEnergy,
                    primaryColor, secondaryColor, isHum, reusablePath,
                )
                PranaVisualMode.PORTAL -> drawCosmicPortal(
                    dynamicCenter, simTime, smoothEnergy, activeTiltX, activeTiltY,
                    primaryColor, secondaryColor, isHum, reusablePath,
                )
                PranaVisualMode.AURORA -> drawAuroraRibbons(
                    dynamicCenter, simTime, smoothEnergy, activeTiltX, activeTiltY,
                    primaryColor, secondaryColor, isHum, reusablePath,
                )
            }
            drawPranaParticlesAndRipples(
                particles = particles,
                ripples = ripples,
                timeSec = simTime,
                energy = smoothEnergy,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                isHum = isHum,
            )
        }

        // Top Minimal Glass Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = GlassSurface,
                border = BorderStroke(1.dp, GlassBorder),
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_prana_mirror_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MistWhite,
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.prana_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.2.sp,
                    ),
                    color = MistWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.prana_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = MistSecondary.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = CircleShape,
                    color = if (hapticsEnabled) primaryColor.copy(alpha = 0.22f) else GlassSurface,
                    border = BorderStroke(1.dp, if (hapticsEnabled) primaryColor else GlassBorder),
                ) {
                    IconButton(
                        onClick = { hapticsEnabled = !hapticsEnabled },
                        modifier = Modifier.testTag("prana_haptic_button"),
                    ) {
                        Icon(
                            imageVector = if (hapticsEnabled) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(R.string.prana_haptic_toggle),
                            tint = if (hapticsEnabled) primaryColor else MistSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (!muted) primaryColor.copy(alpha = 0.22f) else GlassSurface,
                    border = BorderStroke(1.dp, if (!muted) primaryColor else GlassBorder),
                ) {
                    IconButton(
                        onClick = { muted = !muted },
                        modifier = Modifier.testTag("prana_mute_button"),
                    ) {
                        Icon(
                            imageVector = if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.prana_sound_toggle),
                            tint = if (muted) MistSecondary else primaryColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Live Breath Resonance Pill + Bottom Control Dock
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            // Live Resonance Readout
            Surface(
                shape = RoundedCornerShape(50),
                color = GlassSurface.copy(alpha = 0.78f),
                border = BorderStroke(
                    1.dp,
                    if (isHum) Color(0xFFFFD166) else primaryColor.copy(alpha = 0.45f + smoothEnergy * 0.45f),
                ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = if (isHum) Color(0xFFFFD166) else primaryColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MistWhite,
                    )
                    if (detectedHz >= 60f) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = String.format(Locale.US, "%.0f Hz", detectedHz),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFD166),
                        )
                    }
                    if (flowSeconds > 0) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = String.format(Locale.US, "• %02d:%02d", flowSeconds / 60, flowSeconds % 60),
                            style = MaterialTheme.typography.labelSmall,
                            color = MistSecondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = when {
                    micDenied -> stringResource(R.string.prana_mic_denied)
                    micEnabled -> stringResource(R.string.prana_hint_mic)
                    else -> stringResource(R.string.prana_hint_touch)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MistSecondary.copy(alpha = 0.92f),
            )

            Spacer(Modifier.height(10.dp))

            // Bottom Glass Chips (all >= 48dp touch height)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                PranaControlChip(
                    icon = if (micEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                    label = stringResource(if (micEnabled) R.string.prana_mic_active else R.string.prana_mic_enable),
                    active = micEnabled,
                    accent = Color(0xFFFFD166),
                    testTag = "prana_mic_button",
                    modifier = Modifier.weight(1.1f),
                    onClick = {
                        if (micEnabled) {
                            breathSensor.stop()
                            micEnabled = false
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                micDenied = false
                                micEnabled = breathSensor.start()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                )
                PranaControlChip(
                    icon = Icons.Rounded.AutoAwesome,
                    label = stringResource(visualMode.labelRes),
                    active = true,
                    accent = primaryColor,
                    testTag = "prana_mode_chip",
                    modifier = Modifier.weight(1f),
                    onClick = { visualMode = visualMode.next() },
                )
                PranaControlChip(
                    icon = Icons.Rounded.ScreenRotationAlt,
                    label = stringResource(frequency.labelRes),
                    active = false,
                    accent = secondaryColor,
                    testTag = "prana_freq_chip",
                    modifier = Modifier.weight(1f),
                    onClick = { frequency = frequency.next() },
                )
            }
        }
    }
}

@Composable
private fun PranaControlChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (active) accent.copy(alpha = 0.22f) else GlassSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, if (active) accent else GlassBorder),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) accent else MistWhite,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MistWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun pulsePranaHaptic(vibrator: Vibrator, durationMs: Long, amplitude: Int) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(durationMs)
        }
    }
}
