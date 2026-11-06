package com.example.overrun.ui.screens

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
import androidx.compose.ui.unit.dp
import com.example.overrun.game.Boss
import com.example.overrun.game.BossLaser
import com.example.overrun.game.LASER_CHARGE_SECONDS
import com.example.overrun.game.LASER_FIRE_SECONDS
import com.example.overrun.game.LASER_HALF_WIDTH
import com.example.overrun.ui.components.softGlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// The flagship's strike: it throws a node to a point in the sky, tethered to its furnace. The node
// charges, then fires a lance of plasma straight down. The lance's bright body is drawn at the
// exact width that can hit the player.

private val BeamDeep = Color(0xFFB3001B)
private val BeamRed = Color(0xFFFF2F2A)
private val BeamHot = Color(0xFFFF9A5A)
private val BeamWhite = Color(0xFFFFF1D8)

private const val EMITTER_Y = 0.17f

private fun seg(value: Float, start: Float, end: Float): Float =
    ((value - start) / (end - start)).coerceIn(0f, 1f)

internal fun DrawScope.drawBossBeam(laser: BossLaser, boss: Boss?, time: Float) {
    val cx = laser.xFraction * size.width
    val emitter = Offset(cx, size.height * EMITTER_Y + sin(time * 3f) * size.height * 0.002f)
    if (laser.firing) {
        drawLance(emitter, laser.fireTimer, time)
    } else {
        val charge = (laser.chargeTimer / LASER_CHARGE_SECONDS).coerceIn(0f, 1f)
        drawCharge(emitter, charge, time)
        if (boss != null) {
            drawTether(Offset(boss.xFraction * size.width, boss.yFraction * size.height), emitter, charge, time)
        }
    }
    val heat = if (laser.firing) 1f else (laser.chargeTimer / LASER_CHARGE_SECONDS).coerceIn(0f, 1f)
    drawStrikeNode(emitter, heat, time)
}

