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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxWidth
import com.example.overrun.game.BOSS_DEATH_SECONDS
import com.example.overrun.game.Blast
import com.example.overrun.game.BlastKind
import com.example.overrun.game.Boss
import com.example.overrun.game.ParticleShape
import com.example.overrun.ui.components.withLayerAlpha
import com.example.overrun.ui.components.GameButtonStyle
import com.example.overrun.ui.components.GameButton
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
import com.example.overrun.ui.components.drawSparkShip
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
                drawBoss(state.boss, state.survivalTimeSec, state.currentLevel, state.bossHitFlashTimer)
            }

            if (state.bossDeathTimer > 0f) {
                drawBossWreck(
                    state.bossDeathXFraction,
                    state.bossDeathYFraction,
                    state.bossDeathTimer,
                    state.survivalTimeSec,
                    state.currentLevel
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

            drawPlayer(
                state.playerXFraction,
                state.playerYFraction,
                state.invulnerableTimer > 0f && state.bossDeathTimer <= 0f,
                state.survivalTimeSec,
                state.muzzleFlashTimer
            )

            if (state.shieldTimer > 0f) {
                val shieldCenter = Offset(
                    state.playerXFraction * size.width,
                    state.playerYFraction * size.height
                )
                val shieldRadius = EntitySize.PLAYER_WIDTH * size.width * 1.4f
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

            for (blast in state.blasts) {
                drawBlast(blast)
            }

            drawCombatOverlays(state)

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
                    GameButton(
                        text = "Resume",
                        onClick = onTogglePause,
                        style = GameButtonStyle.PRIMARY,
                        modifier = Modifier.width(240.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    GameButton(
                        text = if (state.soundMuted) "Sound: Off" else "Sound: On",
                        onClick = onToggleMute,
                        modifier = Modifier.width(240.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    GameButton(text = "Settings", onClick = onOpenSettings, modifier = Modifier.width(240.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    GameButton(
                        text = "Quit to Menu",
                        onClick = onQuitToMenu,
                        style = GameButtonStyle.DANGER,
                        modifier = Modifier.width(240.dp)
                    )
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

private val HudShadow = Shadow(color = Color.Black.copy(alpha = 0.75f), blurRadius = 8f)
private val HudLabel = Color(0xFFA9DCF7)
private val HudFill = Color(0x59101626)

@Composable
private fun HUD(
    state: GameState,
    onTogglePause: () -> Unit,
    onUseBomb: () -> Unit
) {
    val scale = if (state.largeHudText) 1.2f else 1f
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 12.dp, top = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                HudCaption("SCORE", scale)
                Text(
                    text = "${state.score}",
                    color = Color.White,
                    fontSize = (24 * scale).sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(shadow = HudShadow)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HeartRow(health = state.playerHealth, maxHealth = state.playerMaxHealth, scale = scale)
                Spacer(modifier = Modifier.height(6.dp))
                val seconds = state.survivalTimeSec.toInt()
                Text(
                    text = "%d:%02d".format(seconds / 60, seconds % 60),
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = (14 * scale).sp,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(shadow = HudShadow)
                )
            }

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HudCaption("LEVEL ${state.currentLevel}", scale)
                Spacer(modifier = Modifier.width(10.dp))
                PauseButton(paused = state.paused, onClick = onTogglePause)
            }
        }

        if (state.boss == null && !state.paused) {
            val bossIn = bossSpawnTimeForLevel(state.currentLevel) - state.survivalTimeSec
            if (bossIn > 0f && bossIn <= 6f) {
                Text(
                    text = "BOSS IN ${ceil(bossIn).toInt()}",
                    color = Color(0xFFFF6B5E),
                    fontSize = (15 * scale).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    style = TextStyle(shadow = HudShadow),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 74.dp)
                )
            }
        }

        Column(
            modifier = Modifier.padding(start = 18.dp, top = 74.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (state.combo >= 2) {
                Text(
                    text = "COMBO x${(1 + state.combo / 8).coerceAtMost(5)}",
                    color = Color(0xFFFFB74D),
                    fontSize = (13 * scale).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    style = TextStyle(shadow = HudShadow)
                )
            }
            if (state.shieldTimer > 0f) {
                Text(
                    text = "SHIELD ${ceil(state.shieldTimer).toInt()}s",
                    color = Color(0xFF4FC3F7),
                    fontSize = (13 * scale).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    style = TextStyle(shadow = HudShadow)
                )
            }
        }

        BombButton(
            bombs = state.bombs,
            onClick = onUseBomb,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
        )

        val buffs = remember(state.hasPiercing, state.extraShooterCount, state.fireIntervalMs) {
            buildList {
                if (state.hasPiercing) add("Piercing")
                if (state.extraShooterCount > 0) add("Multi-shot")
                if (state.fireIntervalMs < 400) add("Fast Fire")
            }
        }

        if (buffs.isNotEmpty()) {
            Text(
                text = buffs.joinToString("  ·  "),
                color = Color.White.copy(alpha = 0.7f),
                fontSize = (12 * scale).sp,
                style = TextStyle(shadow = HudShadow),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 18.dp, bottom = 18.dp)
            )
        }
    }
}

@Composable
private fun HudCaption(text: String, scale: Float) {
    Text(
        text = text,
        color = HudLabel,
        fontSize = (11 * scale).sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.5.sp,
        style = TextStyle(shadow = HudShadow)
    )
}

@Composable
private fun HeartRow(health: Int, maxHealth: Int, scale: Float) {
    Canvas(
        modifier = Modifier
            .width((maxHealth * 22 * scale).dp)
            .height((18 * scale).dp)
            .semantics { contentDescription = "$health of $maxHealth lives" }
    ) {
        val slot = size.width / maxHealth.coerceAtLeast(1)
        val heart = size.height
        for (i in 0 until maxHealth) {
            val left = i * slot + (slot - heart) / 2f
            val path = Path().apply {
                moveTo(left + heart * 0.5f, heart * 0.96f)
                cubicTo(left - heart * 0.12f, heart * 0.56f, left + heart * 0.02f, heart * 0.02f, left + heart * 0.28f, heart * 0.06f)
                quadraticTo(left + heart * 0.42f, heart * 0.08f, left + heart * 0.5f, heart * 0.24f)
                quadraticTo(left + heart * 0.58f, heart * 0.08f, left + heart * 0.72f, heart * 0.06f)
                cubicTo(left + heart * 0.98f, heart * 0.02f, left + heart * 1.12f, heart * 0.56f, left + heart * 0.5f, heart * 0.96f)
                close()
            }
            if (i < health) {
                drawPath(
                    path,
                    Brush.verticalGradient(listOf(Color(0xFFFF7A6E), Color(0xFFE53935)), startY = 0f, endY = heart)
                )
                drawCircle(Color.White.copy(alpha = 0.55f), heart * 0.075f, Offset(left + heart * 0.27f, heart * 0.27f))
            } else {
                drawPath(path, Color.White.copy(alpha = 0.16f))
            }
        }
    }
}

@Composable
private fun PauseButton(paused: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(HudFill)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = if (paused) "Resume game" else "Pause game" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(16.dp)) {
            val w = size.width
            val h = size.height
            if (paused) {
                drawPath(
                    Path().apply {
                        moveTo(w * 0.2f, 0f)
                        lineTo(w, h / 2f)
                        lineTo(w * 0.2f, h)
                        close()
                    },
                    Color.White
                )
            } else {
                drawRoundRect(Color.White, Offset(w * 0.14f, 0f), Size(w * 0.26f, h), CornerRadius(w * 0.06f))
                drawRoundRect(Color.White, Offset(w * 0.6f, 0f), Size(w * 0.26f, h), CornerRadius(w * 0.06f))
            }
        }
    }
}

@Composable
private fun BombButton(bombs: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ready = bombs > 0
    Box(modifier = modifier.size(68.dp)) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(58.dp)
                .alpha(if (ready) 1f else 0.45f)
                .clip(CircleShape)
                .background(HudFill)
                .clickable(enabled = ready, role = Role.Button, onClick = onClick)
                .semantics {
                    contentDescription = if (ready) "Use bomb, $bombs remaining" else "No bombs remaining"
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(30.dp)) {
                val w = size.width
                val body = Offset(w * 0.45f, w * 0.58f)
                val radius = w * 0.36f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF8C97A8), Color(0xFF39414E)),
                        center = body - Offset(radius * 0.4f, radius * 0.4f),
                        radius = radius * 1.6f
                    ),
                    radius = radius,
                    center = body
                )
                val fuse = Path().apply {
                    moveTo(w * 0.66f, w * 0.3f)
                    quadraticTo(w * 0.74f, w * 0.1f, w * 0.88f, w * 0.14f)
                }
                drawPath(fuse, Color(0xFFD8CDB8), style = Stroke(w * 0.07f, cap = StrokeCap.Round))
                drawCircle(Color(0xFFFFC56B), w * 0.09f, Offset(w * 0.9f, w * 0.14f))
            }
        }
        if (ready) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF9800)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "$bombs", color = Color(0xFF1F1000), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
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

