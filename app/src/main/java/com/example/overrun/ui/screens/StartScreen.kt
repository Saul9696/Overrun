package com.example.overrun.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.overrun.ui.components.GameButtonStyle
import com.example.overrun.ui.components.GameButton
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.overrun.ui.components.LocalReduceMotion
import com.example.overrun.ui.components.drawDreadnought
import com.example.overrun.ui.components.drawMenuMoon
import com.example.overrun.ui.components.drawMenuPlanet
import com.example.overrun.ui.components.drawOverrunLogo
import com.example.overrun.ui.components.drawOverrunShip
import com.example.overrun.ui.components.drawSparkShip
import com.example.overrun.ui.components.logoHeightFor
import com.example.overrun.ui.components.softGlow
import com.example.overrun.ui.components.withLayerAlpha
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Colour the launch animation ends on; the app fades from it into the next screen. */
val LaunchFlashColor = Color(0xFFDFF4FF)

private const val INTRO_MS = 3000
private const val LAUNCH_MS = 1150
private const val LOGO_REST_Y = 0.14f
private const val LOGO_SPLASH_Y = 0.46f

private val IceBlue = Color(0xFFA9DCF7)

private class MenuStar(
    val x: Float,
    val y: Float,
    val radius: Float,
    val alpha: Float,
    val speed: Float,
    val depth: Float,
    val phase: Float,
    val color: Color
)

private class Mote(val x: Float, val y: Float, val length: Float, val speed: Float)

private class Escort(val x: Float, val y: Float, val size: Float, val depth: Float)

private val MenuEscorts = listOf(
    Escort(x = 0.14f, y = 0.45f, size = 0.048f, depth = 0.04f),
    Escort(x = 0.86f, y = 0.43f, size = 0.054f, depth = 0.046f),
    Escort(x = 0.8f, y = 0.53f, size = 0.034f, depth = 0.03f)
)

private val menuStars: List<MenuStar> = Random(7).let { random ->
    val tints = listOf(Color.White, Color.White, Color(0xFFBBDEFB), Color(0xFFFFF3D6), Color(0xFFB2EBF2))
    List(130) { i ->
        val layer = i % 3
        MenuStar(
            x = random.nextFloat(),
            y = random.nextFloat(),
            radius = 1.1f + layer * 0.9f + random.nextFloat() * 0.8f,
            alpha = 0.3f + layer * 0.2f + random.nextFloat() * 0.2f,
            speed = 0.003f + layer * 0.007f,
            depth = 0.006f + layer * 0.008f,
            phase = random.nextFloat() * 6.28f,
            color = tints[i % tints.size]
        )
    }
}

private val menuMotes: List<Mote> = Random(11).let { random ->
    List(12) {
        Mote(
            x = random.nextFloat(),
            y = random.nextFloat(),
            length = 0.012f + random.nextFloat() * 0.02f,
            speed = 0.05f + random.nextFloat() * 0.05f
        )
    }
}

private fun segment(value: Float, start: Float, end: Float): Float =
    ((value - start) / (end - start)).coerceIn(0f, 1f)

private fun smooth(value: Float): Float = value * value * (3f - 2f * value)

private fun easeOut(value: Float): Float {
    val inverse = 1f - value
    return 1f - inverse * inverse * inverse
}

private fun lerp(start: Float, end: Float, amount: Float): Float = start + (end - start) * amount

private fun wrap(value: Float): Float = ((value % 1f) + 1f) % 1f

