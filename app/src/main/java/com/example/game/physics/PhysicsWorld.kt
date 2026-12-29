package com.example.game.physics

import com.example.game.AppId
import com.example.game.BarrierSpec
import com.example.game.LevelDef
import com.example.game.Levels
import com.example.game.TileRole
import com.example.game.math.Quat
import com.example.game.math.Vec3
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

enum class BodyKind {
    TILE,
    ORB,
}

class RigidBody(
    val id: Int,
    val kind: BodyKind,
    val position: Vec3,
    val orientation: Quat,
    val halfExtents: Vec3, // for ORB, x = radius
    val mass: Float,
    val restitution: Float,
    val friction: Float,
    val appId: AppId? = null,
    val role: TileRole = TileRole.TARGET,
    val isBonusExplosive: Boolean = false,
) {
    val invMass: Float = if (mass > 0f) 1f / mass else 0f
    val velocity = Vec3()
    val angularVelocity = Vec3()
    val localInvInertia: Vec3 = computeInvInertia(kind, halfExtents, mass)

    var isSleeping: Boolean = false
    var isKnockedOff: Boolean = false
    var isDetonated: Boolean = false
    var isSafeDisturbed: Boolean = false
    var sleepTimer: Float = 0f
    var spawnY: Float = position.y

    val radius: Float get() = halfExtents.x

    fun invInertiaWorldTimes(v: Vec3): Vec3 {
        val local = orientation.rotateInv(v)
        local.x *= localInvInertia.x
        local.y *= localInvInertia.y
        local.z *= localInvInertia.z
        return orientation.rotate(local)
    }

    fun wake() {
        isSleeping = false
        sleepTimer = 0f
    }

    companion object {
        private fun computeInvInertia(kind: BodyKind, h: Vec3, mass: Float): Vec3 {
            if (mass <= 0f) return Vec3()
            return if (kind == BodyKind.ORB) {
                val r = h.x
                val i = 0.4f * mass * r * r
                Vec3(1f / i, 1f / i, 1f / i)
            } else {
                val wx = h.x * 2f; val wy = h.y * 2f; val wz = h.z * 2f
                val ix = mass * (wy * wy + wz * wz) / 12f
                val iy = mass * (wx * wx + wz * wz) / 12f
                val iz = mass * (wx * wx + wy * wy) / 12f
                Vec3(1f / ix, 1f / iy, 1f / iz)
            }
        }
    }
}

class ActiveBarrier(
    val spec: BarrierSpec,
    val centerX: Float,
    val centerZ: Float,
) {
    var angle: Float = spec.startAngleRad
    val position = Vec3(spec.x, spec.y, spec.z)
    val orientation = Quat()
    val halfExtents = Vec3(spec.halfWidth, spec.halfHeight, spec.halfDepth)

    fun update(dt: Float) {
        angle += spec.speedRadPerSec * dt
        if (spec.orbitRadius > 0.01f) {
            position.set(
                centerX + cos(angle) * spec.orbitRadius,
                spec.y,
                centerZ + sin(angle) * spec.orbitRadius,
            )
            orientation.set(0f, sin(-angle * 0.5f), 0f, cos(-angle * 0.5f))
        } else {
            position.set(spec.x, spec.y, spec.z)
            if (spec.spinSelf) {
                val h = angle * 0.5f
                orientation.set(0f, sin(h), 0f, cos(h))
            }
        }
    }
}

sealed interface PhysicsEvent {
    data class Collision(val point: Vec3, val intensity: Float, val isOrbHit: Boolean) : PhysicsEvent
    data class TileKnockedOff(val body: RigidBody) : PhysicsEvent
    data class SafeDisturbed(val body: RigidBody) : PhysicsEvent
    data class Explosion(val point: Vec3) : PhysicsEvent
}

class PhysicsWorld {
    var currentLevel: LevelDef = Levels.all.first()
        private set

