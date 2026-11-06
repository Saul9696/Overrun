package com.example.overrun.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.overrun.game.Boss
import com.example.overrun.game.BossLaser
import com.example.overrun.game.bossSpawnTimeForLevel
import com.example.overrun.game.BossProjectile
import com.example.overrun.game.Enemy
import com.example.overrun.game.EnemyType
import com.example.overrun.game.EntitySize
import com.example.overrun.game.FloatingText
import com.example.overrun.game.GameState
import com.example.overrun.game.LevelTheme
import com.example.overrun.game.Particle
import com.example.overrun.game.PickupType
import com.example.overrun.game.TalentId
import com.example.overrun.game.allTalents
import com.example.overrun.game.themeForLevel
import com.example.overrun.ui.components.arcadeButton
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private data class StarData(
    val x: Float,
    val y: Float,
    val size: Float,
    val color: Color,
    val speed: Float,
    val alpha: Float,
    val depth: Float
)
private data class NebulaData(
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color,
    val drift: Float,
    val pulse: Float,
    val depth: Float
)
private data class WindStreak(
    val x: Float,
    val y: Float,
    val length: Float,
    val speed: Float,
    val alpha: Float,
    val thickness: Float,
    val depth: Float,
    val slant: Float,
    val colorSlot: Int
)
private data class Meteor(
    val startX: Float,
    val startY: Float,
    val angle: Float,
    val travel: Float,
    val length: Float,
    val delay: Float,
    val cycle: Float,
    val activePortion: Float,
    val thickness: Float,
    val colorSlot: Int
)

private val bulletColor = Color(0xFFFFF176)
private val piercingBulletColor = Color(0xFFCE93D8)

