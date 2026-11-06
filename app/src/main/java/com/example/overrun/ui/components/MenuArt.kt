package com.example.overrun.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.cos
import kotlin.math.sin

private val Hull = Color(0xFFE8F5FF)
private val HullMid = Color(0xFFB8D4EA)
private val HullShade = Color(0xFF5F81A8)
private val Steel = Color(0xFF2E4C7A)
private val SteelDark = Color(0xFF16243F)
private val Thrust = Color(0xFF57D8FF)
private val Amber = Color(0xFFFF9800)

data class MonsterPalette(val light: Color, val mid: Color, val dark: Color, val eye: Color)

val BroodPalette = MonsterPalette(
    light = Color(0xFFB04FD0),
    mid = Color(0xFF5A1480),
    dark = Color(0xFF1B0326),
    eye = Color(0xFFFF3D57)
)
val StingerPalette = MonsterPalette(
    light = Color(0xFF3FD8C4),
    mid = Color(0xFF0B6F73),
    dark = Color(0xFF04242E),
    eye = Color(0xFFFFD54F)
)

/** Draws [block] at reduced opacity as one flattened layer. */
inline fun DrawScope.withLayerAlpha(alpha: Float, block: DrawScope.() -> Unit) {
    if (alpha <= 0.003f) return
    if (alpha >= 0.997f) {
        block()
        return
    }
    drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(Offset.Zero, size), Paint().apply { this.alpha = alpha })
        block()
        canvas.restore()
    }
}

/** Runs [block] in a space centred on ([cx], [cy]) where one unit equals [unit] pixels. */
private inline fun DrawScope.inUnits(
    cx: Float,
    cy: Float,
    unit: Float,
    degrees: Float = 0f,
    block: DrawScope.() -> Unit
) {
    withTransform({
        translate(cx, cy)
        rotate(degrees, pivot = Offset.Zero)
        scale(unit, unit, pivot = Offset.Zero)
    }, block)
}

private inline fun DrawScope.mirrored(block: DrawScope.() -> Unit) {
    block()
    scale(-1f, 1f, pivot = Offset.Zero) { block() }
}

