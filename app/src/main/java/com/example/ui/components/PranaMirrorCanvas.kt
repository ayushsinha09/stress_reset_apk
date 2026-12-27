package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.engine.cymaticWaveRadius
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal class PranaParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    val phase: Float,
    val hueBias: Float,
)

internal class PranaRippleRing(
    var radius: Float,
    val maxRadius: Float,
    val color: Color,
    var alpha: Float,
)

internal fun DrawScope.drawPranaBackgroundAura(
    center: Offset,
    energy: Float,
    isHum: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
) {
    val maxDim = size.maxDimension
    val coreColor = if (isHum) Color(0xFFFFD166) else primaryColor
    val outerGlowRadius = maxDim * (0.48f + energy * 0.28f)

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF060914),
                Color(0xFF0B1226),
                Color(0xFF070B16),
            )
        )
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                coreColor.copy(alpha = 0.22f + energy * 0.26f),
                secondaryColor.copy(alpha = 0.12f + energy * 0.14f),
                Color.Transparent,
            ),
            center = center,
            radius = outerGlowRadius,
        ),
        radius = outerGlowRadius,
        center = center,
    )
}

internal fun DrawScope.drawSacredMandala(
    center: Offset,
    timeSec: Float,
    energy: Float,
    tiltX: Float,
    tiltY: Float,
    primaryColor: Color,
    secondaryColor: Color,
    isHum: Boolean,
    reusablePath: Path,
) {
    val base = min(size.width, size.height) * 0.28f
    val ringCount = 5
    val segments = 96

    // Outer Flower-of-Life sacred arc ring
    val flowerRadius = base * (0.72f + energy * 0.28f)
    val petalCount = 12
    for (i in 0 until petalCount) {
        val a = timeSec * 0.12f + (i * 2f * PI.toFloat() / petalCount)
        val px = center.x + cos(a) * flowerRadius * 0.48f
        val py = center.y + sin(a) * flowerRadius * 0.48f
        drawCircle(
            color = secondaryColor.copy(alpha = 0.13f + energy * 0.16f),
            radius = flowerRadius * 0.48f,
            center = Offset(px, py),
            style = Stroke(width = 1.4f + energy * 1.4f),
        )
    }

    // Mathematical Chladni cymatic standing-wave rings
    for (rIdx in 0 until ringCount) {
        val frac = (rIdx + 1) / ringCount.toFloat()
        val ringBase = base * (0.36f + frac * 0.86f) * (1f + energy * 0.16f)
        val lobes = 6 + rIdx * 2
        reusablePath.reset()
        for (s in 0..segments) {
            val angle = (s.toFloat() / segments) * (2f * PI.toFloat())
            val rad = cymaticWaveRadius(
                baseRadius = ringBase,
                angleRad = angle + if (rIdx % 2 == 0) timeSec * 0.18f else -timeSec * 0.15f,
                timeSec = timeSec * (0.9f + rIdx * 0.16f),
                lobes = lobes,
                energy = energy,
                tiltOffset = (tiltX + tiltY) * 0.5f,
            )
            val x = center.x + cos(angle) * rad
            val y = center.y + sin(angle) * rad
            if (s == 0) reusablePath.moveTo(x, y) else reusablePath.lineTo(x, y)
        }
        reusablePath.close()

        val ringColor = when {
            isHum && rIdx % 2 == 0 -> Color(0xFFFFD166)
            rIdx % 2 == 0 -> primaryColor
            else -> secondaryColor
        }
        drawPath(
            path = reusablePath,
            color = ringColor.copy(alpha = 0.18f + (1f - frac * 0.5f) * (0.24f + energy * 0.34f)),
            style = Stroke(width = if (rIdx == 1) 4.2f else 2.2f, cap = StrokeCap.Round),
        )
    }

    // Luminous center bindu
    val binduR = 12f + energy * 24f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF8E1), primaryColor.copy(alpha = 0.7f), Color.Transparent),
            center = center,
            radius = binduR * 2.5f,
        ),
        radius = binduR * 2.5f,
        center = center,
    )
}