@Composable
fun GameScreen(
    state: GameState,
    onPlayerDrag: (Float, Float) -> Unit,
    onTogglePause: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenSettings: () -> Unit,
    onUseBomb: () -> Unit,
    onChooseTalent: (TalentId) -> Unit,
    onQuitToMenu: () -> Unit,
    tick: (Float) -> Unit
) {
    val theme = remember(state.currentLevel) { themeForLevel(state.currentLevel) }
    val stars = remember(state.currentLevel) {
        List(150) {
            val layer = it % 3
            val (speed, size, alpha) = when (layer) {
                0 -> Triple(0.006f, Random.nextFloat() * 0.8f + 0.8f, 0.22f + Random.nextFloat() * 0.18f)
                1 -> Triple(0.018f, Random.nextFloat() * 1.1f + 1.3f, 0.4f + Random.nextFloat() * 0.2f)
                else -> Triple(0.048f, Random.nextFloat() * 1.8f + 2.1f, 0.6f + Random.nextFloat() * 0.3f)
            }
            val c = when (it % 6) {
                0 -> Color(theme.starTint)
                1 -> Color(theme.starAccent)
                else -> Color.White
            }
            val depth = when (layer) {
                0 -> 0.03f
                1 -> 0.07f
                else -> 0.14f
            }
            StarData(Random.nextFloat(), Random.nextFloat(), size, c, speed, alpha, depth)
        }
    }

    val nebulae = remember(state.currentLevel) {
        List(4) {
            NebulaData(
                Random.nextFloat(), Random.nextFloat(),
                Random.nextFloat() * 0.3f + 0.15f,
                Color(theme.nebulaColors[it % theme.nebulaColors.size]).copy(alpha = 0.075f),
                Random.nextFloat() * 0.008f + 0.002f,
                Random.nextFloat() * 0.5f,
                0.02f + Random.nextFloat() * 0.03f
            )
        }
    }

    val windStreaks = remember(state.currentLevel) {
        List(30) {
            val layer = it % 3
            val speed = when (layer) {
                0 -> 0.10f + Random.nextFloat() * 0.08f
                1 -> 0.28f + Random.nextFloat() * 0.14f
                else -> 0.58f + Random.nextFloat() * 0.25f
            }
            val length = when (layer) {
                0 -> 0.025f + Random.nextFloat() * 0.035f
                1 -> 0.060f + Random.nextFloat() * 0.060f
                else -> 0.110f + Random.nextFloat() * 0.100f
            }
            val alpha = when (layer) {
                0 -> 0.05f + Random.nextFloat() * 0.05f
                1 -> 0.09f + Random.nextFloat() * 0.08f
                else -> 0.16f + Random.nextFloat() * 0.10f
            }
            val thickness = when (layer) {
                0 -> 0.0011f
                1 -> 0.0020f
                else -> 0.0032f
            }
            val depth = when (layer) {
                0 -> 0.02f
                1 -> 0.06f
                else -> 0.12f
            }
            WindStreak(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                length = length,
                speed = speed,
                alpha = alpha,
                thickness = thickness,
                depth = depth,
                slant = (Random.nextFloat() - 0.5f) * 0.08f,
                colorSlot = it % 5
            )
        }
    }

    val meteors = remember(state.currentLevel) {
        List(5) { i ->
            val baseAngle = if (i % 2 == 0) 2.28f else 0.86f
            Meteor(
                startX = Random.nextFloat() * 1.4f - 0.2f,
                startY = Random.nextFloat() * 0.4f - 0.32f,
                angle = baseAngle + (Random.nextFloat() - 0.5f) * 0.3f,
                travel = 0.9f + Random.nextFloat() * 0.7f,
                length = 0.09f + Random.nextFloat() * 0.15f,
                delay = Random.nextFloat() * 11f,
                cycle = 8f + Random.nextFloat() * 7f,
                activePortion = 0.22f + Random.nextFloat() * 0.08f,
                thickness = 0.8f + Random.nextFloat() * 1.4f,
                colorSlot = i % 3
            )
        }
    }

    val planetOffset = remember { Random.nextFloat() * 0.3f }
    val motionTime = if (state.reduceMotion) 0f else state.survivalTimeSec
    val parallaxX by animateFloatAsState(
        targetValue = if (state.reduceMotion) 0f else (state.playerXFraction - 0.5f).coerceIn(-0.5f, 0.5f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "backgroundParallaxX"
    )
    val parallaxY by animateFloatAsState(
        targetValue = if (state.reduceMotion) 0f else (state.playerYFraction - EntitySize.PLAYER_BOTTOM_Y).coerceIn(-0.4f, 0f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "backgroundParallaxY"
    )
    val shakeMagnitude = with(LocalDensity.current) { 12.dp.toPx() }
    val shakeEnabled = state.screenShakeEnabled && !state.reduceMotion
    val shakeX = if (shakeEnabled && state.shakeAmount > 0f) sin(state.survivalTimeSec * 95f) * state.shakeAmount * shakeMagnitude else 0f
    val shakeY = if (shakeEnabled && state.shakeAmount > 0f) cos(state.survivalTimeSec * 80f) * state.shakeAmount * shakeMagnitude * 0.7f else 0f
    val textPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = 0xFFFFD54F.toInt()
        }
    }

    LaunchedEffect(Unit) {
        var lastFrameMs = 0L
        while (true) {
            withFrameNanos { nanos ->
                val currentMs = nanos / 1_000_000
                if (lastFrameMs != 0L) {
                    tick((currentMs - lastFrameMs).toFloat())
                }
                lastFrameMs = currentMs
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = shakeX
                    translationY = shakeY
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            onPlayerDrag(offset.x / size.width, offset.y / size.height)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            onPlayerDrag(change.position.x / size.width, change.position.y / size.height)
                        }
                    )
                }
        ) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(theme.skyTop), Color(theme.skyBottom))
                ),
                size = size
            )

            val time = motionTime
            for (nebula in nebulae) {
                val nx = (((nebula.x + sin(time * 0.02f + nebula.pulse) * 0.015f - parallaxX * nebula.depth) % 1f) + 1f) % 1f * size.width
                val ny = ((((nebula.y + time * nebula.drift - parallaxY * nebula.depth * 0.4f) % 1.2f) + 1.2f) % 1.2f - 0.1f) * size.height
                val nr = nebula.radius * size.width * (1f + 0.06f * sin(time * 0.1f + nebula.pulse))
                drawNebulaCloud(Offset(nx, ny), nr, nebula.color)
            }

            val planetY = (0.2f + planetOffset + motionTime * 0.008f - parallaxY * 0.06f) % 1.4f - 0.2f
            val planetCx = 0.78f * size.width - parallaxX * size.width * 0.045f
            val planetCy = planetY * size.height
            val planetR = minOf(size.width, size.height) * 0.06f
            drawPlanet(
                center = Offset(planetCx, planetCy),
                radius = planetR,
                theme = theme,
                time = motionTime,
                seed = theme.name.hashCode(),
                rings = theme.hasRings
            )

            for (star in stars) {
                val starY = (((star.y + time * star.speed - parallaxY * star.depth * 0.15f) % 1f) + 1f) % 1f
                val drift = sin(time * (0.04f + star.speed) + star.x * 6.28f) * (3f + star.speed * 80f)
                val ambientDrift = time * size.width * (0.002f + star.depth * 0.02f)
                val rawX = star.x * size.width + drift + ambientDrift - parallaxX * size.width * star.depth
                val starX = ((rawX % size.width) + size.width) % size.width
                val starRadius = star.size * (1f + star.depth * 1.5f)
                drawCircle(
                    color = star.color.copy(alpha = star.alpha),
                    radius = starRadius,
                    center = Offset(starX, starY * size.height)
                )
            }

            if (!state.reduceMotion) {
                drawWindStreaks(windStreaks, theme, time, parallaxX)
                drawMeteors(meteors, theme, time)
            }

            for (enemy in state.enemies) {
                drawEnemy(enemy)
            }

            if (state.boss != null) {
                drawBoss(state.boss, state.survivalTimeSec, state.currentLevel)
            }

            if (state.bossDeathTimer > 0f) {
                drawBossDeath(
                    state.bossDeathXFraction,
                    state.bossDeathYFraction,
                    state.bossDeathTimer
                )
            }

            if (state.bossLaser.active) {
                drawBossLaser(state.bossLaser, state.survivalTimeSec)
            }

            for (proj in state.bossProjectiles) {
                drawBossProjectile(proj)
            }

            if (state.supplyShipTimer > 0f) {
                drawSupplyShip(state.supplyShipX, state.supplyShipTimer, state.survivalTimeSec)
            }

            for (pickup in state.pickups) {
                drawPickup(
                    pickup.xFraction,
                    pickup.yFraction,
                    pickup.type,
                    state.survivalTimeSec,
                    Color(theme.accent)
                )
            }

            drawPlayer(state.playerXFraction, state.playerYFraction, state.invulnerableTimer > 0f, state.survivalTimeSec)

            if (state.shieldTimer > 0f) {
                val shieldCenter = Offset(
                    state.playerXFraction * size.width,
                    state.playerYFraction * size.height
                )
                val shieldRadius = EntitySize.PLAYER_WIDTH * size.width * 0.85f
                drawCircle(
                    color = Color(0xFF29B6F6).copy(alpha = 0.16f),
                    radius = shieldRadius * 1.15f,
                    center = shieldCenter
                )
                drawCircle(
                    color = Color(0xFF29B6F6).copy(alpha = 0.85f),
                    radius = shieldRadius,
                    center = shieldCenter,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }

            for (bullet in state.bullets) {
                drawBullet(bullet.xFraction, bullet.yFraction, bullet.piercing)
            }

            for (particle in state.particles) {
                drawParticle(particle)
            }

            textPaint.textSize = 15.dp.toPx() * 1.2f
            for (text in state.floatingTexts) {
                val alpha = (1f - text.ageSec / 0.9f).coerceIn(0f, 1f)
                textPaint.color = 0xFFFFD54F.toInt()
                textPaint.alpha = (alpha * 255).toInt()
                drawContext.canvas.nativeCanvas.drawText(
                    text.text,
                    text.xFraction * size.width,
                    text.yFraction * size.height,
                    textPaint
                )
            }
        }

        HUD(
            state = state,
            onTogglePause = onTogglePause,
            onToggleMute = onToggleMute,
            onUseBomb = onUseBomb
        )

        if (state.levelBannerTimer > 0f) {
            val alpha = (state.levelBannerTimer / 2.5f).coerceIn(0f, 1f)
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 140.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "LEVEL ${state.currentLevel}",
                    color = Color(0xFF80D8FF).copy(alpha = alpha),
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = theme.name.uppercase(),
                    color = Color(theme.accent).copy(alpha = alpha * 0.85f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = theme.subtitle,
                    color = Color.White.copy(alpha = alpha * 0.5f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (state.waveBannerTimer > 0f && state.boss == null) {
            val alpha = (state.waveBannerTimer / 2f).coerceIn(0f, 1f)
            val pulse = 0.8f + 0.2f * sin(state.survivalTimeSec * 9f)
            Text(
                text = "WAVE ${state.wave}",
                color = Color(0xFF80D8FF).copy(alpha = alpha * pulse),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 70.dp)
            )
        }

        if (state.supplyDropBannerTimer > 0f && state.boss == null) {
            val alpha = (state.supplyDropBannerTimer / 3f).coerceIn(0f, 1f)
            val pulse = 0.75f + 0.25f * sin(state.survivalTimeSec * 11f)
            Text(
                text = "FRIENDLY SUPPLY DROP",
                color = Color(0xFFFFD54F).copy(alpha = alpha * pulse),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 118.dp)
            )
        }

        if (state.bossWarningTimer > 0f) {
            val fade = (state.bossWarningTimer / 2.5f).coerceIn(0f, 1f)
            val pulse = 0.55f + 0.45f * sin(state.survivalTimeSec * 14f)
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 60.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "WARNING",
                    color = Color(0xFFFF5252).copy(alpha = fade * pulse),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "BOSS INCOMING",
                    color = Color(0xFFFF8A80).copy(alpha = fade),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (state.bombFlashTimer > 0f && !state.reduceMotion) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = (state.bombFlashTimer / 0.5f).coerceIn(0f, 1f) * 0.55f))
            )
        }

        if (state.paused) {
            val buildSummary = allTalents
                .filter { state.talentBuild.rank(it.id) > 0 }
                .joinToString("  ·  ") {
                    "${it.name} ${state.talentBuild.rank(it.id)}"
                }
            Box(modifier = Modifier.fillMaxSize().background(Color(0x88000000))) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "PAUSED",
                        color = Color.White,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (buildSummary.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "INSTALLED UPGRADES",
                            color = Color(0xFFFFD54F).copy(alpha = 0.8f),
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = buildSummary,
                            color = Color.White.copy(alpha = 0.62f),
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                    Spacer(modifier = Modifier.height(28.dp))
                    Button(
                        onClick = onTogglePause,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                        modifier = Modifier
                            .height(52.dp)
                            .arcadeButton(RoundedCornerShape(14.dp))
                    ) {
                        Text(text = "Resume", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF455A64)),
                        modifier = Modifier
                            .height(52.dp)
                            .arcadeButton(RoundedCornerShape(14.dp))
                    ) {
                        Text(text = "Settings", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onQuitToMenu,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                        modifier = Modifier
                            .height(52.dp)
                            .arcadeButton(RoundedCornerShape(14.dp))
                    ) {
                        Text(text = "Quit to Menu", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (state.talentChoices.isNotEmpty()) {
            TalentChoiceOverlay(
                choices = state.talentChoices,
                build = state.talentBuild,
                onChoose = onChooseTalent
            )
        }
    }
}

@Composable
private fun HUD(
    state: GameState,
    onTogglePause: () -> Unit,
    onToggleMute: () -> Unit,
    onUseBomb: () -> Unit
) {
    val scale = if (state.largeHudText) 1.2f else 1f
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Text(
            text = "${state.survivalTimeSec.toInt()}s",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = (18 * scale).sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
        )

        if (state.boss == null && !state.paused) {
            val bossIn = bossSpawnTimeForLevel(state.currentLevel) - state.survivalTimeSec
            if (bossIn > 0f && bossIn <= 6f) {
                Text(
                    text = "BOSS IN ${ceil(bossIn).toInt()}",
                    color = Color(0xFFFF5252).copy(alpha = 0.9f),
                    fontSize = (15 * scale).sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 32.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 12.dp, top = 32.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = "Score: ${state.score}",
                color = Color.White,
                fontSize = (16 * scale).sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Lv${state.currentLevel}",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = (14 * scale).sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 8.dp)
            )
            Spacer(modifier = Modifier.weight(1f))
            HudButton(
                contentDescription = if (state.bombs > 0) {
                    "Use bomb, ${state.bombs} remaining"
                } else {
                    "No bombs remaining"
                },
                onClick = onUseBomb,
                enabled = state.bombs > 0
            ) {
                Text(
                    text = "💣${state.bombs}",
                    color = if (state.bombs > 0) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.3f),
                    fontSize = (16 * scale).sp
                )
            }
            HudButton(
                contentDescription = if (state.paused) "Resume game" else "Pause game",
                onClick = onTogglePause
            ) {
                Text(
                    text = if (state.paused) "▶" else "⏸",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = (18 * scale).sp
                )
            }
            HudButton(
                contentDescription = if (state.soundMuted) "Unmute sound" else "Mute sound",
                onClick = onToggleMute
            ) {
                Text(
                    text = if (state.soundMuted) "🔇" else "🔊",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = (18 * scale).sp
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "♥".repeat(state.playerHealth) + "♡".repeat(state.playerMaxHealth - state.playerHealth),
                color = Color(0xFFE53935),
                fontSize = (18 * scale).sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (state.combo >= 2) {
            Text(
                text = "COMBO x${(1 + state.combo / 8).coerceAtMost(5)}",
                color = Color(0xFFFFB74D),
                fontSize = (15 * scale).sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 12.dp, top = 56.dp)
            )
        }

        if (state.shieldTimer > 0f) {
            Text(
                text = "SHIELD ${ceil(state.shieldTimer).toInt()}s",
                color = Color(0xFF29B6F6),
                fontSize = (14 * scale).sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 12.dp, top = 78.dp)
            )
        }

        val buffs = remember(state.hasPiercing, state.extraShooterCount, state.fireIntervalMs) {
            buildList {
                if (state.hasPiercing) add("Piercing")
                if (state.extraShooterCount > 0) add("Multi-shot")
                if (state.fireIntervalMs < 400) add("Fast Fire")
            }
        }

        if (buffs.isNotEmpty()) {
            Text(
                text = buffs.joinToString("  |  "),
                color = Color.White.copy(alpha = 0.7f),
                fontSize = (12 * scale).sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun HudButton(
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .size(48.dp)
            .arcadeButton(shape, elevation = 3.dp)
            .clip(shape)
            .background(Color(0x33000000))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private fun DrawScope.drawNebulaCloud(center: Offset, radius: Float, color: Color) {
    drawSoftBlob(center, radius, color)
    drawSoftBlob(
        center = Offset(center.x - radius * 0.42f, center.y + radius * 0.16f),
        radius = radius * 0.72f,
        color = color.copy(alpha = color.alpha * 0.68f)
    )
    drawSoftBlob(
        center = Offset(center.x + radius * 0.40f, center.y - radius * 0.14f),
        radius = radius * 0.78f,
        color = color.copy(alpha = color.alpha * 0.74f)
    )
}

private fun DrawScope.drawSoftBlob(center: Offset, radius: Float, color: Color) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color, color.copy(alpha = 0f)),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

private fun DrawScope.drawWindStreaks(
    streaks: List<WindStreak>,
    theme: LevelTheme,
    time: Float,
    parallaxX: Float
) {
    val w = size.width
    val h = size.height
    val minDim = minOf(w, h)
    for (streak in streaks) {
        val yFraction = (streak.y + time * streak.speed) % 1.15f - 0.075f
        val sway = sin(time * 0.55f + streak.x * 10f) * (0.003f + streak.depth * 0.02f)
        val xFraction = wrap01(streak.x + sway - parallaxX * streak.depth * 0.7f)
        val head = Offset(xFraction * w, yFraction * h)
        val tail = Offset(head.x + streak.slant * w, head.y - streak.length * h)
        val color = when (streak.colorSlot) {
            0 -> Color(theme.starTint)
            1 -> Color(theme.accent)
            2 -> Color(theme.planetDetail)
            3 -> Color(theme.starAccent)
            else -> Color.White
        }
        val glow = color.copy(alpha = streak.alpha)
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, glow),
                start = tail,
                end = head
            ),
            start = tail,
            end = head,
            strokeWidth = streak.thickness * minDim,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = glow.copy(alpha = streak.alpha * 0.8f),
            radius = streak.thickness * minDim * 1.1f,
            center = head
        )
    }
}

private fun DrawScope.drawMeteors(
    meteors: List<Meteor>,
    theme: LevelTheme,
    time: Float
) {
    val w = size.width
    val h = size.height
    val minDim = minOf(w, h)
    val diagonal = hypot(w.toDouble(), h.toDouble()).toFloat()
    for (meteor in meteors) {
        val cyclePosition = ((time + meteor.delay) % meteor.cycle) / meteor.cycle
        if (cyclePosition > meteor.activePortion) continue
        val progress = cyclePosition / meteor.activePortion
        val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
        if (fade <= 0.01f) continue

        val distance = meteor.travel * diagonal * progress
        val head = Offset(
            meteor.startX * w + cos(meteor.angle) * distance,
            meteor.startY * h + sin(meteor.angle) * distance
        )
        val margin = minDim * 0.3f
        if (head.x < -margin || head.x > w + margin || head.y < -margin || head.y > h + margin) continue

        val trailLength = meteor.length * minDim
        val tail = Offset(
            head.x - cos(meteor.angle) * trailLength,
            head.y - sin(meteor.angle) * trailLength
        )
        val color = when (meteor.colorSlot) {
            0 -> Color(theme.starTint)
            1 -> Color(theme.accent)
            else -> Color.White
        }
        val thickness = meteor.thickness.dp.toPx()

        drawCircle(
            color = color.copy(alpha = 0.10f * fade),
            radius = thickness * 7f,
            center = head
        )
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    color.copy(alpha = 0.35f * fade),
                    Color.White.copy(alpha = 0.85f * fade)
                ),
                start = tail,
                end = head
            ),
            start = tail,
            end = head,
            strokeWidth = thickness * 2f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.9f * fade),
            radius = thickness * 1.1f,
            center = head
        )
    }
}

