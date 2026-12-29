package com.example

import android.opengl.GLSurfaceView
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GamePhase
import com.example.game.GameViewModel
import com.example.game.ui.FloatingOverlays
import com.example.game.ui.HudOverlay
import com.example.game.ui.LevelCompleteModal
import com.example.game.ui.LevelSelectModal
import com.example.game.ui.SettingsModal
import com.example.game.ui.StartOverlay
import com.example.ui.theme.AppSmashTheme

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppSmashTheme {
                AppSmashScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun AppSmashScreen(viewModel: GameViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var canvasHeightPx by remember { mutableFloatStateOf(1600f) }

    // Graceful Back button handling across modals & active gameplay
    BackHandler(enabled = state.showSettings || state.showLevelSelect || state.phase != GamePhase.START_MENU) {
        when {
            state.showSettings -> viewModel.closeSettings()
            state.showLevelSelect -> viewModel.closeLevelSelect()
            else -> viewModel.returnToMenu()
        }
    }

    var glViewRef by remember { androidx.compose.runtime.mutableStateOf<GLSurfaceView?>(null) }

    DisposableEffect(lifecycleOwner, glViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> glViewRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { canvasHeightPx = it.height.toFloat() },
    ) {
        // Full-bleed 60fps OpenGL ES 2.0 3D Stage
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state.phase, state.showLevelSelect, state.showSettings) {
                    if (state.phase != GamePhase.AIMING || state.showLevelSelect || state.showSettings) {
                        return@pointerInput
                    }
                    detectDragGestures(
                        onDragStart = { offset -> viewModel.onDragStart(offset.x, offset.y) },
                        onDragEnd = { viewModel.onDragEnd() },
                        onDragCancel = { viewModel.onDragCancel() },
                        onDrag = { change, _ ->
                            change.consume()
                            viewModel.onDragMove(change.position.x, change.position.y, canvasHeightPx)
                        },
                    )
                },
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                    preserveEGLContextOnPause = true
                    setRenderer(viewModel.renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glViewRef = this
                }
            },
        )

        // 3D-Projected Floating Hinglish Popups & Tile Role Tags
        FloatingOverlays(
            toasts = state.floatingToasts,
            anchors = state.labelAnchors,
        )

        // Start Menu vs In-Game Frosted-Glass HUD
        AnimatedVisibility(
            visible = state.phase == GamePhase.START_MENU && !state.showLevelSelect && !state.showSettings,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            StartOverlay(
                state = state,
                onPlay = { viewModel.startFromMenu() },
                onOpenLevels = { viewModel.openLevelSelect() },
                onOpenSettings = { viewModel.openSettings() },
                onToggleSound = { viewModel.toggleSound() },
            )
        }

        AnimatedVisibility(
            visible = state.phase != GamePhase.START_MENU,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            HudOverlay(
                state = state,
                onReset = { viewModel.resetLevel() },
                onToggleSound = { viewModel.toggleSound() },
                onCycleCamera = { viewModel.cycleCameraAngle() },
                onOpenLevels = { viewModel.openLevelSelect() },
                onOpenSettings = { viewModel.openSettings() },
                onToggleBonusOrb = { viewModel.toggleBonusOrb() },
            )
        }

        // Level Clear / Level Fail Modal
        if (state.phase == GamePhase.LEVEL_CLEAR || state.phase == GamePhase.LEVEL_FAIL) {
            if (!state.showLevelSelect && !state.showSettings) {
                LevelCompleteModal(
                    state = state,
                    onNextLevel = { viewModel.nextLevel() },
                    onRetry = { viewModel.resetLevel() },
                    onOpenLevels = { viewModel.openLevelSelect() },
                )
            }
        }

        // Level Select Modal
        if (state.showLevelSelect) {
            LevelSelectModal(
                state = state,
                onSelectLevel = { viewModel.loadLevel(it) },
                onDismiss = { viewModel.closeLevelSelect() },
            )
        }

        // Settings Modal (Safe Parody Mode + Sound + Reset Progress)
        if (state.showSettings) {
            SettingsModal(
                state = state,
                onToggleParody = { viewModel.toggleParodyMode() },
                onToggleSound = { viewModel.toggleSound() },
                onResetProgress = { viewModel.resetProgress() },
                onDismiss = { viewModel.closeSettings() },
            )
        }
    }
}
