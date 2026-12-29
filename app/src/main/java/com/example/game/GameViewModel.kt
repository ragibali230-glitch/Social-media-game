package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.game.audio.ProceduralAudioEngine
import com.example.game.math.Vec3
import com.example.game.physics.PhysicsEvent
import com.example.game.physics.PhysicsWorld
import com.example.game.render.GameEngineListener
import com.example.game.render.GameGLRenderer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.sqrt
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application), GameEngineListener {
    private val prefs = PreferencesRepository(application.applicationContext)
    val audio = ProceduralAudioEngine()
    val physicsWorld = PhysicsWorld()
    val renderer = GameGLRenderer(physicsWorld, this)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var dragStartX = 0f
    private var dragStartY = 0f
    private var currentAimVel = Vec3(0f, 6.2f, -14.8f)

    init {
        val progress = prefs.loadProgress()
        val muted = prefs.isMuted()
        val parody = prefs.isParodyMode()
        audio.isMuted = muted
        audio.preload()
        renderer.parodyMode = parody

        val firstLevel = Levels.get(1)
        physicsWorld.loadLevel(firstLevel)
        renderer.queueLevelLoad(firstLevel)
        renderer.phase = GamePhase.START_MENU

        _uiState.value = GameUiState(
            phase = GamePhase.START_MENU,
            currentLevel = firstLevel.number,
            levelTitle = firstLevel.title,
            missionLabel = firstLevel.missionLabel,
            shotsLeft = firstLevel.shots,
            totalShots = firstLevel.shots,
            targetsLeft = physicsWorld.remainingTargets(),
            totalTargets = physicsWorld.totalTargets(),
            safeAlive = physicsWorld.aliveSafeCount(),
            protectSafeTiles = firstLevel.protectSafeTiles,
            bonusOrbReady = firstLevel.bonusOrbAvailable,
            bonusOrbActive = false,
            soundMuted = muted,
            parodyMode = parody,
            progress = progress,
        )
    }

    fun startFromMenu() {
        val unlocked = _uiState.value.progress.unlockedUpTo.coerceIn(1, Levels.all.size)
        loadLevel(unlocked)
    }

    fun loadLevel(number: Int) {
        val level = Levels.get(number)
        renderer.phase = GamePhase.AIMING
        renderer.bonusOrbActive = false
        renderer.isDragging = false
        renderer.queueLevelLoad(level)

        val totalTargets = level.tiles.count { it.role == TileRole.TARGET || it.role == TileRole.BONUS_X2 }
        val safeCount = level.tiles.count { it.role == TileRole.SAFE }

        _uiState.update {
            it.copy(
                phase = GamePhase.AIMING,
                currentLevel = level.number,
                levelTitle = level.title,
                missionLabel = level.missionLabel,
                shotsLeft = level.shots,
                totalShots = level.shots,
                targetsLeft = totalTargets,
                totalTargets = totalTargets,
                safeAlive = safeCount,
                protectSafeTiles = level.protectSafeTiles,
                score = 0,
                comboCount = 0,
                lastEarnedStars = 0,
                failReason = "",
                bonusOrbReady = level.bonusOrbAvailable,
                bonusOrbActive = false,
                showLevelSelect = false,
                showSettings = false,
                isDragging = false,
                dragPowerFraction = 0f,
                floatingToasts = emptyList(),
                labelAnchors = emptyList(),
            )
        }
    }

    fun resetLevel() {
        loadLevel(_uiState.value.currentLevel)
    }

    fun returnToMenu() {
        val level = Levels.get(_uiState.value.currentLevel)
        renderer.phase = GamePhase.START_MENU
        renderer.isDragging = false
        renderer.bonusOrbActive = false
        renderer.queueLevelLoad(level)
        _uiState.update {
            it.copy(
                phase = GamePhase.START_MENU,
                showLevelSelect = false,
                showSettings = false,
                isDragging = false,
                dragPowerFraction = 0f,
                floatingToasts = emptyList(),
                labelAnchors = emptyList(),
            )
        }
    }

    fun nextLevel() {
        val next = _uiState.value.currentLevel + 1
        if (next <= Levels.all.size) {
            loadLevel(next)
        } else {
            openLevelSelect()
        }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundMuted
        audio.isMuted = next
        prefs.setMuted(next)
        _uiState.update { it.copy(soundMuted = next) }
    }

    fun toggleParodyMode() {
        val next = !_uiState.value.parodyMode
        renderer.parodyMode = next
        prefs.setParodyMode(next)
        _uiState.update { it.copy(parodyMode = next) }
    }

    fun cycleCameraAngle() {
        val all = CameraAngle.entries
        val next = all[(_uiState.value.cameraAngle.ordinal + 1) % all.size]
        renderer.cameraAngle = next
        _uiState.update { it.copy(cameraAngle = next) }
    }

    fun toggleBonusOrb() {
        val st = _uiState.value
        if (!st.bonusOrbReady || st.phase != GamePhase.AIMING) return
        val next = !st.bonusOrbActive
        renderer.bonusOrbActive = next
        _uiState.update { it.copy(bonusOrbActive = next) }
    }

    fun openLevelSelect() {
        _uiState.update { it.copy(showLevelSelect = true, showSettings = false) }
    }

    fun closeLevelSelect() {
        _uiState.update { it.copy(showLevelSelect = false) }
    }

    fun openSettings() {
        _uiState.update { it.copy(showSettings = true, showLevelSelect = false) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(showSettings = false) }
    }

    fun resetProgress() {
        val reset = prefs.resetProgress()
        _uiState.update { it.copy(progress = reset) }
        loadLevel(1)
    }

    fun onDragStart(x: Float, y: Float) {
        if (_uiState.value.phase != GamePhase.AIMING) return
        if (_uiState.value.showLevelSelect || _uiState.value.showSettings) return
        dragStartX = x
        dragStartY = y
        renderer.isDragging = true
        _uiState.update { it.copy(isDragging = true, dragPowerFraction = 0.25f) }
        updateAimFromDelta(0f, 0f)
    }

    fun onDragMove(x: Float, y: Float, viewHeight: Float) {
        if (!_uiState.value.isDragging) return
        val scale = (if (viewHeight > 100f) viewHeight else 1600f) * 0.28f
        val dx = (x - dragStartX) / scale
        val dy = (y - dragStartY) / scale
        updateAimFromDelta(dx, dy)
    }

    fun onDragEnd() {
        val st = _uiState.value
        if (!st.isDragging) return
        renderer.isDragging = false
        val power = st.dragPowerFraction
        if (power < 0.14f || st.phase != GamePhase.AIMING || st.shotsLeft <= 0) {
            _uiState.update { it.copy(isDragging = false, dragPowerFraction = 0f) }
            return
        }

        val useBonus = st.bonusOrbActive && st.bonusOrbReady
        renderer.bonusOrbActive = false
        renderer.queueLaunch(currentAimVel.copyOf(), useBonus)
        audio.playLaunch()

        _uiState.update {
            it.copy(
                phase = GamePhase.SHOT_IN_FLIGHT,
                shotsLeft = (it.shotsLeft - 1).coerceAtLeast(0),
                bonusOrbReady = if (useBonus) false else it.bonusOrbReady,
                bonusOrbActive = false,
                isDragging = false,
                dragPowerFraction = 0f,
                comboCount = 0,
            )
        }
    }

    fun onDragCancel() {
        renderer.isDragging = false
        _uiState.update { it.copy(isDragging = false, dragPowerFraction = 0f) }
    }

    private fun updateAimFromDelta(dx: Float, dy: Float) {
        // Slingshot pull-down maps to launch power & elevation; left/right maps to horizontal aim
        val clampedX = (-dx * 5.8f).coerceIn(-6.2f, 6.2f)
        val pull = dy.coerceIn(0.05f, 1.45f)
        val powerFrac = ((pull - 0.05f) / 1.15f).coerceIn(0.05f, 1.0f)
        val speedZ = -(10.8f + powerFrac * 9.8f)
        val speedY = 4.2f + powerFrac * 4.5f
        val vx = clampedX * (0.72f + powerFrac * 0.42f)
        currentAimVel.set(vx, speedY, speedZ)
        renderer.updateAimVelocity(vx, speedY, speedZ)
        _uiState.update { it.copy(dragPowerFraction = powerFrac) }
    }

    override fun onPhysicsEvent(event: PhysicsEvent, world: PhysicsWorld) {
        when (event) {
            is PhysicsEvent.Collision -> {
                audio.playClack(event.intensity)
            }
            is PhysicsEvent.Explosion -> {
                audio.playExplosion()
                val line = AppsData.explosionLines.random()
                renderer.spawnToast(line, event.point, ToastTone.COMBO)
                _uiState.update { it.copy(score = it.score + 400) }
            }
            is PhysicsEvent.TileKnockedOff -> {
                val body = event.body
                when (body.role) {
                    TileRole.TARGET, TileRole.BONUS_X2 -> {
                        val isBonus = body.role == TileRole.BONUS_X2
                        _uiState.update { st ->
                            val newCombo = st.comboCount + 1
                            val mult = if (isBonus) 2 else 1
                            val pts = (150 + newCombo * 75) * mult
                            audio.playTargetChime(newCombo)
                            val text = if (isBonus) {
                                AppsData.bonusHitLines[Random.nextInt(AppsData.bonusHitLines.size)]
                            } else {
                                AppsData.targetHitLines[Random.nextInt(AppsData.targetHitLines.size)]
                            }
                            renderer.spawnToast(
                                text,
                                body.position.copyOf().apply { y = maxOf(y, 0.4f) },
                                if (isBonus || newCombo >= 2) ToastTone.COMBO else ToastTone.GOOD,
                            )
                            st.copy(
                                score = st.score + pts,
                                comboCount = newCombo,
                                targetsLeft = world.remainingTargets(),
                            )
                        }
                    }
                    TileRole.SAFE -> {
                        // Already handled in SafeDisturbed if tipped; ensure toast & count sync
                        _uiState.update { it.copy(safeAlive = world.aliveSafeCount()) }
                    }
                    TileRole.DECOY -> Unit
                }
            }
            is PhysicsEvent.SafeDisturbed -> {
                audio.playSafeBuzz()
                val line = AppsData.safeHitLines[Random.nextInt(AppsData.safeHitLines.size)]
                renderer.spawnToast(line, event.body.position, ToastTone.BAD)
                _uiState.update {
                    it.copy(
                        score = (it.score - 200).coerceAtLeast(0),
                        safeAlive = world.aliveSafeCount(),
                    )
                }
            }
        }
    }

    override fun onShotSettled(world: PhysicsWorld) {
        val st = _uiState.value
        if (st.phase != GamePhase.SHOT_IN_FLIGHT && st.phase != GamePhase.SETTLING) return

        val targetsLeft = world.remainingTargets()
        val safeAlive = world.aliveSafeCount()
        val totalSafe = world.currentLevel.tiles.count { it.role == TileRole.SAFE }

        if (st.protectSafeTiles && safeAlive < totalSafe) {
            renderer.phase = GamePhase.LEVEL_FAIL
            audio.playLevelFail()
            _uiState.update {
                it.copy(
                    phase = GamePhase.LEVEL_FAIL,
                    targetsLeft = targetsLeft,
                    safeAlive = safeAlive,
                    failReason = "AI bhaiya ko kyun mara! Keep AI tiles standing.",
                )
            }
            return
        }

        if (targetsLeft == 0) {
            val bonusScore = st.shotsLeft * 250
            val finalScore = st.score + bonusScore
            val stars = when {
                st.shotsLeft >= 2 -> 3
                st.shotsLeft == 1 -> 2
                else -> 1
            }
            val updatedProgress = prefs.recordLevelClear(st.currentLevel, stars, finalScore)
            renderer.phase = GamePhase.LEVEL_CLEAR
            audio.playLevelClear()
            _uiState.update {
                it.copy(
                    phase = GamePhase.LEVEL_CLEAR,
                    targetsLeft = 0,
                    safeAlive = safeAlive,
                    score = finalScore,
                    lastEarnedStars = stars,
                    progress = updatedProgress,
                )
            }
            return
        }

        if (st.shotsLeft <= 0) {
            renderer.phase = GamePhase.LEVEL_FAIL
            audio.playLevelFail()
            _uiState.update {
                it.copy(
                    phase = GamePhase.LEVEL_FAIL,
                    targetsLeft = targetsLeft,
                    safeAlive = safeAlive,
                    failReason = "Out of Focus Orbs! $targetsLeft target${if (targetsLeft == 1) "" else "s"} left.",
                )
            }
            return
        }

        renderer.phase = GamePhase.AIMING
        _uiState.update {
            it.copy(
                phase = GamePhase.AIMING,
                targetsLeft = targetsLeft,
                safeAlive = safeAlive,
            )
        }
    }

    override fun onFrameProjection(toasts: List<FloatingToast>, anchors: List<TileLabelAnchor>) {
        _uiState.update {
            if (it.floatingToasts.isEmpty() && toasts.isEmpty() && it.labelAnchors.isEmpty() && anchors.isEmpty()) {
                it
            } else {
                it.copy(floatingToasts = toasts, labelAnchors = anchors)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audio.release()
    }
}