private fun wrap01(value: Float): Float = ((value % 1f) + 1f) % 1f

private fun DrawScope.drawPlanet(
    center: Offset,
    radius: Float,
    theme: LevelTheme,
    time: Float,
    seed: Int,
    rings: Boolean
) {
    if (radius <= 0f) return
    val body = Color(theme.planetBody)
    val shade = Color(theme.planetShade)
    val detail = Color(theme.planetDetail)
    val accent = Color(theme.accent)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = 0.16f),
                accent.copy(alpha = 0.05f),
                Color.Transparent
            ),
            center = center,
            radius = radius * 1.75f
        ),
        radius = radius * 1.75f,
        center = center
    )

    if (rings) {
        rotate(degrees = -16f, pivot = center) {
            drawOval(
                color = detail.copy(alpha = 0.28f),
                topLeft = Offset(center.x - radius * 2.1f, center.y - radius * 0.5f),
                size = Size(radius * 4.2f, radius * 1.0f),
                style = Stroke(width = radius * 0.10f)
            )
            drawOval(
                color = accent.copy(alpha = 0.18f),
                topLeft = Offset(center.x - radius * 1.8f, center.y - radius * 0.42f),
                size = Size(radius * 3.6f, radius * 0.84f),
                style = Stroke(width = radius * 0.04f)
            )
        }
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(shade, body, body),
            center = Offset(center.x - radius * 0.4f, center.y - radius * 0.4f),
            radius = radius * 1.8f
        ),
        radius = radius,
        center = center
    )

    val planetPath = Path().apply {
        addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
    }
    clipPath(planetPath) {
        val rnd = Random(seed)
        repeat(4) { i ->
            val bandY = center.y - radius * 0.75f + i * radius * 0.42f +
                sin(time * 0.15f + i) * radius * 0.03f
            val bandH = radius * (0.12f + rnd.nextFloat() * 0.14f)
            drawOval(
                color = detail.copy(alpha = 0.14f + rnd.nextFloat() * 0.12f),
                topLeft = Offset(center.x - radius * 1.1f, bandY),
                size = Size(radius * 2.2f, bandH)
            )
        }
        repeat(7) {
            val angle = rnd.nextFloat() * 6.283f
            val dist = rnd.nextFloat() * radius * 0.75f
            val px = center.x + cos(angle) * dist
            val py = center.y + sin(angle) * dist
            val cr = radius * (0.10f + rnd.nextFloat() * 0.22f)
            drawCircle(
                color = if (rnd.nextBoolean()) detail.copy(alpha = 0.30f)
                else shade.copy(alpha = 0.35f),
                radius = cr,
                center = Offset(px, py)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = cr * 0.65f,
                center = Offset(px - cr * 0.2f, py - cr * 0.2f)
            )
        }
    }

    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                Color.Transparent,
                Color(0xFF01030A).copy(alpha = 0.78f)
            ),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius)
        ),
        radius = radius,
        center = center
    )

    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(
                Color.Transparent,
                accent.copy(alpha = 0.65f),
                Color.Transparent,
                Color.Transparent,
                accent.copy(alpha = 0.15f),
                Color.Transparent
            ),
            center = center
        ),
        radius = radius * 0.98f,
        center = center,
        style = Stroke(width = radius * 0.07f)
    )

    if (rings) {
        rotate(degrees = -16f, pivot = center) {
            clipRect(
                left = center.x - radius * 2.2f,
                top = center.y,
                right = center.x + radius * 2.2f,
                bottom = center.y + radius * 0.8f
            ) {
                drawOval(
                    color = detail.copy(alpha = 0.42f),
                    topLeft = Offset(center.x - radius * 2.1f, center.y - radius * 0.5f),
                    size = Size(radius * 4.2f, radius * 1.0f),
                    style = Stroke(width = radius * 0.10f)
                )
            }
        }
    }
}

