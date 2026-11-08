package com.example.overrun.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.example.overrun.game.LevelTheme
import com.example.overrun.ui.components.softGlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

// Far background for gameplay: a nebula bank, one landmark per arena, and distant novae.
// Everything here changes slowly; nothing flashes.

private fun wrapSpan(value: Float, span: Float): Float = ((value % span) + span) % span

/** Where a far object sits: it creeps down the screen and shifts slightly with the player. */
private fun DrawScope.farPoint(x: Float, y: Float, time: Float, parallaxX: Float, parallaxY: Float, depth: Float): Offset {
    val scrolled = wrapSpan(y + time * 0.0035f + 0.35f, 1.7f) - 0.35f
    return Offset(
        (x - parallaxX * depth) * size.width,
        (scrolled - parallaxY * depth * 0.4f) * size.height
    )
}

internal fun DrawScope.drawDeepSpace(level: Int, theme: LevelTheme, time: Float, parallaxX: Float, parallaxY: Float) {
    drawNebulaBank(theme, level, time, parallaxX, parallaxY)
    when (level) {
        1 -> drawBlackHole(farPoint(0.3f, 0.26f, time, parallaxX, parallaxY, 0.03f), time)
        2 -> drawSupernova(farPoint(0.28f, 0.3f, time, parallaxX, parallaxY, 0.03f), time)
        3 -> drawPulsar(farPoint(0.3f, 0.28f, time, parallaxX, parallaxY, 0.03f), time)
        4 -> drawBinaryStar(farPoint(0.3f, 0.3f, time, parallaxX, parallaxY, 0.03f), time)
        else -> drawRedGiant(time, parallaxX, parallaxY)
    }
    drawNovae(theme, time)
}

private fun DrawScope.drawNebulaBank(theme: LevelTheme, level: Int, time: Float, parallaxX: Float, parallaxY: Float) {
    val w = size.width
    val random = Random(level * 31)
    val anchor = farPoint(0.62f, 0.55f, time * 0.8f, parallaxX, parallaxY, 0.02f)
    repeat(11) { i ->
        val color = Color(theme.nebulaColors[i % theme.nebulaColors.size])
        val spot = anchor + Offset((random.nextFloat() - 0.5f) * w * 0.9f, (random.nextFloat() - 0.5f) * w * 0.7f)
        val radius = w * (0.18f + random.nextFloat() * 0.2f) * (1f + 0.05f * sin(time * 0.12f + i))
        softGlow(spot, radius, lerp(color, Color.White, 0.08f), 0.09f + random.nextFloat() * 0.05f)
    }
    // Dark dust lanes cut through the glow.
    repeat(4) {
        val spot = anchor + Offset((random.nextFloat() - 0.5f) * w * 0.7f, (random.nextFloat() - 0.5f) * w * 0.5f)
        softGlow(spot, w * (0.08f + random.nextFloat() * 0.08f), Color(0xFF020308), 0.45f)
    }
    // Young stars glowing inside the cloud.
    repeat(5) { i ->
        val spot = anchor + Offset((random.nextFloat() - 0.5f) * w * 0.8f, (random.nextFloat() - 0.5f) * w * 0.6f)
        val twinkle = 0.7f + 0.3f * sin(time * 0.8f + i * 1.7f)
        softGlow(spot, w * 0.03f, Color(theme.starAccent), 0.35f * twinkle)
        drawCircle(Color.White.copy(alpha = 0.8f * twinkle), w * 0.0035f, spot)
    }
}

/** Derelict Approach: a black hole with a turning accretion disk and light bent over its top. */
private fun DrawScope.drawBlackHole(c: Offset, time: Float) {
    val r = size.width * 0.1f
    softGlow(c, r * 3.4f, Color(0xFF6FA8FF), 0.16f)
    softGlow(c, r * 1.8f, Color(0xFFFFB067), 0.14f)

    val diskW = r * 2.6f
    val diskH = r * 0.62f
    val diskBrush = Brush.sweepGradient(
        listOf(
            Color(0xFFFFE9C8), Color(0xFFFF9A4A), Color(0xFF8A3A9A), Color(0xFF3A6AD8),
            Color(0xFFFFB067), Color(0xFFFFE9C8)
        ),
        center = c
    )
    rotate(-14f, pivot = c) {
        // Back half of the disk, behind the hole.
        clipRect(top = c.y - diskH, bottom = c.y) {
            drawOval(diskBrush, Offset(c.x - diskW / 2f, c.y - diskH / 2f), Size(diskW, diskH), alpha = 0.55f, style = Stroke(r * 0.26f))
        }
    }
    // Light from the far side of the disk, bent over the top of the hole.
    drawArc(
        brush = Brush.horizontalGradient(
            listOf(Color(0x00FFB067), Color(0xCCFFE9C8), Color(0x00FFB067)),
            startX = c.x - r * 0.9f,
            endX = c.x + r * 0.9f
        ),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = c - Offset(r * 0.66f, r * 0.66f),
        size = Size(r * 1.32f, r * 1.32f),
        style = Stroke(r * 0.12f)
    )
    drawCircle(Color(0xFF010104), r * 0.48f, c)
    drawCircle(Color(0xFFFFD9A8).copy(alpha = 0.75f), r * 0.5f, c, style = Stroke(r * 0.035f))
    rotate(-14f, pivot = c) {
        clipRect(top = c.y, bottom = c.y + diskH) {
            drawOval(diskBrush, Offset(c.x - diskW / 2f, c.y - diskH / 2f), Size(diskW, diskH), alpha = 0.75f, style = Stroke(r * 0.26f))
        }
    }

    // Matter spiralling inward, faster as it falls.
    repeat(12) { i ->
        val p = (time * 0.07f + i / 12f) % 1f
        val radius = r * (1.9f - p * 1.4f)
        val angle = i * 0.52f + time * (0.4f + p * 2.2f)
        val spot = c + Offset(cos(angle) * radius, sin(angle) * radius * 0.28f)
        drawCircle(Color(0xFFFFD9A8).copy(alpha = 0.6f * p), size.width * 0.0028f, spot)
    }
}

