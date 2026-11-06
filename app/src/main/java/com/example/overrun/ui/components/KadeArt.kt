package com.example.overrun.ui.components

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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import kotlin.math.sin
import kotlin.math.sqrt

val ScarfOrange = Color(0xFFD9722B)
val ScarfDeep = Color(0xFFA84A1C)
val LanternGlow = Color(0xFFFFC56B)

private val SkinLit = Color(0xFFE2B08C)
private val SkinShade = Color(0xFF7A4A3A)
private val SkinDeep = Color(0xFF3A2228)
private val KadeHair = Color(0xFF1E1614)
private val MiraHair = Color(0xFF16302F)
private val KadeJacket = Color(0xFF3C4640)
private val MiraCloak = Color(0xFF6E6A5E)

private val Bone = Color(0xFFBDB6A4)
private val BoneDark = Color(0xFF7D7A70)
private val Gunmetal = Color(0xFF4B525A)
private val GunmetalDark = Color(0xFF23272E)
private val Primer = Color(0xFF8A4A2C)

/** A cloth ribbon streaming from [start] along ([dirX], [dirY]), waving more toward the tip. */
fun DrawScope.drawScarfRibbon(
    start: Offset,
    dirX: Float,
    dirY: Float,
    width: Float,
    time: Float,
    color: Color = ScarfOrange,
    wave: Float = 0.22f
) {
    val steps = 10
    val left = ArrayList<Offset>(steps + 1)
    val right = ArrayList<Offset>(steps + 1)
    val length = sqrt(dirX * dirX + dirY * dirY).coerceAtLeast(0.001f)
    val normalX = -dirY / length
    val normalY = dirX / length
    for (i in 0..steps) {
        val f = i / steps.toFloat()
        val sway = sin(time * 6.5f - f * 5.5f) * wave * f
        val x = start.x + dirX * f + normalX * sway
        val y = start.y + dirY * f + normalY * sway
        val half = width * (1f - f * 0.45f) / 2f
        left += Offset(x + normalX * half, y + normalY * half)
        right += Offset(x - normalX * half, y - normalY * half)
    }
    val ribbon = Path().apply {
        moveTo(left[0].x, left[0].y)
        left.forEach { lineTo(it.x, it.y) }
        right.asReversed().forEach { lineTo(it.x, it.y) }
        close()
    }
    drawPath(ribbon, Brush.linearGradient(listOf(color, ScarfDeep), start = start, end = start + Offset(dirX, dirY)))
}

/** A human head in profile, facing +x. Crown at y = -1, chin at y = 1. [nose] softens the features. */
private fun profilePath(nose: Float): Path = Path().apply {
    val tip = 0.74f + 0.2f * nose
    moveTo(-0.1f, -1f)
    cubicTo(0.45f, -1.02f, 0.72f, -0.72f, 0.74f, -0.38f)
    quadraticTo(0.76f, -0.28f, 0.71f, -0.2f)
    cubicTo(0.74f, -0.04f, tip - 0.06f, 0.08f, tip, 0.15f)
    quadraticTo(tip, 0.25f, 0.76f, 0.26f)
    quadraticTo(0.74f, 0.31f, 0.79f, 0.37f)
    quadraticTo(0.8f, 0.41f, 0.74f, 0.43f)
    quadraticTo(0.79f, 0.48f, 0.73f, 0.55f)
    quadraticTo(0.67f, 0.59f, 0.71f, 0.67f)
    cubicTo(0.74f, 0.85f, 0.58f, 0.98f, 0.38f, 0.98f)
    cubicTo(0.2f, 0.96f, 0.04f, 0.86f, -0.08f, 0.74f)
    lineTo(-0.08f, 1.5f)
    lineTo(-0.72f, 1.5f)
    lineTo(-0.72f, 0.42f)
    cubicTo(-1f, 0.2f, -1.02f, -0.9f, -0.1f, -1f)
    close()
}

private fun DrawScope.drawProfileEye(closed: Boolean) {
    val lid = Color(0xFF2A1A18)
    if (closed) {
        drawPath(
            Path().apply {
                moveTo(0.34f, -0.1f)
                quadraticTo(0.46f, -0.02f, 0.6f, -0.1f)
            },
            lid,
            style = Stroke(0.035f, cap = StrokeCap.Round)
        )
    } else {
        val eye = Path().apply {
            moveTo(0.36f, -0.12f)
            quadraticTo(0.5f, -0.22f, 0.62f, -0.12f)
            quadraticTo(0.5f, -0.05f, 0.36f, -0.12f)
            close()
        }
        drawPath(eye, Color(0xFFD8D0C4))
        drawCircle(lid, 0.05f, Offset(0.53f, -0.13f))
        drawPath(eye, lid, style = Stroke(0.022f))
    }
}

