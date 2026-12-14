// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.scene

import com.mrniu.truckluck.core.ArtStyle
import com.mrniu.truckluck.core.Phase
import com.mrniu.truckluck.core.Rider
import com.mrniu.truckluck.core.Road
import com.mrniu.truckluck.core.Round
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3

/** 同一个道路坐标系管理车流和对手，头显姿态和路牌不继承场景平移。 */
internal class Highway {
    private val world = TransformComponent()
    val root = Entity()
    private val landscape = Entity().apply {
        components.set(world)
        root.addChild(this)
    }
    private val sun = Entity().apply {
        components.set(TransformComponent().setQuaternion(EulerAngles(-42f, -28f, 0f).toQuat()))
        components.set(DirectionalLightComponent(Color4(1f, .96f, .91f, 1f), 2300f, false))
        enabled = false
        root.addChild(this)
    }
    private val debris = ImpactDebris(root, landscape)
    private lateinit var fleet: Fleet
    private var fleetRoot: Entity? = null
    private var scene: Entity? = null
    private var person: Entity? = null
    private var style: ArtStyle? = null
    private val pose = TransformComponent()
    private val actor = Entity().apply {
        components.set(pose)
        landscape.addChild(this)
    }
    private val sparkPose = TransformComponent()
    private val sparks = Entity().apply {
        components.set(sparkPose)
        enabled = false
        landscape.addChild(this)
    }
    private var shownRoad: Road? = null
    private var shownRider: Rider? = null
    private var actorVisible = false
    private var lastView: FirstPersonView? = null
    private var lastPeer: FirstPersonView? = null
    private var bursting = false

    suspend fun load() {
        sparks.addChild(Entity.loadSuspend("asset://models/impact.glb"))
    }

    // 仅保留当前画风的一支车队、一条路和一个角色。车流中不临时加载下一波车型。
    private suspend fun prepare(art: ArtStyle, road: Road, rider: Rider?) {
        val directory = if (art == ArtStyle.ANIME) "asset://models/" else "asset://models/real/"
        // 完成所有挂起加载后再切换，避免预览短暂丢车或混合两种画风。
        val changing = style != art
        val group = if (changing) Entity() else null
        var nextRoad: Entity? = null
        var nextRider: Entity? = null
        val replacement = group?.let { Fleet(it) }
        try {
            replacement?.load(directory)
            if (changing || shownRoad != road) {
                nextRoad = Entity.loadSuspend("${directory}${road.name.lowercase()}.glb")
            }
            if (rider != null && (changing || shownRider != rider)) {
                nextRider = Entity.loadSuspend("${directory}${rider.name.lowercase()}.glb")
            }
        } catch (failure: Throwable) {
            group?.destroy()
            nextRoad?.destroy()
            nextRider?.destroy()
            throw failure
        }
        if (group != null && replacement != null) {
            fleetRoot?.destroy()
            landscape.addChild(group)
            fleetRoot = group
            fleet = replacement
            sun.enabled = art == ArtStyle.REALISTIC
            style = art
        }
        if (nextRoad != null) {
            sun.components[DirectionalLightComponent::class.java]!!.intensity = when (road) {
                Road.MOON, Road.AURORA, Road.NIGHT, Road.TUNNEL -> 1150f
                Road.SHANGHAI -> 1550f
                else -> 2750f
            }
            scene?.destroy()
            landscape.addChild(nextRoad)
            scene = nextRoad
            shownRoad = road
        }
        if (changing || nextRider != null) {
            person?.destroy()
            if (nextRider != null) actor.addChild(nextRider)
            person = nextRider
            shownRider = rider
        }
        actorVisible = rider != null
        actor.enabled = actorVisible
    }

    suspend fun render(round: Round, preview: Boolean, rival: Rider?) {
        val road = round.options.road
        val rider = if (preview) round.options.rider else rival
        if (style != round.options.style || shownRoad != road || (rider != null && shownRider != rider) ||
            actorVisible != (rider != null)
        ) prepare(round.options.style, road, rider)
        val view = firstPersonView(round)
        val changedLane = view.x != lastView?.x
        if (view != lastView) {
            world.position = Vector3(-view.x, -view.height, -view.back)
            lastView = view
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
        debris.update(round)
        val impact = impactView(round)
        if (bursting != (impact != null)) {
            bursting = impact != null
            sparks.enabled = bursting
        }
        if (impact != null) {
            sparkPose.position = Vector3(impact.x, impact.height, CONTACT_Z + 0.12f)
            sparkPose.scaleVector = Vector3(impact.scale)
        }
        val headlights = road == Road.NIGHT || road == Road.TUNNEL || road == Road.MOON || road == Road.AURORA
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
