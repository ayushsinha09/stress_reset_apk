package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.DreamMixerAudioEngine
import com.example.engine.MixerLayer
import com.example.engine.computeSleepFadeGain
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.MistWhite
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private data class MixerLayerSpec(
    val layer: MixerLayer,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val color: Color,
    val tag: String,
)

private data class MixerPreset(
    @StringRes val labelRes: Int,
    val values: FloatArray,
    val tag: String,
)

private val LayerSpecs = listOf(
    MixerLayerSpec(MixerLayer.RAIN, R.string.mixer_layer_rain, Icons.Rounded.WaterDrop, Color(0xFF72B6FF), "mixer_slider_rain"),
    MixerLayerSpec(MixerLayer.FIRE, R.string.mixer_layer_fire, Icons.Rounded.LocalFireDepartment, Color(0xFFFF9A62), "mixer_slider_fire"),
    MixerLayerSpec(MixerLayer.OCEAN, R.string.mixer_layer_ocean, Icons.Rounded.Waves, Color(0xFF64DFDF), "mixer_slider_ocean"),
    MixerLayerSpec(MixerLayer.BIRDS, R.string.mixer_layer_birds, Icons.Rounded.WbTwilight, Color(0xFFFFD166), "mixer_slider_birds"),
    MixerLayerSpec(MixerLayer.CRICKETS, R.string.mixer_layer_crickets, Icons.Rounded.NightlightRound, Color(0xFFA5B4FC), "mixer_slider_crickets"),
    MixerLayerSpec(MixerLayer.BOWL, R.string.mixer_layer_bowl, Icons.Rounded.AutoAwesome, Color(0xFFE0A3FF), "mixer_slider_bowl"),
)

private val MixerPresets = listOf(
    MixerPreset(R.string.mixer_preset_dawn, floatArrayOf(0f, 0f, 0f, 0.78f, 0f, 0.36f), "mixer_preset_dawn"),
    MixerPreset(R.string.mixer_preset_rain, floatArrayOf(0.75f, 0.55f, 0f, 0f, 0f, 0.25f), "mixer_preset_rain"),
    MixerPreset(R.string.mixer_preset_ocean, floatArrayOf(0f, 0f, 0.78f, 0f, 0.42f, 0.22f), "mixer_preset_ocean"),
    MixerPreset(R.string.mixer_preset_focus, floatArrayOf(0.60f, 0.40f, 0f, 0f, 0f, 0f), "mixer_preset_focus"),
    MixerPreset(R.string.mixer_preset_clear, floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f), "mixer_preset_clear"),
)

