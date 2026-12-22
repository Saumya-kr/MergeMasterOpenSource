package com.mergemaster.game

import android.content.Context

object PrefsManager {
    private const val P = "mm_prefs"
    private fun p(ctx: Context) = ctx.getSharedPreferences(P, Context.MODE_PRIVATE)

    // ── Per-grid best scores ── key: best_4, best_5, best_6, best_8 ──
    fun getBestScore(ctx: Context, gridSize: Int) =
        p(ctx).getInt("best_$gridSize", 0)
    fun saveBestScore(ctx: Context, gridSize: Int, v: Int) =
        p(ctx).edit().putInt("best_$gridSize", v).apply()

    // ── Legacy single-key (kept so old builds don't crash) ────────────
    fun getBestScore(ctx: Context)         = p(ctx).getInt("best", 0)
    fun saveBestScore(ctx: Context, v: Int)= p(ctx).edit().putInt("best", v).apply()

    fun getGridSize(ctx: Context)          = p(ctx).getInt("grid_size", 5)
    fun saveGridSize(ctx: Context, v: Int) = p(ctx).edit().putInt("grid_size", v).apply()

    fun getSoundEnabled(ctx: Context)                      = p(ctx).getBoolean("sound", true)
    fun saveSoundEnabled(ctx: Context, v: Boolean)         = p(ctx).edit().putBoolean("sound", v).apply()

    fun getBgMusicEnabled(ctx: Context)                    = p(ctx).getBoolean("bg_music", true)
    fun saveBgMusicEnabled(ctx: Context, v: Boolean)       = p(ctx).edit().putBoolean("bg_music", v).apply()

    fun getTheme(ctx: Context)                             = p(ctx).getString("theme", "Classic") ?: "Classic"
    fun saveTheme(ctx: Context, v: String)                 = p(ctx).edit().putString("theme", v).apply()

    fun isThemeUnlocked(ctx: Context, name: String): Boolean {
        if (name == "Classic" || name == "Retro") return true
        if (getTheme(ctx) == name) return true
        return p(ctx).getBoolean("theme_unlocked_$name", false)
    }

    fun unlockTheme(ctx: Context, name: String) =
        p(ctx).edit().putBoolean("theme_unlocked_$name", true).apply()

    fun getGamesPlayed(ctx: Context)                       = p(ctx).getInt("games", 0)
    fun incGamesPlayed(ctx: Context)                       = p(ctx).edit().putInt("games", getGamesPlayed(ctx) + 1).apply()
}
