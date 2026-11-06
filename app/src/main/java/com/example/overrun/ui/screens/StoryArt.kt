package com.example.overrun.ui.screens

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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val KadeAccent = Color(0xFF2D7FF9)

internal fun DrawScope.drawStoryOverlay(w: Float, h: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            0f to Color(0xA80A0D1A),
            0.24f to Color(0x000A0D1A),
            startY = 0f,
            endY = h
        )
    )
    drawRect(
        brush = Brush.verticalGradient(
            0.54f to Color.Transparent,
            1f to Color(0xE0070812),
            startY = 0f,
            endY = h
        )
    )
    drawRect(
        brush = Brush.radialGradient(
            0f to Color.Transparent,
            1f to Color(0x66000000),
            center = Offset(w * 0.5f, h * 0.36f),
            radius = w * 0.98f
        )
    )
}

internal fun DrawScope.drawStoryScene(bubbleIndex: Int, phase: Float) {
    val w = size.width
    val h = size.height
    val t = phase * (2f * PI.toFloat())

    when (bubbleIndex) {
        0 -> drawDriftScene(w, h, t)
        1 -> drawContactScene(w, h, t)
        2 -> drawScatterScene(w, h, t)
        3 -> drawCrashScene(w, h, t)
        4 -> drawDescentScene(w, h, t)
        else -> drawLastStandScene(w, h, t)
    }

    if (bubbleIndex >= 3) {
        drawStoryCharacters(bubbleIndex, w, h, t)
    }
}

