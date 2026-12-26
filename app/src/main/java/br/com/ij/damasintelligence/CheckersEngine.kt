package br.com.ij.damasintelligence

object CheckersEngine {
    data class Move(val path: List<Pair<Int, Int>>) {
        val from get() = path.first()
        val to get() = path.last()
        val captures: Int get() = path.size - 1
        override fun toString(): String = path.joinToString(" -> ") { "(" + (it.first + 1) + "," + (it.second + 1) + ")" }
    }

    fun initialBoard(): Array<IntArray> = Array(8) { r ->
        IntArray(8) { c ->
            if ((r + c) % 2 == 1 && r < 3) -1
            else if ((r + c) % 2 == 1 && r > 4) 1 else 0
        }
    }

    fun legalMoves(board: Array<IntArray>, side: Int = 1): List<Move> {
        val captures = mutableListOf<Move>()
        for (r in 0..7) for (c in 0..7) if (board[r][c] * side > 0)
            collectCaptures(board, r, c, side, listOf(r to c), captures)
        if (captures.isNotEmpty()) return captures
        val result = mutableListOf<Move>()
        for (r in 0..7) for (c in 0..7) {
            val piece = board[r][c]
            if (piece * side <= 0) continue
            for (dr in directions(piece)) for (dc in listOf(-1, 1)) {
                val nr = r + dr; val nc = c + dc
                if (inside(nr, nc) && board[nr][nc] == 0) result += Move(listOf(r to c, nr to nc))
            }
        }
        return result
    }

    private fun collectCaptures(board: Array<IntArray>, r: Int, c: Int, side: Int, path: List<Pair<Int, Int>>, out: MutableList<Move>) {
        val piece = board[r][c]
        var extended = false
        for (dr in directions(piece)) for (dc in listOf(-1, 1)) {
            val mr = r + dr; val mc = c + dc; val nr = r + 2 * dr; val nc = c + 2 * dc
            if (!inside(nr, nc) || !inside(mr, mc)) continue
            if (board[mr][mc] * side < 0 && board[nr][nc] == 0) {
                extended = true
                val next = copyBoard(board)
                next[r][c] = 0; next[mr][mc] = 0
                val promotes = kotlin.math.abs(piece) == 1 && ((side == 1 && nr == 0) || (side == -1 && nr == 7))
                next[nr][nc] = if (promotes) 2 * side else piece
                val nextPath = path + (nr to nc)
                if (promotes) out += Move(nextPath) else collectCaptures(next, nr, nc, side, nextPath, out)
            }
        }
        if (!extended && path.size > 1) out += Move(path)
    }

    fun apply(board: Array<IntArray>, move: Move): Array<IntArray> {
        val next = copyBoard(board)
        val (sr, sc) = move.from
        var piece = next[sr][sc]
        next[sr][sc] = 0
        for (i in 1 until move.path.size) {
            val (pr, pc) = move.path[i - 1]; val (r, c) = move.path[i]
            if (kotlin.math.abs(r - pr) == 2) next[(r + pr) / 2][(c + pc) / 2] = 0
        }
        val (r, c) = move.to
        if (piece == 1 && r == 0) piece = 2
        if (piece == -1 && r == 7) piece = -2
        next[r][c] = piece
        return next
    }

    fun bestMove(board: Array<IntArray>, side: Int = 1, depth: Int = 5): Move? {
        val moves = legalMoves(board, side)
        if (moves.isEmpty()) return null
        var best = moves.first(); var bestScore = Int.MIN_VALUE
        for (move in moves) {
            val score = -search(apply(board, move), -side, depth - 1, Int.MIN_VALUE + 1, Int.MAX_VALUE)
            if (score > bestScore) { bestScore = score; best = move }
        }
        return best
    }

    private fun search(board: Array<IntArray>, side: Int, depth: Int, alphaIn: Int, beta: Int): Int {
        if (depth <= 0) return evaluate(board, side)
        val moves = legalMoves(board, side)
        if (moves.isEmpty()) return -10000 - depth
        var alpha = alphaIn; var best = Int.MIN_VALUE
        for (move in moves) {
            val score = -search(apply(board, move), -side, depth - 1, -beta, -alpha)
            best = maxOf(best, score); alpha = maxOf(alpha, score)
            if (alpha >= beta) break
        }
        return best
    }

    private fun evaluate(board: Array<IntArray>, side: Int): Int {
        var score = 0
        for (r in 0..7) for (c in 0..7) {
            val p = board[r][c]
            if (p == 0) continue
            val value = if (kotlin.math.abs(p) == 2) 185 else 100 + if (p > 0) (7 - r) * 3 else r * 3
            val center = if (r in 2..5 && c in 2..5) 5 else 0
            score += (if (p * side > 0) 1 else -1) * (value + center)
        }
        return score
    }

    private fun directions(piece: Int): List<Int> = if (kotlin.math.abs(piece) == 2) listOf(-1, 1) else listOf(if (piece > 0) -1 else 1)
    private fun inside(r: Int, c: Int) = r in 0..7 && c in 0..7
    fun copyBoard(board: Array<IntArray>) = Array(8) { board[it].clone() }
}
