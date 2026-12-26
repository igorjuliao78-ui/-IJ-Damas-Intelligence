package br.com.ij.damasintelligence

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.min

/**
 * Detector inicial para o Quick Checkers: procura as peças por cor numa região
 * quadrada central. A orientação é normalizada com as peças verdes embaixo.
 */
object ScreenBoardRecognizer {
    data class Result(val board: Array<IntArray>, val green: Int, val orange: Int, val confidence: Float)

    fun recognize(source: Bitmap): Result? {
        val w = source.width
        val h = source.height
        val side = (min(w * 0.94f, h * 0.94f)).toInt()
        if (side < 240) return null
        val left = (w - side) / 2
        val top = (h - side) / 2
        val cell = side / 8f
        val board = Array(8) { IntArray(8) }
        var green = 0
        var orange = 0
        var classified = 0
        for (r in 0..7) for (c in 0..7) {
            val cx = left + ((c + 0.5f) * cell).toInt()
            val cy = top + ((r + 0.5f) * cell).toInt()
            var g = 0; var o = 0; var samples = 0
            val radius = (cell * 0.20f).toInt().coerceAtLeast(3)
            for (dy in -radius..radius step 3) for (dx in -radius..radius step 3) {
                val x = (cx + dx).coerceIn(0, w - 1)
                val y = (cy + dy).coerceIn(0, h - 1)
                val color = source.getPixel(x, y)
                if (isGreen(color)) g++
                if (isOrange(color)) o++
                samples++
            }
            val threshold = (samples * 0.12f).toInt().coerceAtLeast(2)
            when {
                g > o && g >= threshold -> { board[r][c] = 1; green++; classified++ }
                o > g && o >= threshold -> { board[r][c] = -1; orange++; classified++ }
            }
        }
        // Não tenta jogar com uma tela vazia, menu ou detecção claramente incorreta.
        if (green + orange < 4) return null
        return Result(board, green, orange, (classified / 64f).coerceIn(0f, 1f))
    }

    private fun isGreen(color: Int): Boolean {
        val red = Color.red(color); val green = Color.green(color); val blue = Color.blue(color)
        return green > 85 && green > red * 1.22 && green > blue * 1.08 && red < 145
    }

    private fun isOrange(color: Int): Boolean {
        val red = Color.red(color); val green = Color.green(color); val blue = Color.blue(color)
        return red > 145 && green in 65..205 && red > green * 1.20 && red > blue * 1.45
    }
}
