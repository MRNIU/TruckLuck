// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.mrniu.truckluck.R
import com.mrniu.truckluck.core.Outcome
import com.mrniu.truckluck.core.Phase
import com.mrniu.truckluck.core.Round
import com.pico.spatial.ui.platform.HandController
import com.pico.spatial.ui.platform.HandControllerHapticType
import com.pico.spatial.ui.platform.SpatialHandControllerHaptic

/** 音源只加载一次。比较相邻帧的事件，避免暂停恢复时重复鸣笛、计分或撞击。 */
internal class Feedback(context: Context, private val hands: SpatialHandControllerHaptic) {
    private val audio = SoundPool.Builder().setMaxStreams(5).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
    ).build()
    private val motor = audio.load(context, R.raw.motor, 1)
    private val horn = audio.load(context, R.raw.air_horn, 1)
    private val impact = audio.load(context, R.raw.impact, 1)
    private val pass = audio.load(context, R.raw.pass_by, 1)
    private val bonus = audio.load(context, R.raw.bonus, 1)
    private var stream = 0
    private var lastRate = 0f
    private var lastLane = 0
    private var moving = false
    private var lastDodged = 0
    private var eta = Long.MAX_VALUE
    private var airborne = false

    fun update(round: Round) = with(round) {
        val driving = phase == Phase.DODGING
        val hit = phase == Phase.AIRBORNE && outcome != Outcome.WON
        val rate = (wave.speed / 16f).coerceIn(0.7f, 1.65f)
        if (driving && options.sound) {
            val volume = 0.06f + 0.32f * (1f - etaMs / 3000f).coerceIn(0f, 1f)
            if (stream == 0) stream = audio.play(motor, volume, volume, 1, -1, rate)
            else {
                audio.setVolume(stream, volume, volume)
                if (rate != lastRate) audio.setRate(stream, rate)
            }
            lastRate = rate
            if (eta > 950 && etaMs <= 950 && wave.hit(playerLane) != null) {
                audio.play(horn, 0.48f, 0.48f, 2, 0, 1f)
            }
        } else stopEngine()
        if (options.sound && dodged > lastDodged) {
            audio.play(pass, 0.68f, 0.68f, 2, 0, 1f)
            if (combo > 0) audio.play(bonus, 0.5f, 0.5f, 2, 0, 1f)
        }
        if (hit && !airborne) {
            if (options.sound) audio.play(impact, 0.8f, 0.8f, 3, 0, 1f)
            if (options.haptics) {
                val pulse = HandControllerHapticType(180, 82, 115)
                hands.feedback(pulse, HandController.Left)
                hands.feedback(pulse, HandController.Right)
            }
        }
        if (options.haptics && moving && driving && playerLane != lastLane) {
            val side = if (playerLane < lastLane) HandController.Left else HandController.Right
            hands.feedback(HandControllerHapticType.Step, side)
        }
        moving = driving
        lastLane = playerLane
        lastDodged = dodged
        airborne = hit
        eta = etaMs
    }

    fun stopEngine() {
        if (stream != 0) audio.stop(stream)
        stream = 0
    }

    fun release() = audio.release()
}
