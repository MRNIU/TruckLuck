// Copyright The TruckLuck Contributors

package com.mrniu.truckluck.content.scene

import com.mrniu.truckluck.core.Outcome
import com.mrniu.truckluck.core.Phase
import com.mrniu.truckluck.core.Road
import com.mrniu.truckluck.core.Round
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.PhysicsVelocityComponent
import com.pico.spatial.core.ecs.PhysicsWorldComponent
import com.pico.spatial.core.ecs.RigidBodyComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.simulation.CollisionFilter
import com.pico.spatial.core.ecs.simulation.CollisionInfoDetailLevel
import com.pico.spatial.core.ecs.simulation.CollisionResponseMode
import com.pico.spatial.core.ecs.simulation.RigidBodyMode
import com.pico.spatial.core.ecs.simulation.SimulationClock
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Vector3

/** 仅在撞击时生成一次。碰撞体和地面共享路面局部坐标，不向 Round 写入物理结果。 */
internal class ImpactDebris(private val root: Entity, private val landscape: Entity) {
    // 物理世界相对舞台静止。仅渲染副本跟随公路平移，避免视点运动改变碰撞速度。
    private val visuals = Entity().apply { landscape.addChild(this) }
    private val pieces = mutableListOf<Pair<TransformComponent, TransformComponent>>()
    private var burst: Entity? = null

    fun update(round: Round) {
        if (round.phase != Phase.AIRBORNE || round.options.gentle) {
            if (burst != null) {
                burst?.destroy()
                burst = null
                visuals.getChildren().forEach { it.destroy() }
                pieces.clear()
            }
            return
        }
        if (burst != null) {
            for ((body, model) in pieces) {
                model.position = body.position
                model.quaternion = body.quaternion
            }
            return
        }
        val world = Entity()
        val gravity = if (round.options.road == Road.MOON) -1.62f else -9.81f
        root.addChild(world)
        world.components.set(
            PhysicsWorldComponent(gravity = Vector3(0f, gravity, 0f), simulationClock = SimulationClock(.01f, .1f)),
        )
        burst = world

        val size = Vector3(.095f, .045f, .065f)
        val mesh = MeshResource.createBox(size)
        val fragment = ShapeResource.createBox(size)
        val floor = ShapeResource.createBox(Vector3(18f, .24f, 12f))
        val surface = PhysicsMaterialResource(.52f, .38f, .54f)
        val enamel = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
            setBaseColor(Color4(1f, .39f, .025f, 1f))
            setEmissiveColor(Color4(.78f, .17f, .008f, 1f))
        }
        fun collider(shape: ShapeResource) = CollisionComponent(
            listOf(shape), surface, CollisionResponseMode.COLLIDER_FULL,
            CollisionFilter.COLLISION_FILTER_DEFAULT, CollisionInfoDetailLevel.BRIEF,
        )
        try {
            val ground = Entity()
            ground.components.set(TransformComponent().setPosition(Vector3(0f, -.12f, 0f)))
            world.addChild(ground)
            ground.components.set(collider(floor))
            val lane = if (round.outcome == Outcome.WON) round.rivalLane else round.playerLane
            val speed = (round.wave.speed / 14f).coerceIn(.75f, 1.55f)
            repeat(10) { i ->
                val side = if (i % 2 == 0) -1f else 1f
                val row = i / 2
                val piece = Entity()
                val x = lane * LANE_WIDTH + side * (.12f + row * .135f)
                val position = Vector3(x, .74f, CONTACT_Z + .14f)
                val model = ModelEntity(mesh, enamel)
                visuals.addChild(model)
                val pose = model.components[TransformComponent::class.java]!!
                pose.position = position
                val transform = piece.components[TransformComponent::class.java]!!
                transform.position = position
                pieces.add(transform to pose)
                world.addChild(piece)
                piece.components.set(collider(fragment))
                piece.components.set(RigidBodyComponent())
                piece.components[RigidBodyComponent::class.java]!!.apply {
                    rigidBodyMode = RigidBodyMode.DYNAMIC
                    isAffectedByGravity = true
                }
                piece.components.set(PhysicsVelocityComponent())
                piece.components[PhysicsVelocityComponent::class.java]!!.apply {
                    linearVelocity = Vector3(side * (.7f + row * .58f) * speed, 2.75f - row * .8f, .9f + i % 3)
                    angularVelocity = Vector3(7f + row, side * 12f, 3f + i)
                }
            }
        } finally {
            mesh.close()
            enamel.close()
            fragment.close()
            floor.close()
            surface.close()
        }
    }
}
