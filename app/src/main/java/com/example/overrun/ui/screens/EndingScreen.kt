package com.example.overrun.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.overrun.ui.components.GameButton
import com.example.overrun.ui.components.GameButtonStyle
import com.example.overrun.ui.components.HandPose
import com.example.overrun.ui.components.LanternGlow
import com.example.overrun.ui.components.LocalReduceMotion
import com.example.overrun.ui.components.ScarfOrange
import com.example.overrun.ui.components.drawHand
import com.example.overrun.ui.components.drawKadeBust
import com.example.overrun.ui.components.drawMiraBust
import com.example.overrun.ui.components.drawOverrunLogo
import com.example.overrun.ui.components.drawSleeve
import com.example.overrun.ui.components.drawSparkShip
import com.example.overrun.ui.components.softGlow
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private val NewDusk = listOf(Color(0xFF13254F), Color(0xFF3C4F8A), Color(0xFFC98AA0), Color(0xFFFFC890))
private val NewNight = listOf(Color(0xFF080D24), Color(0xFF14204A), Color(0xFF3C3A72), Color(0xFF8A5A78))
private val KadeSleeve = Color(0xFF66745C)

internal fun DrawScope.drawEndingScene(index: Int, time: Float, tiltX: Float, tiltY: Float) {
    val camera = storyCamera(time, tiltX, tiltY)
    when (index) {
        0 -> drawAftermathScene(time, camera)
        1 -> drawAdriftScene(time, camera)
        2 -> drawNewShoreScene(time, camera)
        3 -> drawMovingStarScene(time, camera)
        else -> drawReunionScene(time, camera)
    }
}

private fun DrawScope.drawSolenneLimb(topY: Float) {
    val w = size.width
    val radius = size.height * 0.56f
    val planet = Offset(w * 0.32f, topY + radius)
    val outer = radius * 1.1f
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color.Transparent,
            0.89f to Color(0xFFFFB27A).copy(alpha = 0.55f),
            0.94f to Color(0xFFFF6A7A).copy(alpha = 0.16f),
            1f to Color.Transparent,
            center = planet,
            radius = outer
        ),
        radius = outer,
        center = planet
    )
    drawCircle(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF7A3A8C), Color(0xFF241B5C), Color(0xFF0A0A26)),
            startY = topY,
            endY = topY + radius * 0.3f
        ),
        radius = radius,
        center = planet
    )
}

// 1. The flagship is gone, and Spark tumbles with its engines dead.
private fun DrawScope.drawAftermathScene(time: Float, camera: StoryCamera) {
    val w = size.width
    val h = size.height
    val burst = Offset(w * 0.66f, h * 0.2f)
    val fade = 1f - progress(time, 0f, 8f) * 0.8f
    drawSky(listOf(Color(0xFF05060F), Color(0xFF0B0A22), Color(0xFF141238)), h * 0.8f)
    layer(camera, 0.012f) { drawStarfield(33, 90, h * 0.8f, 0.85f, time) }
    layer(camera, 0.03f) {
        softGlow(burst, w * 0.62f, Color(0xFFFF7A3C), 0.55f * fade)
        softGlow(burst, w * 0.2f, Color(0xFFFFE9B0), 0.9f * fade)
        val ring = easeOutCubic(progress(time, 0f, 7f))
        drawCircle(
            Color(0xFFFFC56B).copy(alpha = 0.4f * (1f - ring)),
            w * (0.2f + ring * 0.8f),
            burst,
            style = Stroke(w * 0.006f)
        )
        val random = Random(70)
        repeat(16) {
            val angle = random.nextFloat() * 6.28f
            val speed = 0.03f + random.nextFloat() * 0.05f
            val reach = w * (0.12f + time * speed)
            val piece = burst + Offset(sin(angle) * reach, cos(angle) * reach)
            val s = w * (0.012f + random.nextFloat() * 0.022f)
            rotate(time * 30f + it * 40f, pivot = piece) {
                drawPath(
                    Path().apply {
                        moveTo(piece.x, piece.y - s)
                        lineTo(piece.x + s, piece.y + s * 0.6f)
                        lineTo(piece.x - s * 0.8f, piece.y + s * 0.4f)
                        close()
                    },
                    Color(0xFF4A3C54)
                )
            }
        }
    }
    layer(camera, 0.05f) { drawSolenneLimb(h * 0.61f) }
    layer(camera, 0.11f) {
        val x = w * (0.4f - min(time, 14f) * 0.004f)
        val y = h * (0.42f + sin(time * 0.4f) * 0.006f)
        drawSparkShip(x, y, w * 0.13f, time * 0.25f, thrust = 0.02f, degrees = 24f + time * 2.4f)
        val spark = (time * 0.7f) % 1f
        if (spark < 0.12f) softGlow(Offset(x + w * 0.07f, y + w * 0.03f), w * 0.04f, Color(0xFFBFE8FF), 0.9f)
    }
}

