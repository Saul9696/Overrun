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
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.overrun.game.Boss
import com.example.overrun.game.Enemy
import com.example.overrun.game.EnemyType
import com.example.overrun.game.EntitySize
import com.example.overrun.ui.components.drawDreadnought
import com.example.overrun.ui.components.mirrored
import com.example.overrun.ui.components.polyline
import kotlin.math.cos
import kotlin.math.sin

// Overrun warships, flying nose-down. Hulls are faceted: one lit half, one shaded half, and a
// bright edge, so they read clearly against dark space at gameplay size.

private val HullLit = Color(0xFF8C7C98)
private val HullShade = Color(0xFF463852)
private val HullDark = Color(0xFF1C1522)

private inline fun DrawScope.inShip(
    cx: Float,
    cy: Float,
    unitX: Float,
    unitY: Float,
    degrees: Float = 0f,
    block: DrawScope.() -> Unit
) {
    withTransform({
        translate(cx, cy)
        rotate(degrees, pivot = Offset.Zero)
        scale(unitX, unitY, pivot = Offset.Zero)
    }, block)
}

/** Fills a symmetric hull from its right half, listed from top centre round to bottom centre. */
private fun DrawScope.facetHull(lit: Color, shade: Color, edge: Color, edgeWidth: Float, vararg half: Float) {
    val mirror = FloatArray(half.size) { if (it % 2 == 0) -half[it] else half[it] }
    drawPath(polyline(*mirror, closed = true), lit)
    drawPath(polyline(*half, closed = true), shade)
    val outline = Path().apply {
        moveTo(half[0], half[1])
        var i = 2
        while (i < half.size) {
            lineTo(half[i], half[i + 1])
            i += 2
        }
        i = half.size - 4
        while (i >= 0) {
            lineTo(mirror[i], mirror[i + 1])
            i -= 2
        }
        close()
    }
    drawPath(outline, edge, style = Stroke(edgeWidth, join = StrokeJoin.Round))
}

private fun DrawScope.drawEngine(x: Float, y: Float, length: Float, color: Color, flicker: Float) {
    val tip = y - length * (0.75f + 0.25f * flicker)
    drawPath(polyline(x - 0.13f, y, x + 0.13f, y, x, tip, closed = true), color.copy(alpha = 0.75f))
    drawPath(polyline(x - 0.06f, y, x + 0.06f, y, x, y - (y - tip) * 0.55f, closed = true), Color.White.copy(alpha = 0.8f))
}

private fun DrawScope.drawGlowSlit(x: Float, y: Float, width: Float, height: Float, color: Color, pulse: Float) {
    drawOval(color.copy(alpha = 0.28f * pulse), Offset(x - width * 1.5f, y - height * 1.5f), Size(width * 3f, height * 3f))
    drawOval(color, Offset(x - width / 2f, y - height / 2f), Size(width, height))
    drawOval(Color.White.copy(alpha = 0.85f), Offset(x - width * 0.2f, y - height * 0.22f), Size(width * 0.4f, height * 0.44f))
}