fun DrawScope.softGlow(center: Offset, radius: Float, color: Color, alpha: Float) {
    if (radius <= 0f) return
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

private fun polyline(vararg points: Float, closed: Boolean = false): Path = Path().apply {
    moveTo(points[0], points[1])
    var i = 2
    while (i < points.size) {
        lineTo(points[i], points[i + 1])
        i += 2
    }
    if (closed) close()
}

// ---------------------------------------------------------------------------------------------
// Hero ship: nose up, flying into the swarm. Unit space: half wingspan = 1.
// ---------------------------------------------------------------------------------------------

fun DrawScope.drawHeroShip(cx: Float, cy: Float, unit: Float, time: Float, thrust: Float, degrees: Float) {
    inUnits(cx, cy, unit, degrees) {
        val flicker = 0.85f + 0.15f * sin(time * 31f) * sin(time * 13f + 1f)
        mirrored {
            val flameLength = (0.62f * flicker) * thrust
            softGlow(Offset(0.34f, 1.08f), 0.42f + 0.14f * thrust, Thrust, 0.42f)
            drawPath(
                polyline(
                    0.25f, 0.98f, 0.43f, 0.98f, 0.36f, 1f + flameLength * 0.7f,
                    0.34f, 1f + flameLength, 0.32f, 1f + flameLength * 0.7f, closed = true
                ),
                Brush.verticalGradient(
                    listOf(Thrust.copy(alpha = 0.9f), Thrust.copy(alpha = 0f)),
                    startY = 0.98f,
                    endY = 1f + flameLength
                )
            )
            drawPath(
                polyline(0.29f, 0.98f, 0.39f, 0.98f, 0.34f, 1f + flameLength * 0.6f, closed = true),
                Color.White.copy(alpha = 0.92f)
            )

            val wing = polyline(
                0.14f, -0.18f, 0.42f, 0.14f, 1.02f, 0.66f, 1.02f, 0.86f,
                0.62f, 0.74f, 0.44f, 0.9f, 0.14f, 0.8f, closed = true
            )
            drawPath(
                wing,
                Brush.linearGradient(
                    listOf(Color(0xFF7D9CC2), Steel, Color(0xFF1B2D4E)),
                    start = Offset(0.1f, -0.1f),
                    end = Offset(1f, 0.9f)
                )
            )
            drawPath(
                polyline(0.70f, 0.40f, 0.84f, 0.52f, 0.84f, 0.79f, 0.70f, 0.75f, closed = true),
                Amber
            )
            drawLine(
                Color(0xFFCFE8FF),
                Offset(0.42f, 0.14f),
                Offset(1.02f, 0.66f),
                strokeWidth = 0.022f,
                cap = StrokeCap.Round
            )
            drawLine(
                SteelDark.copy(alpha = 0.7f),
                Offset(0.46f, 0.32f),
                Offset(0.46f, 0.86f),
                strokeWidth = 0.014f
            )

            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(HullMid, HullShade),
                    startX = 0.96f,
                    endX = 1.04f
                ),
                topLeft = Offset(0.96f, 0.42f),
                size = Size(0.08f, 0.46f),
                cornerRadius = CornerRadius(0.03f)
            )
            drawRect(Amber, Offset(0.96f, 0.46f), Size(0.08f, 0.05f))

            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(HullShade, Steel, SteelDark),
                    startX = 0.24f,
                    endX = 0.44f
                ),
                topLeft = Offset(0.24f, 0.36f),
                size = Size(0.20f, 0.62f),
                cornerRadius = CornerRadius(0.08f)
            )
            drawRoundRect(
                color = Color(0xFF0B1324),
                topLeft = Offset(0.27f, 0.93f),
                size = Size(0.14f, 0.07f),
                cornerRadius = CornerRadius(0.02f)
            )
        }

        val fuselage = Path().apply {
            moveTo(0f, -1.3f)
            cubicTo(0.10f, -1.05f, 0.20f, -0.55f, 0.22f, -0.10f)
            lineTo(0.20f, 0.72f)
            quadraticTo(0.16f, 0.98f, 0f, 1.0f)
            quadraticTo(-0.16f, 0.98f, -0.20f, 0.72f)
            lineTo(-0.22f, -0.10f)
            cubicTo(-0.20f, -0.55f, -0.10f, -1.05f, 0f, -1.3f)
            close()
        }
        drawPath(
            fuselage,
            Brush.horizontalGradient(listOf(Hull, HullMid, HullShade), startX = -0.22f, endX = 0.22f)
        )
        drawLine(
            HullShade.copy(alpha = 0.6f),
            Offset(0f, -0.04f),
            Offset(0f, 0.92f),
            strokeWidth = 0.014f
        )
        for (y in listOf(0.16f, 0.30f)) {
            drawPath(
                polyline(-0.16f, y + 0.10f, 0f, y, 0.16f, y + 0.10f),
                Amber,
                style = Stroke(width = 0.05f, join = StrokeJoin.Miter)
            )
        }

        val canopy = Path().apply {
            moveTo(0f, -0.80f)
            cubicTo(0.13f, -0.62f, 0.14f, -0.32f, 0.10f, -0.16f)
            quadraticTo(0f, -0.08f, -0.10f, -0.16f)
            cubicTo(-0.14f, -0.32f, -0.13f, -0.62f, 0f, -0.80f)
            close()
        }
        drawPath(
            canopy,
            Brush.linearGradient(
                listOf(Color(0xFFD6F4FF), Color(0xFF2A8BB8), Color(0xFF0C3A5E)),
                start = Offset(-0.12f, -0.75f),
                end = Offset(0.12f, -0.12f)
            )
        )
        drawPath(canopy, SteelDark, style = Stroke(width = 0.022f))
        drawLine(
            Color.White.copy(alpha = 0.7f),
            Offset(-0.05f, -0.60f),
            Offset(-0.065f, -0.34f),
            strokeWidth = 0.028f,
            cap = StrokeCap.Round
        )

        val blink = 0.35f + 0.65f * ((sin(time * 3f) + 1f) / 2f)
        softGlow(Offset(-1.02f, 0.78f), 0.13f, Color(0xFFFF4D6D), 0.8f * blink)
        drawCircle(Color(0xFFFF4D6D).copy(alpha = blink), 0.028f, Offset(-1.02f, 0.78f))
        softGlow(Offset(1.02f, 0.78f), 0.13f, Color(0xFF6FFFE0), 0.8f * (1.2f - blink).coerceIn(0f, 1f))
        drawCircle(Color(0xFF6FFFE0), 0.028f, Offset(1.02f, 0.78f))
    }
}

// ---------------------------------------------------------------------------------------------
// Monsters: both face down, toward the ship. Unit space: body radius ~ 1.
// ---------------------------------------------------------------------------------------------