private fun DrawScope.drawPlayer(xFraction: Float, yFraction: Float, invulnerable: Boolean, time: Float) {
    if (invulnerable && (time * 12f).toInt() % 2 == 0) return
    val w = size.width
    val h = size.height
    val pw = EntitySize.PLAYER_WIDTH * w
    val ph = EntitySize.PLAYER_HEIGHT * h
    val bob = sin(time * 2.6f) * ph * 0.025f
    val cx = xFraction * w
    val cy = yFraction * h + bob

    val suitColor = Color(0xFFF5F5F5)
    val suitShade = Color(0xFFCFD8DC)
    val armorColor = Color(0xFF546E7A)
    val visorColor = Color(0xFF29B6F6)
    val accentColor = Color(0xFFFF9800)
    val bootColor = Color(0xFF37474F)
    val gloveColor = Color(0xFF455A64)
    val beaconColor = Color(0xFF00E676)
    val pulse = 0.8f + 0.2f * sin(time * 5f)

    val bodyLeft = cx - pw * 0.22f
    val bodyRight = cx + pw * 0.22f
    val bodyTop = cy - ph * 0.20f
    val bodyBottom = cy + ph * 0.20f
    val nozzleY = bodyBottom + ph * 0.10f

    val flicker = 0.75f + 0.25f * sin(time * 22f + 1.3f)
    for (side in listOf(-1f, 1f)) {
        val nx = cx + side * pw * 0.18f
        val flameLen = ph * (0.20f + 0.10f * flicker)
        val flamePath = Path().apply {
            moveTo(nx - pw * 0.07f, nozzleY)
            lineTo(nx + pw * 0.07f, nozzleY)
            lineTo(nx + pw * 0.025f, nozzleY + flameLen)
            lineTo(nx, nozzleY + flameLen * 1.3f)
            lineTo(nx - pw * 0.025f, nozzleY + flameLen)
            close()
        }
        drawPath(flamePath, Color(0xFFFF6D00).copy(alpha = 0.55f))
        val innerPath = Path().apply {
            moveTo(nx - pw * 0.035f, nozzleY)
            lineTo(nx + pw * 0.035f, nozzleY)
            lineTo(nx, nozzleY + flameLen * 0.85f)
            close()
        }
        drawPath(innerPath, Color(0xFFFFF176).copy(alpha = 0.9f))
    }

    drawRoundRect(
        color = armorColor,
        topLeft = Offset(cx - pw * 0.20f, bodyTop + ph * 0.02f),
        size = Size(pw * 0.40f, ph * 0.34f),
        cornerRadius = CornerRadius(pw * 0.06f)
    )
    for (side in listOf(-1f, 1f)) {
        drawRoundRect(
            color = Color(0xFF263238),
            topLeft = Offset(cx + side * pw * 0.18f - pw * 0.05f, bodyBottom + ph * 0.02f),
            size = Size(pw * 0.10f, ph * 0.09f),
            cornerRadius = CornerRadius(pw * 0.02f)
        )
    }

    val armTop = cy - ph * 0.15f
    val armH = ph * 0.30f
    val armW = pw * 0.10f
    drawRoundRect(
        color = suitShade,
        topLeft = Offset(bodyLeft - armW, armTop),
        size = Size(armW, armH),
        cornerRadius = CornerRadius(pw * 0.03f)
    )
    drawRoundRect(
        color = suitShade,
        topLeft = Offset(bodyRight, armTop),
        size = Size(armW, armH),
        cornerRadius = CornerRadius(pw * 0.03f)
    )

    drawRoundRect(
        color = suitColor,
        topLeft = Offset(bodyLeft, bodyTop),
        size = Size(bodyRight - bodyLeft, bodyBottom - bodyTop),
        cornerRadius = CornerRadius(pw * 0.1f)
    )
    drawRoundRect(
        color = suitShade,
        topLeft = Offset(cx - pw * 0.16f, cy - ph * 0.05f),
        size = Size(pw * 0.32f, ph * 0.16f),
        cornerRadius = CornerRadius(pw * 0.04f)
    )
    drawRect(
        color = accentColor.copy(alpha = 0.9f),
        topLeft = Offset(bodyLeft + pw * 0.03f, cy + ph * 0.02f),
        size = Size(pw * 0.10f, ph * 0.12f)
    )

    drawRoundRect(
        color = accentColor,
        topLeft = Offset(bodyLeft - pw * 0.16f, bodyTop - ph * 0.02f),
        size = Size(pw * 0.26f, ph * 0.16f),
        cornerRadius = CornerRadius(pw * 0.06f)
    )
    drawRoundRect(
        color = Color(0xFFE65100),
        topLeft = Offset(bodyLeft - pw * 0.14f, bodyTop + ph * 0.03f),
        size = Size(pw * 0.20f, ph * 0.03f),
        cornerRadius = CornerRadius(pw * 0.015f)
    )
    drawRoundRect(
        color = armorColor,
        topLeft = Offset(bodyRight - pw * 0.11f, bodyTop),
        size = Size(pw * 0.14f, ph * 0.10f),
        cornerRadius = CornerRadius(pw * 0.04f)
    )

    val gunX = bodyRight + pw * 0.10f
    drawRoundRect(
        color = Color(0xFF263238),
        topLeft = Offset(gunX, cy - ph * 0.22f),
        size = Size(pw * 0.09f, ph * 0.40f),
        cornerRadius = CornerRadius(pw * 0.02f)
    )
    drawRect(
        color = accentColor,
        topLeft = Offset(gunX, cy - ph * 0.22f),
        size = Size(pw * 0.09f, ph * 0.05f)
    )
    drawCircle(
        color = Color(0xFFFFEB3B),
        radius = pw * 0.025f,
        center = Offset(gunX + pw * 0.045f, cy - ph * 0.20f)
    )

    val gloveR = pw * 0.06f
    drawCircle(gloveColor, gloveR, Offset(bodyLeft - armW / 2f, armTop + armH))
    drawCircle(gloveColor, gloveR, Offset(bodyRight + armW / 2f, armTop + armH))

    val bootW = pw * 0.18f
    val bootH = ph * 0.09f
    val bootY = bodyBottom
    drawRoundRect(
        color = bootColor,
        topLeft = Offset(cx - pw * 0.32f, bootY),
        size = Size(bootW, bootH),
        cornerRadius = CornerRadius(pw * 0.03f)
    )
    drawRoundRect(
        color = bootColor,
        topLeft = Offset(cx + pw * 0.14f, bootY),
        size = Size(bootW, bootH),
        cornerRadius = CornerRadius(pw * 0.03f)
    )

    val helmetTop = cy - ph * 0.48f
    val helmetH = ph * 0.30f
    drawRoundRect(
        color = suitColor,
        topLeft = Offset(cx - pw * 0.30f, helmetTop),
        size = Size(pw * 0.60f, helmetH),
        cornerRadius = CornerRadius(pw * 0.15f)
    )
    drawRoundRect(
        color = suitShade,
        topLeft = Offset(cx - pw * 0.26f, helmetTop + helmetH * 0.78f),
        size = Size(pw * 0.52f, helmetH * 0.16f),
        cornerRadius = CornerRadius(pw * 0.03f)
    )

    val facePath = Path().apply {
        moveTo(cx - pw * 0.06f, helmetTop + helmetH * 0.12f)
        lineTo(cx + pw * 0.26f, helmetTop + helmetH * 0.18f)
        lineTo(cx + pw * 0.22f, helmetTop + helmetH * 0.68f)
        lineTo(cx - pw * 0.06f, helmetTop + helmetH * 0.74f)
        close()
    }
    drawPath(facePath, visorColor)
    drawRect(
        color = Color.White.copy(alpha = 0.30f),
        topLeft = Offset(cx + pw * 0.02f, helmetTop + helmetH * 0.24f),
        size = Size(pw * 0.16f, helmetH * 0.12f)
    )
    drawLine(
        color = accentColor,
        start = Offset(cx - pw * 0.30f, helmetTop + helmetH * 0.42f),
        end = Offset(cx - pw * 0.06f, helmetTop + helmetH * 0.42f),
        strokeWidth = pw * 0.03f
    )

    val antennaBase = Offset(cx - pw * 0.22f, helmetTop + helmetH * 0.10f)
    val antennaTip = Offset(cx - pw * 0.32f, helmetTop - ph * 0.12f)
    drawLine(armorColor, antennaBase, antennaTip, strokeWidth = pw * 0.022f)
    drawCircle(
        color = beaconColor.copy(alpha = 0.30f * pulse),
        radius = pw * 0.10f * pulse,
        center = antennaTip
    )
    drawCircle(beaconColor, pw * 0.035f, antennaTip)

    drawCircle(
        color = beaconColor.copy(alpha = 0.25f * pulse),
        radius = pw * 0.12f * pulse,
        center = Offset(cx, cy + ph * 0.08f)
    )
    drawCircle(
        color = beaconColor,
        radius = pw * 0.04f,
        center = Offset(cx, cy + ph * 0.08f)
    )
}

