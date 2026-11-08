package com.example.overrun.game

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** How fast side-cannon shots fan outward, as a fraction of the screen per second. */
private const val SIDE_SHOT_DRIFT = 0.07f

class GameViewModel(application: Application) : AndroidViewModel(application) {

    var state by mutableStateOf(GameState())
        private set

    private val prefs = application.getSharedPreferences("overrun_prefs", Context.MODE_PRIVATE)
    private val soundManager = SoundManager(application)
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    private fun vibrate(durationMs: Long, amplitude: Int = VibrationEffect.DEFAULT_AMPLITUDE) {
        if (!state.hapticsEnabled) return
        runCatching {
            vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        }
    }

    private fun impactSparks(x: Float, y: Float, color: Long, count: Int = 4): List<Particle> = List(count) {
        val angle = -1.57f + (Random.nextFloat() - 0.5f) * 2.4f
        val speed = 0.18f + Random.nextFloat() * 0.3f
        Particle(
            xFraction = x,
            yFraction = y,
            vx = cos(angle) * speed,
            vy = sin(angle) * speed * 0.6f,
            lifetimeSec = 0.14f + Random.nextFloat() * 0.14f,
            color = color,
            shape = ParticleShape.SPARK
        )
    }

    /** Sparks plus tumbling pieces of hull. [scale] grows with the size of what was destroyed. */
    private fun wreckage(x: Float, y: Float, color: Long, scale: Float = 1f): List<Particle> {
        val sparks = List((8 * scale).toInt()) {
            val angle = Random.nextFloat() * 6.283f
            val speed = (0.2f + Random.nextFloat() * 0.4f) * scale.coerceAtMost(1.5f)
            Particle(
                xFraction = x,
                yFraction = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed * 0.55f,
                lifetimeSec = 0.22f + Random.nextFloat() * 0.26f,
                color = if (Random.nextBoolean()) color else 0xFFFFE9B0,
                shape = ParticleShape.SPARK
            )
        }
        val shards = List((5 * scale).toInt()) {
            val angle = Random.nextFloat() * 6.283f
            val speed = 0.05f + Random.nextFloat() * 0.16f
            Particle(
                xFraction = x,
                yFraction = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed * 0.55f,
                lifetimeSec = 0.5f + Random.nextFloat() * 0.5f,
                color = 0xFF8C7C98,
                shape = ParticleShape.SHARD,
                size = (0.7f + Random.nextFloat() * 0.9f) * scale.coerceAtMost(1.6f),
                spin = (Random.nextFloat() - 0.5f) * 16f
            )
        }
        return sparks + shards
    }

    private fun explosion(x: Float, y: Float, color: Long, radius: Float, core: Float = 1f): List<Blast> = listOf(
        Blast(x, y, radius, 0.32f, color, core = core),
        Blast(x, y, radius * 1.5f, 0.38f, color, BlastKind.RING)
    )

    private fun enemyColor(type: EnemyType): Long = when (type) {
        EnemyType.DRIFTER -> 0xFFFF4B3E
        EnemyType.ZIGZAG -> 0xFFFF4FA0
        EnemyType.SHOOTER -> 0xFFFF9A3C
        EnemyType.TANK -> 0xFFFF5A3A
        EnemyType.DASHER -> 0xFFFFD24A
        EnemyType.SPLITTER -> 0xFFC07BFF
        EnemyType.MITE -> 0xFFFF6B5E
        EnemyType.BULWARK -> 0xFFFF7A3A
    }

    private fun enemyBlastSize(type: EnemyType): Float = when (type) {
        EnemyType.TANK -> 0.16f
        EnemyType.SPLITTER -> 0.12f
        EnemyType.SHOOTER, EnemyType.DASHER -> 0.1f
        EnemyType.MITE -> 0.055f
        EnemyType.BULWARK -> 0.15f
        else -> 0.085f
    }

    /** The slow break-up of a destroyed boss: a run of explosions, then one final blast. */
    private fun advanceBossDeath(s: GameState, previousTimer: Float, deltaSec: Float): GameState {
        val x = s.bossDeathXFraction
        val y = s.bossDeathYFraction
        val finalMoment = 0.45f
        if (previousTimer > finalMoment && s.bossDeathTimer <= finalMoment) {
            soundManager.explosion()
            soundManager.explosion()
            vibrate(180)
            return s.copy(
                blasts = s.blasts + Blast(x, y, 0.36f, 0.7f, 0xFFFFC56B, core = 0.45f) +
                    Blast(x, y, 0.9f, 0.85f, 0xFFFFE9B0, BlastKind.RING) +
                    Blast(x, y, 0.56f, 0.7f, 0xFFFF7A3C, BlastKind.RING),
                particles = s.particles + wreckage(x, y, 0xFFFFA25A, 3.4f),
                shakeAmount = maxOf(s.shakeAmount, 1.15f),
                hitStopTimer = 0.1f
            )
        }
        if (s.bossDeathTimer <= finalMoment) return s
        val next = s.bossChainTimer - deltaSec
        if (next > 0f) return s.copy(bossChainTimer = next)
        val bx = x + (Random.nextFloat() - 0.5f) * EntitySize.BOSS_WIDTH * 1.5f
        val by = y + (Random.nextFloat() - 0.5f) * EntitySize.BOSS_HEIGHT * 0.9f
        soundManager.smallExplosion()
        vibrate(25)
        return s.copy(
            bossChainTimer = 0.11f + Random.nextFloat() * 0.13f,
            blasts = s.blasts + explosion(bx, by, 0xFFFF8A3C, 0.08f + Random.nextFloat() * 0.08f, core = 0.4f),
            particles = s.particles + wreckage(bx, by, 0xFFFFA25A),
            shakeAmount = maxOf(s.shakeAmount, 0.34f)
        )
    }

    private fun explosionParticles(
        x: Float,
        y: Float,
        count: Int = 8,
        color: Long = 0xFFFFB74D
    ): List<Particle> = List(count) {
        val angle = Random.nextFloat() * (Math.PI.toFloat() * 2f)
        val speed = 0.08f + Random.nextFloat() * 0.22f
        Particle(
            xFraction = x,
            yFraction = y,
            vx = cos(angle) * speed,
            vy = sin(angle) * speed,
            lifetimeSec = 0.35f + Random.nextFloat() * 0.3f,
            color = color
        )
    }

    init {
        val completed = prefs.getInt("last_completed_level", 0)
        val scores = List(5) { i -> prefs.getInt("best_score_${i + 1}", 0) }
        val stars = List(5) { i -> prefs.getInt("best_stars_${i + 1}", 0) }
        val combos = List(5) { i -> prefs.getInt("best_combo_${i + 1}", 0) }
        val times = List(5) { i -> prefs.getFloat("best_time_${i + 1}", 0f) }
        val muted = prefs.getBoolean("sound_muted", false)
        val musicVolume = prefs.getFloat("music_volume", 0.25f)
        val sfxVolume = prefs.getFloat("sfx_volume", 1f)
        soundManager.setMuted(muted)
        soundManager.setMusicVolume(musicVolume)
        soundManager.setSfxVolume(sfxVolume)
        state = state.copy(
            bestScores = scores,
            bestStars = stars,
            bestCombos = combos,
            bestTimes = times,
            lastCompletedLevel = completed,
            soundMuted = muted,
            musicVolume = musicVolume,
            sfxVolume = sfxVolume,
            reduceMotion = prefs.getBoolean("reduce_motion", false),
            screenShakeEnabled = prefs.getBoolean("screen_shake", true),
            hapticsEnabled = prefs.getBoolean("haptics", true),
            largeHudText = prefs.getBoolean("large_hud_text", false),
            endlessBestScore = prefs.getInt("endless_best_score", 0),
            endlessBestStage = prefs.getInt("endless_best_stage", 0)
        )
        soundManager.startMenuMusic()
    }

    override fun onCleared() {
        soundManager.release()
    }

    private fun withUserPrefs(newState: GameState): GameState = newState.copy(
        bestScores = state.bestScores,
        bestStars = state.bestStars,
        bestCombos = state.bestCombos,
        bestTimes = state.bestTimes,
        lastCompletedLevel = state.lastCompletedLevel,
        soundMuted = state.soundMuted,
        musicVolume = state.musicVolume,
        sfxVolume = state.sfxVolume,
        reduceMotion = state.reduceMotion,
        screenShakeEnabled = state.screenShakeEnabled,
        hapticsEnabled = state.hapticsEnabled,
        largeHudText = state.largeHudText,
        endlessBestScore = state.endlessBestScore,
        endlessBestStage = state.endlessBestStage
    )

    fun onStartEndless() {
        soundManager.stopBossMusic()
        soundManager.startBgm()
        val build = TalentBuild()
        state = withUserPrefs(
            GameState(
                phase = GamePhase.PLAYING,
                endless = true,
                playerHealth = build.maxHealth,
                levelBannerTimer = 2.5f
            ).withTalentBuild(build)
        )
    }