fun DrawScope.drawBroodMonster(
    cx: Float,
    cy: Float,
    unit: Float,
    time: Float,
    palette: MonsterPalette,
    degrees: Float = 0f
) {
    inUnits(cx, cy, unit, degrees) {
        softGlow(Offset(0f, -0.1f), 1.7f, palette.light, 0.16f)
        val flap = sin(time * 9f) * 7f
        val legShift = sin(time * 2.2f) * 0.05f
        val legStroke = Stroke(width = 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        mirrored {
            rotate(flap, pivot = Offset(0.25f, -0.2f)) {
                val wing = Path().apply {
                    moveTo(0.25f, -0.28f)
                    quadraticTo(1.2f, -1.1f, 1.42f, -0.42f)
                    quadraticTo(0.95f, -0.24f, 0.25f, 0.08f)
                    close()
                }
                drawPath(wing, palette.light.copy(alpha = 0.24f))
                drawPath(wing, palette.light.copy(alpha = 0.5f), style = Stroke(width = 0.022f))
                drawLine(
                    palette.light.copy(alpha = 0.4f),
                    Offset(0.28f, -0.18f),
                    Offset(1.2f, -0.56f),
                    strokeWidth = 0.016f
                )
            }
            drawPath(
                polyline(0.38f, 0.02f, 0.96f, 0.12f + legShift, 1.1f, 0.6f + legShift),
                palette.mid,
                style = legStroke
            )
            drawPath(
                polyline(0.34f, 0.34f, 0.84f, 0.58f - legShift, 0.80f, 1.02f - legShift),
                palette.mid,
                style = legStroke
            )
            val mandible = Path().apply {
                moveTo(0.16f, 0.64f)
                quadraticTo(0.46f, 0.96f, 0.10f, 1.22f)
                quadraticTo(0.24f, 0.96f, 0.04f, 0.72f)
                close()
            }
            drawPath(mandible, Color(0xFFE6D5F0))
        }

        val abdomen = Path().apply {
            moveTo(0f, -1.12f)
            quadraticTo(0.62f, -0.92f, 0.58f, -0.22f)
            quadraticTo(0.54f, 0.18f, 0f, 0.26f)
            quadraticTo(-0.54f, 0.18f, -0.58f, -0.22f)
            quadraticTo(-0.62f, -0.92f, 0f, -1.12f)
            close()
        }
        drawPath(
            abdomen,
            Brush.verticalGradient(
                listOf(palette.light, palette.mid, palette.dark),
                startY = -1.12f,
                endY = 0.3f
            )
        )
        for (i in 0..2) {
            val y = -0.74f + i * 0.28f
            drawPath(
                Path().apply {
                    moveTo(-0.48f, y)
                    quadraticTo(0f, y + 0.16f, 0.48f, y)
                },
                palette.dark.copy(alpha = 0.7f),
                style = Stroke(width = 0.035f, cap = StrokeCap.Round)
            )
        }
        val pulse = 0.5f + 0.5f * sin(time * 2.4f)
        softGlow(Offset(0f, -0.44f), 0.34f, palette.eye, 0.26f + 0.3f * pulse)

        drawOval(
            brush = Brush.verticalGradient(
                listOf(palette.mid, palette.dark),
                startY = 0.06f,
                endY = 0.82f
            ),
            topLeft = Offset(-0.44f, 0.06f),
            size = Size(0.88f, 0.76f)
        )
        drawArc(
            color = palette.light.copy(alpha = 0.7f),
            startAngle = 205f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(-0.40f, 0.10f),
            size = Size(0.80f, 0.68f),
            style = Stroke(width = 0.028f, cap = StrokeCap.Round)
        )

        mirrored {
            softGlow(Offset(0.19f, 0.40f), 0.22f, palette.eye, 0.6f)
            drawOval(palette.eye, Offset(0.09f, 0.33f), Size(0.20f, 0.13f))
            drawCircle(Color.White.copy(alpha = 0.85f), 0.024f, Offset(0.15f, 0.365f))
            drawCircle(palette.eye, 0.04f, Offset(0.08f, 0.57f))
        }
    }
}

fun DrawScope.drawStingerMonster(
    cx: Float,
    cy: Float,
    unit: Float,
    time: Float,
    palette: MonsterPalette,
    degrees: Float = 0f
) {
    inUnits(cx, cy, unit, degrees) {
        softGlow(Offset(0f, -0.1f), 1.5f, palette.light, 0.14f)
        val tail = sin(time * 3.2f) * 0.08f
        val body = Path().apply {
            moveTo(0f, 1.15f)
            lineTo(0.40f, 0.20f)
            lineTo(1.02f, -0.34f + tail)
            lineTo(0.42f, -0.20f)
            lineTo(0.18f, -1.0f)
            lineTo(0f, -0.58f)
            lineTo(-0.18f, -1.0f)
            lineTo(-0.42f, -0.20f)
            lineTo(-1.02f, -0.34f + tail)
            lineTo(-0.40f, 0.20f)
            close()
        }
        drawPath(
            body,
            Brush.verticalGradient(
                listOf(palette.dark, palette.mid, palette.light),
                startY = -1f,
                endY = 1.15f
            )
        )
        drawPath(body, palette.light.copy(alpha = 0.55f), style = Stroke(width = 0.03f, join = StrokeJoin.Round))
        drawPath(
            polyline(0f, -0.34f, 0.17f, 0.04f, 0f, 0.62f, -0.17f, 0.04f, closed = true),
            palette.dark
        )
        val pulse = 0.5f + 0.5f * sin(time * 4f)
        softGlow(Offset(0f, 0.12f), 0.42f, palette.eye, 0.4f + 0.3f * pulse)
        drawCircle(palette.eye, 0.09f, Offset(0f, 0.12f))
        drawCircle(Color.White.copy(alpha = 0.85f), 0.03f, Offset(-0.03f, 0.09f))
    }
}

// ---------------------------------------------------------------------------------------------
// Planet horizon
// ---------------------------------------------------------------------------------------------

fun DrawScope.drawMenuPlanet(center: Offset, radius: Float, time: Float) {
    if (radius <= 0f) return
    val atmosphereRadius = radius * 1.14f
    val edge = radius / atmosphereRadius
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color.Transparent,
            (edge - 0.01f) to Color(0xFF3FC6FF).copy(alpha = 0.55f),
            (edge + 0.035f) to Color(0xFF6A4DFF).copy(alpha = 0.20f),
            1f to Color.Transparent,
            center = center,
            radius = atmosphereRadius
        ),
        radius = atmosphereRadius,
        center = center
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF4A3BB0), Color(0xFF1C1A60), Color(0xFF080922)),
            center = Offset(center.x - radius * 0.2f, center.y - radius * 1.05f),
            radius = radius * 1.05f
        ),
        radius = radius,
        center = center
    )

    val disc = Path().apply {
        addOval(Rect(center, radius))
    }
    clipPath(disc) {
        for (i in 0..4) {
            val y = center.y - radius * (0.985f - i * 0.045f)
            val drift = sin(time * 0.05f + i * 1.7f) * radius * 0.05f
            drawOval(
                color = Color(0xFF8C7BFF).copy(alpha = 0.075f - i * 0.009f),
                topLeft = Offset(center.x - radius * 0.9f + drift, y),
                size = Size(radius * 1.8f, radius * (0.016f + i * 0.007f))
            )
        }
    }
    drawCircle(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFD8F6FF), Color(0xFF3FC6FF).copy(alpha = 0.3f), Color.Transparent),
            startY = center.y - radius,
            endY = center.y - radius * 0.82f
        ),
        radius = radius,
        center = center,
        style = Stroke(width = radius * 0.0042f)
    )

    val sunAngle = Math.toRadians(-105.0)
    val sun = Offset(
        center.x + cos(sunAngle).toFloat() * radius,
        center.y + sin(sunAngle).toFloat() * radius
    )
    val breathe = 0.9f + 0.1f * sin(time * 0.7f)
    softGlow(sun, radius * 0.34f, Color(0xFF7FDBFF), 0.30f * breathe)
    softGlow(sun, radius * 0.11f, Color(0xFFFFE2B8), 0.75f * breathe)
    softGlow(sun, radius * 0.035f, Color.White, 0.95f)
}

