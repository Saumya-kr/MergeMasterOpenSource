package com.mergemaster.game.theme

import android.graphics.Color

data class TileStyle(val bgColor: Int, val textColor: Int)

interface TileTheme {
    val name: String
    fun getStyle(value: Int): TileStyle
    fun boardBg(): Int
    fun emptyTileBg(): Int
}

/** Classic 2048 warm color palette — matches reference screenshots */
object DefaultTheme : TileTheme {
    override val name = "Classic"
    private val dark = Color.parseColor("#4A3525")
    private val light = Color.WHITE
    private val map = mapOf(
        0    to TileStyle(Color.parseColor("#D6C5B3"), dark),
        2    to TileStyle(Color.parseColor("#FBF5EF"), dark),
        4    to TileStyle(Color.parseColor("#F3DFD0"), dark),
        8    to TileStyle(Color.parseColor("#F59868"), light),
        16   to TileStyle(Color.parseColor("#F27B55"), light),
        32   to TileStyle(Color.parseColor("#ED5D47"), light),
        64   to TileStyle(Color.parseColor("#E63D2E"), light),
        128  to TileStyle(Color.parseColor("#F0C655"), light),
        256  to TileStyle(Color.parseColor("#EDC042"), light),
        512  to TileStyle(Color.parseColor("#E8B92E"), light),
        1024 to TileStyle(Color.parseColor("#E3B01B"), light),
        2048 to TileStyle(Color.parseColor("#DEAA08"), light),
        4096 to TileStyle(Color.parseColor("#7DC959"), light),
        8192 to TileStyle(Color.parseColor("#5DBB48"), light),
        16384 to TileStyle(Color.parseColor("#46A334"), light),
        32768 to TileStyle(Color.parseColor("#3C8DBC"), light),
        65536 to TileStyle(Color.parseColor("#5A5255"), light)
    )
    override fun getStyle(v: Int) = map[v]
        ?: map.entries.filter{it.key in 1..v}.maxByOrNull{it.key}?.value
        ?: TileStyle(Color.parseColor("#3C3A32"), light)
    override fun boardBg()     = Color.parseColor("#E4D8CD")
    override fun emptyTileBg() = Color.parseColor("#D6C5B3")
}

/** Retro Theme */
object RetroTheme : TileTheme {
    override val name = "Retro"
    private val dark = Color.parseColor("#3B2E2A")
    private val light = Color.parseColor("#E6DAC3")
    private val map = mapOf(
        0    to TileStyle(Color.parseColor("#A89F91"), dark),
        2    to TileStyle(Color.parseColor("#D9CBB0"), dark),
        4    to TileStyle(Color.parseColor("#CFBA99"), dark),
        8    to TileStyle(Color.parseColor("#D48F57"), light),
        16   to TileStyle(Color.parseColor("#CC6A43"), light),
        32   to TileStyle(Color.parseColor("#B34C36"), light),
        64   to TileStyle(Color.parseColor("#A33624"), light),
        128  to TileStyle(Color.parseColor("#C4A856"), light),
        256  to TileStyle(Color.parseColor("#B89B45"), light),
        512  to TileStyle(Color.parseColor("#A88A33"), light),
        1024 to TileStyle(Color.parseColor("#997A24"), light),
        2048 to TileStyle(Color.parseColor("#8A6B1A"), light),
        4096 to TileStyle(Color.parseColor("#5A8C4B"), light),
        8192 to TileStyle(Color.parseColor("#447336"), light),
        16384 to TileStyle(Color.parseColor("#335C24"), light),
        32768 to TileStyle(Color.parseColor("#416E8C"), light)
    )
    override fun getStyle(v: Int) = map[v] ?: map.entries.filter{it.key in 1..v}.maxByOrNull{it.key}?.value ?: TileStyle(Color.parseColor("#2A2421"), light)
    override fun boardBg()     = Color.parseColor("#877A69")
    override fun emptyTileBg() = Color.parseColor("#A89F91")
}

/** Anime Theme */
object AnimeTheme : TileTheme {
    override val name = "Anime"
    private val dark = Color.parseColor("#64597F")
    private val light = Color.WHITE
    private val map = mapOf(
        0    to TileStyle(Color.parseColor("#EADBF2"), dark),
        2    to TileStyle(Color.parseColor("#FBF5FF"), dark),
        4    to TileStyle(Color.parseColor("#F3DFEA"), dark),
        8    to TileStyle(Color.parseColor("#F6A885"), light),
        16   to TileStyle(Color.parseColor("#ED9AB2"), light),
        32   to TileStyle(Color.parseColor("#DF7A9A"), light),
        64   to TileStyle(Color.parseColor("#D65A7C"), light),
        128  to TileStyle(Color.parseColor("#F4C15A"), light),
        256  to TileStyle(Color.parseColor("#EBB143"), light),
        512  to TileStyle(Color.parseColor("#E3A12D"), light),
        1024 to TileStyle(Color.parseColor("#D99119"), light),
        2048 to TileStyle(Color.parseColor("#CE810A"), light),
        4096 to TileStyle(Color.parseColor("#A8CE9A"), light),
        8192 to TileStyle(Color.parseColor("#8AB87A"), light),
        16384 to TileStyle(Color.parseColor("#6DA35D"), light),
        32768 to TileStyle(Color.parseColor("#8DB6D5"), light)
    )
    override fun getStyle(v: Int) = map[v] ?: map.entries.filter{it.key in 1..v}.maxByOrNull{it.key}?.value ?: TileStyle(Color.parseColor("#887AB0"), light)
    override fun boardBg()     = Color.parseColor("#D7CFE3")
    override fun emptyTileBg() = Color.parseColor("#EADBF2")
}

/** Sketch Theme */
object SketchTheme : TileTheme {
    override val name = "Sketch"
    private val dark = Color.parseColor("#333333")
    private val light = Color.parseColor("#333333") // Sketch theme uses dark text for everything
    private val map = mapOf(
        0    to TileStyle(Color.WHITE, dark),
        2    to TileStyle(Color.WHITE, dark)
    )
    // Sketch overrides everything to White BG, Dark Text.
    override fun getStyle(v: Int) = TileStyle(Color.WHITE, dark)
    override fun boardBg()     = Color.WHITE
    override fun emptyTileBg() = Color.WHITE
}

object ThemeManager {
    private val all = listOf<TileTheme>(DefaultTheme, RetroTheme, AnimeTheme, SketchTheme)
    var current: TileTheme = DefaultTheme; private set
    fun set(name: String) { current = all.find{it.name==name} ?: DefaultTheme }
    fun names() = all.map{it.name}
}