    val tiles = mutableListOf<RigidBody>()
    val barriers = mutableListOf<ActiveBarrier>()
    var activeOrb: RigidBody? = null
        private set
    val orbsHistory = mutableListOf<RigidBody>()

    var stageRotationRad: Float = 0f
        private set
    var stageTopY: Float = 0f
        private set
    var stageRadius: Float = 3.65f
        private set
    val stageCenterZ: Float = Levels.STAGE_CENTER_Z

    var timeScale: Float = 1.0f
        private set
    private var hitStopTimer: Float = 0f
    private var recentKnockOffBurst: Int = 0
    private var burstWindowTimer: Float = 0f

    private var accumulator: Float = 0f
    private var nextOrbId: Int = 1000
    private val pendingEvents = mutableListOf<PhysicsEvent>()

    private val rotMatA = FloatArray(9)
    private val rotMatB = FloatArray(9)

    companion object {
        const val GRAVITY_Y = -17.5f
        const val FIXED_DT = 1f / 120f
        val LAUNCH_POS = Vec3(0f, 0.74f, 5.15f)
        const val ORB_RADIUS = 0.34f
        const val KNOCK_OFF_Y = -1.65f
    }

    fun loadLevel(level: LevelDef) {
        currentLevel = level
        tiles.clear()
        barriers.clear()
        orbsHistory.clear()
        activeOrb = null
        pendingEvents.clear()
        stageRotationRad = 0f
        stageTopY = level.stageTopY
        stageRadius = level.stageRadius
        timeScale = 1.0f
        hitStopTimer = 0f
        recentKnockOffBurst = 0
        burstWindowTimer = 0f
        accumulator = 0f

        for (spec in level.tiles) {
            val yawRad = Math.toRadians(spec.yawDeg.toDouble()).toFloat()
            val body = RigidBody(
                id = spec.id,
                kind = BodyKind.TILE,
                position = Vec3(spec.x, spec.y, spec.z),
                orientation = Quat.fromYaw(yawRad),
                halfExtents = Vec3(spec.halfWidth, spec.halfHeight, spec.halfDepth),
                mass = spec.mass,
                restitution = 0.24f,
                friction = 0.56f,
                appId = spec.appId,
                role = spec.role,
            )
            body.isSleeping = true
            tiles.add(body)
        }

        for (b in level.barriers) {
            val ab = ActiveBarrier(b, centerX = 0f, centerZ = stageCenterZ)
            ab.update(0f)
            barriers.add(ab)
        }
    }

    fun launchOrb(velocity: Vec3, isBonusExplosive: Boolean): RigidBody {
        val orb = RigidBody(
            id = nextOrbId++,
            kind = BodyKind.ORB,
            position = LAUNCH_POS.copyOf(),
            orientation = Quat(),
            halfExtents = Vec3(ORB_RADIUS, ORB_RADIUS, ORB_RADIUS),
            mass = if (isBonusExplosive) 4.2f else 3.4f,
            restitution = 0.42f,
            friction = 0.30f,
            isBonusExplosive = isBonusExplosive,
        )
        orb.velocity.set(velocity)
        // Subtle forward top-spin for authentic feel
        orb.angularVelocity.set(-velocity.length() * 0.45f, 0f, velocity.x * 0.3f)
        activeOrb = orb
        orbsHistory.add(orb)
        if (orbsHistory.size > 4) {
            orbsHistory.removeAt(0)
        }
        return orb
    }

    fun computeTrajectoryPoints(velocity: Vec3, count: Int = 18, stepSec: Float = 0.052f): List<Vec3> {
        val pts = ArrayList<Vec3>(count)
        for (i in 1..count) {
            val t = i * stepSec
            pts.add(
                Vec3(
                    LAUNCH_POS.x + velocity.x * t,
                    LAUNCH_POS.y + velocity.y * t + 0.5f * GRAVITY_Y * t * t,
                    LAUNCH_POS.z + velocity.z * t,
                )
            )
        }
        return pts
    }