private fun DrawScope.drawTorso(color: Color) {
    val torso = Path().apply {
        moveTo(-0.72f, 1.25f)
        quadraticTo(-1.5f, 1.5f, -1.75f, 2.6f)
        lineTo(-1.9f, 7f)
        lineTo(1.3f, 7f)
        lineTo(1.1f, 2.5f)
        quadraticTo(0.9f, 1.55f, -0.08f, 1.3f)
        close()
    }
    drawPath(
        torso,
        Brush.linearGradient(
            listOf(lerp(color, Color.White, 0.08f), color, lerp(color, Color.Black, 0.72f)),
            start = Offset(1.1f, 1.2f),
            end = Offset(-1.6f, 5.5f)
        )
    )
}

private inline fun DrawScope.facing(right: Boolean, block: DrawScope.() -> Unit) {
    if (right) block() else scale(-1f, 1f, pivot = Offset.Zero) { block() }
}

/**
 * Kade in profile from the chest up. [cy] is the head centre and [unit] is half the head's height.
 * [rim] is the colour of the light catching the edge of his face.
 */
fun DrawScope.drawKadeBust(
    cx: Float,
    cy: Float,
    unit: Float,
    faceRight: Boolean,
    rim: Color,
    degrees: Float = 0f,
    eyesClosed: Boolean = false
) {
    inUnits(cx, cy, unit, degrees) {
        facing(faceRight) {
            val head = profilePath(1f)
            drawPath(
                head,
                Brush.horizontalGradient(
                    listOf(SkinDeep, SkinShade, SkinLit),
                    startX = -0.7f,
                    endX = 0.85f
                )
            )
            drawPath(head, rim.copy(alpha = 0.75f), style = Stroke(0.03f, join = StrokeJoin.Round))
            drawTorso(KadeJacket)
            drawPath(
                polyline(-0.82f, 1.2f, 0.05f, 1.28f, 0.34f, 1.82f, -0.4f, 1.62f, -1.1f, 1.78f, closed = true),
                lerp(KadeJacket, Color.Black, 0.35f)
            )
            drawOval(SkinShade, Offset(-0.2f, -0.2f), Size(0.2f, 0.36f))
            drawProfileEye(eyesClosed)
            drawLine(KadeHair, Offset(0.34f, -0.31f), Offset(0.68f, -0.27f), strokeWidth = 0.05f, cap = StrokeCap.Round)
            drawPath(
                polyline(
                    0.7f, -0.56f, 0.62f, -0.92f, 0.2f, -1.12f, -0.24f, -1.13f, -0.72f, -0.96f,
                    -1.02f, -0.5f, -1.04f, -0.02f, -0.92f, 0.36f, -0.78f, 0.56f, -0.72f, 0.28f,
                    -0.54f, 0.44f, -0.48f, 0.1f, -0.3f, 0.2f, -0.26f, -0.26f, 0.02f, -0.42f,
                    0.14f, -0.6f, 0.34f, -0.48f, 0.48f, -0.66f, closed = true
                ),
                KadeHair
            )
        }
    }
}