internal fun DrawScope.drawEnemy(enemy: Enemy) {
    val w = size.width
    val h = size.height
    val cx = enemy.xFraction * w
    val cy = enemy.yFraction * h
    val scale = when (enemy.type) {
        EnemyType.TANK -> 1.6f
        EnemyType.SPLITTER -> 1.3f
        EnemyType.SHOOTER -> 1.2f
        EnemyType.DASHER -> 1.1f
        EnemyType.MITE -> 0.6f
        EnemyType.BULWARK -> 1.5f
        else -> 1f
    }
    val ew = EntitySize.ENEMY_WIDTH * w * scale
    val unitX = ew * 0.74f
    val unitY = unitX * 1.3f

    val hit = enemy.hitFlash > 0f
    val age = enemy.ageSec
    val lit = if (hit) Color.White else HullLit
    val shade = if (hit) Color.White else HullShade
    val flicker = 0.5f + 0.5f * sin(age * 26f + enemy.baseX * 40f)
    val pulse = 0.7f + 0.3f * sin(age * 4f)
    val accent = when (enemy.type) {
        EnemyType.DRIFTER -> Color(0xFFFF4B3E)
        EnemyType.ZIGZAG -> Color(0xFFFF4FA0)
        EnemyType.SHOOTER -> Color(0xFFFF9A3C)
        EnemyType.TANK -> Color(0xFFFF5A3A)
        EnemyType.DASHER -> Color(0xFFFFD24A)
        EnemyType.SPLITTER -> Color(0xFFC07BFF)
        EnemyType.MITE -> Color(0xFFFF6B5E)
        EnemyType.BULWARK -> Color(0xFFFF7A3A)
    }
    val edge = if (hit) Color.White else accent.copy(alpha = 0.85f)

    if (enemy.type == EnemyType.DASHER) {
        val phase = age % 2.8f
        if (phase in 1.5f..1.9f) {
            val charge = (phase - 1.5f) / 0.4f
            drawCircle(
                color = Color(0xFFFF1744).copy(alpha = 0.25f + 0.35f * charge),
                radius = ew * (0.75f + 0.3f * charge),
                center = Offset(cx, cy),
                style = Stroke(ew * 0.08f)
            )
        }
    }

    val roll = if (enemy.type == EnemyType.ZIGZAG) sin(age * 4f) * 12f else 0f
    inShip(cx, cy, unitX, unitY, roll) {
        when (enemy.type) {
            EnemyType.DRIFTER -> {
                drawEngine(0f, -0.9f, 0.5f, accent, flicker)
                facetHull(
                    lit, shade, edge, 0.06f,
                    0f, -1f, 0.2f, -0.72f, 0.86f, -1.1f, 0.62f, -0.5f, 1.1f, 0.5f, 0.34f, 0.3f, 0f, 1.2f
                )
                drawGlowSlit(0f, 0.12f, 0.3f, 0.34f, accent, pulse)
            }
            EnemyType.ZIGZAG -> {
                drawEngine(-0.34f, -0.7f, 0.42f, accent, flicker)
                drawEngine(0.34f, -0.7f, 0.42f, accent, 1f - flicker)
                facetHull(
                    lit, shade, edge, 0.06f,
                    0f, -0.86f, 0.46f, -0.7f, 0.72f, -0.1f, 1.3f, 0.62f, 0.56f, 0.34f, 0.24f, 0.56f, 0f, 1.16f
                )
                drawPath(polyline(-0.13f, -0.24f, 0.13f, -0.24f, 0f, 0.42f, closed = true), HullDark)
                drawGlowSlit(0f, -0.02f, 0.2f, 0.3f, accent, pulse)
            }
            EnemyType.SHOOTER -> {
                drawEngine(0f, -0.92f, 0.46f, accent, flicker)
                drawRect(if (hit) Color.White else HullShade, Offset(-0.12f, 0.1f), Size(0.24f, 1.18f))
                drawRect(accent, Offset(-0.16f, 1.12f), Size(0.32f, 0.16f))
                facetHull(
                    lit, shade, edge, 0.06f,
                    0f, -1f, 0.34f, -0.86f, 1.16f, 0.1f, 1.1f, 0.42f, 0.5f, 0.3f, 0.26f, 0.72f, 0f, 0.72f
                )
                drawGlowSlit(0f, -0.1f, 0.42f, 0.2f, accent, pulse)
            }
            EnemyType.TANK -> {
                drawEngine(-0.42f, -0.92f, 0.34f, accent, flicker)
                drawEngine(0.42f, -0.92f, 0.34f, accent, 1f - flicker)
                facetHull(
                    lit, shade, edge, 0.05f,
                    0f, -1f, 0.72f, -1f, 1.06f, -0.52f, 1.06f, 0.5f, 0.66f, 1f, 0f, 1.08f
                )
                val plate = if (hit) Color.White else HullDark
                drawPath(polyline(-0.74f, -0.56f, 0.74f, -0.56f, 0.6f, -0.2f, -0.6f, -0.2f, closed = true), plate)
                drawPath(polyline(-0.74f, 0.1f, 0.74f, 0.1f, 0.52f, 0.72f, -0.52f, 0.72f, closed = true), plate)
                mirrored {
                    drawCircle(lit, 0.05f, Offset(0.84f, -0.3f))
                    drawCircle(lit, 0.05f, Offset(0.84f, 0.3f))
                }
                drawGlowSlit(0f, -0.38f, 0.66f, 0.12f, accent, pulse)
                drawGlowSlit(0f, 0.36f, 0.3f, 0.2f, accent, pulse)
            }
            EnemyType.DASHER -> {
                val phase = age % 2.8f
                val boost = if (phase in 1.9f..2.5f) 1.9f else 1f
                drawEngine(-0.26f, -1f, 0.5f * boost, accent, flicker)
                drawEngine(0.26f, -1f, 0.5f * boost, accent, 1f - flicker)
                facetHull(
                    lit, shade, edge, 0.06f,
                    0f, -0.8f, 0.2f, -1.14f, 0.62f, -1.2f, 0.34f, -0.3f, 0.3f, 0.3f, 0f, 1.3f
                )
                drawGlowSlit(0f, 0.06f, 0.16f, 0.58f, accent, pulse)
            }
            EnemyType.SPLITTER -> {
                drawEngine(-0.5f, -0.86f, 0.4f, accent, flicker)
                drawEngine(0.5f, -0.86f, 0.4f, accent, 1f - flicker)
                mirrored {
                    drawPath(
                        polyline(0.12f, -0.9f, 0.7f, -0.94f, 1.04f, -0.2f, 0.76f, 0.62f, 0.2f, 1.1f, closed = true),
                        shade
                    )
                    drawPath(
                        polyline(0.12f, -0.9f, 0.7f, -0.94f, 1.04f, -0.2f, 0.76f, 0.62f, 0.2f, 1.1f, closed = true),
                        edge,
                        style = Stroke(0.05f, join = StrokeJoin.Round)
                    )
                    drawCircle(accent.copy(alpha = 0.9f), 0.09f, Offset(0.5f, -0.1f))
                }
                drawLine(accent, Offset(0f, -0.84f), Offset(0f, 1f), strokeWidth = 0.1f)
                drawGlowSlit(0f, 0.04f, 0.2f, 0.5f, accent, pulse)
            }
            EnemyType.BULWARK -> drawBulwark(enemy, lit, shade, edge, accent, flicker, pulse)
            EnemyType.MITE -> {
                drawEngine(0f, -0.8f, 0.5f, accent, flicker)
                facetHull(
                    lit, shade, edge, 0.08f,
                    0f, -0.82f, 0.98f, -0.92f, 0.36f, 0.1f, 0f, 1.14f
                )
                drawGlowSlit(0f, -0.2f, 0.3f, 0.3f, accent, pulse)
            }
        }
    }
}

