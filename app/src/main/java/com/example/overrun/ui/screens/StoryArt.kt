package com.example.overrun.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.example.overrun.ui.components.HandPose
import com.example.overrun.ui.components.LanternGlow
import com.example.overrun.ui.components.ScarfOrange
import com.example.overrun.ui.components.drawDreadnought
import com.example.overrun.ui.components.drawHand
import com.example.overrun.ui.components.drawKadeBust
import com.example.overrun.ui.components.drawMiraBust
import com.example.overrun.ui.components.drawOverrunShip
import com.example.overrun.ui.components.drawScarfRibbon
import com.example.overrun.ui.components.drawSleeve
import com.example.overrun.ui.components.drawSparkShip
import com.example.overrun.ui.components.inUnits
import com.example.overrun.ui.components.mirrored
import com.example.overrun.ui.components.polyline
import com.example.overrun.ui.components.softGlow
import com.example.overrun.ui.components.withLayerAlpha
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Scene time used when Reduce Motion freezes the story: late enough that every scene has settled. */
internal const val STILL_SCENE_TIME = 8f

private val Dusk = listOf(Color(0xFF241B5C), Color(0xFF7A3A8C), Color(0xFFE8707A), Color(0xFFFFC27A))
private val Dread = listOf(Color(0xFF0C0716), Color(0xFF2A0A24), Color(0xFF6E1420), Color(0xFFB8391F))

internal val MiraCloth = Color(0xFF94809A)

/** Where the camera is: tilt plus a slow drift and push-in. Nearer layers respond more. */
internal class StoryCamera(val x: Float, val y: Float, val push: Float)

internal inline fun DrawScope.layer(camera: StoryCamera, depth: Float, block: DrawScope.() -> Unit) {
    val zoom = 1f + camera.push * depth
    withTransform({
        translate(camera.x * size.width * depth, camera.y * size.width * depth)
        scale(zoom, zoom, pivot = Offset(size.width / 2f, size.height * 0.38f))
    }, block)
}

internal fun progress(time: Float, start: Float, end: Float): Float =
    ((time - start) / (end - start)).coerceIn(0f, 1f)

internal fun easeOutCubic(value: Float): Float {
    val inverse = 1f - value
    return 1f - inverse * inverse * inverse
}

internal fun DrawScope.drawStoryOverlay(w: Float, h: Float) {
    drawRect(
        brush = Brush.verticalGradient(
            0f to Color(0x990A0D1A),
            0.2f to Color(0x000A0D1A),
            startY = 0f,
            endY = h
        )
    )
    drawRect(
        brush = Brush.verticalGradient(
            0.6f to Color.Transparent,
            1f to Color(0xE0070812),
            startY = 0f,
            endY = h
        )
    )
}

internal fun storyCamera(time: Float, tiltX: Float, tiltY: Float) = StoryCamera(
    x = tiltX + sin(time * 0.23f) * 0.28f,
    y = tiltY + sin(time * 0.17f + 1f) * 0.14f,
    push = easeOutCubic(min(time / 14f, 1f)) * 0.8f
)

internal fun DrawScope.drawStoryScene(index: Int, time: Float, tiltX: Float, tiltY: Float) {
    val camera = storyCamera(time, tiltX, tiltY)
    when (index) {
        0 -> drawHomeScene(time, camera)
        1 -> drawShadowScene(time, camera)
        2 -> drawArksScene(time, camera)
        3 -> drawPromiseScene(time, camera)
        4 -> drawLookingBackScene(time, camera)
        else -> drawAloneScene(time, camera)
    }
}

// ---------------------------------------------------------------------------------------------
// Shared scenery
// ---------------------------------------------------------------------------------------------

internal fun DrawScope.drawSky(colors: List<Color>, bottom: Float) {
    drawRect(Brush.verticalGradient(colors, startY = 0f, endY = bottom))
    drawRect(colors.last(), topLeft = Offset(0f, bottom), size = Size(size.width, size.height - bottom))
}

internal fun DrawScope.drawStarfield(seed: Int, count: Int, height: Float, alpha: Float, time: Float) {
    val random = Random(seed)
    repeat(count) {
        val x = (random.nextFloat() * 1.4f - 0.2f) * size.width
        val y = random.nextFloat() * height
        val radius = 1.1f + random.nextFloat() * 2.1f
        val phase = random.nextFloat() * 6.28f
        val twinkle = 0.65f + 0.35f * sin(time * 1.4f + phase)
        drawCircle(Color.White.copy(alpha = alpha * twinkle), radius, Offset(x, y))
    }
}

