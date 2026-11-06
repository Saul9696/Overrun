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
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.overrun.game.Pickup
import com.example.overrun.game.PickupType
import com.example.overrun.game.SUPPLY_HOVER_Y
import com.example.overrun.game.SUPPLY_RUN_SECONDS
import com.example.overrun.ui.components.LanternGlow
import com.example.overrun.ui.components.ScarfOrange
import com.example.overrun.ui.components.mirrored
import com.example.overrun.ui.components.polyline
import com.example.overrun.ui.components.softGlow
import com.example.overrun.ui.components.withLayerAlpha
import kotlin.math.cos
import kotlin.math.sin

// Friendly hardware from the arks: warm cream hulls and lantern light, the opposite of the Overrun.

private val Cream = Color(0xFFFFF4DE)
private val CreamShade = Color(0xFFD9BE98)
private val Bronze = Color(0xFF8E6A52)
private val PodDark = Color(0xFF1C2340)

private const val SHIP_REST_Y = 0.25f

private fun clamp01(value: Float): Float = value.coerceIn(0f, 1f)

/** The ark tender: flies in below the HUD, opens its bay, then climbs away. */
internal fun DrawScope.drawSupplyShip(xFraction: Float, timer: Float, time: Float) {
    val h = size.height
    val elapsed = SUPPLY_RUN_SECONDS - timer
    val arrive = 1f - (1f - clamp01(elapsed / 1.3f)).let { it * it * it }
    val leave = clamp01((elapsed - (SUPPLY_RUN_SECONDS - 1.2f)) / 1.2f).let { it * it }
    val bay = clamp01((elapsed - 1.1f) / 0.5f) * (1f - clamp01((elapsed - 3.6f) / 0.5f))
    val thrust = 1f + (1f - arrive) * 0.8f + leave * 1.6f

    val cx = xFraction * size.width
    val cy = h * (SHIP_REST_Y - (1f - arrive) * 0.36f - leave * 0.45f) + sin(time * 2.1f) * h * 0.004f
    val unit = size.width * 0.17f
    val tilt = sin(time * 1.3f) * 1.6f

    if (bay > 0f) {
        val top = cy + unit * 0.5f
        val bottom = h * SUPPLY_HOVER_Y
        drawPath(
            polyline(
                cx - unit * 0.34f, top, cx + unit * 0.34f, top,
                cx + unit * 0.92f, bottom, cx - unit * 0.92f, bottom, closed = true
            ),
            Brush.verticalGradient(
                listOf(LanternGlow.copy(alpha = 0.3f * bay), LanternGlow.copy(alpha = 0f)),
                startY = top,
                endY = bottom
            )
        )
    }

    withTransform({
        translate(cx, cy)
        rotate(tilt, pivot = Offset.Zero)
        scale(unit, unit, pivot = Offset.Zero)
    }) {
        val flicker = 0.85f + 0.15f * sin(time * 29f)
        mirrored {
            val flame = 0.42f * thrust * flicker
            softGlow(Offset(0.86f, -0.66f), 0.34f, LanternGlow, 0.6f)
            drawPath(
                polyline(0.76f, -0.46f, 0.96f, -0.46f, 0.86f, -0.46f - flame, closed = true),
                Brush.verticalGradient(
                    listOf(LanternGlow.copy(alpha = 0f), Color(0xFFFFF0C8)),
                    startY = -0.46f - flame,
                    endY = -0.46f
                )
            )

            val wing = polyline(0.42f, -0.26f, 0.72f, -0.32f, 0.72f, 0.2f, 0.42f, 0.32f, closed = true)
            drawPath(wing, Brush.horizontalGradient(listOf(Cream, CreamShade), startX = 0.42f, endX = 0.72f))
            drawPath(wing, Bronze, style = Stroke(0.018f))
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Cream, CreamShade, Bronze), startX = 0.68f, endX = 1.04f),
                topLeft = Offset(0.68f, -0.5f),
                size = Size(0.36f, 0.96f),
                cornerRadius = CornerRadius(0.17f)
            )
            drawRect(ScarfOrange, Offset(0.69f, 0.06f), Size(0.34f, 0.08f))
        }

        val hull = Path().apply {
            moveTo(-0.46f, -0.5f)
            quadraticTo(0f, -0.66f, 0.46f, -0.5f)
            lineTo(0.5f, 0.3f)
            quadraticTo(0.42f, 0.56f, 0f, 0.6f)
            quadraticTo(-0.42f, 0.56f, -0.5f, 0.3f)
            close()
        }
        drawPath(hull, Brush.horizontalGradient(listOf(Cream, CreamShade, Bronze), startX = -0.5f, endX = 0.5f))
        drawPath(hull, Bronze, style = Stroke(0.02f, join = StrokeJoin.Round))
        for (row in 0..1) {
            for (col in -2..2) {
                drawCircle(Color(0xFFFFD98A), 0.04f, Offset(col * 0.16f, -0.36f + row * 0.14f))
            }
        }
        drawArc(
            color = ScarfOrange,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(-0.42f, -0.22f),
            size = Size(0.84f, 0.24f),
            style = Stroke(0.05f)
        )

        // Cargo bay: two doors that slide apart over a lit interior.
        val open = bay * 0.2f
        drawRoundRect(LanternGlow.copy(alpha = 0.4f + 0.6f * bay), Offset(-0.3f, 0.06f), Size(0.6f, 0.36f), CornerRadius(0.05f))
        drawRect(CreamShade, Offset(-0.3f, 0.06f), Size(0.3f - open * 1.4f, 0.36f))
        drawRect(Bronze, Offset(open * 1.4f, 0.06f), Size(0.3f - open * 1.4f, 0.36f))

        val blink = 0.5f + 0.5f * sin(time * 3.4f)
        softGlow(Offset(0f, -0.72f), 0.2f, LanternGlow, 0.5f + 0.4f * blink)
        drawLine(Bronze, Offset(0f, -0.58f), Offset(0f, -0.72f), strokeWidth = 0.03f)
        drawCircle(Color(0xFFFFF0C8), 0.05f, Offset(0f, -0.72f))
    }
}

