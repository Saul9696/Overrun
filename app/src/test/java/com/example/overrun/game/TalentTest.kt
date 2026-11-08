package com.example.overrun.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TalentTest {
    private fun TalentBuild.withRanks(id: TalentId, count: Int): TalentBuild =
        (0 until count).fold(this) { build, _ -> build.withRank(id) }

    @Test
    fun sideShots_dealHalfAMainShot() {
        assertEquals(4, shotDamage(4, crit = false, sideShot = false))
        assertEquals(2, shotDamage(4, crit = false, sideShot = true))
        assertEquals(8, shotDamage(4, crit = true, sideShot = false))
        assertEquals(5, shotDamage(5, crit = false, sideShot = false))
    }

    @Test
    fun oneMainShot_doesNotKillAStandardEnemy() {
        assertTrue(shotDamage(4, crit = false, sideShot = false) < EnemyType.DRIFTER.maxHealth)
    }

    @Test
    fun fourCannonPicks_stayUnderTwiceTheDamageRate() {
        val base = TalentBuild()
        val built = base.withRanks(TalentId.HEAVY_SLUGS, 2).withRanks(TalentId.RAPID_COILS, 2)
        val rate = { b: TalentBuild -> b.bulletDamage / b.fireIntervalMs.toFloat() }
        assertTrue(rate(built) / rate(base) < 2f)
    }

    @Test
    fun emptyBuild_hasBaseStats() {
        val build = TalentBuild()
        assertEquals(4, build.bulletDamage)
        assertEquals(400L, build.fireIntervalMs)
        assertEquals(5, build.maxHealth)
        assertEquals(8, build.dropThreshold)
        assertEquals(1f, build.scoreMultiplier, 0.001f)
    }

    @Test
    fun cannonRanks_stackIntoFireRateAndDamage() {
        val build = TalentBuild()
            .withRanks(TalentId.RAPID_COILS, 5)
            .withRanks(TalentId.HEAVY_SLUGS, 2)

        assertEquals(300L, build.fireIntervalMs)
        assertEquals(6, build.bulletDamage)
    }

    @Test
    fun overclockedCore_requiresSixCannonRanks() {
        val fiveRanks = TalentBuild()
            .withRanks(TalentId.RAPID_COILS, 4)
            .withRanks(TalentId.TWIN_BARRELS, 1)
        assertFalse(fiveRanks.isAvailable(TalentId.OVERCLOCKED_CORE))

        val sixRanks = fiveRanks.withRanks(TalentId.RAPID_COILS, 1)
        assertTrue(sixRanks.isAvailable(TalentId.OVERCLOCKED_CORE))

        val coreBuild = sixRanks.withRank(TalentId.OVERCLOCKED_CORE)
        assertEquals(5, coreBuild.bulletDamage)
        assertEquals(255L, coreBuild.fireIntervalMs)
    }

    @Test
    fun hullAndSystemsRanks_updateDerivedStats() {
        val build = TalentBuild()
            .withRanks(TalentId.REINFORCED_PLATING, 2)
            .withRanks(TalentId.SCAVENGER, 4)
            .withRanks(TalentId.SALVAGE_PROTOCOL, 2)
            .withRanks(TalentId.GOLDEN_TRACTOR, 1)

        assertEquals(7, build.maxHealth)
        assertEquals(1.65f, build.scoreMultiplier, 0.001f)
        assertEquals(4, build.dropThreshold)
        assertEquals(0.10f, build.dropChanceBonus, 0.001f)
    }

    @Test
    fun roll_returnsThreeUniqueAvailableTalents() {
        val build = TalentBuild()
        val choices = rollTalentChoices(build)

        assertEquals(3, choices.size)
        assertEquals(choices.size, choices.toSet().size)
        assertTrue(choices.all { build.isAvailable(it) })
    }

    @Test
    fun roll_returnsEmptyWhenEverythingIsMaxed() {
        val maxed = allTalents.fold(TalentBuild()) { build, talent ->
            build.withRanks(talent.id, talent.maxRank)
        }

        assertTrue(rollTalentChoices(maxed).isEmpty())
    }
}
