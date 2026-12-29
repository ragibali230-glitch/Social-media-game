package com.example.game.render

import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.game.AppId
import com.example.game.AppsData
import com.example.game.CameraAngle
import com.example.game.FloatingToast
import com.example.game.GamePhase
import com.example.game.LevelDef
import com.example.game.Levels
import com.example.game.TileLabelAnchor
import com.example.game.TileRole
import com.example.game.ToastTone
import com.example.game.math.Mat4Utils
import com.example.game.math.Quat
import com.example.game.math.Vec3
import com.example.game.physics.PhysicsEvent
import com.example.game.physics.PhysicsWorld
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class Particle(
    val pos: Vec3,
    val vel: Vec3,
    val color: FloatArray,
    var age: Float = 0f,
    val maxAge: Float = 0.72f,
    val size: Float = 0.09f,
)

class WorldToast(
    val id: Long,
    val text: String,
    val worldPos: Vec3,
    val tone: ToastTone,
    var age: Float = 0f,
    val maxAge: Float = 1.45f,
)

interface GameEngineListener {
    fun onPhysicsEvent(event: PhysicsEvent, world: PhysicsWorld)
    fun onShotSettled(world: PhysicsWorld)
    fun onFrameProjection(toasts: List<FloatingToast>, anchors: List<TileLabelAnchor>)
}