private fun DrawScope.softGlow(center: Offset, radius: Float, color: Color, alpha: Float) {
    if (radius <= 0f || alpha <= 0f) return
    drawCircle(
        brush = Brush.radialGradient(
            0f to color.copy(alpha = (color.alpha * alpha).coerceIn(0f, 1f)),
            1f to color.copy(alpha = 0f),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

private fun DrawScope.drawGround(w: Float, h: Float, horizon: Float, top: Color, bottom: Color) {
    drawRect(
        brush = Brush.verticalGradient(0f to top, 1f to bottom, startY = horizon, endY = h),
        topLeft = Offset(0f, horizon),
        size = Size(w, h - horizon)
    )
}

private fun DrawScope.drawDust(
    w: Float,
    h: Float,
    horizon: Float,
    t: Float,
    color: Color,
    count: Int = 18
) {
    val cycle = t / (2f * PI.toFloat())
    repeat(count) { i ->
        val seed = i * 0.618f
        val speed = 0.05f + (i % 3) * 0.02f
        val progress = (cycle * speed + seed) % 1f
        val y = horizon - progress * h * 0.42f
        val x = (seed * w + sin(t + i) * w * 0.018f) % w
        val radius = w * (0.0015f + (i % 4) * 0.0008f)
        drawCircle(
            color = color.copy(alpha = 0.08f + (i % 5) * 0.02f),
            radius = radius,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawDriftScene(w: Float, h: Float, t: Float) {
    val sun = Offset(w * 0.08f, h * 0.13f)
    softGlow(sun, w * 0.4f, Color(0xFFFFB066), 0.34f)
    drawCircle(Color(0xFFFFE0B2), w * 0.017f, sun)

    val planetCenter = Offset(w * 0.84f, h * 0.6f)
    val planetRadius = w * 0.46f
    softGlow(planetCenter, planetRadius * 1.35f, Color(0xFF4C8DFF), 0.32f)

    drawCircle(
        brush = Brush.radialGradient(
            0f to Color(0xFF9ED2FF),
            0.4f to Color(0xFF4B84E0),
            0.78f to Color(0xFF1B2F66),
            1f to Color(0xFF070C1C),
            center = Offset(
                planetCenter.x - planetRadius * 0.35f,
                planetCenter.y - planetRadius * 0.4f
            ),
            radius = planetRadius * 1.5f
        ),
        radius = planetRadius,
        center = planetCenter
    )

    rotate(-16f, planetCenter) {
        drawOval(
            color = Color(0xFFB7DEFF).copy(alpha = 0.14f),
            topLeft = Offset(
                planetCenter.x - planetRadius * 0.92f,
                planetCenter.y - planetRadius * 0.25f
            ),
            size = Size(planetRadius * 1.84f, planetRadius * 0.18f),
            style = Stroke(width = planetRadius * 0.08f)
        )
        drawOval(
            color = Color(0xFF0A1636).copy(alpha = 0.35f),
            topLeft = Offset(
                planetCenter.x - planetRadius,
                planetCenter.y + planetRadius * 0.12f
            ),
            size = Size(planetRadius * 2f, planetRadius * 0.5f),
            style = Stroke(width = planetRadius * 0.16f)
        )
        drawOval(
            color = Color(0xFF9CC9FF).copy(alpha = 0.16f),
            topLeft = Offset(
                planetCenter.x - planetRadius * 1.5f,
                planetCenter.y - planetRadius * 0.42f
            ),
            size = Size(planetRadius * 3f, planetRadius * 0.84f),
            style = Stroke(width = planetRadius * 0.045f)
        )
    }

    drawCircle(
        brush = Brush.radialGradient(
            0f to Color.Transparent,
            0.55f to Color.Transparent,
            1f to Color(0xCC01040C),
            center = Offset(
                planetCenter.x - planetRadius * 0.4f,
                planetCenter.y - planetRadius * 0.45f
            ),
            radius = planetRadius * 1.4f
        ),
        radius = planetRadius,
        center = planetCenter
    )

    repeat(5) { i ->
        val y = h * (0.12f + i * 0.055f)
        val length = w * (0.08f + (i % 3) * 0.04f)
        drawLine(
            color = Color(0xFFB7DEFF).copy(alpha = 0.12f),
            start = Offset(w * 0.02f, y),
            end = Offset(w * 0.02f + length, y),
            strokeWidth = w * 0.0025f
        )
    }

    drawStoryShip(w * 0.42f, h * 0.28f, w * 0.075f, t)
}

private fun DrawScope.drawStoryShip(cx: Float, cy: Float, s: Float, t: Float) {
    repeat(6) { i ->
        val f = i / 5f
        drawCircle(
            color = Color(0xFF57D8FF).copy(alpha = 0.2f * (1f - f)),
            radius = s * (0.45f - f * 0.28f),
            center = Offset(cx - s * 1.1f - f * s * 0.9f, cy + s * 0.1f)
        )
    }

    val wing = Path().apply {
        moveTo(cx - s * 0.2f, cy - s * 0.05f)
        lineTo(cx - s * 1.25f, cy + s * 0.25f)
        lineTo(cx - s * 1.05f, cy + s * 0.45f)
        lineTo(cx + s * 0.1f, cy + s * 0.18f)
        close()
    }
    drawPath(wing, Color(0xFF2E4C7A))

    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(Color(0xFFE8F5FF), Color(0xFF8CB5D9), Color(0xFF3D5E86)),
            start = Offset(cx - s, cy - s * 0.4f),
            end = Offset(cx + s, cy + s * 0.4f)
        ),
        topLeft = Offset(cx - s * 0.95f, cy - s * 0.32f),
        size = Size(s * 2.1f, s * 0.7f),
        cornerRadius = CornerRadius(s * 0.3f)
    )

    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(Color(0xFFD6F4FF), Color(0xFF2A8BB8)),
            start = Offset(cx - s * 0.15f, cy - s * 0.5f),
            end = Offset(cx + s * 0.65f, cy - s * 0.12f)
        ),
        topLeft = Offset(cx - s * 0.15f, cy - s * 0.5f),
        size = Size(s * 0.8f, s * 0.38f),
        cornerRadius = CornerRadius(s * 0.16f)
    )

    softGlow(Offset(cx - s * 1.0f, cy + s * 0.1f), s * 0.9f, Color(0xFF57D8FF), 0.5f)
    drawCircle(Color(0xFFBFF4FF), s * 0.12f, Offset(cx - s * 1.0f, cy + s * 0.1f))

    val blink = 0.4f + 0.6f * ((sin(t * 3f) + 1f) / 2f)
    drawCircle(
        color = Color(0xFFFF4D6D).copy(alpha = blink),
        radius = s * 0.05f,
        center = Offset(cx - s * 0.8f, cy + s * 0.2f)
    )
    drawCircle(
        color = Color(0xFF6FFFE0).copy(alpha = 1f - blink * 0.5f),
        radius = s * 0.05f,
        center = Offset(cx + s * 0.9f, cy + s * 0.2f)
    )
}

private fun DrawScope.drawContactScene(w: Float, h: Float, t: Float) {
    drawRect(
        brush = Brush.radialGradient(
            0f to Color(0x664B0A1A),
            1f to Color.Transparent,
            center = Offset(w * 0.5f, h * 0.25f),
            radius = w * 0.8f
        )
    )

    drawTransport(w * 0.42f, h * 0.27f, w * 0.1f, t, damaged = true)

    repeat(14) { i ->
        val angle = t * 0.8f + i * 0.45f
        val rx = w * 0.34f
        val ry = h * 0.16f
        val ex = w * 0.48f + cos(angle) * rx * (0.5f + (i % 4) * 0.12f)
        val ey = h * 0.28f + sin(angle) * ry * (0.45f + (i % 3) * 0.15f)
        drawLine(
            color = Color(0xFFFF3B5C).copy(alpha = 0.18f),
            start = Offset(ex + w * 0.035f, ey),
            end = Offset(ex, ey),
            strokeWidth = w * 0.004f
        )
        drawSwarmFighter(ex, ey, w * 0.014f, t + i)
    }
}

private fun DrawScope.drawTransport(
    cx: Float,
    cy: Float,
    s: Float,
    t: Float,
    damaged: Boolean
) {
    softGlow(Offset(cx - s * 2.05f, cy + s * 0.55f), s * 0.7f, Color(0xFFFF8A3D), 0.45f)
    softGlow(Offset(cx + s * 2.05f, cy + s * 0.55f), s * 0.7f, Color(0xFFFF8A3D), 0.45f)

    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF9FB3C8), Color(0xFF4E657C), Color(0xFF2A3746)),
            startY = cy - s,
            endY = cy + s
        ),
        topLeft = Offset(cx - s * 2.5f, cy - s * 0.6f),
        size = Size(s * 5f, s * 1.2f),
        cornerRadius = CornerRadius(s * 0.25f)
    )

    drawRoundRect(
        color = Color(0xFF6D8399),
        topLeft = Offset(cx - s * 0.7f, cy - s * 0.95f),
        size = Size(s * 1.4f, s * 0.45f),
        cornerRadius = CornerRadius(s * 0.12f)
    )

    repeat(7) { i ->
        drawRoundRect(
            color = Color(0xFFBDEEFF).copy(alpha = 0.85f),
            topLeft = Offset(cx - s * 1.8f + i * s * 0.5f, cy - s * 0.25f),
            size = Size(s * 0.25f, s * 0.12f),
            cornerRadius = CornerRadius(s * 0.04f)
        )
    }

    drawRoundRect(
        color = Color(0xFF37474F),
        topLeft = Offset(cx - s * 2.35f, cy + s * 0.35f),
        size = Size(s * 0.5f, s * 0.4f),
        cornerRadius = CornerRadius(s * 0.08f)
    )
    drawRoundRect(
        color = Color(0xFF37474F),
        topLeft = Offset(cx + s * 1.85f, cy + s * 0.35f),
        size = Size(s * 0.5f, s * 0.4f),
        cornerRadius = CornerRadius(s * 0.08f)
    )

    val alert = 0.45f + 0.55f * ((sin(t * 4f) + 1f) / 2f)
    drawCircle(
        color = Color(0xFFFF3B5C).copy(alpha = alert),
        radius = s * 0.09f,
        center = Offset(cx - s * 1.1f, cy - s * 0.68f)
    )
    drawCircle(
        color = Color(0xFFFF3B5C).copy(alpha = alert),
        radius = s * 0.09f,
        center = Offset(cx + s * 1.1f, cy - s * 0.68f)
    )

    if (damaged) {
        softGlow(Offset(cx + s * 1.1f, cy + s * 0.15f), s * 0.7f, Color(0xFFFF7A2F), 0.55f)
        repeat(3) { i ->
            val p = ((t / (2f * PI.toFloat())) * 0.35f + i * 0.3f) % 1f
            drawCircle(
                color = Color(0xFF9E9E9E).copy(alpha = 0.14f * (1f - p)),
                radius = s * (0.25f + p * 0.5f),
                center = Offset(cx + s * 1.15f, cy + s * 0.1f - p * s * 1.4f)
            )
        }
    }
}