    /** Stores a finished Endless run if it beat the record, and notes that it did. */
    private fun GameState.withEndlessRecord(): GameState {
        if (!endless) return this
        val beatScore = score > endlessBestScore
        val bestScore = maxOf(score, endlessBestScore)
        val bestStage = maxOf(endlessStage, endlessBestStage)
        prefs.edit()
            .putInt("endless_best_score", bestScore)
            .putInt("endless_best_stage", bestStage)
            .apply()
        return copy(endlessBestScore = bestScore, endlessBestStage = bestStage, endlessNewBest = beatScore)
    }

    /** Each full cycle through the five arenas makes the next one harder. */
    private fun endlessLoop(): Int = if (state.endless) (state.endlessStage - 1) / 5 else 0

    fun onLaunch() {
        soundManager.powerup()
        vibrate(40)
    }

    fun onStartGame() {
        state = withUserPrefs(
            GameState(
                phase = GamePhase.STORY,
                storyBubbleIndex = 0
            )
        )
    }

    fun onBackToStart() {
        soundManager.startMenuMusic()
        state = withUserPrefs(GameState())
    }

    fun selectLevel(level: Int) {
        soundManager.stopBossMusic()
        soundManager.startBgm()
        val build = TalentBuild()
        state = withUserPrefs(
            GameState(
                phase = GamePhase.PLAYING,
                currentLevel = level,
                playerHealth = build.maxHealth,
                levelBannerTimer = 2.5f
            ).withTalentBuild(build)
        )
    }

    fun onChooseTalent(id: TalentId) {
        if (state.phase != GamePhase.PLAYING || id !in state.talentChoices) return
        if (!state.talentBuild.isAvailable(id)) return

        val build = state.talentBuild.withRank(id)
        var s = state.withTalentBuild(build)
        s = when (id) {
            TalentId.REINFORCED_PLATING -> s.copy(
                playerHealth = minOf(s.playerMaxHealth, s.playerHealth + 1)
            )
            TalentId.SHIELD_CAPACITOR -> s.copy(
                shieldTimer = maxOf(s.shieldTimer, 1f + build.rank(id))
            )
            TalentId.BOMB_BAY -> s.copy(bombs = minOf(9, s.bombs + 1))
            TalentId.EMERGENCY_SHIELDS -> s.copy(emergencyShieldUsed = false)
            else -> s
        }
        state = s.copy(talentChoices = emptyList())
        soundManager.powerup()
        vibrate(40)
    }

    fun onAdvanceStory() {
        val next = state.storyBubbleIndex + 1
        if (next >= storyBubbles.size) {
            state = state.copy(
                phase = GamePhase.LEVEL_SELECT,
                storyBubbleIndex = 0
            )
        } else {
            state = state.copy(storyBubbleIndex = next)
        }
    }

    fun onSkipStory() {
        state = state.copy(
            phase = GamePhase.LEVEL_SELECT,
            storyBubbleIndex = 0
        )
    }

    fun onWarpFinished() {
        if (state.phase != GamePhase.WARP) return
        soundManager.victory()
        state = state.copy(phase = GamePhase.LEVEL_COMPLETE)
    }

    fun onStartEnding() {
        soundManager.startMenuMusic()
        state = state.copy(phase = GamePhase.ENDING, storyBubbleIndex = 0)
    }

    fun onAdvanceEnding() {
        state = state.copy(storyBubbleIndex = minOf(state.storyBubbleIndex + 1, endingPages.size))
    }

    fun onSkipEnding() {
        state = state.copy(storyBubbleIndex = endingPages.size)
    }

    fun onToggleMute() {
        soundManager.toggleMute()
        prefs.edit().putBoolean("sound_muted", soundManager.muted).apply()
        state = state.copy(soundMuted = soundManager.muted)
    }

    fun onOpenSettings() {
        if (state.phase == GamePhase.SETTINGS) return
        val returnPhase = state.phase
        if (returnPhase == GamePhase.PLAYING) {
            soundManager.pauseAll()
            state = state.copy(
                phase = GamePhase.SETTINGS,
                settingsReturnPhase = returnPhase,
                paused = true
            )
        } else {
            state = state.copy(
                phase = GamePhase.SETTINGS,
                settingsReturnPhase = returnPhase
            )
        }
    }

    fun onCloseSettings() {
        val target = state.settingsReturnPhase
        state = state.copy(
            phase = target,
            paused = target == GamePhase.PLAYING
        )
        if (target != GamePhase.PLAYING) soundManager.resumeAll()
    }

    fun onToggleReduceMotion() {
        val value = !state.reduceMotion
        prefs.edit().putBoolean("reduce_motion", value).apply()
        state = state.copy(reduceMotion = value)
    }

    fun onToggleScreenShake() {
        val value = !state.screenShakeEnabled
        prefs.edit().putBoolean("screen_shake", value).apply()
        state = state.copy(screenShakeEnabled = value)
    }

    fun onToggleHaptics() {
        val value = !state.hapticsEnabled
        prefs.edit().putBoolean("haptics", value).apply()
        state = state.copy(hapticsEnabled = value)
    }

    fun onToggleLargeHudText() {
        val value = !state.largeHudText
        prefs.edit().putBoolean("large_hud_text", value).apply()
        state = state.copy(largeHudText = value)
    }

    fun onSetMusicVolume(volume: Float) {
        val value = volume.coerceIn(0f, 1f)
        prefs.edit().putFloat("music_volume", value).apply()
        soundManager.setMusicVolume(value)
        state = state.copy(musicVolume = value)
    }

    fun onSetSfxVolume(volume: Float) {
        val value = volume.coerceIn(0f, 1f)
        prefs.edit().putFloat("sfx_volume", value).apply()
        soundManager.setSfxVolume(value)
        state = state.copy(sfxVolume = value)
    }

    fun onLevelComplete() {
        val lvl = state.currentLevel
        val prevBest = state.bestScores[lvl - 1]
        val newBest = maxOf(state.score, prevBest)

        val newScores = state.bestScores.toMutableList()
        newScores[lvl - 1] = newBest

        val stars = when {
            state.playerHealth >= state.playerMaxHealth -> 3
            state.playerHealth >= 3 -> 2
            else -> 1
        }
        val newStars = state.bestStars.toMutableList()
        newStars[lvl - 1] = maxOf(newStars[lvl - 1], stars)

        val newCompleted = maxOf(state.lastCompletedLevel, lvl)
        prefs.edit()
            .putInt("best_score_$lvl", newBest)
            .putInt("best_stars_$lvl", newStars[lvl - 1])
            .putInt("last_completed_level", newCompleted)
            .apply()

        state = state.copy(
            phase = GamePhase.LEVEL_COMPLETE,
            bestScores = newScores,
            bestStars = newStars,
            earnedStars = stars,
            lastCompletedLevel = newCompleted
        )
    }

    fun onNextLevel() {
        val next = state.currentLevel + 1
        if (next <= 5) selectLevel(next)
    }

    fun onRetry() {
        if (state.endless) onStartEndless() else selectLevel(state.currentLevel)
    }

    fun onMainMenu() {
        if (state.endless) {
            onBackToStart()
            return
        }
        soundManager.startMenuMusic()
        state = state.copy(
            phase = GamePhase.LEVEL_SELECT,
            bestScores = state.bestScores,
            bestStars = state.bestStars,
            lastCompletedLevel = state.lastCompletedLevel,
            soundMuted = state.soundMuted
        )
    }

    fun resetProgress() {
        val editor = prefs.edit()
        for (i in 1..5) {
            editor.remove("best_score_$i")
            editor.remove("best_stars_$i")
            editor.remove("best_combo_$i")
            editor.remove("best_time_$i")
        }
        editor.remove("last_completed_level")
        editor.remove("endless_best_score")
        editor.remove("endless_best_stage")
        editor.apply()
        soundManager.startMenuMusic()
        state = withUserPrefs(GameState(phase = GamePhase.LEVEL_SELECT)).copy(
            bestScores = List(5) { 0 },
            bestStars = List(5) { 0 },
            bestCombos = List(5) { 0 },
            bestTimes = List(5) { 0f },
            lastCompletedLevel = 0,
            endlessBestScore = 0,
            endlessBestStage = 0
        )
    }

    fun onAppBackground() {
        soundManager.pauseAll()
        if (state.phase == GamePhase.PLAYING && !state.paused) {
            state = state.copy(paused = true)
        }
    }

    fun onAppForeground() {
        if (state.phase != GamePhase.PLAYING || !state.paused) {
            soundManager.resumeAll()
        }
    }