/** Ember Belt: a star that has gone supernova, throwing out slow shells of gas. */
private fun DrawScope.drawSupernova(c: Offset, time: Float) {
    val r = size.width * 0.03f
    repeat(14) { i ->
        val angle = i * 0.449f
        val reach = r * (5f + 1.5f * sin(i * 2.1f))
        softGlow(c + Offset(cos(angle) * reach, sin(angle) * reach), r * 2.2f, if (i % 2 == 0) Color(0xFFFF6A3A) else Color(0xFFFFB04A), 0.12f)
    }
    repeat(3) { k ->
        val p = (time / 9f + k / 3f) % 1f
        val radius = r * (1.5f + p * 9f)
        drawCircle(Color(0xFFFFC08A).copy(alpha = 0.16f * (1f - p)), radius, c, style = Stroke(r * (0.35f + p * 0.6f)))
        drawCircle(Color(0xFFFF6A3A).copy(alpha = 0.12f * (1f - p)), radius * 1.06f, c + Offset(r * 0.3f, -r * 0.2f), style = Stroke(r * 0.3f))
    }
    val beat = 0.8f + 0.2f * sin(time * 1.6f)
    softGlow(c, r * 3f * beat, Color(0xFFFFD9A8), 0.38f)
    for (angle in listOf(0f, 90f)) {
        rotate(angle + 8f, pivot = c) {
            drawLine(
                Brush.horizontalGradient(
                    listOf(Color(0x00FFF1D8), Color(0xAAFFF1D8), Color(0x00FFF1D8)),
                    startX = c.x - r * 3f,
                    endX = c.x + r * 3f
                ),
                c - Offset(r * 3f, 0f),
                c + Offset(r * 3f, 0f),
                strokeWidth = r * 0.12f
            )
        }
    }
    drawCircle(Color.White, r * 0.35f, c)
}

/** Violet Expanse: a pulsar sweeping two narrow beams across the dark. */
private fun DrawScope.drawPulsar(c: Offset, time: Float) {
    val r = size.width * 0.022f
    val length = size.width * 0.42f
    val spin = time * 34f
    for (side in listOf(0f, 180f)) {
        rotate(spin + side, pivot = c) {
            val beam = Path().apply {
                moveTo(c.x, c.y)
                lineTo(c.x + length, c.y - length * 0.08f)
                lineTo(c.x + length, c.y + length * 0.08f)
                close()
            }
            drawPath(
                beam,
                Brush.horizontalGradient(
                    listOf(Color(0x40D6B8FF), Color(0x00B07BFF)),
                    startX = c.x,
                    endX = c.x + length
                )
            )
        }
    }
    for (side in listOf(-1f, 1f)) {
        for (k in 1..2) {
            val loop = r * (2.4f * k)
            drawArc(
                Color(0xFFB07BFF).copy(alpha = 0.25f),
                startAngle = if (side < 0) 90f else 270f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(c.x - loop + side * loop, c.y - loop * 0.6f),
                size = Size(loop * 2f, loop * 1.2f),
                style = Stroke(r * 0.12f)
            )
        }
    }
    val flicker = 0.75f + 0.25f * sin(time * 5f)
    softGlow(c, r * 4f, Color(0xFFD6B8FF), 0.5f * flicker)
    drawCircle(Color.White, r * 0.4f, c)
}