private fun DrawScope.drawSwarmFighter(cx: Float, cy: Float, s: Float, t: Float) {
    softGlow(Offset(cx, cy), s * 3f, Color(0xFFFF254C), 0.18f)

    val body = Path().apply {
        moveTo(cx, cy - s * 0.9f)
        lineTo(cx - s * 0.55f, cy + s * 0.4f)
        lineTo(cx, cy + s * 0.15f)
        lineTo(cx + s * 0.55f, cy + s * 0.4f)
        close()
    }
    drawPath(body, Color(0xFF2A0A20))
    drawPath(body, Color(0xFFFF3B5C).copy(alpha = 0.35f), style = Stroke(width = s * 0.08f))
    drawCircle(
        color = Color(0xFFFF254C).copy(alpha = 0.75f + 0.25f * sin(t * 2f)),
        radius = s * 0.12f,
        center = Offset(cx, cy - s * 0.1f)
    )
}

private fun DrawScope.drawScatterScene(w: Float, h: Float, t: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color(0xFF23406E),
            0.65f to Color(0xFF111F3A),
            1f to Color(0xFF060912),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = w * 0.95f
        ),
        radius = w * 0.9f,
        center = Offset(w * 0.5f, h * 1.12f)
    )

    drawTransport(w * 0.5f, h * 0.13f, w * 0.075f, t, damaged = true)

    repeat(3) { i ->
        val start = Offset(w * 0.5f, h * 0.18f)
        val end = Offset(w * (0.22f + i * 0.28f), h * (0.42f + i * 0.06f))
        drawLine(
            color = Color(0xFFFF8A3D).copy(alpha = 0.22f),
            start = end,
            end = start,
            strokeWidth = w * 0.008f,
            cap = StrokeCap.Round
        )
        drawPod(end.x, end.y, w * 0.03f, t + i)
    }

    val latePod = Offset(w * 0.58f, h * 0.56f)
    drawLine(
        color = Color(0xFFFF8A3D).copy(alpha = 0.18f),
        start = latePod,
        end = Offset(w * 0.5f, h * 0.18f),
        strokeWidth = w * 0.006f,
        cap = StrokeCap.Round
    )
    softGlow(latePod, w * 0.1f, Color(0xFFFF3B5C), 0.5f)
    drawPod(latePod.x, latePod.y, w * 0.036f, t)
}