private fun DrawScope.drawPlayer(
    xFraction: Float,
    yFraction: Float,
    invulnerable: Boolean,
    time: Float,
    muzzleFlash: Float
) {
    if (invulnerable && (time * 12f).toInt() % 2 == 0) return
    val unit = EntitySize.PLAYER_WIDTH * size.width * 1.05f
    val flash = (muzzleFlash / 0.07f).coerceIn(0f, 1f)
    val cx = xFraction * size.width
    val cy = yFraction * size.height + sin(time * 2.6f) * size.height * 0.002f + flash * unit * 0.05f
    drawSparkShip(cx = cx, cy = cy, unit = unit, time = time)
    if (flash > 0f) {
        val nose = Offset(cx, cy - unit * 1.32f)
        drawCircle(Color(0xFFFFC56B).copy(alpha = 0.4f * flash), unit * 0.34f * (0.7f + flash * 0.5f), nose)
        drawCircle(Color.White.copy(alpha = 0.9f * flash), unit * 0.12f, nose)
    }
}

private fun DrawScope.drawParticle(particle: Particle) {
    val life = (1f - particle.ageSec / particle.lifetimeSec).coerceIn(0f, 1f)
    val center = Offset(particle.xFraction * size.width, particle.yFraction * size.height)
    val color = Color(particle.color)
    when (particle.shape) {
        ParticleShape.DOT -> drawCircle(
            color = color.copy(alpha = life),
            radius = 2.dp.toPx() + 3.dp.toPx() * life,
            center = center
        )
        ParticleShape.SPARK -> drawLine(
            color = color.copy(alpha = life),
            start = center,
            end = center - Offset(particle.vx * size.width * 0.05f, particle.vy * size.height * 0.05f),
            strokeWidth = 1.5.dp.toPx() + 1.dp.toPx() * life,
            cap = StrokeCap.Round
        )
        ParticleShape.SHARD -> {
            val s = 5.dp.toPx() * particle.size
            rotate(particle.ageSec * particle.spin * 57f, pivot = center) {
                val shard = Path().apply {
                    moveTo(center.x, center.y - s)
                    lineTo(center.x + s * 0.8f, center.y + s * 0.5f)
                    lineTo(center.x - s * 0.55f, center.y + s * 0.8f)
                    close()
                }
                drawPath(shard, color.copy(alpha = life.coerceAtMost(0.5f) * 2f))
            }
        }
    }
}