private fun DrawScope.drawEnemy(enemy: Enemy) {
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
        else -> 1f
    }
    val ew = EntitySize.ENEMY_WIDTH * w * scale
    val eh = EntitySize.ENEMY_HEIGHT * h * scale

    val hit = enemy.hitFlash > 0f
    val bodyColor = when (enemy.type) {
        EnemyType.DRIFTER -> if ((enemy.xFraction * 100f).toInt() % 2 == 0) Color(0xFF1B5E20) else Color(0xFF4A148C)
        EnemyType.ZIGZAG -> Color(0xFF00897B)
        EnemyType.SHOOTER -> Color(0xFFB71C1C)
        EnemyType.TANK -> Color(0xFF37474F)
        EnemyType.DASHER -> Color(0xFFE65100)
        EnemyType.SPLITTER -> Color(0xFFAD1457)
        EnemyType.MITE -> Color(0xFF558B2F)
    }.let { if (hit) Color.White else it }
    val edgeColor = Color(0xFF1A1A2E).copy(alpha = 0.5f)
    val eyeColor = when (enemy.type) {
        EnemyType.SHOOTER -> Color(0xFFFFB300)
        EnemyType.TANK -> Color(0xFFFF6D00)
        EnemyType.DASHER -> Color(0xFFFFF176)
        EnemyType.SPLITTER -> Color(0xFF69F0AE)
        EnemyType.MITE -> Color(0xFFFFEB3B)
        else -> Color(0xFFFF1744)
    }

    val bodyPath = Path().apply {
        moveTo(cx, cy - eh * 0.50f)
        lineTo(cx - ew * 0.40f, cy - eh * 0.15f)
        lineTo(cx - ew * 0.50f, cy + eh * 0.20f)
        lineTo(cx - ew * 0.35f, cy + eh * 0.35f)
        lineTo(cx - ew * 0.20f, cy + eh * 0.15f)
        lineTo(cx, cy + eh * 0.25f)
        lineTo(cx + ew * 0.20f, cy + eh * 0.15f)
        lineTo(cx + ew * 0.35f, cy + eh * 0.35f)
        lineTo(cx + ew * 0.50f, cy + eh * 0.20f)
        lineTo(cx + ew * 0.40f, cy - eh * 0.15f)
        close()
    }
    drawPath(bodyPath, bodyColor)
    drawPath(bodyPath, edgeColor, style = Stroke(ew * if (enemy.type == EnemyType.TANK) 0.09f else 0.04f))

    when (enemy.type) {
        EnemyType.SHOOTER -> drawRect(
            color = eyeColor,
            topLeft = Offset(cx - ew * 0.08f, cy + eh * 0.20f),
            size = Size(ew * 0.16f, eh * 0.32f)
        )
        EnemyType.ZIGZAG -> {
            val wingColor = if (hit) Color.White else Color(0xFF4DD0E1)
            drawLine(wingColor, Offset(cx - ew * 0.5f, cy), Offset(cx - ew * 0.72f, cy - eh * 0.2f), strokeWidth = ew * 0.08f)
            drawLine(wingColor, Offset(cx + ew * 0.5f, cy), Offset(cx + ew * 0.72f, cy - eh * 0.2f), strokeWidth = ew * 0.08f)
        }
        EnemyType.DASHER -> {
            val phase = enemy.ageSec % 2.8f
            if (phase in 1.5f..1.9f) {
                val charge = (phase - 1.5f) / 0.4f
                drawCircle(
                    color = Color(0xFFFF1744).copy(alpha = 0.25f + 0.35f * charge),
                    radius = ew * (0.75f + 0.3f * charge),
                    center = Offset(cx, cy),
                    style = Stroke(ew * 0.08f)
                )
            }
            val finPath = Path().apply {
                moveTo(cx - ew * 0.22f, cy - eh * 0.34f)
                lineTo(cx, cy - eh * 0.78f)
                lineTo(cx + ew * 0.22f, cy - eh * 0.34f)
                close()
            }
            drawPath(finPath, if (hit) Color.White else Color(0xFFFFB74D))
            if (phase in 1.9f..2.5f) {
                drawLine(
                    Color(0xFFFFAB40),
                    Offset(cx - ew * 0.12f, cy - eh * 0.45f),
                    Offset(cx - ew * 0.24f, cy - eh * 0.95f),
                    strokeWidth = ew * 0.12f
                )
                drawLine(
                    Color(0xFFFF6D00),
                    Offset(cx + ew * 0.12f, cy - eh * 0.45f),
                    Offset(cx + ew * 0.24f, cy - eh * 0.95f),
                    strokeWidth = ew * 0.12f
                )
            }
        }
        EnemyType.SPLITTER -> {
            val seamColor = if (hit) Color.White else Color(0xFFF8BBD0)
            drawLine(
                seamColor,
                Offset(cx, cy - eh * 0.32f),
                Offset(cx, cy + eh * 0.28f),
                strokeWidth = ew * 0.04f
            )
            drawCircle(seamColor.copy(alpha = 0.8f), ew * 0.08f, Offset(cx - ew * 0.18f, cy))
            drawCircle(seamColor.copy(alpha = 0.8f), ew * 0.08f, Offset(cx + ew * 0.18f, cy))
        }
        else -> {}
    }

    val jaggedMouth = Path().apply {
        moveTo(cx - ew * 0.20f, cy + eh * 0.05f)
        lineTo(cx - ew * 0.12f, cy + eh * 0.02f)
        lineTo(cx - ew * 0.04f, cy + eh * 0.07f)
        lineTo(cx + ew * 0.04f, cy + eh * 0.02f)
        lineTo(cx + ew * 0.12f, cy + eh * 0.07f)
        lineTo(cx + ew * 0.20f, cy + eh * 0.05f)
        lineTo(cx + ew * 0.15f, cy + eh * 0.12f)
        lineTo(cx, cy + eh * 0.16f)
        lineTo(cx - ew * 0.15f, cy + eh * 0.12f)
        close()
    }
    drawPath(jaggedMouth, Color(0xFF0D0D0D))

    val eyeR = ew * 0.07f
    val eyeY = cy - eh * 0.18f
    drawCircle(eyeColor, eyeR * 1.5f, Offset(cx - ew * 0.16f, eyeY))
    drawCircle(eyeColor, eyeR * 1.5f, Offset(cx + ew * 0.16f, eyeY))
    drawCircle(Color.White.copy(alpha = 0.3f), eyeR * 0.6f, Offset(cx - ew * 0.18f, eyeY - eyeR * 0.3f))
    drawCircle(Color.White.copy(alpha = 0.3f), eyeR * 0.6f, Offset(cx + ew * 0.14f, eyeY - eyeR * 0.3f))

    val spinePath = Path().apply {
        moveTo(cx, cy - eh * 0.50f)
        lineTo(cx - ew * 0.06f, cy - eh * 0.35f)
        lineTo(cx + ew * 0.06f, cy - eh * 0.35f)
        close()
    }
    val spineColor = when (enemy.type) {
        EnemyType.DASHER -> Color(0xFFFFD54F)
        EnemyType.SPLITTER -> Color(0xFFF8BBD0)
        EnemyType.MITE -> Color(0xFFC5E1A5)
        else -> Color(0xFF7C4DFF)
    }
    drawPath(spinePath, if (hit) Color.White else spineColor)
}

private fun DrawScope.drawParticle(particle: Particle) {
    val life = (1f - particle.ageSec / particle.lifetimeSec).coerceIn(0f, 1f)
    drawCircle(
        color = Color(particle.color).copy(alpha = life),
        radius = 2.dp.toPx() + 3.dp.toPx() * life,
        center = Offset(particle.xFraction * size.width, particle.yFraction * size.height)
    )
}

private fun DrawScope.drawBullet(xFraction: Float, yFraction: Float, piercing: Boolean) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = if (piercing) piercingBulletColor else bulletColor,
        topLeft = Offset(
            (xFraction - EntitySize.BULLET_WIDTH / 2f) * w,
            (yFraction - EntitySize.BULLET_HEIGHT / 2f) * h
        ),
        size = Size(EntitySize.BULLET_WIDTH * w, EntitySize.BULLET_HEIGHT * h),
        cornerRadius = CornerRadius(EntitySize.BULLET_WIDTH * w / 2f)
    )
}

private fun DrawScope.drawSupplyShip(xFraction: Float, timer: Float, time: Float) {
    val w = size.width
    val h = size.height
    val duration = 3.8f
    val appear = ((duration - timer) / 0.55f).coerceIn(0f, 1f)
    val fade = (timer / 0.55f).coerceIn(0f, 1f)
    val alpha = (appear * fade).coerceIn(0f, 1f)
    if (alpha <= 0.01f) return

    val cx = xFraction * w
    val cy = 0.075f * h + (1f - appear) * -0.1f * h + sin(time * 2.3f) * h * 0.006f
    val s = minOf(w, h) * 0.095f

    val beamTop = cy + s * 0.34f
    val beamBottom = h * 0.52f
    val beam = Path().apply {
        moveTo(cx - s * 0.16f, beamTop)
        lineTo(cx + s * 0.16f, beamTop)
        lineTo(cx + s * 0.62f, beamBottom)
        lineTo(cx - s * 0.62f, beamBottom)
        close()
    }
    drawPath(
        path = beam,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF80DEEA).copy(alpha = 0.24f * alpha),
                Color(0xFF4DD0E1).copy(alpha = 0.08f * alpha),
                Color.Transparent
            ),
            startY = beamTop,
            endY = beamBottom
        )
    )
    for (i in 0..2) {
        val p = ((time * 0.65f + i / 3f) % 1f)
        val y = beamTop + (beamBottom - beamTop) * p
        val half = s * 0.16f + s * 0.46f * p
        drawLine(
            color = Color(0xFFB2EBF2).copy(alpha = (1f - p) * 0.45f * alpha),
            start = Offset(cx - half, y),
            end = Offset(cx + half, y),
            strokeWidth = 1.5.dp.toPx()
        )
    }

    for (side in listOf(-1f, 1f)) {
        val ex = cx + side * s * 0.56f
        val ey = cy + s * 0.20f
        val flicker = 0.7f + 0.3f * sin(time * 30f + side * 1.7f)
        drawCircle(Color(0xFF4DD0E1).copy(alpha = 0.30f * alpha * flicker), s * 0.22f, Offset(ex, ey))
        drawCircle(Color(0xFFB2EBF2).copy(alpha = 0.75f * alpha * flicker), s * 0.09f, Offset(ex, ey))
        drawCircle(Color.White.copy(alpha = 0.9f * alpha), s * 0.035f, Offset(ex, ey))
    }

    drawRoundRect(
        color = Color.Black.copy(alpha = 0.35f * alpha),
        topLeft = Offset(cx - s * 0.72f, cy + s * 0.12f),
        size = Size(s * 1.44f, s * 0.34f),
        cornerRadius = CornerRadius(s * 0.16f)
    )

    for (side in listOf(-1f, 1f)) {
        val px = cx + side * s * 0.58f
        drawRoundRect(
            color = Color(0xFF90CAF9).copy(alpha = alpha),
            topLeft = Offset(px - s * 0.12f, cy - s * 0.18f),
            size = Size(s * 0.24f, s * 0.38f),
            cornerRadius = CornerRadius(s * 0.09f)
        )
        drawRoundRect(
            color = Color(0xFF1565C0).copy(alpha = 0.6f * alpha),
            topLeft = Offset(px - s * 0.12f, cy - s * 0.18f),
            size = Size(s * 0.24f, s * 0.38f),
            cornerRadius = CornerRadius(s * 0.09f),
            style = Stroke(width = s * 0.018f)
        )
    }

    drawRoundRect(
        color = Color(0xFFE3F2FD).copy(alpha = alpha),
        topLeft = Offset(cx - s * 0.68f, cy - s * 0.26f),
        size = Size(s * 1.36f, s * 0.54f),
        cornerRadius = CornerRadius(s * 0.20f)
    )
    drawRoundRect(
        color = Color(0xFF1976D2).copy(alpha = 0.8f * alpha),
        topLeft = Offset(cx - s * 0.68f, cy - s * 0.26f),
        size = Size(s * 1.36f, s * 0.54f),
        cornerRadius = CornerRadius(s * 0.20f),
        style = Stroke(width = s * 0.026f)
    )

    drawRoundRect(
        color = Color(0xFF4DD0E1).copy(alpha = alpha),
        topLeft = Offset(cx - s * 0.26f, cy - s * 0.20f),
        size = Size(s * 0.52f, s * 0.20f),
        cornerRadius = CornerRadius(s * 0.09f)
    )
    drawRoundRect(
        color = Color(0xFF006064).copy(alpha = 0.7f * alpha),
        topLeft = Offset(cx - s * 0.26f, cy - s * 0.20f),
        size = Size(s * 0.52f, s * 0.20f),
        cornerRadius = CornerRadius(s * 0.09f),
        style = Stroke(width = s * 0.016f)
    )
    drawLine(
        color = Color.White.copy(alpha = 0.45f * alpha),
        start = Offset(cx - s * 0.17f, cy - s * 0.14f),
        end = Offset(cx - s * 0.02f, cy - s * 0.14f),
        strokeWidth = 1.5.dp.toPx()
    )

    drawRoundRect(
        color = Color(0xFF26C6DA).copy(alpha = 0.9f * alpha),
        topLeft = Offset(cx - s * 0.20f, cy + s * 0.26f),
        size = Size(s * 0.40f, s * 0.12f),
        cornerRadius = CornerRadius(s * 0.04f)
    )
    drawRoundRect(
        color = Color(0xFF00ACC1).copy(alpha = 0.85f * alpha),
        topLeft = Offset(cx - s * 0.46f, cy + s * 0.06f),
        size = Size(s * 0.92f, s * 0.045f),
        cornerRadius = CornerRadius(s * 0.02f)
    )
    drawCircle(Color(0xFF66BB6A).copy(alpha = alpha), s * 0.06f, Offset(cx, cy + s * 0.07f))
    drawCircle(Color.White.copy(alpha = 0.8f * alpha), s * 0.025f, Offset(cx, cy + s * 0.07f))

    for (i in 0..2) {
        val blink = 0.55f + 0.45f * sin(time * 4.5f + i * 2.1f)
        val lx = cx + (i - 1) * s * 0.38f
        drawCircle(Color(0xFF69F0AE).copy(alpha = blink * alpha), s * 0.028f, Offset(lx, cy - s * 0.30f))
    }
}