private fun podColor(type: PickupType): Color = when (type) {
    PickupType.POWER_CORE -> Color(0xFFFFC56B)
    PickupType.HEALTH -> Color(0xFFFF6B6B)
    PickupType.BOMB -> Color(0xFFFFA24A)
    PickupType.SHIELD -> Color(0xFF4FC3F7)
}

/** A cargo pod: a hexagonal case with a clear icon, so its contents read at a glance. */
internal fun DrawScope.drawPickup(pickup: Pickup, time: Float) {
    val r = size.width * 0.03f
    val color = podColor(pickup.type)
    val hovering = pickup.holdY != null && pickup.yFraction >= pickup.holdY
    val bob = if (hovering) sin(time * 3f + pickup.xFraction * 9f) * r * 0.16f else 0f
    val center = Offset(pickup.xFraction * size.width, pickup.yFraction * size.height + bob)

    // Pods about to leave blink a warning.
    val expiring = hovering && pickup.holdSec < 1.5f
    val visible = if (expiring) 0.55f + 0.45f * sin(time * 16f) else 1f

    withLayerAlpha(visible) {
        softGlow(center, r * 2.5f, color, 0.5f)
        val ring = (time * 0.9f + pickup.xFraction) % 1f
        drawCircle(
            color.copy(alpha = 0.6f * (1f - ring)),
            r * (1.1f + ring * 1.1f),
            center,
            style = Stroke(r * 0.07f)
        )

        rotate(time * 70f, pivot = center) {
            for (i in 0 until 3) {
                drawArc(
                    color = color,
                    startAngle = i * 120f,
                    sweepAngle = 62f,
                    useCenter = false,
                    topLeft = center - Offset(r * 1.26f, r * 1.26f),
                    size = Size(r * 2.52f, r * 2.52f),
                    style = Stroke(r * 0.1f, cap = StrokeCap.Round)
                )
            }
        }

        val hexagon = Path().apply {
            for (i in 0 until 6) {
                val angle = 0.5236f + i * 1.0472f
                val x = center.x + cos(angle) * r
                val y = center.y + sin(angle) * r
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(hexagon, PodDark)
        drawPath(hexagon, color, style = Stroke(r * 0.12f, join = StrokeJoin.Round))

        when (pickup.type) {
            PickupType.HEALTH -> drawHeartIcon(center, r * 0.62f)
            PickupType.BOMB -> drawBombIcon(center, r * 0.62f)
            PickupType.SHIELD -> drawShieldIcon(center, r * 0.62f)
            PickupType.POWER_CORE -> drawCoreIcon(center, r * 0.62f, time)
        }
    }
}

private fun DrawScope.drawHeartIcon(c: Offset, s: Float) {
    val heart = Path().apply {
        moveTo(c.x, c.y + s * 0.92f)
        cubicTo(c.x - s * 1.3f, c.y + s * 0.1f, c.x - s * 1f, c.y - s * 1f, c.x, c.y - s * 0.34f)
        cubicTo(c.x + s * 1f, c.y - s * 1f, c.x + s * 1.3f, c.y + s * 0.1f, c.x, c.y + s * 0.92f)
        close()
    }
    drawPath(heart, Brush.verticalGradient(listOf(Color(0xFFFF8A7E), Color(0xFFE53935)), startY = c.y - s, endY = c.y + s))
    drawCircle(Color.White.copy(alpha = 0.6f), s * 0.14f, c + Offset(-s * 0.38f, -s * 0.28f))
}

private fun DrawScope.drawBombIcon(c: Offset, s: Float) {
    val body = c + Offset(-s * 0.1f, s * 0.16f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFA7B2C4), Color(0xFF39414E)),
            center = body - Offset(s * 0.3f, s * 0.3f),
            radius = s * 1.2f
        ),
        radius = s * 0.72f,
        center = body
    )
    drawPath(
        Path().apply {
            moveTo(c.x + s * 0.36f, c.y - s * 0.42f)
            quadraticTo(c.x + s * 0.5f, c.y - s * 0.92f, c.x + s * 0.86f, c.y - s * 0.8f)
        },
        Color(0xFFD8CDB8),
        style = Stroke(s * 0.16f, cap = StrokeCap.Round)
    )
    drawCircle(Color(0xFFFFC56B), s * 0.2f, c + Offset(s * 0.9f, -s * 0.8f))
}