    fun step(frameDt: Float): List<PhysicsEvent> {
        val clamped = frameDt.coerceIn(0f, 0.05f)
        if (hitStopTimer > 0f) {
            hitStopTimer -= clamped
            timeScale = 0.28f
        } else {
            timeScale = min(1.0f, timeScale + clamped * 3.8f)
        }
        if (burstWindowTimer > 0f) {
            burstWindowTimer -= clamped
            if (burstWindowTimer <= 0f) recentKnockOffBurst = 0
        }

        accumulator += clamped * timeScale
        var substeps = 0
        while (accumulator >= FIXED_DT && substeps < 8) {
            fixedStep(FIXED_DT)
            accumulator -= FIXED_DT
            substeps++
        }

        if (pendingEvents.isEmpty()) return emptyList()
        val out = pendingEvents.toList()
        pendingEvents.clear()
        return out
    }

    private fun fixedStep(dt: Float) {
        // 1. Rotate stage on Level 6
        val stageSpeed = currentLevel.stageRotateSpeedRadPerSec
        if (abs(stageSpeed) > 1e-4f) {
            val dAngle = stageSpeed * dt
            stageRotationRad += dAngle
            val cosA = cos(dAngle)
            val sinA = sin(dAngle)
            val rotQ = Quat.fromYaw(dAngle)
            for (tile in tiles) {
                if (tile.isKnockedOff) continue
                // Sleeping tiles ride smoothly on the rotating pedestal
                if (tile.isSleeping) {
                    val rx = tile.position.x
                    val rz = tile.position.z - stageCenterZ
                    tile.position.x = rx * cosA + rz * sinA
                    tile.position.z = stageCenterZ - rx * sinA + rz * cosA
                    val nextQ = rotQ * tile.orientation
                    tile.orientation.set(nextQ.x, nextQ.y, nextQ.z, nextQ.w).normalize()
                }
            }
        }

        // 2. Update rotating barriers (Level 4)
        for (barrier in barriers) {
            barrier.update(dt)
        }

        // 3. Integrate velocities & positions
        for (orb in orbsHistory) {
            if (orb.position.y < -8f) continue
            orb.velocity.y += GRAVITY_Y * dt
            orb.velocity.x *= 0.9992f
            orb.velocity.z *= 0.9992f
            orb.position.addScaled(orb.velocity, dt)
            orb.orientation.integrate(orb.angularVelocity, dt)
        }

        for (tile in tiles) {
            if (tile.isKnockedOff || tile.isSleeping) continue
            tile.velocity.y += GRAVITY_Y * dt
            tile.velocity.x *= 0.996f
            tile.velocity.y *= 0.998f
            tile.velocity.z *= 0.996f
            tile.angularVelocity.x *= 0.985f
            tile.angularVelocity.y *= 0.985f
            tile.angularVelocity.z *= 0.985f
            tile.position.addScaled(tile.velocity, dt)
            tile.orientation.integrate(tile.angularVelocity, dt)
        }

        // 4. Resolve collisions (2 solver iterations for solid stacks)
        repeat(2) {
            // Orbs vs Stage
            for (orb in orbsHistory) {
                if (orb.position.y < -8f) continue
                resolveSphereStage(orb)
            }
            // Orbs vs Barriers
            for (orb in orbsHistory) {
                if (orb.position.y < -8f) continue
                for (barrier in barriers) {
                    resolveSphereStaticBox(orb, barrier.position, barrier.orientation, barrier.halfExtents)
                }
            }
            // Orbs vs Tiles
            for (orb in orbsHistory) {
                if (orb.position.y < -8f) continue
                for (tile in tiles) {
                    if (tile.isKnockedOff) continue
                    resolveSphereBox(orb, tile)
                }
            }
            // Tiles vs Stage
            for (tile in tiles) {
                if (tile.isKnockedOff || tile.isSleeping) continue
                resolveBoxStage(tile, dt)
            }
            // Tiles vs Tiles
            val count = tiles.size
            for (i in 0 until count) {
                val a = tiles[i]
                if (a.isKnockedOff) continue
                for (j in i + 1 until count) {
                    val b = tiles[j]
                    if (b.isKnockedOff) continue
                    if (a.isSleeping && b.isSleeping) continue
                    resolveBoxBox(a, b)
                }
            }
        }

        // 5. Check knock-offs, Safe disturbances, and sleeping
        for (tile in tiles) {
            if (tile.isKnockedOff) continue

            // Check if a SAFE tile got knocked down or pushed off
            if (tile.role == TileRole.SAFE && !tile.isSafeDisturbed) {
                val up = tile.orientation.rotate(Vec3(0f, 1f, 0f))
                val dx = tile.position.x
                val dz = tile.position.z - stageCenterZ
                val dist = sqrt(dx * dx + dz * dz)
                if (up.y < 0.45f || tile.position.y < KNOCK_OFF_Y || dist > stageRadius + 0.35f) {
                    tile.isSafeDisturbed = true
                    pendingEvents.add(PhysicsEvent.SafeDisturbed(tile))
                }
            }

            // Stage knock-off detection
            val dx = tile.position.x
            val dz = tile.position.z - stageCenterZ
            val dist = sqrt(dx * dx + dz * dz)
            if (tile.position.y < KNOCK_OFF_Y || (dist > stageRadius + 1.35f && tile.position.y < stageTopY + 0.4f)) {
                tile.isKnockedOff = true
                recentKnockOffBurst++
                burstWindowTimer = 0.65f
                if (recentKnockOffBurst >= 3) {
                    hitStopTimer = 0.14f
                }
                pendingEvents.add(PhysicsEvent.TileKnockedOff(tile))
                continue
            }

            // Wake neighbors if a tile dropped below its original height significantly
            if (!tile.isSleeping && tile.velocity.lengthSq() > 0.25f) {
                wakeSupportedAbove(tile)
            }

            // Sleep check for calm settled tiles
            if (!tile.isSleeping) {
                val linSq = tile.velocity.lengthSq()
                val angSq = tile.angularVelocity.lengthSq()
                if (linSq < 0.018f && angSq < 0.03f && tile.position.y > stageTopY) {
                    tile.sleepTimer += dt
                    if (tile.sleepTimer > 0.55f) {
                        tile.velocity.set(0f, 0f, 0f)
                        tile.angularVelocity.set(0f, 0f, 0f)
                        tile.isSleeping = true
                    }
                } else {
                    tile.sleepTimer = 0f
                }
            }
        }
    }

