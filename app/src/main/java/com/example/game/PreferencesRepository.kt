package com.example.game

import android.content.Context
import android.content.SharedPreferences

class PreferencesRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadProgress(): LevelProgress {
        val unlocked = prefs.getInt(KEY_UNLOCKED, 1).coerceIn(1, Levels.all.size)
        val highScore = prefs.getInt(KEY_HIGH_SCORE, 0)
        val stars = mutableMapOf<Int, Int>()
        for (i in 1..Levels.all.size) {
            val s = prefs.getInt("$KEY_STARS_PREFIX$i", 0)
            if (s > 0) stars[i] = s.coerceIn(1, 3)
        }
        return LevelProgress(unlockedUpTo = unlocked, starsByLevel = stars, highScore = highScore)
    }

    fun recordLevelClear(levelNumber: Int, stars: Int, score: Int): LevelProgress {
        val current = loadProgress()
        val nextUnlocked = maxOf(current.unlockedUpTo, (levelNumber + 1).coerceAtMost(Levels.all.size))
        val prevStars = current.starsByLevel[levelNumber] ?: 0
        val newStars = maxOf(prevStars, stars.coerceIn(1, 3))
        val newHighScore = maxOf(current.highScore, score)
        prefs.edit()
            .putInt(KEY_UNLOCKED, nextUnlocked)
            .putInt("$KEY_STARS_PREFIX$levelNumber", newStars)
            .putInt(KEY_HIGH_SCORE, newHighScore)
            .apply()
        return loadProgress()
    }

    fun isMuted(): Boolean = prefs.getBoolean(KEY_MUTED, false)

    fun setMuted(muted: Boolean) {
        prefs.edit().putBoolean(KEY_MUTED, muted).apply()
    }

    fun isParodyMode(): Boolean = prefs.getBoolean(KEY_PARODY, false)

    fun setParodyMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PARODY, enabled).apply()
    }

    fun resetProgress(): LevelProgress {
        val editor = prefs.edit()
            .putInt(KEY_UNLOCKED, 1)
            .putInt(KEY_HIGH_SCORE, 0)
        for (i in 1..Levels.all.size) {
            editor.remove("$KEY_STARS_PREFIX$i")
        }
        editor.apply()
        return loadProgress()
    }

    companion object {
        private const val PREFS_NAME = "app_smash_3d_prefs"
        private const val KEY_UNLOCKED = "unlocked_up_to"
        private const val KEY_HIGH_SCORE = "high_score"
        private const val KEY_STARS_PREFIX = "stars_level_"
        private const val KEY_MUTED = "sound_muted"
        private const val KEY_PARODY = "parody_mode"
    }
}