private fun DrawScope.drawShieldIcon(c: Offset, s: Float) {
    val shield = Path().apply {
        moveTo(c.x, c.y - s)
        lineTo(c.x + s * 0.82f, c.y - s * 0.68f)
        quadraticTo(c.x + s * 0.84f, c.y + s * 0.5f, c.x, c.y + s)
        quadraticTo(c.x - s * 0.84f, c.y + s * 0.5f, c.x - s * 0.82f, c.y - s * 0.68f)
        close()
    }
    drawPath(shield, Brush.verticalGradient(listOf(Color(0xFFBFEFFF), Color(0xFF29A8E0)), startY = c.y - s, endY = c.y + s))
    drawLine(Color.White.copy(alpha = 0.7f), c + Offset(0f, -s * 0.66f), c + Offset(0f, s * 0.62f), strokeWidth = s * 0.14f)
}

private fun DrawScope.drawCoreIcon(c: Offset, s: Float, time: Float) {
    rotate(time * -50f, pivot = c) {
        drawPath(
            polyline(c.x, c.y - s, c.x + s * 0.72f, c.y, c.x, c.y + s, c.x - s * 0.72f, c.y, closed = true),
            Brush.verticalGradient(listOf(Color(0xFFFFF0C8), Color(0xFFFF9800)), startY = c.y - s, endY = c.y + s)
        )
    }
    drawCircle(Color.White, s * 0.24f, c)
}