    fun onTogglePause() {
        if (state.phase == GamePhase.PLAYING) {
            val newPaused = !state.paused
            state = state.copy(paused = newPaused)
            if (!newPaused) soundManager.resumeAll()
        }
    }

    fun onQuitToMenu() {
        if (state.endless) {
            state = state.withEndlessRecord()
            onBackToStart()
            return
        }
        soundManager.startMenuMusic()
        state = state.copy(
            phase = GamePhase.LEVEL_SELECT,
            paused = false,
            bestScores = state.bestScores,
            bestStars = state.bestStars,
            lastCompletedLevel = state.lastCompletedLevel,
            soundMuted = state.soundMuted
        )
    }

    /**
     * Moves the ship by how far the finger travelled, never to where it touched, so lifting and
     * re-placing a finger can't teleport the ship.
     */
    fun onPlayerMove(dxFraction: Float, dyFraction: Float) {
        if (state.phase != GamePhase.PLAYING || state.paused || state.talentChoices.isNotEmpty()) return
        state = state.copy(
            playerXFraction = (state.playerXFraction + dxFraction).coerceIn(
                EntitySize.PLAYER_WIDTH / 2f,
                1f - EntitySize.PLAYER_WIDTH / 2f
            ),
            playerYFraction = (state.playerYFraction + dyFraction).coerceIn(
                EntitySize.PLAYER_MIN_Y,
                EntitySize.PLAYER_MAX_Y
            )
        )
    }

    fun onUseBomb() {
        if (state.phase != GamePhase.PLAYING || state.paused || state.bombs <= 0) return
        val s = state
        var newScore = s.score + (s.enemies.size * 5 * s.scoreMultiplier).toInt()
        var boss = s.boss
        var bossDefeated = s.bossJustDefeated
        var bossDeathTimer = s.bossDeathTimer
        var bossDeathX = s.bossDeathXFraction
        var bossDeathY = s.bossDeathYFraction
        if (boss != null) {
            val newHealth = boss.health - s.bombDamage * HEALTH_PER_HIT
            if (newHealth <= 0) {
                newScore += ((50 + s.currentLevel * 20) * s.scoreMultiplier).toInt()
                bossDeathTimer = BOSS_DEATH_SECONDS
                bossDeathX = boss.xFraction
                bossDeathY = boss.yFraction
                boss = null
                bossDefeated = true
            } else {
                boss = boss.copy(health = newHealth)
            }
        }
        soundManager.bomb()
        vibrate(80)
        var particles = s.particles
        var blasts = s.blasts + Blast(
            s.playerXFraction,
            s.playerYFraction,
            1.7f,
            0.6f,
            0xFFBFE8FF,
            BlastKind.RING
        )
        for (enemy in s.enemies) {
            particles = particles + wreckage(enemy.xFraction, enemy.yFraction, enemyColor(enemy.type))
            blasts = blasts + explosion(
                enemy.xFraction,
                enemy.yFraction,
                enemyColor(enemy.type),
                enemyBlastSize(enemy.type)
            )
        }
        s.boss?.let { bossBefore ->
            particles = particles + explosionParticles(
                bossBefore.xFraction,
                bossBefore.yFraction,
                if (boss == null) 24 else 8,
                0xFFFF7043
            )
        }
        state = s.copy(
            bombs = s.bombs - 1,
            enemies = emptyList(),
            bossProjectiles = emptyList(),
            boss = boss,
            bossJustDefeated = bossDefeated,
            bossDeathTimer = bossDeathTimer,
            bossDeathXFraction = bossDeathX,
            bossDeathYFraction = bossDeathY,
            score = newScore,
            invulnerableTimer = maxOf(s.invulnerableTimer, 1.5f),
            bombFlashTimer = 0.5f,
            shakeAmount = maxOf(s.shakeAmount, 1.2f),
            hitStopTimer = 0.07f,
            blasts = blasts,
            particles = particles
        )
    }

    private fun comboMultiplier(combo: Int): Int = (1 + combo / 8).coerceAtMost(5)

    private fun levelSpeedMult() = 0.55f + state.currentLevel * 0.1f
    private fun levelSpawnInterval() =
        maxOf(0.45f, 1.5f - (state.currentLevel - 1) * 0.15f) / (1f + endlessLoop() * 0.18f)
    private fun levelBossSpawnTime() = state.bossArrivalSec()
    private fun levelBossHp() =
        ((20 + state.currentLevel * 14) * HEALTH_PER_HIT * (1f + endlessLoop() * 0.7f)).toInt()
    private fun levelBossBurst() = when (state.currentLevel) { 1 -> 1; 2 -> 2; 3 -> 2; else -> 3 }
    private fun levelBossFireInterval() =
        maxOf(0.7f, when (state.currentLevel) { 1 -> 2.6f; 2 -> 2.1f; 3 -> 1.8f; 4 -> 1.5f; else -> 1.3f } / (1f + endlessLoop() * 0.12f))
    private fun levelBossSpeed() = 0.08f + state.currentLevel * 0.02f
    private fun levelEnemySpeed() = (0.11f + state.currentLevel * 0.02f) * minOf(1.6f, 1f + endlessLoop() * 0.1f)
    private fun bossPatternForLevel(level: Int) = when (level) {
        1 -> BossPattern.AIMED
        2 -> BossPattern.FAN
        3 -> BossPattern.SPIRAL
        4 -> BossPattern.RING
        else -> BossPattern.LASER_SWEEP
    }

