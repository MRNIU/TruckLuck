// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.input

import com.mrniu.truckluck.core.Command
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ControllerInputTest {
    private val input = ControllerInput()

    @Test
    fun bothSticksMustRecenterBeforeAnotherStep() {
        assertEquals(Command.LEFT, input.sample(-0.7f, 0f, false, false))
        assertNull(input.sample(-0.5f, 1f, false, false))
        assertNull(input.sample(0f, 0.4f, false, false))
        assertNull(input.sample(0f, 0.7f, false, false))
        assertNull(input.sample(0.1f, 0f, false, false))
        assertEquals(Command.RIGHT, input.sample(0f, 0.9f, false, false))
    }

    @Test
    fun backConsumesSimultaneousStartAndTilt() {
        assertEquals(Command.BACK, input.sample(0f, 1f, true, true))
        assertNull(input.sample(0f, 1f, true, true))
        assertNull(input.sample(0f, 1f, true, false))
        assertNull(input.sample(0f, 0f, false, false))
        assertEquals(Command.START, input.sample(0f, 0f, true, false))
        assertNull(input.sample(0f, 0f, true, false))
    }
}