private fun DrawScope.drawTether(from: Offset, to: Offset, charge: Float, time: Float) {
    val random = Random((time * 22f).toInt())
    val steps = 9
    val along = to - from
    val path = Path().apply {
        moveTo(from.x, from.y)
        for (i in 1 until steps) {
            val f = i / steps.toFloat()
            val jitter = sin(f * PI.toFloat()) * size.width * 0.05f
            lineTo(
                from.x + along.x * f + (random.nextFloat() - 0.5f) * jitter,
                from.y + along.y * f + (random.nextFloat() - 0.5f) * jitter
            )
        }
        lineTo(to.x, to.y)
    }
    val strength = 0.35f + 0.65f * charge
    drawPath(
        path,
        BeamRed.copy(alpha = 0.35f * strength),
        style = Stroke(6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path,
        BeamWhite.copy(alpha = 0.9f * strength),
        style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawCharge(emitter: Offset, charge: Float, time: Float) {
    val w = size.width
    val h = size.height
    val half = LASER_HALF_WIDTH * w
    val close = 1f - (1f - charge) * (1f - charge)
    val gap = half + (1f - close) * w * 0.2f
    val ready = seg(charge, 0.85f, 1f)
    val pulse = 0.75f + 0.25f * sin(time * 16f)

    drawRect(
        brush = Brush.horizontalGradient(
            listOf(BeamRed.copy(alpha = 0f), BeamRed.copy(alpha = 0.22f * charge * pulse), BeamRed.copy(alpha = 0f)),
            startX = emitter.x - gap,
            endX = emitter.x + gap
        ),
        topLeft = Offset(emitter.x - gap, emitter.y),
        size = Size(gap * 2f, h - emitter.y)
    )

    for (side in listOf(-1f, 1f)) {
        val x = emitter.x + side * gap
        drawLine(
            brush = Brush.verticalGradient(
                listOf(BeamHot.copy(alpha = 0.95f * charge), BeamRed.copy(alpha = 0.5f * charge)),
                startY = emitter.y,
                endY = h
            ),
            start = Offset(x, emitter.y),
            end = Offset(x, h),
            strokeWidth = (1.5f + ready * 1.5f).dp.toPx()
        )
    }

    val chevron = half * 0.62f
    for (i in 0 until 6) {
        val p = (time * 0.75f + i / 6f) % 1f
        val y = emitter.y + (h - emitter.y) * p
        val alpha = charge * sin(p * PI.toFloat()) * 0.75f
        drawPath(
            Path().apply {
                moveTo(emitter.x - chevron, y - chevron * 0.55f)
                lineTo(emitter.x, y)
                lineTo(emitter.x + chevron, y - chevron * 0.55f)
            },
            BeamHot.copy(alpha = alpha),
            style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // Energy gathering into the node.
    for (i in 0 until 18) {
        val p = (time * 1.3f + i / 18f) % 1f
        val angle = i * 2.4f + time * 1.4f
        val reach = (1f - p) * (1f - p) * w * 0.24f
        val spot = emitter + Offset(cos(angle) * reach, sin(angle) * reach)
        drawCircle(
            (if (i % 3 == 0) BeamWhite else BeamHot).copy(alpha = p * charge),
            (1f + 1.6f * p).dp.toPx(),
            spot
        )
    }

    // Target marker where the lance will land.
    val target = Offset(emitter.x, h - 34.dp.toPx())
    val radius = gap * 0.9f + 8.dp.toPx()
    rotate(time * 90f, pivot = target) {
        for (i in 0 until 3) {
            drawArc(
                color = BeamRed.copy(alpha = 0.85f * charge),
                startAngle = i * 120f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = target - Offset(radius, radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
    softGlow(target, radius * 1.3f, BeamRed, 0.4f * charge * pulse)
}

private fun DrawScope.drawStrikeNode(center: Offset, heat: Float, time: Float) {
    val unit = size.width * 0.052f
    softGlow(center, unit * (2.2f + heat * 1.8f), BeamRed, 0.3f + 0.5f * heat)
    rotate(time * (70f + heat * 260f), pivot = center) {
        for (i in 0 until 3) {
            rotate(i * 120f, pivot = center) {
                drawPath(
                    Path().apply {
                        moveTo(center.x - unit * 0.28f, center.y - unit * 0.74f)
                        lineTo(center.x + unit * 0.28f, center.y - unit * 0.74f)
                        lineTo(center.x + unit * 0.14f, center.y - unit * 1.22f)
                        lineTo(center.x - unit * 0.14f, center.y - unit * 1.22f)
                        close()
                    },
                    Color(0xFF6B5A70)
                )
            }
        }
        drawCircle(
            Color(0xFF8C7C98),
            unit * 0.84f,
            center,
            style = Stroke(unit * 0.16f)
        )
    }
    drawCircle(Color(0xFF1C1522), unit * 0.62f, center)
    drawCircle(BeamRed.copy(alpha = 0.5f + 0.5f * heat), unit * (0.28f + 0.26f * heat), center)
    drawCircle(BeamWhite.copy(alpha = 0.3f + 0.7f * heat), unit * (0.1f + 0.2f * heat), center)
}

private fun DrawScope.drawLance(emitter: Offset, fireTimer: Float, time: Float) {
    val w = size.width
    val h = size.height
    val open = seg(fireTimer, 0f, 0.13f)
    val overshoot = 1f + 0.5f * (1f - seg(fireTimer, 0.13f, 0.4f))
    val close = 1f - seg(fireTimer, LASER_FIRE_SECONDS - 0.25f, LASER_FIRE_SECONDS)
    val strength = open * close
    if (strength <= 0.001f) return
    val half = LASER_HALF_WIDTH * w * overshoot * strength
    val top = emitter.y
    val cx = emitter.x
    val pulse = 0.92f + 0.08f * sin(time * 44f)

    drawRect(BeamRed.copy(alpha = 0.07f * strength))

    val aura = half * 4.2f
    drawRect(
        brush = Brush.horizontalGradient(
            0f to BeamRed.copy(alpha = 0f),
            0.5f to BeamRed.copy(alpha = 0.5f * pulse),
            1f to BeamRed.copy(alpha = 0f),
            startX = cx - aura,
            endX = cx + aura
        ),
        topLeft = Offset(cx - aura, top),
        size = Size(aura * 2f, h - top)
    )

    val body = waveBand(cx, top, h, half, time, 0.09f)
    drawPath(
        body,
        Brush.horizontalGradient(
            0f to BeamDeep,
            0.2f to BeamRed,
            0.4f to BeamHot,
            0.5f to BeamWhite,
            0.6f to BeamHot,
            0.8f to BeamRed,
            1f to BeamDeep,
            startX = cx - half * 1.1f,
            endX = cx + half * 1.1f
        )
    )
    drawPath(waveBand(cx, top, h, half * 0.36f, time * 1.6f, 0.18f), Color.White.copy(alpha = 0.95f * strength))

    // Surges of plasma racing down the lance, soft-edged so they read as flow.
    for (i in 0 until 4) {
        val p = (time * 2.2f + i / 4f) % 1f
        val y = top + (h - top) * p
        val length = h * 0.11f
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0f),
                0.5f to Color.White.copy(alpha = 0.42f * strength),
                1f to Color.White.copy(alpha = 0f),
                startY = y - length,
                endY = y + length
            ),
            topLeft = Offset(cx - half * 0.62f, y - length),
            size = Size(half * 1.24f, length * 2f)
        )
    }

    // Sparks thrown out from the edges.
    val random = Random(90)
    for (i in 0 until 26) {
        val base = random.nextFloat()
        val rate = 1.8f + random.nextFloat() * 2.4f
        val side = if (i % 2 == 0) 1f else -1f
        val p = (time * rate + base) % 1f
        val startY = top + (h - top) * ((base * 7f) % 1f)
        val head = Offset(cx + side * (half + p * w * 0.13f), startY + p * p * h * 0.05f)
        val tail = Offset(cx + side * (half + p * w * 0.09f), startY + p * p * h * 0.03f)
        drawLine(
            (if (i % 3 == 0) BeamWhite else BeamHot).copy(alpha = (1f - p) * strength),
            tail,
            head,
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    drawImpact(Offset(cx, h), half, strength, time)

    // Flare at the node.
    softGlow(emitter, half * 3.4f, BeamHot, 0.9f * strength)
    rotate(time * 40f, pivot = emitter) {
        for (i in 0 until 4) {
            rotate(i * 45f, pivot = emitter) {
                val ray = half * (2.5f + 0.5f * sin(time * 20f + i))
                drawLine(
                    BeamWhite.copy(alpha = 0.75f * strength),
                    emitter - Offset(ray, 0f),
                    emitter + Offset(ray, 0f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }

    // The instant it ignites, a ring leaps out of the node.
    val blast = seg(fireTimer, 0f, 0.4f)
    if (blast < 1f) {
        drawCircle(
            BeamWhite.copy(alpha = 0.8f * (1f - blast)),
            w * (0.05f + blast * 0.4f),
            emitter,
            style = Stroke((8f * (1f - blast) + 1f).dp.toPx())
        )
    }
}

/** A vertical band whose edges ripple, as if the energy is flowing downward. */
private fun waveBand(cx: Float, top: Float, bottom: Float, half: Float, time: Float, ripple: Float): Path {
    val steps = 26
    val height = bottom - top
    fun edge(i: Int, phase: Float): Float {
        val y = i / steps.toFloat()
        return half * (1f + ripple * sin(y * 24f - time * 26f + phase) + ripple * 0.5f * sin(y * 53f - time * 41f))
    }
    return Path().apply {
        moveTo(cx - edge(0, 0f), top)
        for (i in 1..steps) lineTo(cx - edge(i, 0f), top + height * i / steps)
        for (i in steps downTo 0) lineTo(cx + edge(i, 1.7f), top + height * i / steps)
        close()
    }
}

private fun DrawScope.drawImpact(ground: Offset, half: Float, strength: Float, time: Float) {
    val w = size.width
    val h = size.height
    softGlow(ground, half * 6f, BeamRed, 0.75f * strength)
    softGlow(ground, half * 2.8f, BeamWhite, 0.85f * strength)

    for (i in 0 until 3) {
        val p = (time * 1.9f + i / 3f) % 1f
        val rx = half * (1.2f + p * 5f)
        drawOval(
            BeamHot.copy(alpha = (1f - p) * 0.7f * strength),
            Offset(ground.x - rx, ground.y - rx * 0.22f - 14.dp.toPx()),
            Size(rx * 2f, rx * 0.44f),
            style = Stroke(2.dp.toPx())
        )
    }

    // Molten sparks arcing away from the point of impact.
    val random = Random(17)
    for (i in 0 until 30) {
        val base = random.nextFloat()
        val rate = 1.1f + random.nextFloat() * 1.3f
        val reach = (0.12f + random.nextFloat() * 0.26f) * w
        val lift = (0.05f + random.nextFloat() * 0.13f) * h
        val side = if (i % 2 == 0) 1f else -1f
        val p = (time * rate + base) % 1f
        val at = { t: Float -> Offset(ground.x + side * reach * t, ground.y - 4f * lift * t * (1f - t)) }
        drawLine(
            (if (i % 3 == 0) BeamWhite else BeamHot).copy(alpha = (1f - p) * strength),
            at((p - 0.05f).coerceAtLeast(0f)),
            at(p),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
