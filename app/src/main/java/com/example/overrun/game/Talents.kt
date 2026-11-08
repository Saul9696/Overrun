package com.example.overrun.game

enum class TalentBranch(val label: String, val accent: Long) {
    CANNON("CANNON", 0xFFFF7043),
    HULL("HULL", 0xFF69F0AE),
    SYSTEMS("SYSTEMS", 0xFFB388FF)
}

enum class TalentIcon {
    COIL,
    BARRELS,
    PIERCE,
    SLUG,
    CRIT,
    CORE,
    PLATING,
    CAPACITOR,
    IMPACT,
    REPAIR,
    EMERGENCY,
    MAGNET,
    SALVAGE,
    BOMB,
    STAR,
    GOLDEN_MAGNET
}

enum class TalentId {
    RAPID_COILS,
    TWIN_BARRELS,
    PIERCING_ROUNDS,
    HEAVY_SLUGS,
    CRITICAL_ARRAY,
    OVERCLOCKED_CORE,
    REINFORCED_PLATING,
    SHIELD_CAPACITOR,
    IMPACT_GUARD,
    FIELD_REPAIRS,
    EMERGENCY_SHIELDS,
    TRACTOR_BEAM,
    SALVAGE_PROTOCOL,
    BOMB_BAY,
    SCAVENGER,
    GOLDEN_TRACTOR
}

data class Talent(
    val id: TalentId,
    val name: String,
    val tagline: String,
    val description: String,
    val branch: TalentBranch,
    val icon: TalentIcon,
    val maxRank: Int,
    val requiredBranchRanks: Int = 0
)

val allTalents: List<Talent> = listOf(
    Talent(
        id = TalentId.RAPID_COILS,
        name = "Rapid Coils",
        tagline = "Make the trigger jealous.",
        description = "Fire 5% faster per rank.",
        branch = TalentBranch.CANNON,
        icon = TalentIcon.COIL,
        maxRank = 5
    ),
    Talent(
        id = TalentId.TWIN_BARRELS,
        name = "Twin Barrels",
        tagline = "Twice the trouble.",
        description = "Add a permanent side cannon pair.",
        branch = TalentBranch.CANNON,
        icon = TalentIcon.BARRELS,
        maxRank = 1
    ),
    Talent(
        id = TalentId.PIERCING_ROUNDS,
        name = "Piercing Rounds",
        tagline = "Chitin is a suggestion.",
        description = "Shots punch straight through enemies.",
        branch = TalentBranch.CANNON,
        icon = TalentIcon.PIERCE,
        maxRank = 1
    ),
    Talent(
        id = TalentId.HEAVY_SLUGS,
        name = "Heavy Slugs",
        tagline = "Big. Mean. Chonky.",
        description = "+25% shot damage per rank.",
        branch = TalentBranch.CANNON,
        icon = TalentIcon.SLUG,
        maxRank = 4
    ),
    Talent(
        id = TalentId.CRITICAL_ARRAY,
        name = "Critical Array",
        tagline = "Right in the glowy bit.",
        description = "+8% critical chance per rank.",
        branch = TalentBranch.CANNON,
        icon = TalentIcon.CRIT,
        maxRank = 4
    ),
    Talent(
        id = TalentId.OVERCLOCKED_CORE,
        name = "Overclocked Core",
        tagline = "Too much power? Perfect.",
        description = "+25% damage and 15% faster fire. Needs 6 Cannon ranks.",
        branch = TalentBranch.CANNON,
        icon = TalentIcon.CORE,
        maxRank = 1,
        requiredBranchRanks = 6
    ),
    Talent(
        id = TalentId.REINFORCED_PLATING,
        name = "Reinforced Plating",
        tagline = "Duct tape, but heroic.",
        description = "+1 max hull and repair 1 hull now.",
        branch = TalentBranch.HULL,
        icon = TalentIcon.PLATING,
        maxRank = 3
    ),
    Talent(
        id = TalentId.SHIELD_CAPACITOR,
        name = "Shield Capacitor",
        tagline = "A bubble of not today.",
        description = "Gain a shield for 2s plus 1s per rank.",
        branch = TalentBranch.HULL,
        icon = TalentIcon.CAPACITOR,
        maxRank = 3
    ),
    Talent(
        id = TalentId.IMPACT_GUARD,
        name = "Impact Guard",
        tagline = "Get hit. Get angry. Get space.",
        description = "+0.3s invulnerability after a hit per rank.",
        branch = TalentBranch.HULL,
        icon = TalentIcon.IMPACT,
        maxRank = 3
    ),
    Talent(
        id = TalentId.FIELD_REPAIRS,
        name = "Field Repairs",
        tagline = "Tiny medics. Big attitude.",
        description = "Repair +1 hull at the start of each wave.",
        branch = TalentBranch.HULL,
        icon = TalentIcon.REPAIR,
        maxRank = 3
    ),
    Talent(
        id = TalentId.EMERGENCY_SHIELDS,
        name = "Emergency Shields",
        tagline = "One last miracle.",
        description = "Survive one lethal hit per run. Needs 6 Hull ranks.",
        branch = TalentBranch.HULL,
        icon = TalentIcon.EMERGENCY,
        maxRank = 1,
        requiredBranchRanks = 6
    ),
    Talent(
        id = TalentId.TRACTOR_BEAM,
        name = "Tractor Beam",
        tagline = "Loot knows your name.",
        description = "Pull pickups from farther away.",
        branch = TalentBranch.SYSTEMS,
        icon = TalentIcon.MAGNET,
        maxRank = 3
    ),
    Talent(
        id = TalentId.SALVAGE_PROTOCOL,
        name = "Salvage Protocol",
        tagline = "Everything is spare parts.",
        description = "Guaranteed drops arrive 2 kills sooner.",
        branch = TalentBranch.SYSTEMS,
        icon = TalentIcon.SALVAGE,
        maxRank = 2
    ),
    Talent(
        id = TalentId.BOMB_BAY,
        name = "Bomb Bay",
        tagline = "Big red buttons.",
        description = "+1 bomb now and +5 bomb damage per rank.",
        branch = TalentBranch.SYSTEMS,
        icon = TalentIcon.BOMB,
        maxRank = 2
    ),
    Talent(
        id = TalentId.SCAVENGER,
        name = "Scavenger",
        tagline = "Waste not, want a lot.",
        description = "+10% score per rank.",
        branch = TalentBranch.SYSTEMS,
        icon = TalentIcon.STAR,
        maxRank = 4
    ),
    Talent(
        id = TalentId.GOLDEN_TRACTOR,
        name = "Golden Tractor",
        tagline = "Magnetized fortune.",
        description = "+25% score and better drop luck. Needs 6 Systems ranks.",
        branch = TalentBranch.SYSTEMS,
        icon = TalentIcon.GOLDEN_MAGNET,
        maxRank = 1,
        requiredBranchRanks = 6
    )
)