    fun tick(frameMs: Float) {
        if (state.phase != GamePhase.PLAYING || state.paused || state.talentChoices.isNotEmpty()) return

        var s = state
        if (s.hitStopTimer > 0f) {
            state = s.copy(hitStopTimer = maxOf(0f, s.hitStopTimer - frameMs / 1000f))
            return
        }
        // Time slows for the first moments of a boss breaking apart.
        val slowMotion = s.bossDeathTimer > BOSS_DEATH_SECONDS - 0.7f
        val deltaMs = if (slowMotion) frameMs * 0.4f else frameMs
        val deltaSec = deltaMs / 1000f
        val previousBossDeathTimer = s.bossDeathTimer
        s = s.copy(
            muzzleFlashTimer = maxOf(0f, s.muzzleFlashTimer - deltaSec),
            damageFlashTimer = maxOf(0f, s.damageFlashTimer - deltaSec),
            bossHitFlashTimer = maxOf(0f, s.bossHitFlashTimer - deltaSec),
            blasts = s.blasts.mapNotNull { blast ->
                val age = blast.ageSec + deltaSec
                if (age > blast.lifetimeSec) null else blast.copy(ageSec = age)
            }.takeLast(40),
            invulnerableTimer = maxOf(0f, s.invulnerableTimer - deltaSec),
            shieldTimer = maxOf(0f, s.shieldTimer - deltaSec),
            bombFlashTimer = maxOf(0f, s.bombFlashTimer - deltaSec),
            waveBannerTimer = maxOf(0f, s.waveBannerTimer - deltaSec),
            formationBannerTimer = maxOf(0f, s.formationBannerTimer - deltaSec),
            supplyDropBannerTimer = maxOf(0f, s.supplyDropBannerTimer - deltaSec),
            supplyShipTimer = maxOf(0f, s.supplyShipTimer - deltaSec),
            levelBannerTimer = maxOf(0f, s.levelBannerTimer - deltaSec),
            bossWarningTimer = maxOf(0f, s.bossWarningTimer - deltaSec),
            bossDeathTimer = maxOf(0f, s.bossDeathTimer - deltaSec),
            shakeAmount = maxOf(0f, s.shakeAmount - deltaSec * 2.5f),
            floatingTexts = s.floatingTexts.mapNotNull { text ->
                val age = text.ageSec + deltaSec
                if (age > 0.9f) null else text.copy(
                    ageSec = age,
                    yFraction = text.yFraction - 0.25f * deltaSec
                )
            },
            particles = s.particles.mapNotNull { particle ->
                val age = particle.ageSec + deltaSec
                if (age > particle.lifetimeSec) null else particle.copy(
                    ageSec = age,
                    xFraction = particle.xFraction + particle.vx * deltaSec,
                    yFraction = particle.yFraction + particle.vy * deltaSec,
                    vy = particle.vy + 0.25f * deltaSec
                )
            }.takeLast(180)
        )
        if (s.bossDeathTimer > 0f) {
            // Nothing can hurt Kade once the boss is finished.
            s = advanceBossDeath(s, previousBossDeathTimer, deltaSec).copy(
                bossProjectiles = emptyList(),
                bossLaser = BossLaser(),
                invulnerableTimer = maxOf(s.invulnerableTimer, 0.3f)
            )
        }

        val newComboTimer = maxOf(0f, s.comboTimer - deltaSec)
        s = if (s.combo > 0 && newComboTimer <= 0f) {
            s.copy(combo = 0, comboTimer = 0f)
        } else {
            s.copy(comboTimer = newComboTimer)
        }

        s = s.copy(survivalTimeSec = s.survivalTimeSec + deltaSec)

        if (s.boss == null && s.bossDeathTimer <= 0f) {
            val newWave = 1 + ((s.survivalTimeSec - s.stageStartSec) / 12f).toInt()
            if (newWave != s.wave) {
                val waveBonus = (50 * newWave * s.scoreMultiplier).toInt()
                val bonusX = 0.3f + Random.nextFloat() * 0.4f
                val healedHealth = minOf(s.playerMaxHealth, s.playerHealth + s.healPerWave)
                val healAmount = healedHealth - s.playerHealth
                s = s.copy(
                    wave = newWave,
                    waveBannerTimer = 2f,
                    playerHealth = healedHealth,
                    score = s.score + waveBonus,
                    floatingTexts = s.floatingTexts +
                        FloatingText("WAVE BONUS +$waveBonus", bonusX, 0.46f) +
                        if (healAmount > 0) {
                            listOf(FloatingText("REPAIR +$healAmount", bonusX + 0.08f, 0.52f))
                        } else {
                            emptyList()
                        },
                    // The supply run covers the build-up to the boss, so no extra drop then.
                    pickups = if (s.survivalTimeSec >= levelBossSpawnTime() - SUPPLY_LEAD_SECONDS) {
                        s.pickups
                    } else {
                        s.pickups + Pickup(
                            xFraction = bonusX,
                            yFraction = 0.14f,
                            type = PickupType.POWER_CORE,
                            speedFractionPerSec = 0.08f
                        )
                    }
                )
            }
        }

        if (s.boss == null && s.bossDeathTimer <= 0f && !s.bossSupplyDropped &&
            s.survivalTimeSec >= levelBossSpawnTime() - SUPPLY_LEAD_SECONDS
        ) {
            soundManager.powerup()
            s = s.copy(
                bossSupplyDropped = true,
                supplyDropBannerTimer = 3f,
                supplyShipTimer = SUPPLY_RUN_SECONDS,
                supplyShipX = 0.3f + Random.nextFloat() * 0.4f,
                supplyPodsDropped = 0
            )
        }

        if (shouldLaunchGauntlet(s)) s = launchGauntlet(s)

        // The ship releases its pods one at a time once it has arrived and opened its bay.
        val supplyElapsed = SUPPLY_RUN_SECONDS - s.supplyShipTimer
        if (s.supplyShipTimer > 0f && s.supplyPodsDropped < 3 &&
            supplyElapsed >= 1.6f + s.supplyPodsDropped * 0.6f
        ) {
            val i = s.supplyPodsDropped
            val podX = (s.supplyShipX + (i - 1) * 0.15f).coerceIn(0.08f, 0.92f)
            s = s.copy(
                supplyPodsDropped = i + 1,
                pickups = s.pickups + Pickup(
                    xFraction = podX,
                    yFraction = 0.29f,
                    type = listOf(PickupType.HEALTH, PickupType.BOMB, PickupType.SHIELD)[i],
                    speedFractionPerSec = 0.22f,
                    holdY = SUPPLY_HOVER_Y,
                    holdSec = 6f
                ),
                particles = s.particles + impactSparks(podX, 0.29f, 0xFFFFC56B, 5)
            )
        }

        if (s.boss == null && s.bossDeathTimer <= 0f && s.survivalTimeSec >= levelBossSpawnTime()) {
            soundManager.stopBgm()
            soundManager.startBossMusic()
            val clearParticles = s.enemies.flatMap {
                explosionParticles(it.xFraction, it.yFraction, 6, 0xFFFF7043)
            } + s.bossProjectiles.flatMap {
                explosionParticles(it.xFraction, it.yFraction, 3, 0xFFFF5252)
            }
            s = s.copy(
                boss = Boss(
                    xFraction = 0.5f, yFraction = -0.25f,
                    health = levelBossHp(), maxHealth = levelBossHp(),
                    pattern = bossPatternForLevel(s.currentLevel)
                ),
                bossMusicPlaying = true,
                bossWarningTimer = 2.5f,
                enemies = emptyList(),
                bossProjectiles = emptyList(),
                particles = s.particles + clearParticles,
                waveBannerTimer = 0f
            )
        }

        s = fireBullets(s, deltaMs)
        s = moveBullets(s, deltaSec)
        s = spawnEnemies(s, deltaSec)
        s = moveEnemiesAndPickups(s, deltaSec)
        s = moveBoss(s, deltaSec)
        s = moveBossLaser(s, deltaSec)
        s = moveBossProjectiles(s, deltaSec)
        s = spawnIndependentPickups(s, deltaSec)
        s = checkBulletEnemyCollisions(s)
        s = checkPlayerCollisions(s)

        if (s.playerHealth <= 0) {
            if (s.bossMusicPlaying) soundManager.stopBossMusic()
            soundManager.stopBgm()
            s = s.copy(phase = GamePhase.GAME_OVER, playerHealth = 0, bossMusicPlaying = false, paused = false)
                .withEndlessRecord()
        }

        if (s.bossJustDefeated && s.phase == GamePhase.PLAYING) {
            if (s.bossDeathTimer > 0f) {
                s = s.copy(bossJustDefeated = true)
            } else if (s.endless) {
                s = nextEndlessStage(s)
            } else {
                soundManager.stopBossMusic()
                soundManager.stopBgm()
                val lvl = s.currentLevel
                val prevBest = s.bestScores[lvl - 1]
                val newBest = maxOf(s.score, prevBest)
                val newScores = s.bestScores.toMutableList()
                newScores[lvl - 1] = newBest
                val stars = when {
                    s.playerHealth >= s.playerMaxHealth -> 3
                    s.playerHealth >= 3 -> 2
                    else -> 1
                }
                val newStars = s.bestStars.toMutableList()
                newStars[lvl - 1] = maxOf(newStars[lvl - 1], stars)
                val newCombos = s.bestCombos.toMutableList()
                newCombos[lvl - 1] = maxOf(newCombos[lvl - 1], s.bestCombo)
                val newTimes = s.bestTimes.toMutableList()
                val prevBestTime = newTimes[lvl - 1]
                newTimes[lvl - 1] = if (prevBestTime <= 0f) s.survivalTimeSec
                else minOf(prevBestTime, s.survivalTimeSec)
                val newCompleted = maxOf(s.lastCompletedLevel, lvl)
                prefs.edit()
                    .putInt("best_score_$lvl", newBest)
                    .putInt("best_stars_$lvl", newStars[lvl - 1])
                    .putInt("best_combo_$lvl", newCombos[lvl - 1])
                    .putFloat("best_time_$lvl", newTimes[lvl - 1])
                    .putInt("last_completed_level", newCompleted)
                    .apply()
                soundManager.stopBgm()
                // Beating the flagship ends the war: Spark jumps home before the victory screen.
                val finalVictory = lvl == 5
                if (finalVictory) soundManager.warp() else soundManager.victory()
                s = s.copy(
                    phase = if (finalVictory) GamePhase.WARP else GamePhase.LEVEL_COMPLETE,
                    bestScores = newScores,
                    bestStars = newStars,
                    bestCombos = newCombos,
                    bestTimes = newTimes,
                    earnedStars = stars,
                    lastCompletedLevel = newCompleted,
                    bossJustDefeated = false,
                    paused = false
                )
            }
        } else {
            s = s.copy(bossJustDefeated = false)
        }

        if (s.endless && !s.endlessBestAnnounced && s.endlessBestScore > 0 && s.score > s.endlessBestScore) {
            s = s.copy(
                endlessBestAnnounced = true,
                floatingTexts = s.floatingTexts + FloatingText("NEW BEST!", 0.5f, 0.42f)
            )
            soundManager.powerup()
        }

        state = s
    }

    /** The run goes on: a new arena, a score bonus and one life back. */
    private fun nextEndlessStage(s: GameState): GameState {
        soundManager.stopBossMusic()
        soundManager.startBgm()
        soundManager.victory()
        val stage = s.endlessStage + 1
        val bonus = (200 * s.endlessStage * s.scoreMultiplier).toInt()
        return s.copy(
            endlessStage = stage,
            currentLevel = (stage - 1) % 5 + 1,
            stageStartSec = s.survivalTimeSec,
            wave = 1,
            score = s.score + bonus,
            playerHealth = minOf(s.playerMaxHealth, s.playerHealth + 1),
            bossJustDefeated = false,
            bossMusicPlaying = false,
            bossSupplyDropped = false,
            supplyPodsDropped = 0,
            formationSpawned = false,
            hitsTaken = 0,
            levelBannerTimer = 2.5f,
            floatingTexts = s.floatingTexts + FloatingText("STAGE BONUS +$bonus", 0.5f, 0.5f)
        )
    }

