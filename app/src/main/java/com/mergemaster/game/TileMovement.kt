package com.mergemaster.game

/**
 * Computes per-tile slide movements for animation.
 * Given the grid state before and after a move, returns
 * a list of Move objects describing where each tile came from and went to.
 */
object TileMovement {

    data class Move(
        val fromRow: Int, val fromCol: Int,
        val toRow: Int, val toCol: Int,
        val value: Int,
        val fadeOut: Boolean = false   // second tile in a merge fades out at destination
    )

    fun compute(before: Array<IntArray>, after: Array<IntArray>, dir: Direction, size: Int): List<Move> {
        val moves = mutableListOf<Move>()
        when (dir) {
            Direction.LEFT, Direction.RIGHT -> {
                val fwd = dir == Direction.LEFT
                for (r in 0 until size) {
                    val old = scan(before[r], size, fwd)
                    val new_ = scan(after[r], size, fwd)
                    matchHorizontal(r, old, new_, moves)
                }
            }
            Direction.UP, Direction.DOWN -> {
                val fwd = dir == Direction.UP
                for (c in 0 until size) {
                    val col = IntArray(size) { before[it][c] }
                    val newCol = IntArray(size) { after[it][c] }
                    val old = scan(col, size, fwd)
                    val new_ = scan(newCol, size, fwd)
                    matchVertical(c, old, new_, moves)
                }
            }
        }
        return moves
    }

    /** Returns (position, value) pairs in swipe-direction order (non-zero only) */
    private fun scan(row: IntArray, size: Int, forward: Boolean): List<Pair<Int,Int>> {
        val range = if (forward) 0 until size else size-1 downTo 0
        return range.filter { row[it] != 0 }.map { it to row[it] }
    }

    private fun matchHorizontal(row: Int, old: List<Pair<Int,Int>>, new_: List<Pair<Int,Int>>, moves: MutableList<Move>) {
        var oi = 0
        for ((nPos, nVal) in new_) {
            if (oi >= old.size) break
            val (op1, ov1) = old[oi]
            if (oi + 1 < old.size) {
                val (op2, ov2) = old[oi+1]
                if (ov1 + ov2 == nVal) {
                    moves.add(Move(row, op1, row, nPos, ov1))
                    moves.add(Move(row, op2, row, nPos, ov2, true))
                    oi += 2; continue
                }
            }
            moves.add(Move(row, op1, row, nPos, ov1)); oi++
        }
    }

    private fun matchVertical(col: Int, old: List<Pair<Int,Int>>, new_: List<Pair<Int,Int>>, moves: MutableList<Move>) {
        var oi = 0
        for ((nPos, nVal) in new_) {
            if (oi >= old.size) break
            val (op1, ov1) = old[oi]
            if (oi + 1 < old.size) {
                val (op2, ov2) = old[oi+1]
                if (ov1 + ov2 == nVal) {
                    moves.add(Move(op1, col, nPos, col, ov1))
                    moves.add(Move(op2, col, nPos, col, ov2, true))
                    oi += 2; continue
                }
            }
            moves.add(Move(op1, col, nPos, col, ov1)); oi++
        }
    }
}
