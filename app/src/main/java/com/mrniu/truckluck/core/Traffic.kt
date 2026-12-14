// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.core

import kotlin.math.roundToInt
import kotlin.random.Random

internal enum class Mode { ENDLESS, COURSE, TIMED, EXTREME, LUCK, DUEL }
internal enum class Difficulty(val pace: Float) { EASY(0.82f), NORMAL(1f), HARD(1.16f) }
internal enum class Road { NATIONAL, EXPRESS, TUNNEL, NIGHT, ALPINE, DUNES, SHANGHAI, MOON, PACIFIC, AURORA }
internal enum class Rider { COURIER, RACER, ASTRONAUT, DEEPSEEK, GPT, CLAUDE, PEACH, GUGU, PILOT, GUIDE }
internal enum class ArtStyle { ANIME, REALISTIC }

private const val TURN_START_MS = 1550
private const val TURN_DURATION_MS = 600
private const val SIGNAL_MS = 2250L
private const val BLINK_MS = 160

internal enum class Vehicle(val pace: Float, val impulse: Float) {
    CAR(1.14f, 0.68f), VAN(1.05f, 0.82f), TRUCK(1f, 1f), WIDE(0.88f, 1.15f),
    JIEFANG(1f, 1f), DONGFENG(1f, 1f), TESLA(1.14f, 0.68f), XIAOMI(1.14f, 0.68f),
}

internal data class Options(
    val mode: Mode = Mode.ENDLESS,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val vehicle: Vehicle? = null,
    val road: Road = Road.NATIONAL,
    val rider: Rider = Rider.COURIER,
    val level: Int = 1,
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val gentle: Boolean = false,
    val style: ArtStyle = ArtStyle.ANIME,
)

/** lane 是抵达时占用的车道。超宽运输车占 lane 与右侧相邻车道。 */
internal data class Car(val kind: Vehicle, val lane: Int, val from: Int = lane) {
    val direction get() = lane - from

    fun covers(position: Int) = position == lane || (kind == Vehicle.WIDE && position == lane + 1)

    fun signaling(etaMs: Long) = direction != 0 && etaMs in (TURN_START_MS - TURN_DURATION_MS)..SIGNAL_MS

    fun blinking(etaMs: Long) = signaling(etaMs) && (SIGNAL_MS - etaMs) / BLINK_MS % 2 == 0L

    fun across(etaMs: Long): Float {
        if (kind == Vehicle.WIDE) return lane + 0.5f
        if (direction == 0) return lane.toFloat()
        val t = ((TURN_START_MS - etaMs).toFloat() / TURN_DURATION_MS).coerceIn(0f, 1f)
        return from + direction * t * t * (3 - 2 * t)
    }
}

/** 两车并排时共速、同时判定，整波只推进一次。 */
internal data class Wave(val index: Int, val gapMs: Long, val speed: Float, val cars: List<Car>) {
    fun hit(lane: Int) = cars.firstOrNull { it.covers(lane) }
    val blocked = (-1..1).filter { hit(it) != null }
}

internal const val LUCK_WAVES = 8
internal const val LAST_LEVEL = 3

// 混合车流先按原有四类抽取，同类换外形不改变出车概率、随机数消耗和速度。
private val trafficClasses = listOf(
    listOf(Vehicle.CAR, Vehicle.TESLA, Vehicle.XIAOMI),
    listOf(Vehicle.VAN),
    listOf(Vehicle.TRUCK, Vehicle.JIEFANG, Vehicle.DONGFENG),
    listOf(Vehicle.WIDE),
)

// 每个数字代表占用车道的位图，低位到高位依次为左、中、右。闯关路线固定。
private val courses = listOf(
    listOf(2, 1, 4, 3, 5, 6),
    listOf(2, 3, 6, 5, 2, 6, 3, 5),
    listOf(2, 5, 3, 6, 1, 5, 6, 3, 5, 6),
)

internal fun Options.goal() = when (mode) {
    Mode.COURSE -> courses[level - 1].size
    Mode.LUCK -> LUCK_WAVES
    else -> null
}

internal class Traffic(private val options: Options, private val random: Random) {
    fun next(previous: Wave?): Wave {
        val index = (previous?.index ?: -1) + 1
        val course = options.mode == Mode.COURSE
        val extreme = options.mode == Mode.EXTREME
        val kind = options.vehicle ?: when {
            index == 0 -> Vehicle.TRUCK
            course -> listOf(Vehicle.VAN, Vehicle.CAR, Vehicle.TRUCK, Vehicle.WIDE)[index % 4]
            options.mode == Mode.LUCK && index == LUCK_WAVES - 1 -> Vehicle.WIDE
            else -> {
                val variants = trafficClasses.random(random)
                variants[index % variants.size]
            }
        }
        val cars = when {
            index == 0 -> listOf(Car(kind, if (kind == Vehicle.WIDE) -1 else 0))
            course -> courseCars(index, kind)
            kind == Vehicle.WIDE -> listOf(Car(kind, random.nextInt(-1, 1)))
            index % 3 == 2 -> {
                val to = random.nextInt(-1, 2)
                listOf(Car(kind, to, if (to == 0) randomSide() else 0))
            }
            index % 3 == 1 || extreme -> {
                val safe = random.nextInt(-1, 2)
                (-1..1).filter { it != safe }.map { Car(kind, it) }
            }
            else -> listOf(Car(kind, random.nextInt(-1, 2)))
        }

        val progress = if (extreme) 15 else (index + if (course) (options.level - 1) * 3 else 0).coerceAtMost(15)
        val pace = kind.pace * options.difficulty.pace
        val speed = (40.3f / 3 + progress * 0.68f) * pace
        val delay = if (index == 0) (if (extreme) 1700 else 3000) else (2220 - progress * 78)
        val crossRoad = previous != null && cars.any { it.covers(0) } && listOf(-1, 1).any { edge ->
            previous.hit(edge) == null && cars.any { it.covers(edge) }
        }
        // 即使从上一波最不利的安全车道出发，也留出两次横推及回中的时间。
        // 变道车成为首车后才横移。标准和轻松分别多留一、两个灯光切换间隔。
        val minimum = when {
            crossRoad -> 1650
            cars.any { it.direction != 0 } -> TURN_START_MS + when (options.difficulty) {
                Difficulty.EASY -> 2 * BLINK_MS
                Difficulty.NORMAL -> BLINK_MS
                Difficulty.HARD -> 0
            }
            else -> 1100
        }
        val gap = (delay / pace).roundToInt().coerceAtLeast(minimum)
        return Wave(index, gap.toLong(), speed, cars)
    }

    private fun randomSide() = if (random.nextBoolean()) 1 else -1

    private fun courseCars(index: Int, kind: Vehicle): List<Car> {
        val mask = courses[options.level - 1][index]
        val lanes = (-1..1).filter { mask and (1 shl (it + 1)) != 0 }
        if (kind == Vehicle.WIDE) return listOf(Car(kind, if (lanes.first() == -1) -1 else 0))
        if (lanes.size == 1 && options.level > 1) {
            val to = lanes.single()
            return listOf(Car(kind, to, if (to == 0) 1 else 0))
        }
        return lanes.map { Car(kind, it) }
    }
}
