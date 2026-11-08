package com.example.overrun.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.overrun.ui.components.LanternGlow
import com.example.overrun.ui.components.LocalReduceMotion
import com.example.overrun.ui.components.ScarfOrange
import com.example.overrun.ui.components.drawScarfRibbon
import com.example.overrun.ui.components.softGlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// After the flagship falls: Spark spools up, jumps, crosses warp space and arrives within sight
// of the arks. Every bright moment ramps up and down over a fraction of a second; nothing strobes.

private const val CALM_END = 1.3f
private const val SPOOL_END = 2.7f
private const val JUMP_END = 3.05f
private const val TUNNEL_END = 5.5f
const val WARP_SECONDS = 7.2f

private val WarpBlue = Color(0xFF8FD8FF)
private val WarpViolet = Color(0xFF9A7BFF)

private class WarpStar(val x: Float, val y: Float, val z0: Float, val tint: Float)

private val warpStars: List<WarpStar> = Random(23).let { random ->
    List(240) {
        var x: Float
        var y: Float
        do {
            x = random.nextFloat() * 2f - 1f
            y = random.nextFloat() * 2f - 1f
        } while (x * x + y * y < 0.012f)
        WarpStar(x, y, random.nextFloat(), random.nextFloat())
    }
}

private fun seg(value: Float, start: Float, end: Float): Float = ((value - start) / (end - start)).coerceIn(0f, 1f)

private fun smooth(value: Float): Float = value * value * (3f - 2f * value)

/** How fast the stars rush toward us at a given moment of the sequence. */
private fun warpSpeed(t: Float): Float = when {
    t < CALM_END -> 0.035f
    t < SPOOL_END -> 0.035f + 0.3f * smooth(seg(t, CALM_END, SPOOL_END))
    t < JUMP_END -> 0.33f + 2.2f * smooth(seg(t, SPOOL_END, JUMP_END))
    t < TUNNEL_END -> 2.5f
    else -> 0.04f + 2.46f * (1f - smooth(seg(t, TUNNEL_END, TUNNEL_END + 1.1f)))
}

@Composable
fun WarpScene(onFinished: () -> Unit) {
    val reduceMotion = LocalReduceMotion.current
    val finish by rememberUpdatedState(onFinished)
    var time by remember { mutableFloatStateOf(0f) }
    var travel by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var last = 0L
        var done = false
        while (!done) {
            withFrameNanos { nanos ->
                if (last != 0L) {
                    val delta = min((nanos - last) / 1_000_000_000f, 0.05f)
                    time += if (reduceMotion) delta * 2f else delta
                    travel += warpSpeed(time) * delta
                }
                last = nanos
            }
            if (time >= WARP_SECONDS) done = true
        }
        finish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF02030A))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = "Skip"
            ) { finish() }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawWarp(time, travel, reduceMotion)
        }
        Caption(
            text = "The sky above Solenne is clear.",
            alpha = { seg(time, 0.3f, 0.8f) * (1f - seg(time, CALM_END, CALM_END + 0.4f)) }
        )
        Caption(
            text = "Spark turns toward the arks.",
            alpha = { seg(time, TUNNEL_END + 0.5f, TUNNEL_END + 1f) }
        )
        Text(
            text = "TAP TO SKIP",
            color = Color.White.copy(alpha = 0.35f),
            fontSize = 10.sp,
            letterSpacing = 2.sp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 14.dp)
        )
    }
}

@Composable
private fun Caption(text: String, alpha: () -> Float) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Text(
            text = text,
            color = Color(0xFFEAF3FF),
            fontSize = 17.sp,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 64.dp)
                .graphicsLayer { this.alpha = alpha() }
        )
    }
}

