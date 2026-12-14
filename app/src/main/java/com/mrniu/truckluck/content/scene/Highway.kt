// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.scene

import com.mrniu.truckluck.core.Round
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Vector3
import kotlin.math.pow

private const val INK = 0x162936
private const val RED = 0xEA4134
private const val CREAM = 0xFFF3CC
private const val GOLD = 0xFFB72D

/** 脚下为路面原点，来车从负 Z 方向接近玩家。全场共享一个单位立方体，每种颜色只创建一次材质。 */
internal class Highway {
    private val world = TransformComponent()
    val root = Entity().apply { components.set(world) }
    private val cube = MeshResource.createBox(Vector3(1f)).apply { toGlobal() }
    private val paints = mutableMapOf<Int, UnlitMaterial>()
    private val truckPose = TransformComponent().setScaleVector(Vector3(4.4f, 5.1f, 5.4f))
    private val truck = Entity().apply {
        components.set(truckPose)
        root.addChild(this)
    }

    private fun Entity.box(rgb: Int, x: Float, y: Float, z: Float, w: Float, h: Float, d: Float) {
        val paint = paints.getOrPut(rgb) {
            UnlitMaterial.create(BlendingMode.OPAQUE).apply {
                toGlobal()
                setApplyToneMapping(false)
                setBaseColor(Color4(linear(rgb shr 16), linear(rgb shr 8), linear(rgb), 1f))
            }
        }
        val part = ModelEntity(cube, paint)
        part.components.set(TransformComponent().apply {
            position = Vector3(x, y, z)
            scaleVector = Vector3(w, h, d)
        })
        addChild(part)
    }

    private fun linear(channel: Int): Float {
        val value = (channel and 255) / 255f
        return if (value <= 0.04045f) value / 12.92f else ((value + 0.055f) / 1.055f).pow(2.4f)
    }

    init {
        landscape()
        lorry()
    }

    private fun landscape() = with(root) {
        // 路面延伸到玩家身后，转头或被撞退时仍处在同一条公路上。
        val shoulder = LANE_WIDTH * 1.5f
        box(0xACD584, 0f, -0.62f, 0f, 150f, 1f, 150f)
        box(0x687886, 0f, -0.10f, 0f, 2f * shoulder + 1.6f, 0.20f, 140f)
        box(0x93DDE9, 0f, 65f, 0f, 150f, 1f, 150f)
        box(0xFFF1AA, -26f, 9f, -58f, 7.4f, 7.4f, 0.3f)

        for (side in listOf(-1f, 1f)) {
            box(0x93DDE9, 0f, 31f, side * 66f, 140f, 72f, 1f)
            box(0x93DDE9, side * 66f, 31f, 0f, 1f, 72f, 140f)
            box(0xD3EBDE, 0f, 1f, side * 65f, 132f, 17f, 0.3f)
            box(0xFFE3A3, 0f, 1f, side * 64f, 132f, 10f, 0.3f)
            val height = 18f + side * 3f
            box(0xFFFCEB, side * 33f, height, -57f, 17f, 2.1f, 0.6f)
            box(0xFFFCEB, side * 32f, height + 1.5f, -57f, 8f, 2.6f, 0.6f)
            box(0xFFFCEB, side * 47f, height + 4f, -57f, 7f, 1.4f, 0.6f)

            val rail = side * (shoulder + 0.66f)
            box(GOLD, side * shoulder, 0f, 0f, 0.16f, 0.018f, 128f)
            box(0xD4E4D5, rail, 0.71f, 0f, 0.12f, 0.26f, 128f)
            box(0x90A9AE, rail, 0.54f, 0f, 0.13f, 0.09f, 128f)
            for (i in -10..10) {
                val z = i * 6f
                box(CREAM, side * LANE_WIDTH / 2, 0f, z - 1.5f, 0.15f, 0.016f, 3f)
                box(INK, rail, 0.32f, z, 0.18f, 0.72f, 0.18f)
                box(GOLD, rail, 0.93f, z, 0.22f, 0.20f, 0.20f)
            }
            for (i in -6..5) {
                val x = side * (8.8f + (i % 2) * 1.25f)
                val z = 9f * i - 3f
                val y = 3.3f + ((i + side.toInt() + 8) % 3) * 0.6f
                box(0x935E40, x, 1.45f, z, 0.63f, 3.25f, 0.63f)
                box(0x389D75, x, y, z, 3.6f, 3.6f, 3.6f)
                box(0x8ACD68, x, y + 2.1f, z, 2.45f, 1.85f, 2.45f)
                box(0x83BDB5, side * 25f, 0f, z, 15f, 3.1f * y, 9.2f)
            }
        }
    }

    // 局部原点在前保险杠下方，碰撞与绘制使用同一车头位置。
    private fun lorry() = with(truck) {
        box(0x434D5C, 0f, 0.008f, -0.55f, 0.67f, 0.006f, 1.22f)
        box(INK, 0f, 0.125f, -0.58f, 0.53f, 0.12f, 1.1f)
        box(0xBD3026, 0f, 0.36f, -0.77f, 0.57f, 0.43f, 0.74f)
        box(0xFF7950, 0f, 0.59f, -0.77f, 0.59f, 0.04f, 0.76f)
        box(RED, 0f, 0.345f, -0.20f, 0.565f, 0.45f, 0.34f)
        box(0xAFEBE5, 0f, 0.425f, -0.026f, 0.47f, 0.17f, 0.016f)
        box(0x426B7D, 0f, 0.49f, -0.017f, 0.47f, 0.04f, 0.01f)
        box(0x426B7D, 0f, 0.425f, -0.016f, 0.016f, 0.17f, 0.01f)
        box(0xFF7053, 0f, 0.547f, -0.02f, 0.59f, 0.05f, 0.07f)
        box(INK, 0f, 0.231f, -0.023f, 0.245f, 0.131f, 0.02f)
        repeat(3) { i -> box(0x94A8B3, 0f, 0.20f + i * 0.032f, -0.012f, 0.21f, 0.012f, 0.01f) }
        box(CREAM, 0f, 0.136f, -0.017f, 0.59f, 0.055f, 0.034f)
        box(GOLD, 0f, 0.136f, 0f, 0.11f, 0.051f, 0.01f)
        for (side in listOf(-1f, 1f)) {
            box(INK, side * 0.307f, 0.442f, -0.067f, 0.062f, 0.089f, 0.035f)
            box(0xFFF6AF, side * 0.201f, 0.236f, -0.02f, 0.103f, 0.067f, 0.03f)
            for (z in listOf(-0.2f, -0.82f, -1.02f)) {
                box(INK, side * 0.245f, 0.087f, z, 0.1f, 0.174f, 0.174f)
            }
        }
    }

    fun render(round: Round) {
        val view = firstPersonView(round)
        // 保留头显的六自由度跟踪。只反向平移道路及其子实体，路牌独立于公路。
        world.position = Vector3(-view.x, -view.height, -view.back)
        truckPose.position = Vector3(round.truckLane * LANE_WIDTH, 0f, view.truckFront)
    }

    fun destroy() {
        root.destroy()
        paints.values.forEach { it.close() }
        cube.close()
    }
}