// 2. Kade alone in the cockpit, with only the instrument light on him.
private fun DrawScope.drawAdriftScene(time: Float, camera: StoryCamera) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF04060F), Color(0xFF0A1024), Color(0xFF0E1630))))
    layer(camera, 0.02f) {
        val offset = time * h * 0.0016f
        withTransformDrift(offset) { drawStarfield(41, 110, h * 0.9f, 0.9f, time) }
    }
    layer(camera, 0.06f) {
        val frame = Color(0xFF2A303A)
        val canopy = Path().apply {
            moveTo(-w * 0.2f, h * 0.72f)
            cubicTo(w * 0.02f, h * 0.2f, w * 0.26f, h * 0.06f, w * 0.5f, h * 0.05f)
            cubicTo(w * 0.74f, h * 0.06f, w * 0.98f, h * 0.2f, w * 1.2f, h * 0.72f)
        }
        drawPath(canopy, frame, style = Stroke(w * 0.05f, cap = StrokeCap.Round))
        drawPath(canopy, Color(0xFF5A6474).copy(alpha = 0.5f), style = Stroke(w * 0.006f))
    }
    val flicker = 0.75f + 0.25f * sin(time * 2.3f) * sin(time * 7.1f)
    layer(camera, 0.11f) {
        softGlow(Offset(w * 0.56f, h * 0.68f), w * 0.5f, LanternGlow, 0.3f * flicker)
        drawKadeBust(
            w * 0.5f,
            h * 0.335f + sin(time * 0.8f) * h * 0.0016f,
            w * 0.13f,
            faceRight = true,
            rim = Color(0xFFBFDFFF),
            time = time,
            headDegrees = 9f,
            eyesClosed = true,
            scarf = 1f
        )
    }
    val blink = if ((time * 0.8f) % 1f < 0.5f) 1f else 0.2f
    layer(camera, 0.15f) {
        softGlow(Offset(w * 0.85f, h * 0.6f), w * 0.04f, Color(0xFFFF5A4D), 0.8f * blink)
        drawCircle(Color(0xFFFF5A4D).copy(alpha = blink), w * 0.006f, Offset(w * 0.85f, h * 0.6f))
    }
}

private inline fun DrawScope.withTransformDrift(offset: Float, block: DrawScope.() -> Unit) {
    val wrapped = offset % (size.height * 0.5f)
    drawContext.transform.translate(0f, wrapped)
    block()
    drawContext.transform.translate(0f, -wrapped)
}

private fun DrawScope.drawNewWorldBackdrop(time: Float, camera: StoryCamera, sky: List<Color>, dark: Float) {
    val w = size.width
    val h = size.height
    drawSky(sky, h * 0.56f)
    layer(camera, 0.015f) {
        drawStarfield(52, 60, h * 0.34f, 0.5f + dark * 0.5f, time)
        val moon = Path().apply { addOval(Rect(Offset(w * 0.72f, h * 0.17f), w * 0.05f)) }
        val shadow = Path().apply { addOval(Rect(Offset(w * 0.7f, h * 0.165f), w * 0.046f)) }
        drawPath(Path.combine(PathOperation.Difference, moon, shadow), Color(0xFFD9E4FF).copy(alpha = 0.9f))
    }
    layer(camera, 0.03f) {
        drawCloud(w * 0.24f + time * w * 0.005f, h * 0.36f, w * 0.7f, Color(0xFFFFD8C8).copy(alpha = 0.22f * (1f - dark)))
        drawRidge(h * 0.5f, h * 0.03f, 4.1f, lerp(Color(0xFF6A6FA8), Color(0xFF232A5A), dark))
    }
    layer(camera, 0.05f) {
        drawArk(w * 0.2f, h * 0.44f, w * 0.052f, time, flying = false)
        drawArk(w * 0.83f, h * 0.455f, w * 0.044f, time, flying = false)
        drawRidge(h * 0.54f, h * 0.018f, 1.7f, lerp(Color(0xFF45507F), Color(0xFF171C42), dark))
        drawTown(h * 0.55f, 0.9f, lerp(Color(0xFF3A3F6E), Color(0xFF1C1F46), dark), lerp(Color(0xFF2A2E58), Color(0xFF12142F), dark))
    }
}