    private fun wakeSupportedAbove(moved: RigidBody) {
        for (other in tiles) {
            if (!other.isSleeping || other.isKnockedOff || other.id == moved.id) continue
            val dx = abs(other.position.x - moved.position.x)
            val dz = abs(other.position.z - moved.position.z)
            val dy = other.position.y - moved.position.y
            if (dy > 0.1f && dy < 2.2f && dx < 1.35f && dz < 0.9f) {
                other.wake()
            }
        }
    }

    fun hasSettled(): Boolean {
        val orb = activeOrb ?: return true
        val orbMoving = orb.position.y > -2.5f && orb.velocity.lengthSq() > 0.28f
        if (orbMoving) return false
        for (tile in tiles) {
            if (tile.isKnockedOff || tile.isSleeping) continue
            if (tile.velocity.lengthSq() > 0.18f || tile.angularVelocity.lengthSq() > 0.28f) {
                return false
            }
        }
        return true
    }

    fun remainingTargets(): Int = tiles.count {
        !it.isKnockedOff && (it.role == TileRole.TARGET || it.role == TileRole.BONUS_X2)
    }

    fun totalTargets(): Int = tiles.count {
        it.role == TileRole.TARGET || it.role == TileRole.BONUS_X2
    }

    fun aliveSafeCount(): Int = tiles.count {
        it.role == TileRole.SAFE && !it.isKnockedOff && !it.isSafeDisturbed
    }

