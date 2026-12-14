// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.lan

import com.mrniu.truckluck.core.Command
import com.mrniu.truckluck.core.Options
import com.mrniu.truckluck.core.Phase
import com.mrniu.truckluck.core.Rider
import com.mrniu.truckluck.core.Round

internal enum class Lobby { MENU, ADDRESS, PIN, CONNECTING, WAITING, FAILED }

internal data class Room(
    val status: Lobby = Lobby.MENU,
    val address: String = "",
    val pin: String = "",
    val invalid: Boolean = false,
)

/** 由 GameStage 在主线程驱动。网络线程只传递不可变的输入和帧。 */
internal class Duel(private val round: Round) {
    var room = Room()
        private set
    var rival: Rider? = null
        private set
    private var link: LanLink? = null
    private var selected: Options? = null
    val active get() = link != null

    fun host() {
        if (active) return
        connect(LanLink(round.options))
    }

    fun connect(socket: LanLink) {
        check(!active)
        room = Room(Lobby.CONNECTING)
        link = socket
    }

    fun enterAddress() {
        if (!active) room = Room(Lobby.ADDRESS)
    }

    fun type(key: String) {
        fun append(old: String, max: Int) = when {
            key == "⌫" -> old.dropLast(1)
            old.length >= max -> old
            else -> old + key
        }
        room = when (room.status) {
            Lobby.ADDRESS -> room.copy(address = append(room.address, 15), invalid = false)
            Lobby.PIN -> room.copy(pin = append(room.pin, 4), invalid = false)
            else -> return
        }
    }

    fun confirm() {
        val address = localAddress(room.address)
        val pin = room.pin.toIntOrNull()
        when {
            active -> return
            address == null -> room = room.copy(invalid = true)
            room.status == Lobby.ADDRESS -> room = room.copy(status = Lobby.PIN, invalid = false)
            pin == null || pin !in 1000..9999 -> room = room.copy(invalid = true)
            else -> connect(LanLink(round.options, address, pin))
        }
    }

    fun move(command: Command) {
        val socket = link ?: return
        if (round.phase != Phase.DODGING) return
        if (socket.hosting) round.apply(command)
        else if (!socket.move(if (command == Command.LEFT) -1 else 1)) fail()
    }

    fun update(ms: Long) {
        val socket = link ?: return
        while (true) {
            when (val event = socket.poll() ?: break) {
                is Notice.Listening -> room = Room(Lobby.WAITING, event.address, event.code.toString())
                is Notice.Start -> {
                    selected = round.options
                    rival = event.rival
                    round.beginDuel(event.options, event.seed)
                }
                is Notice.Step -> round.setDuelLanes(
                    round.playerLane, (round.rivalLane + event.delta).coerceIn(-1, 1),
                )
                is Notice.Frame -> {
                    round.setDuelLanes(event.guest, event.host)
                    round.advance(event.ms.toLong())
                    if (event.last != (round.phase == Phase.RESULT)) return fail()
                    if (event.last) socket.confirmResult()
                }
                Notice.Disconnected -> return fail()
                Notice.Finished -> {
                    socket.close()
                    link = null
                    return
                }
            }
        }
        if (socket.hosting && round.live && socket.writable() && ms > 0) {
            val host = round.playerLane
            val guest = round.rivalLane
            round.advance(ms)
            socket.send(Notice.Frame(host, guest, ms.toInt(), round.phase == Phase.RESULT))
        }
    }

    private fun fail() {
        leave()
        room = Room(Lobby.FAILED)
    }

    fun leave() {
        link?.close()
        link = null
        if (round.phase != Phase.READY) round.apply(Command.BACK)
        selected?.let { round.configure(it) }
        selected = null
        room = Room()
        rival = null
    }
}