/** A rolling ridge filled down to the bottom of the screen, wider than the screen for parallax. */
internal fun DrawScope.drawRidge(baseY: Float, height: Float, seed: Float, color: Color, bottomColor: Color = color) {
    val w = size.width
    val path = Path().apply {
        moveTo(-w * 0.5f, size.height * 1.3f)
        var x = -w * 0.5f
        while (x <= w * 1.5f) {
            val f = x / w
            val y = baseY - height * (
                0.6f * sin(f * 3.1f + seed) + 0.3f * sin(f * 7.3f + seed * 2.1f) + 0.1f * sin(f * 15f + seed)
            )
            lineTo(x, y)
            x += w / 28f
        }
        lineTo(w * 1.5f, size.height * 1.3f)
        close()
    }
    drawPath(path, Brush.verticalGradient(listOf(color, bottomColor), startY = baseY - height, endY = size.height))
}

internal fun DrawScope.drawCloud(cx: Float, cy: Float, width: Float, color: Color) {
    drawOval(color, Offset(cx - width / 2f, cy - width * 0.05f), Size(width, width * 0.1f))
    drawOval(
        color.copy(alpha = color.alpha * 0.8f),
        Offset(cx - width * 0.28f, cy - width * 0.1f),
        Size(width * 0.56f, width * 0.12f)
    )
}

internal fun DrawScope.drawSkyLantern(x: Float, y: Float, s: Float, alpha: Float) {
    softGlow(Offset(x, y), s * 3.6f, LanternGlow, 0.5f * alpha)
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFFFE9B8).copy(alpha = alpha), ScarfOrange.copy(alpha = alpha)),
            startY = y - s,
            endY = y + s
        ),
        topLeft = Offset(x - s * 0.72f, y - s),
        size = Size(s * 1.44f, s * 2f),
        cornerRadius = CornerRadius(s * 0.5f)
    )
}

internal fun DrawScope.drawRisingLanterns(time: Float, count: Int, alpha: Float) {
    val w = size.width
    val h = size.height
    val random = Random(21)
    repeat(count) {
        val x = random.nextFloat()
        val speed = 0.014f + random.nextFloat() * 0.012f
        val start = random.nextFloat()
        val scale = 0.5f + random.nextFloat() * 0.8f
        val phase = random.nextFloat() * 6.28f
        val rise = (start + time * speed) % 1f
        val y = h * (0.56f - rise * 0.5f)
        drawSkyLantern(
            x = w * x + sin(time * 0.5f + phase) * w * 0.012f,
            y = y,
            s = w * 0.0105f * scale * (1f - rise * 0.45f),
            alpha = alpha * (1f - rise * rise)
        )
    }
}

/** Little lit houses along a hillside. [lit] from 0 to 1 is how many windows still glow. */
internal fun DrawScope.drawTown(baseY: Float, lit: Float, wall: Color, roof: Color) {
    val w = size.width
    val random = Random(5)
    repeat(13) { i ->
        val x = w * (-0.1f + i * 0.1f) + random.nextFloat() * w * 0.03f
        val houseW = w * (0.05f + random.nextFloat() * 0.03f)
        val houseH = houseW * (0.7f + random.nextFloat() * 0.5f)
        val y = baseY + sin(i * 1.3f) * w * 0.012f
        drawRect(wall, Offset(x, y - houseH), Size(houseW, houseH + w * 0.06f))
        drawPath(
            polyline(
                x - houseW * 0.14f, y - houseH,
                x + houseW / 2f, y - houseH - houseW * 0.56f,
                x + houseW * 1.14f, y - houseH,
                closed = true
            ),
            roof
        )
        val on = random.nextFloat() < lit
        val windowSize = houseW * 0.24f
        if (on) softGlow(Offset(x + houseW * 0.5f, y - houseH * 0.5f), houseW * 0.8f, LanternGlow, 0.5f)
        drawRect(
            if (on) Color(0xFFFFD98A) else Color(0xFF17121F),
            Offset(x + houseW * 0.38f, y - houseH * 0.68f),
            Size(windowSize, windowSize * 1.2f)
        )
    }
}