    private fun triggerExplosion(origin: Vec3) {
        pendingEvents.add(PhysicsEvent.Explosion(origin.copyOf()))
        hitStopTimer = 0.22f
        val blastRadius = 3.6f
        for (tile in tiles) {
            if (tile.isKnockedOff) continue
            val diff = tile.position - origin
            val dist = diff.length()
            if (dist < blastRadius) {
                tile.wake()
                val dir = if (dist > 1e-4f) diff * (1f / dist) else Vec3(0f, 1f, 0f)
                // Gentle safety attenuation for SAFE AI tiles so player is rewarded for smart aim
                val roleScale = if (tile.role == TileRole.SAFE) 0.45f else 1.0f
                val falloff = (1f - dist / blastRadius).coerceIn(0.15f, 1f) * roleScale
                tile.velocity.x += dir.x * 11.5f * falloff
                tile.velocity.y += (dir.y * 6.5f + 5.8f) * falloff
                tile.velocity.z += dir.z * 11.5f * falloff
                tile.angularVelocity.x += (sin(tile.id * 1.7f) * 6.5f) * falloff
                tile.angularVelocity.y += (cos(tile.id * 2.3f) * 5.0f) * falloff
                tile.angularVelocity.z += (sin(tile.id * 3.1f) * 6.0f) * falloff
            }
        }
    }

    private fun resolveSphereStage(orb: RigidBody) {
        val dx = orb.position.x
        val dz = orb.position.z - stageCenterZ
        val distXZ = sqrt(dx * dx + dz * dz)
        if (distXZ <= stageRadius + orb.radius * 0.25f && orb.position.y - orb.radius < stageTopY && orb.position.y > stageTopY - 0.65f) {
            val pen = stageTopY - (orb.position.y - orb.radius)
            orb.position.y += pen
            if (orb.velocity.y < 0f) {
                val impact = -orb.velocity.y
                orb.velocity.y = -orb.velocity.y * orb.restitution
                orb.velocity.x *= 0.90f
                orb.velocity.z *= 0.90f
                if (impact > 2.0f) {
                    pendingEvents.add(PhysicsEvent.Collision(Vec3(orb.position.x, stageTopY, orb.position.z), (impact / 14f).coerceIn(0.15f, 1f), true))
                }
            }
        }
    }

    private fun resolveSphereStaticBox(orb: RigidBody, pos: Vec3, orient: Quat, half: Vec3) {
        val localCenter = orient.rotateInv(orb.position - pos)
        val clamped = Vec3(
            localCenter.x.coerceIn(-half.x, half.x),
            localCenter.y.coerceIn(-half.y, half.y),
            localCenter.z.coerceIn(-half.z, half.z),
        )
        val diff = localCenter - clamped
        val distSq = diff.lengthSq()
        val r = orb.radius
        if (distSq >= r * r) return
        val dist = sqrt(distSq)
        val localNormal = if (dist > 1e-5f) diff * (1f / dist) else Vec3(0f, 0f, 1f)
        val pen = r - dist
        val normal = orient.rotate(localNormal)
        orb.position.addScaled(normal, pen)
        val vn = orb.velocity.dot(normal)
        if (vn < 0f) {
            orb.velocity.addScaled(normal, -(1f + 0.65f) * vn)
            val contact = pos + orient.rotate(clamped)
            pendingEvents.add(PhysicsEvent.Collision(contact, (abs(vn) / 14f).coerceIn(0.25f, 1f), true))
        }
    }

