// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.scene

import com.mrniu.truckluck.core.Phase
import com.mrniu.truckluck.core.Rider
import com.mrniu.truckluck.core.Road
import com.mrniu.truckluck.core.Round
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3

/** 同一个道路坐标系管理车流和对手，头显姿态和路牌不继承场景平移。 */
internal class Highway {
    private val world = TransformComponent()
    val root = Entity().apply { components.set(world) }
    private val fleet = Fleet(root)
    private val roads = mutableMapOf<Road, Entity>()
    private val riders = mutableMapOf<Rider, Entity>()
    private val pose = TransformComponent()
    private val actor = Entity().apply {
        components.set(pose)
        root.addChild(this)
    }
    private val sparkPose = TransformComponent()
    private val sparks = Entity().apply {
        components.set(sparkPose)
        enabled = false
        root.addChild(this)
    }
    private var shownRoad: Road? = null
    private var shownRider: Rider? = null
    private var lastView: FirstPersonView? = null
    private var lastPeer: FirstPersonView? = null
    private var bursting = false

    suspend fun load() {
        for (road in Road.entries) {
            val scene = Entity.loadSuspend("asset://models/${road.name.lowercase()}.glb")
            scene.enabled = road == Road.NATIONAL
            root.addChild(scene)
            roads[road] = scene
        }
        shownRoad = Road.NATIONAL
        sparks.addChild(Entity.loadSuspend("asset://models/impact.glb"))
        fleet.load()
        for (rider in Rider.entries) {
            val person = Entity.loadSuspend("asset://models/${rider.name.lowercase()}.glb")
            person.enabled = false
            actor.addChild(person)
            riders[rider] = person
        }
    }

    fun render(round: Round, preview: Boolean, rival: Rider?) {
        val view = firstPersonView(round)
        val changedLane = view.x != lastView?.x
        if (view != lastView) {
            world.position = Vector3(-view.x, -view.height, -view.back)
            lastView = view
        }
        val road = round.options.road
        if (shownRoad != road) {
            roads[shownRoad]?.enabled = false
            roads.getValue(road).enabled = true
            shownRoad = road
        }
        val rider = if (preview) round.options.rider else rival
        if (shownRider != rider) {
            riders[shownRider]?.enabled = false
            riders[rider]?.enabled = true
            shownRider = rider
        }
        if (preview || rival == null) lastPeer = null
        when {
            preview -> {
                pose.position = Vector3(0f, 0f, -4.45f)
                pose.quaternion = Quat(Vector3(0f, 1f, 0f), 0.31f)
            }
            rival != null -> {
                val peer = firstPersonView(round, rival = true)
                // 对手与玩家同道时略偏向一侧，保留到来车的视线。
                if (lastPeer == null) pose.quaternion = Quat(Vector3(0f, 1f, 0f), 3.14159f)
                if (lastPeer != peer || changedLane) {
                    val offset = if (round.rivalLane == round.playerLane) 0.93f else 0f
                    pose.position = Vector3(peer.x + offset, peer.height, peer.back - 2.25f)
                    lastPeer = peer
                }
            }
        }
        val impact = impactView(round)
        if (bursting != (impact != null)) {
            bursting = impact != null
            sparks.enabled = bursting
        }
        if (impact != null) {
            sparkPose.position = Vector3(impact.x, impact.height, CONTACT_Z + 0.12f)
            sparkPose.scaleVector = Vector3(impact.scale)
        }
        val headlights = road == Road.NIGHT || road == Road.TUNNEL
        if (!preview) {
            round.forEachCar { car, x, z, blink ->
                val angle = if (round.phase == Phase.READY) 0.36f else 0f
                fleet.place(car.kind, x, z, blink, angle, headlights)
            }
        }
        fleet.endFrame()
    }

    fun destroy() = root.destroy()
}
