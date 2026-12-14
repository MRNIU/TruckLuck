// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.mrniu.truckluck.content.i18n.Strings
import com.mrniu.truckluck.content.input.ControllerInput
import com.mrniu.truckluck.content.scene.Highway
import com.mrniu.truckluck.core.Command
import com.mrniu.truckluck.core.Phase
import com.mrniu.truckluck.platform.BackDispatch
import com.mrniu.truckluck.platform.ScoreStore
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.tracking.controller.ControllerTrackingProvider
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize
import com.pico.spatial.ui.platform.LocalHandControllerHaptic
import kotlinx.coroutines.channels.Channel

@Composable
internal fun GameStage() {
    val context = LocalContext.current
    val game = remember {
        val scores = ScoreStore(context)
        GameSession(scores.read(), scores::save)
    }
    val hands = LocalHandControllerHaptic.current
    val feedback = remember { Feedback(context, hands) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val round = game.round
    val commands = remember { Channel<Action>(Channel.UNLIMITED) }
    var board by remember { mutableStateOf(game.board()) }
    var highway by remember { mutableStateOf<Highway?>(null) }
    var sign by remember { mutableStateOf<Entity?>(null) }
    val signPose = remember { TransformComponent().setPosition(Vector3(0f, 1.99f, -1.55f)) }

    val panel = attachmentPanelComponent(size = panelSize(1360.dp, 620.dp)) {
        val language = LocalConfiguration.current.locales[0]?.language.orEmpty()
        RoadSign(board, remember(language) { Strings(language == "zh") }) { commands.trySend(it) }
    }
    SpatialView(modifier = Modifier.fillMaxSize()) { content, _ ->
        val road = Highway()
        content.addEntity(road.root)
        highway = road
        val entity = Entity()
        entity.components.set(signPose)
        entity.components.set(panel)
        content.addEntity(entity)
        sign = entity
    }

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    // 系统可立即停止派发帧，退房和暂停不能等到下一帧。
                    game.background()
                    feedback.stopEngine()
                }
                Lifecycle.Event.ON_RESUME -> {
                    // 丢弃后台积压的输入，恢复时重新绘制当前页面。
                    while (commands.tryReceive().isSuccess) continue
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    DisposableEffect(Unit) {
        val input = ControllerInput()
        val provider = ControllerTrackingProvider()
        val listener = ControllerTrackingProvider.ControllerActionListener { action ->
            input.sample(
                action.left.thumbstickValue.x, action.right.thumbstickValue.x,
                action.right.aButtonPressed || action.left.xButtonPressed,
                action.right.bButtonPressed || action.left.yButtonPressed,
            )?.let { inputCommand -> commands.trySend { command(inputCommand) } }
        }
        provider.start()
        provider.addControllerActionListener(listener)
        BackDispatch.install { commands.trySend { command(Command.BACK) } }
        onDispose {
            BackDispatch.clear()
            provider.removeControllerActionListener(listener)
            provider.stop()
            game.duel.leave()
            feedback.release()
            commands.close()
            sign?.destroy()
            highway?.destroy()
        }
    }

    LaunchedEffect(highway) {
        val road = highway ?: return@LaunchedEffect
        road.load()
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            // 数据线程只投递命令。场景与计分牌在同一协程内更新，标题和结算页无需空转。
            var previous = 0L
            while (true) {
                val moving = game.running
                var action = if (moving || previous == 0L) null else commands.receive()
                val now = withFrameNanos { it } / 1_000_000
                while (true) {
                    val next = action ?: commands.tryReceive().getOrNull() ?: break
                    next(game)
                    if (game.exiting) {
                        context.findActivity()?.finish()
                        return@repeatOnLifecycle
                    }
                    action = null
                }
                // 恢复前台时不把挂起的整段时间算成玩家的反应时间。
                if (moving && previous != 0L) game.advance((now - previous).coerceIn(0L, 100L))
                previous = now
                feedback.update(round)
                road.render(round, game.page == Page.RIDER, game.duel.rival)
                val nextBoard = game.board()
                if (board.phase != nextBoard.phase || board.page != nextBoard.page) {
                    val height = when {
                        nextBoard.phase == Phase.RESULT -> 1.89f
                        nextBoard.phase != Phase.READY -> 1.99f
                        nextBoard.page in listOf(Page.HISTORY, Page.ROOM, Page.SETTINGS, Page.MODES) -> 1.79f
                        else -> 1.99f
                    }
                    signPose.position = Vector3(0f, height, -1.55f)
                }
                board = nextBoard
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