    private fun resolveSphereBox(orb: RigidBody, box: RigidBody) {
        val localCenter = box.orientation.rotateInv(orb.position - box.position)
        val h = box.halfExtents
        val clamped = Vec3(
            localCenter.x.coerceIn(-h.x, h.x),
            localCenter.y.coerceIn(-h.y, h.y),
            localCenter.z.coerceIn(-h.z, h.z),
        )
        val diff = localCenter - clamped
        val distSq = diff.lengthSq()
        val r = orb.radius
        if (distSq >= r * r) return

        val dist = sqrt(distSq)
        val localNormal = if (dist > 1e-5f) {
            diff * (1f / dist)
        } else {
            val dx = h.x - abs(localCenter.x)
            val dy = h.y - abs(localCenter.y)
            val dz = h.z - abs(localCenter.z)
            when {
                dx < dy && dx < dz -> Vec3(if (localCenter.x >= 0f) 1f else -1f, 0f, 0f)
                dy < dz -> Vec3(0f, if (localCenter.y >= 0f) 1f else -1f, 0f)
                else -> Vec3(0f, 0f, if (localCenter.z >= 0f) 1f else -1f)
            }
        }
        val pen = r - dist
        val normal = box.orientation.rotate(localNormal).normalized() // Points from box to orb
        val contact = box.position + box.orientation.rotate(clamped)

        box.wake()
        wakeSupportedAbove(box)

        // Positional separation
        val totalInv = orb.invMass + box.invMass
        orb.position.addScaled(normal, pen * (orb.invMass / totalInv))
        box.position.addScaled(normal, -pen * (box.invMass / totalInv))

        val rOrb = contact - orb.position
        val rBox = contact - box.position
        val vOrb = orb.velocity + orb.angularVelocity.cross(rOrb)
        val vBox = box.velocity + box.angularVelocity.cross(rBox)
        val relVel = vOrb - vBox
        val vn = relVel.dot(normal)
        if (vn < 0f) {
            val e = max(orb.restitution, box.restitution)
            val rOrbXn = rOrb.cross(normal)
            val rBoxXn = rBox.cross(normal)
            val angTerm =
                orb.invInertiaWorldTimes(rOrbXn).cross(rOrb).dot(normal) +
                box.invInertiaWorldTimes(rBoxXn).cross(rBox).dot(normal)
            val j = -(1f + e) * vn / (totalInv + angTerm)
            val impulse = normal * j
            orb.velocity.addScaled(impulse, orb.invMass)
            orb.angularVelocity.addScaled(orb.invInertiaWorldTimes(rOrb.cross(impulse)), 1f)
            box.velocity.addScaled(impulse, -box.invMass)
            box.angularVelocity.addScaled(box.invInertiaWorldTimes(rBox.cross(impulse)), -1f)

            // Slight extra horizontal knockback juice for satisfying app smashes!
            box.velocity.x -= normal.x * 1.1f * box.invMass
            box.velocity.z -= normal.z * 1.1f * box.invMass

            val intensity = (abs(vn) / 14f).coerceIn(0.22f, 1.0f)
            pendingEvents.add(PhysicsEvent.Collision(contact, intensity, true))

            if (orb.isBonusExplosive && !orb.isDetonated) {
                orb.isDetonated = true
                triggerExplosion(contact)
            }
        }
    }