private fun DrawScope.drawCombatOverlays(state: GameState) {
    val damage = (state.damageFlashTimer / 0.45f).coerceIn(0f, 1f)
    val critical = state.playerHealth == 1 && state.bossDeathTimer <= 0f
    val warning = if (critical && !state.reduceMotion) 0.16f + 0.09f * sin(state.survivalTimeSec * 6f) else 0f
    val edge = (damage * 0.55f).coerceAtLeast(warning)
    if (edge > 0f) {
        drawRect(
            brush = Brush.radialGradient(
                0.45f to Color.Transparent,
                1f to Color(0xFFFF1F2E).copy(alpha = edge),
                center = center,
                radius = size.maxDimension * 0.62f
            )
        )
    }
    if (state.bossDeathTimer in 0.01f..0.45f && !state.reduceMotion) {
        val flash = ((state.bossDeathTimer - 0.05f) / 0.4f).coerceIn(0f, 1f)
        drawRect(Color(0xFFFFF1D8).copy(alpha = flash * 0.6f))
    }
}

private fun DrawScope.drawBlast(blast: Blast) {
    val progress = (blast.ageSec / blast.lifetimeSec).coerceIn(0f, 1f)
    val center = Offset(blast.xFraction * size.width, blast.yFraction * size.height)
    val color = Color(blast.color)
    val grow = 1f - (1f - progress) * (1f - progress)
    val radius = blast.radius * size.width * (0.3f + 0.7f * grow)
    val fade = 1f - progress
    if (blast.kind == BlastKind.RING) {
        drawCircle(
            color = color.copy(alpha = 0.75f * fade),
            radius = radius,
            center = center,
            style = Stroke(width = (radius * 0.1f * fade).coerceAtLeast(1f))
        )
        return
    }
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color.White.copy(alpha = fade),
            0.32f to Color(0xFFFFD98A).copy(alpha = 0.95f * fade),
            0.68f to color.copy(alpha = 0.7f * fade),
            1f to color.copy(alpha = 0f),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

private fun DrawScope.drawBullet(xFraction: Float, yFraction: Float, piercing: Boolean) {
    val w = size.width
    val h = size.height
    val cx = xFraction * w
    val cy = yFraction * h
    val half = EntitySize.BULLET_WIDTH * w * 0.32f
    val length = EntitySize.BULLET_HEIGHT * h
    val top = cy - length * 0.5f
    val glow = if (piercing) Color(0xFF5CE1FF) else Color(0xFFFFB347)
    drawOval(glow.copy(alpha = 0.22f), Offset(cx - half * 2.3f, top - half), Size(half * 4.6f, length * 0.8f))
    val bolt = Path().apply {
        moveTo(cx, top)
        quadraticTo(cx + half, top + half * 1.3f, cx + half * 0.72f, top + length * 0.34f)
        lineTo(cx, top + length)
        lineTo(cx - half * 0.72f, top + length * 0.34f)
        quadraticTo(cx - half, top + half * 1.3f, cx, top)
        close()
    }
    drawPath(bolt, Brush.verticalGradient(listOf(glow, glow.copy(alpha = 0f)), startY = top, endY = top + length))
    drawOval(Color.White, Offset(cx - half * 0.46f, top + half * 0.3f), Size(half * 0.92f, length * 0.3f))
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

internal fun DrawScope.drawBossHealthBar(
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

/** The boss hull during its break-up: shuddering, sinking and burning away. */
private fun DrawScope.drawBossWreck(xFraction: Float, yFraction: Float, timer: Float, time: Float, level: Int) {
    val progress = (1f - timer / BOSS_DEATH_SECONDS).coerceIn(0f, 1f)
    val judder = (0.002f + progress * 0.006f)
    val hull = Boss(
        xFraction = xFraction + sin(time * 71f) * judder,
        yFraction = yFraction + progress * progress * 0.05f + cos(time * 57f) * judder * 0.5f
    )
    val fade = (timer / 0.5f).coerceIn(0f, 1f)
    withLayerAlpha(fade) {
        drawBoss(hull, time, level, hitFlash = 0.04f * (1f + sin(time * 40f)), showHealth = false)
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