@Composable
fun StartScreen(
    onPlay: () -> Unit,
    onEndless: () -> Unit,
    onSettings: () -> Unit,
    endlessBest: Int = 0,
    endlessBestStage: Int = 0,
    playIntro: Boolean = false,
    onIntroFinished: () -> Unit = {},
    onLaunchStart: () -> Unit = {}
) {
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val intro = remember { Animatable(if (playIntro && !reduceMotion) 0f else 1f) }
    val launch = remember { Animatable(0f) }
    var launching by remember { mutableStateOf(false) }
    val finishIntro by rememberUpdatedState(onIntroFinished)

    var time by remember { mutableFloatStateOf(0f) }
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }
    val tiltTarget = rememberTiltTarget(enabled = !reduceMotion)

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            tiltX = 0f
            tiltY = 0f
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val delta = min((nanos - lastNanos) / 1_000_000_000f, 0.05f)
                    time += delta
                    val follow = min(delta * 5f, 1f)
                    tiltX += (tiltTarget[0] + sin(time * 0.21f) * 0.3f - tiltX) * follow
                    tiltY += (tiltTarget[1] + cos(time * 0.17f) * 0.2f - tiltY) * follow
                }
                lastNanos = nanos
            }
        }
    }

    LaunchedEffect(Unit) {
        launch { intro.animateTo(1f, tween(INTRO_MS, easing = LinearEasing)) }
        snapshotFlow { intro.value }.first { it >= 1f }
        finishIntro()
    }

    val startLaunch: (() -> Unit) -> Unit = { destination ->
        if (!launching) {
            launching = true
            onLaunchStart()
            scope.launch {
                launch.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = if (reduceMotion) 350 else LAUNCH_MS,
                        easing = if (reduceMotion) LinearEasing else FastOutLinearInEasing
                    )
                )
                destination()
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF03050C))
    ) {
        val logoWidth = min(maxWidth.value * 0.84f, maxHeight.value * 0.6f)
        val taglineTop = maxHeight * LOGO_REST_Y + (logoHeightFor(logoWidth) / 2f).dp + 16.dp

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = "Overrun" }
                .pointerInput(Unit) {
                    detectTapGestures {
                        if (intro.value < 1f) {
                            scope.launch { intro.animateTo(1f, tween(350)) }
                        }
                    }
                }
        ) {
            drawMenuScene(
                time = time,
                tiltX = tiltX,
                tiltY = tiltY,
                intro = intro.value,
                launch = launch.value,
                reduceMotion = reduceMotion
            )
        }

        val uiAlpha: () -> Float = {
            segment(intro.value, 0.86f, 1f) * (1f - segment(launch.value, 0f, 0.22f))
        }

        Text(
            text = "SURVIVE THE ONSLAUGHT",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 4.sp,
            color = IceBlue,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = taglineTop)
                .graphicsLayer { alpha = uiAlpha() * 0.85f }
        )

        SettingsGear(
            enabled = intro.value >= 0.9f && !launching,
            onClick = onSettings,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 6.dp, end = 10.dp)
                .graphicsLayer { alpha = uiAlpha() }
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
                .graphicsLayer { alpha = uiAlpha() },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom
        ) {
            val ready = intro.value >= 0.9f && !launching
            MenuChoice(
                title = "Play",
                caption = "STORY  ·  5 LEVELS",
                primary = true,
                enabled = ready,
                onClick = { startLaunch(onPlay) }
            )
            Spacer(modifier = Modifier.height(10.dp))
            MenuChoice(
                title = "Endless",
                caption = if (endlessBest > 0) "BEST $endlessBest  ·  STAGE $endlessBestStage" else "HOW LONG CAN YOU HOLD?",
                primary = false,
                enabled = ready,
                onClick = { startLaunch(onEndless) }
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Drag to move  ·  Guns auto-fire  ·  Tap bomb to clear",
                fontSize = 11.sp,
                color = IceBlue.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )
        }
    }
}