class GameGLRenderer(
    private val world: PhysicsWorld,
    private val listener: GameEngineListener,
) : GLSurfaceView.Renderer {

    private var cycloramaProg = 0
    private var pbrProg = 0
    private var stageProg = 0
    private var shadowProg = 0
    private var glowProg = 0

    private lateinit var tileMesh: MeshData
    private lateinit var sphereMesh: MeshData
    private lateinit var pedestalMesh: MeshData
    private lateinit var unitBoxMesh: MeshData
    private lateinit var flatQuadMesh: MeshData
    private lateinit var screenQuadMesh: MeshData

    private val normalTextures = mutableMapOf<AppId, Int>()
    private val bonusTextures = mutableMapOf<AppId, Int>()
    private var texturesParodyFlag: Boolean? = null

    private val projMat = FloatArray(16)
    private val viewMat = FloatArray(16)
    private val vpMat = FloatArray(16)
    private val modelMat = FloatArray(16)
    private val mvpMat = FloatArray(16)

    private val camPos = Vec3(0f, 3.6f, 10.6f)
    private val camTarget = Vec3(0f, 1.45f, Levels.STAGE_CENTER_Z)
    private val desiredCamPos = Vec3(0f, 3.6f, 10.6f)
    private val desiredCamTarget = Vec3(0f, 1.45f, Levels.STAGE_CENTER_Z)
    private val upVec = Vec3(0f, 1f, 0f)

    private var aspect = 0.56f
    private var lastFrameNs = 0L
    private var elapsedSec = 0f
    private var shakeIntensity = 0f
    private var settleTimer = 0f
    private var flightElapsed = 0f
    private var lastProjectionMs = 0L

    private val particles = ArrayList<Particle>(120)
    private val worldToasts = ArrayList<WorldToast>(12)
    private var nextToastId = 1L

    @Volatile var phase: GamePhase = GamePhase.START_MENU
    @Volatile var cameraAngle: CameraAngle = CameraAngle.CLASSIC
    @Volatile var parodyMode: Boolean = false
    @Volatile var isDragging: Boolean = false
    @Volatile var bonusOrbActive: Boolean = false
    @Volatile private var launchVelX: Float = 0f
    @Volatile private var launchVelY: Float = 6.2f
    @Volatile private var launchVelZ: Float = -14.5f
    @Volatile private var pendingLevelLoad: LevelDef? = null
    @Volatile private var pendingLaunchVelocity: Vec3? = null
    @Volatile private var pendingBonusFlag: Boolean = false

    fun queueLevelLoad(level: LevelDef) {
        pendingLevelLoad = level
    }

    fun updateAimVelocity(vx: Float, vy: Float, vz: Float) {
        launchVelX = vx
        launchVelY = vy
        launchVelZ = vz
    }

    fun queueLaunch(velocity: Vec3, isBonus: Boolean) {
        pendingLaunchVelocity = velocity
        pendingBonusFlag = isBonus
    }

    fun spawnToast(text: String, worldPos: Vec3, tone: ToastTone) {
        synchronized(worldToasts) {
            worldToasts.add(
                WorldToast(
                    id = nextToastId++,
                    text = text,
                    worldPos = worldPos.copyOf().apply { y += 0.55f },
                    tone = tone,
                )
            )
            if (worldToasts.size > 6) {
                worldToasts.removeAt(0)
            }
        }
    }

    fun addCameraShake(amount: Float) {
        shakeIntensity = (shakeIntensity + amount).coerceAtMost(0.45f)
    }

    fun spawnShatterBurst(origin: Vec3, colorArgb: Int, count: Int = 22, speed: Float = 5.5f) {
        val r = Color.red(colorArgb) / 255f
        val g = Color.green(colorArgb) / 255f
        val b = Color.blue(colorArgb) / 255f
        synchronized(particles) {
            repeat(count) {
                val theta = Random.nextFloat() * 6.28318f
                val elev = Random.nextFloat() * 1.4f - 0.1f
                val spd = speed * (0.45f + Random.nextFloat() * 0.85f)
                val vx = cos(theta) * cos(elev) * spd
                val vy = sin(elev) * spd + 1.8f
                val vz = sin(theta) * cos(elev) * spd
                val mixWhite = Random.nextFloat() * 0.45f
                val c = floatArrayOf(
                    r + (1f - r) * mixWhite,
                    g + (1f - g) * mixWhite,
                    b + (1f - b) * mixWhite,
                )
                particles.add(
                    Particle(
                        pos = origin.copyOf(),
                        vel = Vec3(vx, vy, vz),
                        color = c,
                        maxAge = 0.48f + Random.nextFloat() * 0.40f,
                        size = 0.055f + Random.nextFloat() * 0.07f,
                    )
                )
            }
            if (particles.size > 160) {
                particles.subList(0, particles.size - 160).clear()
            }
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glClearColor(0.055f, 0.08f, 0.14f, 1f)

        cycloramaProg = Shaders.buildProgram(Shaders.CYCLORAMA_VERT, Shaders.CYCLORAMA_FRAG)
        pbrProg = Shaders.buildProgram(Shaders.PBR_VERT, Shaders.PBR_FRAG)
        stageProg = Shaders.buildProgram(Shaders.STAGE_VERT, Shaders.STAGE_FRAG)
        shadowProg = Shaders.buildProgram(Shaders.SHADOW_VERT, Shaders.SHADOW_FRAG)
        glowProg = Shaders.buildProgram(Shaders.GLOW_VERT, Shaders.GLOW_FRAG)

        tileMesh = MeshBuilders.createSquircleTileMesh()
        sphereMesh = MeshBuilders.createSphereMesh(20, 28)
        pedestalMesh = MeshBuilders.createPedestalMesh(60, 0.65f, 0.09f)
        unitBoxMesh = MeshBuilders.createUnitBoxMesh()
        flatQuadMesh = MeshBuilders.createFlatQuadMesh()
        screenQuadMesh = MeshBuilders.createScreenQuadMesh()

        ensureTextures()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspect = if (height > 0) width.toFloat() / height.toFloat() else 0.56f
        val fov = if (aspect < 0.75f) 46f else 40f
        Matrix.perspectiveM(projMat, 0, fov, aspect, 0.35f, 48f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        elapsedSec += dt

        // Handle pending level load / orb launch safely on GL thread
        pendingLevelLoad?.let { lvl ->
            world.loadLevel(lvl)
            synchronized(particles) { particles.clear() }
            synchronized(worldToasts) { worldToasts.clear() }
            settleTimer = 0f
            flightElapsed = 0f
            pendingLevelLoad = null
        }

        pendingLaunchVelocity?.let { vel ->
            world.launchOrb(vel, pendingBonusFlag)
            phase = GamePhase.SHOT_IN_FLIGHT
            flightElapsed = 0f
            settleTimer = 0f
            pendingLaunchVelocity = null
        }

        // Rebuild textures seamlessly if Safe Parody Mode toggled
        ensureTextures()

        // Step 3D rigid-body physics
        val events = world.step(dt)
        for (ev in events) {
            when (ev) {
                is PhysicsEvent.Collision -> {
                    if (ev.intensity > 0.25f) {
                        addCameraShake(ev.intensity * (if (ev.isOrbHit) 0.14f else 0.04f))
                        spawnShatterBurst(ev.point, 0xFFE2E8F0.toInt(), count = if (ev.isOrbHit) 12 else 4, speed = 3.2f)
                    }
                }
                is PhysicsEvent.TileKnockedOff -> {
                    val info = ev.body.appId?.let { AppsData.get(it) }
                    val col = info?.midColorArgb ?: 0xFF38BDF8.toInt()
                    spawnShatterBurst(ev.body.position, col, count = 24, speed = 5.8f)
                    addCameraShake(0.18f)
                }
                is PhysicsEvent.Explosion -> {
                    spawnShatterBurst(ev.point, 0xFFFBBF24.toInt(), count = 36, speed = 8.5f)
                    spawnShatterBurst(ev.point, 0xFF38BDF8.toInt(), count = 24, speed = 7.2f)
                    addCameraShake(0.38f)
                }
                is PhysicsEvent.SafeDisturbed -> {
                    spawnShatterBurst(ev.body.position, 0xFFEF4444.toInt(), count = 18, speed = 4.6f)
                    addCameraShake(0.22f)
                }
            }
            listener.onPhysicsEvent(ev, world)
        }

        // Detect when launched shot settles
        if (phase == GamePhase.SHOT_IN_FLIGHT || phase == GamePhase.SETTLING) {
            flightElapsed += dt
            val orb = world.activeOrb
            val tooLong = flightElapsed > 4.6f || (orb != null && orb.position.y < -5.5f && flightElapsed > 1.2f)
            if ((flightElapsed > 0.85f && world.hasSettled()) || tooLong) {
                settleTimer += dt
                if (settleTimer > 0.35f || tooLong) {
                    settleTimer = 0f
                    listener.onShotSettled(world)
                }
            } else {
                settleTimer = 0f
            }
        }

        // Update particles
        synchronized(particles) {
            val iter = particles.iterator()
            while (iter.hasNext()) {
                val p = iter.next()
                p.age += dt
                if (p.age >= p.maxAge) {
                    iter.remove()
                } else {
                    p.vel.y += PhysicsWorld.GRAVITY_Y * 0.55f * dt
                    p.pos.addScaled(p.vel, dt)
                }
            }
        }

        // Update world toasts
        synchronized(worldToasts) {
            val iter = worldToasts.iterator()
            while (iter.hasNext()) {
                val t = iter.next()
                t.age += dt
                t.worldPos.y += dt * 0.95f
                if (t.age >= t.maxAge) iter.remove()
            }
        }

        // Update camera smoothly
        updateCamera(dt)

        // Render frame
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val accent = hexToRgb(world.currentLevel.accentColorHex)

        drawCyclorama(accent)
        drawPedestalStage(accent)
        drawShadows()
        drawBarriers(accent)
        drawTiles(accent)
        drawLaunchAndTrajectory(accent)
        drawOrbs(accent)
        drawParticles()

        // Throttle 3D->2D HUD projection to ~30Hz to keep Compose buttery smooth
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastProjectionMs >= 32L) {
            lastProjectionMs = nowMs
            emitProjections()
        }
    }

    private fun updateCamera(dt: Float) {
        val cz = world.stageCenterZ
        if (phase == GamePhase.START_MENU) {
            // Showcase smooth idle orbit around gleaming 3D glossy app towers
            val orbit = elapsedSec * 0.28f
            val r = if (aspect < 0.7f) 9.8f else 8.4f
            desiredCamPos.set(sin(orbit) * r, 3.35f + sin(orbit * 1.4f) * 0.25f, cz + cos(orbit) * r)
            desiredCamTarget.set(0f, 1.45f, cz)
        } else {
            val portraitBoost = if (aspect < 0.75f) 1.65f else 0.0f
            when (cameraAngle) {
                CameraAngle.CLASSIC -> {
                    desiredCamPos.set(0f, 3.55f + portraitBoost * 0.25f, 9.55f + portraitBoost)
                    desiredCamTarget.set(0f, 1.35f, cz + 0.55f)
                }
                CameraAngle.DYNAMIC -> {
                    val sway = sin(elapsedSec * 0.35f) * 0.45f
                    val orb = world.activeOrb
                    if (phase == GamePhase.SHOT_IN_FLIGHT && orb != null && orb.position.z < 4.5f) {
                        desiredCamPos.set(orb.position.x * 0.38f + 1.8f, 3.1f, (orb.position.z + 6.8f).coerceIn(3.5f, 9.8f))
                        desiredCamTarget.set(orb.position.x * 0.25f, 1.3f, cz)
                    } else {
                        desiredCamPos.set(2.45f + sway, 3.10f, 8.85f + portraitBoost)
                        desiredCamTarget.set(0f, 1.40f, cz + 0.3f)
                    }
                }
                CameraAngle.HIGH -> {
                    desiredCamPos.set(0f, 7.65f + portraitBoost * 0.55f, 7.45f + portraitBoost * 0.65f)
                    desiredCamTarget.set(0f, 0.90f, cz + 0.2f)
                }
            }
        }

        val lerp = (dt * 4.5f).coerceIn(0f, 1f)
        camPos.x += (desiredCamPos.x - camPos.x) * lerp
        camPos.y += (desiredCamPos.y - camPos.y) * lerp
        camPos.z += (desiredCamPos.z - camPos.z) * lerp
        camTarget.x += (desiredCamTarget.x - camTarget.x) * lerp
        camTarget.y += (desiredCamTarget.y - camTarget.y) * lerp
        camTarget.z += (desiredCamTarget.z - camTarget.z) * lerp

        var sx = 0f; var sy = 0f
        if (shakeIntensity > 0.002f) {
            sx = (Random.nextFloat() - 0.5f) * shakeIntensity
            sy = (Random.nextFloat() - 0.5f) * shakeIntensity
            shakeIntensity = (shakeIntensity - dt * 1.4f).coerceAtLeast(0f)
        }

        Matrix.setLookAtM(
            viewMat, 0,
            camPos.x + sx, camPos.y + sy, camPos.z,
            camTarget.x, camTarget.y, camTarget.z,
            upVec.x, upVec.y, upVec.z,
        )
        Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)
    }

    private fun ensureTextures() {
        if (texturesParodyFlag == parodyMode && normalTextures.size == AppId.entries.size) return
        // Delete old textures cleanly
        val oldIds = (normalTextures.values + bonusTextures.values).toIntArray()
        if (oldIds.isNotEmpty()) {
            GLES20.glDeleteTextures(oldIds.size, oldIds, 0)
        }
        normalTextures.clear()
        bonusTextures.clear()

        for (appId in AppId.entries) {
            normalTextures[appId] = uploadTileTexture(appId, parodyMode, false)
            bonusTextures[appId] = uploadTileTexture(appId, parodyMode, true)
        }
        texturesParodyFlag = parodyMode
    }

    private fun uploadTileTexture(appId: AppId, parody: Boolean, isBonus: Boolean): Int {
        val bmp = TileTextureFactory.createTileBitmap(appId, parody, isBonus)
        val tex = IntArray(1)
        GLES20.glGenTextures(1, tex, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bmp.recycle()
        return tex[0]
    }

    private fun drawCyclorama(accent: FloatArray) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(cycloramaProg)
        GLES20.glUniform3fv(GLES20.glGetUniformLocation(cycloramaProg, "uAccentColor"), 1, accent, 0)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(cycloramaProg, "uTime"), elapsedSec)
        drawMeshPosOnly(cycloramaProg, screenQuadMesh)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun drawPedestalStage(accent: FloatArray) {
        GLES20.glUseProgram(stageProg)
        val q = Quat.fromYaw(world.stageRotationRad)
        q.writeToMat4(modelMat, 0f, world.stageTopY, world.stageCenterZ, world.stageRadius, 1f, world.stageRadius)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)

        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(stageProg, "uMVP"), 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(stageProg, "uModel"), 1, false, modelMat, 0)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(stageProg, "uCamPos"), camPos.x, camPos.y, camPos.z)
        GLES20.glUniform3fv(GLES20.glGetUniformLocation(stageProg, "uAccentColor"), 1, accent, 0)
        val rotatingFlag = if (kotlin.math.abs(world.currentLevel.stageRotateSpeedRadPerSec) > 0.01f) 1f else 0f
        GLES20.glUniform1f(GLES20.glGetUniformLocation(stageProg, "uIsRotating"), rotatingFlag)

        bindAndDrawFull(stageProg, pedestalMesh, includeNormal = true, includeUv = true, includeMask = true)
    }

    private fun drawShadows() {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(shadowProg)
        val mvpLoc = GLES20.glGetUniformLocation(shadowProg, "uMVP")
        val alphaLoc = GLES20.glGetUniformLocation(shadowProg, "uAlpha")

        val identity = Quat()
        for (tile in world.tiles) {
            if (tile.isKnockedOff || tile.position.y < -0.2f) continue
            val dx = tile.position.x
            val dz = tile.position.z - world.stageCenterZ
            if (sqrt(dx * dx + dz * dz) > world.stageRadius + 0.3f) continue
            val height = (tile.position.y - world.stageTopY).coerceAtLeast(0.1f)
            val s = 0.72f + height * 0.14f
            val alpha = (0.50f / (1f + height * 0.38f)).coerceIn(0.10f, 0.50f)
            identity.writeToMat4(modelMat, tile.position.x + 0.08f, world.stageTopY + 0.008f, tile.position.z + 0.10f, s, 1f, s * 0.68f)
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(mvpLoc, 1, false, mvpMat, 0)
            GLES20.glUniform1f(alphaLoc, alpha)
            bindAndDrawFull(shadowProg, flatQuadMesh, includeNormal = false, includeUv = true, includeMask = false)
        }

        for (orb in world.orbsHistory) {
            val dx = orb.position.x
            val dz = orb.position.z - world.stageCenterZ
            if (sqrt(dx * dx + dz * dz) > world.stageRadius || orb.position.y < -0.2f) continue
            val height = (orb.position.y - world.stageTopY).coerceAtLeast(0.1f)
            val s = 0.45f + height * 0.08f
            val alpha = (0.42f / (1f + height * 0.45f)).coerceIn(0.08f, 0.42f)
            identity.writeToMat4(modelMat, orb.position.x + 0.06f, world.stageTopY + 0.01f, orb.position.z + 0.06f, s, 1f, s)
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(mvpLoc, 1, false, mvpMat, 0)
            GLES20.glUniform1f(alphaLoc, alpha)
            bindAndDrawFull(shadowProg, flatQuadMesh, includeNormal = false, includeUv = true, includeMask = false)
        }

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawTiles(accent: FloatArray) {
        GLES20.glUseProgram(pbrProg)
        val uMvp = GLES20.glGetUniformLocation(pbrProg, "uMVP")
        val uModel = GLES20.glGetUniformLocation(pbrProg, "uModel")
        val uTex = GLES20.glGetUniformLocation(pbrProg, "uTex")
        val uUseTex = GLES20.glGetUniformLocation(pbrProg, "uUseTex")
        val uSide = GLES20.glGetUniformLocation(pbrProg, "uSideColor")
        val uEmis = GLES20.glGetUniformLocation(pbrProg, "uEmissive")
        val uEmisStr = GLES20.glGetUniformLocation(pbrProg, "uEmissiveStrength")
        val uMetal = GLES20.glGetUniformLocation(pbrProg, "uMetallic")
        val uRough = GLES20.glGetUniformLocation(pbrProg, "uRoughness")
        val uCoat = GLES20.glGetUniformLocation(pbrProg, "uClearcoat")
        val uCam = GLES20.glGetUniformLocation(pbrProg, "uCamPos")
        val uAcc = GLES20.glGetUniformLocation(pbrProg, "uAccentColor")

        GLES20.glUniform3f(uCam, camPos.x, camPos.y, camPos.z)
        GLES20.glUniform3fv(uAcc, 1, accent, 0)
        GLES20.glUniform1i(uTex, 0)
        GLES20.glUniform1f(uUseTex, 1f)
        GLES20.glUniform1f(uMetal, 0.08f)
        GLES20.glUniform1f(uRough, 0.18f)
        GLES20.glUniform1f(uCoat, 1.0f)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)

        val pulse = 0.5f + 0.5f * sin(elapsedSec * 5.2f)

        for (tile in world.tiles) {
            if (tile.isKnockedOff && tile.position.y < -6.5f) continue
            val appId = tile.appId ?: continue
            val info = AppsData.get(appId)
            val texId = if (tile.role == TileRole.BONUS_X2) bonusTextures[appId] else normalTextures[appId]
            if (texId != null) {
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            }

            val sx = tile.halfExtents.x / 0.50f
            val sy = tile.halfExtents.y / 0.50f
            val sz = tile.halfExtents.z / 0.24f
            tile.orientation.writeToMat4(modelMat, tile.position.x, tile.position.y, tile.position.z, sx, sy, sz)
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)

            GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMat, 0)
            GLES20.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
            GLES20.glUniform3f(
                uSide,
                Color.red(info.sideColorArgb) / 255f,
                Color.green(info.sideColorArgb) / 255f,
                Color.blue(info.sideColorArgb) / 255f,
            )

            when (tile.role) {
                TileRole.BONUS_X2 -> {
                    GLES20.glUniform3f(uEmis, 1.0f, 0.72f, 0.12f)
                    GLES20.glUniform1f(uEmisStr, 0.14f + pulse * 0.18f)
                }
                TileRole.SAFE -> {
                    GLES20.glUniform3f(uEmis, 0.08f, 0.85f, 0.72f)
                    GLES20.glUniform1f(uEmisStr, 0.08f + pulse * 0.08f)
                }
                else -> {
                    GLES20.glUniform3f(uEmis, 0f, 0f, 0f)
                    GLES20.glUniform1f(uEmisStr, 0f)
                }
            }

            bindAndDrawFull(pbrProg, tileMesh, includeNormal = true, includeUv = true, includeMask = true)
        }
    }

    private fun drawBarriers(accent: FloatArray) {
        if (world.barriers.isEmpty()) return
        GLES20.glUseProgram(pbrProg)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(pbrProg, "uCamPos"), camPos.x, camPos.y, camPos.z)
        GLES20.glUniform3fv(GLES20.glGetUniformLocation(pbrProg, "uAccentColor"), 1, accent, 0)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(pbrProg, "uUseTex"), 0f)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(pbrProg, "uSideColor"), 0.82f, 0.88f, 0.96f)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(pbrProg, "uEmissive"), 0.18f, 0.75f, 0.98f)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(pbrProg, "uEmissiveStrength"), 0.20f)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(pbrProg, "uMetallic"), 0.86f)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(pbrProg, "uRoughness"), 0.12f)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(pbrProg, "uClearcoat"), 1.0f)

        for (barrier in world.barriers) {
            barrier.orientation.writeToMat4(
                modelMat,
                barrier.position.x, barrier.position.y, barrier.position.z,
                barrier.halfExtents.x * 2f, barrier.halfExtents.y * 2f, barrier.halfExtents.z * 2f,
            )
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(pbrProg, "uMVP"), 1, false, mvpMat, 0)
            GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(pbrProg, "uModel"), 1, false, modelMat, 0)
            bindAndDrawFull(pbrProg, unitBoxMesh, includeNormal = true, includeUv = true, includeMask = true)
        }
    }

    private fun drawLaunchAndTrajectory(accent: FloatArray) {
        if (phase != GamePhase.AIMING) return

        // Glowing launch pad ring
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(glowProg)
        val uMvp = GLES20.glGetUniformLocation(glowProg, "uMVP")
        val uCol = GLES20.glGetUniformLocation(glowProg, "uColor")
        val uAlpha = GLES20.glGetUniformLocation(glowProg, "uAlpha")
        val uRing = GLES20.glGetUniformLocation(glowProg, "uRingMode")

        val ringPulse = 0.72f + sin(elapsedSec * 3.8f) * 0.08f
        val identity = Quat()
        identity.writeToMat4(modelMat, PhysicsWorld.LAUNCH_POS.x, 0.04f, PhysicsWorld.LAUNCH_POS.z, ringPulse, 1f, ringPulse)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMat, 0)
        if (bonusOrbActive) {
            GLES20.glUniform3f(uCol, 1.0f, 0.72f, 0.16f)
        } else {
            GLES20.glUniform3fv(uCol, 1, accent, 0)
        }
        GLES20.glUniform1f(uAlpha, if (isDragging) 0.90f else 0.55f)
        GLES20.glUniform1f(uRing, 1f)
        bindAndDrawFull(glowProg, flatQuadMesh, includeNormal = false, includeUv = true, includeMask = false)

        // Glowing trajectory preview dots when aiming
        if (isDragging) {
            val vel = Vec3(launchVelX, launchVelY, launchVelZ)
            val pts = world.computeTrajectoryPoints(vel, count = 16, stepSec = 0.048f)
            GLES20.glUniform1f(uRing, 0f)
            for (i in pts.indices) {
                val p = pts[i]
                if (p.y < 0.05f) break
                val frac = 1f - i.toFloat() / pts.size
                val sz = 0.055f + frac * 0.055f
                identity.writeToMat4(modelMat, p.x, p.y, p.z, sz, sz, sz)
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMat, 0)
                GLES20.glUniform1f(uAlpha, frac * 0.85f)
                bindAndDrawFull(glowProg, sphereMesh, includeNormal = false, includeUv = true, includeMask = false)
            }
        }
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)

        // Gleaming ready-to-fire Focus Orb sitting in the launch cradle
        drawSingleOrb(
            pos = PhysicsWorld.LAUNCH_POS,
            orient = Quat.fromYaw(elapsedSec * 0.9f),
            radius = PhysicsWorld.ORB_RADIUS,
            isBonus = bonusOrbActive,
            accent = accent,
        )
    }

    private fun drawOrbs(accent: FloatArray) {
        for (orb in world.orbsHistory) {
            if (orb.position.y < -7f) continue
            drawSingleOrb(orb.position, orb.orientation, orb.radius, orb.isBonusExplosive, accent)
        }
    }

    private fun drawSingleOrb(pos: Vec3, orient: Quat, radius: Float, isBonus: Boolean, accent: FloatArray) {
        GLES20.glUseProgram(pbrProg)
        orient.writeToMat4(modelMat, pos.x, pos.y, pos.z, radius, radius, radius)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(pbrProg, "uMVP"), 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(pbrProg, "uModel"), 1, false, modelMat, 0)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(pbrProg, "uCamPos"), camPos.x, camPos.y, camPos.z)
        GLES20.glUniform3fv(GLES20.glGetUniformLocation(pbrProg, "uAccentColor"), 1, accent, 0)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(pbrProg, "uUseTex"), 0f)
        if (isBonus) {
            val pulse = 0.5f + 0.5f * sin(elapsedSec * 9.0f)
            GLES20.glUniform3f(GLES20.glGetUniformLocation(pbrProg, "uSideColor"), 1.0f, 0.78f, 0.25f)
            GLES20.glUniform3f(GLES20.glGetUniformLocation(pbrProg, "uEmissive"), 1.0f, 0.42f, 0.08f)
            GLES20.glUniform1f(GLES20.glGetUniformLocation(pbrProg, "uEmissiveStrength"), 0.35f + pulse * 0.32f)
            GLES20.glUniform1f(GLES20.glGetUniformLocation(pbrProg, "uMetallic"), 0.85f)
        } else {
            GLES20.glUniform3f(GLES20.glGetUniformLocation(pbrProg, "uSideColor"), 0.90f, 0.95f, 1.0f)
            GLES20.glUniform3f(GLES20.glGetUniformLocation(pbrProg, "uEmissive"), 0.14f, 0.65f, 0.98f)
            GLES20.glUniform1f(GLES20.glGetUniformLocation(pbrProg, "uEmissiveStrength"), 0.12f)
            GLES20.glUniform1f(GLES20.glGetUniformLocation(pbrProg, "uMetallic"), 0.94f)
        }
        GLES20.glUniform1f(GLES20.glGetUniformLocation(pbrProg, "uRoughness"), 0.06f)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(pbrProg, "uClearcoat"), 1.0f)
        bindAndDrawFull(pbrProg, sphereMesh, includeNormal = true, includeUv = true, includeMask = true)
    }

    private fun drawParticles() {
        val snapshot = synchronized(particles) {
            if (particles.isEmpty()) return
            particles.toList()
        }
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(glowProg)
        val uMvp = GLES20.glGetUniformLocation(glowProg, "uMVP")
        val uCol = GLES20.glGetUniformLocation(glowProg, "uColor")
        val uAlpha = GLES20.glGetUniformLocation(glowProg, "uAlpha")
        GLES20.glUniform1f(GLES20.glGetUniformLocation(glowProg, "uRingMode"), 0f)

        val identity = Quat()
        for (p in snapshot) {
            val left = (1f - p.age / p.maxAge).coerceIn(0f, 1f)
            val s = p.size * (0.4f + left * 0.9f)
            identity.writeToMat4(modelMat, p.pos.x, p.pos.y, p.pos.z, s, s, s)
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMat, 0)
            GLES20.glUniform3fv(uCol, 1, p.color, 0)
            GLES20.glUniform1f(uAlpha, left)
            bindAndDrawFull(glowProg, unitBoxMesh, includeNormal = false, includeUv = true, includeMask = false)
        }
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun emitProjections() {
        val projectedToasts = synchronized(worldToasts) {
            worldToasts.mapNotNull { t ->
                val p = Mat4Utils.projectPoint(vpMat, t.worldPos) ?: return@mapNotNull null
                FloatingToast(
                    id = t.id,
                    text = t.text,
                    screenXFraction = p[0].coerceIn(0.10f, 0.90f),
                    screenYFraction = p[1].coerceIn(0.14f, 0.78f),
                    tone = t.tone,
                    ageSec = t.age,
                    maxAgeSec = t.maxAge,
                )
            }
        }

        val anchors = if (phase == GamePhase.AIMING || phase == GamePhase.SHOT_IN_FLIGHT) {
            world.tiles.mapNotNull { tile ->
                if (tile.isKnockedOff) return@mapNotNull null
                if (tile.role != TileRole.SAFE && tile.role != TileRole.BONUS_X2) return@mapNotNull null
                val top = Vec3(tile.position.x, tile.position.y + tile.halfExtents.y + 0.34f, tile.position.z)
                val p = Mat4Utils.projectPoint(vpMat, top) ?: return@mapNotNull null
                TileLabelAnchor(
                    tileId = tile.id,
                    label = if (tile.role == TileRole.SAFE) "SAFE" else "×2",
                    screenXFraction = p[0],
                    screenYFraction = p[1],
                    role = tile.role,
                )
            }
        } else {
            emptyList()
        }

        listener.onFrameProjection(projectedToasts, anchors)
    }

    private fun drawMeshPosOnly(prog: Int, mesh: MeshData) {
        val strideBytes = mesh.strideFloats * 4
        val posLoc = GLES20.glGetAttribLocation(prog, "aPos")
        mesh.vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, strideBytes, mesh.vertexBuffer)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indexBuffer)
        GLES20.glDisableVertexAttribArray(posLoc)
    }

    private fun bindAndDrawFull(
        prog: Int,
        mesh: MeshData,
        includeNormal: Boolean,
        includeUv: Boolean,
        includeMask: Boolean,
    ) {
        val strideBytes = mesh.strideFloats * 4
        val posLoc = GLES20.glGetAttribLocation(prog, "aPos")
        val normLoc = if (includeNormal) GLES20.glGetAttribLocation(prog, "aNormal") else -1
        val uvLoc = if (includeUv) GLES20.glGetAttribLocation(prog, "aUv") else -1
        val maskLoc = if (includeMask) GLES20.glGetAttribLocation(prog, "aFaceMask") else -1

        mesh.vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, strideBytes, mesh.vertexBuffer)

        if (normLoc >= 0) {
            mesh.vertexBuffer.position(3)
            GLES20.glEnableVertexAttribArray(normLoc)
            GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, strideBytes, mesh.vertexBuffer)
        }
        if (uvLoc >= 0) {
            mesh.vertexBuffer.position(6)
            GLES20.glEnableVertexAttribArray(uvLoc)
            GLES20.glVertexAttribPointer(uvLoc, 2, GLES20.GL_FLOAT, false, strideBytes, mesh.vertexBuffer)
        }
        if (maskLoc >= 0) {
            mesh.vertexBuffer.position(8)
            GLES20.glEnableVertexAttribArray(maskLoc)
            GLES20.glVertexAttribPointer(maskLoc, 1, GLES20.GL_FLOAT, false, strideBytes, mesh.vertexBuffer)
        }

        mesh.indexBuffer.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indexBuffer)

        GLES20.glDisableVertexAttribArray(posLoc)
        if (normLoc >= 0) GLES20.glDisableVertexAttribArray(normLoc)
        if (uvLoc >= 0) GLES20.glDisableVertexAttribArray(uvLoc)
        if (maskLoc >= 0) GLES20.glDisableVertexAttribArray(maskLoc)
    }

    private fun hexToRgb(hex: Long): FloatArray = floatArrayOf(
        ((hex shr 16) and 0xFF) / 255f,
        ((hex shr 8) and 0xFF) / 255f,
        (hex and 0xFF) / 255f,
    )
}
