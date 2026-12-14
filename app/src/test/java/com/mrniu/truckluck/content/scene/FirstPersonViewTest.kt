// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.scene

import com.mrniu.truckluck.core.Command
import com.mrniu.truckluck.core.Mode
import com.mrniu.truckluck.core.Options
import com.mrniu.truckluck.core.Round
import com.mrniu.truckluck.core.Vehicle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FirstPersonViewTest {
    private val round = Round()

    @Test
    fun steppingAcrossLanesMovesTheObserverRelativeToTheTruck() {
        round.apply(Command.START)
        val start = firstPersonView(round)
        val initialFront = round.wave.front(round.etaMs)
        assertEquals(0f, start.x)
        round.apply(Command.LEFT)
        assertEquals(-LANE_WIDTH, firstPersonView(round).x)
        round.apply(Command.RIGHT)
        round.apply(Command.RIGHT)
        val right = firstPersonView(round)
        assertEquals(LANE_WIDTH, right.x)
        assertEquals(initialFront, round.wave.front(round.etaMs))
        assertEquals(0, round.wave.cars.first().lane)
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
        assertEquals(CONTACT_Z, round.wave.front(round.etaMs))
        assertEquals(0f, contact.height)
        round.advance(550)
        val peak = firstPersonView(round)
        assertTrue(peak.height > 1f && peak.back > 0f)
        assertEquals(CONTACT_Z, round.wave.front(round.etaMs))
        round.advance(550)
        val landed = firstPersonView(round)
        assertTrue(landed.back > peak.back)
        assertEquals(0f, landed.height)
        round.apply(Command.START)
        assertEquals(start, firstPersonView(round))
    }

    @Test
    fun vehiclesKeepTheirProgressAndClearTheViewAfterAnImmediateStepBack() {
        round.configure(Options(vehicle = Vehicle.TRUCK))
        round.apply(Command.START)
        round.apply(Command.LEFT)
        round.advance(2999)
        val before = mutableListOf<Float>()
        round.forEachCar { _, _, z, _ -> before.add(z) }
        assertEquals(3, before.size)
        round.advance(1)
        assertEquals(before[1] + round.wave.speed / 1000, round.wave.front(round.etaMs), 0.001f)
        round.apply(Command.RIGHT)
        round.advance(200)
        round.forEachCar { car, _, z, _ ->
            assertTrue(z < CONTACT_Z || !car.covers(round.playerLane))
        }
    }

    @Test
    fun comfortOnlyChangesTheCameraNotTheLaunchOrScore() {
        val full = Round()
        for (r in listOf(round, full)) {
            r.configure(Options(mode = Mode.LUCK, gentle = r == round))
            r.apply(Command.START)
            r.advance(3550)
        }
        assertEquals(full.score, round.score)
        assertEquals(full.launch, round.launch)
        assertEquals(firstPersonView(full).height * .2f, firstPersonView(round).height)
        assertEquals(firstPersonView(full).back * .2f, firstPersonView(round).back)
    }

    @Test
    fun onlyThePlayerWhoWasHitMovesInADuel() {
        round.beginDuel(Options(mode = Mode.DUEL), 7)
        round.setDuelLanes(-1, 0)
        round.advance(3550)
        assertEquals(0f, firstPersonView(round).height)
        assertEquals(0f, firstPersonView(round).back)
        assertTrue(firstPersonView(round, rival = true).height > 1f)
    }

    @Test
    fun wideImpactStartsAtThePlayersLaneAndDispersesBeforeLanding() {
        round.configure(Options(vehicle = Vehicle.WIDE))
        round.apply(Command.START)
        round.apply(Command.LEFT)
        assertEquals(null, impactView(round))
        round.advance(round.etaMs)
        val start = checkNotNull(impactView(round))
        assertEquals(-LANE_WIDTH, start.x)
        round.advance(140)
        val burst = checkNotNull(impactView(round))
        assertTrue(burst.height > start.height)
        assertTrue(burst.scale > start.scale)
        round.advance(200)
        assertEquals(null, impactView(round))
        round.apply(Command.BACK)
        round.configure(Options(gentle = true))
        round.apply(Command.START)
        round.advance(round.etaMs)
        assertEquals(null, impactView(round))
    }

    @Test
    fun winnerSeesTheOpponentsImpactInTheirLane() {
        round.beginDuel(Options(mode = Mode.DUEL, vehicle = Vehicle.WIDE), 7)
        round.setDuelLanes(1, 0)
        round.advance(round.etaMs)
        assertEquals(0f, checkNotNull(impactView(round)).x)
        assertEquals(LANE_WIDTH, firstPersonView(round).x)
    }
}