private fun DrawScope.drawPod(cx: Float, cy: Float, s: Float, t: Float) {
    softGlow(Offset(cx, cy + s * 0.5f), s * 1.2f, Color(0xFFFF8A3D), 0.3f)

    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFCFD8DC), Color(0xFF607D8B), Color(0xFF263238))
        ),
        topLeft = Offset(cx - s * 0.75f, cy - s * 0.45f),
        size = Size(s * 1.5f, s * 0.9f),
        cornerRadius = CornerRadius(s * 0.35f)
    )

    drawCircle(
        color = Color(0xFF9BE7FF).copy(alpha = 0.8f),
        radius = s * 0.22f,
        center = Offset(cx - s * 0.1f, cy - s * 0.05f)
    )

    drawLine(
        color = Color(0xFFFF8A3D).copy(alpha = 0.7f),
        start = Offset(cx, cy + s * 0.55f),
        end = Offset(cx, cy + s * 1.1f),
        strokeWidth = s * 0.18f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawCrashScene(w: Float, h: Float, t: Float) {
    val horizon = h * 0.52f

    drawRect(
        brush = Brush.verticalGradient(
            0f to Color(0x331E2B5A),
            1f to Color.Transparent,
            startY = 0f,
            endY = horizon
        )
    )

    softGlow(Offset(w * 0.76f, h * 0.15f), w * 0.12f, Color(0xFFFFE3A3), 0.25f)
    drawCircle(
        color = Color(0xFFE8D9B0).copy(alpha = 0.75f),
        radius = w * 0.05f,
        center = Offset(w * 0.76f, h * 0.15f)
    )
    drawCircle(
        color = Color(0xFFD9C79E).copy(alpha = 0.35f),
        radius = w * 0.025f,
        center = Offset(w * 0.16f, h * 0.1f)
    )

    drawMountainRidge(
        w = w,
        horizon = horizon,
        baseY = horizon,
        peakScale = 0.1f,
        color = Color(0xFF241B3F)
    )
    drawMountainRidge(
        w = w,
        horizon = horizon,
        baseY = horizon + h * 0.012f,
        peakScale = 0.06f,
        color = Color(0xFF160F28)
    )

    drawGround(w, h, horizon, Color(0xFF3A2430), Color(0xFF0D070D))
    drawDust(w, h, horizon, t, Color(0xFFFFC98A), count = 22)

    drawWreck(w * 0.72f, horizon, w * 0.12f, t)

    repeat(4) { i ->
        val x = w * (0.14f + i * 0.17f)
        val y = horizon + h * (0.03f + (i % 2) * 0.025f)
        drawRoundRect(
            color = Color(0xFF4A3542).copy(alpha = 0.7f),
            topLeft = Offset(x, y),
            size = Size(w * 0.02f, h * 0.008f),
            cornerRadius = CornerRadius(w * 0.004f)
        )
    }
}

private fun DrawScope.drawMountainRidge(
    w: Float,
    horizon: Float,
    baseY: Float,
    peakScale: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(0f, baseY)
        lineTo(w * 0.1f, baseY - horizon * peakScale)
        lineTo(w * 0.2f, baseY)
        lineTo(w * 0.34f, baseY - horizon * peakScale * 1.4f)
        lineTo(w * 0.46f, baseY)
        lineTo(w * 0.6f, baseY - horizon * peakScale * 0.8f)
        lineTo(w * 0.74f, baseY)
        lineTo(w * 0.88f, baseY - horizon * peakScale * 1.2f)
        lineTo(w, baseY)
        lineTo(w, horizon)
        lineTo(0f, horizon)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawWreck(cx: Float, baseY: Float, s: Float, t: Float) {
    rotate(-9f, Offset(cx, baseY - s * 0.2f)) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF546E7A), Color(0xFF263238), Color(0xFF11161A)),
                startY = baseY - s * 0.7f,
                endY = baseY
            ),
            topLeft = Offset(cx - s * 1.2f, baseY - s * 0.62f),
            size = Size(s * 2.2f, s * 0.82f),
            cornerRadius = CornerRadius(s * 0.2f)
        )

        val wing = Path().apply {
            moveTo(cx + s * 0.2f, baseY - s * 0.45f)
            lineTo(cx + s * 1.4f, baseY - s * 0.2f)
            lineTo(cx + s * 1.1f, baseY - s * 0.02f)
            lineTo(cx + s * 0.1f, baseY - s * 0.18f)
            close()
        }
        drawPath(wing, Color(0xFF37474F))

        drawRoundRect(
            color = Color(0xFF0B1418),
            topLeft = Offset(cx - s * 0.55f, baseY - s * 0.82f),
            size = Size(s * 0.7f, s * 0.32f),
            cornerRadius = CornerRadius(s * 0.1f)
        )
    }

    repeat(4) { i ->
        val p = ((t / (2f * PI.toFloat())) * 0.16f + i * 0.25f) % 1f
        val y = baseY - s * 0.6f - p * s * 1.8f
        val x = cx - s * 0.2f + sin(t + i) * s * 0.25f
        drawCircle(
            color = Color(0xFF9E9E9E).copy(alpha = 0.16f * (1f - p)),
            radius = s * (0.35f + p * 0.5f),
            center = Offset(x, y)
        )
    }

    softGlow(
        Offset(cx + s * 0.2f, baseY - s * 0.25f),
        s * 0.8f,
        Color(0xFFFF7A2F),
        0.45f + 0.15f * sin(t * 2f)
    )
}

private fun DrawScope.drawDescentScene(w: Float, h: Float, t: Float) {
    val horizon = h * 0.52f

    drawRect(
        brush = Brush.verticalGradient(
            0f to Color(0x662A0710),
            0.55f to Color(0x22140A12),
            1f to Color.Transparent,
            startY = 0f,
            endY = horizon
        )
    )

    drawMountainRidge(
        w = w,
        horizon = horizon,
        baseY = horizon,
        peakScale = 0.3f,
        color = Color(0xFF1C0D16)
    )
    drawMountainRidge(
        w = w,
        horizon = horizon,
        baseY = horizon + h * 0.012f,
        peakScale = 0.18f,
        color = Color(0xFF12070F)
    )

    drawGround(w, h, horizon, Color(0xFF2B1520), Color(0xFF0A0509))
    drawDust(w, h, horizon, t, Color(0xFFFF8A6B), count = 20)

    drawDescentPod(
        cx = w * 0.5f,
        cy = h * (0.2f + sin(t * 0.6f) * 0.012f),
        s = w * 0.05f,
        t = t
    )

    repeat(6) { i ->
        val p = ((t / (2f * PI.toFloat())) * (0.2f + i * 0.03f) + i * 0.17f) % 1f
        val x = w * (0.28f + i * 0.1f) + sin(t + i) * w * 0.02f
        val y = h * (0.1f + p * 0.36f)
        drawLine(
            color = Color(0xFFFF3B5C).copy(alpha = 0.2f * (1f - p)),
            start = Offset(x, y - h * 0.1f),
            end = Offset(x, y),
            strokeWidth = w * 0.006f,
            cap = StrokeCap.Round
        )
        drawSwarmFighter(x, y, w * 0.02f, t + i)
    }

    softGlow(
        Offset(w * 0.5f, horizon),
        w * 0.55f,
        Color(0xFFFF254C),
        0.25f + 0.1f * sin(t * 2f)
    )
}