/** One of the main menu's two choices: a wide slab with a title, a caption and an arrow. */
@Composable
private fun MenuChoice(title: String, caption: String, primary: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp)
    val ink = if (primary) Color(0xFF1F1000) else Color.White
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .width(280.dp)
            .height(62.dp)
            .graphicsLayer {
                val scale = if (pressed) 0.97f else 1f
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                if (primary) {
                    Brush.verticalGradient(listOf(Color(0xFFFFC56B), Color(0xFFFF9800), Color(0xFFF57C00)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF263160), Color(0xFF1A2248)))
                }
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        if (!primary) {
            Box(modifier = Modifier.width(4.dp).fillMaxHeight().background(Color(0xFFFF9800)))
        }
        Column(modifier = Modifier.weight(1f).padding(start = 20.dp)) {
            Text(
                text = title.uppercase(),
                color = ink,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 4.sp
            )
            Text(
                text = caption,
                color = if (primary) ink.copy(alpha = 0.7f) else IceBlue.copy(alpha = 0.8f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.5.sp
            )
        }
        Canvas(modifier = Modifier.padding(end = 20.dp).size(14.dp)) {
            val path = Path().apply {
                moveTo(size.width * 0.3f, 0f)
                lineTo(size.width * 0.85f, size.height / 2f)
                lineTo(size.width * 0.3f, size.height)
            }
            drawPath(
                path,
                if (primary) ink else Color(0xFFFFB74D),
                style = Stroke(size.width * 0.18f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
private fun SettingsGear(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(Color(0x59101626))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Settings" }
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val c = center
            val outer = size.minDimension * 0.5f
            val tooth = outer * 0.22f
            for (i in 0 until 8) {
                rotate(i * 45f, pivot = c) {
                    drawRoundRect(
                        IceBlue,
                        Offset(c.x - tooth / 2f, c.y - outer),
                        Size(tooth, outer * 0.4f),
                        CornerRadius(tooth * 0.2f)
                    )
                }
            }
            drawCircle(IceBlue, outer * 0.7f, c)
            drawCircle(Color(0xFF101626), outer * 0.3f, c)
        }
    }
}

/**
 * Device tilt as a live (x, y) pair in -1..1, measured against how the phone is usually held.
 * The sensor only runs while the screen is resumed.
 */
@Composable
internal fun rememberTiltTarget(enabled: Boolean): FloatArray {
    val target = remember { FloatArray(2) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(enabled, lifecycleOwner) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (!enabled || manager == null || sensor == null) {
            target[0] = 0f
            target[1] = 0f
            return@DisposableEffect onDispose { }
        }

        val listener = object : SensorEventListener {
            private var restX = Float.NaN
            private var restY = Float.NaN

            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                if (restX.isNaN()) {
                    restX = x
                    restY = y
                }
                restX += (x - restX) * 0.01f
                restY += (y - restY) * 0.01f
                target[0] = ((restX - x) / 3f).coerceIn(-1f, 1f)
                target[1] = ((y - restY) / 3f).coerceIn(-1f, 1f)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        val observer = object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) {
                manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
            }

            override fun onPause(owner: LifecycleOwner) {
                manager.unregisterListener(listener)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            manager.unregisterListener(listener)
        }
    }
    return target
}

private fun DrawScope.drawMenuScene(
    time: Float,
    tiltX: Float,
    tiltY: Float,
    intro: Float,
    launch: Float,
    reduceMotion: Boolean
) {
    val w = size.width
    val h = size.height
    val world = smooth(segment(intro, 0.5f, 0.84f))
    val flight = if (reduceMotion) 0f else launch

    // Each layer shifts by its depth, so nearer things slide further when the phone tilts.
    fun shiftX(depth: Float) = tiltX * w * depth
    fun shiftY(depth: Float) = tiltY * w * depth

    withLayerAlpha(world) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF050818), Color(0xFF0B1038), Color(0xFF1C1560)),
                endY = h * 0.8f
            )
        )
        softGlow(
            Offset(w * 0.86f + shiftX(0.01f), h * 0.30f + shiftY(0.01f)),
            w * 0.72f,
            Color(0xFF6A2AA8),
            0.20f
        )
        softGlow(
            Offset(w * 0.08f + shiftX(0.01f), h * 0.56f + shiftY(0.01f)),
            w * 0.66f,
            Color(0xFF0F7F9E),
            0.16f
        )
    }

    val starAlpha = smooth(segment(intro, 0f, 0.22f))
    val warp = flight * flight
    for (star in menuStars) {
        val y = wrap(star.y + time * star.speed + warp * star.depth * 90f) * h + shiftY(star.depth)
        val x = wrap(star.x + tiltX * star.depth) * w
        val twinkle = 0.72f + 0.28f * sin(time * 1.3f + star.phase)
        val color = star.color.copy(alpha = star.alpha * twinkle * starAlpha)
        val streak = warp * h * star.depth * 22f
        if (streak > 1f) {
            drawLine(color, Offset(x, y), Offset(x, y - streak), strokeWidth = star.radius * 1.3f)
        } else {
            drawCircle(color, star.radius, Offset(x, y))
        }
    }

    val swarm = easeOut(segment(intro, 0.62f, 1f))
    val scatter = smooth(segment(flight, 0f, 0.7f))
    val swarmAlpha = swarm * (1f - scatter)
    val swarmDrop = (1f - swarm) * -h * 0.14f

    withLayerAlpha(world) {
        drawMenuMoon(
            Offset(w * 0.13f + shiftX(0.012f), h * 0.635f + shiftY(0.012f)),
            w * 0.042f
        )
    }

    // The flagship hangs in the sky ahead of Kade and pulls away as he launches.
    withLayerAlpha(swarmAlpha) {
        drawDreadnought(
            cx = w * 0.5f + shiftX(0.024f),
            cy = h * 0.315f + sin(time * 0.5f) * h * 0.004f + shiftY(0.024f) + swarmDrop - scatter * h * 0.14f,
            unit = w * 0.14f,
            time = time
        )
    }

    val planetRadius = h * 0.66f
    val planetRise = (1f - world) * h * 0.16f
    withLayerAlpha(world) {
        drawMenuPlanet(
            center = Offset(w * 0.5f + shiftX(0.014f), h * 0.755f + planetRadius + planetRise + shiftY(0.014f)),
            radius = planetRadius,
            time = time
        )
    }

    withLayerAlpha(swarmAlpha) {
        for ((index, escort) in MenuEscorts.withIndex()) {
            val side = if (escort.x < 0.5f) -1f else 1f
            drawOverrunShip(
                cx = w * escort.x + shiftX(escort.depth) + side * scatter * w * 0.5f,
                cy = h * escort.y + sin(time * 0.9f + index * 2f) * h * 0.007f + shiftY(escort.depth) + swarmDrop,
                unit = w * escort.size,
                time = time,
                phase = index.toFloat()
            )
        }
    }

    val shipArrive = easeOut(segment(intro, 0.54f, 0.96f))
    val shipUnit = min(w * 0.17f, h * 0.086f)
    val hover = sin(time * 1.5f) * h * 0.005f
    val dip = sin(segment(flight, 0f, 0.3f) * 3.1416f) * h * 0.022f
    val climb = segment(flight, 0.16f, 1f).let { it * it * it } * h * 1.15f
    val shipY = h * 0.585f + hover + (1f - shipArrive) * h * 0.55f + dip - climb + shiftY(0.06f)
    if (shipArrive > 0f) {
        drawSparkShip(
            cx = w * 0.5f + shiftX(0.06f),
            cy = shipY,
            unit = shipUnit,
            time = time,
            thrust = 1f + (1f - shipArrive) * 0.9f + segment(flight, 0f, 0.35f) * 1.5f,
            degrees = 0f
        )
    }

    withLayerAlpha(world * 0.5f) {
        for (mote in menuMotes) {
            val y = wrap(mote.y + time * mote.speed + warp * 4f) * h + shiftY(0.09f)
            val x = wrap(mote.x + tiltX * 0.09f) * w
            drawLine(
                IceBlue.copy(alpha = 0.34f),
                Offset(x, y),
                Offset(x, y - (mote.length + warp * 0.2f) * h),
                strokeWidth = 2f
            )
        }
    }

    withLayerAlpha(world) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xCC03050C), Color.Transparent),
                startY = 0f,
                endY = h * 0.34f
            ),
            size = Size(w, h * 0.34f)
        )
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color.Transparent, Color(0xB303050C)),
                startY = h * 0.72f,
                endY = h
            ),
            topLeft = Offset(0f, h * 0.72f),
            size = Size(w, h * 0.28f)
        )
    }

    val logoWidth = min(w * 0.84f, h * 0.6f)
    val glide = smooth(segment(intro, 0.5f, 0.82f))
    val logoY = lerp(LOGO_SPLASH_Y, LOGO_REST_Y, glide) * h
    withLayerAlpha(1f - segment(flight, 0.55f, 0.95f)) {
        drawOverrunLogo(
            center = Offset(w * 0.5f + shiftX(0.008f), logoY + shiftY(0.008f)),
            width = logoWidth,
            reveal = segment(intro, 0.05f, 0.3f),
            sweep = segment(intro, 0.27f, 0.47f),
            time = time
        )
    }

    val loaderAlpha = segment(intro, 0.05f, 0.12f) * (1f - segment(intro, 0.46f, 0.52f))
    if (loaderAlpha > 0f) {
        val trackWidth = logoWidth * 0.42f
        val trackLeft = (w - trackWidth) / 2f
        val trackTop = logoY + logoHeightFor(logoWidth) / 2f + h * 0.04f
        val trackHeight = 5f
        drawRoundRect(
            color = Color.White.copy(alpha = 0.14f * loaderAlpha),
            topLeft = Offset(trackLeft, trackTop),
            size = Size(trackWidth, trackHeight),
            cornerRadius = CornerRadius(trackHeight)
        )
        drawRoundRect(
            color = Color(0xFFFFB74D).copy(alpha = loaderAlpha),
            topLeft = Offset(trackLeft, trackTop),
            size = Size(trackWidth * smooth(segment(intro, 0.07f, 0.46f)), trackHeight),
            cornerRadius = CornerRadius(trackHeight)
        )
    }

    val flash = segment(launch, 0.76f, 1f)
    if (flash > 0f) {
        drawRect(LaunchFlashColor.copy(alpha = flash * flash))
    }
}
