// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrniu.truckluck.content.i18n.Strings
import com.mrniu.truckluck.content.input.ControllerInput
import com.mrniu.truckluck.content.scene.Highway
import com.mrniu.truckluck.core.Command
import com.mrniu.truckluck.core.Phase
import com.mrniu.truckluck.core.Round
import com.mrniu.truckluck.platform.BackDispatch
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.tracking.controller.ControllerTrackingProvider
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import kotlinx.coroutines.channels.Channel

private data class Board(val phase: Phase, val score: Int, val lane: Int)

@Composable
internal fun GameStage() {
    val context = LocalContext.current
    val round = remember { Round() }
    val commands = remember { Channel<Command>(Channel.UNLIMITED) }
    var board by remember { mutableStateOf(Board(round.phase, round.score, round.truckLane)) }
    var highway by remember { mutableStateOf<Highway?>(null) }
    var sign by remember { mutableStateOf<Entity?>(null) }

    val panel = attachmentPanelComponent(size = panelSize(1560.dp, 340.dp)) {
        val language = LocalConfiguration.current.locales[0]?.language.orEmpty()
        RoadSign(board, Strings.forLanguage(language)) { commands.trySend(it) }
    }
    SpatialView(modifier = Modifier.fillMaxSize()) { content, _ ->
        val road = Highway()
        road.render(round)
        content.addEntity(road.root)
        highway = road
        val entity = Entity()
        entity.components.set(TransformComponent().setPosition(Vector3(0f, 1.99f, -1.55f)))
        entity.components.set(panel)
        content.addEntity(entity)
        sign = entity
    }

    DisposableEffect(Unit) {
        val input = ControllerInput()
        val provider = ControllerTrackingProvider()
        val listener = ControllerTrackingProvider.ControllerActionListener { action ->
            input.sample(
                action.left.thumbstickValue.x, action.right.thumbstickValue.x,
                action.right.aButtonPressed || action.left.xButtonPressed,
                action.right.bButtonPressed || action.left.yButtonPressed,
            )?.let { commands.trySend(it) }
        }
        provider.start()
        provider.addControllerActionListener(listener)
        BackDispatch.install { commands.trySend(Command.BACK) }
        onDispose {
            BackDispatch.clear()
            provider.removeControllerActionListener(listener)
            provider.stop()
            commands.close()
            sign?.destroy()
            highway?.destroy()
        }
    }

    LaunchedEffect(highway) {
        val road = highway ?: return@LaunchedEffect
        // 数据线程只投递命令。场景与计分牌在同一协程内更新，标题和结算页无需空转。
        var previous = 0L
        while (true) {
            val moving = round.phase == Phase.DODGING || round.phase == Phase.AIRBORNE
            var command = if (moving) null else commands.receive()
            val now = withFrameNanos { it } / 1_000_000
            while (true) {
                val next = command ?: commands.tryReceive().getOrNull() ?: break
                if (round.apply(next)) {
                    context.findActivity()?.finish()
                    return@LaunchedEffect
                }
                command = null
            }
            // 恢复前台时不把挂起的整段时间算成玩家的反应时间。
            if (moving) round.advance((now - previous).coerceIn(0L, 100L))
            previous = now
            road.render(round)
            board = Board(round.phase, round.score, round.truckLane)
        }
    }
}

@Composable
private fun RoadSign(board: Board, words: Strings, send: (Command) -> Unit) {
    val score = "${words.score}  ${board.score}"
    val ink = Color(0xFF006350)
    val yellow = Color(0xFFFFCB49)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Row(
            Modifier.background(ink).padding(8.dp).background(Color.White).padding(7.dp)
                .background(ink).padding(horizontal = 30.dp, vertical = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (board.phase) {
                Phase.READY, Phase.RESULT -> {
                    val ready = board.phase == Phase.READY
                    if (ready) {
                        Text(
                            "G318", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.background(Color.White).padding(4.dp)
                                .background(Color(0xFFC63624)).padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                    Text(
                        if (ready) words.title else words.result, color = Color.White,
                        fontSize = if (ready) 80.sp else 60.sp, fontWeight = FontWeight.Bold,
                    )
                    if (!ready) Text(score, color = yellow, fontSize = 46.sp)
                    SignButton(if (ready) words.start else words.retry) { send(Command.START) }
                }
                Phase.DODGING -> {
                    SignButton("←") { send(Command.LEFT) }
                    Text(score, color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Bold)
                    Text(
                        words.lanes[board.lane + 1],
                        modifier = Modifier.background(Color(0xFFC63624)).padding(horizontal = 20.dp, vertical = 12.dp),
                        color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Bold,
                    )
                    SignButton("→") { send(Command.RIGHT) }
                }
                Phase.AIRBORNE -> Text(words.result, color = yellow, fontSize = 76.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                if (board.phase == Phase.READY) words.exit else words.back,
                modifier = Modifier.spatialHoverEffect().clickable { send(Command.BACK) }
                    .padding(horizontal = 14.dp, vertical = 22.dp),
                color = Color.White, fontSize = 42.sp,
            )
        }
    }
}

@Composable
private fun SignButton(label: String, onClick: () -> Unit) {
    Text(
        label,
        modifier = Modifier.background(Color(0xFFFFCB49)).spatialHoverEffect()
            .clickable(onClick = onClick).padding(horizontal = 28.dp, vertical = 16.dp),
        color = Color(0xFF172D2E), fontSize = 54.sp, fontWeight = FontWeight.Bold,
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
