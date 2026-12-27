package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SanctuaryScene
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MistMuted
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.MistWhite
import kotlin.math.roundToInt

@Composable
fun SceneDock(
    activeScene: SanctuaryScene,
    stressLevel: Int,
    showStressPanel: Boolean,
    breathingActive: Boolean,
    timerActive: Boolean,
    onSelectScene: (SanctuaryScene) -> Unit,
    onStressChange: (Int) -> Unit,
    onToggleStressPanel: () -> Unit,
    onOpenCheckIn: () -> Unit,
    onToggleBreathing: () -> Unit,
    onOpenLetGo: () -> Unit,
    onOpenGrounding: () -> Unit,
    onOpenCalmAi: () -> Unit,
    onOpenTwilightGrove: () -> Unit,
    onOpenPranaMirror: () -> Unit,
    onOpenHeartHeal: () -> Unit,
    onOpenDreamMixer: () -> Unit,
    onOpenTimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = activeScene.accentColor

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        // Expandable live Stress Slider Panel
        AnimatedVisibility(
            visible = showStressPanel,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = GlassSurfaceElevated,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.label_stress_level),
                                style = MaterialTheme.typography.titleSmall,
                                color = MistWhite,
                            )
                            Text(
                                text = stringResource(R.string.stress_effect_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MistMuted,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                        ) {
                            Text(
                                text = "$stressLevel/10 • ${stressBandText(stressLevel)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MistWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Slider(
                        value = stressLevel.toFloat(),
                        onValueChange = { onStressChange(it.roundToInt()) },
                        valueRange = 1f..10f,
                        steps = 8,
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stress_slider"),
                    )
                }
            }
        }

        // Scrollable Stress-Relief Modes Strip
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quick_actions_row"),
        ) {
            item {
                QuickActionChip(
                    icon = Icons.Rounded.AutoAwesome,
                    label = stringResource(R.string.action_calm_ai),
                    selected = true,
                    accent = accent,
                    onClick = onOpenCalmAi,
                    testTag = "calm_ai_button",
                )
            }
            item {
                QuickActionChip(
                    icon = Icons.Rounded.Bedtime,
                    label = stringResource(R.string.action_twilight_grove),
                    selected = true,
                    accent = Color(0xFFFFD166),
                    onClick = onOpenTwilightGrove,
                    testTag = "twilight_grove_button",
                )
            }
            item {
                QuickActionChip(
                    icon = Icons.Rounded.GraphicEq,
                    label = stringResource(R.string.action_prana_mirror),
                    selected = true,
                    accent = Color(0xFF64DFDF),
                    onClick = onOpenPranaMirror,
                    testTag = "prana_mirror_button",
                )
            }
            item {
                QuickActionChip(
                    icon = Icons.Rounded.Favorite,
                    label = stringResource(R.string.action_heart_heal),
                    selected = true,
                    accent = Color(0xFFF2A7B5),
                    onClick = onOpenHeartHeal,
                    testTag = "heart_heal_button",
                )
            }
            item {
                QuickActionChip(
                    icon = Icons.Rounded.Tune,
                    label = stringResource(R.string.action_dream_mixer),
                    selected = true,
                    accent = Color(0xFFA5B4FC),
                    onClick = onOpenDreamMixer,
                    testTag = "dream_mixer_button",
                )
            }
            item {
                QuickActionChip(
                    icon = Icons.Rounded.SelfImprovement,
                    label = stringResource(R.string.action_check_in),
                    selected = false,
                    accent = accent,
                    onClick = onOpenCheckIn,
                    testTag = "checkin_button",
                )
            }
            item {
                QuickActionChip(
                    icon = Icons.Rounded.Air,
                    label = stringResource(R.string.action_breathe),
                    selected = breathingActive,
                    accent = accent,
                    onClick = onToggleBreathing,
                    testTag = "breathe_button",
                )
            }
            item {
                QuickActionChip(
                    icon = Icons.Rounded.AutoAwesome,
                    label = stringResource(R.string.action_let_go),
                    selected = false,
                    accent = accent,
                    onClick = onOpenLetGo,
                    testTag = "let_go_button",
                )
            }
            item {
                QuickActionChip(
                    icon = Icons.Rounded.Psychology,
                    label = stringResource(R.string.action_ground),
                    selected = false,
                    accent = accent,
                    onClick = onOpenGrounding,
                    testTag = "grounding_button",
                )
            }
            item {
                QuickActionChip(
                    icon = Icons.Rounded.Tune,
                    label = "$stressLevel/10",
                    selected = showStressPanel,
                    accent = accent,
                    onClick = onToggleStressPanel,
                    testTag = "stress_panel_button",
                )
            }
            item {
                QuickActionChip(
                    icon = Icons.Rounded.Timer,
                    label = stringResource(R.string.action_timer),
                    selected = timerActive,
                    accent = accent,
                    onClick = onOpenTimer,
                    testTag = "timer_button",
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // 10 Interactive 3D Sanctuary Worlds
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(SanctuaryScene.entries, key = { it.id }) { scene ->
                SceneCard(
                    scene = scene,
                    selected = scene == activeScene,
                    onClick = { onSelectScene(scene) },
                )
            }
        }
    }
}