internal fun DrawScope.drawBloomingLotus(
    center: Offset,
    timeSec: Float,
    energy: Float,
    primaryColor: Color,
    secondaryColor: Color,
    isHum: Boolean,
    reusablePath: Path,
) {
    val maxR = min(size.width, size.height) * 0.36f
    val bloom = 0.42f + energy * 0.58f
    val layers = listOf(
        Triple(12, maxR * (0.58f + bloom * 0.36f), secondaryColor),
        Triple(10, maxR * (0.44f + bloom * 0.28f), primaryColor),
        Triple(8, maxR * (0.28f + bloom * 0.18f), if (isHum) Color(0xFFFFD166) else Color(0xFFFFE5B4)),
    )

    layers.forEachIndexed { layerIdx, (count, len, color) ->
        val spin = timeSec * (0.10f - layerIdx * 0.03f) * (if (layerIdx % 2 == 0) 1f else -1f)
        val widthFactor = 0.28f + bloom * 0.14f
        for (i in 0 until count) {
            val angleDeg = Math.toDegrees((spin + i * 2.0 * PI / count)).toFloat()
            rotate(degrees = angleDeg, pivot = center) {
                reusablePath.reset()
                reusablePath.moveTo(center.x, center.y)
                reusablePath.cubicTo(
                    center.x - len * widthFactor,
                    center.y - len * 0.40f,
                    center.x - len * (widthFactor * 0.65f),
                    center.y - len * 0.85f,
                    center.x,
                    center.y - len,
                )
                reusablePath.cubicTo(
                    center.x + len * (widthFactor * 0.65f),
                    center.y - len * 0.85f,
                    center.x + len * widthFactor,
                    center.y - len * 0.40f,
                    center.x,
                    center.y,
                )
                reusablePath.close()

                drawPath(
                    path = reusablePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            color.copy(alpha = 0.34f + energy * 0.28f),
                            color.copy(alpha = 0.04f),
                        ),
                        startY = center.y - len,
                        endY = center.y,
                    ),
                )
                drawPath(
                    path = reusablePath,
                    color = color.copy(alpha = 0.48f + energy * 0.30f),
                    style = Stroke(width = 1.6f),
                )
            }
        }
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF8E1), Color(0xFFFFD166).copy(alpha = 0.65f), Color.Transparent),
            center = center,
            radius = 48f + energy * 38f,
        ),
        radius = 48f + energy * 38f,
        center = center,
    )
}

internal fun DrawScope.drawCosmicPortal(
    center: Offset,
    timeSec: Float,
    energy: Float,
    tiltX: Float,
    tiltY: Float,
    primaryColor: Color,
    secondaryColor: Color,
    isHum: Boolean,
    reusablePath: Path,
) {
    val maxR = size.maxDimension * 0.56f
    val ringCount = 16
    val speed = 0.18f + energy * 0.42f

    for (i in 0 until ringCount) {
        val rawZ = ((i.toFloat() / ringCount) + timeSec * speed) % 1f
        val depth = rawZ * rawZ
        val r = 18f + depth * maxR
        val shiftX = tiltX * 140f * (1f - depth)
        val shiftY = tiltY * 140f * (1f - depth)
        val cx = center.x + shiftX
        val cy = center.y + shiftY

        val alpha = (rawZ * (1f - rawZ) * 4f).coerceIn(0f, 1f) * (0.28f + energy * 0.44f)
        val color = when {
            isHum && i % 3 == 0 -> Color(0xFFFFD166)
            i % 2 == 0 -> primaryColor
            else -> secondaryColor
        }

        // Subtle warped polygon portal ring
        val sides = 8
        reusablePath.reset()
        for (s in 0..sides) {
            val a = timeSec * 0.35f + i * 0.22f + s * (2f * PI.toFloat() / sides)
            val wobble = 1f + sin(a * 3f + timeSec) * (0.04f + energy * 0.08f)
            val px = cx + cos(a) * r * wobble
            val py = cy + sin(a) * r * wobble
            if (s == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
        }
        reusablePath.close()
        drawPath(
            path = reusablePath,
            color = color.copy(alpha = alpha),
            style = Stroke(width = 1.6f + depth * (2.6f + energy * 2.4f)),
        )
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFFFF).copy(alpha = 0.9f), primaryColor.copy(alpha = 0.55f), Color.Transparent),
            center = Offset(center.x + tiltX * 140f, center.y + tiltY * 140f),
            radius = 52f + energy * 40f,
        ),
        radius = 52f + energy * 40f,
        center = Offset(center.x + tiltX * 140f, center.y + tiltY * 140f),
    )
}

