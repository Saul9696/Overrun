package com.example.overrun.game

data class LevelTheme(
    val name: String,
    val subtitle: String,
    val skyTop: Long,
    val skyBottom: Long,
    val nebulaColors: List<Long>,
    val starTint: Long,
    val starAccent: Long,
    val planetBody: Long,
    val planetShade: Long,
    val planetDetail: Long,
    val accent: Long,
    val hasRings: Boolean = false
)

val levelThemes = listOf(
    LevelTheme(
        name = "Derelict Approach",
        subtitle = "Cold orbit",
        skyTop = 0xFF0B1B33,
        skyBottom = 0xFF05070D,
        nebulaColors = listOf(0xFF1A237E, 0xFF004D40, 0xFF311B92),
        starTint = 0xFFBBDEFB,
        starAccent = 0xFFFFF9C4,
        planetBody = 0xFF263238,
        planetShade = 0xFF37474F,
        planetDetail = 0xFF4E342E,
        accent = 0xFF80D8FF
    ),
    LevelTheme(
        name = "Ember Belt",
        subtitle = "Scorched rocks",
        skyTop = 0xFF2A0D08,
        skyBottom = 0xFF0A0506,
        nebulaColors = listOf(0xFFB71C1C, 0xFFE65100, 0xFF4E342E),
        starTint = 0xFFFFCCBC,
        starAccent = 0xFFFFE082,
        planetBody = 0xFF4E342E,
        planetShade = 0xFF6D4C41,
        planetDetail = 0xFF8D6E63,
        accent = 0xFFFF8A65,
        hasRings = true
    ),
    LevelTheme(
        name = "Violet Expanse",
        subtitle = "Dead signal",
        skyTop = 0xFF1A0B2E,
        skyBottom = 0xFF07030D,
        nebulaColors = listOf(0xFF4A148C, 0xFF880E4F, 0xFF311B92),
        starTint = 0xFFE1BEE7,
        starAccent = 0xFFB39DDB,
        planetBody = 0xFF311B92,
        planetShade = 0xFF4527A0,
        planetDetail = 0xFF7C4DFF,
        accent = 0xFFCE93D8,
        hasRings = true
    ),
    LevelTheme(
        name = "Toxic Drift",
        subtitle = "Acid nebula",
        skyTop = 0xFF07201A,
        skyBottom = 0xFF020A07,
        nebulaColors = listOf(0xFF1B5E20, 0xFF004D40, 0xFF33691E),
        starTint = 0xFFB2DFDB,
        starAccent = 0xFFC5E1A5,
        planetBody = 0xFF1B5E20,
        planetShade = 0xFF2E7D32,
        planetDetail = 0xFF689F38,
        accent = 0xFF69F0AE
    ),
    LevelTheme(
        name = "Last Stand",
        subtitle = "Beacon burning",
        skyTop = 0xFF2B0A0A,
        skyBottom = 0xFF0D0303,
        nebulaColors = listOf(0xFFB71C1C, 0xFFE65100, 0xFF4A148C),
        starTint = 0xFFFFE0B2,
        starAccent = 0xFFFFD54F,
        planetBody = 0xFF5D4037,
        planetShade = 0xFF795548,
        planetDetail = 0xFFE65100,
        accent = 0xFFFFD54F
    )
)

fun themeForLevel(level: Int): LevelTheme =
    levelThemes[(level - 1).coerceIn(0, levelThemes.lastIndex)]

fun bossSpawnTimeForLevel(level: Int): Float =
    30f + (5 - level).coerceIn(0, 4) * 2f
