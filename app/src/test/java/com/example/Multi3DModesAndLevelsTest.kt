package com.example

import com.example.data.GameModeId
import com.example.data.GameSettings
import com.example.game3d.AdventureHudState
import com.example.game3d.AdventureLevels
import com.example.game3d.AdventureWorldState
import com.example.modes.flight.FlightHudState
import com.example.modes.flight.FlightSectors
import com.example.modes.flight.FlightWorldState
import com.example.modes.marble.MarbleCourses
import com.example.modes.marble.MarbleHudState
import com.example.modes.marble.MarbleWorldState
import com.example.modes.race.RaceCourses
import com.example.modes.race.RaceHudState
import com.example.modes.race.RaceWorldState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Multi3DModesAndLevelsTest {

    @Test
    fun `all four 3d game modes have 3 chapters and 9 max stars`() {
        val modes3d = GameModeId.entries.filter { it.is3d }
        assertEquals(4, modes3d.size)
        assertEquals(3, AdventureLevels.all.size)
        assertEquals(3, RaceCourses.all.size)
        assertEquals(3, FlightSectors.all.size)
        assertEquals(3, MarbleCourses.all.size)

        val s = GameSettings(
            bestLevel1Stars = 3, bestLevel2Stars = 2, bestLevel3Stars = 1,
            bestFlightStars = 2, bestFlight2Stars = 3, bestFlight3Stars = 3,
            bestMarbleStars = 1, bestMarble2Stars = 2, bestMarble3Stars = 3
        )
        assertEquals(6, s.totalModeStars(GameModeId.ADVENTURE))
        assertEquals(8, s.totalModeStars(GameModeId.FLIGHT))
        assertEquals(6, s.totalModeStars(GameModeId.MARBLE))
        assertEquals(9, s.maxPossibleModeStars(GameModeId.FLIGHT))
        assertEquals(3, s.maxPossibleModeStars(GameModeId.BOXING))
    }

    @Test
    fun `adventure and race support switching across chapters 1 to 3`() {
        var advHud = AdventureHudState()
        val adv = AdventureWorldState({}, {}, {}, {}, { advHud = it })
        adv.resetLevel(2)
        assertEquals(2, advHud.levelIndex)
        assertEquals("Kristal Buzul", advHud.levelTitle)

        adv.resetLevel(3)
        assertEquals(3, advHud.levelIndex)
        assertEquals("Yıldız Kalesi", advHud.levelTitle)

        var raceHud = RaceHudState()
        val race = RaceWorldState({}, {}, {}, {}, { raceHud = it })
        race.resetRace(3)
        assertEquals(3, raceHud.levelIndex)
        assertEquals("Galaksi Otoyolu", raceHud.levelTitle)
    }

    @Test
    fun `flight world moves forward triggers pulse and completes sector`() {
        var hud = FlightHudState()
        val flight = FlightWorldState({}, {}, {}, {}, { hud = it })
        flight.resetFlight(1)
        val startZ = flight.shipPos.z

        repeat(20) { flight.step(0.03f) }
        assertTrue(flight.shipPos.z < startZ)

        flight.triggerPulse()
        flight.step(0.03f)
        assertTrue(flight.pulseWaveTimer > 0f)

        flight.shipPos.z = -FlightSectors.sector1.length - 1f
        flight.step(0.03f)
        assertTrue(hud.isCompleted)
        assertTrue(hud.starsEarned in 1..3)
    }

    @Test
    fun `marble world rolls jumps and completes course cleanly`() {
        var hud = MarbleHudState()
        val marble = MarbleWorldState({}, {}, {}, {}, { hud = it })
        marble.resetCourse(2)
        assertEquals(2, hud.levelIndex)

        marble.moveInputY = 1f
        repeat(15) { marble.step(0.03f) }
        assertTrue(marble.ballPos.z < MarbleCourses.course2.startPos.z)

        val goal = MarbleCourses.course2.goalPos
        marble.ballPos.set(goal.x, goal.y + 0.6f, goal.z)
        marble.step(0.03f)
        assertTrue(hud.isCompleted)
        assertTrue(hud.starsEarned >= 1)
    }
}