    private fun resolveBoxStage(box: RigidBody, dt: Float) {
        val h = box.halfExtents
        var deepestY = Float.MAX_VALUE
        var contacts = 0
        val avgContact = Vec3()
        val normal = Vec3(0f, 1f, 0f)

        for (sx in -1..1 step 2) {
            for (sy in -1..1 step 2) {
                for (sz in -1..1 step 2) {
                    val corner = box.position + box.orientation.rotate(Vec3(sx * h.x, sy * h.y, sz * h.z))
                    val dx = corner.x
                    val dz = corner.z - stageCenterZ
                    val dist = sqrt(dx * dx + dz * dz)
                    if (dist <= stageRadius + 0.04f && corner.y < stageTopY && corner.y > stageTopY - 0.85f) {
                        avgContact.x += corner.x
                        avgContact.y += corner.y
                        avgContact.z += corner.z
                        contacts++
                        if (corner.y < deepestY) deepestY = corner.y
                    }
                }
            }
        }
        if (contacts == 0) return
        val invC = 1f / contacts
        avgContact.x *= invC; avgContact.y *= invC; avgContact.z *= invC

        val pen = (stageTopY - deepestY).coerceAtLeast(0f)
        box.position.y += pen * 0.72f

        val r = avgContact - box.position
        val vPoint = box.velocity + box.angularVelocity.cross(r)
        val vn = vPoint.dot(normal)
        if (vn < 0f) {
            val e = if (vn < -1.8f) box.restitution * 0.6f else 0f
            val rXn = r.cross(normal)
            val denom = box.invMass + box.invInertiaWorldTimes(rXn).cross(r).dot(normal)
            val j = -(1f + e) * vn / denom
            val impulse = normal * j
            box.velocity.addScaled(impulse, box.invMass)
            box.angularVelocity.addScaled(box.invInertiaWorldTimes(r.cross(impulse)), 1f)

            // Friction against glossy stage surface
            val tang = Vec3(vPoint.x, 0f, vPoint.z)
            val tLen = tang.length()
            if (tLen > 1e-4f) {
                val tDir = tang * (1f / tLen)
                val rXt = r.cross(tDir)
                val tDenom = box.invMass + box.invInertiaWorldTimes(rXt).cross(r).dot(tDir)
                var jt = -tLen / tDenom
                val maxF = j * box.friction
                jt = jt.coerceIn(-maxF, maxF)
                val fImp = tDir * jt
                box.velocity.addScaled(fImp, box.invMass)
                box.angularVelocity.addScaled(box.invInertiaWorldTimes(r.cross(fImp)), 1f)
            }

            if (abs(vn) > 2.4f) {
                pendingEvents.add(PhysicsEvent.Collision(avgContact, (abs(vn) / 13f).coerceIn(0.15f, 0.85f), false))
            }
        }
        // Subtle stage-edge angular damping when resting
        if (contacts >= 3 && box.velocity.lengthSq() < 0.25f) {
            box.angularVelocity.x *= (1f - 5.5f * dt).coerceAtLeast(0f)
            box.angularVelocity.z *= (1f - 5.5f * dt).coerceAtLeast(0f)
        }
    }