/** The gauntlet's blockade ship: wide, armoured, and showing its damage as cracks. */
private fun DrawScope.drawBulwark(
    enemy: Enemy,
    lit: Color,
    shade: Color,
    edge: Color,
    accent: Color,
    flicker: Float,
    pulse: Float
) {
    val health = enemy.health.toFloat() / enemy.type.maxHealth
    drawEngine(-0.55f, -0.86f, 0.3f, accent, flicker)
    drawEngine(0.55f, -0.86f, 0.3f, accent, 1f - flicker)
    facetHull(
        lit, shade, edge, 0.045f,
        0f, -0.9f, 0.95f, -0.78f, 1.16f, -0.2f, 1.1f, 0.5f, 0.72f, 0.88f, 0f, 0.96f
    )
    val plate = if (enemy.hitFlash > 0f) Color.White else HullDark
    drawPath(polyline(-0.98f, -0.62f, 0.98f, -0.62f, 0.86f, -0.3f, -0.86f, -0.3f, closed = true), plate)
    drawPath(polyline(-0.94f, 0.08f, 0.94f, 0.08f, 0.74f, 0.66f, -0.74f, 0.66f, closed = true), plate)
    // Ram spikes along the front edge.
    for (x in listOf(-0.6f, -0.2f, 0.2f, 0.6f)) {
        drawPath(polyline(x - 0.09f, 0.78f, x + 0.09f, 0.78f, x, 1.06f, closed = true), if (enemy.hitFlash > 0f) Color.White else lit)
    }
    drawGlowSlit(0f, -0.15f, 1.3f * (0.4f + 0.6f * health), 0.12f, accent.copy(alpha = 0.4f + 0.6f * health), pulse)
    // Cracks spread as it takes damage.
    val crack = Color(0xFF120B10)
    if (health < 0.75f) drawPath(polyline(-0.7f, -0.55f, -0.5f, -0.38f, -0.58f, -0.2f), crack, style = Stroke(0.045f))
    if (health < 0.5f) drawPath(polyline(0.4f, 0.12f, 0.58f, 0.3f, 0.48f, 0.52f, 0.66f, 0.62f), crack, style = Stroke(0.045f))
    if (health < 0.3f) {
        drawPath(polyline(-0.2f, 0.12f, -0.05f, 0.34f, -0.24f, 0.6f), crack, style = Stroke(0.05f))
        drawGlowSlit(0.52f, 0.42f, 0.16f, 0.16f, Color(0xFFFFB04A), pulse)
    }
}

