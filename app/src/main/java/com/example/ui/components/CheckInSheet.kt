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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CheckInRecord
import com.example.data.SanctuaryScene
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MistMuted
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.MistWhite
import com.example.ui.theme.ObsidianBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CheckInSheet(
    initialTab: Int,
    initialStress: Int,
    history: List<CheckInRecord>,
    accent: Color,
    isAfterSession: Boolean = false,
    onSubmit: (score: Int, scene: SanctuaryScene) -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var mentalLoad by remember { mutableFloatStateOf(initialStress.toFloat()) }
    var bodyTension by remember { mutableFloatStateOf(initialStress.toFloat()) }
    var energyDrain by remember { mutableFloatStateOf((initialStress - 0.5f).coerceIn(1f, 10f)) }

    val computedScore = ((mentalLoad * 0.42f + bodyTension * 0.36f + energyDrain * 0.22f))
        .roundToInt()
        .coerceIn(1, 10)
    val recommendedScene = SanctuaryScene.recommendedForStress(computedScore)

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.52f))
            .clickable(onClick = onDismiss),
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = GlassSurfaceElevated,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .clickable(enabled = false) {}
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 18.dp),
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.checkin_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MistWhite,
                        )
                        Text(
                            text = stringResource(R.string.checkin_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MistSecondary,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_checkin_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = MistSecondary,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Tab Pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TabPill(
                        label = stringResource(R.string.checkin_new_tab),
                        selected = selectedTab == 0,
                        accent = accent,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f).testTag("checkin_tab_new"),
                    )
                    TabPill(
                        label = "${stringResource(R.string.checkin_history_tab)} (${history.size})",
                        selected = selectedTab == 1,
                        accent = accent,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f).testTag("checkin_tab_history"),
                    )
                }

                Spacer(Modifier.height(16.dp))

                if (selectedTab == 0) {
                    CheckInSliderRow(
                        title = stringResource(R.string.checkin_q_mind),
                        lowLabel = stringResource(R.string.checkin_q_mind_low),
                        highLabel = stringResource(R.string.checkin_q_mind_high),
                        value = mentalLoad,
                        accent = recommendedScene.accentColor,
                        onValueChange = { mentalLoad = it },
                    )
                    Spacer(Modifier.height(10.dp))
                    CheckInSliderRow(
                        title = stringResource(R.string.checkin_q_body),
                        lowLabel = stringResource(R.string.checkin_q_body_low),
                        highLabel = stringResource(R.string.checkin_q_body_high),
                        value = bodyTension,
                        accent = recommendedScene.accentColor,
                        onValueChange = { bodyTension = it },
                    )
                    Spacer(Modifier.height(10.dp))
                    CheckInSliderRow(
                        title = stringResource(R.string.checkin_q_energy),
                        lowLabel = stringResource(R.string.checkin_q_energy_low),
                        highLabel = stringResource(R.string.checkin_q_energy_high),
                        value = energyDrain,
                        accent = recommendedScene.accentColor,
                        onValueChange = { energyDrain = it },
                    )

                    Spacer(Modifier.height(16.dp))

                    // Instant recommendation preview card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, recommendedScene.accentColor.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        recommendedScene.previewTopColor.copy(alpha = 0.85f),
                                        recommendedScene.previewBottomColor.copy(alpha = 0.92f),
                                    )
                                ),
                                shape = RoundedCornerShape(18.dp),
                            ),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.checkin_recommended_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = recommendedScene.accentColor,
                                )
                                Text(
                                    text = stringResource(recommendedScene.nameRes),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MistWhite,
                                )
                                Text(
                                    text = stringResource(recommendedScene.subtitleRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MistSecondary,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = recommendedScene.accentColor.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, recommendedScene.accentColor),
                                modifier = Modifier.size(56.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$computedScore",
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MistWhite,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { onSubmit(computedScore, recommendedScene) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = recommendedScene.accentColor,
                            contentColor = ObsidianBg,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("enter_recommended_scene_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isAfterSession) {
                                "Save Score & Enter ${stringResource(recommendedScene.nameRes)}"
                            } else {
                                "${stringResource(R.string.action_enter_scene)} — ${stringResource(recommendedScene.nameRes)}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    // Local history & trend sparkline
                    if (history.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MistMuted,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.checkin_empty_history),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistSecondary,
                            )
                        }
                    } else {
                        StressTrendChart(
                            records = history.take(12).reversed(),
                            accent = accent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp),
                        ) {
                            items(history) { item ->
                                HistoryRow(item)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            TextButton(
                                onClick = onClearHistory,
                                modifier = Modifier.testTag("clear_history_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = MistSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Clear Local Log", color = MistSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, if (selected) accent else GlassBorder),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MistWhite else MistSecondary,
            )
        }
    }
}

@Composable
private fun CheckInSliderRow(
    title: String,
    lowLabel: String,
    highLabel: String,
    value: Float,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MistWhite,
            )
            Text(
                text = "${value.roundToInt()}/10",
                style = MaterialTheme.typography.labelLarge,
                color = accent,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 1f..10f,
            steps = 8,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f),
            ),
            modifier = Modifier.height(32.dp),
        )
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(lowLabel, style = MaterialTheme.typography.labelSmall, color = MistMuted)
            Text(highLabel, style = MaterialTheme.typography.labelSmall, color = MistMuted)
        }
    }
}

@Composable
private fun StressTrendChart(
    records: List<CheckInRecord>,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.04f),
        border = BorderStroke(1.dp, GlassBorder),
        modifier = modifier,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp)) {
            if (records.size < 2) {
                val y = size.height * (1f - (records.first().stressScore - 1f) / 9f)
                drawCircle(accent, radius = 6.dp.toPx(), center = Offset(size.width / 2f, y))
                return@Canvas
            }
            val stepX = size.width / (records.size - 1)
            val path = Path()
            records.forEachIndexed { idx, rec ->
                val x = idx * stepX
                val y = size.height * (1f - (rec.stressScore - 1f) / 9f)
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = accent,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )
            records.forEachIndexed { idx, rec ->
                val x = idx * stepX
                val y = size.height * (1f - (rec.stressScore - 1f) / 9f)
                drawCircle(accent, radius = 4.dp.toPx(), center = Offset(x, y))
                drawCircle(MistWhite, radius = 1.6.dp.toPx(), center = Offset(x, y))
            }
        }
    }
}

@Composable
private fun HistoryRow(record: CheckInRecord) {
    val scene = SanctuaryScene.fromId(record.sceneId)
    val dateFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
        ) {
            Column {
                Text(
                    text = stringResource(scene.nameRes) +
                        if (record.sessionMinutes > 0) " • ${record.sessionMinutes}m reset" else "",
                    style = MaterialTheme.typography.titleSmall,
                    color = MistWhite,
                )
                Text(
                    text = dateFmt.format(Date(record.timestampMillis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MistMuted,
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = scene.accentColor.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, scene.accentColor.copy(alpha = 0.6f)),
            ) {
                Text(
                    text = "${record.stressScore}/10",
                    style = MaterialTheme.typography.labelMedium,
                    color = MistWhite,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}