private fun DrawScope.drawDescentPod(cx: Float, cy: Float, s: Float, t: Float) {
    val px = cx + sin(t * 0.8f) * s * 0.16f

    val canopy = Path().apply {
        moveTo(px - s * 1.35f, cy - s * 0.95f)
        quadraticTo(px, cy - s * 2.2f, px + s * 1.35f, cy - s * 0.95f)
        quadraticTo(px, cy - s * 0.55f, px - s * 1.35f, cy - s * 0.95f)
        close()
    }
    drawPath(canopy, Color(0xFFE8D9B0).copy(alpha = 0.92f))
    drawPath(canopy, Color(0xFFFF8A65).copy(alpha = 0.55f), style = Stroke(s * 0.045f))
    for (i in -1..1) {
        drawLine(
            color = Color(0xFFBFAF8C).copy(alpha = 0.6f),
            start = Offset(px + i * s * 0.6f, cy - s * 1.75f),
            end = Offset(px + i * s * 0.45f, cy - s * 0.3f),
            strokeWidth = s * 0.025f
        )
    }

    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF9AA7B4), Color(0xFF4B5A68), Color(0xFF1A232B)),
            startY = cy - s * 0.3f,
            endY = cy + s * 0.95f
        ),
        topLeft = Offset(px - s * 0.48f, cy - s * 0.3f),
        size = Size(s * 0.96f, s * 1.2f),
        cornerRadius = CornerRadius(s * 0.24f)
    )
    drawCircle(Color(0xFF5FD4FF), s * 0.17f, Offset(px, cy + s * 0.16f))
    drawCircle(Color.White.copy(alpha = 0.4f), s * 0.07f, Offset(px - s * 0.05f, cy + s * 0.1f))

    softGlow(Offset(px, cy + s * 1.05f), s * 0.85f, Color(0xFFFF7A2F), 0.42f)
    val flame = Path().apply {
        moveTo(px - s * 0.22f, cy + s * 0.86f)
        lineTo(px + s * 0.22f, cy + s * 0.86f)
        lineTo(px, cy + s * (1.5f + 0.15f * sin(t * 8f)))
        close()
    }
    drawPath(flame, Color(0xFFFFB74D).copy(alpha = 0.9f))
}

private fun DrawScope.drawLastStandScene(w: Float, h: Float, t: Float) {
    val horizon = h * 0.52f

    drawRect(
        brush = Brush.verticalGradient(
            0f to Color(0x99100412),
            0.5f to Color(0x330A0610),
            1f to Color.Transparent,
            startY = 0f,
            endY = horizon
        )
    )

    softGlow(
        Offset(w * 0.55f, h * 0.23f),
        w * 0.5f,
        Color(0xFFFF254C),
        0.18f + 0.08f * sin(t * 1.5f)
    )

    repeat(20) { i ->
        val angle = i * 0.314f
        val radius = w * (0.12f + (i % 4) * 0.055f)
        val x = w * 0.55f + cos(angle) * radius
        val y = h * 0.24f + sin(angle) * radius * 0.55f
        drawCircle(
            color = Color(0xFF21071A).copy(alpha = 0.8f),
            radius = w * 0.024f,
            center = Offset(x, y)
        )
        drawCircle(
            color = Color(0xFFFF254C).copy(alpha = 0.6f),
            radius = w * 0.004f,
            center = Offset(x - w * 0.007f, y)
        )
        drawCircle(
            color = Color(0xFFFF254C).copy(alpha = 0.6f),
            radius = w * 0.004f,
            center = Offset(x + w * 0.007f, y)
        )
    }

    drawGround(w, h, horizon, Color(0xFF2A1018), Color(0xFF080407))
    drawDust(w, h, horizon, t, Color(0xFFFFB199), count = 24)

    drawLaunchedShip(w * 0.78f, horizon, w * 0.1f, t)

    softGlow(
        Offset(w * 0.5f, horizon),
        w * 0.6f,
        Color(0xFFFF254C),
        0.22f + 0.1f * sin(t * 2f)
    )
}

private fun DrawScope.drawLaunchedShip(cx: Float, baseY: Float, s: Float, t: Float) {
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF90CAF9), Color(0xFF3D5E86), Color(0xFF17202C)),
            startY = baseY - s * 1.1f,
            endY = baseY
        ),
        topLeft = Offset(cx - s * 1.5f, baseY - s * 1.05f),
        size = Size(s * 3f, s * 0.8f),
        cornerRadius = CornerRadius(s * 0.24f)
    )

    val wing = Path().apply {
        moveTo(cx - s * 0.4f, baseY - s * 0.5f)
        lineTo(cx - s * 1.45f, baseY - s * 0.2f)
        lineTo(cx - s * 1.2f, baseY - s * 0.02f)
        lineTo(cx - s * 0.2f, baseY - s * 0.25f)
        close()
    }
    drawPath(wing, Color(0xFF2E4C7A))

    softGlow(
        Offset(cx, baseY - s * 0.1f),
        s * 1.1f,
        Color(0xFF6FFFE0),
        0.4f + 0.15f * sin(t * 2f)
    )
    drawCircle(
        color = Color(0xFFBFF4FF),
        radius = s * 0.1f,
        center = Offset(cx, baseY - s * 0.12f)
    )
}