// ---------------------------------------------------------------------------------------------
// Bosses
// ---------------------------------------------------------------------------------------------

private data class BossPalette(val accent: Color, val core: Color)

private fun bossPalette(level: Int): BossPalette = when (level) {
    1 -> BossPalette(Color(0xFF4FC3F7), Color(0xFFE3F6FF))
    2 -> BossPalette(Color(0xFFFF7A3C), Color(0xFFFFE9C8))
    3 -> BossPalette(Color(0xFFB06BFF), Color(0xFFF0DEFF))
    4 -> BossPalette(Color(0xFF7CE36A), Color(0xFFE6FFDE))
    else -> BossPalette(Color(0xFFFF4B3E), Color(0xFFFFE9B0))
}

internal fun DrawScope.drawBoss(
    boss: Boss,
    survivalTime: Float,
    level: Int,
    hitFlash: Float = 0f,
    showHealth: Boolean = true
) {
    val w = size.width
    val h = size.height
    val cx = boss.xFraction * w
    val cy = boss.yFraction * h
    val bw = EntitySize.BOSS_WIDTH * w
    val bh = EntitySize.BOSS_HEIGHT * h
    val palette = bossPalette(level)
    val pulse = sin(survivalTime * 3f) * 0.15f + 0.85f
    val charge = boss.attackCharge.coerceIn(0f, 1f)
    val center = Offset(cx, cy)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.accent.copy(alpha = 0.14f * pulse + 0.12f * charge), Color.Transparent),
            center = center,
            radius = bw * 1.2f
        ),
        radius = bw * 1.2f,
        center = center
    )

    val unitX = bw * 0.5f
    val unitY = bh * 0.5f
    when (level) {
        1 -> inShip(cx, cy, unitX, unitY) { drawBreaker(palette, pulse) }
        2 -> inShip(cx, cy, unitX, unitY) { drawWarden(palette, pulse, survivalTime) }
        3 -> inShip(cx, cy, unitX, unitY) { drawCarrier(palette, pulse, survivalTime) }
        4 -> drawSentinel(center, bw, palette, survivalTime)
        else -> drawDreadnought(cx, cy, bw * 0.46f, survivalTime, unitY = bh * 0.4f)
    }

    if (level < 5) drawBossCore(center, bw * 0.12f, palette, pulse, charge, survivalTime)
    else drawChargeRings(center, bw * 0.16f, palette, charge, survivalTime)

    if (hitFlash > 0f) {
        val strength = (hitFlash / 0.09f).coerceIn(0f, 1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.6f * strength), Color.Transparent),
                center = center,
                radius = bw * 0.95f
            ),
            radius = bw * 0.95f,
            center = center
        )
    }

    if (showHealth) drawBossHealthBar(cx, cy, bw, bh, boss)
}