private fun DrawScope.drawPickup(
    xFraction: Float,
    yFraction: Float,
    type: PickupType,
    time: Float,
    accent: Color
) {
    val w = size.width
    val h = size.height
    val color = when (type) {
        PickupType.POWER_CORE -> accent
        PickupType.HEALTH -> Color(0xFF66BB6A)
        PickupType.BOMB -> Color(0xFFFFCA28)
        PickupType.SHIELD -> Color(0xFF29B6F6)
    }
    val cx = xFraction * w
    val cy = yFraction * h
    val radius = EntitySize.PICKUP_SIZE * w / 2f

    if (type != PickupType.POWER_CORE) {
        drawCircle(color = color, radius = radius, center = Offset(cx, cy))
    }

    when (type) {
        PickupType.POWER_CORE -> {
            drawCircle(accent.copy(alpha = 0.12f), radius * 2.2f, Offset(cx, cy))
            drawCircle(accent.copy(alpha = 0.26f), radius * 1.45f, Offset(cx, cy))
            drawCircle(Color.White.copy(alpha = 0.95f), radius * 0.52f, Offset(cx, cy))
            drawCircle(
                color = accent,
                radius = radius * 0.84f,
                center = Offset(cx, cy),
                style = Stroke(width = radius * 0.24f)
            )
            for (i in 0..2) {
                val angle = time * 2.4f + i * (2f * PI.toFloat() / 3f)
                drawCircle(
                    color = Color.White,
                    radius = radius * 0.14f,
                    center = Offset(
                        cx + cos(angle) * radius * 0.84f,
                        cy + sin(angle) * radius * 0.84f
                    )
                )
            }
            drawLine(
                color = Color.White.copy(alpha = 0.75f),
                start = Offset(cx - radius * 0.55f, cy),
                end = Offset(cx + radius * 0.55f, cy),
                strokeWidth = radius * 0.1f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = 0.75f),
                start = Offset(cx, cy - radius * 0.55f),
                end = Offset(cx, cy + radius * 0.55f),
                strokeWidth = radius * 0.1f,
                cap = StrokeCap.Round
            )
        }
        PickupType.HEALTH -> {
            val arm = radius * 0.55f
            drawRect(Color.White, Offset(cx - arm, cy - arm * 0.28f), Size(arm * 2f, arm * 0.56f))
            drawRect(Color.White, Offset(cx - arm * 0.28f, cy - arm), Size(arm * 0.56f, arm * 2f))
        }
        PickupType.BOMB -> {
            drawCircle(Color(0xFF3E2723), radius * 0.55f, Offset(cx, cy))
            drawLine(Color(0xFFFFEB3B), Offset(cx + radius * 0.35f, cy - radius * 0.35f), Offset(cx + radius * 0.7f, cy - radius * 0.8f), strokeWidth = radius * 0.16f)
        }
        PickupType.SHIELD -> {
            val shieldPath = Path().apply {
                moveTo(cx, cy - radius * 0.62f)
                lineTo(cx + radius * 0.46f, cy - radius * 0.32f)
                lineTo(cx + radius * 0.36f, cy + radius * 0.34f)
                lineTo(cx, cy + radius * 0.62f)
                lineTo(cx - radius * 0.36f, cy + radius * 0.34f)
                lineTo(cx - radius * 0.46f, cy - radius * 0.32f)
                close()
            }
            drawPath(shieldPath, Color.White)
            drawLine(
                color = Color(0xFF29B6F6),
                start = Offset(cx, cy - radius * 0.42f),
                end = Offset(cx, cy + radius * 0.42f),
                strokeWidth = radius * 0.16f
            )
        }
    }
}

private data class BossPalette(
    val body: Color,
    val armor: Color,
    val accent: Color,
    val core: Color
)

private fun bossPalette(level: Int): BossPalette = when (level) {
    1 -> BossPalette(Color(0xFFB71C1C), Color(0xFF7F0000), Color(0xFFE53935), Color(0xFFFFCDD2))
    2 -> BossPalette(Color(0xFF0D47A1), Color(0xFF002171), Color(0xFF42A5F5), Color(0xFFBBDEFB))
    3 -> BossPalette(Color(0xFF1B5E20), Color(0xFF003300), Color(0xFF66BB6A), Color(0xFFC8E6C9))
    4 -> BossPalette(Color(0xFF4A148C), Color(0xFF311B92), Color(0xFF7C4DFF), Color(0xFFE040FB))
    else -> BossPalette(Color(0xFFE65100), Color(0xFFBF360C), Color(0xFFFFD54F), Color(0xFFFFF8E1))
}

private fun DrawScope.drawBoss(boss: Boss, survivalTime: Float, level: Int) {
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
            colors = listOf(
                palette.accent.copy(alpha = 0.16f * pulse + 0.10f * charge),
                Color.Transparent
            ),
            center = center,
            radius = bw * 1.1f
        ),
        radius = bw * 1.1f,
        center = center
    )

    when (level) {
        1 -> drawDreadnought(cx, cy, bw, bh, palette, pulse, charge, survivalTime)
        2 -> drawWarden(cx, cy, bw, bh, palette, pulse, charge, survivalTime)
        3 -> drawBroodMother(cx, cy, bw, bh, palette, pulse, charge, survivalTime)
        4 -> drawSentinel(cx, cy, bw, bh, palette, pulse, charge, survivalTime)
        else -> drawOverlord(cx, cy, bw, bh, palette, pulse, charge, survivalTime)
    }

    drawBossHealthBar(cx, cy, bw, bh, boss)
}