    private fun resolveBoxBox(a: RigidBody, b: RigidBody) {
        // Broad-phase sphere test
        val maxA = a.halfExtents.length()
        val maxB = b.halfExtents.length()
        val dVec = b.position - a.position
        if (dVec.lengthSq() > (maxA + maxB) * (maxA + maxB)) return

        a.orientation.toRotationMatrix3(rotMatA)
        b.orientation.toRotationMatrix3(rotMatB)

        val ax = arrayOf(
            Vec3(rotMatA[0], rotMatA[1], rotMatA[2]),
            Vec3(rotMatA[3], rotMatA[4], rotMatA[5]),
            Vec3(rotMatA[6], rotMatA[7], rotMatA[8]),
        )
        val bx = arrayOf(
            Vec3(rotMatB[0], rotMatB[1], rotMatB[2]),
            Vec3(rotMatB[3], rotMatB[4], rotMatB[5]),
            Vec3(rotMatB[6], rotMatB[7], rotMatB[8]),
        )
        val ha = floatArrayOf(a.halfExtents.x, a.halfExtents.y, a.halfExtents.z)
        val hb = floatArrayOf(b.halfExtents.x, b.halfExtents.y, b.halfExtents.z)

        var minOverlap = Float.MAX_VALUE
        var bestAxis = Vec3(0f, 1f, 0f)

        fun testAxis(axis: Vec3, bias: Float): Boolean {
            val len = axis.length()
            if (len < 1e-4f) return true
            val n = axis * (1f / len)
            val ra =
                ha[0] * abs(n.dot(ax[0])) +
                ha[1] * abs(n.dot(ax[1])) +
                ha[2] * abs(n.dot(ax[2]))
            val rb =
                hb[0] * abs(n.dot(bx[0])) +
                hb[1] * abs(n.dot(bx[1])) +
                hb[2] * abs(n.dot(bx[2]))
            val dist = abs(dVec.dot(n))
            val overlap = (ra + rb) - dist
            if (overlap <= 0f) return false
            if (overlap * bias < minOverlap) {
                minOverlap = overlap
                bestAxis = if (dVec.dot(n) >= 0f) n else -n // Points from A to B
            }
            return true
        }

        // Face axes first (slight bias for rock-solid stacking)
        for (i in 0..2) if (!testAxis(ax[i], 0.96f)) return
        for (i in 0..2) if (!testAxis(bx[i], 0.96f)) return
        // Cross-product edge axes
        for (i in 0..2) {
            for (j in 0..2) {
                if (!testAxis(ax[i].cross(bx[j]), 1.05f)) return
            }
        }

        // Wake neighbor if hit with real velocity
        val relCenterV = b.velocity - a.velocity
        if (relCenterV.lengthSq() > 0.45f) {
            a.wake()
            b.wake()
        }

        val slop = 0.008f
        val corrMag = max(minOverlap - slop, 0f) * 0.46f
        val totalInv = a.invMass + b.invMass
        if (!a.isSleeping) a.position.addScaled(bestAxis, -corrMag * (a.invMass / totalInv))
        if (!b.isSleeping) b.position.addScaled(bestAxis, corrMag * (b.invMass / totalInv))

        // Approximate contact point as midpoint shifted toward deeper box
        val contact = (a.position + b.position) * 0.5f

        val ra = contact - a.position
        val rb = contact - b.position
        val va = a.velocity + a.angularVelocity.cross(ra)
        val vb = b.velocity + b.angularVelocity.cross(rb)
        val rv = vb - va
        val vn = rv.dot(bestAxis)
        if (vn >= 0f) return

        val e = if (vn < -1.5f) min(a.restitution, b.restitution) else 0f
        val raXn = ra.cross(bestAxis)
        val rbXn = rb.cross(bestAxis)
        val denom = totalInv +
            a.invInertiaWorldTimes(raXn).cross(ra).dot(bestAxis) +
            b.invInertiaWorldTimes(rbXn).cross(rb).dot(bestAxis)
        val j = -(1f + e) * vn / denom
        val impulse = bestAxis * j

        if (!a.isSleeping) {
            a.velocity.addScaled(impulse, -a.invMass)
            a.angularVelocity.addScaled(a.invInertiaWorldTimes(ra.cross(impulse)), -1f)
        }
        if (!b.isSleeping) {
            b.velocity.addScaled(impulse, b.invMass)
            b.angularVelocity.addScaled(b.invInertiaWorldTimes(rb.cross(impulse)), 1f)
        }

        // Tangential friction
        val tang = rv - bestAxis * vn
        val tLen = tang.length()
        if (tLen > 1e-4f) {
            val tDir = tang * (1f / tLen)
            val raXt = ra.cross(tDir)
            val rbXt = rb.cross(tDir)
            val tDenom = totalInv +
                a.invInertiaWorldTimes(raXt).cross(ra).dot(tDir) +
                b.invInertiaWorldTimes(rbXt).cross(rb).dot(tDir)
            val jt = (-tLen / tDenom).coerceIn(-j * 0.50f, j * 0.50f)
            val fImp = tDir * jt
            if (!a.isSleeping) {
                a.velocity.addScaled(fImp, -a.invMass)
                a.angularVelocity.addScaled(a.invInertiaWorldTimes(ra.cross(fImp)), -1f)
            }
            if (!b.isSleeping) {
                b.velocity.addScaled(fImp, b.invMass)
                b.angularVelocity.addScaled(b.invInertiaWorldTimes(rb.cross(fImp)), 1f)
            }
        }

        if (abs(vn) > 2.2f) {
            pendingEvents.add(PhysicsEvent.Collision(contact, (abs(vn) / 14f).coerceIn(0.14f, 0.85f), false))
        }
    }
}