fun DrawScope.drawMenuMoon(center: Offset, radius: Float) {
    softGlow(center, radius * 2.2f, Color(0xFF9FB8FF), 0.10f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFAFC0E8), Color(0xFF4A5C8E), Color(0xFF141B3A)),
            center = Offset(center.x - radius * 0.45f, center.y + radius * 0.5f),
            radius = radius * 1.9f
        ),
        radius = radius,
        center = center
    )
    drawCircle(Color(0xFF141B3A).copy(alpha = 0.35f), radius * 0.22f, Offset(center.x - radius * 0.25f, center.y + radius * 0.1f))
    drawCircle(Color(0xFF141B3A).copy(alpha = 0.30f), radius * 0.13f, Offset(center.x + radius * 0.2f, center.y + radius * 0.48f))
}

// ---------------------------------------------------------------------------------------------
// OVERRUN logotype: drawn from strokes so it needs no bundled font and can animate per letter.
// ---------------------------------------------------------------------------------------------

// O V E R R U N, as glyph ids for [logoGlyph].
private val LOGO_WORD = intArrayOf(0, 1, 2, 3, 3, 4, 5)
private val LOGO_LETTERS = LOGO_WORD.size
private const val LOGO_GAP = 0.2f
private const val LOGO_ASPECT = 1.28f
private const val LOGO_STROKE = 0.25f