private fun DrawScope.drawWarp(t: Float, travel: Float, reduceMotion: Boolean) {
    val w = size.width
    val h = size.height
    val vanish = Offset(w * 0.5f, h * 0.34f)
    val spool = smooth(seg(t, CALM_END, SPOOL_END))
    val tunnel = smooth(seg(t, SPOOL_END + 0.2f, JUMP_END)) * (1f - smooth(seg(t, TUNNEL_END, TUNNEL_END + 1f)))
    val arrive = smooth(seg(t, TUNNEL_END, WARP_SECONDS - 0.3f))
    val speed = warpSpeed(t)

    drawRect(
        Brush.radialGradient(
            listOf(lerp(Color(0xFF0A0E26), Color(0xFF1A1450), tunnel), Color(0xFF02030A)),
            center = vanish,
            radius = h * 0.75f
        )
    )

    drawTunnel(vanish, t, travel, tunnel)

    // Stars rushing past in perspective: each is drawn as a streak from where it was a moment ago.
    val scale = w * 0.5f
    val streakDepth = 0.0015f + (speed - 0.035f).coerceAtLeast(0f) * 0.32f
    for ((i, star) in warpStars.withIndex()) {
        val depth = 0.02f + 0.98f * (1f - ((star.z0 + travel) % 1f))
        val tailDepth = min(1f, depth + streakDepth)
        val head = vanish + Offset(star.x, star.y * 0.9f) * (scale / depth)
        val tail = vanish + Offset(star.x, star.y * 0.9f) * (scale / tailDepth)
        if (head.x < -w * 0.2f || head.x > w * 1.2f || head.y < -h * 0.2f || head.y > h * 1.2f) continue
        val near = 1f - depth
        val color = lerp(Color.White, if (i % 2 == 0) WarpBlue else WarpViolet, star.tint * (0.3f + 0.7f * tunnel))
        val alpha = (0.15f + 0.85f * near * near) * (0.6f + 0.4f * (1f - arrive * 0.5f))
        drawLine(
            color.copy(alpha = alpha.coerceIn(0f, 1f)),
            tail,
            head,
            strokeWidth = (1f + 2.6f * near).dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    drawArrival(vanish, arrive, t)
    drawShip(t, spool, tunnel, reduceMotion)

    // The jump itself: a soft wash of light that rises and falls over half a second.
    val flash = sin(PI.toFloat() * seg(t, SPOOL_END - 0.05f, JUMP_END + 0.15f)).coerceAtLeast(0f)
    if (flash > 0f && !reduceMotion) {
        drawRect(Color(0xFFDFF2FF).copy(alpha = 0.32f * flash))
    }

    drawRect(
        Brush.radialGradient(
            0.55f to Color.Transparent,
            1f to Color(0xCC000000),
            center = Offset(w / 2f, h / 2f),
            radius = h * 0.7f
        )
    )
}

/** Rings of the warp tunnel sliding past, with a slow swirl of light at its far end. */
private fun DrawScope.drawTunnel(vanish: Offset, t: Float, travel: Float, strength: Float) {
    if (strength <= 0.01f) return
    val w = size.width
    softGlow(vanish, w * 0.9f, WarpViolet, 0.22f * strength)
    softGlow(vanish, w * 0.35f, WarpBlue, 0.4f * strength)
    softGlow(vanish, w * 0.08f, Color.White, 0.8f * strength)

    rotate(t * 40f, pivot = vanish) {
        drawCircle(
            Brush.sweepGradient(
                listOf(
                    Color.Transparent, WarpBlue.copy(alpha = 0.16f * strength), Color.Transparent,
                    WarpViolet.copy(alpha = 0.14f * strength), Color.Transparent
                ),
                center = vanish
            ),
            radius = w * 1.1f,
            center = vanish
        )
    }

    for (i in 0 until 9) {
        val depth = 0.04f + 0.96f * (1f - ((i / 9f + travel * 0.7f) % 1f))
        val radius = w * 0.09f / depth
        val near = 1f - depth
        drawOval(
            color = (if (i % 2 == 0) WarpBlue else WarpViolet).copy(alpha = 0.22f * strength * near),
            topLeft = vanish - Offset(radius, radius * 0.9f),
            size = Size(radius * 2f, radius * 1.8f),
            style = Stroke((1f + 5f * near).dp.toPx())
        )
    }
}

/** A world rising out of the dark where the tunnel ends, with the arks' lights around it. */
private fun DrawScope.drawArrival(vanish: Offset, arrive: Float, t: Float) {
    if (arrive <= 0f) return
    val w = size.width
    val center = vanish + Offset(0f, -w * 0.02f * arrive)
    val radius = w * (0.015f + 0.13f * arrive)
    val sun = center + Offset(-radius * 0.75f, -radius * 0.8f)

    softGlow(center, radius * 2.6f, Color(0xFF4A6AC8), 0.22f * arrive)
    // The night side: a dark disc, then the sunlit edge where dawn is breaking.
    drawCircle(Color(0xFF0A1028), radius, center, alpha = arrive)
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFF8FB8F0), Color(0xFF3C5A9A), Color(0x00102040)),
            center = sun,
            radius = radius * 1.5f
        ),
        radius,
        center,
        alpha = arrive
    )
    drawArc(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFE2B8), Color(0xFFFFB27A), Color(0x00FFB27A)),
            center = sun,
            radius = radius * 1.6f
        ),
        startAngle = 160f,
        sweepAngle = 120f,
        useCenter = false,
        topLeft = center - Offset(radius, radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(radius * 0.07f),
        alpha = arrive
    )
    softGlow(sun, radius * 0.9f, Color(0xFFFFC890), 0.35f * arrive)

    // The arks, small lights orbiting the world.
    for (k in 0 until 3) {
        val angle = -0.6f + k * 0.9f + t * 0.12f
        val orbit = radius * 1.7f
        val spot = center + Offset(cos(angle) * orbit, sin(angle) * orbit * 0.35f)
        val twinkle = 0.7f + 0.3f * sin(t * 2f + k)
        softGlow(spot, w * 0.018f, LanternGlow, 0.85f * arrive * twinkle)
        drawCircle(Color(0xFFFFF0C8).copy(alpha = arrive), w * 0.003f, spot)
    }
}