    private fun fireBullets(s: GameState, deltaMs: Float): GameState {
        var newFireTimer = s.fireTimer + deltaMs
        if (newFireTimer >= s.fireIntervalMs) {
            newFireTimer -= s.fireIntervalMs
            val bulletStartY = s.playerYFraction - EntitySize.PLAYER_HEIGHT / 2f
            val bullets = mutableListOf(
                Bullet(
                    xFraction = s.playerXFraction,
                    yFraction = bulletStartY,
                    piercing = s.hasPiercing
                )
            )
            if (s.extraShooterCount >= 1) {
                val offset = EntitySize.PLAYER_WIDTH * 0.4f
                bullets.add(
                    Bullet(
                        xFraction = (s.playerXFraction - offset).coerceIn(0f, 1f),
                        yFraction = bulletStartY,
                        piercing = s.hasPiercing,
                        vx = -SIDE_SHOT_DRIFT,
                        sideShot = true
                    )
                )
                bullets.add(
                    Bullet(
                        xFraction = (s.playerXFraction + offset).coerceIn(0f, 1f),
                        yFraction = bulletStartY,
                        piercing = s.hasPiercing,
                        vx = SIDE_SHOT_DRIFT,
                        sideShot = true
                    )
                )
            }
            soundManager.shoot()
            return s.copy(bullets = s.bullets + bullets, fireTimer = newFireTimer, muzzleFlashTimer = 0.07f)
        }
        return s.copy(fireTimer = newFireTimer)
    }

    private fun moveBullets(s: GameState, deltaSec: Float): GameState {
        val bulletSpeed = 0.8f
        return s.copy(
            bullets = s.bullets.map {
                it.copy(
                    xFraction = it.xFraction + it.vx * deltaSec,
                    yFraction = it.yFraction - bulletSpeed * deltaSec
                )
            }
                .filter { it.yFraction >= -0.1f }
        )
    }

    private fun randomEnemyType(level: Int): EnemyType {
        val tankChance = if (level >= 4) 0.12f else 0f
        val shooterChance = when {
            level >= 4 -> 0.22f
            level >= 3 -> 0.18f
            level >= 2 -> 0.15f
            else -> 0f
        }
        val splitterChance = when {
            level >= 5 -> 0.12f
            level >= 3 -> 0.10f
            else -> 0f
        }
        val dasherChance = when {
            level >= 5 -> 0.18f
            level >= 4 -> 0.16f
            level >= 3 -> 0.14f
            level >= 2 -> 0.12f
            else -> 0f
        }
        val zigzagChance = when {
            level >= 4 -> 0.20f
            level >= 3 -> 0.20f
            level >= 2 -> 0.22f
            else -> 0.25f
        }
        val roll = Random.nextFloat()
        return when {
            roll < tankChance -> EnemyType.TANK
            roll < tankChance + shooterChance -> EnemyType.SHOOTER
            roll < tankChance + shooterChance + splitterChance -> EnemyType.SPLITTER
            roll < tankChance + shooterChance + splitterChance + dasherChance -> EnemyType.DASHER
            roll < tankChance + shooterChance + splitterChance + dasherChance + zigzagChance -> EnemyType.ZIGZAG
            else -> EnemyType.DRIFTER
        }
    }

    private fun randomPickupType(): PickupType {
        val roll = Random.nextFloat()
        return when {
            roll < 0.16f -> PickupType.HEALTH
            roll < 0.30f -> PickupType.BOMB
            roll < 0.42f -> PickupType.SHIELD
            else -> PickupType.POWER_CORE
        }
    }

    /** From Level 2 (and Endless stage 2) each stage brings one gauntlet, well before the boss. */
    private fun shouldLaunchGauntlet(s: GameState): Boolean {
        val eligible = if (s.endless) s.endlessStage >= 2 else s.currentLevel >= 2
        val elapsed = s.survivalTimeSec - s.stageStartSec
        return eligible && !s.formationSpawned && s.boss == null && s.bossDeathTimer <= 0f &&
            elapsed >= FORMATION_START_SEC && s.survivalTimeSec < levelBossSpawnTime() - 11f
    }

    /**
     * Rows of Bulwarks, each with a single gap, alternating sides so the player has to weave
     * left and right to get through.
     */
    private fun launchGauntlet(s: GameState): GameState {
        val rows = 4 + (if (s.currentLevel >= 4) 1 else 0) + endlessLoop()
        val speed = 0.17f * (1f + 0.04f * s.currentLevel)
        val slots = List(8) { 0.0625f + it * 0.125f }
        val gaps = listOf(listOf(1, 2), listOf(5, 6))
        val startLeft = Random.nextBoolean()
        val wall = mutableListOf<Enemy>()
        for (row in 0 until rows) {
            val gap = if (row == rows - 1 && rows >= 5) listOf(3, 4) else gaps[(row + if (startLeft) 0 else 1) % 2]
            val y = -0.08f - row * 0.24f
            for ((k, x) in slots.withIndex()) {
                if (k in gap) continue
                wall += Enemy(xFraction = x, yFraction = y, speedFractionPerSec = speed, type = EnemyType.BULWARK)
            }
        }
        soundManager.beamCharge()
        return s.copy(
            formationSpawned = true,
            formationBannerTimer = 2.8f,
            enemies = s.enemies + wall
        )
    }

    private fun spawnEnemies(s: GameState, deltaSec: Float): GameState {
        // Hold back the usual enemies while a gauntlet is still crossing the screen.
        if (s.enemies.any { it.type == EnemyType.BULWARK && it.yFraction < 1.05f }) {
            return if (s.enemySpawnTimer == 0f) s else s.copy(enemySpawnTimer = 0f)
        }
        val bossFightActive = s.boss != null || s.bossDeathTimer > 0f
        val bossImminent = s.boss == null && s.bossDeathTimer <= 0f &&
            s.survivalTimeSec >= levelBossSpawnTime() - (SUPPLY_LEAD_SECONDS - 1.5f)
        if (bossFightActive || bossImminent) {
            return if (s.enemySpawnTimer == 0f) s else s.copy(enemySpawnTimer = 0f)
        }
        val baseInterval = levelSpawnInterval() / (1f + (s.wave - 1) * 0.15f)
        val interval = maxOf(0.28f, baseInterval)
        var newSpawnTimer = s.enemySpawnTimer + deltaSec
        var enemies = s.enemies
        if (newSpawnTimer >= interval) {
            newSpawnTimer -= interval
            val type = randomEnemyType(s.currentLevel)
            val baseSpeed = levelEnemySpeed() + Random.nextFloat() * 0.04f
            val speed = when (type) {
                EnemyType.TANK -> baseSpeed * 0.6f
                EnemyType.SHOOTER -> baseSpeed * 0.8f
                EnemyType.DASHER -> baseSpeed * 0.75f
                EnemyType.SPLITTER -> baseSpeed * 0.7f
                else -> baseSpeed
            }
            val x = Random.nextFloat() * 0.9f + 0.05f
            enemies = enemies + Enemy(
                xFraction = x,
                yFraction = -EntitySize.ENEMY_HEIGHT / 2f,
                speedFractionPerSec = speed,
                type = type,
                baseX = x,
                shootTimer = Random.nextFloat() * 1.5f
            )
        }
        return s.copy(enemies = enemies, enemySpawnTimer = newSpawnTimer)
    }

