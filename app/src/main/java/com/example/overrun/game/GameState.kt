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
    const val PICKUP_SIZE = 0.055f
    const val BOSS_WIDTH = 0.13f
    const val BOSS_HEIGHT = 0.15f
}

data class Bullet(
    val xFraction: Float,
    val yFraction: Float,
    val piercing: Boolean,
    /** Sideways drift; side cannons fan out so they widen coverage rather than stacking. */
    val vx: Float = 0f,
    val sideShot: Boolean = false,
    /** Enemies this shot has already damaged, so a piercing shot hits each one only once. */
    val hitEnemies: Set<Long> = emptySet()
)

/**
 * Health is counted in quarter-shots: a plain main shot deals [HEALTH_PER_HIT] points, so each
 * damage upgrade can add a modest 25%. Side-cannon shots deal half of a main shot.
 */
fun shotDamage(shotPower: Int, crit: Boolean, sideShot: Boolean): Int {
    val base = if (sideShot) maxOf(1, shotPower / 2) else shotPower
    return if (crit) base * 2 else base
}

const val HEALTH_PER_HIT = 4

private var nextEnemyId = 0L

/** [hitScale] widens the hitbox so it matches how big the ship is drawn. */
enum class EnemyType(val maxHealth: Int, val score: Int, val hitScale: Float = 1f) {
    DRIFTER(2 * HEALTH_PER_HIT, 10),
    ZIGZAG(2 * HEALTH_PER_HIT, 15),
    SHOOTER(2 * HEALTH_PER_HIT, 25),
    TANK(4 * HEALTH_PER_HIT, 40),
    DASHER(2 * HEALTH_PER_HIT, 30),
    SPLITTER(2 * HEALTH_PER_HIT, 35),
    MITE(1 * HEALTH_PER_HIT, 5),

    /** A blockade ship used in gauntlet formations: about ten shots to destroy, built to be avoided. */
    BULWARK(10 * HEALTH_PER_HIT, 60, hitScale = 2f)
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
    val hitFlash: Float = 0f,
    val id: Long = nextEnemyId++
)

enum class PickupType {
    POWER_CORE, HEALTH, BOMB, SHIELD
}

data class Pickup(
    val xFraction: Float,
    val yFraction: Float,
    val type: PickupType,
    val speedFractionPerSec: Float,
    /** If set, the pod stops here and hovers for [holdSec] so it can't be missed. */
    val holdY: Float? = null,
    val holdSec: Float = 0f
)

data class FloatingText(
    val text: String,
    val xFraction: Float,
    val yFraction: Float,
    val ageSec: Float = 0f
)

enum class ParticleShape { DOT, SPARK, SHARD }

data class Particle(
    val xFraction: Float,
    val yFraction: Float,
    val vx: Float,
    val vy: Float,
    val lifetimeSec: Float,
    val ageSec: Float = 0f,
    val color: Long = 0xFFFFB74D,
    val shape: ParticleShape = ParticleShape.DOT,
    val size: Float = 1f,
    val spin: Float = 0f
)

enum class BlastKind { FIREBALL, RING }

/** A short-lived explosion effect. [radius] is a fraction of the screen width. */
data class Blast(
    val xFraction: Float,
    val yFraction: Float,
    val radius: Float,
    val lifetimeSec: Float,
    val color: Long,
    val kind: BlastKind = BlastKind.FIREBALL,
    val ageSec: Float = 0f,
    /** How white-hot the centre is. Lower for repeated blasts, which are harder on the eyes. */
    val core: Float = 1f
)

/** The flagship's lance: half its width as a fraction of the screen, and how long each phase runs. */
const val LASER_HALF_WIDTH = 0.035f
const val LASER_CHARGE_SECONDS = 1.6f
const val LASER_FIRE_SECONDS = 1.7f

/** The supply run before each boss: how long the ship stays, and where its pods hover. */
const val SUPPLY_RUN_SECONDS = 6.5f
const val SUPPLY_LEAD_SECONDS = 9.5f
const val SUPPLY_HOVER_Y = 0.85f