private fun DrawScope.drawShip(t: Float, spool: Float, tunnel: Float, reduceMotion: Boolean) {
    val w = size.width
    val h = size.height
    // A tremble while the drive spools up, a lurch forward at the jump, then steady flight.
    val tremble = if (reduceMotion) 0f else spool * (1f - tunnel) * w * 0.004f
    val lurch = sin(PI.toFloat() * seg(t, SPOOL_END, JUMP_END + 0.3f)).coerceAtLeast(0f)
    val arrive = smooth(seg(t, TUNNEL_END, WARP_SECONDS - 0.3f))
    val cx = w * 0.5f + sin(t * 61f) * tremble + sin(t * 0.7f) * w * 0.012f * (1f - arrive)
    // Seen from behind, flying away from us: it dips toward the vanishing point at the jump and
    // shrinks into the distance on arrival.
    val cy = h * (0.68f - 0.05f * lurch - 0.14f * arrive) + sin(t * 47f) * tremble * 0.6f + sin(t * 1.4f) * h * 0.004f
    val unit = w * 0.2f * (1f - 0.12f * lurch) * (1f - 0.55f * arrive)
    val engine = spool * (1f - 0.6f * arrive) + tunnel * 0.4f
    val bank = sin(t * 0.9f) * 5f * (1f - arrive) + sin(t * 31f) * tremble * 0.2f

    val nozzle = Offset(cx, cy + unit * 0.06f)
    softGlow(nozzle, unit * (0.9f + 1.4f * engine), WarpBlue, 0.3f + 0.5f * engine)
    if (spool > 0f && t < JUMP_END) {
        val gather = (t * 2.4f) % 1f
        drawCircle(
            WarpBlue.copy(alpha = 0.5f * spool * (1f - gather)),
            unit * (1.6f - gather * 1.2f),
            nozzle,
            style = Stroke(2.dp.toPx())
        )
    }

    withTransform({
        rotate(bank, pivot = Offset(cx, cy))
    }) {
        drawSparkRear(cx, cy, unit, t * (1f + 3f * tunnel), engine)
    }
}

private val RearBone = Color(0xFFBDB6A4)
private val RearBoneDark = Color(0xFF7D7A70)
private val RearMetal = Color(0xFF4B525A)
private val RearMetalDark = Color(0xFF23272E)
private val RearPrimer = Color(0xFF8A4A2C)

/**
 * Spark seen from behind, as the camera follows it into warp: wings spread to the sides with a
 * slight lift, a tail fin, the back of the canopy, and the engine glowing straight at us.
 * Unit space: half wingspan about 1.3.
 */
