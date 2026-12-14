// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content

import com.mrniu.truckluck.content.lan.Duel
import com.mrniu.truckluck.content.lan.Lobby
import com.mrniu.truckluck.content.lan.Room
import com.mrniu.truckluck.core.Command
import com.mrniu.truckluck.core.LAST_LEVEL
import com.mrniu.truckluck.core.Mode
import com.mrniu.truckluck.core.Options
import com.mrniu.truckluck.core.Outcome
import com.mrniu.truckluck.core.Phase
import com.mrniu.truckluck.core.Round
import com.mrniu.truckluck.core.Wave

internal enum class Page { HOME, MODES, ROAD, GARAGE, RIDER, SETTINGS, HISTORY, ROOM }

internal data class Records(
    val games: Int = 0,
    val dodged: Int = 0,
    val combo: Int = 0,
    val farthest: Float = 0f,
    val wins: Int = 0,
    val best: Map<Mode, Int> = emptyMap(),
) {
    fun include(round: Round): Records {
        check(round.phase == Phase.RESULT)
        val mode = round.options.mode
        return Records(
            games + 1,
            dodged + round.dodged,
            maxOf(combo, round.bestCombo),
            maxOf(farthest, round.longest),
            wins + if (round.outcome == Outcome.WON) 1 else 0,
            best + (mode to maxOf(best[mode] ?: 0, round.score)),
        )
    }
}

/** 路牌仅在显示字段变化时重组，不把每帧连续变化的坐标交给 Compose。 */
internal data class Board(
    val phase: Phase,
    val page: Page,
    val options: Options,
    val records: Records,
    val wave: Wave,
    val next: Wave?,
    val lane: Int,
    val score: Int,
    val combo: Int,
    val seconds: Long,
    val signal: Int,
    val outcome: Outcome?,
    val distance: Float,
    val height: Float,
    val room: Room,
    val rivalLane: Int,
)

internal typealias Action = GameSession.() -> Unit
internal typealias Send = (Action) -> Unit

internal class GameSession(
    initial: Records = Records(),
    private val save: (Records) -> Unit = {},
) {
    val round = Round()
    val duel = Duel(round)
    val running get() = round.live || duel.active
    var page = Page.HOME
    var exiting = false
        private set
    private var records = initial
    private var lastBoard: Board? = null

    fun board() = with(round) {
        val seconds = (timeLeft + 999) / 1000
        val signal = wave.cars.firstOrNull { it.signaling(etaMs) }?.direction ?: 0
        // 同一波避让或腾空中，只有车道、倒计时和转向提示随帧变化。
        val old = lastBoard
        if (live && old?.phase == phase && old.page == page && old.wave === wave &&
            old.lane == playerLane && old.rivalLane == rivalLane && old.seconds == seconds && old.signal == signal
        ) return@with old
        // 对战末帧还在传输时保留飞行页，等连接正常结束、成绩已记入后再开放重玩。
        val visiblePhase = if (phase == Phase.RESULT && duel.active) Phase.AIRBORNE else phase
        Board(
            visiblePhase, page, options, records, wave, next, playerLane, score, combo,
            seconds, signal,
            outcome, launch?.distance ?: 0f, launch?.height ?: 0f, duel.room, rivalLane,
        ).also { lastBoard = it }
    }

    fun choose(options: Options) {
        if (round.phase == Phase.READY) round.configure(options)
    }

    fun command(command: Command) {
        if (round.isDuel) {
            when (command) {
                Command.BACK -> if (page == Page.ROOM || round.phase != Phase.READY) {
                    duel.leave()
                    page = Page.HOME
                    return
                }
                Command.START -> {
                    if (round.live || duel.active) return
                    duel.leave()
                    page = Page.ROOM
                    return
                }
                Command.LEFT, Command.RIGHT -> {
                    duel.move(command)
                    if (duel.room.status == Lobby.FAILED) page = Page.ROOM
                    return
                }
                else -> return
            }
        }
        if (command == Command.BACK && page != Page.HOME) {
            page = Page.HOME
            return
        }
        if (command == Command.START) {
            if (round.phase == Phase.DODGING) {
                round.apply(Command.PAUSE)
                return
            }
            page = Page.HOME
        }
        if (round.apply(command)) exiting = true
    }

    fun background() {
        if (duel.active) {
            duel.leave()
            page = Page.HOME
        } else if (round.phase == Phase.DODGING) {
            round.apply(Command.PAUSE)
        }
    }

    fun nextLevel() {
        val options = round.options
        if (round.phase != Phase.RESULT || round.outcome != Outcome.CLEAR || options.level >= LAST_LEVEL) return
        round.apply(Command.BACK)
        round.configure(options.copy(level = options.level + 1))
        command(Command.START)
    }

    fun advance(ms: Long) {
        if (!running) return
        if (duel.active) {
            duel.update(ms)
            if (round.live) page = Page.HOME
            if (duel.room.status == Lobby.FAILED) page = Page.ROOM
        } else round.advance(ms)
        if (round.phase == Phase.RESULT && !duel.active) {
            records = records.include(round)
            save(records)
        }
    }
}