private fun DrawScope.drawStoryCharacters(bubbleIndex: Int, w: Float, h: Float, t: Float) {
    val horizon = h * 0.52f + h * 0.02f

    drawKade(
        cx = w * 0.2f,
        baseY = horizon,
        s = w * 0.13f,
        time = t
    )

    drawAlien(
        cx = w * (if (bubbleIndex >= 5) 0.78f else 0.81f),
        baseY = horizon,
        s = w * (if (bubbleIndex >= 5) 0.15f else 0.14f),
        time = t
    )
}

private fun DrawScope.drawKade(
    cx: Float,
    baseY: Float,
    s: Float,
    time: Float
) {
    val bob = sin(time * 1.4f) * s * 0.02f
    val cy = baseY - s * 1.25f + bob

    val suitLight = Color(0xFFDCEBFA)
    val suitMid = Color(0xFF8FA9C2)
    val suitDark = Color(0xFF3C4E63)
    val visorColor = Color(0xFF5FD4FF)
    val beaconColor = Color(0xFF6FFFE0)

    drawOval(
        color = Color(0x77000000),
        topLeft = Offset(cx - s * 0.85f, baseY - s * 0.06f),
        size = Size(s * 1.7f, s * 0.24f)
    )

    drawRoundRect(
        color = Color(0xFF243244),
        topLeft = Offset(cx - s * 0.46f, cy - s * 0.36f),
        size = Size(s * 0.92f, s * 0.94f),
        cornerRadius = CornerRadius(s * 0.18f)
    )
    drawRoundRect(
        color = Color(0xFF111A26),
        topLeft = Offset(cx - s * 0.37f, cy + s * 0.48f),
        size = Size(s * 0.22f, s * 0.18f),
        cornerRadius = CornerRadius(s * 0.05f)
    )
    drawRoundRect(
        color = Color(0xFF111A26),
        topLeft = Offset(cx + s * 0.15f, cy + s * 0.48f),
        size = Size(s * 0.22f, s * 0.18f),
        cornerRadius = CornerRadius(s * 0.05f)
    )
    softGlow(
        Offset(cx - s * 0.26f, cy + s * 0.7f),
        s * 0.34f,
        Color(0xFFFF9A5A),
        0.35f + 0.1f * sin(time * 3f)
    )
    softGlow(
        Offset(cx + s * 0.26f, cy + s * 0.7f),
        s * 0.34f,
        Color(0xFFFF9A5A),
        0.35f + 0.1f * sin(time * 3f + 1f)
    )

    drawRoundRect(
        color = suitDark,
        topLeft = Offset(cx - s * 0.3f, cy + s * 0.46f),
        size = Size(s * 0.24f, s * 0.62f),
        cornerRadius = CornerRadius(s * 0.1f)
    )
    drawRoundRect(
        color = suitDark,
        topLeft = Offset(cx + s * 0.06f, cy + s * 0.46f),
        size = Size(s * 0.24f, s * 0.62f),
        cornerRadius = CornerRadius(s * 0.1f)
    )
    drawRoundRect(
        color = Color(0xFF1B2430),
        topLeft = Offset(cx - s * 0.36f, cy + s * 1.0f),
        size = Size(s * 0.32f, s * 0.16f),
        cornerRadius = CornerRadius(s * 0.06f)
    )
    drawRoundRect(
        color = Color(0xFF1B2430),
        topLeft = Offset(cx + s * 0.04f, cy + s * 1.0f),
        size = Size(s * 0.32f, s * 0.16f),
        cornerRadius = CornerRadius(s * 0.06f)
    )

    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(suitLight, suitMid, suitDark),
            startY = cy - s * 0.2f,
            endY = cy + s * 0.6f
        ),
        topLeft = Offset(cx - s * 0.4f, cy - s * 0.18f),
        size = Size(s * 0.8f, s * 0.78f),
        cornerRadius = CornerRadius(s * 0.22f)
    )
    drawRoundRect(
        color = KadeAccent.copy(alpha = 0.75f),
        topLeft = Offset(cx - s * 0.24f, cy + s * 0.04f),
        size = Size(s * 0.48f, s * 0.18f),
        cornerRadius = CornerRadius(s * 0.05f)
    )
    drawLine(
        color = Color(0xFF1B2430).copy(alpha = 0.6f),
        start = Offset(cx - s * 0.34f, cy + s * 0.34f),
        end = Offset(cx + s * 0.34f, cy + s * 0.34f),
        strokeWidth = s * 0.035f
    )

    drawRoundRect(
        color = suitMid,
        topLeft = Offset(cx - s * 0.56f, cy - s * 0.12f),
        size = Size(s * 0.24f, s * 0.44f),
        cornerRadius = CornerRadius(s * 0.12f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF8FD8FF), KadeAccent),
            startY = cy - s * 0.18f,
            endY = cy + s * 0.16f
        ),
        topLeft = Offset(cx - s * 0.62f, cy - s * 0.2f),
        size = Size(s * 0.36f, s * 0.3f),
        cornerRadius = CornerRadius(s * 0.14f)
    )
    drawRoundRect(
        color = Color(0x66FFFFFF),
        topLeft = Offset(cx - s * 0.58f, cy - s * 0.17f),
        size = Size(s * 0.14f, s * 0.07f),
        cornerRadius = CornerRadius(s * 0.03f)
    )

    drawRoundRect(
        color = suitMid,
        topLeft = Offset(cx + s * 0.32f, cy - s * 0.1f),
        size = Size(s * 0.23f, s * 0.4f),
        cornerRadius = CornerRadius(s * 0.12f)
    )

    val rifle = Path().apply {
        moveTo(cx + s * 0.28f, cy + s * 0.17f)
        lineTo(cx + s * 1.28f, cy + s * 0.34f)
        lineTo(cx + s * 1.2f, cy + s * 0.45f)
        lineTo(cx + s * 0.28f, cy + s * 0.32f)
        close()
    }
    drawPath(rifle, Color(0xFF293B4E))
    drawLine(
        color = Color(0xFF80DEEA).copy(alpha = 0.55f),
        start = Offset(cx + s * 1.26f, cy + s * 0.38f),
        end = Offset(cx + s * 1.46f, cy + s * 0.4f),
        strokeWidth = s * 0.04f
    )

    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(Color(0xFFF2F8FF), Color(0xFFB5C8D9), Color(0xFF6C8095)),
            start = Offset(cx - s * 0.4f, cy - s * 0.86f),
            end = Offset(cx + s * 0.4f, cy - s * 0.24f)
        ),
        topLeft = Offset(cx - s * 0.4f, cy - s * 0.84f),
        size = Size(s * 0.8f, s * 0.62f),
        cornerRadius = CornerRadius(s * 0.28f)
    )

    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(Color(0xFFB8F2FF), visorColor, Color(0xFF1D6FA5)),
            start = Offset(cx - s * 0.28f, cy - s * 0.74f),
            end = Offset(cx + s * 0.28f, cy - s * 0.42f)
        ),
        topLeft = Offset(cx - s * 0.28f, cy - s * 0.74f),
        size = Size(s * 0.56f, s * 0.28f),
        cornerRadius = CornerRadius(s * 0.14f)
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.4f),
        topLeft = Offset(cx - s * 0.22f, cy - s * 0.7f),
        size = Size(s * 0.18f, s * 0.06f),
        cornerRadius = CornerRadius(s * 0.03f)
    )

    val pulse = 0.55f + 0.45f * ((sin(time * 3f) + 1f) / 2f)
    drawLine(
        color = Color(0xFF9FB3C8),
        start = Offset(cx - s * 0.34f, cy - s * 0.62f),
        end = Offset(cx - s * 0.5f, cy - s * 1.02f),
        strokeWidth = s * 0.03f
    )
    softGlow(Offset(cx - s * 0.5f, cy - s * 1.02f), s * 0.25f, beaconColor, 0.5f * pulse)
    drawCircle(
        color = beaconColor.copy(alpha = pulse),
        radius = s * 0.045f,
        center = Offset(cx - s * 0.5f, cy - s * 1.02f)
    )

    drawRoundRect(
        color = Color(0xFFBFE9FF).copy(alpha = 0.22f),
        topLeft = Offset(cx - s * 0.4f, cy - s * 0.84f),
        size = Size(s * 0.8f, s * 0.62f),
        cornerRadius = CornerRadius(s * 0.28f),
        style = Stroke(width = s * 0.02f)
    )
}

