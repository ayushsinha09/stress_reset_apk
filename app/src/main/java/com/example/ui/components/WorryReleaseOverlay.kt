package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MistMuted
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.MistWhite
import com.example.ui.theme.ObsidianBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun WorryReleaseOverlay(
    accent: Color,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    var worryText by remember { mutableStateOf("") }
    var releasing by remember { mutableStateOf(false) }
    var releasedDone by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val particles = remember {
        val rng = Random(2026)
        List(36) {
            Triple(
                (rng.nextFloat() - 0.5f) * 260f,
                (rng.nextFloat() - 0.5f) * 90f,
                4f + rng.nextFloat() * 10f,
            )
        }
    }

    LaunchedEffect(releasing) {
        if (releasing) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            )
            releasedDone = true
            delay(1400L)
            onDismiss()
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(enabled = !releasing, onClick = onDismiss),
    ) {
        if (releasing) {
            val t = progress.value
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().padding(32.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f - t * 240.dp.toPx()
                    // Glowing soft aura expanding and drifting upward
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = (1f - t) * 0.45f),
                                Color.Transparent,
                            ),
                            center = Offset(cx, cy),
                            radius = (90f + t * 180f).dp.toPx(),
                        ),
                        center = Offset(cx, cy),
                        radius = (90f + t * 180f).dp.toPx(),
                    )
                    particles.forEachIndexed { idx, (dx, dy, baseSize) ->
                        val swirl = sin(t * 5f + idx) * 22f
                        val lift = t * (220f + (idx % 7) * 55f)
                        val px = cx + dx * (0.4f + t * 1.15f) + swirl
                        val py = cy + dy - lift * 0.55f + cos(t * 4f + idx) * 14f
                        val alpha = ((1f - t) * (0.65f + 0.35f * sin(idx.toFloat()))).coerceIn(0f, 1f)
                        drawCircle(
                            color = if (idx % 2 == 0) accent.copy(alpha = alpha) else MistWhite.copy(alpha = alpha),
                            radius = (baseSize * (1f - t * 0.45f)).dp.toPx() * 0.45f,
                            center = Offset(px, py),
                        )
                    }
                }

                if (!releasedDone) {
                    Text(
                        text = worryText.trim(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MistWhite,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .widthIn(max = 320.dp)
                            .graphicsLayer {
                                translationY = -t * 320f
                                alpha = (1f - t * 1.18f).coerceIn(0f, 1f)
                                scaleX = 1f - t * 0.18f
                                scaleY = 1f - t * 0.18f
                            },
                    )
                } else {
                    Text(
                        text = stringResource(R.string.let_go_done),
                        style = MaterialTheme.typography.titleLarge,
                        color = accent,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = GlassSurfaceElevated,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {},
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.let_go_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MistWhite,
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_let_go_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = MistSecondary,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.let_go_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MistSecondary,
                    )
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = worryText,
                        onValueChange = { if (it.length <= 160) worryText = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.let_go_placeholder),
                                color = MistMuted,
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = MistWhite,
                            unfocusedTextColor = MistWhite,
                            cursorColor = accent,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("let_go_input"),
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (worryText.isNotBlank()) {
                                scope.launch { releasing = true }
                            }
                        },
                        enabled = worryText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = ObsidianBg,
                            disabledContainerColor = accent.copy(alpha = 0.25f),
                            disabledContentColor = MistSecondary,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("release_worry_button"),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.let_go_button),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}