@Composable
fun DreamMixerOverlay(
    initialLevels: FloatArray,
    onSaveLevels: (FloatArray) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val audioEngine = remember { DreamMixerAudioEngine() }
    val levels = remember {
        mutableStateListOf<Float>().apply {
            MixerLayer.entries.forEach { l -> add(initialLevels.getOrElse(l.index) { 0f }) }
        }
    }
    var isPlaying by remember { mutableStateOf(true) }
    var selectedSleepMinutes by remember { mutableIntStateOf(0) } // 0 = Off
    var remainingSeconds by remember { mutableStateOf<Int?>(null) }
    var orbTime by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        audioEngine.setLevels(levels.toFloatArray())
        audioEngine.start()
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) lastNanos = nanos
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                orbTime += dt * if (isPlaying) 1f else 0.18f
            }
        }
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            audioEngine.setLevels(levels.toFloatArray())
            audioEngine.setMasterGain(computeSleepFadeGain(remainingSeconds))
            audioEngine.start()
        } else {
            audioEngine.stop()
        }
    }

    LaunchedEffect(selectedSleepMinutes, isPlaying) {
        if (selectedSleepMinutes > 0 && isPlaying) {
            var left = selectedSleepMinutes * 60
            remainingSeconds = left
            while (left > 0 && isPlaying) {
                audioEngine.setMasterGain(computeSleepFadeGain(left))
                delay(1000L)
                left--
                remainingSeconds = left
            }
            if (left <= 0) {
                isPlaying = false
                selectedSleepMinutes = 0
                remainingSeconds = null
                audioEngine.setMasterGain(1f)
            }
        } else if (selectedSleepMinutes == 0) {
            remainingSeconds = null
            audioEngine.setMasterGain(1f)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onSaveLevels(levels.toFloatArray())
            audioEngine.stop()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF070A18), Color(0xFF0E142B), Color(0xFF070914))
                )
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = GlassSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_dream_mixer_button"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = MistWhite)
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.mixer_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.2.sp,
                        ),
                        color = MistWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.mixer_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MistSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (isPlaying) Color(0xFFA5B4FC).copy(alpha = 0.24f) else GlassSurface,
                    border = BorderStroke(1.dp, if (isPlaying) Color(0xFFA5B4FC) else GlassBorder),
                ) {
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier.testTag("mixer_play_button"),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.mixer_play_toggle),
                            tint = MistWhite,
                        )
                    }
                }
            }

            // Glowing Sound-Orb Constellation Visualizer
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
                    .padding(horizontal = 24.dp),
            ) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.52f
                val positions = LayerSpecs.mapIndexed { idx, spec ->
                    val angle = orbTime * 0.25f + idx * (Math.PI.toFloat() * 2f / LayerSpecs.size)
                    val orbitX = size.width * 0.34f
                    val orbitY = size.height * 0.30f
                    val vol = levels[spec.layer.index]
                    Offset(
                        x = cx + cos(angle) * orbitX * (0.72f + vol * 0.28f),
                        y = cy + sin(angle * 1.15f) * orbitY,
                    ) to vol
                }

                // Soft constellation links between active sound orbs
                for (i in positions.indices) {
                    val (p1, v1) = positions[i]
                    if (v1 <= 0.04f) continue
                    for (j in i + 1 until positions.size) {
                        val (p2, v2) = positions[j]
                        if (v2 <= 0.04f) continue
                        drawLine(
                            color = Color.White.copy(alpha = ((v1 + v2) * 0.14f).coerceIn(0f, 0.28f)),
                            start = p1,
                            end = p2,
                            strokeWidth = 1.6f,
                        )
                    }
                }

                // Luminous breathing orb per layer
                positions.forEachIndexed { idx, (pt, vol) ->
                    val color = LayerSpecs[idx].color
                    val pulse = 0.88f + 0.12f * sin(orbTime * 2.2f + idx * 1.1f)
                    val r = (8f + vol * 26f) * pulse
                    if (vol > 0.03f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(color.copy(alpha = 0.58f * vol + 0.18f), Color.Transparent),
                                center = pt,
                                radius = r * 2.5f,
                            ),
                            radius = r * 2.5f,
                            center = pt,
                        )
                    }
                    drawCircle(
                        color = if (vol > 0.03f) color else Color.White.copy(alpha = 0.22f),
                        radius = (5f + vol * 10f) * pulse,
                        center = pt,
                    )
                }
            }

            // Preset Chips Row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("mixer_presets_row"),
            ) {
                items(MixerPresets) { preset ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GlassSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable {
                                preset.values.forEachIndexed { idx, v -> levels[idx] = v }
                                audioEngine.setLevels(levels.toFloatArray())
                                onSaveLevels(levels.toFloatArray())
                                if (preset.values.any { it > 0f } && !isPlaying) isPlaying = true
                            }
                            .testTag(preset.tag),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 15.dp)) {
                            Text(
                                text = stringResource(preset.labelRes),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MistWhite,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // 6 Layer Volume Cards + Sleep Fade-Out Timer
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                LayerSpecs.forEach { spec ->
                    val vol = levels[spec.layer.index]
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (vol > 0.02f) spec.color.copy(alpha = 0.12f) else GlassSurfaceElevated.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (vol > 0.02f) spec.color.copy(alpha = 0.52f) else GlassBorder,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = null,
                                tint = if (vol > 0.02f) spec.color else MistSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = stringResource(spec.labelRes),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MistWhite,
                                    )
                                    Text(
                                        text = "${(vol * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (vol > 0.02f) spec.color else MistSecondary,
                                    )
                                }
                                Slider(
                                    value = vol,
                                    onValueChange = { next ->
                                        levels[spec.layer.index] = next
                                        audioEngine.setLayerLevel(spec.layer, next)
                                    },
                                    onValueChangeFinished = {
                                        onSaveLevels(levels.toFloatArray())
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = spec.color,
                                        activeTrackColor = spec.color,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.14f),
                                    ),
                                    modifier = Modifier.testTag(spec.tag),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Real Sleep Fade-Out Timer Selector
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = GlassSurfaceElevated.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = Color(0xFFA5B4FC), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.mixer_sleep_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MistWhite,
                                )
                            }
                            if (remainingSeconds != null) {
                                Text(
                                    text = String.format(Locale.US, "%d:%02d", remainingSeconds!! / 60, remainingSeconds!! % 60),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFA5B4FC),
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            listOf(0, 15, 30, 60).forEach { mins ->
                                val active = selectedSleepMinutes == mins
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) Color(0xFFA5B4FC).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.06f),
                                    border = BorderStroke(1.dp, if (active) Color(0xFFA5B4FC) else GlassBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable { selectedSleepMinutes = mins }
                                        .testTag("mixer_sleep_${mins}m"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (mins == 0) stringResource(R.string.mixer_sleep_off) else "${mins}m",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MistWhite,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