/** Mira in profile from the chest up. [tear] from 0 to 1 is how much she is crying. */
fun DrawScope.drawMiraBust(
    cx: Float,
    cy: Float,
    unit: Float,
    faceRight: Boolean,
    rim: Color,
    time: Float,
    degrees: Float = 0f,
    eyesClosed: Boolean = false,
    tear: Float = 0f
) {
    inUnits(cx, cy, unit, degrees) {
        facing(faceRight) {
            val backHair = Path().apply {
                moveTo(0.1f, -1.1f)
                cubicTo(-0.9f, -1.16f, -1.2f, -0.3f, -1.18f, 0.5f)
                cubicTo(-1.18f, 1.4f, -1.4f, 2.2f, -1.6f, 3.1f)
                lineTo(-0.62f, 2.9f)
                cubicTo(-0.46f, 2f, -0.3f, 1.2f, -0.2f, 0.5f)
                close()
            }
            drawPath(backHair, MiraHair)
            val head = profilePath(0.68f)
            drawPath(
                head,
                Brush.horizontalGradient(
                    listOf(SkinDeep, SkinShade, SkinLit),
                    startX = -0.7f,
                    endX = 0.85f
                )
            )
            drawPath(head, rim.copy(alpha = 0.75f), style = Stroke(0.03f, join = StrokeJoin.Round))
            drawTorso(MiraCloak)
            drawProfileEye(eyesClosed)
            drawLine(MiraHair, Offset(0.36f, -0.31f), Offset(0.66f, -0.3f), strokeWidth = 0.035f, cap = StrokeCap.Round)
            drawPath(
                Path().apply {
                    moveTo(0.66f, -0.6f)
                    cubicTo(0.5f, -1.04f, 0f, -1.2f, -0.5f, -1.04f)
                    cubicTo(-1.1f, -0.8f, -1.2f, 0.5f, -1.2f, 2.1f)
                    lineTo(-0.5f, 2.1f)
                    cubicTo(-0.34f, 1.2f, -0.2f, 0.4f, -0.14f, -0.08f)
                    cubicTo(0.06f, -0.34f, 0.4f, -0.44f, 0.66f, -0.6f)
                    close()
                },
                MiraHair
            )
            drawPath(
                Path().apply {
                    moveTo(0.3f, -0.92f)
                    cubicTo(-0.3f, -1.04f, -0.86f, -0.6f, -0.9f, 0.2f)
                },
                rim.copy(alpha = 0.32f),
                style = Stroke(0.03f, cap = StrokeCap.Round)
            )
            if (tear > 0f) {
                val fall = (time * 0.22f) % 1f
                val drop = Offset(0.56f - fall * 0.1f, -0.02f + fall * 0.62f)
                drawCircle(Color(0xFFE4F4FF).copy(alpha = tear * (1f - fall * 0.6f)), 0.032f, drop)
                drawLine(
                    Color(0xFFE4F4FF).copy(alpha = tear * 0.3f),
                    Offset(0.56f, -0.02f),
                    drop,
                    strokeWidth = 0.014f
                )
            }
        }
    }
}

/**
 * Spark: an old patrol skiff, seen from above and behind, nose up. Weathered plating, one wing
 * panel replaced with bare primer, and Mira's scarf tied behind the cockpit.
 * Unit space: half wingspan = 1, nose at -1.3.
 */
