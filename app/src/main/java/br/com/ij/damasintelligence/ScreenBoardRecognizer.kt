package br.com.ij.damasintelligence

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Localiza o tabuleiro 8x8 pela alternância das casas e classifica as peças
 * pela cor predominante na região central de cada casa. Não presume que o
 * tabuleiro esteja no centro da tela nem que ocupe a tela inteira.
 */
object ScreenBoardRecognizer {
    data class Result(
        val board: Array<IntArray>,
        val green: Int,
        val orange: Int,
        val confidence: Float,
        val left: Int,
        val top: Int,
        val side: Int
    )

    private data class Candidate(val left: Int, val top: Int, val side: Int, val score: Float)

    fun recognize(source: Bitmap): Result? {
        if (source.width < 240 || source.height < 240) return null

        // Reduz a imagem para manter a busca de posição leve mesmo em telas 2K.
        val scale = min(1f, 480f / max(source.width, source.height))
        val image = if (scale < 1f) Bitmap.createScaledBitmap(
            source, (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1), true
        ) else source

        try {
            val candidate = locateBoard(image) ?: return null
            val board = Array(8) { IntArray(8) }
            var green = 0
            var orange = 0
            var confidencePixels = 0f
            for (r in 0..7) for (c in 0..7) {
                val cell = candidate.side / 8f
                val cx = candidate.left + ((c + .5f) * cell).toInt()
                val cy = candidate.top + ((r + .5f) * cell).toInt()

                // A aparência do jogador é a referência estável. A peça adversária
                // pode mudar de cor; por isso ela é detectada como uma peça circular
                // contrastante em relação à casa, e não por uma cor fixa.
                val centerRadius = (cell * .15f).toInt().coerceAtLeast(2)
                var greenPixels = 0
                var centerRed = 0L
                var centerGreen = 0L
                var centerBlue = 0L
                var centerSamples = 0
                for (dy in -centerRadius..centerRadius step 2) {
                    for (dx in -centerRadius..centerRadius step 2) {
                        if (dx * dx + dy * dy > centerRadius * centerRadius) continue
                        val color = image.getPixel(
                            (cx + dx).coerceIn(0, image.width - 1),
                            (cy + dy).coerceIn(0, image.height - 1)
                        )
                        if (isGreen(color)) greenPixels++
                        centerRed += Color.red(color)
                        centerGreen += Color.green(color)
                        centerBlue += Color.blue(color)
                        centerSamples++
                    }
                }
                if (centerSamples == 0) continue
                val cr = centerRed.toFloat() / centerSamples
                val cg = centerGreen.toFloat() / centerSamples
                val cb = centerBlue.toFloat() / centerSamples

                // Referência da casa: quatro pontos internos, fora do disco central.
                val offsets = arrayOf(-.32f to -.32f, .32f to -.32f, -.32f to .32f, .32f to .32f)
                var bgR = 0f; var bgG = 0f; var bgB = 0f
                for ((ox, oy) in offsets) {
                    val color = image.getPixel(
                        (cx + (ox * cell).toInt()).coerceIn(0, image.width - 1),
                        (cy + (oy * cell).toInt()).coerceIn(0, image.height - 1)
                    )
                    bgR += Color.red(color); bgG += Color.green(color); bgB += Color.blue(color)
                }
                bgR /= 4f; bgG /= 4f; bgB /= 4f
                val contrast = sqrt(
                    ((cr - bgR) * (cr - bgR) +
                     (cg - bgG) * (cg - bgG) +
                     (cb - bgB) * (cb - bgB)).toDouble()
                ).toFloat()

                val greenRatio = greenPixels.toFloat() / centerSamples
                if (greenRatio >= .22f) {
                    board[r][c] = 1
                    green++
                    confidencePixels += greenRatio
                } else if (contrast >= 34f) {
                    // Qualquer cor diferente da identidade estável do jogador
                    // pode ser do adversário (laranja, azul, vermelho etc.).
                    board[r][c] = -1
                    orange++
                    confidencePixels += (contrast / 100f).coerceIn(0f, 1f)
                }
            }

            // Aceita tabuleiros em fases avançadas: não exige quantidade mínima
            // fixa de peças, apenas evidência de peças dos dois lados.
            if (green < 1 || orange < 1 || green + orange > 24) return null

            // Usa o padrão inicial das peças para corrigir uma captura de tela
            // invertida. A cor da peça adversária não participa dessa decisão.
            val greenTop = countSide(board, 0, 3, 1)
            val greenBottom = countSide(board, 4, 7, 1)
            val orangeTop = countSide(board, 0, 3, -1)
            val orangeBottom = countSide(board, 4, 7, -1)
            if (greenTop > greenBottom && orangeBottom > orangeTop) {
                for (r in 0..3) for (c in 0..7) {
                    val tmp = board[r][c]
                    board[r][c] = board[7 - r][7 - c]
                    board[7 - r][7 - c] = tmp
                }
            }

            val pieceConfidence = (confidencePixels / max(1, green + orange)).coerceIn(0f, 1f)
            val confidence = (candidate.score * .65f + pieceConfidence * .35f).coerceIn(0f, 1f)
            return Result(board, green, orange, confidence,
                (candidate.left / scale).toInt(), (candidate.top / scale).toInt(),
                (candidate.side / scale).toInt())
        } finally {
            if (image !== source) image.recycle()
        }
    }