private fun DrawScope.drawBossCore(
    center: Offset,
    radius: Float,
    palette: BossPalette,
    pulse: Float,
    charge: Float,
    time: Float
) {
    drawCircle(palette.core.copy(alpha = 0.35f * pulse), radius * 2.1f, center)
    drawCircle(palette.core.copy(alpha = 0.55f), radius * 1.4f, center)
    drawCircle(palette.core, radius, center)
    drawCircle(Color.White.copy(alpha = 0.75f), radius * 0.45f, center)
    if (charge > 0.55f) {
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
}

private fun DrawScope.drawDreadnought(
    cx: Float,
    cy: Float,
    bw: Float,
    bh: Float,
    p: BossPalette,
    pulse: Float,
    charge: Float,
    time: Float
) {
    for (side in listOf(-1f, 1f)) {
        val px = cx + side * bw * 0.44f
        drawRoundRect(
            color = p.armor,
            topLeft = Offset(px - bw * 0.09f, cy - bh * 0.22f),
            size = Size(bw * 0.18f, bh * 0.44f),
            cornerRadius = CornerRadius(bw * 0.05f)
        )
        drawRoundRect(
            color = p.accent.copy(alpha = 0.8f),
            topLeft = Offset(px - bw * 0.05f, cy + bh * 0.16f),
            size = Size(bw * 0.10f, bh * 0.10f),
            cornerRadius = CornerRadius(bw * 0.02f)
        )
    }

    val hull = Path().apply {
        moveTo(cx - bw * 0.50f, cy - bh * 0.02f)
        lineTo(cx - bw * 0.30f, cy - bh * 0.34f)
        lineTo(cx + bw * 0.30f, cy - bh * 0.34f)
        lineTo(cx + bw * 0.50f, cy - bh * 0.02f)
        lineTo(cx + bw * 0.30f, cy + bh * 0.30f)
        lineTo(cx - bw * 0.30f, cy + bh * 0.30f)
        close()
    }
    drawPath(hull, p.body)

    val plateColors = listOf(p.armor, p.body, p.armor)
    repeat(3) { i ->
        val plateW = bw * 0.20f
        val px = cx - bw * 0.30f + i * bw * 0.20f
        drawRoundRect(
            color = plateColors[i],
            topLeft = Offset(px, cy - bh * 0.28f),
            size = Size(plateW * 0.9f, bh * 0.40f),
            cornerRadius = CornerRadius(bw * 0.03f)
        )
        drawRect(
            color = p.accent.copy(alpha = 0.35f),
            topLeft = Offset(px, cy - bh * 0.28f),
            size = Size(plateW * 0.9f, bh * 0.04f)
        )
    }

    val topFin = Path().apply {
        moveTo(cx - bw * 0.10f, cy - bh * 0.34f)
        lineTo(cx, cy - bh * 0.50f)
        lineTo(cx + bw * 0.10f, cy - bh * 0.34f)
        close()
    }
    drawPath(topFin, p.accent)
    val bottomFin = Path().apply {
        moveTo(cx - bw * 0.12f, cy + bh * 0.30f)
        lineTo(cx, cy + bh * 0.46f)
        lineTo(cx + bw * 0.12f, cy + bh * 0.30f)
        close()
    }
    drawPath(bottomFin, p.armor)

    for (side in listOf(-1f, 1f)) {
        val vent = Offset(cx + side * bw * 0.34f, cy + bh * 0.02f)
        drawCircle(p.core.copy(alpha = 0.5f * pulse), bw * 0.05f, vent)
        drawCircle(p.core, bw * 0.025f, vent)
    }

    drawBossCore(Offset(cx, cy), bw * 0.11f, p, pulse, charge, time)
}

private fun DrawScope.drawWarden(
    cx: Float,
    cy: Float,
    bw: Float,
    bh: Float,
    p: BossPalette,
    pulse: Float,
    charge: Float,
    time: Float
) {
    val flap = sin(time * 1.8f) * bh * 0.05f
    for (side in listOf(-1f, 1f)) {
        val wing = Path().apply {
            moveTo(cx + side * bw * 0.12f, cy - bh * 0.10f)
            lineTo(cx + side * bw * 0.60f, cy - bh * 0.22f + flap)
            lineTo(cx + side * bw * 0.52f, cy + bh * 0.10f + flap)
            lineTo(cx + side * bw * 0.16f, cy + bh * 0.16f)
            close()
        }
        drawPath(wing, p.armor)
        drawLine(
            color = p.accent.copy(alpha = 0.7f),
            start = Offset(cx + side * bw * 0.14f, cy),
            end = Offset(cx + side * bw * 0.56f, cy - bh * 0.12f + flap),
            strokeWidth = bw * 0.02f
        )
        val tipX = cx + side * bw * 0.56f
        val tipY = cy - bh * 0.10f + flap
        drawCircle(p.body, bw * 0.06f, Offset(tipX, tipY))
        drawRoundRect(
            color = p.accent,
            topLeft = Offset(tipX - bw * 0.02f, tipY + bh * 0.03f),
            size = Size(bw * 0.04f, bh * 0.16f),
            cornerRadius = CornerRadius(bw * 0.01f)
        )
    }

    val body = Path().apply {
        moveTo(cx, cy - bh * 0.38f)
        lineTo(cx + bw * 0.18f, cy)
        lineTo(cx, cy + bh * 0.38f)
        lineTo(cx - bw * 0.18f, cy)
        close()
    }
    drawPath(body, p.body)
    val inner = Path().apply {
        moveTo(cx, cy - bh * 0.26f)
        lineTo(cx + bw * 0.11f, cy)
        lineTo(cx, cy + bh * 0.26f)
        lineTo(cx - bw * 0.11f, cy)
        close()
    }
    drawPath(inner, p.armor)
    val crest = Path().apply {
        moveTo(cx - bw * 0.05f, cy - bh * 0.38f)
        lineTo(cx, cy - bh * 0.52f)
        lineTo(cx + bw * 0.05f, cy - bh * 0.38f)
        close()
    }
    drawPath(crest, p.accent)

    drawBossCore(Offset(cx, cy), bw * 0.10f, p, pulse, charge, time)
}

private fun DrawScope.drawBroodMother(
    cx: Float,
    cy: Float,
    bw: Float,
    bh: Float,
    p: BossPalette,
    pulse: Float,
    charge: Float,
    time: Float
) {
    val wobble = sin(time * 1.6f) * bh * 0.015f
    drawOval(p.armor, Offset(cx - bw * 0.30f, cy - bh * 0.44f + wobble), Size(bw * 0.60f, bh * 0.40f))
    drawOval(p.body, Offset(cx - bw * 0.38f, cy - bh * 0.20f), Size(bw * 0.76f, bh * 0.52f))
    drawOval(p.armor, Offset(cx - bw * 0.26f, cy + bh * 0.14f), Size(bw * 0.52f, bh * 0.32f))

    for (i in 0..2) {
        val ry = cy - bh * 0.10f + i * bh * 0.14f
        drawOval(
            color = p.accent.copy(alpha = 0.25f),
            topLeft = Offset(cx - bw * 0.28f, ry),
            size = Size(bw * 0.56f, bh * 0.08f),
            style = Stroke(width = bw * 0.02f)
        )
    }

    for (side in listOf(-1f, 1f)) {
        repeat(3) { i ->
            val sx = cx + side * bw * 0.30f
            val sy = cy - bh * 0.18f + i * bh * 0.16f
            val spike = Path().apply {
                moveTo(sx, sy - bh * 0.03f)
                lineTo(sx + side * bw * 0.16f, sy + bh * 0.02f)
                lineTo(sx, sy + bh * 0.07f)
                close()
            }
            drawPath(spike, p.accent.copy(alpha = 0.8f))
        }
    }

    for (side in listOf(-1f, 1f)) {
        val claw = Path().apply {
            moveTo(cx + side * bw * 0.10f, cy + bh * 0.28f)
            lineTo(cx + side * bw * 0.34f, cy + bh * 0.40f)
            lineTo(cx + side * bw * 0.22f, cy + bh * 0.50f)
            lineTo(cx + side * bw * 0.12f, cy + bh * 0.38f)
            close()
        }
        drawPath(claw, p.armor)
        drawPath(claw, p.accent.copy(alpha = 0.4f), style = Stroke(width = bw * 0.015f))
    }

    val eyes = listOf(
        Offset(cx - bw * 0.10f, cy - bh * 0.22f),
        Offset(cx + bw * 0.10f, cy - bh * 0.22f),
        Offset(cx, cy - bh * 0.30f),
        Offset(cx - bw * 0.16f, cy - bh * 0.12f),
        Offset(cx + bw * 0.16f, cy - bh * 0.12f)
    )
    eyes.forEachIndexed { i, eye ->
        val eyePulse = 0.6f + 0.4f * sin(time * 4f + i)
        drawCircle(p.core.copy(alpha = 0.35f * eyePulse), bw * 0.045f, eye)
        drawCircle(p.core, bw * 0.022f, eye)
        drawCircle(Color.White.copy(alpha = 0.7f), bw * 0.008f, eye)
    }

    drawBossCore(Offset(cx, cy + bh * 0.06f), bw * 0.10f, p, pulse, charge, time)
}

private fun DrawScope.drawSentinel(
    cx: Float,
    cy: Float,
    bw: Float,
    bh: Float,
    p: BossPalette,
    pulse: Float,
    charge: Float,
    time: Float
) {
    val center = Offset(cx, cy)
    repeat(4) { i ->
        val angle = time * 40f + i * 90f
        rotate(degrees = angle, pivot = center) {
            drawRoundRect(
                color = p.armor,
                topLeft = Offset(cx - bw * 0.09f, cy - bh * 0.50f),
                size = Size(bw * 0.18f, bh * 0.22f),
                cornerRadius = CornerRadius(bw * 0.03f)
            )
            drawRect(
                color = p.accent.copy(alpha = 0.7f),
                topLeft = Offset(cx - bw * 0.09f, cy - bh * 0.50f),
                size = Size(bw * 0.18f, bh * 0.03f)
            )
        }
    }

    drawCircle(p.accent.copy(alpha = 0.35f), bw * 0.34f, center, style = Stroke(width = bw * 0.025f))
    drawCircle(p.body.copy(alpha = 0.5f), bw * 0.28f, center, style = Stroke(width = bw * 0.05f))

    repeat(8) { i ->
        val a = time * 1.2f + i * (Math.PI.toFloat() * 2f / 8f)
        val inner = bw * 0.14f
        val outer = bw * 0.30f
        drawLine(
            color = p.accent.copy(alpha = 0.35f + 0.25f * sin(time * 3f + i)),
            start = Offset(cx + cos(a) * inner, cy + sin(a) * inner),
            end = Offset(cx + cos(a) * outer, cy + sin(a) * outer),
            strokeWidth = bw * 0.02f
        )
    }

    drawCircle(p.body, bw * 0.20f, center)
    drawCircle(p.armor, bw * 0.16f, center)
    drawBossCore(center, bw * 0.11f, p, pulse, charge, time)
}

private fun DrawScope.drawOverlord(
    cx: Float,
    cy: Float,
    bw: Float,
    bh: Float,
    p: BossPalette,
    pulse: Float,
    charge: Float,
    time: Float
) {
    val center = Offset(cx, cy)
    repeat(6) { i ->
        val angle = -time * 25f + i * 60f
        rotate(degrees = angle, pivot = center) {
            val seg = Path().apply {
                moveTo(cx - bw * 0.06f, cy - bh * 0.58f)
                lineTo(cx + bw * 0.06f, cy - bh * 0.58f)
                lineTo(cx + bw * 0.10f, cy - bh * 0.42f)
                lineTo(cx - bw * 0.10f, cy - bh * 0.42f)
                close()
            }
            drawPath(seg, if (i % 2 == 0) p.armor else p.body)
            drawPath(seg, p.accent.copy(alpha = 0.5f), style = Stroke(width = bw * 0.012f))
        }
    }

    val hull = Path().apply {
        moveTo(cx - bw * 0.42f, cy + bh * 0.18f)
        lineTo(cx - bw * 0.30f, cy - bh * 0.26f)
        lineTo(cx - bw * 0.12f, cy - bh * 0.40f)
        lineTo(cx + bw * 0.12f, cy - bh * 0.40f)
        lineTo(cx + bw * 0.30f, cy - bh * 0.26f)
        lineTo(cx + bw * 0.42f, cy + bh * 0.18f)
        lineTo(cx, cy + bh * 0.36f)
        close()
    }
    drawPath(hull, p.body)
    drawPath(hull, p.accent.copy(alpha = 0.35f), style = Stroke(width = bw * 0.02f))

    drawRect(p.armor, Offset(cx - bw * 0.30f, cy - bh * 0.06f), Size(bw * 0.60f, bh * 0.10f))
    drawRect(p.armor, Offset(cx - bw * 0.22f, cy + bh * 0.12f), Size(bw * 0.44f, bh * 0.08f))

    repeat(5) { i ->
        val sx = cx + (i - 2) * bw * 0.13f
        val spikeH = if (i == 2) bh * 0.26f else bh * 0.18f
        val spike = Path().apply {
            moveTo(sx - bw * 0.045f, cy - bh * 0.38f)
            lineTo(sx, cy - bh * 0.38f - spikeH)
            lineTo(sx + bw * 0.045f, cy - bh * 0.38f)
            close()
        }
        drawPath(spike, p.accent)
    }

    for (side in listOf(-1f, 1f)) {
        val px = cx + side * bw * 0.34f
        drawRoundRect(
            color = p.armor,
            topLeft = Offset(px - bw * 0.07f, cy - bh * 0.10f),
            size = Size(bw * 0.14f, bh * 0.28f),
            cornerRadius = CornerRadius(bw * 0.03f)
        )
        drawRoundRect(
            color = p.accent,
            topLeft = Offset(px - bw * 0.03f, cy + bh * 0.10f),
            size = Size(bw * 0.06f, bh * 0.12f),
            cornerRadius = CornerRadius(bw * 0.01f)
        )
    }

    drawCircle(p.armor, bw * 0.18f, center)
    drawBossCore(center, bw * 0.12f, p, pulse, charge, time)

    val beacon = Offset(cx, cy - bh * 0.64f)
    drawCircle(p.core.copy(alpha = 0.30f * pulse), bw * 0.08f * pulse, beacon)
    drawCircle(p.core, bw * 0.035f, beacon)
}

private fun DrawScope.drawBossHealthBar(
    cx: Float,
    cy: Float,
    bw: Float,
    bh: Float,
    boss: Boss
) {
    val barWidth = bw * 0.85f
    val barHeight = bh * 0.07f
    val barX = cx - barWidth / 2f
    val barY = cy - bh * 0.58f - barHeight - 4.dp.toPx()
    val healthFraction = boss.health.toFloat() / boss.maxHealth
    val hpColor = when {
        healthFraction > 0.6f -> Color(0xFF4CAF50)
        healthFraction > 0.3f -> Color(0xFFFFEB3B)
        else -> Color(0xFFE53935)
    }

    drawRoundRect(color = Color(0xFF1A1A1A), topLeft = Offset(barX - 1.dp.toPx(), barY - 1.dp.toPx()),
        size = Size(barWidth + 2.dp.toPx(), barHeight + 2.dp.toPx()),
        cornerRadius = CornerRadius(barHeight / 2f + 1.dp.toPx()))
    drawRoundRect(color = Color(0xFF444444), topLeft = Offset(barX, barY),
        size = Size(barWidth, barHeight),
        cornerRadius = CornerRadius(barHeight / 2f))
    if (healthFraction > 0f) {
        drawRoundRect(color = hpColor, topLeft = Offset(barX, barY),
            size = Size(barWidth * healthFraction, barHeight),
            cornerRadius = CornerRadius(barHeight / 2f))
    }
}

private fun DrawScope.drawBossDeath(xFraction: Float, yFraction: Float, timer: Float) {
    val progress = (1f - timer / 0.9f).coerceIn(0f, 1f)
    val cx = xFraction * size.width
    val cy = yFraction * size.height
    val base = minOf(size.width, size.height) * 0.06f
    val center = Offset(cx, cy)

    drawCircle(
        color = Color.White.copy(alpha = (1f - progress) * 0.85f),
        radius = base * (1f + progress * 1.2f),
        center = center
    )
    drawCircle(
        color = Color(0xFFFF7043).copy(alpha = (1f - progress) * 0.6f),
        radius = base * (0.8f + progress * 0.6f),
        center = center
    )
    repeat(3) { i ->
        val p = ((progress + i * 0.18f) % 1f)
        val radius = base * (0.5f + p * 3.2f)
        drawCircle(
            color = Color(0xFFFFD54F).copy(alpha = (1f - p) * 0.7f),
            radius = radius,
            center = center,
            style = Stroke(width = base * 0.12f * (1f - p) + 1f)
        )
    }
}

private fun DrawScope.drawBossLaser(laser: BossLaser, time: Float) {
    val w = size.width
    val h = size.height
    val topY = 0f
    val bottomY = h

    if (laser.firing) {
        val centerX = laser.xFraction * w
        val density = 0.5f + 0.5f * sin(time * 7.5f)
        val flicker = 0.9f + 0.1f * sin(time * 63f)
        val glowW = (14f + 72f * density).dp.toPx()
        val beamW = (6f + 28f * density).dp.toPx()
        val coreW = (1.5f + 6f * density).dp.toPx()
        val glowAlpha = (0.08f + 0.24f * density) * flicker

        drawRect(
            color = Color(0xFFFF1744).copy(alpha = glowAlpha),
            topLeft = Offset(centerX - glowW / 2f, topY),
            size = Size(glowW, bottomY - topY)
        )
        drawRect(
            color = Color(0xFFFF5252).copy(alpha = (0.30f + 0.45f * density) * flicker),
            topLeft = Offset(centerX - beamW / 2f, topY),
            size = Size(beamW, bottomY - topY)
        )
        drawRect(
            color = Color.White.copy(alpha = (0.55f + 0.4f * density) * flicker),
            topLeft = Offset(centerX - coreW / 2f, topY),
            size = Size(coreW, bottomY - topY)
        )

        val sparkLife = 0.25f + 0.75f * density
        for (i in 0 until 20) {
            val p = ((time * (0.35f + (i % 6) * 0.09f) + i * 0.137f) % 1f)
            val spread = (2f + (i % 5) * 2.4f).dp.toPx() * (0.45f + density * 0.8f)
            val drift = sin(time * 6f + i * 1.9f) * spread * 0.45f
            val side = if (i % 2 == 0) spread else -spread
            val px = centerX + drift + side * 0.35f
            val py = p * h
            val color = when (i % 3) {
                0 -> Color.White
                1 -> Color(0xFFFFEB3B)
                else -> Color(0xFFFF8A80)
            }
            drawCircle(
                color = color.copy(alpha = (1f - p) * 0.75f * sparkLife),
                radius = (0.8f + (i % 3) * 1.1f).dp.toPx() * (0.65f + density * 0.7f),
                center = Offset(px, py)
            )
        }

        for (i in 0..2) {
            val p = ((time * 0.9f + i / 3f) % 1f)
            drawCircle(
                color = Color(0xFFFFEB3B).copy(alpha = (1f - p) * 0.75f * density),
                radius = 5.dp.toPx() * (1f - p * 0.4f),
                center = Offset(centerX, p * h)
            )
            drawCircle(
                color = Color.White.copy(alpha = (1f - p) * 0.6f * density),
                radius = 2.dp.toPx(),
                center = Offset(centerX, p * h)
            )
        }
    } else {
        val progress = (laser.chargeTimer / 1.6f).coerceIn(0f, 1f)
        val pulse = 0.65f + 0.35f * sin(time * 18f)
        val cx = laser.xFraction * w
        drawRect(color = Color(0xFFFF1744).copy(alpha = progress * 0.22f * pulse),
            topLeft = Offset(cx - 2.dp.toPx(), topY), size = Size(4.dp.toPx(), bottomY - topY))
        val chargeY = (time * 1.5f % 1f)
        drawCircle(
            color = Color(0xFFFFEB3B).copy(alpha = progress * 0.85f),
            radius = 5.dp.toPx() * (0.8f + 0.2f * pulse),
            center = Offset(cx, chargeY * bottomY)
        )
        drawCircle(
            color = Color(0xFFFF5252).copy(alpha = progress * 0.7f * pulse),
            radius = 10.dp.toPx() * (0.8f + 0.2f * pulse),
            center = Offset(cx, bottomY - 10.dp.toPx()),
            style = Stroke(width = 2.dp.toPx())
        )
        drawCircle(
            color = Color(0xFFFF5252).copy(alpha = progress * 0.5f * pulse),
            radius = 4.dp.toPx() * (0.8f + 0.2f * pulse),
            center = Offset(cx, bottomY - 10.dp.toPx())
        )
    }
}

private fun DrawScope.drawBossProjectile(proj: BossProjectile) {
    val w = size.width
    val h = size.height
    val cx = proj.xFraction * w
    val cy = proj.yFraction * h
    val radius = 6.dp.toPx()

    drawCircle(
        color = Color(0xFFFF5722).copy(alpha = 0.4f),
        radius = radius * 1.8f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color(0xFFFF5722),
        radius = radius,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color(0xFFFFEB3B).copy(alpha = 0.8f),
        radius = radius * 0.5f,
        center = Offset(cx, cy)
    )
}


