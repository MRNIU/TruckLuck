// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.scene

import com.mrniu.truckluck.core.Command
import com.mrniu.truckluck.core.Round
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FirstPersonViewTest {
    private val round = Round()

    @Test
    fun steppingAcrossLanesMovesTheObserverRelativeToTheTruck() {
        round.apply(Command.START)
        val start = firstPersonView(round)
        assertEquals(0f, start.x)
        round.apply(Command.LEFT)
        assertEquals(-LANE_WIDTH, firstPersonView(round).x)
        round.apply(Command.RIGHT)
        round.apply(Command.RIGHT)
        val right = firstPersonView(round)
        assertEquals(LANE_WIDTH, right.x)
        assertEquals(start.truckFront, right.truckFront)
        assertEquals(0, round.truckLane)
        round.advance(3000)
        assertEquals(1, round.score)
        assertEquals(right, firstPersonView(round))
    }

    @Test
    fun hitMovesTheViewUpAndBackThenLandsOnTheRoad() {
        round.apply(Command.START)
        val start = firstPersonView(round)
        round.advance(3000)
        val contact = firstPersonView(round)
        assertTrue(contact.truckFront > start.truckFront && contact.truckFront < 0f)
        assertEquals(0f, contact.height)
        round.advance(550)
        val peak = firstPersonView(round)
        assertTrue(peak.height > 1f && peak.back > 0f)
        assertEquals(contact.truckFront, peak.truckFront)
        round.advance(550)
        val landed = firstPersonView(round)
        assertTrue(landed.back > peak.back)
        assertEquals(0f, landed.height)
        round.apply(Command.START)
        assertEquals(start, firstPersonView(round))
    }
}
