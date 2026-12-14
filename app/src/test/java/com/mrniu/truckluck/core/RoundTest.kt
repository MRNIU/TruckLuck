// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RoundTest {
    private val round = Round(Random(7))

    @Test
    fun theFirstTruckHitsAtThreeSecondsAndCannotBeDodgedAfterwards() {
        round.apply(Command.START)
        round.advance(2999)
        assertEquals(Phase.DODGING, round.phase)
        round.advance(1)
        assertEquals(Phase.AIRBORNE, round.phase)
        round.apply(Command.LEFT)
        round.apply(Command.START)
        assertEquals(0, round.playerLane)
        assertEquals(0, round.score)
        round.advance(550)
        assertEquals(0.5f, round.flight)
        round.advance(550)
        assertEquals(Phase.RESULT, round.phase)
    }

    @Test
    fun laneLimitsAndScoringStayConsistentAcrossFrames() {
        round.apply(Command.START)
        repeat(3) { round.apply(Command.LEFT) }
        assertEquals(-1, round.playerLane)
        round.advance(2999)
        repeat(4) { round.apply(Command.RIGHT) }
        assertEquals(1, round.playerLane)
        round.advance(101)
        assertEquals(1, round.score)
        assertTrue(round.wave.cars.first().lane in -1..1)
        assertEquals(100L, round.wave.gapMs - round.etaMs)
        round.apply(Command.START)
        assertEquals(1, round.score)
    }

    @Test
    fun aLongFrameCanFinishTheCrashAndRestartIsClean() {
        round.apply(Command.START)
        round.apply(Command.RIGHT)
        round.advance(3000)
        repeat(1 - round.wave.cars.first().lane) { round.apply(Command.LEFT) }
        round.advance(5000)
        assertEquals(Phase.RESULT, round.phase)
        assertEquals(1, round.score)
        round.apply(Command.START)
        assertEquals(Phase.DODGING, round.phase)
        assertEquals(0, round.score)
        assertEquals(0, round.wave.cars.first().lane)
        assertEquals(0, round.playerLane)
        assertEquals(3000L, round.etaMs)
    }

    @Test
    fun backFromLiveFlightOrResultsGoesToTitleThenExits() {
        for (ms in listOf(2000L, 3500L, 4300L)) {
            round.apply(Command.START)
            round.advance(ms)
            assertFalse(round.apply(Command.BACK))
            round.advance(6000)
            assertEquals(Phase.READY, round.phase)
            assertTrue(round.apply(Command.BACK))
        }
    }

    @Test
    fun timeCannotRunBackwards() {
        assertFailsWith<IllegalArgumentException> { round.advance(-1) }
    }
}