private fun DrawScope.drawAlien(
    cx: Float,
    baseY: Float,
    s: Float,
    time: Float
) {
    val drift = sin(time * 0.9f) * s * 0.04f
    val bob = sin(time * 1.6f) * s * 0.03f
    val cy = baseY - s * 1.1f + bob + drift

    val carapaceTop = Color(0xFF8E24AA)
    val carapaceMid = Color(0xFF4A0A66)
    val carapaceDark = Color(0xFF1B0326)
    val glow = 0.55f + 0.45f * ((sin(time * 2.4f) + 1f) / 2f)

    drawOval(
        color = Color(0x77000000),
        topLeft = Offset(cx - s * 0.9f, baseY - s * 0.06f),
        size = Size(s * 1.8f, s * 0.24f)
    )

    val legStroke = Stroke(
        width = s * 0.09f,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )
    val legColor = Color(0xFF3A0A4F)

    val leftLegs = Path().apply {
        moveTo(cx - s * 0.35f, cy - s * 0.1f)
        lineTo(cx - s * 0.8f, cy + s * 0.3f)
        lineTo(cx - s * 0.62f, cy + s * 0.72f)
        moveTo(cx - s * 0.45f, cy + s * 0.2f)
        lineTo(cx - s * 0.92f, cy + s * 0.58f)
        lineTo(cx - s * 0.7f, cy + s * 0.98f)
    }
    drawPath(leftLegs, legColor, style = legStroke)

    val rightLegs = Path().apply {
        moveTo(cx + s * 0.35f, cy - s * 0.1f)
        lineTo(cx + s * 0.8f, cy + s * 0.3f)
        lineTo(cx + s * 0.62f, cy + s * 0.72f)
        moveTo(cx + s * 0.45f, cy + s * 0.2f)
        lineTo(cx + s * 0.92f, cy + s * 0.58f)
        lineTo(cx + s * 0.7f, cy + s * 0.98f)
    }
    drawPath(rightLegs, legColor, style = legStroke)

    val spikes = Path().apply {
        moveTo(cx - s * 0.5f, cy - s * 0.55f)
        lineTo(cx - s * 0.76f, cy - s * 0.92f)
        lineTo(cx - s * 0.36f, cy - s * 0.72f)
        moveTo(cx + s * 0.5f, cy - s * 0.55f)
        lineTo(cx + s * 0.76f, cy - s * 0.92f)
        lineTo(cx + s * 0.36f, cy - s * 0.72f)
    }
    drawPath(spikes, carapaceDark, style = Stroke(width = s * 0.07f, cap = StrokeCap.Round))

    softGlow(Offset(cx, cy), s * 1.6f, Color(0xFF9C27B0), 0.18f)

    val body = Path().apply {
        moveTo(cx, cy - s * 1.0f)
        quadraticTo(cx - s * 0.55f, cy - s * 0.8f, cx - s * 0.62f, cy - s * 0.15f)
        quadraticTo(cx - s * 0.55f, cy + s * 0.45f, cx - s * 0.2f, cy + s * 0.75f)
        lineTo(cx + s * 0.2f, cy + s * 0.75f)
        quadraticTo(cx + s * 0.55f, cy + s * 0.45f, cx + s * 0.62f, cy - s * 0.15f)
        quadraticTo(cx + s * 0.55f, cy - s * 0.8f, cx, cy - s * 1.0f)
        close()
    }
    drawPath(
        body,
        Brush.verticalGradient(
            listOf(carapaceTop, carapaceMid, carapaceDark),
            startY = cy - s,
            endY = cy + s * 0.8f
        )
    )

    val plates = Path().apply {
        moveTo(cx - s * 0.48f, cy - s * 0.55f)
        quadraticTo(cx, cy - s * 0.42f, cx + s * 0.48f, cy - s * 0.55f)
        moveTo(cx - s * 0.58f, cy - s * 0.15f)
        quadraticTo(cx, cy - s * 0.02f, cx + s * 0.58f, cy - s * 0.15f)
        moveTo(cx - s * 0.5f, cy + s * 0.25f)
        quadraticTo(cx, cy + s * 0.38f, cx + s * 0.5f, cy + s * 0.25f)
    }
    drawPath(
        plates,
        Color(0xFF2A0738).copy(alpha = 0.8f),
        style = Stroke(width = s * 0.035f, cap = StrokeCap.Round)
    )

    drawPath(
        body,
        Color(0xFFB06AD8).copy(alpha = 0.22f),
        style = Stroke(width = s * 0.03f)
    )

    val head = Path().apply {
        moveTo(cx, cy - s * 1.0f)
        lineTo(cx - s * 0.32f, cy - s * 0.78f)
        lineTo(cx - s * 0.18f, cy - s * 0.52f)
        lineTo(cx + s * 0.18f, cy - s * 0.52f)
        lineTo(cx + s * 0.32f, cy - s * 0.78f)
        close()
    }
    drawPath(head, carapaceDark)

    val mandibles = Path().apply {
        moveTo(cx - s * 0.18f, cy - s * 0.55f)
        lineTo(cx - s * 0.34f, cy - s * 0.34f)
        lineTo(cx - s * 0.14f, cy - s * 0.4f)
        moveTo(cx + s * 0.18f, cy - s * 0.55f)
        lineTo(cx + s * 0.34f, cy - s * 0.34f)
        lineTo(cx + s * 0.14f, cy - s * 0.4f)
    }
    drawPath(mandibles, carapaceMid, style = Stroke(width = s * 0.06f, cap = StrokeCap.Round))

    val eyeY = cy - s * 0.72f
    val eyeR = s * 0.075f
    softGlow(Offset(cx - s * 0.16f, eyeY), eyeR * 3f, Color(0xFFFF1744), 0.65f * glow)
    softGlow(Offset(cx + s * 0.16f, eyeY), eyeR * 3f, Color(0xFFFF1744), 0.65f * glow)
    drawCircle(Color(0xFFFF1744), eyeR, Offset(cx - s * 0.16f, eyeY))
    drawCircle(Color(0xFFFF1744), eyeR, Offset(cx + s * 0.16f, eyeY))
    drawCircle(
        color = Color.White.copy(alpha = 0.6f),
        radius = eyeR * 0.35f,
        center = Offset(cx - s * 0.18f, eyeY - eyeR * 0.25f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.6f),
        radius = eyeR * 0.35f,
        center = Offset(cx + s * 0.14f, eyeY - eyeR * 0.25f)
    )

    val veins = Path().apply {
        moveTo(cx - s * 0.3f, cy - s * 0.35f)
        lineTo(cx - s * 0.42f, cy + s * 0.1f)
        lineTo(cx - s * 0.22f, cy + s * 0.42f)
        moveTo(cx + s * 0.3f, cy - s * 0.35f)
        lineTo(cx + s * 0.42f, cy + s * 0.1f)
        lineTo(cx + s * 0.22f, cy + s * 0.42f)
    }
    drawPath(
        veins,
        Color(0xFFFF3B5C).copy(alpha = 0.35f * glow),
        style = Stroke(width = s * 0.025f, cap = StrokeCap.Round)
    )

    softGlow(Offset(cx, cy + s * 0.15f), s * 0.5f, Color(0xFFB388FF), 0.18f * glow)
}


