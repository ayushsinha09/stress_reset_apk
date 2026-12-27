package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.engine.ChimeFlowMode
import com.example.engine.ChimeTone
import com.example.engine.FireflyDensity
import com.example.engine.TwilightChimeAudioEngine
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.MistWhite
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private data class LightTrailPoint(
    val x: Float,
    val y: Float,
    val bornSec: Float,
)

private data class LightSpark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val size: Float,
    val bornSec: Float,
    val lifeSec: Float,
    val tintGold: Boolean,
)

private class GroveFirefly(
    var nx: Float,
    var ny: Float,
    var vx: Float,
    var vy: Float,
    val phase: Float,
    val speed: Float,
    val baseSize: Float,
    val depth: Float,
)

private val GoldenAura = Color(0xFFFFB74D)
private val GoldenCore = Color(0xFFFFE082)
private val IvorySpark = Color(0xFFFFF8E1)

@Composable
fun TwilightGroveOverlay(
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val haptics = LocalHapticFeedback.current
    val chimeEngine = remember { TwilightChimeAudioEngine() }

    var muted by remember { mutableStateOf(false) }
    var density by remember { mutableStateOf(FireflyDensity.MACRO) }
    var chimeTone by remember { mutableStateOf(ChimeTone.BAMBOO) }
    var flowMode by remember { mutableStateOf(ChimeFlowMode.AMBIENT) }

    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var simTime by remember { mutableFloatStateOf(0f) }
    var touchActive by remember { mutableStateOf(false) }
    var touchPos by remember { mutableStateOf(Offset.Zero) }
    var chimeSwayAngle by remember { mutableFloatStateOf(0f) }
    var chimeSwayVel by remember { mutableFloatStateOf(0f) }
    val tubeFlashes = remember { FloatArray(5) }
    val tubeAngles = remember { FloatArray(5) }
    val waveBars = remember { FloatArray(44) { 0.14f } }

    val trailPoints = remember { mutableStateListOf<LightTrailPoint>() }
    val sparks = remember { mutableStateListOf<LightSpark>() }
    val rng = remember { Random(2027) }
    val fireflies = remember {
        List(FireflyDensity.SWARM.count) {
            GroveFirefly(
                nx = rng.nextFloat(),
                ny = 0.12f + rng.nextFloat() * 0.72f,
                vx = (rng.nextFloat() - 0.5f) * 0.045f,
                vy = (rng.nextFloat() - 0.5f) * 0.032f,
                phase = rng.nextFloat() * 2f * PI.toFloat(),
                speed = 0.55f + rng.nextFloat() * 0.9f,
                baseSize = 2.8f + rng.nextFloat() * 4.8f,
                depth = 0.45f + rng.nextFloat() * 0.55f,
            )
        }
    }

    // Lifecycle for wind chime stereo synthesizer
    DisposableEffect(Unit) {
        chimeEngine.start()
        onDispose { chimeEngine.stop() }
    }
    LaunchedEffect(muted) { chimeEngine.setMuted(muted) }
    LaunchedEffect(chimeTone) { chimeEngine.chimeTone = chimeTone }
    LaunchedEffect(flowMode) { chimeEngine.flowMode = flowMode }

    // Smooth slow Ken Burns breathing zoom on the macro bamboo photograph
    val bgTransition = rememberInfiniteTransition(label = "grove_bg")
    val bgScale by bgTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "grove_scale",
    )

    // 60fps simulation loop: physics-swaying chime, fireflies attraction, light trail decay, golden waveform
    LaunchedEffect(Unit) {
        var lastNanos = withFrameNanos { it }
        var lastBarShift = 0f
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                simTime += dt

                // Damped pendulum physics for hanging wind chime + gentle breeze impulse
                val breeze = sin(simTime * 0.65f) * 0.8f + sin(simTime * 1.42f) * 0.45f
                chimeSwayVel += ((-chimeSwayAngle * 6.5f) + breeze * 1.2f) * dt
                chimeSwayVel *= (1f - dt * 1.45f).coerceAtLeast(0.85f)
                chimeSwayAngle += chimeSwayVel * dt
                chimeSwayAngle = chimeSwayAngle.coerceIn(-16f, 16f)

                for (i in 0 until 5) {
                    tubeFlashes[i] = (tubeFlashes[i] - dt * 1.3f).coerceAtLeast(0f)
                    val targetTubeAngle = chimeSwayAngle * 0.6f + sin(simTime * (1.8f + i * 0.35f)) * (1.6f + tubeFlashes[i] * 7f)
                    tubeAngles[i] += (targetTubeAngle - tubeAngles[i]) * (dt * 6f).coerceAtMost(1f)
                }

                // Prune expired ribbon trail points (~2.2s smooth fade)
                while (trailPoints.isNotEmpty() && (simTime - trailPoints.first().bornSec) > 2.2f) {
                    trailPoints.removeAt(0)
                }

                // Drift sparkles upward softly
                val iter = sparks.listIterator()
                while (iter.hasNext()) {
                    val s = iter.next()
                    if ((simTime - s.bornSec) > s.lifeSec) {
                        iter.remove()
                    } else {
                        s.x += s.vx * dt
                        s.y += s.vy * dt
                        s.vy -= 18f * dt
                        s.vx *= (1f - dt * 1.2f).coerceAtLeast(0.8f)
                    }
                }

                // Slow-motion fireflies drifting organically + gracefully pulled toward user's finger
                val w = boxSize.width.toFloat().coerceAtLeast(1f)
                val h = boxSize.height.toFloat().coerceAtLeast(1f)
                val activeCount = density.count
                for (idx in 0 until activeCount) {
                    val f = fireflies[idx]
                    val fx = f.nx * w
                    val fy = f.ny * h
                    var ax = sin(simTime * f.speed + f.phase) * 0.018f
                    var ay = cos(simTime * f.speed * 0.8f + f.phase) * 0.015f

                    if (touchActive) {
                        val dx = touchPos.x - fx
                        val dy = touchPos.y - fy
                        val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(24f)
                        if (dist < w * 0.65f) {
                            val pull = (0.34f / (1f + dist / 140f))
                            ax += (dx / w) * pull
                            ay += (dy / h) * pull
                        }
                    }

                    f.vx = (f.vx + ax * dt).coerceIn(-0.14f, 0.14f) * (1f - dt * 0.85f).coerceAtLeast(0.85f)
                    f.vy = (f.vy + ay * dt).coerceIn(-0.12f, 0.12f) * (1f - dt * 0.85f).coerceAtLeast(0.85f)
                    f.nx += f.vx * dt
                    f.ny += f.vy * dt

                    if (f.nx < -0.04f) f.nx = 1.04f
                    if (f.nx > 1.04f) f.nx = -0.04f
                    if (f.ny < 0.08f) { f.ny = 0.08f; f.vy = abs(f.vy) * 0.6f }
                    if (f.ny > 0.84f) { f.ny = 0.84f; f.vy = -abs(f.vy) * 0.6f }
                }

                // Shift live golden audio waveform bars synced with TwilightChimeAudioEngine
                if ((simTime - lastBarShift) >= 0.05f) {
                    lastBarShift = simTime
                    val energy = chimeEngine.liveEnergy
                    for (i in 0 until waveBars.lastIndex) {
                        waveBars[i] = waveBars[i + 1]
                    }
                    val shimmer = 0.08f + 0.07f * abs(sin(simTime * 2.8f))
                    waveBars[waveBars.lastIndex] = (shimmer + energy * (0.72f + 0.25f * sin(simTime * 11f))).coerceIn(0.08f, 1f)
                }
            }
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_twilight_grove_1798361574290)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A1612))
            .onSizeChanged { boxSize = it },
    ) {
        // 1. Macro rainy twilight bamboo grove photograph with soft breathing motion
        AsyncImage(
            model = R.drawable.img_twilight_grove_1798361574290,
            contentDescription = stringResource(R.string.twilight_title),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = bgScale
                    scaleY = bgScale
                },
        )

        // Subtle atmospheric twilight vignette so golden light & chime glow vividly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.38f),
                            Color(0xFF071610).copy(alpha = 0.14f),
                            Color.Black.copy(alpha = 0.56f),
                        )
                    )
                ),
        )

        // 2. Full-screen interactive Canvas: Hanging wind chime + Fireflies + Light-Weave trail
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(chimeTone) {
                    var lastNoteTime = 0f
                    var lastTubeHit = -1
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        touchActive = true
                        touchPos = down.position
                        trailPoints.add(LightTrailPoint(down.position.x, down.position.y, simTime))
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        chimeEngine.triggerNote(down.position.x / w, velocity = 0.85f)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        lastNoteTime = simTime

                        // Kick chime sway gently toward touch
                        chimeSwayVel += ((down.position.x - w * 0.5f) / w) * 18f

                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            val pos = change.position
                            touchPos = pos

                            if (trailPoints.isEmpty() ||
                                (pos - Offset(trailPoints.last().x, trailPoints.last().y)).getDistance() > 8f
                            ) {
                                trailPoints.add(LightTrailPoint(pos.x, pos.y, simTime))
                                if (trailPoints.size > 90) trailPoints.removeAt(0)

                                // Spawn luminous golden sparks along traced ribbon
                                repeat(2) {
                                    sparks.add(
                                        LightSpark(
                                            x = pos.x + (rng.nextFloat() - 0.5f) * 14f,
                                            y = pos.y + (rng.nextFloat() - 0.5f) * 14f,
                                            vx = (rng.nextFloat() - 0.5f) * 44f,
                                            vy = -12f - rng.nextFloat() * 38f,
                                            size = 2.2f + rng.nextFloat() * 4.4f,
                                            bornSec = simTime,
                                            lifeSec = 0.9f + rng.nextFloat() * 1.1f,
                                            tintGold = rng.nextBoolean(),
                                        )
                                    )
                                }
                                if (sparks.size > 120) sparks.removeAt(0)
                            }

                            // Direct hit detection on hanging wind chime tubes (upper-center area)
                            val chimeCx = w * 0.5f
                            val chimeTopY = h * 0.14f
                            val chimeBotY = h * 0.44f
                            if (pos.y in chimeTopY..chimeBotY && abs(pos.x - chimeCx) < w * 0.19f) {
                                val relX = ((pos.x - (chimeCx - w * 0.14f)) / (w * 0.28f)).coerceIn(0f, 0.999f)
                                val tubeIdx = (relX * 5).toInt().coerceIn(0, 4)
                                if (tubeIdx != lastTubeHit) {
                                    lastTubeHit = tubeIdx
                                    tubeFlashes[tubeIdx] = 1f
                                    chimeSwayVel += (tubeIdx - 2) * 3.8f + (rng.nextFloat() - 0.5f) * 4f
                                    chimeEngine.triggerTube(tubeIdx, velocity = 0.95f)
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    lastNoteTime = simTime
                                }
                            } else if ((simTime - lastNoteTime) > 0.20f) {
                                // Flowing ribbon weaving triggers harmonic pentatonic notes!
                                lastTubeHit = -1
                                chimeEngine.triggerNote(pos.x / w, velocity = 0.65f)
                                lastNoteTime = simTime
                            }

                            change.consume()
                        } while (event.changes.any { it.pressed })

                        touchActive = false
                        lastTubeHit = -1
                    }
                }
                .testTag("twilight_grove_canvas"),
        ) {
            val w = size.width
            val h = size.height

            // A) Hanging Bamboo / Bronze / Crystal Wind Chime swaying in upper-center
            drawHangingWindChime(
                cx = w * 0.5f,
                topAnchorY = h * 0.08f,
                scale = (minOf(w, h) / 420f).coerceIn(0.75f, 1.35f),
                swayDeg = chimeSwayAngle,
                tubeAngles = tubeAngles,
                tubeFlashes = tubeFlashes,
                tone = chimeTone,
            )

            // B) Slow-Motion Glowing Fireflies (attracted to your finger!)
            val activeCount = density.count
            for (i in 0 until activeCount) {
                val f = fireflies[i]
                val px = f.nx * w
                val py = f.ny * h
                val pulse = (0.45f + 0.55f * sin(simTime * (1.8f + f.speed) + f.phase)).coerceIn(0f, 1f)
                val distBoost = if (touchActive) {
                    val d = (Offset(px, py) - touchPos).getDistance()
                    (1f - (d / (w * 0.45f))).coerceIn(0f, 1f) * 0.55f
                } else 0f
                val alpha = (0.35f + pulse * 0.55f + distBoost).coerceIn(0f, 1f)
                val r = f.baseSize.dp.toPx() * f.depth * (0.85f + pulse * 0.35f + distBoost * 0.4f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GoldenAura.copy(alpha = alpha * 0.55f),
                            GoldenAura.copy(alpha = alpha * 0.16f),
                            Color.Transparent,
                        ),
                        center = Offset(px, py),
                        radius = r * 4.2f,
                    ),
                    radius = r * 4.2f,
                    center = Offset(px, py),
                )
                drawCircle(
                    color = IvorySpark.copy(alpha = alpha),
                    radius = r * 0.65f,
                    center = Offset(px, py),
                )
            }

            // C) Golden Light-Weave Ribbon Trail
            if (trailPoints.size >= 2) {
                drawLightWeaveTrail(trailPoints, simTime)
            }

            // D) Floating golden stardust sparkles
            for (s in sparks) {
                val ageNorm = ((simTime - s.bornSec) / s.lifeSec).coerceIn(0f, 1f)
                val a = (1f - ageNorm) * (1f - ageNorm)
                val col = if (s.tintGold) GoldenCore else IvorySpark
                drawCircle(
                    color = GoldenAura.copy(alpha = a * 0.4f),
                    radius = s.size.dp.toPx() * 1.9f,
                    center = Offset(s.x, s.y),
                )
                drawCircle(
                    color = col.copy(alpha = a),
                    radius = s.size.dp.toPx() * 0.55f,
                    center = Offset(s.x, s.y),
                )
            }

            // E) Luminous fingertip halo while weaving light
            if (touchActive) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            IvorySpark.copy(alpha = 0.85f),
                            GoldenCore.copy(alpha = 0.42f),
                            GoldenAura.copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                        center = touchPos,
                        radius = 48.dp.toPx(),
                    ),
                    radius = 48.dp.toPx(),
                    center = touchPos,
                )
            }
        }

        // 3. Top Header (Minimal Cinematic Glass)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = GlassSurface,
                border = BorderStroke(1.dp, GlassBorder),
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_twilight_grove_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MistWhite,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.twilight_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.2.sp,
                    ),
                    color = IvorySpark,
                )
                Text(
                    text = stringResource(R.string.twilight_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = MistSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Surface(
                shape = CircleShape,
                color = if (!muted) GoldenAura.copy(alpha = 0.24f) else GlassSurface,
                border = BorderStroke(1.dp, if (!muted) GoldenCore else GlassBorder),
            ) {
                IconButton(
                    onClick = { muted = !muted },
                    modifier = Modifier.testTag("twilight_mute_button"),
                ) {
                    Icon(
                        imageVector = if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.twilight_sound_toggle),
                        tint = if (muted) MistSecondary else GoldenCore,
                    )
                }
            }
        }

        // 4. Bottom Frosted Glass Audio Waveform & Customization Dock
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Text(
                text = stringResource(R.string.twilight_hint),
                style = MaterialTheme.typography.labelMedium,
                color = IvorySpark.copy(alpha = 0.88f),
            )
            Spacer(Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xCC121E18),
                border = BorderStroke(1.dp, GoldenCore.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    // Live Golden Audio Waveform Visualizer
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp),
                    ) {
                        val barCount = waveBars.size
                        val slotW = size.width / barCount
                        val barW = slotW * 0.56f
                        val centerY = size.height / 2f
                        for (i in 0 until barCount) {
                            val amp = waveBars[i]
                            val bh = (amp * size.height).coerceAtLeast(3.dp.toPx())
                            drawRoundRect(
                                color = if (i > barCount - 14) GoldenCore else GoldenAura.copy(alpha = 0.72f),
                                topLeft = Offset(i * slotW + (slotW - barW) / 2f, centerY - bh / 2f),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(4f, 4f),
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Wind Chimes: ${chimeTone.displayName} • ${chimeTone.bpmLabel}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = IvorySpark,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    Spacer(Modifier.height(10.dp))

                    // Quick Interactive Chips (Fireflies, Tone, Flow) — all >= 48dp touch target
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        GroveChip(
                            label = "Fireflies: ${density.label}",
                            onClick = {
                                val entries = FireflyDensity.entries
                                density = entries[(density.ordinal + 1) % entries.size]
                            },
                            testTag = "twilight_firefly_chip",
                            modifier = Modifier.weight(1f),
                        )
                        GroveChip(
                            label = chimeTone.displayName.substringBefore(" "),
                            onClick = {
                                val entries = ChimeTone.entries
                                chimeTone = entries[(chimeTone.ordinal + 1) % entries.size]
                                chimeEngine.triggerTube(2, velocity = 0.85f)
                                tubeFlashes[2] = 1f
                            },
                            testTag = "twilight_tone_chip",
                            modifier = Modifier.weight(0.85f),
                        )
                        GroveChip(
                            label = flowMode.label,
                            onClick = {
                                flowMode = if (flowMode == ChimeFlowMode.AMBIENT) {
                                    ChimeFlowMode.TOUCH_ONLY
                                } else {
                                    ChimeFlowMode.AMBIENT
                                }
                            },
                            testTag = "twilight_flow_chip",
                            modifier = Modifier.weight(0.9f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroveChip(
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, GoldenCore.copy(alpha = 0.34f)),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = IvorySpark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun DrawScope.drawHangingWindChime(
    cx: Float,
    topAnchorY: Float,
    scale: Float,
    swayDeg: Float,
    tubeAngles: FloatArray,
    tubeFlashes: FloatArray,
    tone: ChimeTone,
) {
    val cordColor = Color(0xFFBFA67A)
    val baseLight = when (tone) {
        ChimeTone.BAMBOO -> Color(0xFFD6A96E)
        ChimeTone.BRONZE -> Color(0xFFD99E57)
        ChimeTone.CRYSTAL -> Color(0xFFDCEFF8)
    }
    val baseDark = when (tone) {
        ChimeTone.BAMBOO -> Color(0xFF6B4A28)
        ChimeTone.BRONZE -> Color(0xFF5D3A1A)
        ChimeTone.CRYSTAL -> Color(0xFF6B99B8)
    }

    rotate(degrees = swayDeg, pivot = Offset(cx, topAnchorY)) {
        // Hanging top cord down to circular canopy cap
        val capY = topAnchorY + 56f * scale
        drawLine(cordColor, Offset(cx, topAnchorY), Offset(cx, capY), strokeWidth = 2.6f * scale)
        // Top wooden ring
        drawCircle(baseLight, radius = 6f * scale, center = Offset(cx, topAnchorY + 6f * scale), style = Stroke(2.6f * scale))

        // Curved horizontal suspension disc
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(baseLight, baseDark)),
            topLeft = Offset(cx - 56f * scale, capY),
            size = Size(112f * scale, 12f * scale),
            cornerRadius = CornerRadius(6f * scale, 6f * scale),
        )

        // 5 suspended harmonic chime tubes
        val tubeLengths = floatArrayOf(82f, 98f, 114f, 94f, 76f)
        val tubeOffsets = floatArrayOf(-40f, -20f, 0f, 20f, 40f)
        val tubeTopY = capY + 26f * scale

        for (i in 0 until 5) {
            val tx = cx + tubeOffsets[i] * scale
            val tLen = tubeLengths[i] * scale
            val tW = 10.5f * scale
            val flash = tubeFlashes[i]

            drawLine(cordColor, Offset(tx, capY + 12f * scale), Offset(tx, tubeTopY), strokeWidth = 1.6f * scale)

            rotate(degrees = tubeAngles[i], pivot = Offset(tx, tubeTopY)) {
                // Warm golden flash aura when rung
                if (flash > 0.02f) {
                    drawRoundRect(
                        color = GoldenCore.copy(alpha = flash * 0.45f),
                        topLeft = Offset(tx - tW, tubeTopY - 4f),
                        size = Size(tW * 2f, tLen + 8f),
                        cornerRadius = CornerRadius(10f * scale, 10f * scale),
                    )
                }

                // Cylindrical metallic/bamboo gradient body
                val tubeBrush = Brush.horizontalGradient(
                    colors = listOf(baseDark, baseLight, IvorySpark.copy(alpha = 0.55f + flash * 0.4f), baseDark),
                    startX = tx - tW / 2f,
                    endX = tx + tW / 2f,
                )
                drawRoundRect(
                    brush = tubeBrush,
                    topLeft = Offset(tx - tW / 2f, tubeTopY),
                    size = Size(tW, tLen),
                    cornerRadius = CornerRadius(4f * scale, 4f * scale),
                )
            }
        }

        // Central clapper & wind-catcher wooden teardrop
        val dropY = capY + 162f * scale
        drawLine(cordColor, Offset(cx, capY + 12f * scale), Offset(cx, dropY), strokeWidth = 1.6f * scale)
        drawCircle(baseLight, radius = 9f * scale, center = Offset(cx, capY + 78f * scale))
        drawOval(
            brush = Brush.verticalGradient(listOf(baseLight, baseDark)),
            topLeft = Offset(cx - 11f * scale, dropY),
            size = Size(22f * scale, 34f * scale),
        )
    }
}

private fun DrawScope.drawLightWeaveTrail(points: List<LightTrailPoint>, simTime: Float) {
    if (points.size < 2) return
    for (i in 1 until points.size) {
        val p0 = points[i - 1]
        val p1 = points[i]
        val age = simTime - p1.bornSec
        val life = (1f - age / 2.2f).coerceIn(0f, 1f)
        if (life <= 0.01f) continue

        val path = Path().apply {
            moveTo(p0.x, p0.y)
            lineTo(p1.x, p1.y)
        }
        val baseWidth = (6f + life * 16f)

        // Wide warm amber bloom
        drawPath(
            path = path,
            color = GoldenAura.copy(alpha = life * 0.16f),
            style = Stroke(width = baseWidth * 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        // Golden mid glow
        drawPath(
            path = path,
            color = GoldenCore.copy(alpha = life * 0.42f),
            style = Stroke(width = baseWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        // Luminous cream-white filament core
        drawPath(
            path = path,
            color = IvorySpark.copy(alpha = life * 0.88f),
            style = Stroke(width = (baseWidth * 0.28f).coerceAtLeast(2f), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
