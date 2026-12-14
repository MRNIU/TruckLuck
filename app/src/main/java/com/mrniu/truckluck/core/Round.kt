// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.core

import kotlin.math.roundToInt
import kotlin.random.Random

internal enum class Phase { READY, DODGING, PAUSED, AIRBORNE, RESULT }
internal enum class Command { LEFT, RIGHT, START, BACK, PAUSE, RETRY }
internal enum class Outcome { CRASH, CLEAR, TIME_UP, LAUNCHED, MISSED, WON, LOST, DRAW }

internal const val TIMED_MS = 60_000L
internal const val CLOSE_MS = 350L
internal const val MAX_MULTIPLIER = 5

/** 飞行数据与选用的相机舒适度无关。 */
internal data class Launch(val durationMs: Long, val height: Float, val distance: Float) {
    companion object {
        fun from(car: Car, speed: Float): Launch {
            val force = (car.kind.impulse * speed / (40.3f / 3)).coerceIn(0.5f, 1.85f)
            val ms = (1100 + (force - 1) * 420).roundToInt()
            return Launch(ms.toLong(), 9.81f * ms * ms / 8_000_000f, 6f * force)
        }
    }
}

internal class Round(private val random: Random = Random.Default) {
    var options = Options()
        private set
    var phase = Phase.READY
        private set
    var playerLane = 0
        private set
    var rivalLane = 0
        private set
    var score = 0
        private set
    var dodged = 0
        private set
    var combo = 0
        private set
    var bestCombo = 0
        private set
    var outcome: Outcome? = null
        private set
    var launch: Launch? = null
        private set
    var longest = 0f
        private set
    var timeLeft = TIMED_MS
        private set
    private var traffic = Traffic(options, random)
    var wave = traffic.next(null)
        private set
    var next: Wave? = null
        private set
    var passed: Wave? = null
        private set
    var etaMs = wave.gapMs
        private set
    private var flightMs = 0L
    private var close = false
    private var eligible = false

    val flight get() = launch?.let { flightMs.toFloat() / it.durationMs } ?: 0f
    val live get() = phase == Phase.DODGING || phase == Phase.AIRBORNE
    val isDuel get() = options.mode == Mode.DUEL

    fun configure(value: Options) {
        require(value.level in 1..LAST_LEVEL)
        check(phase == Phase.READY)
        options = value
    }

    /** 联机由房主提供种子，双方按相同的顺序消费车流和判定帧。 */
    fun beginDuel(rules: Options, seed: Int) {
        require(rules.mode == Mode.DUEL)
        configure(rules)
        reset(Phase.DODGING, Random(seed))
    }

    fun setDuelLanes(local: Int, rival: Int) {
        require(local in -1..1 && rival in -1..1)
        check(isDuel)
        if (phase == Phase.DODGING) {
            playerLane = local
            rivalLane = rival
        }
    }

    /** 只有从标题返回才请求关闭 Activity。 */
    fun apply(command: Command): Boolean {
        when (command) {
            Command.BACK -> {
                if (phase == Phase.READY) return true
                reset(Phase.READY)
            }
            Command.START -> when {
                phase == Phase.PAUSED -> phase = Phase.DODGING
                !isDuel && (phase == Phase.READY || phase == Phase.RESULT) -> reset(Phase.DODGING)
            }
            Command.RETRY -> if (phase == Phase.PAUSED && !isDuel) reset(Phase.DODGING)
            Command.PAUSE -> if (phase == Phase.DODGING && !isDuel) phase = Phase.PAUSED
            Command.LEFT, Command.RIGHT -> if (phase == Phase.DODGING) {
                val step = if (command == Command.LEFT) -1 else 1
                val lane = (playerLane + step).coerceIn(-1, 1)
                if (lane != playerLane) {
                    if (wave.hit(lane) != null) close = false
                    else if (eligible && wave.hit(playerLane) != null) close = true
                    playerLane = lane
                }
            }
        }
        return false
    }

    private fun reset(target: Phase, source: Random = random) {
        phase = target
        score = 0
        dodged = 0
        bestCombo = 0
        rivalLane = 0
        outcome = null
        longest = 0f
        timeLeft = TIMED_MS
        traffic = Traffic(options, source)
        freshStart()
    }

    private fun freshStart() {
        playerLane = 0
        combo = 0
        flightMs = 0
        launch = null
        show(traffic.next(null), null)
    }

    private fun show(current: Wave, previous: Wave?) {
        wave = current
        passed = previous
        next = if (current.index + 1 == options.goal()) null else traffic.next(current)
        etaMs = current.gapMs
        close = false
        eligible = false
    }

    fun advance(deltaMs: Long) {
        require(deltaMs >= 0)
        var remaining = deltaMs
        while (remaining > 0 && live) {
            val approaching = phase == Phase.DODGING
            val boundary = if (approaching) etaMs else checkNotNull(launch).durationMs - flightMs
            val timed = options.mode == Mode.TIMED
            // 计时归零时停止判定新车，已开始的飞行仍须落地。
            val consumed = minOf(remaining, boundary, if (timed && approaching) timeLeft else Long.MAX_VALUE)
            remaining -= consumed
            if (timed) timeLeft = (timeLeft - consumed).coerceAtLeast(0L)
            if (approaching) {
                if (etaMs > CLOSE_MS && etaMs - consumed <= CLOSE_MS) {
                    eligible = wave.hit(playerLane) != null
                }
                etaMs -= consumed
            } else {
                flightMs += consumed
            }
            when {
                timed && timeLeft == 0L && (approaching || consumed == boundary) -> finish(Outcome.TIME_UP)
                consumed < boundary -> return
                approaching -> contact()
                timed -> {
                    phase = Phase.DODGING
                    freshStart()
                }
                else -> phase = Phase.RESULT
            }
        }
    }

    private fun contact() {
        val hit = wave.hit(playerLane)
        val other = if (isDuel) wave.hit(rivalLane) else null
        val luck = options.mode == Mode.LUCK
        // 先按本人的车道记分，对手在这一波被撞也不影响本人的避让成绩。
        if (hit == null) {
            dodged += wave.cars.size
            if (!luck) {
                combo = if (close && !isDuel) combo + 1 else 0
                bestCombo = maxOf(bestCombo, combo)
                score += wave.cars.size * (combo + 1).coerceAtMost(MAX_MULTIPLIER)
            }
        }
        if (hit != null || other != null) {
            val jump = Launch.from(hit ?: checkNotNull(other), wave.speed)
            launch = jump
            if (hit != null) longest = maxOf(longest, jump.distance)
            phase = Phase.AIRBORNE
            outcome = when {
                hit == null -> Outcome.WON
                other != null -> Outcome.DRAW
                isDuel -> Outcome.LOST
                luck -> {
                    score = (jump.distance * 10).roundToInt()
                    Outcome.LAUNCHED
                }
                options.mode == Mode.TIMED -> {
                    score = (score - 2).coerceAtLeast(0)
                    null
                }
                else -> Outcome.CRASH
            }
            return
        }

        val upcoming = next
        if (upcoming == null) finish(if (luck) Outcome.MISSED else Outcome.CLEAR)
        else show(upcoming, wave)
    }

    private fun finish(result: Outcome) {
        phase = Phase.RESULT
        outcome = result
    }
}
