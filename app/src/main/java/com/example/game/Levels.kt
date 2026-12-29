package com.example.game

object Levels {
    const val STAGE_CENTER_Z = -2.6f

    val all: List<LevelDef> by lazy {
        listOf(
            level1ReelDetox(),
            level2NightBingeBreaker(),
            level3AiKoBachao(),
            level4GaanaBandKaro(),
            level5AlgorithmPyramid(),
            level6FinalExamBoss(),
        )
    }

    fun get(number: Int): LevelDef = all.find { it.number == number } ?: all.first()

    // 1. "Reel Detox" — Knock off all Social tiles (4 shots)
    private fun level1ReelDetox(): LevelDef {
        val z = STAGE_CENTER_Z
        val tiles = listOf(
            // Bottom row (3 wide)
            TileSpec(1, AppId.INSTAGRAM, -1.18f, 0.50f, z, role = TileRole.TARGET),
            TileSpec(2, AppId.FACEBOOK, 0.00f, 0.50f, z, role = TileRole.TARGET),
            TileSpec(3, AppId.WHATSAPP, 1.18f, 0.50f, z, role = TileRole.TARGET),
            // Second row (2)
            TileSpec(4, AppId.TIKTOK, -0.58f, 1.50f, z, role = TileRole.TARGET),
            TileSpec(5, AppId.YOUTUBE, 0.58f, 1.50f, z, role = TileRole.TARGET),
            // Crown tile
            TileSpec(6, AppId.INSTAGRAM, 0.00f, 2.50f, z, role = TileRole.TARGET),
        )
        return LevelDef(
            number = 1,
            title = "Reel Detox",
            missionLabel = "Knock off all Social tiles",
            shots = 4,
            stageRadius = 3.65f,
            tiles = tiles,
            accentColorHex = 0xFFFF4F79,
        )
    }

    // 2. "Night Binge Breaker" — Topple the OTT tower (Netflix & SonyLIV) in 3 shots
    private fun level2NightBingeBreaker(): LevelDef {
        val z = STAGE_CENTER_Z
        val tiles = listOf(
            // Left pillar
            TileSpec(1, AppId.NETFLIX, -0.82f, 0.50f, z + 0.12f, role = TileRole.TARGET),
            TileSpec(2, AppId.SONYLIV, -0.82f, 1.50f, z + 0.12f, role = TileRole.TARGET),
            TileSpec(3, AppId.NETFLIX, -0.82f, 2.50f, z + 0.12f, role = TileRole.TARGET),
            // Right pillar
            TileSpec(4, AppId.SONYLIV, 0.82f, 0.50f, z - 0.12f, role = TileRole.TARGET),
            TileSpec(5, AppId.NETFLIX, 0.82f, 1.50f, z - 0.12f, role = TileRole.TARGET),
            TileSpec(6, AppId.SONYLIV, 0.82f, 2.50f, z - 0.12f, role = TileRole.TARGET),
            // Top bridge
            TileSpec(7, AppId.NETFLIX, 0.00f, 3.50f, z, role = TileRole.TARGET, halfWidth = 0.72f),
        )
        return LevelDef(
            number = 2,
            title = "Night Binge Breaker",
            missionLabel = "Topple the OTT tower",
            shots = 3,
            stageRadius = 3.70f,
            tiles = tiles,
            accentColorHex = 0xFFE50914,
        )
    }

