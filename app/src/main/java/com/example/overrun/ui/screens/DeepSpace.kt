package com.example.overrun.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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

/** Derelict Approach: a black hole, seen as a dark heart inside a slowly turning ring of light. */
private fun DrawScope.drawBlackHole(c: Offset, time: Float) {
    val r = size.width * 0.12f
    softGlow(c, r * 3.2f, Color(0xFF4A6AC8), 0.12f)
    // The disk: soft light around an ellipse, brighter on the side turning toward us.
    rotate(-14f, pivot = c) {
        repeat(18) { i ->
            val angle = i / 18f * 6.283f + time * 0.25f
            val spot = c + Offset(cos(angle) * r * 1.25f, sin(angle) * r * 0.3f)
            val beaming = 0.45f + 0.55f * ((cos(angle) + 1f) / 2f)
            val front = sin(angle) > 0f
            val color = if (i % 3 == 0) Color(0xFFFFD9A8) else Color(0xFFFF9A5A)
            softGlow(spot, r * 0.42f, color, (if (front) 0.22f else 0.12f) * beaming)
        }
    }
    // Light from behind the hole, bent into a faint halo.
    softGlow(c, r * 0.95f, Color(0xFFFFD9A8), 0.2f)
    drawCircle(
        Brush.radialGradient(
            0f to Color(0xFF000000),
            0.78f to Color(0xFF000000),
            1f to Color(0x00000000),
            center = c,
            radius = r * 0.62f
        ),
        r * 0.62f,
        c
    )
    // Matter spiralling inward, faster as it falls.
    repeat(10) { i ->
        val p = (time * 0.07f + i / 10f) % 1f
        val radius = r * (1.8f - p * 1.3f)
        val angle = i * 0.63f + time * (0.4f + p * 2f)
        val spot = rotatePoint(c + Offset(cos(angle) * radius, sin(angle) * radius * 0.26f), c, -14f)
        drawCircle(Color(0xFFFFD9A8).copy(alpha = 0.45f * p), size.width * 0.0024f, spot)
    }
}

private fun rotatePoint(p: Offset, pivot: Offset, degrees: Float): Offset {
    val a = degrees / 57.2958f
    val d = p - pivot
    return pivot + Offset(d.x * cos(a) - d.y * sin(a), d.x * sin(a) + d.y * cos(a))
}

/** Ember Belt: the glowing shell of a star that exploded long ago, still slowly spreading. */
private fun DrawScope.drawSupernova(c: Offset, time: Float) {
    val r = size.width * 0.03f
    val spread = 1f + 0.06f * sin(time * 0.15f)
    repeat(22) { i ->
        val angle = i * 0.2856f + sin(i * 1.7f) * 0.2f
        val reach = r * (4.6f + 1.4f * sin(i * 2.3f)) * spread
        val spot = c + Offset(cos(angle) * reach, sin(angle) * reach * 0.86f)
        val color = when (i % 3) {
            0 -> Color(0xFFFF6A3A)
            1 -> Color(0xFFFFA24A)
            else -> Color(0xFFB83A6A)
        }
        softGlow(spot, r * (1.6f + (i % 4) * 0.4f), color, 0.1f)
    }
    softGlow(c, r * 4f, Color(0xFFFF8A4A), 0.12f)
    val beat = 0.8f + 0.2f * sin(time * 1.2f)
    softGlow(c, r * 1.4f * beat, Color(0xFFFFE2C0), 0.55f)
    drawCircle(Color.White.copy(alpha = 0.9f), r * 0.22f, c)
}

/** Violet Expanse: a pulsar, its two faint beams turning like a distant lighthouse. */
private fun DrawScope.drawPulsar(c: Offset, time: Float) {
    val r = size.width * 0.022f
    val length = size.width * 0.32f
    val spin = time * 30f
    for (side in listOf(0f, 180f)) {
        rotate(spin + side, pivot = c) {
            val beam = Path().apply {
                moveTo(c.x, c.y)
                lineTo(c.x + length, c.y - length * 0.1f)
                lineTo(c.x + length, c.y + length * 0.1f)
                close()
            }
            drawPath(
                beam,
                Brush.horizontalGradient(
                    listOf(Color(0x30E2CCFF), Color(0x00B07BFF)),
                    startX = c.x,
                    endX = c.x + length
                )
            )
        }
    }
    softGlow(c, r * 6f, Color(0xFF8A5AE0), 0.14f)
    val flicker = 0.8f + 0.2f * sin(time * 5f)
    softGlow(c, r * 2.4f, Color(0xFFE2CCFF), 0.45f * flicker)
    drawCircle(Color.White.copy(alpha = 0.9f), r * 0.28f, c)
}

/** Toxic Drift: a star losing a glowing stream of gas to a small, hot companion. */
private fun DrawScope.drawBinaryStar(c: Offset, time: Float) {
    val w = size.width
    val orbit = time * 0.18f
    val giant = c + Offset(cos(orbit) * w * 0.05f, sin(orbit) * w * 0.016f) - Offset(w * 0.05f, 0f)
    val dwarf = c - Offset(cos(orbit) * w * 0.05f, sin(orbit) * w * 0.016f) + Offset(w * 0.15f, w * 0.05f)

    softGlow(giant, w * 0.16f, Color(0xFF8ADB4A), 0.14f)
    softGlow(giant, w * 0.07f, Color(0xFFD8FF8A), 0.35f)
    softGlow(giant, w * 0.03f, Color(0xFFF4FFD8), 0.6f)

    // The stream: a chain of soft light bending from one star to the other.
    repeat(12) { i ->
        val f = i / 11f
        val bend = sin(f * 3.1416f) * w * 0.07f
        val spot = Offset(giant.x + (dwarf.x - giant.x) * f + bend * 0.3f, giant.y + (dwarf.y - giant.y) * f - bend)
        softGlow(spot, w * (0.035f - f * 0.015f), Color(0xFFD8FF8A), 0.12f + f * 0.1f)
    }
    repeat(10) { i ->
        val angle = i * 0.628f + time * 1.4f
        val spot = dwarf + Offset(cos(angle) * w * 0.045f, sin(angle) * w * 0.014f)
        softGlow(spot, w * 0.018f, Color(0xFFE8FFD0), 0.16f)
    }
    softGlow(dwarf, w * 0.03f, Color.White, 0.6f)
    drawCircle(Color.White.copy(alpha = 0.9f), w * 0.005f, dwarf)
}

/** Last Stand: a vast dying red star in a corner of the sky, its light breathing slowly. */
private fun DrawScope.drawRedGiant(time: Float, parallaxX: Float, parallaxY: Float) {
    val w = size.width
    val c = Offset(w * (-0.1f - parallaxX * 0.02f), size.height * (0.08f - parallaxY * 0.01f))
    val r = w * 0.5f
    val breathe = 0.88f + 0.12f * sin(time * 0.3f)
    softGlow(c, r * 1.7f * breathe, Color(0xFFFF4A2A), 0.16f)
    softGlow(c, r * 1.15f, Color(0xFFFF7A3A), 0.32f)
    softGlow(c, r * 0.8f, Color(0xFFFFA25A), 0.3f)
    val random = Random(5)
    repeat(12) { i ->
        val angle = random.nextFloat() * 1.8f - 0.2f
        val dist = random.nextFloat() * r * 0.75f
        val boil = 0.6f + 0.4f * sin(time * 0.4f + i)
        softGlow(c + Offset(cos(angle) * dist, sin(angle) * dist), r * (0.12f + random.nextFloat() * 0.1f), Color(0xFF6A0E08), 0.18f * boil)
    }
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