/** Kade or Mira from behind, sitting and looking out, as dark figures against the sky. */
internal fun DrawScope.drawSitterFromBehind(
    cx: Float,
    baseY: Float,
    unit: Float,
    time: Float,
    mira: Boolean,
    scarf: Boolean = true
) {
    inUnits(cx, baseY, unit) {
        val cloth = if (mira) Color(0xFF94809A) else Color(0xFF66745C)
        val torso = Path().apply {
            moveTo(-0.2f, -1.86f)
            quadraticTo(-0.72f, -1.76f, -0.78f, -1.2f)
            quadraticTo(-0.82f, -0.5f, -0.86f, 0f)
            lineTo(0.86f, 0f)
            quadraticTo(0.82f, -0.5f, 0.78f, -1.2f)
            quadraticTo(0.72f, -1.76f, 0.2f, -1.86f)
            close()
        }
        drawPath(torso, Brush.verticalGradient(listOf(cloth, lerp(cloth, Color(0xFF2B1A4E), 0.65f)), startY = -1.9f, endY = 0f))
        drawLine(LanternGlow.copy(alpha = 0.5f), Offset(0.2f, -1.86f), Offset(0.74f, -1.4f), strokeWidth = 0.05f, cap = StrokeCap.Round)
        if (mira) {
            drawOval(Color(0xFF8E4426), Offset(-0.4f, -2.64f), Size(0.8f, 0.92f))
            drawPath(
                Path().apply {
                    moveTo(-0.4f, -2.2f)
                    quadraticTo(-0.5f, -1.4f, -0.34f, -0.9f)
                    lineTo(0.34f, -0.9f)
                    quadraticTo(0.5f, -1.4f, 0.4f, -2.2f)
                    close()
                },
                Color(0xFF8E4426)
            )
            if (scarf) {
                drawOval(ScarfOrange, Offset(-0.46f, -1.96f), Size(0.92f, 0.24f))
                drawScarfRibbon(Offset(-0.3f, -1.84f), -1.2f, 0.46f, 0.2f, time * 0.5f, wave = 0.14f)
            }
        } else {
            drawOval(Color(0xFF6B4228), Offset(-0.42f, -2.72f), Size(0.84f, 0.96f))
            drawRect(Color(0xFF6B4228), Offset(-0.18f, -1.92f), Size(0.36f, 0.18f))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The Overrun
// ---------------------------------------------------------------------------------------------

private fun DrawScope.drawSwarm(time: Float, seed: Int, count: Int, top: Float, height: Float, unit: Float, arrive: Float) {
    val random = Random(seed)
    repeat(count) { i ->
        val x = random.nextFloat() * 1.3f - 0.15f
        val y = top + random.nextFloat() * height
        val scale = 0.55f + random.nextFloat() * 0.75f
        val delay = random.nextFloat() * 0.4f
        val settled = easeOutCubic(((arrive - delay) / 0.6f).coerceIn(0f, 1f))
        val drop = (1f - settled) * size.height * 0.5f
        val wobble = sin(time * 0.8f + i) * size.width * 0.006f
        drawOverrunShip(size.width * x + wobble, size.height * y - drop, unit * scale, time, i.toFloat())
    }
}

// ---------------------------------------------------------------------------------------------
// 1. Home: the last peaceful evening
// ---------------------------------------------------------------------------------------------

internal fun DrawScope.drawHomeScene(time: Float, camera: StoryCamera) {
    val w = size.width
    val h = size.height
    drawSky(Dusk, h * 0.56f)
    layer(camera, 0.015f) {
        drawStarfield(3, 40, h * 0.22f, 0.7f, time)
        softGlow(Offset(w * 0.2f, h * 0.15f), w * 0.1f, Color.White, 0.4f)
        drawCircle(Color(0xFFFCEFE0), w * 0.043f, Offset(w * 0.2f, h * 0.15f))
        drawCircle(Color(0xFFD9C8E8), w * 0.018f, Offset(w * 0.3f, h * 0.2f))
        softGlow(Offset(w * 0.68f, h * 0.46f), w * 0.72f, Color(0xFFFFD79A), 0.75f)
        drawCircle(Color(0xFFFFEFC9), w * 0.095f, Offset(w * 0.68f, h * 0.46f))
    }
    layer(camera, 0.03f) {
        val drift = time * w * 0.006f
        drawCloud(w * 0.18f + drift, h * 0.31f, w * 0.7f, Color(0xFFFFB9A8).copy(alpha = 0.34f))
        drawCloud(w * 0.86f - drift * 0.6f, h * 0.38f, w * 0.6f, Color(0xFFFFD3B0).copy(alpha = 0.3f))
        drawRidge(h * 0.5f, h * 0.035f, 1.1f, Color(0xFF8E4E96))
    }
    layer(camera, 0.05f) {
        drawRisingLanterns(time, 11, 1f)
        drawRidge(h * 0.545f, h * 0.022f, 2.6f, Color(0xFF5E2F78))
        drawTown(h * 0.55f, 1f, Color(0xFF3E2460), Color(0xFF2A1848))
    }
    layer(camera, 0.09f) {
        drawRidge(h * 0.665f, h * 0.022f, 0.4f, Color(0xFF2B1A4E), Color(0xFF0E0A22))
        softGlow(Offset(w * 0.5f, h * 0.63f), w * 0.3f, LanternGlow, 0.5f)
        drawSitterFromBehind(w * 0.38f, h * 0.665f, w * 0.05f, time, mira = false)
        drawSitterFromBehind(w * 0.55f, h * 0.668f, w * 0.044f, time, mira = true)
        drawSkyLantern(w * 0.465f, h * 0.648f, w * 0.019f, 1f)
    }
    layer(camera, 0.15f) {
        drawGrass(time, h * 0.74f, Color(0xFF120C26))
        drawFireflies(time)
    }
}

internal fun DrawScope.drawGrass(time: Float, baseY: Float, color: Color) {
    val w = size.width
    val random = Random(9)
    repeat(46) {
        val x = random.nextFloat() * w * 1.5f - w * 0.25f
        val length = w * (0.04f + random.nextFloat() * 0.06f)
        val sway = sin(time * 1.3f + x * 0.01f) * length * 0.3f
        val path = Path().apply {
            moveTo(x - w * 0.006f, baseY + w * 0.1f)
            quadraticTo(x, baseY, x + sway, baseY - length)
            quadraticTo(x + w * 0.004f, baseY, x + w * 0.006f, baseY + w * 0.1f)
            close()
        }
        drawPath(path, color)
    }
}

internal fun DrawScope.drawFireflies(time: Float) {
    val w = size.width
    val h = size.height
    val random = Random(31)
    repeat(9) {
        val x = random.nextFloat()
        val y = 0.55f + random.nextFloat() * 0.16f
        val phase = random.nextFloat() * 6.28f
        val blink = (sin(time * 1.5f + phase) + 1f) / 2f
        val spot = Offset(
            w * x + sin(time * 0.6f + phase) * w * 0.03f,
            h * y + sin(time * 0.8f + phase * 2f) * h * 0.012f
        )
        softGlow(spot, w * 0.018f, Color(0xFFFFEFA0), 0.7f * blink)
        drawCircle(Color(0xFFFFF7CC).copy(alpha = blink), w * 0.0032f, spot)
    }
}

// ---------------------------------------------------------------------------------------------
// 2. The shadow: same hill, and the sky turns
// ---------------------------------------------------------------------------------------------

private fun DrawScope.drawShadowScene(time: Float, camera: StoryCamera) {
    val w = size.width
    val h = size.height
    val dark = easeOutCubic(progress(time, 0.3f, 5f))
    drawSky(Dusk.indices.map { lerp(Dusk[it], Dread[it], dark) }, h * 0.56f)
    layer(camera, 0.015f) {
        drawStarfield(3, 40, h * 0.22f, 0.7f * (1f - dark), time)
        softGlow(Offset(w * 0.68f, h * 0.48f), w * 0.6f, lerp(Color(0xFFFFD79A), Color(0xFFFF5A2A), dark), 0.6f)
    }
    layer(camera, 0.025f) {
        drawDreadnought(w * 0.5f, h * (0.02f + 0.13f * easeOutCubic(progress(time, 0.5f, 7f))), w * 0.24f, time)
    }
    layer(camera, 0.04f) {
        drawSwarm(time, 12, 12, 0.08f, 0.2f, w * 0.03f, progress(time, 0.8f, 6f))
        drawRidge(h * 0.5f, h * 0.035f, 1.1f, lerp(Color(0xFF8E4E96), Color(0xFF3A1230), dark))
    }
    layer(camera, 0.06f) {
        drawRisingLanterns(time, 7, 1f - dark)
        drawRidge(h * 0.545f, h * 0.022f, 2.6f, lerp(Color(0xFF5E2F78), Color(0xFF220A20), dark))
        drawTown(h * 0.55f, 1f - dark * 0.85f, Color(0xFF2A1630), Color(0xFF180C1E))
    }
    layer(camera, 0.08f) {
        drawSwarm(time + 4f, 44, 5, 0.22f, 0.13f, w * 0.05f, progress(time, 1.8f, 6.5f))
    }
    layer(camera, 0.1f) {
        drawRidge(h * 0.665f, h * 0.022f, 0.4f, Color(0xFF1C1026), Color(0xFF08050F))
        drawSitterFromBehind(w * 0.42f, h * 0.665f, w * 0.05f, time, mira = false)
        drawSitterFromBehind(w * 0.52f, h * 0.668f, w * 0.044f, time, mira = true)
    }
    layer(camera, 0.15f) {
        drawGrass(time, h * 0.74f, Color(0xFF0B0612))
    }
}

// ---------------------------------------------------------------------------------------------
// 3. The arks climb while one small ship flies the other way
// ---------------------------------------------------------------------------------------------

internal fun DrawScope.drawArk(cx: Float, cy: Float, unit: Float, time: Float, flying: Boolean = true) {
    inUnits(cx, cy, unit) {
        if (flying) {
            val plume = 1.4f + 0.14f * sin(time * 19f)
            softGlow(Offset(0f, 1.5f), 1.7f, LanternGlow, 0.65f)
            drawPath(
                polyline(-0.42f, 1.1f, 0.42f, 1.1f, 0.14f, 1.1f + plume * 1.6f, -0.14f, 1.1f + plume * 1.6f, closed = true),
                Brush.verticalGradient(
                    listOf(Color(0xFFFFF3C4), ScarfOrange.copy(alpha = 0f)),
                    startY = 1.1f,
                    endY = 1.1f + plume * 1.6f
                )
            )
        }
        mirrored {
            drawPath(
                Path().apply {
                    moveTo(0.6f, 0.1f)
                    quadraticTo(1.2f, 0.5f, 1.16f, 1.24f)
                    quadraticTo(0.9f, 0.94f, 0.56f, 0.9f)
                    close()
                },
                Brush.verticalGradient(listOf(ScarfOrange, Color(0xFFB8501F)), startY = 0.1f, endY = 1.24f)
            )
        }
        val hull = Path().apply {
            moveTo(0f, -1.7f)
            cubicTo(0.6f, -1.4f, 0.78f, -0.4f, 0.76f, 0.4f)
            cubicTo(0.74f, 0.9f, 0.5f, 1.14f, 0f, 1.14f)
            cubicTo(-0.5f, 1.14f, -0.74f, 0.9f, -0.76f, 0.4f)
            cubicTo(-0.78f, -0.4f, -0.6f, -1.4f, 0f, -1.7f)
            close()
        }
        drawPath(
            hull,
            Brush.horizontalGradient(
                listOf(Color(0xFFFFF4DE), Color(0xFFE8CFA8), Color(0xFF9B7C68)),
                startX = -0.76f,
                endX = 0.76f
            )
        )
        for (row in 0..5) {
            val y = -0.82f + row * 0.32f
            val half = if (row == 0) 1 else 2
            for (col in -half..half) {
                drawCircle(Color(0xFFFFD98A), 0.062f, Offset(col * 0.21f, y))
            }
        }
        drawArc(
            color = ScarfOrange,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(-0.7f, 0.3f),
            size = Size(1.4f, 0.74f),
            style = Stroke(0.08f)
        )
        drawCircle(LanternGlow, 0.09f, Offset(0f, -1.16f))
    }
}

private fun DrawScope.drawArksScene(time: Float, camera: StoryCamera) {
    val w = size.width
    val h = size.height
    drawSky(listOf(Color(0xFF0B0716), Color(0xFF2A0B28), Color(0xFF6E1E2A), Color(0xFFC9572E)), h * 0.62f)
    layer(camera, 0.015f) { drawStarfield(8, 30, h * 0.26f, 0.5f, time) }
    layer(camera, 0.03f) {
        drawSwarm(time, 17, 11, 0.03f, 0.16f, w * 0.028f, 1f)
        drawRidge(h * 0.585f, h * 0.03f, 3f, Color(0xFF3A1422))
    }
    val climb = easeOutCubic(progress(time, 0f, 9f))
    layer(camera, 0.055f) {
        drawArk(w * 0.2f, h * (0.5f - climb * 0.16f), w * 0.068f, time + 1f)
        drawArk(w * 0.83f, h * (0.54f - climb * 0.13f), w * 0.056f, time + 2f)
    }
    layer(camera, 0.08f) {
        drawArk(w * 0.46f, h * (0.56f - climb * 0.25f), w * 0.15f, time)
    }

    val sparkT = easeOutCubic(progress(time, 1f, 5.5f))
    val sparkX = w * (0.86f - sparkT * 0.1f)
    val sparkY = h * (0.56f - sparkT * 0.3f)
    layer(camera, 0.1f) {
        for (i in 0..3) {
            val shot = (time * 1.6f + i * 0.25f) % 1f
            val from = Offset(sparkX, sparkY - h * 0.03f - shot * h * 0.17f)
            drawLine(LanternGlow.copy(alpha = sparkT * (1f - shot)), from, from + Offset(0f, h * 0.014f), strokeWidth = w * 0.006f, cap = StrokeCap.Round)
        }
        softGlow(Offset(sparkX, sparkY), w * 0.11f, ScarfOrange, 0.3f * sparkT)
        drawSparkShip(sparkX, sparkY, w * 0.07f, time, thrust = 1.5f, degrees = -6f)
    }
    layer(camera, 0.13f) {
        drawRidge(h * 0.665f, h * 0.018f, 5f, Color(0xFF1A0A18), Color(0xFF07040A))
        drawCrowd(time, h * 0.668f)
    }
    drawEmbers(time, 22, 0.3f)
}

private fun DrawScope.drawCrowd(time: Float, baseY: Float) {
    val w = size.width
    val random = Random(14)
    repeat(16) { i ->
        val x = w * (-0.1f + i * 0.08f) + random.nextFloat() * w * 0.03f
        val s = w * (0.016f + random.nextFloat() * 0.008f)
        val bounce = sin(time * 3f + i) * s * 0.1f
        drawOval(Color(0xFF0E0610), Offset(x - s, baseY - s * 1.6f + bounce), Size(s * 2f, s * 2.4f))
        drawCircle(Color(0xFF0E0610), s * 0.8f, Offset(x, baseY - s * 2.1f + bounce))
    }
}

internal fun DrawScope.drawEmbers(time: Float, count: Int, alpha: Float) {
    val w = size.width
    val h = size.height
    val random = Random(40)
    repeat(count) {
        val x = random.nextFloat()
        val start = random.nextFloat()
        val speed = 0.05f + random.nextFloat() * 0.05f
        val phase = random.nextFloat() * 6.28f
        val rise = (start + time * speed) % 1f
        drawCircle(
            Color(0xFFFFA25A).copy(alpha = alpha * (1f - rise) * 2f),
            2f + 3f * random.nextFloat(),
            Offset(w * x + sin(time + phase) * w * 0.02f, h * (0.74f - rise * 0.7f))
        )
    }
}

// ---------------------------------------------------------------------------------------------
// 4. The promise: she ties her scarf around him
// ---------------------------------------------------------------------------------------------

private fun DrawScope.drawPromiseScene(time: Float, camera: StoryCamera) {
    val w = size.width
    val h = size.height
    drawSky(listOf(Color(0xFF1A0A20), Color(0xFF4A1426), Color(0xFF8C3026)), h * 0.7f)
    layer(camera, 0.02f) {
        val random = Random(77)
        repeat(9) {
            val spot = Offset(random.nextFloat() * w, h * (0.12f + random.nextFloat() * 0.5f))
            val radius = w * (0.05f + random.nextFloat() * 0.08f)
            val phase = random.nextFloat() * 6.28f
            softGlow(spot, radius, Color(0xFFFF8A5A), 0.2f + 0.12f * sin(time * 0.9f + phase))
        }
    }
    layer(camera, 0.045f) {
        val door = Path().apply {
            moveTo(-w * 0.3f, h)
            lineTo(-w * 0.3f, h * 0.1f)
            lineTo(w * 0.3f, h * 0.1f)
            quadraticTo(w * 0.6f, h * 0.1f, w * 0.6f, h * 0.36f)
            lineTo(w * 0.6f, h)
            close()
        }
        drawPath(
            door,
            Brush.horizontalGradient(
                listOf(Color(0xFFFFE5B0), Color(0xFFFFC27A), Color(0xFFD97B4A).copy(alpha = 0.55f)),
                startX = -w * 0.1f,
                endX = w * 0.6f
            )
        )
        drawPath(door, Color(0xFFF8DFC0), style = Stroke(w * 0.02f))
    }

    val tie = easeOutCubic(progress(time, 0.5f, 3f))
    layer(camera, 0.1f) {
        val warm = Color(0xFFFFE2B8)
        val ember = Color(0xFFFFB08A)
        val unit = w * 0.116f
        val kadeX = w * 0.735f
        val kadeY = h * 0.25f
        val miraX = w * 0.285f
        val miraY = h * 0.285f
        val breathe = sin(time * 1.1f) * h * 0.0012f
        val settle = sin(time * 1.6f) * unit * 0.02f

        drawKadeBust(
            kadeX,
            kadeY + breathe,
            unit,
            faceRight = false,
            rim = ember,
            time = time,
            headDegrees = 8f + tie * 5f,
            scarf = tie
        )

        // Both of her hands at his collar, finishing the knot.
        val knot = Offset(kadeX - unit * 0.34f, kadeY + unit * 1.82f)
        val farShoulder = Offset(miraX + unit * 0.3f, miraY + unit * 2.1f)
        val farElbow = Offset(miraX + unit * 1.7f, miraY + unit * 3.5f)
        val farWrist = knot + Offset(-unit * 0.86f, -unit * 0.12f)
        drawSleeve(farShoulder, farElbow, farWrist, unit * 0.86f, lerp(MiraCloth, Color.Black, 0.22f))
        drawHand(farWrist, -8f, unit * 0.3f, HandPose.GRIP)

        drawMiraBust(
            miraX,
            miraY + breathe * 1.3f,
            unit * 0.95f,
            faceRight = true,
            rim = warm,
            time = time,
            headDegrees = 12f,
            eyesClosed = true,
            tear = progress(time, 2f, 4f)
        )

        val nearShoulder = Offset(miraX - unit * 0.44f, miraY + unit * 2.14f)
        val nearElbow = Offset(miraX + unit * 0.9f, miraY + unit * 3.95f)
        val nearWrist = knot + Offset(-unit * 0.92f, unit * 0.62f + settle)
        drawSleeve(nearShoulder, nearElbow, nearWrist, unit * 1f, MiraCloth, warm)
        drawHand(nearWrist, -24f, unit * 0.32f, HandPose.GRIP)
    }
    drawEmbers(time, 12, 0.22f)
}

// ---------------------------------------------------------------------------------------------
// 5. Looking back: Mira at the ark window as Solenne falls away
// ---------------------------------------------------------------------------------------------

private fun DrawScope.drawLookingBackScene(time: Float, camera: StoryCamera) {
    val w = size.width
    val h = size.height
    drawRect(
        Brush.verticalGradient(listOf(Color(0xFF131A33), Color(0xFF0A0E20), Color(0xFF05060F)))
    )

    val window = Offset(w * 0.6f, h * 0.31f)
    val radius = w * 0.38f
    val pane = Path().apply { addOval(Rect(window, radius)) }
    clipPath(pane) {
        drawRect(Color(0xFF02030A))
        layer(camera, 0.02f) { drawStarfield(18, 70, h * 0.7f, 0.9f, time) }
        layer(camera, 0.035f) {
            val recede = 1f - easeOutCubic(progress(time, 0f, 12f)) * 0.3f
            val planet = Offset(w * 0.68f, h * 0.36f)
            val planetRadius = w * 0.2f * recede
            softGlow(planet, planetRadius * 1.5f, Color(0xFFFF9A5A), 0.34f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFB98A), Color(0xFF8E3A6E), Color(0xFF1A0B28)),
                    center = planet - Offset(planetRadius * 0.4f, planetRadius * 0.3f),
                    radius = planetRadius * 1.7f
                ),
                radius = planetRadius,
                center = planet
            )
            val random = Random(52)
            repeat(30) {
                val angle = random.nextFloat() * 6.28f
                val reach = planetRadius * (0.78f + random.nextFloat() * 0.5f)
                val spot = planet + Offset(sin(angle) * reach, -abs(cos(angle)) * reach)
                val pulse = 0.5f + 0.5f * sin(time * 2.5f + it)
                drawCircle(Color(0xFFFF3B3B).copy(alpha = 0.3f + 0.5f * pulse), w * 0.0042f, spot)
            }
            val light = planet + Offset(-planetRadius * 0.52f, -planetRadius * 1.06f) + Offset(
                sin(time * 1.1f) * w * 0.02f,
                sin(time * 1.7f) * w * 0.012f
            )
            val fade = 1f - progress(time, 7f, 13f) * 0.75f
            val flicker = 0.8f + 0.2f * sin(time * 9f)
            softGlow(light, w * 0.046f, ScarfOrange, 0.9f * flicker * fade)
            drawCircle(Color(0xFFFFF0C8).copy(alpha = fade), w * 0.0062f, light)
        }
        drawRect(Color(0xFFBFE3FF).copy(alpha = 0.04f))
    }

    layer(camera, 0.07f) {
        drawCircle(
            brush = Brush.linearGradient(
                listOf(Color(0xFFD9C7A8), Color(0xFF6E5D54), Color(0xFF2B2438)),
                start = window - Offset(radius, radius),
                end = window + Offset(radius, radius)
            ),
            radius = radius + w * 0.022f,
            center = window,
            style = Stroke(w * 0.046f)
        )
        repeat(12) {
            val angle = it / 12f * 6.283f
            drawCircle(
                Color(0xFF2B2438),
                w * 0.0075f,
                window + Offset(sin(angle), cos(angle)) * (radius + w * 0.022f)
            )
        }
    }

    layer(camera, 0.13f) {
        val head = Offset(w * 0.205f, h * 0.39f)
        val unit = w * 0.128f
        val glow = Color(0xFFFFB08A)
        softGlow(Offset(w * 0.12f, h * 0.68f), w * 0.46f, LanternGlow, 0.3f)
        drawMiraBust(head.x, head.y, unit, faceRight = true, rim = glow, time = time, headDegrees = -2f, tear = 1f)
        val shoulder = Offset(head.x - unit * 0.44f, head.y + unit * 2.14f)
        val elbow = Offset(head.x + unit * 1.1f, head.y + unit * 3.9f)
        val wrist = Offset(w * 0.445f, h * 0.475f)
        drawSleeve(shoulder, elbow, wrist, unit, MiraCloth, glow)
        drawHand(wrist, -82f, unit * 0.34f, HandPose.OPEN, flip = true)
        drawSkyLantern(w * 0.07f, h * 0.665f, w * 0.03f, 1f)
    }
}

