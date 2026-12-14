// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.lan

import com.mrniu.truckluck.content.Records
import com.mrniu.truckluck.core.Command
import com.mrniu.truckluck.core.Difficulty
import com.mrniu.truckluck.core.Mode
import com.mrniu.truckluck.core.Options
import com.mrniu.truckluck.core.Outcome
import com.mrniu.truckluck.core.Phase
import com.mrniu.truckluck.core.Rider
import com.mrniu.truckluck.core.Road
import com.mrniu.truckluck.core.Round
import com.mrniu.truckluck.core.Vehicle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.fail

class LanLinkTest {
    private val host = Options(Mode.DUEL, Difficulty.HARD, Vehicle.VAN, Road.NIGHT)
    private val guest = Options(Mode.DUEL, rider = Rider.ASTRONAUT, sound = false)

    @Test
    fun roomOnlyAcceptsLocalAddresses() {
        for (ip in listOf("10.0.0.9", "192.168.8.20", "172.31.2.4", "127.0.0.1")) assertNotNull(localAddress(ip))
        for (ip in listOf("", "0.0.0.0", "192.168.0", "10.0.0.256", "8.8.8.8", "a.b.c.d", "10.+2.3.4")) {
            assertNull(localAddress(ip))
        }
    }

    @Test
    fun wrongRoomCodeDoesNotStartAGame() {
        LanLink(host, port = 0, bindAddress = localAddress("127.0.0.1")).use { server ->
            val room = server.await() as Notice.Listening
            LanLink(guest, localAddress(room.address), room.code + 1, room.port).use { client ->
                assertEquals(Notice.Disconnected, server.await())
                assertEquals(Notice.Disconnected, client.await())
            }
        }
    }

    @Test
    fun peersShareRulesButKeepTheirOwnRiderAndComfortSettings() {
        LanLink(host, port = 0, bindAddress = localAddress("127.0.0.1")).use { server ->
            val room = server.await() as Notice.Listening
            LanLink(guest, localAddress(room.address), room.code, room.port).use { client ->
                val a = server.await() as Notice.Start
                val b = client.await() as Notice.Start
                assertEquals(host.copy(rider = guest.rider, sound = false), b.options)
                assertEquals(a.seed, b.seed)
                assertEquals(guest.rider, a.rival)
                assertEquals(host.rider, b.rival)
                client.move(1)
                val tick = Notice.Frame(-1, 0, 10, false)
                server.send(tick)
                assertEquals(tick, client.await())
                assertEquals(Notice.Step(1), server.await())
                server.send(tick.copy(last = true))
                assertEquals(tick.copy(last = true), client.await())
                assertEquals(Notice.Finished, client.await())
                assertEquals(Notice.Finished, server.await())
            }
        }
    }

    @Test
    fun sameSeedAndMirroredPositionsProduceMatchingCollisionsAndSettlement() {
        for (bothHit in listOf(false, true)) {
            val a = Round().apply { beginDuel(host, 54) }
            val b = Round().apply { beginDuel(host.copy(rider = guest.rider), 54) }
            a.apply(Command.PAUSE)
            assertEquals(Phase.DODGING, a.phase)
            repeat(10) {
                assertEquals(a.wave, b.wave)
                val safe = (-1..1).filter { a.wave.hit(it) == null }
                a.setDuelLanes(safe.first(), safe.last())
                b.setDuelLanes(safe.last(), safe.first())
                a.advance(a.etaMs)
                b.advance(b.etaMs)
            }
            val prior = a.score
            val finalCars = a.wave.cars.size
            val hit = a.wave.blocked.first()
            val other = if (bothHit) hit else (-1..1).first { a.wave.hit(it) == null }
            a.setDuelLanes(hit, other)
            b.setDuelLanes(other, hit)
            a.advance(a.etaMs + 2000)
            b.advance(b.etaMs + 2000)
            assertEquals(Phase.RESULT, a.phase)
            assertEquals(prior, a.score)
            assertEquals(if (bothHit) prior else prior + finalCars, b.score)
            val stats = Records().include(b)
            assertEquals(b.score, stats.dodged)
            assertEquals(b.score, stats.best[Mode.DUEL])
            assertEquals(if (bothHit) 0 else 1, stats.wins)
            assertEquals(if (bothHit) Outcome.DRAW else Outcome.LOST, a.outcome)
            assertEquals(if (bothHit) Outcome.DRAW else Outcome.WON, b.outcome)
        }
    }

    private fun LanLink.await(): Notice {
        val until = System.nanoTime() + 3_000_000_000L
        while (System.nanoTime() < until) {
            poll()?.let { return it }
            Thread.sleep(5)
        }
        fail("No room event")
    }
}
