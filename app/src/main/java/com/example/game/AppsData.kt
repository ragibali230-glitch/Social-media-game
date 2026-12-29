package com.example.game

object AppsData {
    val apps: Map<AppId, AppInfo> = mapOf(
        // Social — Red / Pink / Blue glossy
        AppId.INSTAGRAM to AppInfo(
            id = AppId.INSTAGRAM,
            category = AppCategory.SOCIAL,
            realName = "Instagram",
            parodyName = "InstaReelz",
            topColorArgb = 0xFF833AB4.toInt(),
            midColorArgb = 0xFFE1306C.toInt(),
            bottomColorArgb = 0xFFFCAF45.toInt(),
            sideColorArgb = 0xFFC13584.toInt(),
        ),
        AppId.FACEBOOK to AppInfo(
            id = AppId.FACEBOOK,
            category = AppCategory.SOCIAL,
            realName = "Facebook",
            parodyName = "ScrollBook",
            topColorArgb = 0xFF2563EB.toInt(),
            midColorArgb = 0xFF1877F2.toInt(),
            bottomColorArgb = 0xFF0C4A9E.toInt(),
            sideColorArgb = 0xFF1D4ED8.toInt(),
        ),
        AppId.TIKTOK to AppInfo(
            id = AppId.TIKTOK,
            category = AppCategory.SOCIAL,
            realName = "TikTok",
            parodyName = "TickLoop",
            topColorArgb = 0xFF1F2937.toInt(),
            midColorArgb = 0xFF0F172A.toInt(),
            bottomColorArgb = 0xFF05070E.toInt(),
            sideColorArgb = 0xFFFE2C55.toInt(),
            emblemAccentArgb = 0xFF25F4EE.toInt(),
        ),
        AppId.YOUTUBE to AppInfo(
            id = AppId.YOUTUBE,
            category = AppCategory.SOCIAL,
            realName = "YouTube",
            parodyName = "LoopTube",
            topColorArgb = 0xFFFF3344.toInt(),
            midColorArgb = 0xFFEF1D25.toInt(),
            bottomColorArgb = 0xFFB91C1C.toInt(),
            sideColorArgb = 0xFFDC2626.toInt(),
        ),
        AppId.WHATSAPP to AppInfo(
            id = AppId.WHATSAPP,
            category = AppCategory.SOCIAL,
            realName = "WhatsApp",
            parodyName = "PingChat",
            topColorArgb = 0xFF4ADE80.toInt(),
            midColorArgb = 0xFF25D366.toInt(),
            bottomColorArgb = 0xFF128C7E.toInt(),
            sideColorArgb = 0xFF16A34A.toInt(),
        ),

        // AI — Teal / Emerald / Amber glossy
        AppId.CHATGPT to AppInfo(
            id = AppId.CHATGPT,
            category = AppCategory.AI,
            realName = "ChatGPT",
            parodyName = "BrainBot",
            topColorArgb = 0xFF2DD4BF.toInt(),
            midColorArgb = 0xFF10A37F.toInt(),
            bottomColorArgb = 0xFF065F46.toInt(),
            sideColorArgb = 0xFF0D9488.toInt(),
        ),
        AppId.CLAUDE to AppInfo(
            id = AppId.CLAUDE,
            category = AppCategory.AI,
            realName = "Claude",
            parodyName = "ThinkPal",
            topColorArgb = 0xFFF59E0B.toInt(),
            midColorArgb = 0xFFD97757.toInt(),
            bottomColorArgb = 0xFF9A3412.toInt(),
            sideColorArgb = 0xFFC2410C.toInt(),
        ),
        AppId.GEMINI to AppInfo(
            id = AppId.GEMINI,
            category = AppCategory.AI,
            realName = "Gemini",
            parodyName = "StarMind",
            topColorArgb = 0xFF60A5FA.toInt(),
            midColorArgb = 0xFF6366F1.toInt(),
            bottomColorArgb = 0xFF0EA5E9.toInt(),
            sideColorArgb = 0xFF4F46E5.toInt(),
        ),

        // Music — Green / Cyan glossy
        AppId.SPOTIFY to AppInfo(
            id = AppId.SPOTIFY,
            category = AppCategory.MUSIC,
            realName = "Spotify",
            parodyName = "Beatify",
            topColorArgb = 0xFF4ADE80.toInt(),
            midColorArgb = 0xFF1DB954.toInt(),
            bottomColorArgb = 0xFF14532D.toInt(),
            sideColorArgb = 0xFF15803D.toInt(),
        ),
        AppId.JIOSAAVN to AppInfo(
            id = AppId.JIOSAAVN,
            category = AppCategory.MUSIC,
            realName = "JioSaavn",
            parodyName = "GaanaBox",
            topColorArgb = 0xFF22D3EE.toInt(),
            midColorArgb = 0xFF2BC5B4.toInt(),
            bottomColorArgb = 0xFF0E7490.toInt(),
            sideColorArgb = 0xFF0891B2.toInt(),
        ),

        // OTT — Crimson / Violet glossy
        AppId.NETFLIX to AppInfo(
            id = AppId.NETFLIX,
            category = AppCategory.OTT,
            realName = "Netflix",
            parodyName = "BingeFlix",
            topColorArgb = 0xFFFF2E3B.toInt(),
            midColorArgb = 0xFFE50914.toInt(),
            bottomColorArgb = 0xFF7F1D1D.toInt(),
            sideColorArgb = 0xFFB91C1C.toInt(),
        ),
        AppId.SONYLIV to AppInfo(
            id = AppId.SONYLIV,
            category = AppCategory.OTT,
            realName = "SonyLIV",
            parodyName = "DramaLIV",
            topColorArgb = 0xFFA855F7.toInt(),
            midColorArgb = 0xFF6D28D9.toInt(),
            bottomColorArgb = 0xFF312E81.toInt(),
            sideColorArgb = 0xFF5B21B6.toInt(),
        ),
    )

    fun get(id: AppId): AppInfo = apps.getValue(id)

    fun displayName(id: AppId, parodyMode: Boolean): String {
        val info = get(id)
        return if (parodyMode) info.parodyName else info.realName
    }

    val targetHitLines = listOf(
        "3 ghante bach gaye!",
        "Notification khatam!",
        "Reel band!",
        "Focus OP!",
        "Dopamine detox!",
        "Seedha padhai!",
    )

    val bonusHitLines = listOf(
        "DOUBLE FOCUS x2!",
        "Algorithm destroyed!",
        "Super Smash!",
    )

    val safeHitLines = listOf(
        "Arre! Homework kaise hoga?",
        "AI bhaiya ko kyun mara!",
        "Oops! Galat tile!",
    )

    val explosionLines = listOf(
        "DHAMAKA FOCUS BOMB!",
        "Distraction wiped out!",
    )
}
