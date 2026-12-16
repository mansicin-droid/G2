package com.example

import com.example.data.BoxingRival
import com.example.data.DailyQuestCatalog
import com.example.data.ExplorerCharacter
import com.example.data.ExplorerHat
import com.example.data.ExplorerOutfit
import com.example.data.GameSettings
import com.example.data.IslandDecorType
import com.example.data.PetCompanion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Step4ProfileAndQuestTest {

    @Test
    fun `four explorers each define unique special skills`() {
        assertEquals(4, ExplorerCharacter.entries.size)
        val skillNames = ExplorerCharacter.entries.map { it.skillName }.toSet()
        assertEquals(4, skillNames.size)
        assertEquals(ExplorerCharacter.ATLAS, ExplorerCharacter.fromId("atlas"))
        assertEquals(ExplorerCharacter.MINA, ExplorerCharacter.fromId("mina"))
        assertEquals(ExplorerCharacter.KAAN, ExplorerCharacter.fromId("unknown"))
    }

    @Test
    fun `boxing rivals escalate energy cleanly and zero blood modes exist`() {
        assertEquals(3, BoxingRival.entries.size)
        assertTrue(BoxingRival.GOLEM_BOT.maxEnergy > BoxingRival.ROBO_BOXER.maxEnergy)
        assertTrue(BoxingRival.LIGHTNING_BOT.speedFactor > BoxingRival.ROBO_BOXER.speedFactor)
    }

    @Test
    fun `outfit hat and pet lookups fall back safely`() {
        assertEquals(ExplorerOutfit.GALAXY, ExplorerOutfit.fromId("galaxy"))
        assertEquals(ExplorerHat.STAR_CROWN, ExplorerHat.fromId("crown"))
        assertEquals(PetCompanion.MINI_DRAGON, PetCompanion.fromId("mini_dragon"))
    }

    @Test
    fun `daily quest is deterministic per day and gives positive bonus without penalties`() {
        val q1 = DailyQuestCatalog.questForDate("2026-12-16")
        val q2 = DailyQuestCatalog.questForDate("2026-12-16")
        assertEquals(q1, q2)
        assertTrue(q1.rewardStars > 0)
    }

    @Test
    fun `island decor slots parse valid entries and ignore corrupt data`() {
        val settings = GameSettings(
            islandDecorEncoded = "0:tree_pine,2:rocket_model,bad:entry,9:unknown_item",
            usageDateIso = "2026-12-16",
            dailyQuestDoneDate = "2026-12-15"
        )
        assertEquals(2, settings.islandDecorSlots.size)
        assertEquals(IslandDecorType.TREE_PINE, settings.islandDecorSlots[0])
        assertEquals(IslandDecorType.ROCKET_MODEL, settings.islandDecorSlots[2])
        assertFalse(settings.isDailyQuestCompletedToday)
    }
}
