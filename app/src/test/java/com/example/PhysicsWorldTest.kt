package com.example

import com.example.game.Levels
import com.example.game.TileRole
import com.example.game.math.Vec3
import com.example.game.physics.PhysicsEvent
import com.example.game.physics.PhysicsWorld
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhysicsWorldTest {

    @Test
    fun allSixLevelsStandStableBeforeLaunch() {
        val world = PhysicsWorld()
        for (level in Levels.all) {
            world.loadLevel(level)
            val initialTargets = world.remainingTargets()
            val initialSafe = world.aliveSafeCount()
            repeat(120) {
                world.step(1f / 60f)
            }
            assertEquals("Level ${level.number} targets fell before launch", initialTargets, world.remainingTargets())
            assertEquals("Level ${level.number} safe AI disturbed before launch", initialSafe, world.aliveSafeCount())
        }
    }

    @Test
    fun focusOrbHitsAndKnocksDownSocialTower() {
        val world = PhysicsWorld()
        world.loadLevel(Levels.get(1))
        val initialTargets = world.remainingTargets()

        world.launchOrb(Vec3(0f, 5.2f, -15.5f), isBonusExplosive = false)
        var hadCollision = false
        repeat(180) {
            val events = world.step(1f / 60f)
            if (events.any { it is PhysicsEvent.Collision }) {
                hadCollision = true
            }
        }
        assertTrue("Focus Orb must collide with Level 1 tower", hadCollision)
        assertTrue("Focus Orb should wake or knock down tiles", world.tiles.any { !it.isSleeping || it.isKnockedOff })
        assertTrue("Target count stays valid", world.remainingTargets() <= initialTargets)
    }

    @Test
    fun bonusExplosiveOrbTriggersExplosionOnBossStage() {
        val world = PhysicsWorld()
        world.loadLevel(Levels.get(6))
        val hasSafe = world.currentLevel.tiles.any { it.role == TileRole.SAFE }
        assertTrue("Boss stage should include Safe AI tiles", hasSafe)

        world.launchOrb(Vec3(0f, 5.4f, -15.8f), isBonusExplosive = true)
        var exploded = false
        repeat(180) {
            val events = world.step(1f / 60f)
            if (events.any { it is PhysicsEvent.Explosion }) {
                exploded = true
            }
        }
        assertTrue("Bonus Explosive Orb must detonate on impact", exploded)
    }
}
