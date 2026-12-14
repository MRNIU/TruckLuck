// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content

import com.mrniu.truckluck.content.lan.Lobby
import com.mrniu.truckluck.core.Command
import com.mrniu.truckluck.core.Mode
import com.mrniu.truckluck.core.Options
import com.mrniu.truckluck.core.Phase
import com.mrniu.truckluck.core.Vehicle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameSessionTest {
    @Test
    fun saveOnceOnSettlementAndNeverOnAnAbandonedRun() {
        val saved = mutableListOf<Records>()
        val game = GameSession { saved.add(it) }
        game.command(Command.START)
        game.advance(3333)
        game.command(Command.BACK)
        assertTrue(saved.isEmpty())
        game.choose(Options(mode = Mode.LUCK))
        game.command(Command.START)
        game.advance(4100)
        game.advance(100)
        assertEquals(1, saved.size)
        val restored = GameSession(saved.single())
        val records = restored.board().records
        assertEquals(60, records.best[Mode.LUCK])
        assertEquals(6f, records.farthest)
        assertEquals(1, records.games)
        assertEquals(0, restored.round.score)
    }

    @Test
    fun startPausesAndResumesAndBackUnwindsMenusAndLivePlay() {
        val game = GameSession()
        game.page = Page.SETTINGS
        game.command(Command.BACK)
        assertEquals(Page.HOME, game.page)
        game.command(Command.START)
        game.advance(100)
        game.command(Command.START)
        game.advance(5000)
        assertEquals(Phase.PAUSED, game.round.phase)
        game.command(Command.START)
        game.advance(200)
        assertEquals(2700L, game.round.etaMs)
        game.background()
        assertEquals(Phase.PAUSED, game.round.phase)
        game.command(Command.BACK)
        assertFalse(game.exiting)
        game.command(Command.BACK)
        assertTrue(game.exiting)
    }

    @Test
    fun clearedLevelAdvancesAndResetsRoundOnly() {
        val game = GameSession()
        game.choose(Options(mode = Mode.COURSE, vehicle = Vehicle.TRUCK))
        game.command(Command.START)
        for (target in listOf(-1, 0, 0, 1, 0, -1)) {
            if (target != game.round.playerLane) {
                game.command(if (target < game.round.playerLane) Command.LEFT else Command.RIGHT)
            }
            game.advance(game.round.etaMs)
        }
        assertEquals(Phase.RESULT, game.round.phase)
        game.nextLevel()
        assertEquals(2, game.round.options.level)
        assertEquals(0, game.round.score)
        assertEquals(9, game.board().records.best[Mode.COURSE])
        assertEquals(Phase.DODGING, game.round.phase)
    }

    @Test
    fun roomRejectsInvalidEntryAndBackDoesNotStartOfflinePlay() {
        val game = GameSession()
        game.choose(Options(mode = Mode.DUEL))
        game.command(Command.START)
        assertEquals(Page.ROOM, game.page)
        with(game.duel) {
            enterAddress()
            "999.1.1.1".forEach { type(it.toString()) }
            confirm()
            assertTrue(room.invalid)
            assertFalse(active)
            enterAddress()
            "127.0.0.2".forEach { type(it.toString()) }
            type("⌫")
            type("1")
            confirm()
            assertEquals(Lobby.PIN, room.status)
            type("1")
            confirm()
            assertTrue(room.invalid)
            assertFalse(active)
        }
        game.command(Command.BACK)
        assertEquals(Page.HOME, game.page)
        assertEquals(Phase.READY, game.round.phase)
    }
}