    // 3. "AI Ko Bachao!" — Smash Social tiles while keeping AI tiles standing!
    private fun level3AiKoBachao(): LevelDef {
        val z = STAGE_CENTER_Z
        val tiles = listOf(
            // AI Safe Trio positioned along the sides & rear center
            TileSpec(1, AppId.CHATGPT, -2.05f, 0.50f, z - 0.60f, yawDeg = 14f, role = TileRole.SAFE, mass = 1.9f),
            TileSpec(2, AppId.CLAUDE, 2.05f, 0.50f, z - 0.60f, yawDeg = -14f, role = TileRole.SAFE, mass = 1.9f),
            TileSpec(3, AppId.GEMINI, 0.00f, 0.50f, z - 1.55f, role = TileRole.SAFE, mass = 1.9f),
            // Social target cluster in front center
            TileSpec(4, AppId.INSTAGRAM, -0.62f, 0.50f, z + 0.65f, role = TileRole.TARGET, mass = 1.0f),
            TileSpec(5, AppId.TIKTOK, 0.62f, 0.50f, z + 0.65f, role = TileRole.TARGET, mass = 1.0f),
            TileSpec(6, AppId.YOUTUBE, 0.00f, 1.50f, z + 0.65f, role = TileRole.TARGET, mass = 1.0f),
            TileSpec(7, AppId.FACEBOOK, 0.00f, 2.50f, z + 0.65f, role = TileRole.TARGET, mass = 0.95f),
        )
        return LevelDef(
            number = 3,
            title = "AI Ko Bachao!",
            missionLabel = "Smash Social, keep AI safe!",
            shots = 4,
            stageRadius = 3.95f,
            tiles = tiles,
            protectSafeTiles = true,
            accentColorHex = 0xFF14B8A6,
        )
    }

    // 4. "Gaana Band Karo" — Clear Music + OTT stacked pillars around rotating barriers (4 shots)
    private fun level4GaanaBandKaro(): LevelDef {
        val z = STAGE_CENTER_Z
        val tiles = listOf(
            // Left Music pillar
            TileSpec(1, AppId.SPOTIFY, -1.55f, 0.50f, z, role = TileRole.TARGET),
            TileSpec(2, AppId.JIOSAAVN, -1.55f, 1.50f, z, role = TileRole.TARGET),
            TileSpec(3, AppId.SPOTIFY, -1.55f, 2.50f, z, role = TileRole.TARGET),
            // Right Music pillar
            TileSpec(4, AppId.JIOSAAVN, 1.55f, 0.50f, z, role = TileRole.TARGET),
            TileSpec(5, AppId.SPOTIFY, 1.55f, 1.50f, z, role = TileRole.TARGET),
            TileSpec(6, AppId.JIOSAAVN, 1.55f, 2.50f, z, role = TileRole.TARGET),
            // Center OTT pillar
            TileSpec(7, AppId.NETFLIX, 0.00f, 0.50f, z - 0.55f, role = TileRole.TARGET),
            TileSpec(8, AppId.SONYLIV, 0.00f, 1.50f, z - 0.55f, role = TileRole.TARGET),
        )
        val barriers = listOf(
            BarrierSpec(
                x = 0.0f,
                y = 1.15f,
                z = z + 1.55f,
                halfWidth = 0.92f,
                halfHeight = 0.24f,
                halfDepth = 0.16f,
                orbitRadius = 0.0f,
                speedRadPerSec = 1.25f,
                startAngleRad = 0.2f,
                spinSelf = true,
            ),
            BarrierSpec(
                x = 0.0f,
                y = 1.65f,
                z = z,
                halfWidth = 0.65f,
                halfHeight = 0.20f,
                halfDepth = 0.15f,
                orbitRadius = 2.45f,
                speedRadPerSec = -0.85f,
                startAngleRad = 1.4f,
                spinSelf = false,
            ),
        )
        return LevelDef(
            number = 4,
            title = "Gaana Band Karo",
            missionLabel = "Clear Music + OTT pillars",
            shots = 4,
            stageRadius = 4.10f,
            tiles = tiles,
            barriers = barriers,
            accentColorHex = 0xFF22D3EE,
        )
    }

