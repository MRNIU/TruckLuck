// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.input

import com.mrniu.truckluck.core.Command
import kotlin.math.abs

internal class ControllerInput {
    private var armed = true
    private var starting = false
    private var returning = false

    fun sample(left: Float, right: Float, start: Boolean, back: Boolean): Command? {
        val pressedBack = back && !returning
        val pressedStart = start && !starting
        returning = back
        starting = start
        // 两手共用回中锁。同一采样里的低优先级事件也要消费，避免下一帧补发。
        val x = if (abs(left) >= abs(right)) left else right
        val step = armed && abs(x) >= 0.65f
        if (step) armed = false
        if (abs(x) < 0.30f) armed = true
        return when {
            pressedBack -> Command.BACK
            pressedStart -> Command.START
            step -> if (x < 0) Command.LEFT else Command.RIGHT
            else -> null
        }
    }
}