private val talentsById = allTalents.associateBy { it.id }

fun talentById(id: TalentId): Talent = talentsById.getValue(id)

data class TalentBuild(
    val ranks: Map<TalentId, Int> = emptyMap()
) {
    fun rank(id: TalentId): Int = ranks[id] ?: 0

    fun branchRanks(branch: TalentBranch): Int =
        allTalents.filter { it.branch == branch }.sumOf { rank(it.id) }

    fun isAvailable(id: TalentId): Boolean {
        val talent = talentById(id)
        return rank(id) < talent.maxRank &&
            branchRanks(talent.branch) >= talent.requiredBranchRanks
    }

    fun withRank(id: TalentId): TalentBuild =
        copy(ranks = ranks + (id to (rank(id) + 1)))

    /** Damage of one main shot, in quarter-shots: 4 is a plain shot, and each upgrade adds 25%. */
    val bulletDamage: Int
        get() = HEALTH_PER_HIT + rank(TalentId.HEAVY_SLUGS) +
            if (rank(TalentId.OVERCLOCKED_CORE) > 0) 1 else 0

    val fireIntervalMs: Long
        get() {
            val base = (400L - rank(TalentId.RAPID_COILS) * 20L).coerceAtLeast(260L)
            return if (rank(TalentId.OVERCLOCKED_CORE) > 0) (base * 0.85f).toLong() else base
        }

    val extraShooterCount: Int
        get() = rank(TalentId.TWIN_BARRELS)

    val hasPiercing: Boolean
        get() = rank(TalentId.PIERCING_ROUNDS) > 0

    val critChance: Float
        get() = rank(TalentId.CRITICAL_ARRAY) * 0.08f

    val maxHealth: Int
        get() = EntitySize.PLAYER_MAX_HEALTH + rank(TalentId.REINFORCED_PLATING)

    val pickupMagnetRadius: Float
        get() = rank(TalentId.TRACTOR_BEAM) * 0.06f

    val scoreMultiplier: Float
        get() = 1f + rank(TalentId.SCAVENGER) * 0.1f +
            if (rank(TalentId.GOLDEN_TRACTOR) > 0) 0.25f else 0f

    val dropThreshold: Int
        get() = (8 - rank(TalentId.SALVAGE_PROTOCOL) * 2).coerceAtLeast(3)

    val dropChanceBonus: Float
        get() = if (rank(TalentId.GOLDEN_TRACTOR) > 0) 0.10f else 0f

    val invulnerableDuration: Float
        get() = 1f + rank(TalentId.IMPACT_GUARD) * 0.3f

    val bombDamage: Int
        get() = 10 + rank(TalentId.BOMB_BAY) * 5

    val healPerWave: Int
        get() = rank(TalentId.FIELD_REPAIRS)

    val emergencyShield: Boolean
        get() = rank(TalentId.EMERGENCY_SHIELDS) > 0
}

fun rollTalentChoices(build: TalentBuild): List<TalentId> {
    val available = allTalents.filter { build.isAvailable(it.id) }
    if (available.isEmpty()) return emptyList()

    val picked = mutableListOf<Talent>()
    for (group in available.groupBy { it.branch }.values.shuffled()) {
        if (picked.size >= 3) break
        picked += group.shuffled().first()
    }
    for (talent in available.shuffled()) {
        if (picked.size >= 3) break
        if (picked.none { it.id == talent.id }) picked += talent
    }
    return picked.take(3).map { it.id }
}