    private fun moveEnemiesAndPickups(s: GameState, deltaSec: Float): GameState {
        var projectiles = s.bossProjectiles
        val enemies = s.enemies.mapNotNull { e ->
            var enemy = e.copy(
                yFraction = e.yFraction + e.speedFractionPerSec * deltaSec,
                ageSec = e.ageSec + deltaSec,
                hitFlash = maxOf(0f, e.hitFlash - deltaSec)
            )
            when (enemy.type) {
                EnemyType.ZIGZAG -> {
                    val newX = (enemy.baseX + sin(enemy.ageSec * 3.5f) * 0.1f).coerceIn(0.03f, 0.97f)
                    enemy = enemy.copy(xFraction = newX)
                }
                EnemyType.SHOOTER -> {
                    if (enemy.yFraction in 0.05f..0.6f) {
                        val newTimer = enemy.shootTimer + deltaSec
                        if (newTimer >= 2.2f) {
                            enemy = enemy.copy(shootTimer = 0f)
                            val dx = s.playerXFraction - enemy.xFraction
                            val dy = s.playerYFraction - enemy.yFraction
                            val dist = sqrt(dx * dx + dy * dy)
                            if (dist > 0.001f) {
                                val speed = 0.18f + s.currentLevel * 0.012f
                                projectiles = projectiles + BossProjectile(
                                    xFraction = enemy.xFraction,
                                    yFraction = enemy.yFraction,
                                    vx = dx / dist * speed,
                                    vy = dy / dist * speed
                                )
                            }
                        } else {
                            enemy = enemy.copy(shootTimer = newTimer)
                        }
                    }
                }
                EnemyType.DASHER -> {
                    val phase = enemy.ageSec % 2.8f
                    if (phase in 1.5f..2.5f) {
                        val tracking = (s.playerXFraction - enemy.xFraction) * 1.4f * deltaSec
                        val diving = phase >= 1.9f
                        enemy = enemy.copy(
                            xFraction = (enemy.xFraction + tracking).coerceIn(0.04f, 0.96f),
                            yFraction = if (diving) {
                                enemy.yFraction + (0.45f + s.currentLevel * 0.04f) * deltaSec
                            } else {
                                enemy.yFraction
                            }
                        )
                    }
                }
                EnemyType.MITE -> {
                    val wobble = sin(enemy.ageSec * 7f) * 0.09f * deltaSec
                    enemy = enemy.copy(
                        xFraction = (enemy.xFraction + wobble).coerceIn(0.02f, 0.98f)
                    )
                }
                else -> {}
            }
            if (enemy.yFraction > 1.2f) null else enemy
        }
        val magnetRadius = s.pickupMagnetRadius
        val pickups = s.pickups.map { p ->
            val dx = s.playerXFraction - p.xFraction
            val dy = s.playerYFraction - p.yFraction
            val distance = sqrt(dx * dx + dy * dy)
            if (magnetRadius > 0f && distance > 0.001f && distance < magnetRadius) {
                val pull = 0.55f * deltaSec
                p.copy(
                    xFraction = (p.xFraction + dx / distance * pull).coerceIn(0.02f, 0.98f),
                    yFraction = (p.yFraction + dy / distance * pull).coerceIn(0.02f, 1.1f)
                )
            } else if (p.holdY != null && p.yFraction >= p.holdY && p.holdSec > 0f) {
                p.copy(holdSec = p.holdSec - deltaSec)
            } else {
                p.copy(yFraction = p.yFraction + maxOf(p.speedFractionPerSec, 0.06f) * deltaSec)
            }
        }.filter { it.yFraction <= 1.2f }
        return s.copy(
            enemies = enemies,
            bossProjectiles = projectiles,
            pickups = pickups
        )
    }

    private fun spawnIndependentPickups(s: GameState, deltaSec: Float): GameState {
        return s
    }

    private fun moveBoss(s: GameState, deltaSec: Float): GameState {
        val boss = s.boss ?: return s
        val newTimer = boss.phaseTimer + deltaSec
        var projectiles = s.bossProjectiles
        var newShootTimer = boss.shootTimer

        when (boss.phase) {
            BossPhase.ENTERING -> {
                val newY = boss.yFraction + 0.2f * deltaSec
                newShootTimer += deltaSec
                if (newY >= 0.12f) {
                    return s.copy(
                        boss = boss.copy(
                            yFraction = 0.12f,
                            phase = BossPhase.PATROL,
                            phaseTimer = 0f,
                            shootTimer = 0f
                        )
                    )
                }
                val sway = sin(newTimer * 2f) * 0.15f * deltaSec
                return s.copy(
                    boss = boss.copy(
                        xFraction = (boss.xFraction + sway).coerceIn(0.06f, 0.94f),
                        yFraction = newY,
                        phaseTimer = newTimer,
                        shootTimer = newShootTimer
                    )
                )
            }

            BossPhase.PATROL -> {
                val playerDir = (s.playerXFraction - boss.xFraction).coerceIn(-1f, 1f)
                val drift = playerDir * levelBossSpeed() * deltaSec
                val sineOffset = sin(newTimer * 1.2f) * 0.28f * deltaSec
                val newX = (boss.xFraction + drift + sineOffset).coerceIn(0.06f, 0.94f)

                val baseY = 0.12f
                val yOsc = sin(newTimer * 1.8f) * 0.025f

                val diveCycle = 6f
                val diveDuration = 1.4f
                val diveProgress = (newTimer % diveCycle) / diveDuration
                val diveOffset = if (diveProgress < 1f) {
                    if (diveProgress < 0.5f) diveProgress * 2f * 0.12f
                    else (1f - diveProgress) * 2f * 0.12f
                } else 0f

                val newY = baseY + yOsc + diveOffset

                val enraged = boss.health < boss.maxHealth * 0.5f
                newShootTimer += deltaSec

                fun aimedSpeed() =
                    0.22f + s.currentLevel * 0.025f + Random.nextFloat() * 0.04f

                fun fireAimed(count: Int, spread: Float) {
                    val baseAngle = atan2(
                        (s.playerYFraction - newY).toDouble(),
                        (s.playerXFraction - newX).toDouble()
                    ).toFloat()
                    repeat(count) { i ->
                        val angle = baseAngle + (i - (count - 1) / 2f) * spread
                        val speed = aimedSpeed()
                        projectiles = projectiles + BossProjectile(
                            xFraction = newX,
                            yFraction = newY,
                            vx = cos(angle) * speed,
                            vy = sin(angle) * speed
                        )
                    }
                }

                var spiralAngle = boss.spiralAngle
                when (boss.pattern) {
                    BossPattern.AIMED -> {
                        val interval = if (enraged) levelBossFireInterval() * 0.65f else levelBossFireInterval()
                        if (newShootTimer >= interval) {
                            newShootTimer -= interval
                            fireAimed(if (enraged) levelBossBurst() + 2 else levelBossBurst(), 0.09f)
                        }
                    }

                    BossPattern.FAN -> {
                        val interval = if (enraged) levelBossFireInterval() * 0.8f else levelBossFireInterval() * 1.05f
                        if (newShootTimer >= interval) {
                            newShootTimer -= interval
                            fireAimed(if (enraged) 7 else 5, 0.16f)
                        }
                    }

                    BossPattern.SPIRAL -> {
                        val interval = if (enraged) 0.35f else 0.45f
                        if (newShootTimer >= interval) {
                            newShootTimer -= interval
                            val arms = 2
                            val speed = 0.16f + s.currentLevel * 0.01f
                            val step = (Math.PI * 2.0 / arms).toFloat()
                            repeat(arms) { i ->
                                val angle = spiralAngle + i * step
                                projectiles = projectiles + BossProjectile(
                                    xFraction = newX,
                                    yFraction = newY,
                                    vx = cos(angle) * speed,
                                    vy = sin(angle) * speed
                                )
                            }
                            spiralAngle += 0.26f
                        }
                    }

                    BossPattern.RING -> {
                        val interval = if (enraged) 1.9f else 2.6f
                        if (newShootTimer >= interval) {
                            newShootTimer -= interval
                            val count = if (enraged) 18 else 14
                            val speed = 0.18f + s.currentLevel * 0.02f
                            val rotation = newTimer * 0.45f
                            val step = (Math.PI * 2.0 / count).toFloat()
                            repeat(count) { i ->
                                val angle = rotation + i * step
                                projectiles = projectiles + BossProjectile(
                                    xFraction = newX,
                                    yFraction = newY,
                                    vx = cos(angle) * speed,
                                    vy = sin(angle) * speed
                                )
                            }
                        }
                    }

                    BossPattern.LASER_SWEEP -> {
                        if (s.bossLaser.active) {
                            newShootTimer = 0f
                        } else {
                            val interval = if (enraged) levelBossFireInterval() * 0.8f else levelBossFireInterval()
                            if (newShootTimer >= interval) {
                                newShootTimer -= interval
                                fireAimed(if (enraged) 4 else 3, 0.12f)
                            }
                        }
                    }
                }

                val telegraphInterval = when (boss.pattern) {
                    BossPattern.AIMED -> levelBossFireInterval()
                    BossPattern.FAN -> levelBossFireInterval() * 1.05f
                    BossPattern.SPIRAL -> if (enraged) 0.35f else 0.45f
                    BossPattern.RING -> if (enraged) 1.9f else 2.6f
                    BossPattern.LASER_SWEEP -> levelBossFireInterval()
                }
                val attackCharge = (newShootTimer / telegraphInterval).coerceIn(0f, 1f)

                return s.copy(
                    boss = boss.copy(
                        xFraction = newX,
                        yFraction = newY,
                        phaseTimer = newTimer,
                        shootTimer = newShootTimer,
                        spiralAngle = spiralAngle,
                        attackCharge = attackCharge
                    ),
                    bossProjectiles = projectiles
                )
            }
        }
    }

