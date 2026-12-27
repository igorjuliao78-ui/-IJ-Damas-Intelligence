package br.com.ij.damasintelligence

/**
 * Brazilian draughts (8x8): mandatory capture, majority rule, men capture
 * forward/backward, flying kings. 0 empty, 1 green man, 2 green king,
 * -1 orange man, -2 orange king.
 */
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
        if (captures.isNotEmpty()) {
            val maxCapture = captures.maxOf { it.captures }
            return captures.filter { it.captures == maxCapture }
        }
        val result = mutableListOf<Move>()
        for (r in 0..7) for (c in 0..7) {
            val piece = board[r][c]
            if (piece * side <= 0) continue
            if (kotlin.math.abs(piece) == 1) {
                val dr = if (side == 1) -1 else 1
                for (dc in listOf(-1, 1)) {
                    val nr = r + dr; val nc = c + dc
                    if (inside(nr, nc) && board[nr][nc] == 0) result += Move(listOf(r to c, nr to nc))
                }
            } else {
                for ((dr, dc) in diagonals) {
                    var nr = r + dr; var nc = c + dc
                    while (inside(nr, nc) && board[nr][nc] == 0) {
                        result += Move(listOf(r to c, nr to nc))
                        nr += dr; nc += dc
                    }
                }
            }
        }
        return result
    }

    private val diagonals = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)

    private fun collectCaptures(board: Array<IntArray>, r: Int, c: Int, side: Int, path: List<Pair<Int, Int>>, out: MutableList<Move>) {
        val piece = board[r][c]
        var extended = false
        if (kotlin.math.abs(piece) == 1) {
            for ((dr, dc) in diagonals) {
                val mr = r + dr; val mc = c + dc
                val nr = r + 2 * dr; val nc = c + 2 * dc
                if (!inside(nr, nc) || board[mr][mc] * side >= 0 || board[nr][nc] != 0) continue
                extended = true
                val next = copyBoard(board)
                next[r][c] = 0; next[mr][mc] = 0; next[nr][nc] = piece
                collectCaptures(next, nr, nc, side, path + (nr to nc), out)
            }
        } else {
            for ((dr, dc) in diagonals) {
                var mr = r + dr; var mc = c + dc
                while (inside(mr, mc) && board[mr][mc] == 0) { mr += dr; mc += dc }
                if (!inside(mr, mc) || board[mr][mc] * side >= 0) continue
                val capturedR = mr; val capturedC = mc
                var nr = mr + dr; var nc = mc + dc
                while (inside(nr, nc) && board[nr][nc] == 0) {
                    extended = true
                    val next = copyBoard(board)
                    next[r][c] = 0; next[capturedR][capturedC] = 0; next[nr][nc] = piece
                    collectCaptures(next, nr, nc, side, path + (nr to nc), out)
                    nr += dr; nc += dc
                }
            }
        }
        if (!extended && path.size > 1) out += Move(path)
    }

    fun apply(board: Array<IntArray>, move: Move): Array<IntArray> {
        val next = copyBoard(board)
        val (sr, sc) = move.from
        val piece = next[sr][sc]
        next[sr][sc] = 0
        for (i in 1 until move.path.size) {
            val (pr, pc) = move.path[i - 1]
            val (r, c) = move.path[i]
            val dr = (r - pr).compareTo(0)
            val dc = (c - pc).compareTo(0)
            var cr = pr + dr; var cc = pc + dc
            while (cr != r && cc != c) {
                if (next[cr][cc] != 0) { next[cr][cc] = 0; break }
                cr += dr; cc += dc
            }
        }
        val (er, ec) = move.to
        val finalPiece = if (piece == 1 && er == 0) 2 else if (piece == -1 && er == 7) -2 else piece
        next[er][ec] = finalPiece
        return next
    }

    /**
     * Retorna as melhores alternativas em ordem de avaliação.
     * A pontuação é calculada sempre do ponto de vista do lado que vai jogar.
     */
    fun rankedMoves(
        board: Array<IntArray>,
        side: Int = 1,
        depth: Int = 5,
        limit: Int = 3
    ): List<Move> {
        if (limit <= 0) return emptyList()
        return legalMoves(board, side)
            .map { move ->
                val score = -search(
                    apply(board, move), -side, depth - 1,
                    Int.MIN_VALUE + 1, Int.MAX_VALUE
                )
                move to score
            }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    fun bestMove(board: Array<IntArray>, side: Int = 1, depth: Int = 5): Move? =
        rankedMoves(board, side, depth, 1).firstOrNull()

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
            val value = if (kotlin.math.abs(p) == 2) 240 else 100 + if (p > 0) (7 - r) * 3 else r * 3
            val center = if (r in 2..5 && c in 2..5) 6 else 0
            score += (if (p * side > 0) 1 else -1) * (value + center)
        }
        return score
    }

    private fun inside(r: Int, c: Int) = r in 0..7 && c in 0..7
    fun copyBoard(board: Array<IntArray>) = Array(8) { board[it].clone() }
}