internal fun DrawScope.drawAuroraRibbons(
    center: Offset,
    timeSec: Float,
    energy: Float,
    tiltX: Float,
    tiltY: Float,
    primaryColor: Color,
    secondaryColor: Color,
    isHum: Boolean,
    reusablePath: Path,
) {
    val lines = 9
    val steps = 42
    val w = size.width
    val h = size.height
    for (l in 0 until lines) {
        val norm = l / (lines - 1f)
        val baseY = h * (0.20f + norm * 0.60f)
        reusablePath.reset()
        for (s in 0..steps) {
            val u = s / steps.toFloat()
            val x = u * w
            val wave1 = sin(u * 4.5f + timeSec * (0.8f + norm * 0.4f) + l * 0.65f)
            val wave2 = cos(u * 7.2f - timeSec * 1.1f + l * 0.35f)
            val distToCenter = (x - center.x) / (w * 0.45f)
            val pull = kotlin.math.exp(-distToCenter * distToCenter * 1.8f)
            val amp = (28f + energy * 110f) * (0.45f + pull * 0.85f)
            val y = baseY + (wave1 * 0.68f + wave2 * 0.32f) * amp + tiltY * 55f * (norm - 0.5f) + tiltX * 28f * sin(u * PI.toFloat())
            if (s == 0) reusablePath.moveTo(x, y) else reusablePath.lineTo(x, y)
        }
        val color = when {
            isHum && l == lines / 2 -> Color(0xFFFFD166)
            l % 2 == 0 -> primaryColor
            else -> secondaryColor
        }
        drawPath(
            path = reusablePath,
            color = color.copy(alpha = 0.14f + energy * 0.22f),
            style = Stroke(width = 16f + energy * 14f, cap = StrokeCap.Round),
        )
        drawPath(
            path = reusablePath,
            color = color.copy(alpha = 0.52f + energy * 0.36f),
            style = Stroke(width = 2.6f + energy * 2.2f, cap = StrokeCap.Round),
        )
    }
}

internal fun DrawScope.drawPranaParticlesAndRipples(
    particles: List<PranaParticle>,
    ripples: List<PranaRippleRing>,
    timeSec: Float,
    energy: Float,
    primaryColor: Color,
    secondaryColor: Color,
    isHum: Boolean,
) {
    for (i in ripples.indices) {
        val rp = ripples[i]
        drawCircle(
            color = rp.color.copy(alpha = rp.alpha),
            radius = rp.radius,
            center = center,
            style = Stroke(width = 2.4f + rp.alpha * 3.2f),
        )
    }
    for (i in particles.indices) {
        val p = particles[i]
        val twinkle = (0.55f + 0.45f * sin(timeSec * 2.1f + p.phase)).coerceIn(0.15f, 1f)
        val c = when {
            isHum && p.hueBias > 0.65f -> Color(0xFFFFD166)
            p.hueBias > 0.45f -> primaryColor
            else -> secondaryColor
        }
        val r = p.radius * (1f + energy * 0.85f)
        drawCircle(
            color = c.copy(alpha = twinkle * (0.20f + energy * 0.25f)),
            radius = r * 3.2f,
            center = Offset(p.x, p.y),
        )
        drawCircle(
            color = Color(0xFFFFF8E1).copy(alpha = twinkle * (0.65f + energy * 0.3f)),
            radius = r,
            center = Offset(p.x, p.y),
        )
    }
}