    private fun locateBoard(bitmap: Bitmap): Candidate? {
        // Procura tamanhos e posições variados, sem assumir que o tabuleiro
        // esteja centralizado ou ocupe toda a largura da tela.
        val limit = min(bitmap.width, bitmap.height)
        var best: Candidate? = null
        var side = (limit * .48f).toInt()
        val maxSide = (limit * .98f).toInt()
        val sideStep = max(7, (limit * .035f).toInt())

        while (side <= maxSide) {
            val positionStep = max(5, side / 24)
            var top = 0
            while (top + side <= bitmap.height) {
                var left = 0
                while (left + side <= bitmap.width) {
                    val score = checkerPatternScore(bitmap, left, top, side)
                    if (best == null || score > best!!.score) {
                        best = Candidate(left, top, side, score)
                    }
                    left += positionStep
                }
                top += positionStep
            }
            side += sideStep
        }
        val found = best ?: return null
        return if (found.score >= .24f) found else null
    }

    /**
     * Compara a consistência RGB das casas da mesma cor e a separação entre
     * as duas cores. Amostra os cantos internos para evitar o centro das peças.
     */
    private fun checkerPatternScore(bitmap: Bitmap, left: Int, top: Int, side: Int): Float {
        val cell = side / 8f
        val offsets = arrayOf(.18f to .18f, .82f to .18f, .18f to .82f, .82f to .82f)
        val sums = Array(2) { FloatArray(3) }
        val counts = IntArray(2)
        val samples = Array(2) { ArrayList<FloatArray>() }

        for (r in 0..7) for (c in 0..7) {
            val parity = (r + c) and 1
            for ((ox, oy) in offsets) {
                val x = (left + (c + ox) * cell).toInt().coerceIn(0, bitmap.width - 1)
                val y = (top + (r + oy) * cell).toInt().coerceIn(0, bitmap.height - 1)
                val color = bitmap.getPixel(x, y)
                val rgb = floatArrayOf(
                    Color.red(color).toFloat(),
                    Color.green(color).toFloat(),
                    Color.blue(color).toFloat()
                )
                for (k in 0..2) sums[parity][k] += rgb[k]
                counts[parity]++
                samples[parity].add(rgb)
            }
        }

        val means = Array(2) { p -> FloatArray(3) { k -> sums[p][k] / max(1, counts[p]) } }
        var variance = 0f
        for (p in 0..1) for (sample in samples[p]) {
            for (k in 0..2) {
                val d = sample[k] - means[p][k]
                variance += d * d
            }
        }
        variance /= max(1, samples[0].size + samples[1].size) * 3f
        val separation = sqrt((0..2).sumOf { k ->
            val d = means[0][k] - means[1][k]
            (d * d).toDouble()
        }).toFloat()
        if (separation < 22f) return 0f
        val within = sqrt(variance)
        return (separation / (separation + within * 1.35f + 12f)).coerceIn(0f, 1f)
    }

    private fun luminance(color: Int): Float =
        .2126f * Color.red(color) + .7152f * Color.green(color) + .0722f * Color.blue(color)

    private fun countSide(board: Array<IntArray>, from: Int, to: Int, side: Int): Int {
        var count = 0
        for (r in from..to) for (c in 0..7) if (board[r][c] * side > 0) count++
        return count
    }

    private fun isGreen(color: Int): Boolean {
        val red = Color.red(color); val green = Color.green(color); val blue = Color.blue(color)
        return green > 75 && green > red * 1.18 && green > blue * 1.08 && red < 165
    }

    // Mantido como referência de identidade visual do jogador: a peça verde
    // com bandeira permanece consistente mesmo quando o adversário troca a skin.

}
