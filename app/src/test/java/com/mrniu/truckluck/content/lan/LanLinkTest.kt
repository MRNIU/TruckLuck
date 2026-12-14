// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.lan

import com.mrniu.truckluck.content.GameSession
import com.mrniu.truckluck.content.Page
import com.mrniu.truckluck.content.Records
import com.mrniu.truckluck.core.ArtStyle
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
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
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
    fun previousProtocolCannotStartAGame() {
        val loopback = checkNotNull(localAddress("127.0.0.1"))
        LanLink(host, port = 0, bindAddress = loopback).use { server ->
            val room = server.await() as Notice.Listening
            Socket(loopback, room.port).use {
                DataOutputStream(it.getOutputStream()).writeInt(0x544C0002)
                assertEquals(Notice.Disconnected, server.await())
            }
        }
    }

    @Test
    fun malformedFrameNeverReachesTheGuestRound() {
        val loopback = checkNotNull(localAddress("127.0.0.1"))
        ServerSocket(0, 1, loopback).use { server ->
            server.soTimeout = 2000
            for (bad in listOf(
                byteArrayOf(-2, 0, 10, 0), byteArrayOf(0, 2, 10, 0),
                byteArrayOf(0, 0, 0, 0), byteArrayOf(0, 0, 101, 0), byteArrayOf(0, 0, 11, 2),
            )) {
                LanLink(guest, loopback, 1234, server.localPort).use { client ->
                    server.accept().use { socket ->
                        socket.soTimeout = 2000
                        DataInputStream(socket.getInputStream()).readFully(ByteArray(9))
                        with(DataOutputStream(socket.getOutputStream())) {
                            writeInt(VERSION)
                            writeInt(57)
                            write(byteArrayOf(0, 0, 0, 0))
                            write(bad)
                        }
                        assertTrue(client.await() is Notice.Start)
                        assertEquals(Notice.Disconnected, client.await())
                    }
                }
            }
        }
    }

    @Test
    fun newCatalogTravelsOverLanWhileEachDeviceKeepsItsStyle() {
        val loopback = checkNotNull(localAddress("127.0.0.1"))
        val local = host.copy(road = Road.MOON, vehicle = Vehicle.XIAOMI, rider = Rider.DEEPSEEK)
        val remote = guest.copy(rider = Rider.GUIDE, style = ArtStyle.REALISTIC, gentle = true)
        LanLink(local, port = 0, bindAddress = loopback).use { server ->
            val room = server.await() as Notice.Listening
            LanLink(remote, loopback, room.code, room.port).use { client ->
                val a = server.await() as Notice.Start
                val b = client.await() as Notice.Start
                assertEquals(local, a.options)
                assertEquals(remote.copy(road = local.road, difficulty = local.difficulty, vehicle = local.vehicle), b.options)
                assertEquals(Rider.GUIDE, a.rival)
                assertEquals(Rider.DEEPSEEK, b.rival)
                assertEquals(a.seed, b.seed)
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
                client.confirmResult()
                assertEquals(Notice.Finished, client.await())
                assertEquals(Notice.Finished, server.await())
            }
        }
    }

    @Test
    fun hostPipelinesTenFramesThenWaitsForOneReplyPerSlot() {
        withManualGuest { server, input, output ->
            for (ms in 1..10) {
                server.send(Notice.Frame(1, -1, ms, false))
                assertEquals(1, input.readByte().toInt())
                assertEquals(-1, input.readByte().toInt())
                assertEquals(ms, input.readUnsignedByte())
                assertEquals(false, input.readBoolean())
            }
            server.send(Notice.Frame(0, 0, 11, false))
            assertFailsWith<SocketTimeoutException> { input.readByte() }
            output.writeByte(-1)
            assertEquals(0, input.readShort().toInt())
            assertEquals(11, input.readUnsignedByte())
            assertEquals(false, input.readBoolean())
            output.writeByte(1)
            assertEquals(Notice.Step(-1), server.await())
            assertEquals(Notice.Step(1), server.await())
        }
    }

    @Test
    fun disconnectAfterLastFrameBeforeGuestConfirmationDoesNotSave() {
        val loopback = checkNotNull(localAddress("127.0.0.1"))
        val session = GameSession { fail("没有确认的末帧不应计入成绩") }
        session.choose(host)
        LanLink(host, port = 0, bindAddress = loopback).use { server ->
            val room = server.await() as Notice.Listening
            session.duel.connect(server)
            LanLink(guest, loopback, room.code, room.port).use { client ->
                assertTrue(client.await() is Notice.Start)
                until {
                    session.advance(100)
                    (client.poll() as? Notice.Frame)?.last == true
                }
                assertEquals(Phase.RESULT, session.round.phase)
                assertEquals(Phase.AIRBORNE, session.board().phase)
            }
            until {
                session.advance(100)
                !session.running
            }
            assertEquals(Lobby.FAILED, session.duel.room.status)
            assertEquals(Phase.READY, session.round.phase)
            assertEquals(Records(), session.board().records)
        }
    }

    @Test
    fun silentGuestTimesOutEvenWithAFrameInFlight() {
        withManualGuest { server, input, _ ->
            server.send(Notice.Frame(0, 0, 11, false))
            input.readInt()
            assertEquals(Notice.Disconnected, server.await(8000))
        }
    }

    private fun withManualGuest(block: (LanLink, DataInputStream, DataOutputStream) -> Unit) {
        val loopback = checkNotNull(localAddress("127.0.0.1"))
        LanLink(host, port = 0, bindAddress = loopback).use { server ->
            val room = server.await() as Notice.Listening
            Socket(loopback, room.port).use { socket ->
                socket.soTimeout = 2000
                val output = DataOutputStream(socket.getOutputStream())
                output.writeInt(VERSION)
                output.writeInt(room.code)
                output.writeByte(guest.rider.ordinal)
                val input = DataInputStream(socket.getInputStream())
                assertEquals(VERSION, input.readInt())
                input.readInt() // 种子
                input.readFully(ByteArray(4)) // 难度、车型、路段、角色
                assertTrue(server.await() is Notice.Start)
                block(server, input, output)
            }
        }
    }

    @Test
    fun earlyLastFrameIsRejectedBeforeTheHostCanSettle() {
        val loopback = checkNotNull(localAddress("127.0.0.1"))
        LanLink(host, port = 0, bindAddress = loopback).use { server ->
            val room = server.await() as Notice.Listening
            val client = GameSession { fail("断局不应保存成绩") }
            client.choose(guest)
            LanLink(guest, loopback, room.code, room.port).use {
                client.duel.connect(it)
                assertTrue(server.await() is Notice.Start)
                server.send(Notice.Frame(0, 0, 10, true))
                until {
                    client.advance(10)
                    !client.duel.active
                }
                assertEquals(Lobby.FAILED, client.duel.room.status)
                assertEquals(Phase.READY, client.round.phase)
                assertEquals(Notice.Disconnected, server.await())
            }
        }
    }

    @Test
    fun backgroundDisconnectAndRematchOnTheSamePortSaveOnlyTheCompletedGame() {
        val loopback = checkNotNull(localAddress("127.0.0.1"))
        val a = GameSession().apply { choose(host) }
        val b = GameSession().apply { choose(guest) }
        var port = 0
        repeat(2) { attempt ->
            LanLink(host, port = port, bindAddress = loopback).use { server ->
                val room = server.await() as Notice.Listening
                port = room.port
                a.duel.connect(server)
                LanLink(guest, loopback, room.code, port).use { client ->
                    b.duel.connect(client)
                    until {
                        a.advance(0)
                        b.advance(0)
                        a.round.live && b.round.live
                    }
                    b.command(Command.LEFT)
                    until {
                        a.advance(20)
                        b.advance(20)
                        b.round.playerLane == -1
                    }
                    if (attempt == 0) b.background()
                    until {
                        a.advance(100)
                        b.advance(100)
                        !a.running && !b.running
                    }
                    if (attempt == 0) {
                        assertEquals(Page.ROOM, a.page)
                        assertEquals(Lobby.FAILED, a.duel.room.status)
                        assertEquals(guest, b.round.options)
                        assertEquals(Records(), a.board().records)
                        assertEquals(Records(), b.board().records)
                    } else {
                        assertEquals(Outcome.LOST, a.round.outcome)
                        assertEquals(Outcome.WON, b.round.outcome)
                        assertEquals(1, a.board().records.games)
                        assertEquals(1, b.board().records.games)
                        assertEquals(1, b.board().records.wins)
                        assertEquals(1, b.board().records.best[Mode.DUEL])
                    }
                }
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

    private fun until(timeoutMs: Long = 3000, condition: () -> Boolean) {
        val deadline = System.nanoTime() + timeoutMs * 1_000_000
        while (System.nanoTime() < deadline) {
            if (condition()) return
            Thread.sleep(5)
        }
        fail("No room event")
    }

    private fun LanLink.await(timeoutMs: Long = 3000): Notice {
        var event: Notice? = null
        until(timeoutMs) {
            event = poll()
            event != null
        }
        return checkNotNull(event)
    }
}