private fun DrawScope.drawBossCore(
    center: Offset,
    radius: Float,
    palette: BossPalette,
    pulse: Float,
    charge: Float,
    time: Float
) {
    drawCircle(palette.accent.copy(alpha = 0.3f * pulse), radius * 2.1f, center)
    drawCircle(palette.accent, radius * 1.32f, center)
    drawCircle(palette.core, radius, center)
    drawCircle(Color.White.copy(alpha = 0.8f), radius * 0.45f, center)
    drawChargeRings(center, radius, palette, charge, time)
}

/** The warning that a boss is about to fire. */
private fun DrawScope.drawChargeRings(center: Offset, radius: Float, palette: BossPalette, charge: Float, time: Float) {
    if (charge <= 0.55f) return
    val t = ((charge - 0.55f) / 0.45f).coerceIn(0f, 1f)
    drawCircle(
        color = palette.accent.copy(alpha = 0.85f * (1f - t) + 0.15f),
        radius = radius * (1.5f + t * 1.4f),
        center = center,
        style = Stroke(width = radius * 0.18f)
    )
    drawCircle(
        color = palette.accent.copy(alpha = 0.45f * (1f - t)),
        radius = radius * (1.15f + 0.4f * t + 0.06f * sin(time * 18f)),
        center = center,
        style = Stroke(width = radius * 0.10f)
    )
}

/** Level 1: a blunt ram with two forward prongs. */
private fun DrawScope.drawBreaker(p: BossPalette, pulse: Float) {
    mirrored {
        drawPath(polyline(0.58f, -0.5f, 1f, -0.46f, 0.94f, 0.6f, 0.8f, 1f, 0.66f, 0.58f, closed = true), HullShade)
        drawPath(polyline(0.7f, 0.62f, 0.9f, 0.62f, 0.8f, 1f, closed = true), p.accent)
    }
    facetHull(
        HullLit, HullShade, p.accent.copy(alpha = 0.8f), 0.022f,
        0f, -1f, 0.52f, -0.96f, 1.16f, -0.62f, 1.04f, -0.2f, 0.56f, 0f, 0.5f, 0.6f, 0.24f, 0.94f, 0f, 1f
    )
    drawPath(polyline(-0.86f, -0.66f, 0.86f, -0.66f, 0.7f, -0.4f, -0.7f, -0.4f, closed = true), HullDark)
    drawPath(polyline(-0.34f, 0.3f, 0.34f, 0.3f, 0.22f, 0.76f, -0.22f, 0.76f, closed = true), HullDark)
    for (x in listOf(-0.5f, -0.25f, 0.25f, 0.5f)) {
        drawLine(p.accent.copy(alpha = 0.5f + 0.5f * pulse), Offset(x - 0.07f, -0.53f), Offset(x + 0.07f, -0.53f), strokeWidth = 0.03f)
    }
}