    // 5. "Algorithm Pyramid" — Massive pyramid of all categories; glowing target tiles for x2 combo (5 shots)
    private fun level5AlgorithmPyramid(): LevelDef {
        val z = STAGE_CENTER_Z
        val tiles = listOf(
            // Row 1 (4 base tiles)
            TileSpec(1, AppId.INSTAGRAM, -1.77f, 0.50f, z, role = TileRole.TARGET),
            TileSpec(2, AppId.FACEBOOK, -0.59f, 0.50f, z, role = TileRole.TARGET),
            TileSpec(3, AppId.SPOTIFY, 0.59f, 0.50f, z, role = TileRole.TARGET),
            TileSpec(4, AppId.NETFLIX, 1.77f, 0.50f, z, role = TileRole.TARGET),
            // Row 2 (3 tiles)
            TileSpec(5, AppId.TIKTOK, -1.18f, 1.50f, z, role = TileRole.BONUS_X2),
            TileSpec(6, AppId.SONYLIV, 0.00f, 1.50f, z, role = TileRole.TARGET),
            TileSpec(7, AppId.JIOSAAVN, 1.18f, 1.50f, z, role = TileRole.BONUS_X2),
            // Row 3 (2 tiles)
            TileSpec(8, AppId.YOUTUBE, -0.59f, 2.50f, z, role = TileRole.TARGET),
            TileSpec(9, AppId.WHATSAPP, 0.59f, 2.50f, z, role = TileRole.TARGET),
            // Apex glowing x2 target
            TileSpec(10, AppId.GEMINI, 0.00f, 3.50f, z, role = TileRole.BONUS_X2),
        )
        return LevelDef(
            number = 5,
            title = "Algorithm Pyramid",
            missionLabel = "Hit glowing x2 targets & clear all!",
            shots = 5,
            stageRadius = 4.25f,
            tiles = tiles,
            accentColorHex = 0xFFFBBF24,
        )
    }

    // 6. "Final Exam Boss" — Tall rotating multi-tier stage with Safe AI tiles, Targets, and Explosive Bonus Orb!
    private fun level6FinalExamBoss(): LevelDef {
        val z = STAGE_CENTER_Z
        val tiles = listOf(
            // Outer front ring targets
            TileSpec(1, AppId.INSTAGRAM, -1.25f, 0.50f, z + 1.00f, yawDeg = 18f, role = TileRole.TARGET),
            TileSpec(2, AppId.TIKTOK, 0.00f, 0.50f, z + 1.25f, role = TileRole.BONUS_X2),
            TileSpec(3, AppId.YOUTUBE, 1.25f, 0.50f, z + 1.00f, yawDeg = -18f, role = TileRole.TARGET),
            // Mid tier towers
            TileSpec(4, AppId.NETFLIX, -1.05f, 0.50f, z - 0.15f, role = TileRole.TARGET),
            TileSpec(5, AppId.SPOTIFY, -1.05f, 1.50f, z - 0.15f, role = TileRole.TARGET),
            TileSpec(6, AppId.SONYLIV, 1.05f, 0.50f, z - 0.15f, role = TileRole.TARGET),
            TileSpec(7, AppId.JIOSAAVN, 1.05f, 1.50f, z - 0.15f, role = TileRole.TARGET),
            // Center Boss stack
            TileSpec(8, AppId.FACEBOOK, 0.00f, 0.50f, z - 0.15f, role = TileRole.TARGET),
            TileSpec(9, AppId.WHATSAPP, 0.00f, 1.50f, z - 0.15f, role = TileRole.TARGET),
            TileSpec(10, AppId.NETFLIX, 0.00f, 2.50f, z - 0.15f, role = TileRole.BONUS_X2),
            TileSpec(11, AppId.INSTAGRAM, 0.00f, 3.50f, z - 0.15f, role = TileRole.BONUS_X2),
            // Guarded Safe AI tiles on the back flank
            TileSpec(12, AppId.CHATGPT, -2.15f, 0.50f, z - 1.35f, yawDeg = 22f, role = TileRole.SAFE, mass = 2.0f),
            TileSpec(13, AppId.CLAUDE, 2.15f, 0.50f, z - 1.35f, yawDeg = -22f, role = TileRole.SAFE, mass = 2.0f),
        )
        return LevelDef(
            number = 6,
            title = "Final Exam Boss",
            missionLabel = "Use Bonus Orb • Keep AI safe!",
            shots = 5,
            stageRadius = 4.45f,
            tiles = tiles,
            stageRotateSpeedRadPerSec = 0.24f,
            bonusOrbAvailable = true,
            protectSafeTiles = true,
            accentColorHex = 0xFFA78BFA,
        )
    }
}
