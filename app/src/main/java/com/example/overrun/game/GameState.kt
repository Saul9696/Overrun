package com.example.overrun.game

object EntitySize {
    const val PLAYER_WIDTH = 0.07f
    const val PLAYER_HEIGHT = 0.09f
    const val PLAYER_BOTTOM_Y = 0.88f
    const val PLAYER_MIN_Y = 0.42f
    const val PLAYER_MAX_Y = 0.9f
    const val PLAYER_MAX_HEALTH = 5
    const val ENEMY_WIDTH = 0.05f
    const val ENEMY_HEIGHT = 0.06f
    const val BULLET_WIDTH = 0.02f
    const val BULLET_HEIGHT = 0.04f
    const val PICKUP_SIZE = 0.03f
    const val BOSS_WIDTH = 0.13f
    const val BOSS_HEIGHT = 0.15f
}

data class Bullet(
    val xFraction: Float,
    val yFraction: Float,
    val piercing: Boolean
)

enum class EnemyType(val maxHealth: Int, val score: Int) {
    DRIFTER(2, 10),
    ZIGZAG(2, 15),
    SHOOTER(2, 25),
    TANK(4, 40),
    DASHER(2, 30),
    SPLITTER(2, 35),
    MITE(1, 5)
}

data class Enemy(
    val xFraction: Float,
    val yFraction: Float,
    val speedFractionPerSec: Float,
    val type: EnemyType = EnemyType.DRIFTER,
    val baseX: Float = xFraction,
    val health: Int = type.maxHealth,
    val ageSec: Float = 0f,
    val shootTimer: Float = 0f,
    val hitFlash: Float = 0f
)

enum class PickupType {
    POWER_CORE, HEALTH, BOMB, SHIELD
}

data class Pickup(
    val xFraction: Float,
    val yFraction: Float,
    val type: PickupType,
    val speedFractionPerSec: Float
)

data class FloatingText(
    val text: String,
    val xFraction: Float,
    val yFraction: Float,
    val ageSec: Float = 0f
)

data class Particle(
    val xFraction: Float,
    val yFraction: Float,
    val vx: Float,
    val vy: Float,
    val lifetimeSec: Float,
    val ageSec: Float = 0f,
    val color: Long = 0xFFFFB74D
)

enum class BossPhase {
    ENTERING, PATROL
}

data class BossProjectile(
    val xFraction: Float,
    val yFraction: Float,
    val vx: Float,
    val vy: Float
)

data class BossLaser(
    val active: Boolean = false,
    val xFraction: Float = 0.5f,
    val chargeTimer: Float = 0f,
    val firing: Boolean = false,
    val fireTimer: Float = 0f,
    val cooldown: Float = 0f
)

enum class BossPattern {
    AIMED, FAN, SPIRAL, RING, LASER_SWEEP
}

data class Boss(
    val xFraction: Float,
    val yFraction: Float,
    val health: Int = 30,
    val maxHealth: Int = 30,
    val phase: BossPhase = BossPhase.ENTERING,
    val phaseTimer: Float = 0f,
    val shootTimer: Float = 0f,
    val pattern: BossPattern = BossPattern.AIMED,
    val spiralAngle: Float = 0f,
    val attackCharge: Float = 0f
)

enum class GamePhase {
    STORY, START, LEVEL_SELECT, SETTINGS, PLAYING, LEVEL_COMPLETE, GAME_OVER
}

