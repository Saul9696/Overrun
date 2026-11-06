package com.example.overrun.ui.components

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
internal inline fun DrawScope.inUnits(
    cx: Float,
    cy: Float,
    unit: Float,
    degrees: Float = 0f,
    unitY: Float = unit,
    block: DrawScope.() -> Unit
) {
    withTransform({
        translate(cx, cy)
        rotate(degrees, pivot = Offset.Zero)
        scale(unit, unitY, pivot = Offset.Zero)
    }, block)
}

internal inline fun DrawScope.mirrored(block: DrawScope.() -> Unit) {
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

internal fun polyline(vararg points: Float, closed: Boolean = false): Path = Path().apply {
    moveTo(points[0], points[1])
    var i = 2
    while (i < points.size) {
        lineTo(points[i], points[i + 1])
        i += 2
    }
    if (closed) close()
}

// ---------------------------------------------------------------------------------------------
// The Overrun: an escort, and the flagship that leads them. Both point down, toward Solenne.
// ---------------------------------------------------------------------------------------------

fun DrawScope.drawOverrunShip(cx: Float, cy: Float, unit: Float, time: Float, phase: Float = 0f) {
    inUnits(cx, cy, unit) {
        val hull = polyline(
            0f, 1.2f, 0.34f, 0.3f, 1.1f, 0.5f, 0.62f, -0.5f, 0.86f, -1.1f,
            0.2f, -0.72f, 0f, -1f, -0.2f, -0.72f, -0.86f, -1.1f, -0.62f, -0.5f,
            -1.1f, 0.5f, -0.34f, 0.3f, closed = true
        )
        drawPath(hull, Brush.verticalGradient(listOf(Color(0xFF2B1636), Color(0xFF07040C)), startY = -1.1f, endY = 1.2f))
        drawPath(hull, Color(0xFFFF3B3B).copy(alpha = 0.4f), style = Stroke(0.05f))
        val pulse = 0.65f + 0.35f * sin(time * 3f + phase)
        softGlow(Offset(0f, 0.1f), 0.8f, Color(0xFFFF2B3A), 0.7f * pulse)
        drawPath(polyline(-0.2f, -0.02f, 0.2f, -0.02f, 0f, 0.3f, closed = true), Color(0xFFFF5A5A))
    }
}

/** The flagship. Unit space: spans about 2.4 each way, with its prongs reaching down to 1.3. */
fun DrawScope.drawDreadnought(cx: Float, cy: Float, unit: Float, time: Float, unitY: Float = unit) {
    inUnits(cx, cy, unit, unitY = unitY) {
        val heat = 0.75f + 0.25f * sin(time * 1.6f)
        softGlow(Offset(0f, 0.5f), 2.6f, Color(0xFFFF2B3A), 0.2f * heat)

        val edge = Color(0xFF8A6E86)
        val armorTop = Color(0xFF3A2C3C)
        val armorLow = Color(0xFF0C0810)

        mirrored {
            val wing = polyline(
                0.3f, -1f, 2.4f, -0.72f, 2.12f, -0.2f, 1.9f, -0.26f, 1.74f, 0.08f,
                1.16f, -0.04f, 0.98f, 0.36f, 0.3f, 0.3f, closed = true
            )
            drawPath(wing, Brush.verticalGradient(listOf(armorTop, armorLow), startY = -1f, endY = 0.4f))
            drawPath(wing, edge.copy(alpha = 0.34f), style = Stroke(0.018f))

            val plate = polyline(0.5f, -0.82f, 1.86f, -0.62f, 1.6f, -0.3f, 0.5f, -0.28f, closed = true)
            drawPath(plate, Brush.verticalGradient(listOf(Color(0xFF4C3A4E), Color(0xFF1C1420)), startY = -0.82f, endY = -0.28f))
            drawLine(edge.copy(alpha = 0.6f), Offset(0.5f, -0.82f), Offset(1.86f, -0.62f), strokeWidth = 0.022f)

            val prong = polyline(1.34f, -0.1f, 1.68f, -0.06f, 1.6f, 0.86f, 1.48f, 1.28f, 1.38f, 0.86f, closed = true)
            drawPath(prong, Brush.horizontalGradient(listOf(Color(0xFF4A3A4C), Color(0xFF120C16)), startX = 1.34f, endX = 1.68f))
            softGlow(Offset(1.48f, 1.1f), 0.3f, Color(0xFFFF3B2A), 0.7f * heat)
            drawPath(polyline(1.42f, 0.9f, 1.55f, 0.9f, 1.48f, 1.28f, closed = true), Color(0xFFFF6A4A))

            for (i in 0..4) {
                val x = 0.68f + i * 0.2f
                val blink = 0.5f + 0.5f * sin(time * 1.3f + i * 1.1f)
                drawLine(
                    Color(0xFFFF6A3A).copy(alpha = 0.35f + 0.6f * blink * blink),
                    Offset(x, -0.45f + i * 0.012f),
                    Offset(x + 0.11f, -0.45f + i * 0.012f),
                    strokeWidth = 0.04f
                )
            }
        }

        val spine = polyline(
            -0.56f, -1.06f, 0.56f, -1.06f, 0.5f, 0.3f, 0.34f, 0.9f, 0f, 1.32f,
            -0.34f, 0.9f, -0.5f, 0.3f, closed = true
        )
        drawPath(spine, Brush.horizontalGradient(listOf(Color(0xFF5A465A), Color(0xFF241A28), Color(0xFF0C0810)), startX = -0.56f, endX = 0.56f))
        drawPath(spine, edge.copy(alpha = 0.5f), style = Stroke(0.02f))
        drawPath(polyline(-0.3f, -0.92f, 0.3f, -0.92f, 0.18f, -0.5f, -0.18f, -0.5f, closed = true), Color(0xFF17101A))

        // Furnace: a burning slit behind heavy bars.
        softGlow(Offset(0f, 0.2f), 1f, Color(0xFFFF3B1F), 0.85f * heat)
        val slit = polyline(-0.17f, -0.32f, 0.17f, -0.32f, 0.2f, 0.5f, 0f, 0.86f, -0.2f, 0.5f, closed = true)
        drawPath(
            slit,
            Brush.verticalGradient(
                listOf(Color(0xFFB81E10), Color(0xFFFF7A2A), Color(0xFFFFE9B0), Color(0xFFFF7A2A)),
                startY = -0.32f,
                endY = 0.86f
            )
        )
        for (i in 0..3) {
            val y = -0.18f + i * 0.24f
            drawLine(Color(0xFF17101A), Offset(-0.26f, y), Offset(0.26f, y), strokeWidth = 0.07f)
        }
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
