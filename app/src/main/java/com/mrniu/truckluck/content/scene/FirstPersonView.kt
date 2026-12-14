// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.scene

import com.mrniu.truckluck.core.Car
import com.mrniu.truckluck.core.Outcome
import com.mrniu.truckluck.core.Phase
import com.mrniu.truckluck.core.Round
import com.mrniu.truckluck.core.Vehicle
import com.mrniu.truckluck.core.Wave

internal const val LANE_WIDTH = 3.5f
internal const val CONTACT_Z = -1.7f

/** 玩家相对于路面的位移，单位为米。眼高和朝向始终由头显提供。 */
internal data class FirstPersonView(val x: Float, val height: Float, val back: Float)

internal fun firstPersonView(round: Round, rival: Boolean = false): FirstPersonView {
    val lane = if (rival) round.rivalLane else round.playerLane
    val launched = if (rival) {
        round.outcome == Outcome.WON || round.outcome == Outcome.DRAW
    } else round.outcome != Outcome.WON
    val jump = round.launch
    if (!launched || jump == null) return FirstPersonView(lane * LANE_WIDTH, 0f, 0f)
    val t = round.flight
    val scale = if (!rival && round.options.gentle) 0.2f else 1f
    return FirstPersonView(
        lane * LANE_WIDTH,
        4f * jump.height * t * (1f - t) * scale,
        jump.distance * t * scale,
    )
}

internal fun Wave.front(eta: Long) = CONTACT_Z - speed * eta / 1000f

/** 最多三排，含正在驶过身旁的车。沿用同一辆车的速度跨过判定线。 */
internal inline fun Round.forEachCar(draw: (Car, Float, Float, Int) -> Unit) {
    if (phase == Phase.READY) {
        val kind = options.vehicle ?: Vehicle.TRUCK
        val z = when (kind) {
            Vehicle.CAR -> -6.5f
            Vehicle.VAN -> -8.5f
            Vehicle.TRUCK -> -11.5f
            Vehicle.WIDE -> -12.5f
        }
        draw(Car(kind, 0), 0.65f, z, 0)
        return
    }
    val elapsed = wave.gapMs - etaMs
    passed?.let { old ->
        val z = old.front(-elapsed)
        // 判定后允许立即换道，不让上一波车厢穿过观察者。
        if (z < 14f) for (car in old.cars) {
            if (!car.covers(playerLane)) draw(car, car.across(0) * LANE_WIDTH, z, 0)
        }
    }
    for (i in 0..1) {
        val row = if (i == 0) wave else next ?: break
        val eta = if (i == 0) etaMs else etaMs + row.gapMs
        val z = row.front(eta)
        for (car in row.cars) {
            val blink = car.signaling(eta) && (2250 - eta) / 160 % 2 == 0L
            draw(car, car.across(eta) * LANE_WIDTH, z, if (blink) car.direction else 0)
        }
    }
}
