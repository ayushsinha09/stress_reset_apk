package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.MistWhite
import com.example.ui.theme.ObsidianBg

private data class GroundStep(
    val count: String,
    val title: String,
    val prompt: String,
    val icon: ImageVector,
)

@Composable
fun GroundingOverlay(
    accent: Color,
    onComplete: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val steps = remember {
        listOf(
            GroundStep("5", "Notice 5 Things You See", "Look softly at the light, shadows, or horizon around you.", Icons.Rounded.Visibility),
            GroundStep("4", "Feel 4 Things You Touch", "Notice your feet on the floor, your hands, or the phone in your grip.", Icons.Rounded.TouchApp),
            GroundStep("3", "Hear 3 Calm Sounds", "Listen gently to the ambient soundscape or quiet room around you.", Icons.Rounded.Hearing),
            GroundStep("2", "Notice 2 Scents Around You", "Take an easy inhale and observe the air around you.", Icons.Rounded.Spa),
            GroundStep("1", "Take 1 Slow, Deep Breath", "Relax your jaw, drop your shoulders, and exhale longer than you inhaled.", Icons.Rounded.Air),
        )
    }

    var stepIndex by remember { mutableIntStateOf(0) }
    val step = steps[stepIndex]

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.48f))
            .clickable(onClick = onDismiss),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = GlassSurfaceElevated,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {},
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(22.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.ground_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MistWhite,
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_grounding_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = MistSecondary,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.ground_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MistSecondary,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(20.dp))

                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.18f),
                    border = BorderStroke(1.5.dp, accent),
                    modifier = Modifier.size(86.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(step.icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                        Text(
                            text = step.count,
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp, fontWeight = FontWeight.Medium),
                            color = MistWhite,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MistWhite,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = step.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistSecondary,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(18.dp))

                // Progress dots
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    steps.indices.forEach { idx ->
                        val active = idx <= stepIndex
                        Box(
                            modifier = Modifier
                                .size(width = if (idx == stepIndex) 24.dp else 8.dp, height = 8.dp)
                                .background(
                                    color = if (active) accent else Color.White.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(50),
                                )
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = {
                        if (stepIndex < steps.lastIndex) {
                            stepIndex++
                        } else {
                            onComplete()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("grounding_next_button"),
                ) {
                    Text(
                        text = if (stepIndex < steps.lastIndex) {
                            stringResource(R.string.ground_next)
                        } else {
                            stringResource(R.string.ground_finish)
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