/** Level 2: a thin hull with long swept wings that beat slowly and carry cannons at the tips. */
private fun DrawScope.drawWarden(p: BossPalette, pulse: Float, time: Float) {
    val beat = sin(time * 1.8f) * 0.08f
    mirrored {
        val wing = polyline(0.2f, -0.56f, 1.36f, -0.88f + beat, 1.3f, -0.5f + beat, 0.86f, -0.14f + beat * 0.5f, 0.24f, 0.28f, closed = true)
        drawPath(wing, Brush.linearGradient(listOf(HullLit, HullDark), start = Offset(0.2f, -0.5f), end = Offset(1.3f, 0f)))
        drawPath(wing, p.accent.copy(alpha = 0.75f), style = Stroke(0.02f, join = StrokeJoin.Round))
        drawLine(HullDark, Offset(0.48f, -0.5f + beat * 0.3f), Offset(0.6f, -0.1f), strokeWidth = 0.022f)
        drawLine(HullDark, Offset(0.82f, -0.62f + beat * 0.6f), Offset(0.92f, -0.22f + beat * 0.5f), strokeWidth = 0.022f)
        drawRoundRect(HullShade, Offset(1.16f, -0.62f + beat), Size(0.14f, 0.62f), CornerRadius(0.04f))
        drawRect(p.accent, Offset(1.16f, -0.08f + beat), Size(0.14f, 0.06f))
    }
    facetHull(
        HullLit, HullShade, p.accent.copy(alpha = 0.8f), 0.02f,
        0f, -1f, 0.18f, -0.74f, 0.27f, 0.16f, 0.12f, 0.82f, 0f, 1f
    )
    drawLine(p.accent.copy(alpha = pulse), Offset(0f, -0.8f), Offset(0f, -0.3f), strokeWidth = 0.03f)
}

/** Level 3: a heavy carrier with hangar bays along each flank and drones ready to launch. */
private fun DrawScope.drawCarrier(p: BossPalette, pulse: Float, time: Float) {
    facetHull(
        HullLit, HullShade, p.accent.copy(alpha = 0.8f), 0.022f,
        0f, -1f, 0.62f, -0.92f, 1.02f, -0.44f, 1.06f, 0.3f, 0.72f, 0.8f, 0.3f, 1f, 0f, 0.92f
    )
    mirrored {
        for (i in 0..2) {
            val y = -0.52f + i * 0.36f
            drawRoundRect(HullDark, Offset(0.44f, y), Size(0.5f, 0.22f), CornerRadius(0.04f))
            drawRect(p.accent.copy(alpha = 0.4f + 0.5f * pulse), Offset(0.48f, y + 0.17f), Size(0.42f, 0.025f))
            val out = 0.5f + 0.5f * sin(time * 1.4f + i * 1.9f)
            val x = 0.56f + out * 0.2f
            drawPath(polyline(x - 0.1f, y + 0.05f, x + 0.1f, y + 0.05f, x, y + 0.17f, closed = true), HullLit)
        }
    }
    drawPath(polyline(-0.24f, -0.8f, 0.24f, -0.8f, 0.2f, 0.74f, 0f, 0.84f, -0.2f, 0.74f, closed = true), HullDark)
}

/** Level 4: a core held inside counter-rotating armour rings. */
private fun DrawScope.drawSentinel(center: Offset, bw: Float, p: BossPalette, time: Float) {
    val outer = bw * 0.64f
    val inner = bw * 0.4f
    val box = Offset(center.x - outer, center.y - outer)
    repeat(4) { i ->
        val start = time * 40f + i * 90f + 12f
        drawArc(HullShade, start, 66f, false, box, Size(outer * 2f, outer * 2f), style = Stroke(bw * 0.2f))
        drawArc(p.accent, start, 66f, false, box, Size(outer * 2f, outer * 2f), style = Stroke(bw * 0.024f))
    }
    val innerBox = Offset(center.x - inner, center.y - inner)
    repeat(3) { i ->
        val start = -time * 60f + i * 120f
        drawArc(HullLit, start, 88f, false, innerBox, Size(inner * 2f, inner * 2f), style = Stroke(bw * 0.09f, cap = StrokeCap.Round))
    }
    repeat(8) { i ->
        val a = time * 1.2f + i * 0.785f
        val from = bw * 0.14f
        val to = bw * 0.3f
        drawLine(
            p.accent.copy(alpha = 0.35f + 0.25f * sin(time * 3f + i)),
            center + Offset(cos(a) * from, sin(a) * from),
            center + Offset(cos(a) * to, sin(a) * to),
            strokeWidth = bw * 0.02f
        )
    }
    drawCircle(HullShade, bw * 0.2f, center)
    drawCircle(HullDark, bw * 0.16f, center)
}