// ---------------------------------------------------------------------------------------------
// 6. Alone: Kade turns to face them
// ---------------------------------------------------------------------------------------------

private fun DrawScope.drawAloneScene(time: Float, camera: StoryCamera) {
    val w = size.width
    val h = size.height
    drawSky(listOf(Color(0xFF12050F), Color(0xFF0B0A22), Color(0xFF080C2A)), h * 0.72f)
    layer(camera, 0.012f) { drawStarfield(25, 90, h * 0.9f, 0.85f, time) }
    layer(camera, 0.025f) {
        softGlow(Offset(w * 0.5f, 0f), w * 0.9f, Color(0xFFFF2B3A), 0.3f)
        drawDreadnought(w * 0.52f, h * 0.12f, w * 0.26f, time)
    }
    layer(camera, 0.04f) {
        val planetRadius = h * 0.56f
        val planet = Offset(w * 0.32f, h * 0.645f + planetRadius)
        val outer = planetRadius * 1.1f
        drawCircle(
            brush = Brush.radialGradient(
                0f to Color.Transparent,
                0.89f to Color(0xFFFFB27A).copy(alpha = 0.55f),
                0.94f to Color(0xFFFF6A7A).copy(alpha = 0.16f),
                1f to Color.Transparent,
                center = planet,
                radius = outer
            ),
            radius = outer,
            center = planet
        )
        drawCircle(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF7A3A8C), Color(0xFF241B5C), Color(0xFF0A0A26)),
                startY = planet.y - planetRadius,
                endY = planet.y - planetRadius * 0.7f
            ),
            radius = planetRadius,
            center = planet
        )
        // The arks, already tiny: what he is staying for.
        val away = time * h * 0.002f
        for ((x, y) in listOf(0.12f to 0.545f, 0.2f to 0.585f, 0.07f to 0.6f)) {
            val spot = Offset(w * x - away * 0.3f, h * y - away)
            softGlow(spot, w * 0.024f, LanternGlow, 0.9f)
            drawCircle(Color(0xFFFFF0C8), w * 0.0042f, spot)
        }
    }
    layer(camera, 0.06f) { drawSwarm(time, 61, 13, 0.21f, 0.14f, w * 0.03f, progress(time, 0f, 4f)) }
    val rise = easeOutCubic(progress(time, 0.1f, 2.6f))
    layer(camera, 0.12f) {
        val y = h * 0.51f + (1f - rise) * h * 0.4f + sin(time * 1.5f) * h * 0.005f
        softGlow(Offset(w * 0.5f, y), w * 0.4f, ScarfOrange, 0.15f)
        drawSparkShip(w * 0.5f, y, w * 0.2f, time, thrust = 1.2f, degrees = sin(time * 0.7f) * 2f)
    }
}