fun DrawScope.drawSparkShip(
    cx: Float,
    cy: Float,
    unit: Float,
    time: Float,
    thrust: Float = 1f,
    degrees: Float = 0f
) {
    inUnits(cx, cy, unit, degrees) {
        val flicker = 0.85f + 0.15f * sin(time * 31f) * sin(time * 13f + 1f)
        val flame = 0.58f * flicker * thrust
        softGlow(Offset(0f, 1.12f), 0.48f + 0.16f * thrust, LanternGlow, 0.46f)
        drawPath(
            polyline(-0.13f, 1.0f, 0.13f, 1.0f, 0.05f, 1.06f + flame, 0f, 1.1f + flame, -0.05f, 1.06f + flame, closed = true),
            Brush.verticalGradient(
                listOf(Color(0xFFFFE3AE), Color(0xFFFF9A3C).copy(alpha = 0f)),
                startY = 1f,
                endY = 1.1f + flame
            )
        )

        mirrored {
            drawPath(
                polyline(0.14f, -0.08f, 0.3f, 0.02f, 0.98f, 0.5f, 1f, 0.68f, 0.72f, 0.66f, 0.54f, 0.82f, 0.14f, 0.74f, closed = true),
                Brush.linearGradient(listOf(Bone, BoneDark, Gunmetal), start = Offset(0.1f, 0f), end = Offset(1f, 0.8f))
            )
            drawLine(GunmetalDark.copy(alpha = 0.7f), Offset(0.4f, 0.1f), Offset(0.4f, 0.8f), strokeWidth = 0.012f)
            drawLine(GunmetalDark.copy(alpha = 0.7f), Offset(0.68f, 0.31f), Offset(0.68f, 0.68f), strokeWidth = 0.012f)
            drawLine(Color.White.copy(alpha = 0.3f), Offset(0.3f, 0.02f), Offset(0.98f, 0.5f), strokeWidth = 0.016f)
            drawRoundRect(
                color = GunmetalDark,
                topLeft = Offset(0.555f, -0.02f),
                size = Size(0.05f, 0.44f),
                cornerRadius = CornerRadius(0.015f)
            )
        }

        // The repair: one panel of bare primer, and a burn mark across the other wing.
        drawPath(polyline(0.4f, 0.11f, 0.68f, 0.31f, 0.68f, 0.68f, 0.4f, 0.79f, closed = true), Primer)
        for (y in listOf(0.2f, 0.38f, 0.56f, 0.72f)) {
            drawCircle(GunmetalDark, 0.011f, Offset(0.43f, y))
            drawCircle(GunmetalDark, 0.011f, Offset(0.65f, y.coerceAtLeast(0.34f)))
        }
        drawOval(Color(0xFF1B1718).copy(alpha = 0.55f), Offset(-0.78f, 0.4f), Size(0.3f, 0.16f))
        drawOval(Color(0xFF1B1718).copy(alpha = 0.35f), Offset(-0.86f, 0.36f), Size(0.46f, 0.26f))

        val hull = Path().apply {
            moveTo(0f, -1.3f)
            cubicTo(0.07f, -1.2f, 0.17f, -0.72f, 0.2f, -0.3f)
            lineTo(0.22f, 0.5f)
            lineTo(0.17f, 1.02f)
            lineTo(-0.17f, 1.02f)
            lineTo(-0.22f, 0.5f)
            lineTo(-0.2f, -0.3f)
            cubicTo(-0.17f, -0.72f, -0.07f, -1.2f, 0f, -1.3f)
            close()
        }
        drawPath(hull, Brush.horizontalGradient(listOf(Bone, BoneDark, GunmetalDark), startX = -0.22f, endX = 0.22f))
        drawPath(polyline(0f, -1.3f, 0.09f, -1f, -0.09f, -1f, closed = true), GunmetalDark)
        drawLine(GunmetalDark.copy(alpha = 0.6f), Offset(-0.2f, 0.06f), Offset(0.2f, 0.06f), strokeWidth = 0.014f)
        drawLine(GunmetalDark.copy(alpha = 0.6f), Offset(-0.21f, 0.5f), Offset(0.21f, 0.5f), strokeWidth = 0.014f)
        drawRoundRect(
            color = GunmetalDark,
            topLeft = Offset(-0.13f, 0.6f),
            size = Size(0.26f, 0.42f),
            cornerRadius = CornerRadius(0.04f)
        )
        drawOval(Color(0xFF0D0E12), Offset(-0.1f, 0.9f), Size(0.2f, 0.12f))

        val canopy = Path().apply {
            moveTo(0f, -0.74f)
            cubicTo(0.12f, -0.62f, 0.14f, -0.28f, 0.11f, -0.08f)
            lineTo(-0.11f, -0.08f)
            cubicTo(-0.14f, -0.28f, -0.12f, -0.62f, 0f, -0.74f)
            close()
        }
        drawPath(
            canopy,
            Brush.verticalGradient(listOf(Color(0xFF4F6E7E), Color(0xFF142029)), startY = -0.74f, endY = -0.08f)
        )
        drawCircle(Color(0xFF0B0E12), 0.075f, Offset(0f, -0.26f))
        drawArc(
            color = Color.White.copy(alpha = 0.25f),
            startAngle = 180f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(-0.075f, -0.335f),
            size = Size(0.15f, 0.15f),
            style = Stroke(0.012f)
        )
        drawPath(canopy, GunmetalDark, style = Stroke(0.022f))

        drawRoundRect(
            color = ScarfOrange,
            topLeft = Offset(-0.215f, -0.02f),
            size = Size(0.43f, 0.075f),
            cornerRadius = CornerRadius(0.02f)
        )
        drawScarfRibbon(Offset(0.15f, 0.03f), 0.34f, 1.05f, 0.12f, time, wave = 0.14f)
        drawScarfRibbon(Offset(0.1f, 0.03f), 0.08f, 0.8f, 0.09f, time + 0.6f, wave = 0.1f)

        val beat = 0.35f + 0.65f * ((sin(time * 2.4f) + 1f) / 2f)
        softGlow(Offset(-1f, 0.62f), 0.1f, Color(0xFFFF5A4D), 0.6f * beat)
        drawCircle(Color(0xFFFF5A4D).copy(alpha = beat), 0.018f, Offset(-1f, 0.62f))
        softGlow(Offset(1f, 0.62f), 0.1f, Color(0xFF7FE8C8), 0.6f * (1.2f - beat).coerceIn(0f, 1f))
        drawCircle(Color(0xFF7FE8C8), 0.018f, Offset(1f, 0.62f))
    }
}