    private fun moveBossLaser(s: GameState, deltaSec: Float): GameState {
        if (s.boss == null) return s.copy(bossLaser = BossLaser())
        if (s.boss.pattern != BossPattern.LASER_SWEEP) return s.copy(bossLaser = BossLaser())

        var laser = s.bossLaser

        if (!laser.active) {
            val cooldown = laser.cooldown + deltaSec
            if (cooldown >= 6.5f) {
                laser = BossLaser(
                    active = true,
                    xFraction = 0.14f + Random.nextFloat() * 0.72f,
                    chargeTimer = 0f,
                    cooldown = 0f
                )
                soundManager.beamCharge()
            } else {
                return s.copy(bossLaser = laser.copy(cooldown = cooldown))
            }
        }

        var shake = s.shakeAmount
        if (!laser.firing) {
            laser = laser.copy(chargeTimer = laser.chargeTimer + deltaSec)
            if (laser.chargeTimer >= LASER_CHARGE_SECONDS) {
                laser = laser.copy(firing = true, fireTimer = 0f)
                soundManager.beamFire()
                vibrate(90)
                shake = maxOf(shake, 1f)
            }
        } else {
            val fireTimer = laser.fireTimer + deltaSec
            laser = laser.copy(fireTimer = fireTimer)
            shake = maxOf(shake, 0.2f)
            if (fireTimer >= LASER_FIRE_SECONDS) {
                laser = BossLaser()
            }
        }

        return s.copy(bossLaser = laser, shakeAmount = shake)
    }

    private fun moveBossProjectiles(s: GameState, deltaSec: Float): GameState {
        return s.copy(
            bossProjectiles = s.bossProjectiles.map { p ->
                p.copy(
                    xFraction = p.xFraction + p.vx * deltaSec,
                    yFraction = p.yFraction + p.vy * deltaSec
                )
            }.filter { it.yFraction <= 1.2f && it.xFraction >= -0.1f && it.xFraction <= 1.1f }
        )
    }

    private fun checkBulletEnemyCollisions(s: GameState): GameState {
        val remainingBullets = mutableListOf<Bullet>()
        val remainingEnemies = s.enemies.toMutableList()
        val splitSpawns = mutableListOf<Enemy>()
        var score = s.score
        var pickups = s.pickups
        var boss = s.boss
        var combo = s.combo
        var comboTimer = s.comboTimer
        var bestCombo = s.bestCombo
        var killsSinceDrop = s.killsSinceDrop
        var floatingTexts = s.floatingTexts
        var particles = s.particles
        var shake = s.shakeAmount
        var blasts = s.blasts
        var hitStop = s.hitStopTimer
        var bossHitFlash = s.bossHitFlashTimer
        var bossDeathTimer = s.bossDeathTimer
        var bossDeathX = s.bossDeathXFraction
        var bossDeathY = s.bossDeathYFraction
        var perfectClear = s.perfectClear

        for (bullet in s.bullets) {
            var bulletConsumed = false
            var alreadyHit = bullet.hitEnemies

            val enemyIter = remainingEnemies.listIterator()
            while (enemyIter.hasNext()) {
                val enemy = enemyIter.next()
                if (enemy.id !in alreadyHit && aabbOverlap(
                        bullet.xFraction, bullet.yFraction,
                        EntitySize.BULLET_WIDTH, EntitySize.BULLET_HEIGHT,
                        enemy.xFraction, enemy.yFraction,
                        EntitySize.ENEMY_WIDTH * enemy.type.hitScale, EntitySize.ENEMY_HEIGHT
                    )
                ) {
                    soundManager.hit()
                    alreadyHit = alreadyHit + enemy.id
                    val crit = s.critChance > 0f && Random.nextFloat() < s.critChance
                    val damage = shotDamage(s.bulletDamage, crit, bullet.sideShot)
                    if (crit) {
                        floatingTexts = floatingTexts + FloatingText(
                            "CRIT",
                            enemy.xFraction,
                            enemy.yFraction - 0.02f
                        )
                    }
                    val newHealth = enemy.health - damage
                    if (newHealth <= 0) {
                        enemyIter.remove()
                        combo++
                        comboTimer = 3f
                        bestCombo = maxOf(bestCombo, combo)
                        val points = (enemy.type.score * comboMultiplier(combo) * s.scoreMultiplier).toInt()
                        score += points
                        floatingTexts = floatingTexts + FloatingText("+$points", enemy.xFraction, enemy.yFraction)
                        val heavy = enemy.type == EnemyType.TANK || enemy.type == EnemyType.BULWARK
                        particles = particles + wreckage(
                            enemy.xFraction,
                            enemy.yFraction,
                            enemyColor(enemy.type),
                            if (heavy) 1.7f else 1f
                        )
                        blasts = blasts + explosion(
                            enemy.xFraction,
                            enemy.yFraction,
                            enemyColor(enemy.type),
                            enemyBlastSize(enemy.type)
                        )
                        soundManager.smallExplosion()
                        shake = maxOf(shake, if (heavy) 0.5f else 0.14f)
                        if (heavy) {
                            hitStop = maxOf(hitStop, 0.05f)
                            vibrate(30)
                        }
                        if (enemy.type == EnemyType.SPLITTER) {
                            val childSpeed = enemy.speedFractionPerSec * 1.35f
                            splitSpawns += Enemy(
                                xFraction = (enemy.xFraction - 0.02f).coerceIn(0.03f, 0.97f),
                                yFraction = enemy.yFraction,
                                speedFractionPerSec = childSpeed,
                                type = EnemyType.MITE
                            )
                            splitSpawns += Enemy(
                                xFraction = (enemy.xFraction + 0.02f).coerceIn(0.03f, 0.97f),
                                yFraction = enemy.yFraction,
                                speedFractionPerSec = childSpeed,
                                type = EnemyType.MITE
                            )
                        }
                        if (combo % 20 == 0) {
                            val milestoneBonus = (100 * (combo / 20) * s.scoreMultiplier).toInt()
                            score += milestoneBonus
                            floatingTexts = floatingTexts + FloatingText(
                                "COMBO +$milestoneBonus",
                                enemy.xFraction,
                                enemy.yFraction - 0.035f
                            )
                            pickups = pickups + Pickup(
                                xFraction = enemy.xFraction.coerceIn(0.06f, 0.94f),
                                yFraction = enemy.yFraction.coerceIn(0.06f, 0.9f),
                                type = PickupType.POWER_CORE,
                                speedFractionPerSec = 0.07f
                            )
                        }
                        killsSinceDrop++
                        val guaranteed = killsSinceDrop >= s.dropThreshold
                        if (guaranteed || Random.nextFloat() < 0.15f + s.dropChanceBonus) {
                            pickups = pickups + Pickup(
                                xFraction = enemy.xFraction,
                                yFraction = enemy.yFraction,
                                type = if (guaranteed) PickupType.POWER_CORE else randomPickupType(),
                                speedFractionPerSec = 0.06f
                            )
                            if (guaranteed) killsSinceDrop = 0
                        }
                    } else {
                        enemyIter.set(enemy.copy(health = newHealth, hitFlash = 0.22f))
                        particles = particles + impactSparks(bullet.xFraction, bullet.yFraction, enemyColor(enemy.type))
                    }
                    if (!bullet.piercing) {
                        bulletConsumed = true
                        break
                    }
                }
            }

            if (!bulletConsumed && boss != null) {
                if (aabbOverlap(
                        bullet.xFraction, bullet.yFraction,
                        EntitySize.BULLET_WIDTH, EntitySize.BULLET_HEIGHT,
                        boss.xFraction, boss.yFraction,
                        EntitySize.BOSS_WIDTH, EntitySize.BOSS_HEIGHT
                    )
                ) {
                    val crit = s.critChance > 0f && Random.nextFloat() < s.critChance
                    val damage = shotDamage(s.bulletDamage, crit, bullet.sideShot)
                    if (crit) {
                        floatingTexts = floatingTexts + FloatingText(
                            "CRIT",
                            boss.xFraction,
                            boss.yFraction - 0.04f
                        )
                    }
                    val newHealth = boss.health - damage
                    soundManager.bossHit()
                    bossHitFlash = 0.09f
                    particles = particles + impactSparks(bullet.xFraction, bullet.yFraction, 0xFFFFD08A, 5)
                    if (newHealth <= 0) {
                        score += ((50 + s.currentLevel * 20) * s.scoreMultiplier).toInt()
                        if (s.hitsTaken == 0) {
                            val perfectBonus = ((500 + s.currentLevel * 200) * s.scoreMultiplier).toInt()
                            score += perfectBonus
                            perfectClear = true
                            floatingTexts = floatingTexts +
                                FloatingText("PERFECT +$perfectBonus", boss.xFraction, boss.yFraction - 0.04f)
                        }
                        soundManager.explosion()
                        particles = particles + wreckage(boss.xFraction, boss.yFraction, 0xFFFF7043, 2f)
                        blasts = blasts + explosion(boss.xFraction, boss.yFraction, 0xFFFFA25A, 0.2f, core = 0.45f)
                        shake = maxOf(shake, 0.9f)
                        hitStop = maxOf(hitStop, 0.14f)
                        vibrate(120)
                        bossDeathTimer = BOSS_DEATH_SECONDS
                        bossDeathX = boss.xFraction
                        bossDeathY = boss.yFraction
                        boss = null
                    } else {
                        boss = boss.copy(health = newHealth)
                    }
                    bulletConsumed = true
                }
            }

            if (!bulletConsumed) {
                remainingBullets.add(bullet.copy(hitEnemies = alreadyHit))
            }
        }
        remainingEnemies.addAll(splitSpawns)
        val defeated = s.bossJustDefeated || (boss == null && s.boss != null)
        return s.copy(
            bullets = remainingBullets,
            enemies = remainingEnemies,
            pickups = pickups,
            score = score,
            boss = boss,
            bossJustDefeated = defeated,
            bossDeathTimer = bossDeathTimer,
            bossDeathXFraction = bossDeathX,
            bossDeathYFraction = bossDeathY,
            blasts = blasts,
            hitStopTimer = hitStop,
            bossHitFlashTimer = bossHitFlash,
            combo = combo,
            comboTimer = comboTimer,
            bestCombo = bestCombo,
            perfectClear = perfectClear,
            killsSinceDrop = killsSinceDrop,
            floatingTexts = floatingTexts,
            particles = particles,
            shakeAmount = shake
        )
    }

