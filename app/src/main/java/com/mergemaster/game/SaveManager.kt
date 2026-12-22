package com.mergemaster.game

import android.content.Context
import org.json.JSONArray; import org.json.JSONObject

object SaveManager {
    private const val P = "mm_save"
    private fun p(ctx: Context) = ctx.getSharedPreferences(P, Context.MODE_PRIVATE)

    // Each grid size gets its own save slot key
    private fun key(gridSize: Int) = "save_$gridSize"

    fun save(ctx: Context, engine: GameEngine) {
        val g = JSONArray()
        for(r in 0 until engine.gridSize){
            val row = JSONArray()
            for(c in 0 until engine.gridSize) row.put(engine.getGridValue(r,c))
            g.put(row)
        }
        val obj = JSONObject().apply {
            put("grid",    g)
            put("score",   engine.score)
            put("gridSize",engine.gridSize)
            put("undo",    engine.undoCount)
            put("shuffle", engine.shuffleCount)
            put("boost",   engine.boostCount)
        }
        p(ctx).edit().putString(key(engine.gridSize), obj.toString()).apply()
    }

    /** Returns true if a non-empty save exists for the given grid size. */
    fun hasSave(ctx: Context, gridSize: Int): Boolean {
        val str = p(ctx).getString(key(gridSize), null) ?: return false
        return str.isNotEmpty()
    }

    /** Legacy overload — checks ANY save exists (used internally). */
    fun hasSave(ctx: Context) = listOf(4, 5, 6, 8).any { hasSave(ctx, it) }

    fun load(ctx: Context, engine: GameEngine): Boolean {
        val str = p(ctx).getString(key(engine.gridSize), null) ?: return false
        return try {
            val obj = JSONObject(str)
            if (obj.getInt("gridSize") != engine.gridSize) return false
            val jg = obj.getJSONArray("grid")
            for(r in 0 until engine.gridSize)
                for(c in 0 until engine.gridSize)
                    engine.grid[r][c] = jg.getJSONArray(r).getInt(c)
            engine.score        = obj.getInt("score")
            engine.undoCount    = obj.optInt("undo",    1)
            engine.shuffleCount = obj.optInt("shuffle", 1)
            engine.boostCount   = obj.optInt("boost",   1)
            true
        } catch(_: Exception){ false }
    }

    /** Clears only the save for the specified grid size. */
    fun clear(ctx: Context, gridSize: Int) =
        p(ctx).edit().remove(key(gridSize)).apply()

    /** Clears all saves across all grid sizes. */
    fun clearAll(ctx: Context) =
        listOf(4, 5, 6, 8).forEach { clear(ctx, it) }

    /** Legacy: kept for compatibility — clears the currently-selected size. */
    fun clear(ctx: Context) = p(ctx).edit()
        .remove("save_4").remove("save_5").remove("save_6")
        .remove("save")   // also wipe old single-slot saves
        .apply()

    fun getSavedGridSize(ctx: Context): Int = 4 // no longer meaningful; kept for compatibility
}