/** Toxic Drift: a star losing a stream of gas to a small, hot companion. */
private fun DrawScope.drawBinaryStar(c: Offset, time: Float) {
    val w = size.width
    val orbit = time * 0.18f
    val giant = c + Offset(cos(orbit) * w * 0.07f, sin(orbit) * w * 0.02f) - Offset(w * 0.06f, 0f)
    val dwarf = c - Offset(cos(orbit) * w * 0.07f, sin(orbit) * w * 0.02f) + Offset(w * 0.16f, w * 0.05f)
    val giantR = w * 0.055f

    softGlow(giant, giantR * 2.6f, Color(0xFFB8FF6A), 0.2f)
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFF4FFC8), Color(0xFFA8D84A), Color(0xFF3A6A1A)),
            center = giant - Offset(giantR * 0.3f, giantR * 0.3f),
            radius = giantR * 1.4f
        ),
        giantR,
        giant
    )

    val stream = Path().apply {
        moveTo(giant.x, giant.y)
        quadraticTo((giant.x + dwarf.x) / 2f + w * 0.02f, (giant.y + dwarf.y) / 2f - w * 0.09f, dwarf.x, dwarf.y)
    }
    drawPath(
        stream,
        Brush.linearGradient(listOf(Color(0x33D8FF8A), Color(0x66E8FFD0)), start = giant, end = dwarf),
        style = Stroke(w * 0.04f, cap = StrokeCap.Round)
    )
    drawPath(
        stream,
        Brush.linearGradient(listOf(Color(0x99D8FF8A), Color(0xDDFFFFFF)), start = giant, end = dwarf),
        style = Stroke(w * 0.012f, cap = StrokeCap.Round)
    )
    rotate(time * 40f, pivot = dwarf) {
        drawOval(
            Brush.sweepGradient(listOf(Color(0x00E8FFD0), Color(0xCCE8FFD0), Color(0x00E8FFD0)), center = dwarf),
            dwarf - Offset(w * 0.07f, w * 0.022f),
            Size(w * 0.14f, w * 0.044f),
            style = Stroke(w * 0.012f)
        )
    }
    softGlow(dwarf, w * 0.04f, Color.White, 0.55f)
    drawCircle(Color.White, w * 0.008f, dwarf)
}

/** Last Stand: a vast dying red star filling a corner of the sky, its flares lifting off. */
private fun DrawScope.drawRedGiant(time: Float, parallaxX: Float, parallaxY: Float) {
    val w = size.width
    val c = Offset(w * (-0.08f - parallaxX * 0.02f), size.height * (0.1f - parallaxY * 0.01f))
    val r = w * 0.46f
    val breathe = 0.85f + 0.15f * sin(time * 0.35f)
    softGlow(c, r * 1.5f * breathe, Color(0xFFFF5A2A), 0.18f)
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFE8803E), Color(0xFFB8361A), Color(0xFF5A0E0A)),
            center = c + Offset(r * 0.25f, r * 0.25f),
            radius = r * 1.1f
        ),
        r,
        c,
        alpha = 0.8f
    )
    val random = Random(5)
    repeat(16) { i ->
        val angle = random.nextFloat() * 1.8f - 0.2f
        val dist = random.nextFloat() * r * 0.9f
        val boil = 0.6f + 0.4f * sin(time * 0.5f + i)
        val spot = c + Offset(cos(angle) * dist, sin(angle) * dist)
        softGlow(spot, r * (0.1f + random.nextFloat() * 0.1f), Color(0xFF5A0A06), 0.3f * boil)
    }
    // A thin bright limb where the star's edge meets space.
    drawCircle(Color(0xFFFFB07A).copy(alpha = 0.35f * breathe), r, c, style = Stroke(w * 0.006f))
}

/** Faraway stars that slowly swell, then fade back into the dark. */
private fun DrawScope.drawNovae(theme: LevelTheme, time: Float) {
    for (lane in 0 until 2) {
        val cycle = 6f
        val shifted = time + lane * cycle / 2f
        val bucket = floor(shifted / cycle).toInt()
        val p = (shifted % cycle) / cycle
        val random = Random(bucket * 7 + lane * 1013)
        val spot = Offset(size.width * (0.08f + random.nextFloat() * 0.84f), size.height * (0.06f + random.nextFloat() * 0.5f))
        val swell = sin(p * PI.toFloat()).let { it * it }
        if (swell < 0.02f) continue
        val r = size.width * (0.012f + random.nextFloat() * 0.012f)
        val color = if (random.nextBoolean()) Color(theme.starAccent) else Color(theme.starTint)
        softGlow(spot, r * 3.2f * (0.6f + swell * 0.6f), color, 0.32f * swell)
        drawLine(color.copy(alpha = 0.4f * swell), spot - Offset(r * 2.6f, 0f), spot + Offset(r * 2.6f, 0f), strokeWidth = r * 0.12f)
        drawLine(color.copy(alpha = 0.4f * swell), spot - Offset(0f, r * 2.6f), spot + Offset(0f, r * 2.6f), strokeWidth = r * 0.12f)
        drawCircle(Color.White.copy(alpha = 0.85f * swell), r * 0.22f, spot)
    }
}