/** Seconds of fighting before each boss in Endless, shorter than in the story levels. */
const val ENDLESS_STAGE_SECONDS = 24f

/** When the boss of the current stage arrives, in seconds of the whole run. */
fun GameState.bossArrivalSec(): Float =
    stageStartSec + if (endless) ENDLESS_STAGE_SECONDS else bossSpawnTimeForLevel(currentLevel)

/** When in a stage the gauntlet formation sweeps in, in seconds from the stage's start. */
const val FORMATION_START_SEC = 14f

/** How long a destroyed boss takes to break apart before the level ends. */
const val BOSS_DEATH_SECONDS = 2.4f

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
    STORY, START, LEVEL_SELECT, SETTINGS, PLAYING, LEVEL_COMPLETE, GAME_OVER, ENDING, WARP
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
    val endless: Boolean = false,
    val endlessStage: Int = 1,
    val stageStartSec: Float = 0f,
    val endlessBestScore: Int = 0,
    val endlessBestStage: Int = 0,
    val endlessNewBest: Boolean = false,
    val endlessBestAnnounced: Boolean = false,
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
    val supplyPodsDropped: Int = 0,
    val formationSpawned: Boolean = false,
    val formationBannerTimer: Float = 0f,
    val levelBannerTimer: Float = 0f,
    val bossWarningTimer: Float = 0f,
    val bombFlashTimer: Float = 0f,
    val shakeAmount: Float = 0f,
    val hitStopTimer: Float = 0f,
    val muzzleFlashTimer: Float = 0f,
    val damageFlashTimer: Float = 0f,
    val bossHitFlashTimer: Float = 0f,
    val bossChainTimer: Float = 0f,
    val blasts: List<Blast> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val particles: List<Particle> = emptyList()
)

/** One screen of a story sequence. */
data class StoryPage(val title: String, val location: String, val speaker: String, val text: String)

val endingPages = listOf(
    StoryPage(
        "THE LAST LIGHT",
        "THE SKY ABOVE SOLENNE",
        "SOLENNE",
        "The flagship fell, and the sky above Solenne went quiet. Spark's engines went quiet with it."
    ),
    StoryPage(
        "ADRIFT",
        "SOMEWHERE BETWEEN STARS",
        "KADE",
        "He drifted for a long time, with a dying radio, an old scarf, and a promise."
    ),
    StoryPage(
        "A NEW SHORE",
        "HEARTH HILL, A NEW WORLD",
        "MIRA",
        "On a new world, Mira lit a lantern every evening. One for him. She never missed a single one."
    ),
    StoryPage(
        "ONE SMALL LIGHT",
        "THE SAME EVENING SKY",
        "MIRA",
        "Then, one evening, one of the stars began to move."
    ),
    StoryPage(
        "HOME",
        "HEARTH HILL",
        "KADE",
        "\u201CI brought it back.\u201D"
    )
)

val storyBubbles = listOf(
    "On Solenne, the lanterns were lit every evening. Kade and Mira never missed a single one.",
    "Then the Overrun came. Black ships, more than the stars. They don't conquer worlds. They swallow them.",
    "Everyone who could still run boarded the last arks. But arks are slow, and someone had to hold the sky.",
    "\u201CBring this back to me. Promise.\u201D Kade promised, knowing it was a promise he might not keep.",
    "Mira stayed at the window. She watched one small light hold back the dark, until she could no longer tell it from the stars.",
    "Okay, Spark. Just you and me now. Nothing gets past us."
)

val kadeGameOverMessages = listOf(
    "Not yet. The arks are still climbing.",
    "I promised her. Get up, Spark.",
    "One more try. She's still watching.",
    "Scarf's still on. So am I.",
    "Not like this. Not yet. Come on.",
    "Mira would tell me to try again.",
    "Still flying. That's something."
)