fun logoHeightFor(width: Float): Float =
    width / (LOGO_LETTERS + (LOGO_LETTERS - 1) * LOGO_GAP) * LOGO_ASPECT

private fun logoGlyph(glyphId: Int, x: Float, y: Float, gw: Float, gh: Float): Path {
    fun Path.line(vararg uv: Float) {
        moveTo(x + uv[0] * gw, y + uv[1] * gh)
        var i = 2
        while (i < uv.size) {
            lineTo(x + uv[i] * gw, y + uv[i + 1] * gh)
            i += 2
        }
    }
    return Path().apply {
        when (glyphId) {
            0 -> {
                line(0.22f, 0f, 0.78f, 0f, 1f, 0.17f, 1f, 0.83f, 0.78f, 1f, 0.22f, 1f, 0f, 0.83f, 0f, 0.17f)
                close()
            }
            1 -> line(-0.02f, -0.1f, 0.5f, 1.06f, 1.02f, -0.1f)
            2 -> {
                line(1f, 0f, 0f, 0f, 0f, 1f, 1f, 1f)
                line(0f, 0.5f, 0.82f, 0.5f)
            }
            3 -> {
                line(0f, 1.1f, 0f, 0f, 0.78f, 0f, 1f, 0.15f, 1f, 0.4f, 0.78f, 0.55f, 0f, 0.55f)
                line(0.52f, 0.55f, 1f, 1.1f)
            }
            4 -> line(0f, -0.1f, 0f, 0.83f, 0.22f, 1f, 0.78f, 1f, 1f, 0.83f, 1f, -0.1f)
            else -> line(0f, 1.1f, 0f, -0.04f, 1f, 1.04f, 1f, -0.1f)
        }
    }
}

/**
 * @param reveal 0..1 letters arrive one after another.
 * @param sweep 0..1 a band of light crosses the word; outside (0, 1) it is not drawn.
 */
fun DrawScope.drawOverrunLogo(center: Offset, width: Float, reveal: Float, sweep: Float, time: Float) {
    val gw = width / (LOGO_LETTERS + (LOGO_LETTERS - 1) * LOGO_GAP)
    val gh = gw * LOGO_ASPECT
    val strokeWidth = gw * LOGO_STROKE
    val inset = strokeWidth / 2f
    val letterW = gw - strokeWidth
    val letterH = gh - strokeWidth
    val left = center.x - width / 2f
    val top = center.y - gh / 2f

    softGlow(center, width * 0.62f, Color(0xFF2F8FFF), 0.13f * reveal)

    val breathe = 0.85f + 0.15f * sin(time * 1.3f)
    val fill = Brush.verticalGradient(
        0f to Color.White,
        0.48f to Color(0xFFCDEEFF),
        0.52f to Color(0xFF7FD4FF),
        1f to Color(0xFF2E8FE8),
        startY = top,
        endY = top + gh
    )

    LOGO_WORD.forEachIndexed { i, glyphId ->
        val arrive = (reveal * (LOGO_LETTERS + 2f) - i).coerceIn(0f, 2f) / 2f
        if (arrive <= 0f) return@forEachIndexed
        val rise = (1f - arrive) * (1f - arrive) * gh * 0.35f
        val x = left + i * gw * (1f + LOGO_GAP)
        val glyph = logoGlyph(glyphId, x + inset, top + inset + rise, letterW, letterH)
        clipRect(left = x - gw, top = top + rise, right = x + gw * 2f, bottom = top + gh + rise) {
            withLayerAlpha(arrive) {
                for ((extra, alpha) in listOf(1.9f to 0.07f, 1.45f to 0.11f)) {
                    drawPath(
                        glyph,
                        Color(0xFF4FB6FF).copy(alpha = alpha * breathe),
                        style = Stroke(strokeWidth * extra, join = StrokeJoin.Bevel)
                    )
                }
                drawPath(glyph, fill, style = Stroke(strokeWidth, join = StrokeJoin.Miter))
                if (sweep > 0f && sweep < 1f) {
                    val band = left - width * 0.3f + (width * 1.6f) * sweep
                    drawPath(
                        glyph,
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White, Color.Transparent),
                            start = Offset(band - width * 0.14f, top),
                            end = Offset(band + width * 0.14f, top + gh)
                        ),
                        style = Stroke(strokeWidth, join = StrokeJoin.Miter)
                    )
                }
            }
        }
    }
}
