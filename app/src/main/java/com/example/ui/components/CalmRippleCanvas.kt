package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

data class TapRipple(
    val id: Long,
    val x: Float,
    val y: Float,
    val startNanos: Long,
)

/**
 * Tactile luminous ripple & sparkle overlay triggered when the user taps anywhere on the 3D view.
 * Non-interactive (passes all touches through to OpenGL drag & tap handlers).
 */
@Composable
fun CalmRippleCanvas(
    ripples: List<TapRipple>,
    accent: Color,
    onPrune: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (ripples.isEmpty()) return

    var frameNanos by remember { mutableLongStateOf(System.nanoTime()) }

    LaunchedEffect(ripples.isNotEmpty()) {
        while (ripples.isNotEmpty()) {
            withFrameNanos { nanos ->
                frameNanos = nanos
                onPrune(nanos)
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val durationNanos = 1_550_000_000f
        ripples.forEach { ripple ->
            val t = ((frameNanos - ripple.startNanos) / durationNanos).coerceIn(0f, 1f)
            val ease = 1f - (1f - t) * (1f - t)
            val alpha = (1f - t) * 0.65f
            val r1 = (12f + ease * 115f).dp.toPx()
            val r2 = (4f + ease * 68f).dp.toPx()
            val center = Offset(ripple.x, ripple.y)

            drawCircle(
                color = accent.copy(alpha = alpha),
                radius = r1,
                center = center,
                style = Stroke(width = (2.2f * (1f - t * 0.6f)).dp.toPx()),
            )
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.6f),
                radius = r2,
                center = center,
                style = Stroke(width = 1.4.dp.toPx()),
            )
            // Tiny floating light sparks radiating gently outward
            for (i in 0 until 6) {
                val angle = (i.toFloat() / 6f) * 6.28318f + ripple.id * 0.37f
                val dist = (10f + ease * 64f).dp.toPx()
                val px = center.x + cos(angle) * dist
                val py = center.y + sin(angle) * dist - ease * 18.dp.toPx()
                drawCircle(
                    color = accent.copy(alpha = alpha * 0.85f),
                    radius = (3.2f * (1f - t * 0.5f)).dp.toPx(),
                    center = Offset(px, py),
                )
            }
        }
    }
}
