// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ModesTest {
    private fun play(options: Options) = Round(Random(7)).apply {
        configure(options)
        apply(Command.START)
    }

    private fun Round.moveTo(lane: Int) {
        while (playerLane != lane) apply(if (lane < playerLane) Command.LEFT else Command.RIGHT)
    }

    private fun Round.avoid() {
        moveTo((-1..1).first { wave.hit(it) == null })
        advance(etaMs)
    }

    @Test
    fun fixedStagesHaveAReproducibleGoalAndRetry() {
        for (level in 1..LAST_LEVEL) {
            val o = Options(mode = Mode.COURSE, level = level)
            val round = play(o)
            val reference = play(o)
            repeat(checkNotNull(o.goal())) {
                assertEquals(reference.wave, round.wave)
                round.avoid()
                reference.avoid()
            }
            assertEquals(Outcome.CLEAR, round.outcome)
            assertEquals(Phase.RESULT, round.phase)
            round.apply(Command.START)
            assertEquals(0, round.score)
            assertEquals(0, round.wave.index)
        }
        assertFailsWith<IllegalArgumentException> { play(Options(level = 4)) }
    }

    @Test
    fun lastMomentBonusRequiresAnActualEscapeAndResetsOnEarlyDodge() {
        val round = play(Options(vehicle = Vehicle.TRUCK))
        repeat(2) {
            round.moveTo(round.wave.blocked.first())
            round.advance(round.etaMs - CLOSE_MS)
            round.avoid()
        }
        assertEquals(2, round.combo)
        assertEquals(8, round.score)
        round.avoid()
        assertEquals(0, round.combo)
        assertEquals(2, round.bestCombo)
        assertEquals(9, round.score)
        val early = play(Options())
        early.advance(2649)
        early.avoid()
        assertEquals(1, early.score)
    }

    @Test
    fun timeTrialRespawnsWithoutResettingTheClockOrGoingNegative() {
        val r = play(Options(mode = Mode.TIMED))
        r.advance(4200)
        assertEquals(0, r.score)
        assertEquals(Phase.DODGING, r.phase)
        assertEquals(2900L, r.etaMs)
        assertEquals(55_800L, r.timeLeft)
        r.advance(55_799)
        assertTrue(r.live)
        r.advance(1)
        assertEquals(Outcome.TIME_UP, r.outcome)
        assertEquals(Phase.RESULT, r.phase)
        assertEquals(0L, r.timeLeft)
    }

    @Test
    fun pauseFreezesClockAndInputAndRestartRestoresTheFirstWave() {
        val r = play(Options(mode = Mode.TIMED))
        r.advance(1200)
        r.apply(Command.PAUSE)
        r.advance(20_000)
        r.apply(Command.LEFT)
        assertEquals(0, r.playerLane)
        assertEquals(1800L, r.etaMs)
        assertEquals(58_800L, r.timeLeft)
        r.apply(Command.START)
        r.advance(300)
        assertEquals(1500L, r.etaMs)
        r.apply(Command.PAUSE)
        r.apply(Command.RETRY)
        assertEquals(3000L, r.etaMs)
        assertEquals(TIMED_MS, r.timeLeft)
    }

    @Test
    fun launchModeRewardsPickingAnImpactAndHasAMissCondition() {
        val r = play(Options(mode = Mode.LUCK))
        r.advance(4100)
        assertEquals(Outcome.LAUNCHED, r.outcome)
        assertEquals(60, r.score)
        assertEquals(6f, r.longest)
        r.apply(Command.START)
        repeat(LUCK_WAVES) { r.avoid() }
        assertEquals(0, r.score)
        assertEquals(Outcome.MISSED, r.outcome)
    }

    @Test
    fun vehicleAndSpeedChangeFlightAndExtremeStartsFaster() {
        val car = play(Options(vehicle = Vehicle.CAR))
        val truck = play(Options(mode = Mode.EXTREME))
        assertTrue(truck.etaMs < car.etaMs)
        truck.advance(truck.etaMs)
        car.advance(car.etaMs)
        assertTrue(truck.longest > car.longest)
        assertTrue(truck.launch!!.height > car.launch!!.height)
    }

    @Test
    fun multiplierCapsAndReturningToDangerCancelsTheBonus() {
        val round = play(Options(vehicle = Vehicle.TRUCK))
        var expected = 0
        repeat(7) {
            round.moveTo(round.wave.blocked.first())
            round.advance(round.etaMs - CLOSE_MS)
            expected += round.wave.cars.size * minOf(5, it + 2)
            round.avoid()
            assertEquals(expected, round.score)
        }
        assertEquals(7, round.bestCombo)
        val back = play(Options())
        back.advance(2701)
        back.apply(Command.LEFT)
        back.apply(Command.RIGHT)
        back.advance(299)
        assertEquals(Phase.AIRBORNE, back.phase)
        assertEquals(0, back.score)
    }

    @Test
    fun timedHitChargesPointsAndRetainsEarlierDodges() {
        val r = play(Options(Mode.TIMED, vehicle = Vehicle.TRUCK))
        r.avoid()
        r.avoid()
        assertEquals(3, r.score)
        r.moveTo(r.wave.blocked.first())
        r.advance(r.etaMs)
        assertEquals(1, r.score)
        r.advance(r.launch!!.durationMs)
        assertEquals(1, r.score)
        assertEquals(3, r.dodged)
        assertEquals(0, r.wave.index)
        assertTrue(r.longest > 0)
    }

    @Test
    fun timeoutDuringFlightStopsScoringButLetsTheViewLandBeforeRetry() {
        val round = play(Options(Mode.TIMED, Difficulty.EASY, Vehicle.TRUCK))
        // 轻松难度首车 3659 ms，飞行 1024 ms。13 轮需要 60879 ms。
        round.advance(TIMED_MS)
        assertEquals(0L, round.timeLeft)
        assertEquals(Phase.AIRBORNE, round.phase)
        val before = round.flight
        round.apply(Command.START)
        round.advance(100)
        assertTrue(round.flight > before)
        round.advance(1000)
        assertEquals(Outcome.TIME_UP, round.outcome)
        assertEquals(Phase.RESULT, round.phase)
        assertEquals(1f, round.flight)
        assertEquals(0L, round.timeLeft)
    }
}
