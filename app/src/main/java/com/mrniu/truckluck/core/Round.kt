// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.core

import kotlin.random.Random

internal enum class Phase { READY, DODGING, AIRBORNE, RESULT }
internal enum class Command { LEFT, RIGHT, START, BACK }

/** 车道从左到右为 -1、0、1。approach 表示从出发到车头抵达玩家判定线的进度。 */
internal class Round(private val random: Random = Random.Default) {
    var phase = Phase.READY
        private set
    var playerLane = 0
        private set
    var truckLane = 0
        private set
    var score = 0
        private set
    private var elapsedMs = 0L
    private val approachMs get() = (3000 - score.coerceAtMost(15) * 120).toLong()
    val approach get() = if (phase == Phase.DODGING) elapsedMs.toFloat() / approachMs else 0f
    val flight get() = when (phase) {
        Phase.AIRBORNE -> elapsedMs.toFloat() / FLIGHT_MS
        Phase.RESULT -> 1f
        else -> 0f
    }

    /** 只有从标题返回才请求关闭 Activity。 */
    fun apply(command: Command): Boolean {
        when (command) {
            Command.BACK -> {
                if (phase == Phase.READY) return true
                reset(Phase.READY)
            }
            Command.START -> if (phase == Phase.READY || phase == Phase.RESULT) reset(Phase.DODGING)
            Command.LEFT -> if (phase == Phase.DODGING) playerLane = (playerLane - 1).coerceAtLeast(-1)
            Command.RIGHT -> if (phase == Phase.DODGING) playerLane = (playerLane + 1).coerceAtMost(1)
        }
        return false
    }

    private fun reset(next: Phase) {
        phase = next
        score = 0
        playerLane = 0
        truckLane = 0
        elapsedMs = 0L
    }

    fun advance(deltaMs: Long) {
        require(deltaMs >= 0)
        var remaining = deltaMs
        while (remaining > 0) {
            val duration = when (phase) {
                Phase.DODGING -> approachMs
                Phase.AIRBORNE -> FLIGHT_MS
                Phase.READY, Phase.RESULT -> return
            }
            // 跨过碰撞时刻的帧只结算一次，余量归下一段动画。
            val consumed = minOf(remaining, duration - elapsedMs)
            elapsedMs += consumed
            remaining -= consumed
            if (elapsedMs < duration) return
            elapsedMs = 0L
            when {
                phase == Phase.AIRBORNE -> phase = Phase.RESULT
                playerLane == truckLane -> phase = Phase.AIRBORNE
                else -> {
                    score++
                    truckLane = random.nextInt(-1, 2)
                }
            }
        }
    }

    private companion object {
        const val FLIGHT_MS = 1100L
    }
}
