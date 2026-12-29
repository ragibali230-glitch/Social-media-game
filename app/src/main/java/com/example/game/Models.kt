package com.example.game

enum class AppCategory(val displayName: String) {
    SOCIAL("Social"),
    AI("AI"),
    MUSIC("Music"),
    OTT("OTT"),
}

enum class AppId {
    INSTAGRAM,
    FACEBOOK,
    TIKTOK,
    YOUTUBE,
    WHATSAPP,
    CHATGPT,
    CLAUDE,
    GEMINI,
    SPOTIFY,
    JIOSAAVN,
    NETFLIX,
    SONYLIV,
}

data class AppInfo(
    val id: AppId,
    val category: AppCategory,
    val realName: String,
    val parodyName: String,
    val topColorArgb: Int,
    val midColorArgb: Int,
    val bottomColorArgb: Int,
    val sideColorArgb: Int,
    val emblemAccentArgb: Int = 0xFFFFFFFF.toInt(),
)

enum class TileRole {
    TARGET,      // Must knock off stage
    BONUS_X2,    // Glowing target tile worth x2 points + combo boost
    SAFE,        // Must keep standing on stage (e.g. AI tiles on Protect AI stages)
    DECOY,       // Neutral distraction block
}

data class TileSpec(
    val id: Int,
    val appId: AppId,
    val x: Float,
    val y: Float,
    val z: Float,
    val yawDeg: Float = 0f,
    val role: TileRole = TileRole.TARGET,
    val halfWidth: Float = 0.50f,
    val halfHeight: Float = 0.50f,
    val halfDepth: Float = 0.24f,
    val mass: Float = 1.2f,
)

data class BarrierSpec(
    val x: Float,
    val y: Float,
    val z: Float,
    val halfWidth: Float,
    val halfHeight: Float,
    val halfDepth: Float,
    val orbitRadius: Float,
    val speedRadPerSec: Float,
    val startAngleRad: Float,
    val spinSelf: Boolean = true,
)

data class LevelDef(
    val number: Int,
    val title: String,
    val missionLabel: String,
    val shots: Int,
    val stageRadius: Float,
    val stageTopY: Float = 0f,
    val tiles: List<TileSpec>,
    val barriers: List<BarrierSpec> = emptyList(),
    val stageRotateSpeedRadPerSec: Float = 0f,
    val bonusOrbAvailable: Boolean = false,
    val protectSafeTiles: Boolean = false,
    val accentColorHex: Long = 0xFF38BDF8,
)

enum class CameraAngle(val label: String) {
    CLASSIC("Classic"),
    DYNAMIC("Dynamic"),
    HIGH("High"),
}

enum class GamePhase {
    START_MENU,
    AIMING,
    SHOT_IN_FLIGHT,
    SETTLING,
    LEVEL_CLEAR,
    LEVEL_FAIL,
}

enum class ToastTone {
    GOOD,
    COMBO,
    BAD,
    INFO,
}

data class FloatingToast(
    val id: Long,
    val text: String,
    val screenXFraction: Float,
    val screenYFraction: Float,
    val tone: ToastTone,
    val ageSec: Float,
    val maxAgeSec: Float = 1.45f,
)

data class TileLabelAnchor(
    val tileId: Int,
    val label: String,
    val screenXFraction: Float,
    val screenYFraction: Float,
    val role: TileRole,
)

data class LevelProgress(
    val unlockedUpTo: Int = 1,
    val starsByLevel: Map<Int, Int> = emptyMap(),
    val highScore: Int = 0,
)

data class GameUiState(
    val phase: GamePhase = GamePhase.START_MENU,
    val currentLevel: Int = 1,
    val levelTitle: String = "",
    val missionLabel: String = "",
    val shotsLeft: Int = 4,
    val totalShots: Int = 4,
    val targetsLeft: Int = 0,
    val totalTargets: Int = 0,
    val safeAlive: Int = 0,
    val protectSafeTiles: Boolean = false,
    val score: Int = 0,
    val comboCount: Int = 0,
    val lastEarnedStars: Int = 0,
    val failReason: String = "",
    val bonusOrbReady: Boolean = false,
    val bonusOrbActive: Boolean = false,
    val soundMuted: Boolean = false,
    val parodyMode: Boolean = false,
    val cameraAngle: CameraAngle = CameraAngle.CLASSIC,
    val progress: LevelProgress = LevelProgress(),
    val showLevelSelect: Boolean = false,
    val showSettings: Boolean = false,
    val isDragging: Boolean = false,
    val dragPowerFraction: Float = 0f,
    val floatingToasts: List<FloatingToast> = emptyList(),
    val labelAnchors: List<TileLabelAnchor> = emptyList(),
)
