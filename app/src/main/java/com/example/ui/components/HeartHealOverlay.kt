package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.SleepStoryUiState
import com.example.engine.HeartHealAudioEngine
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MistMuted
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.MistWhite
import kotlin.random.Random

private enum class HeartHealTab(val labelRes: Int, val tag: String) {
    LETTER(R.string.heal_tab_letter, "heal_tab_letter"),
    URGE(R.string.heal_tab_urge, "heal_tab_urge"),
    CLOSURE(R.string.heal_tab_closure, "heal_tab_closure"),
    COMFORT(R.string.heal_tab_comfort, "heal_tab_comfort"),
}

private class RisingEmber(
    var nx: Float,
    var ny: Float,
    var speed: Float,
    var size: Float,
    var alpha: Float,
)

@Composable
fun HeartHealOverlay(
    comfortState: SleepStoryUiState,
    preferHinglish: Boolean,
    isVoiceSpeaking: Boolean,
    onToggleLanguage: (Boolean) -> Unit,
    onGenerateComfort: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onStopVoice: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = {
        onStopVoice()
        onDismiss()
    })

    val audioEngine = remember { HeartHealAudioEngine() }
    var muted by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(HeartHealTab.LETTER) }
    var rainTime by remember { mutableFloatStateOf(0f) }

    val rng = remember { Random(7788) }
    val rainDrops = remember {
        List(44) {
            Triple(rng.nextFloat(), rng.nextFloat(), 0.35f + rng.nextFloat() * 0.55f)
        }
    }
    val embers = remember {
        mutableStateListOf<RisingEmber>().apply {
            repeat(22) {
                add(
                    RisingEmber(
                        nx = rng.nextFloat(),
                        ny = rng.nextFloat(),
                        speed = 0.04f + rng.nextFloat() * 0.07f,
                        size = 2.5f + rng.nextFloat() * 4.5f,
                        alpha = 0.25f + rng.nextFloat() * 0.45f,
                    )
                )
            }
        }
    }

    LaunchedEffect(muted) {
        if (muted) audioEngine.stop() else audioEngine.start()
    }
    DisposableEffect(Unit) {
        if (!muted) audioEngine.start()
        onDispose {
            audioEngine.stop()
            onStopVoice()
        }
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) lastNanos = nanos
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                rainTime += dt
                for (i in embers.indices) {
                    val e = embers[i]
                    e.ny -= e.speed * dt
                    if (e.ny < -0.04f) {
                        e.ny = 1.04f
                        e.nx = rng.nextFloat()
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF070B14))) {
        val fallbackPainter = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_heart_heal_bg_1798362611588)
        } else {
            null
        }
        AsyncImage(
            model = R.drawable.img_heart_heal_bg_1798362611588,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            placeholder = fallbackPainter,
            error = fallbackPainter,
            modifier = Modifier.fillMaxSize(),
        )

        // Moody warm twilight scrim for effortless readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF060913).copy(alpha = 0.62f),
                            Color(0xFF0B1020).copy(alpha = 0.44f),
                            Color(0xFF080A14).copy(alpha = 0.86f),
                        )
                    )
                )
        )

        // Gentle animated window rain + rising golden healing embers
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            for ((rx, baseY, spd) in rainDrops) {
                val y = ((baseY + rainTime * spd * 0.55f) % 1.08f - 0.04f) * h
                val x = rx * w
                drawLine(
                    color = Color(0xFFDDE7F5).copy(alpha = 0.16f),
                    start = Offset(x, y),
                    end = Offset(x - 3f, y + 34f),
                    strokeWidth = 1.4f,
                    cap = StrokeCap.Round,
                )
            }
            for (i in embers.indices) {
                val e = embers[i]
                val cx = e.nx * w
                val cy = e.ny * h
                drawCircle(
                    color = HealWarmAmber.copy(alpha = e.alpha * 0.35f),
                    radius = e.size * 3.0f,
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = Color(0xFFFFF4DC).copy(alpha = e.alpha),
                    radius = e.size,
                    center = Offset(cx, cy),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Top Minimal Glass Header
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
                        onClick = {
                            onStopVoice()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("close_heart_heal_button"),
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
                        text = stringResource(R.string.heal_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.4.sp,
                        ),
                        color = MistWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.heal_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = HealRoseGold.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (!muted) HealRoseGold.copy(alpha = 0.22f) else GlassSurface,
                    border = BorderStroke(1.dp, if (!muted) HealRoseGold else GlassBorder),
                ) {
                    IconButton(
                        onClick = { muted = !muted },
                        modifier = Modifier.testTag("heart_heal_mute_button"),
                    ) {
                        Icon(
                            imageVector = if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.heal_sound_toggle),
                            tint = if (muted) MistSecondary else HealWarmAmber,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Tab Pills
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("heal_tabs_row"),
            ) {
                items(HeartHealTab.entries) { tab ->
                    val selected = tab == activeTab
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) HealRoseGold.copy(alpha = 0.24f) else GlassSurface,
                        border = BorderStroke(1.dp, if (selected) HealRoseGold else GlassBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { activeTab = tab }
                            .testTag(tab.tag),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 15.dp)) {
                            Text(
                                text = stringResource(tab.labelRes),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) MistWhite else MistSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Main Translucent Sanctuary Card
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = GlassSurfaceElevated.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, HealRoseGold.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.padding(20.dp)) {
                        when (activeTab) {
                            HeartHealTab.LETTER -> UnsentLetterTab(
                                onRelease = {
                                    if (!muted) audioEngine.triggerReleaseChime()
                                    // Spawn an extra burst of rising golden embers for visual catharsis
                                    repeat(14) {
                                        embers.add(
                                            RisingEmber(
                                                nx = 0.15f + rng.nextFloat() * 0.70f,
                                                ny = 0.55f + rng.nextFloat() * 0.22f,
                                                speed = 0.08f + rng.nextFloat() * 0.10f,
                                                size = 3f + rng.nextFloat() * 5f,
                                                alpha = 0.7f,
                                            )
                                        )
                                    }
                                    if (embers.size > 48) {
                                        repeat(embers.size - 48) { embers.removeAt(0) }
                                    }
                                },
                            )
                            HeartHealTab.URGE -> UrgeRescueTab()
                            HeartHealTab.CLOSURE -> ClosureRitualTab()
                            HeartHealTab.COMFORT -> HeartComfortAiTab(
                                state = comfortState,
                                preferHinglish = preferHinglish,
                                isVoiceSpeaking = isVoiceSpeaking,
                                onToggleLanguage = onToggleLanguage,
                                onGenerate = onGenerateComfort,
                                onSpeak = onSpeak,
                                onStopVoice = onStopVoice,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.heal_crisis_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MistMuted.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}
