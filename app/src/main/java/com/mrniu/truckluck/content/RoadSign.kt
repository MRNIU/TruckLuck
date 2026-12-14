// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrniu.truckluck.content.i18n.Strings
import com.mrniu.truckluck.content.lan.Lobby
import com.mrniu.truckluck.content.lan.Room
import com.mrniu.truckluck.core.ArtStyle
import com.mrniu.truckluck.core.Command
import com.mrniu.truckluck.core.Difficulty
import com.mrniu.truckluck.core.LAST_LEVEL
import com.mrniu.truckluck.core.MAX_MULTIPLIER
import com.mrniu.truckluck.core.Mode
import com.mrniu.truckluck.core.Outcome
import com.mrniu.truckluck.core.Phase
import com.mrniu.truckluck.core.Rider
import com.mrniu.truckluck.core.Road
import com.mrniu.truckluck.core.Vehicle
import com.mrniu.truckluck.core.Wave
import com.mrniu.truckluck.core.goal
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import kotlin.math.roundToInt

private val green = Color(0xFF005548)
private val deep = Color(0xFF003832)
private val gold = Color(0xFFFFCE51)
private val red = Color(0xFFDD392B)
private val ice = Color(0xFFCAEFE6)

@Composable
internal fun RoadSign(b: Board, w: Strings, send: Send) {
    fun act(input: Command) = send { command(input) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.background(deep, RoundedCornerShape(26.dp)).padding(8.dp)
                .background(Color.White, RoundedCornerShape(20.dp)).padding(6.dp)
                .background(green, RoundedCornerShape(15.dp)).padding(horizontal = 28.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 限时模式在腾空时保留原布局，避免每次落地重新创建整套路牌控件。
            val respawning = b.phase == Phase.AIRBORNE && b.options.mode == Mode.TIMED
            when (if (respawning) Phase.DODGING else b.phase) {
                Phase.READY -> Menu(b, w, send)
                Phase.DODGING -> {
                    Line {
                        Key("←", true, enabled = !respawning) { act(Command.LEFT) }
                        if (b.options.mode != Mode.EXTREME) {
                            Lanes(w.now, if (respawning) null else b.wave, b.lane)
                            Lanes(w.next, if (respawning) null else b.next, null)
                        }
                        Key("→", true, enabled = !respawning) { act(Command.RIGHT) }
                        if (b.options.mode != Mode.DUEL) {
                            Key(w.pause, enabled = !respawning) { act(Command.PAUSE) }
                        }
                        Key(w.back) { act(Command.BACK) }
                    }
                    Line {
                        Label(if (respawning) w.flight else "${w.score}  ${b.score}", 42)
                        if (b.signal != 0 && b.options.mode != Mode.EXTREME) {
                            Label(w.turn + if (b.signal < 0) " ←" else " →", 36, gold)
                        }
                        if (b.options.mode == Mode.DUEL) Label("${w.opponent}  ${w.lane(b.rivalLane)}", 36, gold)
                        if (b.options.mode == Mode.TIMED) Label("${b.seconds}s", 42, gold)
                        b.options.goal()?.let { Label("${b.wave.index + 1}/$it", 38, gold) }
                        if (b.combo > 0) {
                            val multiplier = (b.combo + 1).coerceAtMost(MAX_MULTIPLIER)
                            Label("${w.combo} ${b.combo}   ×$multiplier", 35, gold)
                        }
                        if (b.options.mode == Mode.LUCK) Label(w.vehicle(b.wave.cars.first().kind), 38, gold)
                    }
                }
                Phase.PAUSED -> {
                    Line { Label(w.pause, 55); Label(w.redLanes, 34, ice) }
                    Line {
                        Key(w.resume, true) { act(Command.START) }
                        Key(w.restart) { act(Command.RETRY) }
                        Key(w.back) { act(Command.BACK) }
                    }
                }
                Phase.AIRBORNE -> Line {
                    Label(if (b.outcome == Outcome.WON) w.result(b.outcome) else w.flight, 66, gold)
                    Key(w.back) { act(Command.BACK) }
                }
                Phase.RESULT -> {
                    Line {
                        Label(w.result(b.outcome), 58, gold)
                        Label("${w.score}  ${b.score}")
                        Label("${w.best}  ${b.records.best[b.options.mode] ?: 0}", 36, ice)
                    }
                    if (b.distance > 0f && b.outcome != Outcome.WON) Line {
                        Label("${w.height}  ${metres(b.height)}     ${w.distance}  ${metres(b.distance)}", 38)
                    }
                    Line {
                        if (b.outcome == Outcome.CLEAR && b.options.level < LAST_LEVEL) {
                            Key(w.nextLevel, true) { send { nextLevel() } }
                        }
                        Key(if (b.options.mode == Mode.DUEL) w.page(Page.ROOM) else w.again, true) {
                            act(Command.START)
                        }
                        Key(w.back) { act(Command.BACK) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Menu(b: Board, w: Strings, send: Send) {
    val o = b.options
    if (b.page == Page.HOME) {
        Line {
            Text(
                when (o.road) {
                    Road.EXPRESS -> "G50"
                    Road.NATIONAL, Road.TUNNEL, Road.NIGHT -> "G318"
                    else -> "TL-${o.road.ordinal + 1}"
                },
                color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.background(Color.White).padding(4.dp)
                    .background(red).padding(horizontal = 16.dp, vertical = 6.dp),
            )
            Label(w.title, 72)
            Label(w.mode(o.mode) + if (o.mode == Mode.COURSE) " ${o.level}" else "", 38, ice)
            Key(if (o.mode == Mode.DUEL) w.page(Page.ROOM) else w.start, true) { send { command(Command.START) } }
            Key(w.exit) { send { command(Command.BACK) } }
        }
        Line {
            for (target in listOf(Page.MODES, Page.ROAD, Page.GARAGE, Page.RIDER, Page.SETTINGS, Page.HISTORY)) {
                Key(w.page(target)) { send { page = target } }
            }
        }
        Label(w.rules(o), 32, ice)
        return
    }
    Line {
        Label(if (b.page == Page.MODES) w.selectMode else w.page(b.page), 50)
        if (b.page == Page.SETTINGS || b.page == Page.ROAD || b.page == Page.GARAGE || b.page == Page.RIDER) {
            Key(w.anime, o.style == ArtStyle.ANIME) { send { choose(o.copy(style = ArtStyle.ANIME)) } }
            Key(w.realistic, o.style == ArtStyle.REALISTIC) { send { choose(o.copy(style = ArtStyle.REALISTIC)) } }
        }
        Key(w.back) { send { command(Command.BACK) } }
    }
    when (b.page) {
        Page.MODES -> {
            Line {
                Mode.entries.forEach { mode ->
                    Key(w.mode(mode), o.mode == mode) { send { choose(o.copy(mode = mode)) } }
                }
            }
            if (o.mode == Mode.COURSE) Line {
                Label(w.level, 34)
                for (n in 1..LAST_LEVEL) Key("$n", n == o.level) { send { choose(o.copy(level = n)) } }
            }
            Label(w.rules(o), 35, ice)
        }
        Page.ROAD -> for (row in Road.entries.chunked(5)) Line {
            for (road in row) Key(w.road(road), o.road == road) { send { choose(o.copy(road = road)) } }
        }
        Page.GARAGE -> {
            for (row in (listOf(null) + Vehicle.entries).chunked(5)) Line {
                for (vehicle in row) {
                    Key(w.vehicle(vehicle), o.vehicle == vehicle) { send { choose(o.copy(vehicle = vehicle)) } }
                }
            }
            Label(w.details(o.vehicle), 36, ice)
        }
        Page.RIDER -> for (row in Rider.entries.chunked(5)) Line {
            for (rider in row) Key(w.rider(rider), o.rider == rider) { send { choose(o.copy(rider = rider)) } }
        }
        Page.SETTINGS -> {
            Line {
                Label(w.difficulty, 36, ice)
                Difficulty.entries.forEach { difficulty ->
                    Key(w.pace(difficulty), o.difficulty == difficulty) { send { choose(o.copy(difficulty = difficulty)) } }
                }
            }
            Line {
                Key("${w.sound}  ${w.toggle(o.sound)}") { send { choose(o.copy(sound = !o.sound)) } }
                Key("${w.haptics}  ${w.toggle(o.haptics)}") { send { choose(o.copy(haptics = !o.haptics)) } }
                Key("${w.gentle}  ${w.toggle(o.gentle)}") { send { choose(o.copy(gentle = !o.gentle)) } }
            }
        }
        Page.HISTORY -> with(b.records) {
            Line {
                Label("${w.games}  $games     ${w.dodged}  $dodged     ${w.wins}  $wins", 38)
            }
            Line { Label("${w.combo}  $combo     ${w.farthest}  ${metres(farthest)}", 38, gold) }
            for (modes in Mode.entries.chunked(3)) Line {
                for (mode in modes) Label("${w.mode(mode)}  ${best[mode] ?: 0}", 34, ice)
            }
            Label("${w.best}  ·  ${w.onDevice}", 30, ice)
        }
        Page.ROOM -> LobbyPanel(b.room, w, send)
        Page.HOME -> Unit
    }
}

private fun metres(m: Float) = "${(m * 10).roundToInt() / 10f} m"

@Composable
private fun Lanes(title: String, wave: Wave?, player: Int?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Label(if (wave == null) "—" else title, 34, Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (lane in -1..1) {
                Column {
                    val blocked = wave != null && lane in wave.blocked
                    val color = when {
                        wave == null -> deep
                        blocked -> red
                        else -> Color.White
                    }
                    Box(Modifier.size(58.dp, 42.dp).background(color), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(30.dp, 8.dp).background(if (blocked) Color.White else color))
                    }
                    val marker = if (wave != null && lane == player) gold else deep
                    Box(Modifier.size(58.dp, 12.dp).background(marker))
                }
            }
        }
    }
}

@Composable
private fun Line(content: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
        content()
    }
}

@Composable
private fun Label(value: String, size: Int = 44, color: Color = Color.White) {
    Text(value, fontSize = size.sp, color = color, fontWeight = FontWeight.Bold)
}

@Composable
private fun Key(value: String, selected: Boolean = false, enabled: Boolean = true, click: () -> Unit) {
    Text(
        value, color = when {
            !enabled -> Color(0xFF84ABA2)
            selected -> deep
            else -> Color.White
        },
        fontSize = 38.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.background(if (selected && enabled) gold else deep, RoundedCornerShape(12.dp))
            .spatialHoverEffect().clickable(enabled = enabled, onClick = click)
            .padding(horizontal = 20.dp, vertical = 14.dp),
    )
}

@Composable
private fun LobbyPanel(room: Room, w: Strings, send: Send) {
    when (room.status) {
        Lobby.MENU, Lobby.FAILED -> {
            Label(if (room.status == Lobby.FAILED) w.failed else w.lanOnly, 34, ice)
            Line {
                Key(w.host, true) { send { duel.host() } }
                Key(w.join) { send { duel.enterAddress() } }
            }
        }
        Lobby.WAITING -> {
            Label("${w.address}   ${room.address}      ${w.pin}   ${room.pin}", 42, gold)
            Label(if (room.address.startsWith("127.")) w.loopback else w.waiting, 34, ice)
        }
        Lobby.CONNECTING -> Label(w.connecting)
        Lobby.ADDRESS, Lobby.PIN -> {
            val ip = room.status == Lobby.ADDRESS
            Line {
                Label(if (ip) w.address else w.pin, 34)
                Label((if (ip) room.address else room.pin) + "▏", 40, gold)
                if (room.invalid) Label(w.invalid, 32, gold)
                Key(if (ip) w.pin else w.join, true) { send { duel.confirm() } }
            }
            for (keys in listOf("12345" + if (ip) "." else "", "67890⌫")) Line {
                for (key in keys) Key(key.toString()) { send { duel.type(key.toString()) } }
            }
        }
    }
}