    private fun checkPlayerCollisions(s: GameState): GameState {
        var health = s.playerHealth
        val enemies = s.enemies.toMutableList()
        val pickups = s.pickups.toMutableList()
        val boss = s.boss
        var bombs = s.bombs
        var combo = s.combo
        var comboTimer = s.comboTimer
        var remainingProjectiles = s.bossProjectiles
        var shieldTimer = s.shieldTimer
        var hitsTaken = s.hitsTaken
        var damaged = false
        var particles = s.particles
        var shake = s.shakeAmount
        var emergencyShieldUsed = s.emergencyShieldUsed
        var floatingTexts = s.floatingTexts
        var talentChoices = s.talentChoices
        var blasts = s.blasts

        fun registerHit() {
            if (s.invulnerableTimer > 0f || damaged || shieldTimer > 0f) return
            damaged = true
            hitsTaken++
            if (health <= 1 && s.talentBuild.emergencyShield && !emergencyShieldUsed) {
                emergencyShieldUsed = true
                shieldTimer = maxOf(shieldTimer, 2.5f)
                particles = particles + explosionParticles(
                    s.playerXFraction,
                    s.playerYFraction,
                    18,
                    0xFF69F0AE
                )
                floatingTexts = floatingTexts + FloatingText(
                    "EMERGENCY SHIELD",
                    s.playerXFraction,
                    s.playerYFraction - 0.05f
                )
            } else {
                health--
            }
            combo = 0
            comboTimer = 0f
            particles = particles + wreckage(s.playerXFraction, s.playerYFraction, 0xFFFF8A5A, 1.2f)
            shake = maxOf(shake, 1f)
            vibrate(60)
            soundManager.explosion()
        }

        val enemyIter = enemies.iterator()
        while (enemyIter.hasNext()) {
            val enemy = enemyIter.next()
            if (aabbOverlap(
                    s.playerXFraction, s.playerYFraction,
                    EntitySize.PLAYER_WIDTH, EntitySize.PLAYER_HEIGHT,
                    enemy.xFraction, enemy.yFraction,
                    EntitySize.ENEMY_WIDTH * enemy.type.hitScale, EntitySize.ENEMY_HEIGHT
                )
            ) {
                enemyIter.remove()
                registerHit()
            }
        }

        if (boss != null && aabbOverlap(
                s.playerXFraction, s.playerYFraction,
                EntitySize.PLAYER_WIDTH, EntitySize.PLAYER_HEIGHT,
                boss.xFraction, boss.yFraction,
                EntitySize.BOSS_WIDTH, EntitySize.BOSS_HEIGHT
            )
        ) {
            registerHit()
        }

        val projIter = remainingProjectiles.toMutableList()
        remainingProjectiles = mutableListOf()
        for (proj in projIter) {
            if (aabbOverlap(
                    s.playerXFraction, s.playerYFraction,
                    EntitySize.PLAYER_WIDTH, EntitySize.PLAYER_HEIGHT,
                    proj.xFraction, proj.yFraction,
                    EntitySize.BULLET_WIDTH * 1.5f, EntitySize.BULLET_HEIGHT * 1.5f
                )
            ) {
                registerHit()
            } else {
                remainingProjectiles.add(proj)
            }
        }

        if (s.bossLaser.firing) {
            if (abs(s.playerXFraction - s.bossLaser.xFraction) < LASER_HALF_WIDTH + EntitySize.PLAYER_WIDTH / 2f) {
                registerHit()
            }
        }

        val pickupIter = pickups.iterator()
        while (pickupIter.hasNext()) {
            val pickup = pickupIter.next()
            if (aabbOverlap(
                    s.playerXFraction, s.playerYFraction,
                    EntitySize.PLAYER_WIDTH, EntitySize.PLAYER_HEIGHT,
                    pickup.xFraction, pickup.yFraction,
                    EntitySize.PICKUP_SIZE, EntitySize.PICKUP_SIZE
                )
            ) {
                pickupIter.remove()
                soundManager.powerup()
                val (label, color) = when (pickup.type) {
                    PickupType.POWER_CORE -> "POWER CORE" to 0xFFFFC56B
                    PickupType.HEALTH -> "+1 LIFE" to 0xFFFF6B6B
                    PickupType.BOMB -> "+1 BOMB" to 0xFFFFA24A
                    PickupType.SHIELD -> "SHIELD" to 0xFF4FC3F7
                }
                floatingTexts = floatingTexts + FloatingText(label, pickup.xFraction, pickup.yFraction - 0.03f)
                blasts = blasts + Blast(pickup.xFraction, pickup.yFraction, 0.13f, 0.4f, color, BlastKind.RING)
                particles = particles + impactSparks(pickup.xFraction, pickup.yFraction, color, 8)
                when (pickup.type) {
                    PickupType.POWER_CORE -> {
                        if (talentChoices.isEmpty()) {
                            talentChoices = rollTalentChoices(s.talentBuild)
                        }
                    }
                    PickupType.HEALTH -> health = minOf(s.playerMaxHealth, health + 1)
                    PickupType.BOMB -> bombs = minOf(9, bombs + 1)
                    PickupType.SHIELD -> shieldTimer = maxOf(shieldTimer, 6f)
                }
            }
        }

        return s.copy(
            playerHealth = health,
            enemies = enemies,
            pickups = pickups,
            bombs = bombs,
            combo = combo,
            comboTimer = comboTimer,
            bossProjectiles = remainingProjectiles,
            shieldTimer = shieldTimer,
            hitsTaken = hitsTaken,
            emergencyShieldUsed = emergencyShieldUsed,
            talentChoices = talentChoices,
            invulnerableTimer = if (damaged) s.invulnerableDuration else s.invulnerableTimer,
            damageFlashTimer = if (damaged) 0.45f else s.damageFlashTimer,
            hitStopTimer = if (damaged) maxOf(s.hitStopTimer, 0.08f) else s.hitStopTimer,
            floatingTexts = floatingTexts,
            particles = particles,
            blasts = blasts,
            shakeAmount = shake
        )
    }

    private fun GameState.withTalentBuild(build: TalentBuild): GameState = copy(
        talentBuild = build,
        playerMaxHealth = build.maxHealth,
        playerHealth = playerHealth.coerceAtMost(build.maxHealth),
        fireIntervalMs = build.fireIntervalMs,
        hasPiercing = build.hasPiercing,
        extraShooterCount = build.extraShooterCount,
        bulletDamage = build.bulletDamage,
        critChance = build.critChance,
        pickupMagnetRadius = build.pickupMagnetRadius,
        scoreMultiplier = build.scoreMultiplier,
        dropThreshold = build.dropThreshold,
        dropChanceBonus = build.dropChanceBonus,
        invulnerableDuration = build.invulnerableDuration,
        bombDamage = build.bombDamage,
        healPerWave = build.healPerWave
    )

    private fun aabbOverlap(
        cx1: Float, cy1: Float, w1: Float, h1: Float,
        cx2: Float, cy2: Float, w2: Float, h2: Float
    ): Boolean {
        val left1 = cx1 - w1 / 2f
        val right1 = cx1 + w1 / 2f
        val top1 = cy1 - h1 / 2f
        val bottom1 = cy1 + h1 / 2f
        val left2 = cx2 - w2 / 2f
        val right2 = cx2 + w2 / 2f
        val top2 = cy2 - h2 / 2f
        val bottom2 = cy2 + h2 / 2f
        return left1 < right2 && right1 > left2 && top1 < bottom2 && bottom1 > top2
    }
}
