// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.scene

import com.mrniu.truckluck.core.Vehicle
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3

private val shared = Entity.CloneOptions(recursive = true, shouldShareMaterialInstance = true)
private val axleAxis = Vector3(1f, 0f, 0f)
private val upAxis = Vector3(0f, 1f, 0f)

/** 模型原点在前保险杠下方。车轮以车轴为局部原点，半径取轴心离地高度。 */
private class VehicleModel(root: Entity, val model: Entity, beams: Entity) {
    private val transform = TransformComponent()
    private val body = Entity().apply {
        components.set(transform)
        addChild(model)
        root.addChild(this)
    }
    private val lights = checkNotNull(beams.clone(shared)).apply {
        enabled = false
        body.addChild(this)
    }
    private val left = checkNotNull(model.findEntity("BlinkL"))
    private val right = checkNotNull(model.findEntity("BlinkR"))
    private val wheels = (0..2).flatMap { axle ->
        listOf("L", "R").mapNotNull { side ->
            model.findEntity("Wheel$axle$side")?.components?.get(TransformComponent::class.java)
        }
    }
    private val radius = wheels.first().position.y
    private var yaw = 0f
    private var lastBlink = -2
    private var visible = true
    private var lit = false
    private var lastX = Float.NaN
    private var lastZ = Float.NaN

    fun position(x: Float, z: Float, blink: Int, angle: Float, headlights: Boolean) {
        if (!visible) {
            body.enabled = true
            visible = true
        }
        if (lastX != x || lastZ != z) {
            transform.position = Vector3(x, 0f, z)
            lastX = x
        }
        if (headlights != lit) {
            lights.enabled = headlights
            lit = headlights
        }
        if (angle != yaw) {
            transform.quaternion = Quat(upAxis, angle)
            yaw = angle
        }
        if (lastBlink != blink) {
            left.enabled = blink < 0
            right.enabled = blink > 0
            lastBlink = blink
        }
        if (lastZ != z) {
            val spin = Quat(axleAxis, z / radius)
            wheels.forEach { it.quaternion = spin }
            lastZ = z
        }
    }

    fun hide() {
        if (visible) {
            body.enabled = false
            visible = false
        }
    }
}

/** 同车型只加载一次，按实际出现过的最大并发量复用克隆，整棵树交给 Highway.root 释放。 */
internal class Fleet(private val root: Entity) {
    private val beams = Entity().apply {
        enabled = false
        root.addChild(this)
    }
    private val pools = Vehicle.entries.associateWith { mutableListOf<VehicleModel>() }
    private val count = IntArray(Vehicle.entries.size)

    suspend fun load(directory: String) {
        val beam = Entity.loadSuspend("asset://models/beam.glb")
        for (side in listOf(-1, 1)) {
            val lamp = Entity().apply {
                components.set(TransformComponent().setPosition(Vector3(side * .84f, 0f, 0f)))
            }
            lamp.addChild(if (side < 0) beam else checkNotNull(beam.clone(shared)))
            beams.addChild(lamp)
        }
        for ((kind, pool) in pools) {
            val asset = Entity.loadSuspend("${directory}${kind.name.lowercase()}.glb")
            pool.add(VehicleModel(root, asset, beams).also { it.hide() })
        }
    }

    fun place(kind: Vehicle, x: Float, z: Float, blink: Int, angle: Float, headlights: Boolean) {
        val index = count[kind.ordinal]++
        val pool = pools.getValue(kind)
        if (pool.size == index) {
            pool.add(VehicleModel(root, checkNotNull(pool.first().model.clone(shared)), beams))
        }
        pool[index].position(x, z, blink, angle, headlights)
    }

    fun endFrame() {
        for ((kind, pool) in pools) {
            for (i in count[kind.ordinal] until pool.size) pool[i].hide()
        }
        count.fill(0)
    }
}
