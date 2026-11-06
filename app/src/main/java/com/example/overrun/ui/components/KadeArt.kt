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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import kotlin.math.sin
import kotlin.math.sqrt

val ScarfOrange = Color(0xFFD9722B)
val ScarfDeep = Color(0xFFA84A1C)
val LanternGlow = Color(0xFFFFC56B)

private val SkinLit = Color(0xFFFBE0CC)
private val SkinShade = Color(0xFFE8B99E)
private val SkinDeep = Color(0xFFB98068)
private val KadeHair = Color(0xFF6B4228)
private val KadeHairLight = Color(0xFFA5734C)
private val MiraHair = Color(0xFF8E4426)
private val MiraHairDeep = Color(0xFF5A2A1A)
private val MiraHairLight = Color(0xFFD08A58)
private val KadeJacket = Color(0xFF66745C)
private val MiraCloak = Color(0xFF94809A)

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
    drawPath(
        ribbon,
        Brush.linearGradient(
            listOf(color, ScarfDeep.copy(alpha = color.alpha)),
            start = start,
            end = start + Offset(dirX, dirY)
        )
    )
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

private fun DrawScope.drawProfileEye(closed: Boolean, iris: Color, lash: Color) {
    if (closed) {
        drawPath(
            Path().apply {
                moveTo(0.33f, -0.11f)
                quadraticTo(0.46f, -0.01f, 0.61f, -0.12f)
            },
            lash,
            style = Stroke(0.04f, cap = StrokeCap.Round)
        )
        for (x in listOf(0.4f, 0.47f, 0.54f)) {
            drawLine(lash, Offset(x, -0.055f), Offset(x + 0.03f, -0.005f), strokeWidth = 0.016f, cap = StrokeCap.Round)
        }
        return
    }
    val eye = Path().apply {
        moveTo(0.35f, -0.12f)
        quadraticTo(0.5f, -0.25f, 0.63f, -0.13f)
        quadraticTo(0.5f, -0.03f, 0.35f, -0.12f)
        close()
    }
    drawPath(eye, Color(0xFFFBF6EF))
    clipPath(eye) {
        drawCircle(iris, 0.075f, Offset(0.535f, -0.135f))
        drawCircle(Color(0xFF241812), 0.036f, Offset(0.55f, -0.135f))
        drawCircle(Color.White, 0.016f, Offset(0.525f, -0.16f))
    }
    drawPath(
        Path().apply {
            moveTo(0.34f, -0.115f)
            quadraticTo(0.5f, -0.26f, 0.645f, -0.13f)
        },
        lash,
        style = Stroke(0.034f, cap = StrokeCap.Round)
    )
    drawPath(
        Path().apply {
            moveTo(0.38f, -0.2f)
            quadraticTo(0.5f, -0.29f, 0.6f, -0.22f)
        },
        SkinDeep.copy(alpha = 0.5f),
        style = Stroke(0.012f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawBrow(color: Color, thick: Float) {
    drawPath(
        Path().apply {
            moveTo(0.3f, -0.29f)
            quadraticTo(0.48f, -0.4f, 0.69f, -0.3f)
            quadraticTo(0.48f, -0.4f + thick, 0.3f, -0.29f)
            close()
        },
        color
    )
}

private inline fun DrawScope.facing(right: Boolean, block: DrawScope.() -> Unit) {
    if (right) block() else scale(-1f, 1f, pivot = Offset.Zero) { block() }
}

/** Rotates the head around the base of the neck, leaving the body where it is. */
private inline fun DrawScope.tiltHead(degrees: Float, block: DrawScope.() -> Unit) {
    rotate(degrees, pivot = Offset(-0.4f, 1.15f)) { block() }
}

enum class HandPose { OPEN, GRIP }

/**
 * A sleeved arm from [shoulder] through [elbow] to [wrist], in the current drawing space.
 * Widths taper down the arm; creases gather at the elbow and a cuff closes the sleeve.
 */
fun DrawScope.drawSleeve(
    shoulder: Offset,
    elbow: Offset,
    wrist: Offset,
    width: Float,
    color: Color,
    rim: Color = Color.Transparent
) {
    fun normal(from: Offset, to: Offset): Offset {
        val d = to - from
        val length = sqrt(d.x * d.x + d.y * d.y).coerceAtLeast(0.001f)
        return Offset(-d.y / length, d.x / length)
    }
    val upper = normal(shoulder, elbow)
    val lower = normal(elbow, wrist)
    val bend = (upper + lower) / 2f
    val top = width / 2f
    val mid = width * 0.4f
    val end = width * 0.29f

    // Control points chosen so each edge of the sleeve really passes through the elbow.
    fun control(start: Offset, through: Offset, end: Offset): Offset = through * 2f - (start + end) / 2f
    val sideA = shoulder + upper * top
    val sideB = shoulder - upper * top
    val wristA = wrist + lower * end
    val wristB = wrist - lower * end
    val elbowA = control(sideA, elbow + bend * mid, wristA)
    val elbowB = control(sideB, elbow - bend * mid, wristB)
    val sleeve = Path().apply {
        moveTo(sideA.x, sideA.y)
        quadraticTo(elbowA.x, elbowA.y, wristA.x, wristA.y)
        lineTo(wristB.x, wristB.y)
        quadraticTo(elbowB.x, elbowB.y, sideB.x, sideB.y)
        close()
    }
    val light = lerp(color, Color.White, 0.16f)
    val shade = lerp(color, Color.Black, 0.26f)
    val litFromAbove = bend.y > 0f
    val across = bend * mid * 1.2f
    drawCircle(light, top * 0.98f, shoulder)
    drawPath(
        sleeve,
        Brush.linearGradient(
            listOf(light, color, shade),
            start = if (litFromAbove) elbow - across else elbow + across,
            end = if (litFromAbove) elbow + across else elbow - across
        )
    )
    if (rim.alpha > 0f) {
        drawPath(sleeve, rim.copy(alpha = 0.3f), style = Stroke(width * 0.025f, join = StrokeJoin.Round))
    }

    val crease = lerp(color, Color.Black, 0.42f)
    for (i in -1..1) {
        val along = elbow + (wrist - elbow) * (i * 0.12f)
        val from = along + bend * (mid * 0.72f)
        val to = along + bend * (mid * (0.05f - 0.25f * i))
        drawLine(crease.copy(alpha = 0.7f), from, to, strokeWidth = width * 0.04f, cap = StrokeCap.Round)
    }

    val cuffStart = wrist + (elbow - wrist) * 0.1f
    drawLine(
        lerp(color, Color.Black, 0.4f),
        cuffStart + lower * (end * 1.1f),
        cuffStart - lower * (end * 1.1f),
        strokeWidth = width * 0.22f
    )
}

/** A hand reaching along [degrees] from [wrist]. [size] is about half its length. */
fun DrawScope.drawHand(wrist: Offset, degrees: Float, size: Float, pose: HandPose, flip: Boolean = false) {
    inUnits(wrist.x, wrist.y, size, degrees) {
        scale(1f, if (flip) -1f else 1f, pivot = Offset.Zero) {
            val outline = Color(0xFFC08A6E)
            fun finger(points: List<Offset>, width: Float) {
                val path = Path().apply {
                    moveTo(points[0].x, points[0].y)
                    points.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(path, outline, style = Stroke(width + 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(path, SkinLit, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            finger(listOf(Offset(0.26f, 0.3f), Offset(0.62f, 0.56f), Offset(0.98f, 0.6f)), 0.22f)

            val knuckles = listOf(-0.34f, -0.12f, 0.1f, 0.3f)
            val lengths = listOf(0.72f, 0.84f, 0.78f, 0.6f)
            val spread = listOf(-0.16f, -0.05f, 0.05f, 0.16f)
            for (i in 3 downTo 0) {
                val base = Offset(0.92f, knuckles[i])
                if (pose == HandPose.OPEN) {
                    val tip = base + Offset(lengths[i], lengths[i] * spread[i] * 1.8f)
                    finger(listOf(base, (base + tip) / 2f + Offset(0f, 0.02f), tip), 0.19f)
                } else {
                    val knuckle = base + Offset(lengths[i] * 0.5f, spread[i] * 0.4f)
                    val tip = knuckle + Offset(-0.1f, 0.34f)
                    finger(listOf(base, knuckle, tip), 0.2f)
                }
            }

            val palm = Path().apply {
                moveTo(-0.08f, -0.26f)
                quadraticTo(0.5f, -0.48f, 1f, -0.44f)
                quadraticTo(1.1f, 0f, 0.98f, 0.4f)
                quadraticTo(0.5f, 0.5f, -0.08f, 0.26f)
                close()
            }
            drawPath(
                palm,
                Brush.linearGradient(listOf(SkinLit, SkinShade), start = Offset(0f, -0.4f), end = Offset(0.4f, 0.5f))
            )
            drawPath(palm, outline, style = Stroke(0.05f, join = StrokeJoin.Round))
            for (y in listOf(-0.23f, -0.01f, 0.2f)) {
                drawLine(outline.copy(alpha = 0.55f), Offset(0.74f, y), Offset(1.02f, y), strokeWidth = 0.03f, cap = StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.drawFaceDetail(lip: Color) {
    drawPath(
        Path().apply {
            moveTo(0.74f, 0.42f)
            quadraticTo(0.66f, 0.43f, 0.58f, 0.39f)
        },
        lip,
        style = Stroke(0.026f, cap = StrokeCap.Round)
    )
    drawOval(lip.copy(alpha = 0.3f), Offset(0.6f, 0.3f), Size(0.17f, 0.1f))
    drawOval(lip.copy(alpha = 0.3f), Offset(0.6f, 0.45f), Size(0.15f, 0.09f))
    drawCircle(SkinDeep.copy(alpha = 0.7f), 0.02f, Offset(0.78f, 0.21f))
    drawOval(Color(0xFFF08A7A).copy(alpha = 0.2f), Offset(0.16f, 0.1f), Size(0.42f, 0.28f))
    drawPath(
        Path().apply {
            moveTo(-0.06f, 0.74f)
            cubicTo(0.1f, 0.88f, 0.26f, 0.96f, 0.46f, 0.97f)
            lineTo(0.3f, 1.26f)
            lineTo(-0.08f, 1.2f)
            close()
        },
        SkinDeep.copy(alpha = 0.3f)
    )
}

private fun DrawScope.drawHairStrands(color: Color, vararg strands: Float) {
    var i = 0
    while (i < strands.size) {
        drawPath(
            Path().apply {
                moveTo(strands[i], strands[i + 1])
                quadraticTo(strands[i + 2], strands[i + 3], strands[i + 4], strands[i + 5])
            },
            color,
            style = Stroke(0.022f, cap = StrokeCap.Round)
        )
        i += 6
    }
}

private fun DrawScope.drawKadeJacket(rim: Color) {
    val body = Path().apply {
        moveTo(-0.62f, 1.08f)
        cubicTo(-0.95f, 1.25f, -1.4f, 1.5f, -1.5f, 2.2f)
        cubicTo(-1.62f, 3f, -1.42f, 3.9f, -1.4f, 4.6f)
        lineTo(-1.5f, 8f)
        lineTo(0.95f, 8f)
        lineTo(0.85f, 4.6f)
        cubicTo(1f, 3.7f, 1.12f, 3f, 0.95f, 2.4f)
        cubicTo(0.82f, 1.9f, 0.42f, 1.62f, 0.05f, 1.42f)
        close()
    }
    drawPath(
        body,
        Brush.linearGradient(
            listOf(lerp(KadeJacket, Color.White, 0.2f), KadeJacket, lerp(KadeJacket, Color.Black, 0.28f)),
            start = Offset(1f, 1.6f),
            end = Offset(-1.5f, 6f)
        )
    )
    drawPath(body, rim.copy(alpha = 0.16f), style = Stroke(0.03f, join = StrokeJoin.Round))

    val seam = lerp(KadeJacket, Color.Black, 0.4f)
    drawPath(
        Path().apply {
            moveTo(0.3f, 1.72f)
            cubicTo(0.66f, 2.4f, 0.66f, 3.4f, 0.54f, 8f)
        },
        seam,
        style = Stroke(0.05f)
    )
    drawPath(
        Path().apply {
            moveTo(0.34f, 1.76f)
            cubicTo(0.7f, 2.4f, 0.7f, 3.4f, 0.58f, 8f)
        },
        Color(0xFFB8A888).copy(alpha = 0.5f),
        style = Stroke(0.016f)
    )
    drawRoundRect(
        color = lerp(KadeJacket, Color.Black, 0.28f),
        topLeft = Offset(-0.02f, 2.82f),
        size = Size(0.58f, 0.62f),
        cornerRadius = CornerRadius(0.06f)
    )
    drawPath(polyline(-0.06f, 2.78f, 0.6f, 2.78f, 0.56f, 3.02f, 0.27f, 3.1f, -0.02f, 3.02f, closed = true), lerp(KadeJacket, Color.White, 0.08f))
    drawCircle(Color(0xFFB8A888), 0.03f, Offset(0.27f, 2.96f))

    val shoulder = Offset(-0.48f, 2.2f)
    drawSleeve(shoulder, Offset(-0.76f, 4.2f), Offset(-0.34f, 6.1f), 1.16f, KadeJacket, rim)
    drawArc(seam, 200f, 150f, false, Offset(-1.06f, 1.62f), Size(1.16f, 1.16f), style = Stroke(0.03f))
    drawCircle(Color(0xFF8A4A2C), 0.2f, Offset(-0.52f, 2.86f))
    drawCircle(LanternGlow.copy(alpha = 0.85f), 0.2f, Offset(-0.52f, 2.86f), style = Stroke(0.03f))
    drawOval(LanternGlow, Offset(-0.58f, 2.76f), Size(0.12f, 0.2f))

    val collar = Path().apply {
        moveTo(-0.84f, 1.02f)
        quadraticTo(-0.36f, 1.24f, 0.02f, 1.14f)
        lineTo(0.34f, 1.78f)
        quadraticTo(-0.3f, 1.46f, -1.08f, 1.74f)
        close()
    }
    drawPath(collar, Brush.verticalGradient(listOf(Color(0xFFD8C6A4), Color(0xFFA8926E)), startY = 1f, endY = 1.8f))
    drawPath(collar, Color(0xFF8A7656), style = Stroke(0.03f, join = StrokeJoin.Round))
}

private fun DrawScope.drawKadeScarf(alpha: Float, time: Float) {
    if (alpha <= 0f) return
    val base = ScarfOrange.copy(alpha = alpha)
    val deep = ScarfDeep.copy(alpha = alpha)
    val back = Path().apply {
        moveTo(-0.92f, 1.0f)
        quadraticTo(-0.3f, 1.3f, 0.2f, 1.16f)
        lineTo(0.42f, 1.72f)
        quadraticTo(-0.3f, 1.86f, -1.02f, 1.5f)
        close()
    }
    drawPath(back, Brush.verticalGradient(listOf(base, deep), startY = 1f, endY = 1.86f))
    val front = Path().apply {
        moveTo(-0.84f, 1.38f)
        quadraticTo(-0.26f, 1.62f, 0.34f, 1.46f)
        lineTo(0.5f, 1.86f)
        quadraticTo(-0.2f, 2.08f, -0.9f, 1.74f)
        close()
    }
    drawPath(front, Brush.verticalGradient(listOf(base, deep), startY = 1.38f, endY = 2.08f))
    drawPath(
        Path().apply {
            moveTo(-0.7f, 1.56f)
            quadraticTo(-0.2f, 1.76f, 0.34f, 1.64f)
        },
        Color(0xFF7A3414).copy(alpha = 0.6f * alpha),
        style = Stroke(0.03f, cap = StrokeCap.Round)
    )
    drawScarfRibbon(Offset(0.34f, 1.8f), 0.16f, 2.5f, 0.5f, time * 0.25f, color = base, wave = 0.08f)
    drawOval(deep, Offset(0.1f, 1.62f), Size(0.46f, 0.38f))
    drawOval(base, Offset(0.15f, 1.64f), Size(0.34f, 0.27f))
}

private fun DrawScope.drawMiraCoat(rim: Color) {
    val hood = Path().apply {
        moveTo(-0.5f, 0.98f)
        cubicTo(-1.3f, 1.05f, -1.56f, 1.7f, -1.3f, 2.36f)
        cubicTo(-0.9f, 2.1f, -0.5f, 1.7f, -0.2f, 1.42f)
        close()
    }
    val body = Path().apply {
        moveTo(-0.62f, 1.08f)
        cubicTo(-0.9f, 1.3f, -1.22f, 1.5f, -1.3f, 2.1f)
        cubicTo(-1.38f, 2.9f, -1f, 3.8f, -0.95f, 4.4f)
        cubicTo(-0.95f, 5f, -1.4f, 5.7f, -1.5f, 8f)
        lineTo(1f, 8f)
        cubicTo(0.86f, 5.8f, 0.52f, 5.1f, 0.55f, 4.4f)
        cubicTo(0.6f, 3.7f, 1f, 3.2f, 0.92f, 2.6f)
        cubicTo(0.84f, 2f, 0.4f, 1.7f, 0.05f, 1.42f)
        close()
    }
    drawPath(
        body,
        Brush.linearGradient(
            listOf(lerp(MiraCloak, Color.White, 0.24f), MiraCloak, lerp(MiraCloak, Color.Black, 0.26f)),
            start = Offset(1f, 1.8f),
            end = Offset(-1.4f, 6f)
        )
    )
    drawPath(body, rim.copy(alpha = 0.16f), style = Stroke(0.03f, join = StrokeJoin.Round))
    drawPath(hood, Brush.verticalGradient(listOf(lerp(MiraCloak, Color.Black, 0.14f), lerp(MiraCloak, Color.Black, 0.34f)), startY = 1f, endY = 2.3f))

    val seam = lerp(MiraCloak, Color.Black, 0.36f)
    drawPath(
        polyline(0.04f, 1.42f, 0.5f, 2.3f, 0.36f, 2.5f, 0.12f, 2.1f, -0.3f, 1.5f, closed = true),
        lerp(MiraCloak, Color.White, 0.14f)
    )
    drawPath(
        Path().apply {
            moveTo(0.42f, 2.4f)
            cubicTo(0.46f, 3.2f, 0.42f, 3.9f, 0.34f, 8f)
        },
        seam,
        style = Stroke(0.03f)
    )
    for (y in listOf(2.9f, 3.4f, 3.9f)) drawCircle(Color(0xFFCDB98E), 0.045f, Offset(0.3f, y))
    drawPath(
        polyline(-1.02f, 4.24f, 0.6f, 4.24f, 0.58f, 4.52f, -1f, 4.52f, closed = true),
        Color(0xFF5A4238)
    )
    drawRoundRect(
        color = Color(0xFFCDB98E),
        topLeft = Offset(0.14f, 4.2f),
        size = Size(0.3f, 0.36f),
        cornerRadius = CornerRadius(0.05f),
        style = Stroke(0.045f)
    )
}

/**
 * Kade from the waist up, in profile. [cy] is the head centre and [unit] is half the head's
 * height. [rim] is the light catching his edge; [scarf] from 0 to 1 fades in Mira's scarf.
 */
fun DrawScope.drawKadeBust(
    cx: Float,
    cy: Float,
    unit: Float,
    faceRight: Boolean,
    rim: Color,
    time: Float,
    headDegrees: Float = 0f,
    eyesClosed: Boolean = false,
    scarf: Float = 0f
) {
    inUnits(cx, cy, unit) {
        facing(faceRight) {
            tiltHead(headDegrees) {
                val head = profilePath(1f)
                drawPath(
                    head,
                    Brush.horizontalGradient(listOf(SkinShade, SkinLit, SkinLit), startX = -0.7f, endX = 0.5f)
                )
                drawPath(head, rim.copy(alpha = 0.4f), style = Stroke(0.022f, join = StrokeJoin.Round))
                drawFaceDetail(Color(0xFFB8705E))
                drawProfileEye(eyesClosed, iris = Color(0xFF4F7FA0), lash = Color(0xFF4A2E20))
                drawBrow(KadeHair, 0.09f)
                drawOval(SkinShade, Offset(-0.2f, -0.18f), Size(0.2f, 0.36f))
                drawArc(SkinDeep, 300f, 200f, false, Offset(-0.17f, -0.12f), Size(0.13f, 0.24f), style = Stroke(0.022f))
                drawPath(
                    Path().apply {
                        moveTo(0.7f, -0.52f)
                        cubicTo(0.72f, -0.86f, 0.46f, -1.16f, 0.06f, -1.18f)
                        cubicTo(-0.5f, -1.22f, -1f, -0.86f, -1.06f, -0.34f)
                        cubicTo(-1.1f, 0f, -1f, 0.34f, -0.8f, 0.58f)
                        quadraticTo(-0.72f, 0.4f, -0.7f, 0.26f)
                        quadraticTo(-0.6f, 0.4f, -0.5f, 0.42f)
                        quadraticTo(-0.5f, 0.2f, -0.38f, 0.06f)
                        quadraticTo(-0.3f, 0.14f, -0.22f, 0.12f)
                        quadraticTo(-0.3f, -0.12f, -0.16f, -0.3f)
                        quadraticTo(0.04f, -0.3f, 0.14f, -0.46f)
                        quadraticTo(0.3f, -0.38f, 0.42f, -0.5f)
                        quadraticTo(0.56f, -0.42f, 0.7f, -0.52f)
                        close()
                    },
                    Brush.linearGradient(
                        listOf(KadeHairLight, KadeHair, lerp(KadeHair, Color.Black, 0.2f)),
                        start = Offset(0.5f, -1.1f),
                        end = Offset(-0.9f, 0.4f)
                    )
                )
                drawHairStrands(
                    KadeHairLight,
                    0.4f, -0.94f, 0f, -0.94f, -0.5f, -0.5f,
                    0.1f, -1.04f, -0.44f, -0.96f, -0.84f, -0.24f,
                    0.54f, -0.74f, 0.2f, -0.76f, -0.1f, -0.56f,
                    -0.2f, -0.72f, -0.56f, -0.5f, -0.66f, 0.1f
                )
            }
            drawKadeJacket(rim)
            drawKadeScarf(scarf, time)
        }
    }
}

/** Mira from the waist up, in profile. [tear] from 0 to 1 is how much she is crying. */
fun DrawScope.drawMiraBust(
    cx: Float,
    cy: Float,
    unit: Float,
    faceRight: Boolean,
    rim: Color,
    time: Float,
    headDegrees: Float = 0f,
    eyesClosed: Boolean = false,
    tear: Float = 0f
) {
    inUnits(cx, cy, unit) {
        facing(faceRight) {
            tiltHead(headDegrees) {
                val backHair = Path().apply {
                    moveTo(0.1f, -1.1f)
                    cubicTo(-0.9f, -1.16f, -1.2f, -0.3f, -1.18f, 0.5f)
                    cubicTo(-1.18f, 1.4f, -1.4f, 2.2f, -1.6f, 3.1f)
                    lineTo(-0.62f, 2.9f)
                    cubicTo(-0.46f, 2f, -0.3f, 1.2f, -0.2f, 0.5f)
                    close()
                }
                drawPath(backHair, MiraHairDeep)
                val head = profilePath(0.68f)
                drawPath(
                    head,
                    Brush.horizontalGradient(listOf(SkinShade, SkinLit, SkinLit), startX = -0.7f, endX = 0.5f)
                )
                drawPath(head, rim.copy(alpha = 0.4f), style = Stroke(0.022f, join = StrokeJoin.Round))
                drawFaceDetail(Color(0xFFD0625C))
                drawProfileEye(eyesClosed, iris = Color(0xFF5C8A62), lash = Color(0xFF4A2418))
                drawBrow(MiraHair, 0.06f)
            }
            drawMiraCoat(rim)
            tiltHead(headDegrees) {
                drawPath(
                    Path().apply {
                        moveTo(0.66f, -0.6f)
                        cubicTo(0.5f, -1.04f, 0f, -1.2f, -0.5f, -1.04f)
                        cubicTo(-1.1f, -0.8f, -1.2f, 0.5f, -1.26f, 2.5f)
                        lineTo(-0.5f, 2.3f)
                        cubicTo(-0.34f, 1.2f, -0.2f, 0.4f, -0.14f, -0.08f)
                        cubicTo(0.06f, -0.34f, 0.4f, -0.44f, 0.66f, -0.6f)
                        close()
                    },
                    Brush.verticalGradient(listOf(MiraHair, MiraHairDeep), startY = -1.1f, endY = 2.5f)
                )
                drawHairStrands(
                    MiraHairLight,
                    0.3f, -0.92f, -0.6f, -0.9f, -0.92f, 0.3f,
                    0.1f, -0.74f, -0.5f, -0.5f, -0.72f, 0.9f,
                    -0.24f, 0.1f, -0.5f, 0.9f, -0.72f, 1.9f,
                    -0.96f, 0.5f, -1.04f, 1.2f, -1.08f, 2.1f
                )
                drawCircle(LanternGlow, 0.04f, Offset(-0.08f, 0.26f))
                if (tear > 0f) {
                    val fall = (time * 0.22f) % 1f
                    val drop = Offset(0.56f - fall * 0.1f, -0.02f + fall * 0.62f)
                    drawCircle(Color(0xFFE4F4FF).copy(alpha = tear * (1f - fall * 0.6f)), 0.032f, drop)
                    drawLine(Color(0xFFE4F4FF).copy(alpha = tear * 0.3f), Offset(0.56f, -0.02f), drop, strokeWidth = 0.014f)
                }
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
