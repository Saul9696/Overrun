package com.example.overrun.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.sin
import kotlin.random.Random

private data class SpaceStar(
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color,
    val alpha: Float,
    val fallSpeed: Float,
    val depth: Float,
    val phase: Float,
    val twinkleSpeed: Float
)

private data class SpaceNebula(
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color,
    val drift: Float,
    val phase: Float,
    val depth: Float
)

val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun SpaceBackground(
    modifier: Modifier = Modifier,
    starCount: Int = 170,
    nebulaCount: Int = 4,
    gradientColors: List<Color> = listOf(
        Color(0xFF1A237E),
        Color(0xFF0D1117),
        Color(0xFF000000)
    )
) {
    val stars = remember(starCount) {
        List(starCount) {
            val layer = it % 3
            val (radius, alpha, fallSpeed, depth) = when (layer) {
                0 -> Quad(
                    Random.nextFloat() * 0.6f + 0.5f,
                    0.18f + Random.nextFloat() * 0.14f,
                    0.005f + Random.nextFloat() * 0.005f,
                    0.03f
                )
                1 -> Quad(
                    Random.nextFloat() * 0.9f + 1.2f,
                    0.35f + Random.nextFloat() * 0.2f,
                    0.014f + Random.nextFloat() * 0.006f,
                    0.07f
                )
                else -> Quad(
                    Random.nextFloat() * 1.2f + 2.0f,
                    0.55f + Random.nextFloat() * 0.3f,
                    0.038f + Random.nextFloat() * 0.018f,
                    0.14f
                )
            }
            val color = when (it % 6) {
                0 -> Color(0xFFBBDEFB)
                1 -> Color(0xFFFFF9C4)
                2 -> Color(0xFFB2EBF2)
                else -> Color.White
            }
            SpaceStar(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                radius = radius,
                color = color,
                alpha = alpha,
                fallSpeed = fallSpeed,
                depth = depth,
                phase = Random.nextFloat() * 6.28f,
                twinkleSpeed = 0.8f + Random.nextFloat() * 1.6f
            )
        }
    }

    val nebulae = remember(nebulaCount) {
        val colors = listOf(
            Color(0xFF4A148C),
            Color(0xFF1A237E),
            Color(0xFF880E4F),
            Color(0xFF004D40)
        )
        List(nebulaCount) {
            SpaceNebula(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                radius = Random.nextFloat() * 0.3f + 0.15f,
                color = colors[it % colors.size].copy(alpha = 0.07f),
                drift = Random.nextFloat() * 0.006f + 0.002f,
                phase = Random.nextFloat() * 6.28f,
                depth = 0.02f + Random.nextFloat() * 0.03f
            )
        }
    }

    val reduceMotion = LocalReduceMotion.current
    var timeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    timeSec += (nanos - lastNanos) / 1_000_000_000f
                }
                lastNanos = nanos
            }
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = if (reduceMotion) 0f else timeSec
        drawRect(brush = Brush.verticalGradient(gradientColors), size = size)

        for (nebula in nebulae) {
            val nx = wrapFraction(
                nebula.x + sin(t * 0.02f + nebula.phase) * 0.025f -
                    t * 0.004f * nebula.depth
            ) * w
            val ny = (wrapFraction(nebula.y + t * nebula.drift, 1.2f) - 0.1f) * h
            val nr = nebula.radius * w * (1f + 0.05f * sin(t * 0.15f + nebula.phase))
            drawNebulaCloud(Offset(nx, ny), nr, nebula.color)
        }

        for (star in stars) {
            val sy = wrapFraction(star.y + t * star.fallSpeed) * h
            val sway = sin(t * (0.12f + star.fallSpeed * 3f) + star.phase) *
                (3f + star.depth * 55f)
            val cameraDrift = t * w * (0.0015f + star.depth * 0.02f)
            val sx = wrapPixels(star.x * w + sway + cameraDrift, w)
            val twinkle = 0.75f + 0.25f * sin(t * star.twinkleSpeed + star.phase)
            drawCircle(
                color = star.color.copy(alpha = star.alpha * twinkle),
                radius = star.radius,
                center = Offset(sx, sy)
            )
        }
    }
}

private data class Quad(
    val radius: Float,
    val alpha: Float,
    val fallSpeed: Float,
    val depth: Float
)

private fun DrawScope.drawNebulaCloud(center: Offset, radius: Float, color: Color) {
    drawSoftBlob(center, radius, color)
    drawSoftBlob(
        center = Offset(center.x - radius * 0.42f, center.y + radius * 0.16f),
        radius = radius * 0.72f,
        color = color.copy(alpha = color.alpha * 0.68f)
    )
    drawSoftBlob(
        center = Offset(center.x + radius * 0.40f, center.y - radius * 0.14f),
        radius = radius * 0.78f,
        color = color.copy(alpha = color.alpha * 0.74f)
    )
}

private fun DrawScope.drawSoftBlob(center: Offset, radius: Float, color: Color) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color, color.copy(alpha = 0f)),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

private fun wrapFraction(value: Float, span: Float = 1f): Float =
    ((value % span) + span) % span

private fun wrapPixels(value: Float, size: Float): Float =
    if (size <= 0f) 0f else ((value % size) + size) % size
