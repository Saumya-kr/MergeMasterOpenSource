package com.mergemaster.game

import kotlin.random.Random

enum class Direction { LEFT, RIGHT, UP, DOWN }
data class TilePosition(val row: Int, val col: Int)
data class SpawnEvent(val position: TilePosition, val value: Int)
data class MoveResult(
    val boardChanged: Boolean,
    val scoreGained: Int,
    val mergedPositions: List<TilePosition>,
    val spawnEvent: SpawnEvent?
)

class GameEngine(val gridSize: Int = 4) {
    var grid: Array<IntArray> = Array(gridSize) { IntArray(gridSize) }
    var score: Int = 0
    var bestScore: Int = 0
    var isGameOver: Boolean = false; private set
    var hasWon: Boolean = false; private set
    var undoCount = 1; var shuffleCount = 1; var boostCount = 1
    private var prevGrid: Array<IntArray>? = null
    private var prevScore = 0

    fun reset() {
        grid = Array(gridSize) { IntArray(gridSize) }
        score = 0; isGameOver = false; hasWon = false; prevGrid = null
        undoCount = 1; shuffleCount = 1; boostCount = 1
        spawnTile(); spawnTile()
    }

    fun move(dir: Direction): MoveResult {
        saveState()
        val rotated = rotateFor(grid, dir)
        val mergedRC = mutableListOf<Pair<Int,Int>>(); var gained = 0
        val result = Array(gridSize) { r ->
            val (row, g, cols) = mergeRow(rotated[r])
            gained += g; cols.forEach { c -> mergedRC.add(r to c) }; row
        }
        val final = rotateBack(result, dir)
        val changed = !gridsEqual(grid, final)
        var spawn: SpawnEvent? = null
        val merged: List<TilePosition>
        if (changed) {
            grid = final; score += gained
            if (score > bestScore) bestScore = score
            merged = mergedRC.map { (r,c) -> toOrig(r,c,dir) }
            spawn = spawnTile()
            if (!hasWon) hasWon = checkWin()
            isGameOver = checkGameOver()
        } else merged = emptyList()
        return MoveResult(changed, gained, merged, spawn)
    }

    private fun mergeRow(row: IntArray): Triple<IntArray,Int,List<Int>> {
        var gained = 0; val mc = mutableListOf<Int>()
        val nums = row.filter { it!=0 }.toMutableList(); var i=0
        while (i < nums.size-1) {
            if (nums[i]==nums[i+1]) { nums[i]*=2; gained+=nums[i]; mc.add(i); nums.removeAt(i+1); i++ } else i++
        }
        while (nums.size < gridSize) nums.add(0)
        return Triple(nums.toIntArray(), gained, mc)
    }

    private fun rotateFor(g: Array<IntArray>, d: Direction) = when(d) {
        Direction.LEFT->g.cp(); Direction.RIGHT->r180(g); Direction.UP->rCCW(g); Direction.DOWN->rCW(g)
    }
    private fun rotateBack(g: Array<IntArray>, d: Direction) = when(d) {
        Direction.LEFT->g; Direction.RIGHT->r180(g); Direction.UP->rCW(g); Direction.DOWN->rCCW(g)
    }
    private fun toOrig(r: Int, c: Int, d: Direction) = when(d) {
        Direction.LEFT->TilePosition(r,c); Direction.RIGHT->TilePosition(gridSize-1-r,gridSize-1-c)
        Direction.UP->TilePosition(c,gridSize-1-r); Direction.DOWN->TilePosition(gridSize-1-c,r)
    }
    private fun rCW(g: Array<IntArray>)  = Array(g.size){r->IntArray(g.size){c->g[g.size-1-c][r]}}
    private fun rCCW(g: Array<IntArray>) = Array(g.size){r->IntArray(g.size){c->g[c][g.size-1-r]}}
    private fun r180(g: Array<IntArray>) = rCW(rCW(g))
    private fun Array<IntArray>.cp()     = map{it.clone()}.toTypedArray()

    private fun spawnTile(): SpawnEvent? {
        val empty = (0 until gridSize).flatMap{r->(0 until gridSize).map{c->TilePosition(r,c)}}.filter{grid[it.row][it.col]==0}
        if (empty.isEmpty()) return null
        val pos = empty[Random.nextInt(empty.size)]; val v = if(Random.nextFloat()<0.9f)2 else 4
        grid[pos.row][pos.col]=v; return SpawnEvent(pos,v)
    }
    private fun checkGameOver(): Boolean {
        for(r in grid.indices) for(c in grid[r].indices) {
            if(grid[r][c]==0) return false; val v=grid[r][c]
            if(r+1<gridSize&&grid[r+1][c]==v) return false; if(c+1<gridSize&&grid[r][c+1]==v) return false
        }; return true
    }
    private fun checkWin(): Boolean { for(r in grid.indices) for(c in grid[r].indices) if(grid[r][c]>=2048) return true; return false }

    fun undo(): Boolean {
        if(undoCount<=0||prevGrid==null) return false
        grid=prevGrid!!.map{it.clone()}.toTypedArray(); score=prevScore; isGameOver=false; undoCount--; return true
    }
    fun shuffle(): Boolean {
        if(shuffleCount<=0) return false; saveState()
        val f=grid.flatMap{it.toList()}.toMutableList().also{it.shuffle()}; var i=0
        for(r in grid.indices) for(c in grid[r].indices) grid[r][c]=f[i++]
        shuffleCount--; isGameOver=checkGameOver(); return true
    }
    fun boost(): Boolean {
        if(boostCount<=0) return false; saveState()
        var mv=Int.MAX_VALUE; var mp: TilePosition?=null
        for(r in grid.indices) for(c in grid[r].indices){val v=grid[r][c]; if(v>0&&v<mv){mv=v;mp=TilePosition(r,c)}}
        mp?.let{grid[it.row][it.col]=mv*2; score+=mv; if(score>bestScore)bestScore=score}
        boostCount--; return true
    }

    /** Clears lowest-value tiles after a rewarded ad so the player can continue from Game Over. */
    fun continueAfterGameOver(): Boolean {
        val tiles = mutableListOf<Pair<Int, TilePosition>>()
        for (r in grid.indices) for (c in grid[r].indices) {
            val v = grid[r][c]
            if (v > 0) tiles.add(v to TilePosition(r, c))
        }
        if (tiles.size <= 2) return false
        tiles.shuffle()
        tiles.sortBy { it.first }
        val minClear = (gridSize / 2).coerceAtLeast(2)
        var cleared = 0
        for ((_, pos) in tiles) {
            if (cleared >= minClear && !checkGameOver()) break
            if (tiles.size - cleared <= 2) break
            grid[pos.row][pos.col] = 0
            cleared++
        }
        prevGrid = null
        isGameOver = checkGameOver()
        return !isGameOver
    }

    private fun saveState() { prevGrid=grid.map{it.clone()}.toTypedArray(); prevScore=score }
    private fun gridsEqual(a:Array<IntArray>,b:Array<IntArray>):Boolean{for(r in a.indices) if(!a[r].contentEquals(b[r])) return false; return true}
    fun getGridValue(r:Int,c:Int)=grid[r][c]
    fun setScores(b:Int){bestScore=b}
    fun clearWin(){hasWon=false}
}