// 3. The same hill, the same lantern, and an empty place beside her.
private fun DrawScope.drawNewShoreScene(time: Float, camera: StoryCamera) {
    val w = size.width
    val h = size.height
    drawNewWorldBackdrop(time, camera, NewDusk, 0f)
    layer(camera, 0.07f) {
        val rise = (time * 0.018f) % 1f
        drawSkyLantern(w * 0.47f + sin(time * 0.5f) * w * 0.012f, h * (0.6f - rise * 0.5f), w * 0.014f * (1f - rise * 0.5f), 1f - rise * rise)
    }
    layer(camera, 0.09f) {
        drawRidge(h * 0.665f, h * 0.022f, 0.4f, Color(0xFF232650), Color(0xFF0C0D24))
        softGlow(Offset(w * 0.5f, h * 0.63f), w * 0.3f, LanternGlow, 0.5f)
        drawSitterFromBehind(w * 0.55f, h * 0.668f, w * 0.044f, time, mira = true, scarf = false)
        drawSkyLantern(w * 0.465f, h * 0.648f, w * 0.019f, 1f)
    }
    layer(camera, 0.15f) {
        drawGrass(time, h * 0.74f, Color(0xFF0E0F28))
        drawFireflies(time)
    }
}

// 4. She looks up, and one light is not where it was.
private fun DrawScope.drawMovingStarScene(time: Float, camera: StoryCamera) {
    val w = size.width
    val h = size.height
    drawNewWorldBackdrop(time, camera, NewNight, 1f)
    val travel = easeOutCubic(progress(time, 0.8f, 11f))
    val light = Offset(w * (0.86f - travel * 0.2f), h * (0.08f + travel * 0.2f))
    layer(camera, 0.02f) {
        val pulse = 0.8f + 0.2f * sin(time * 5f)
        val tail = Offset(w * 0.2f, -h * 0.2f) * (0.25f * travel)
        drawLine(ScarfOrange.copy(alpha = 0.5f * travel), light, light + tail, strokeWidth = w * 0.004f, cap = StrokeCap.Round)
        softGlow(light, w * (0.03f + travel * 0.05f), ScarfOrange, 0.85f * pulse)
        drawCircle(Color(0xFFFFF0C8), w * (0.004f + travel * 0.004f), light)
    }
    layer(camera, 0.09f) {
        drawRidge(h * 0.665f, h * 0.022f, 0.4f, Color(0xFF12142F), Color(0xFF080918))
    }
    layer(camera, 0.13f) {
        val unit = w * 0.122f
        softGlow(Offset(w * 0.2f, h * 0.67f), w * 0.4f, LanternGlow, 0.4f)
        drawMiraBust(
            w * 0.31f,
            h * 0.43f,
            unit,
            faceRight = true,
            rim = Color(0xFFFFD9A8),
            time = time,
            headDegrees = -13f,
            tear = progress(time, 3f, 6f) * 0.8f
        )
        drawRidge(h * 0.725f, h * 0.012f, 2.2f, Color(0xFF12142F), Color(0xFF080918))
        drawSkyLantern(w * 0.09f, h * 0.665f, w * 0.03f, 1f)
    }
}

