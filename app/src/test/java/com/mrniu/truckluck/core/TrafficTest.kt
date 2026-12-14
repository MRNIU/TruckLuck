// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.core

import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TrafficTest {
    @Test
    fun everySafeLaneHasEnoughTimeToReachTheNextOpening() {
        for (mode in Mode.entries) for (pace in Difficulty.entries) {
            for (kind in Vehicle.entries + null) for (level in 1..LAST_LEVEL) {
                val options = Options(mode, pace, kind, level = level)
                val generator = Traffic(options, Random(57))
                var previous = generator.next(null)
                repeat((options.goal() ?: 150) - 1) {
                    val row = generator.next(previous)
                    assertTrue(row.blocked.size in 1..2)
                    assertTrue(row.cars.all { it.lane in -1..1 && it.from in -1..1 })
                    assertTrue(row.cars.all { abs(it.direction) <= 1 })
                    for (car in row.cars) if (car.direction != 0) {
                        assertEquals(car.from.toFloat(), car.across(row.gapMs))
                        assertTrue(car.signaling(1550))
                        assertEquals(car.lane.toFloat(), car.across(950))
                    }
                    if (kind != null) assertTrue(row.cars.all { it.kind == kind })
                    for (lane in -1..1) if (previous.hit(lane) == null) {
                        val steps = (-1..1).filter { row.hit(it) == null }.minOf { abs(it - lane) }
                        assertTrue(row.gapMs >= if (steps == 2) 1650 else 1100)
                    }
                    // 前车抵达和刚成为首车两个时刻检查车距，线性运动中途不应追尾。
                    val gap = row.gapMs * row.speed / 1000f
                    assertTrue(gap > 12f)
                    assertTrue(gap + previous.gapMs * (row.speed - previous.speed) / 1000f > 12f)
                    previous = row
                }
            }
        }
    }

    @Test
    fun variantsKeepTheirClassTimingImpactScoreAndRestart() {
        for ((variant, reference) in listOf(
            Vehicle.JIEFANG to Vehicle.TRUCK, Vehicle.DONGFENG to Vehicle.TRUCK,
            Vehicle.TESLA to Vehicle.CAR, Vehicle.XIAOMI to Vehicle.CAR,
        )) {
            fun start(kind: Vehicle, style: ArtStyle) = Round(Random(57)).apply {
                configure(Options(mode = Mode.LUCK, vehicle = kind, road = Road.MOON, style = style))
                apply(Command.START)
            }
            val expected = start(reference, ArtStyle.ANIME)
            val actual = start(variant, ArtStyle.REALISTIC)
            val eta = expected.etaMs
            assertEquals(eta, actual.etaMs)
            assertEquals(expected.wave.speed, actual.wave.speed)
            for (r in listOf(expected, actual)) {
                r.advance(eta - 1)
                assertEquals(Phase.DODGING, r.phase)
                r.advance(1)
                assertEquals(Phase.AIRBORNE, r.phase)
                r.advance(checkNotNull(r.launch).durationMs)
                assertEquals(Phase.RESULT, r.phase)
            }
            assertEquals(expected.launch, actual.launch)
            assertEquals(expected.score, actual.score)
            actual.apply(Command.START)
            actual.apply(Command.RIGHT)
            actual.advance(eta)
            assertEquals(1, actual.dodged)
            assertEquals(null, actual.launch)
            assertEquals(0, actual.score)
        }
    }

    @Test
    fun mixedTrafficIncludesEveryVariantAndDoesNotDependOnLocalArt() {
        val first = Traffic(Options(), Random(57))
        val second = Traffic(Options(style = ArtStyle.REALISTIC, rider = Rider.GUGU), Random(57))
        var previous: Wave? = null
        val seen = mutableSetOf<Vehicle>()
        repeat(180) {
            val wave = first.next(previous)
            assertEquals(wave, second.next(previous))
            seen.add(wave.cars.first().kind)
            previous = wave
        }
        assertEquals(Vehicle.entries.toSet(), seen)
    }

    @Test
    fun fastestTurnsLeaveTimeToReadTheFirstCarAtEveryDifficulty() {
        val gaps = Difficulty.entries.map { difficulty ->
            val flow = Traffic(Options(Mode.EXTREME, difficulty, Vehicle.CAR), Random(57))
            val row = flow.next(flow.next(flow.next(null)))
            val car = row.cars.single()
            assertTrue(car.signaling(row.gapMs))
            assertEquals(car.from.toFloat(), car.across(row.gapMs))
            assertTrue(row.hit(car.from) == null)
            assertEquals(car, row.hit(car.lane))
            row.gapMs
        }
        assertEquals(listOf(1870L, 1710L, 1550L), gaps)
    }

    @Test
    fun directionAndLampPrecedeMovementAndMatchFinalCollision() {
        val flow = Traffic(Options(vehicle = Vehicle.TRUCK), Random(7))
        val first = flow.next(null)
        val pair = flow.next(first)
        assertEquals(2, pair.cars.size)
        val car = flow.next(pair).cars.single()
        assertFalse(car.signaling(2251))
        assertTrue(car.signaling(2250))
        assertEquals(car.from.toFloat(), car.across(1550))
        assertEquals((car.lane + car.from) / 2f, car.across(1250))
        assertEquals(car.lane.toFloat(), car.across(950))
        assertFalse(car.signaling(949))
        assertTrue(car.covers(car.lane))
        assertFalse(car.covers(car.from))
    }

    @Test
    fun wideVehicleOccupiesTheTwoLanesItStraddles() {
        val row = Traffic(Options(vehicle = Vehicle.WIDE), Random(21)).next(null)
        assertEquals(listOf(-1, 0), row.blocked)
        assertEquals(-0.5f, row.cars.single().across(0))
    }
}