@Composable
private fun QuickActionChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.24f) else GlassSurface,
        border = BorderStroke(1.dp, if (selected) accent else GlassBorder),
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 13.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else MistWhite,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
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

@Composable
private fun SceneCard(
    scene: SanctuaryScene,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) scene.accentColor else GlassBorder,
        ),
        modifier = Modifier
            .width(128.dp)
            .height(78.dp)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        scene.previewTopColor.copy(alpha = if (selected) 0.92f else 0.72f),
                        scene.previewBottomColor.copy(alpha = if (selected) 0.95f else 0.80f),
                    )
                ),
                shape = RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .testTag("scene_card_${scene.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(11.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = sceneIcon(scene),
                    contentDescription = null,
                    tint = scene.accentColor,
                    modifier = Modifier.size(18.dp),
                )
                if (scene.isAddedScene) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = scene.accentColor.copy(alpha = 0.2f),
                    ) {
                        Text(
                            text = "3D+",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = scene.accentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Column {
                Text(
                    text = stringResource(scene.nameRes),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MistWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(scene.badgeRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MistSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun sceneIcon(scene: SanctuaryScene): ImageVector = when (scene) {
    SanctuaryScene.RIVERSIDE -> Icons.Rounded.Water
    SanctuaryScene.PINE_FOREST -> Icons.Rounded.Forest
    SanctuaryScene.GOLDEN_MOUNTAIN -> Icons.Rounded.Landscape
    SanctuaryScene.AURORA_FJORD -> Icons.Rounded.Bedtime
    SanctuaryScene.ZEN_GARDEN -> Icons.Rounded.Spa
    SanctuaryScene.STARLIGHT_OCEAN -> Icons.Rounded.Waves
    SanctuaryScene.SUNSET_DESERT -> Icons.Rounded.WbTwilight
    SanctuaryScene.LOTUS_LAGOON -> Icons.Rounded.FilterVintage
    SanctuaryScene.SNOWY_CABIN -> Icons.Rounded.AcUnit
    SanctuaryScene.COSMIC_NEBULA -> Icons.Rounded.AutoAwesome
    SanctuaryScene.DAWN_VILLAGE -> Icons.Rounded.WbTwilight
    SanctuaryScene.HIMALAYAN_PEAK -> Icons.Rounded.Landscape
}

@Composable
private fun stressBandText(level: Int): String = when {
    level >= 8 -> stringResource(R.string.stress_band_high)
    level >= 6 -> stringResource(R.string.stress_band_moderate)
    level >= 4 -> stringResource(R.string.stress_band_mild)
    else -> stringResource(R.string.stress_band_calm)
}