// 5. The same embrace as the promise, and the scarf comes home.
private fun DrawScope.drawReunionScene(time: Float, camera: StoryCamera) {
    val w = size.width
    val h = size.height
    drawSky(listOf(Color(0xFF241B5C), Color(0xFF7A3A8C), Color(0xFFE8707A), Color(0xFFFFC27A)), h * 0.6f)
    layer(camera, 0.02f) {
        drawStarfield(3, 30, h * 0.2f, 0.6f, time)
        softGlow(Offset(w * 0.5f, h * 0.5f), w * 0.8f, Color(0xFFFFD79A), 0.7f)
    }
    layer(camera, 0.05f) {
        drawRisingLanterns(time, 16, 1f)
        drawRidge(h * 0.6f, h * 0.022f, 2.6f, Color(0xFF5E2F78))
    }
    val together = easeOutCubic(progress(time, 0f, 3.6f))
    layer(camera, 0.1f) {
        val rim = Color(0xFFFFE2B8)
        val unit = w * 0.116f
        val kadeX = w * (0.72f - together * 0.09f)
        val kadeY = h * 0.25f
        val miraX = w * (0.28f + together * 0.075f)
        val miraY = h * 0.285f
        val breathe = sin(time * 1.1f) * h * 0.0012f

        // His far arm reaches around her, behind her shoulders.
        drawSleeve(
            Offset(kadeX - unit * 0.1f, kadeY + unit * 2.2f),
            Offset(kadeX - unit * 1.2f, kadeY + unit * 3.5f),
            Offset(miraX + unit * 0.2f, miraY + unit * 3f),
            unit * 0.9f,
            lerp(KadeSleeve, Color.Black, 0.2f)
        )
        drawKadeBust(
            kadeX,
            kadeY + breathe,
            unit,
            faceRight = false,
            rim = rim,
            time = time,
            headDegrees = 10f + together * 6f,
            eyesClosed = together > 0.7f,
            scarf = 1f
        )
        val knot = Offset(kadeX - unit * 0.34f, kadeY + unit * 1.82f)
        drawMiraBust(
            miraX,
            miraY + breathe * 1.3f,
            unit * 0.95f,
            faceRight = true,
            rim = rim,
            time = time,
            headDegrees = 12f + together * 3f,
            eyesClosed = together > 0.7f,
            tear = 1f
        )
        val shoulder = Offset(miraX - unit * 0.44f, miraY + unit * 2.14f)
        val elbow = Offset(miraX + unit * 0.9f, miraY + unit * 3.95f)
        val wrist = knot + Offset(-unit * 0.92f, unit * 0.62f)
        drawSleeve(shoulder, elbow, wrist, unit, MiraCloth, rim)
        drawHand(wrist, -24f, unit * 0.32f, HandPose.GRIP)
    }
    layer(camera, 0.13f) {
        drawRidge(h * 0.725f, h * 0.014f, 0.9f, Color(0xFF3A2160), Color(0xFF120B26))
    }
    layer(camera, 0.15f) {
        drawGrass(time, h * 0.78f, Color(0xFF120C26))
        drawFireflies(time)
    }
}

/** The last screen: the same hill as the first scene, both of them home. */
@Composable
fun EndCard(onMainMenu: () -> Unit) {
    val reduceMotion = LocalReduceMotion.current
    var time by remember { mutableFloatStateOf(STILL_SCENE_TIME) }
    val reveal = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (last != 0L) time += min((nanos - last) / 1_000_000_000f, 0.05f)
                last = nanos
            }
        }
    }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(2600, easing = LinearEasing)) }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF06070F))) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = (reveal.value * 2f).coerceAtMost(1f) }
        ) {
            drawHomeScene(time, storyCamera(time, 0f, 0f))
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xB3060814), Color.Transparent),
                    endY = size.height * 0.36f
                ),
                size = Size(size.width, size.height * 0.36f)
            )
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, Color(0xD9060814)),
                    startY = size.height * 0.72f
                ),
                topLeft = Offset(0f, size.height * 0.72f),
                size = Size(size.width, size.height * 0.28f)
            )
            drawOverrunLogo(
                center = Offset(size.width / 2f, size.height * 0.086f),
                width = size.width * 0.78f,
                reveal = progress(reveal.value, 0.3f, 0.8f),
                sweep = progress(reveal.value, 0.7f, 1f),
                time = time
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
                .graphicsLayer { alpha = progress(reveal.value, 0.7f, 1f) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "THE END",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 6.sp
            )
            Text(
                text = "The lanterns are still lit.",
                color = Color(0xFFFFE2B8),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            GameButton(
                text = "Main Menu",
                onClick = onMainMenu,
                style = GameButtonStyle.PRIMARY,
                enabled = reveal.value >= 0.7f,
                modifier = Modifier.width(240.dp)
            )
        }
    }
}