data class GameState(
    val phase: GamePhase = GamePhase.START,
    val storyBubbleIndex: Int = 0,
    val currentLevel: Int = 1,
    val playerXFraction: Float = 0.5f,
    val playerYFraction: Float = EntitySize.PLAYER_BOTTOM_Y,
    val playerHealth: Int = EntitySize.PLAYER_MAX_HEALTH,
    val playerMaxHealth: Int = EntitySize.PLAYER_MAX_HEALTH,
    val bombs: Int = 3,
    val score: Int = 0,
    val survivalTimeSec: Float = 0f,
    val bullets: List<Bullet> = emptyList(),
    val enemies: List<Enemy> = emptyList(),
    val pickups: List<Pickup> = emptyList(),
    val fireIntervalMs: Long = 400L,
    val hasPiercing: Boolean = false,
    val extraShooterCount: Int = 0,
    val bulletDamage: Int = 1,
    val critChance: Float = 0f,
    val pickupMagnetRadius: Float = 0f,
    val scoreMultiplier: Float = 1f,
    val dropThreshold: Int = 8,
    val dropChanceBonus: Float = 0f,
    val invulnerableDuration: Float = 1f,
    val bombDamage: Int = 10,
    val healPerWave: Int = 0,
    val emergencyShieldUsed: Boolean = false,
    val talentBuild: TalentBuild = TalentBuild(),
    val talentChoices: List<TalentId> = emptyList(),
    val bestScores: List<Int> = List(5) { 0 },
    val bestStars: List<Int> = List(5) { 0 },
    val bestCombos: List<Int> = List(5) { 0 },
    val bestTimes: List<Float> = List(5) { 0f },
    val earnedStars: Int = 0,
    val perfectClear: Boolean = false,
    val lastCompletedLevel: Int = 0,
    val enemySpawnTimer: Float = 0f,
    val fireTimer: Float = 0f,
    val boss: Boss? = null,
    val bossProjectiles: List<BossProjectile> = emptyList(),
    val bossLaser: BossLaser = BossLaser(),
    val bossJustDefeated: Boolean = false,
    val bossDeathTimer: Float = 0f,
    val bossDeathXFraction: Float = 0.5f,
    val bossDeathYFraction: Float = 0.12f,
    val bossMusicPlaying: Boolean = false,
    val soundMuted: Boolean = false,
    val musicVolume: Float = 0.25f,
    val sfxVolume: Float = 1f,
    val reduceMotion: Boolean = false,
    val screenShakeEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val largeHudText: Boolean = false,
    val settingsReturnPhase: GamePhase = GamePhase.START,
    val paused: Boolean = false,
    val invulnerableTimer: Float = 0f,
    val shieldTimer: Float = 0f,
    val hitsTaken: Int = 0,
    val combo: Int = 0,
    val comboTimer: Float = 0f,
    val bestCombo: Int = 0,
    val killsSinceDrop: Int = 0,
    val bossSupplyDropped: Boolean = false,
    val wave: Int = 1,
    val waveBannerTimer: Float = 0f,
    val supplyDropBannerTimer: Float = 0f,
    val supplyShipTimer: Float = 0f,
    val supplyShipX: Float = 0.5f,
    val levelBannerTimer: Float = 0f,
    val bossWarningTimer: Float = 0f,
    val bombFlashTimer: Float = 0f,
    val shakeAmount: Float = 0f,
    val floatingTexts: List<FloatingText> = emptyList(),
    val particles: List<Particle> = emptyList()
)

val storyBubbles = listOf(
    "Kade wasn't supposed to still be out here.",
    "The transport ship had been three days from Earth when the swarm hit — not meteors, not debris, but them. Skittering, chittering things that poured out of the black like static made flesh.",
    "The crew scattered to escape pods. Kade's fired late. Too late.",
    "He woke up on a nameless rock with a cracked visor, a dying oxygen reserve, and a beacon that pulsed one word on repeat: HOME.",
    "The swarm followed him down. They keep coming — wave after wave, closer every time, hungrier every time. But every one he drops buys him another minute. Another meter closer to the wreckage of his ship, still half-buried in the dust, still maybe — maybe — capable of one last burn.",
    "He doesn't know how many are left out there. He doesn't know if the ship will fly. He only knows one thing for certain: Overrun, and it's over. Survive, and he goes home."
)

val kadeGameOverMessages = listOf(
    "Overrun. Guess the ship waits a little longer.",
    "Should've taken the escape pod. Ah well.",
    "One more try. The beacon's still blinking.",
    "Dust in the visor. Just get up, Kade.",
    "Not like this. Not yet. Come on.",
    "The swarm wins this round. Fine.",
    "Still breathing. That's something."
)