private fun DrawScope.drawSparkRear(cx: Float, cy: Float, unit: Float, time: Float, engine: Float) {
    withTransform({
        translate(cx, cy)
        scale(unit, unit, pivot = Offset.Zero)
    }) {
        // Wings: the far, upper edge is the leading edge, catching the light.
        for (side in listOf(-1f, 1f)) {
            val wing = Path().apply {
                moveTo(side * 0.2f, -0.06f)
                lineTo(side * 1.22f, -0.22f)
                lineTo(side * 1.3f, -0.12f)
                lineTo(side * 0.22f, 0.13f)
                close()
            }
            drawPath(
                wing,
                Brush.verticalGradient(listOf(RearBone, RearBoneDark, RearMetalDark), startY = -0.22f, endY = 0.13f)
            )
            drawLine(Color.White.copy(alpha = 0.35f), Offset(side * 0.2f, -0.06f), Offset(side * 1.22f, -0.22f), strokeWidth = 0.02f)
            if (side > 0f) {
                drawPath(
                    Path().apply {
                        moveTo(0.55f, -0.11f)
                        lineTo(0.85f, -0.16f)
                        lineTo(0.88f, -0.04f)
                        lineTo(0.57f, 0.03f)
                        close()
                    },
                    RearPrimer
                )
            } else {
                drawOval(Color(0xFF1B1718).copy(alpha = 0.45f), Offset(-0.95f, -0.14f), Size(0.3f, 0.1f))
            }
            // Cannon at the wingtip, seen end-on.
            drawCircle(RearMetalDark, 0.07f, Offset(side * 1.26f, -0.16f))
            drawCircle(RearMetal, 0.045f, Offset(side * 1.26f, -0.16f))
            // Navigation lights.
            val beat = 0.4f + 0.6f * ((sin(time * 2.4f + side) + 1f) / 2f)
            val light = if (side < 0f) Color(0xFFFF5A4D) else Color(0xFF7FE8C8)
            softGlow(Offset(side * 1.3f, -0.12f), 0.12f, light, 0.6f * beat)
            drawCircle(light.copy(alpha = beat), 0.025f, Offset(side * 1.3f, -0.12f))
        }

        // Tail fin rising from the top of the hull.
        drawPath(
            Path().apply {
                moveTo(-0.05f, -0.3f)
                lineTo(-0.02f, -0.68f)
                lineTo(0.06f, -0.68f)
                lineTo(0.07f, -0.3f)
                close()
            },
            Brush.horizontalGradient(listOf(RearBone, RearBoneDark), startX = -0.05f, endX = 0.07f)
        )

        // The hull's rear: a rounded body, lit from above.
        drawOval(
            Brush.verticalGradient(listOf(RearBone, RearBoneDark, RearMetalDark), startY = -0.36f, endY = 0.34f),
            Offset(-0.3f, -0.36f),
            Size(0.6f, 0.7f)
        )
        // The back of the canopy, with Kade's helmet inside.
        drawArc(
            Brush.verticalGradient(listOf(Color(0xFF5A7A8A), Color(0xFF142029)), startY = -0.42f, endY = -0.16f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(-0.18f, -0.42f),
            size = Size(0.36f, 0.36f)
        )
        drawCircle(Color(0xFF0B0E12), 0.09f, Offset(0f, -0.25f))
        drawArc(
            Color.White.copy(alpha = 0.3f),
            200f,
            90f,
            false,
            Offset(-0.15f, -0.39f),
            Size(0.3f, 0.3f),
            style = Stroke(0.02f)
        )
        // The scarf, knotted behind the canopy and streaming back toward us.
        drawRoundRect(
            ScarfOrange,
            Offset(-0.22f, -0.2f),
            Size(0.44f, 0.07f),
            CornerRadius(0.02f)
        )
        drawScarfRibbon(Offset(0.12f, -0.15f), 0.42f, 0.7f, 0.11f, time * 1.6f, wave = 0.16f)
        drawScarfRibbon(Offset(0.06f, -0.15f), 0.2f, 0.56f, 0.08f, time * 1.6f + 0.6f, wave = 0.12f)

        // The engine, seen straight on: a dark housing around a white-hot core.
        drawCircle(RearMetalDark, 0.2f, Offset(0f, 0.08f))
        drawCircle(RearMetal, 0.2f, Offset(0f, 0.08f), style = Stroke(0.03f))
        val heat = 0.55f + 0.45f * engine
        softGlow(Offset(0f, 0.08f), 0.28f + 0.2f * engine, WarpBlue, 0.9f * heat)
        drawCircle(Color(0xFFE4F6FF).copy(alpha = heat), 0.11f, Offset(0f, 0.08f))
        drawCircle(Color.White.copy(alpha = heat), 0.06f, Offset(0f, 0.08f))
    }
}
