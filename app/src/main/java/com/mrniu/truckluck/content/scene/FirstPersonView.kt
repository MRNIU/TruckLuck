// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.scene

import com.mrniu.truckluck.core.Phase
import com.mrniu.truckluck.core.Round

internal const val LANE_WIDTH = 3.5f
private const val START_Z = -42f
// 近处留出路牌与双眼的观察距离，避免车头在碰撞时穿过视点。
private const val CONTACT_Z = -1.7f

/** 玩家相对于路面的位移与车头的公路坐标，单位均为米。眼高和朝向由头显提供。 */
internal data class FirstPersonView(val x: Float, val height: Float, val back: Float, val truckFront: Float)

internal fun firstPersonView(round: Round): FirstPersonView {
    val t = round.flight
    val front = when (round.phase) {
        Phase.READY -> -9.5f
        Phase.DODGING -> START_Z + (CONTACT_Z - START_Z) * round.approach
        Phase.AIRBORNE, Phase.RESULT -> CONTACT_Z
    }
    // 1.1 秒的飞行周期对应约 1.48 米的抛物线顶点，水平位移向后。
    return FirstPersonView(round.playerLane * LANE_WIDTH, 4f * 1.48f * t * (1f - t), 6f * t, front)
}
