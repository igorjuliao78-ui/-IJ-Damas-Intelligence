package br.com.ij.damasintelligence

import android.app.Activity
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.graphics.*
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private lateinit var boardView: BoardView
    private lateinit var status: TextView
    private var board = CheckersEngine.initialBoard()
    private var editing = false
    private var recommendation: CheckersEngine.Move? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        handleStartRequest(intent)
    }

    override fun onResume() {
        super.onResume()
        if (Settings.canDrawOverlays(this)) {
            startService(Intent(this, OverlayService::class.java)
                .putExtra("message", "IJ DAMAS PRONTO\\nAbra o Quick Checkers e toque abaixo para analisar."))
        } else {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            Toast.makeText(this, "Permita a janela flutuante para usar o botão sobre o jogo.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleStartRequest(intent)
    }

    private fun handleStartRequest(intent: Intent?) {
        if (intent?.action == ACTION_START_CAPTURE) requestScreenCapture()
    }

    private fun requestScreenCapture() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            Toast.makeText(this, "Autorize a sobreposição e toque novamente.", Toast.LENGTH_LONG).show()
            return
        }
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CAPTURE)
    }

    @Deprecated("Use Activity Result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CAPTURE) {
            if (resultCode == RESULT_OK && data != null) {
                val capture = Intent(this, ScreenCaptureService::class.java)
                    .putExtra(ScreenCaptureService.EXTRA_RESULT, resultCode)
                    .putExtra(ScreenCaptureService.EXTRA_DATA, data)
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(capture) else startService(capture)
                startService(Intent(this, OverlayService::class.java)
                    .putExtra("message", "ANÁLISE INICIADA\\nEstou lendo o tabuleiro..."))
                Toast.makeText(this, "Análise iniciada.", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, "A captura de tela não foi autorizada.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 18, 16, 12)
            setBackgroundColor(Color.rgb(14, 23, 28))
        }
        val title = TextView(this).apply {
            text = "IJ DAMAS INTELLIGENCE"
            textSize = 23f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            setPadding(4, 8, 4, 4)
        }
        val subtitle = TextView(this).apply {
            text = "QUICK CHECKERS • 8×8"
            textSize = 12f; setTextColor(Color.rgb(90, 210, 155)); gravity = Gravity.CENTER
            setPadding(4, 0, 4, 12)
        }
        boardView = BoardView()
        status = TextView(this).apply {
            text = "Verde = você (parte inferior)  •  Laranja = adversário"
            textSize = 13f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            setPadding(4, 10, 4, 10)
        }
        val analyze = Button(this).apply {
            text = "ANALISAR MELHOR JOGADA"
            setOnClickListener {
                recommendation = CheckersEngine.bestMove(board, 1, 5)
                status.text = recommendation?.let {
                    "Melhor jogada: " + it.toString() + if (it.captures > 0) " • captura de " + it.captures else " • movimento"
                } ?: "Não há jogadas legais para as peças verdes."
                boardView.invalidate()
            }
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val edit = Button(this).apply {
            text = "Editar posição"
            setOnClickListener {
                editing = !editing
                text = if (editing) "Concluir edição" else "Editar posição"
                status.text = if (editing) "Edição: toque longo numa casa para alternar peça. Toque curto seleciona." else "Posição pronta. Toque em analisar."
                recommendation = null; boardView.invalidate()
            }
        }
        val reset = Button(this).apply {
            text = "Nova partida"
            setOnClickListener {
                board = CheckersEngine.initialBoard(); recommendation = null
                status.text = "Partida reiniciada."; boardView.invalidate()
            }
        }
        row.addView(edit, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(reset, LinearLayout.LayoutParams(0, -2, 1f))
        val overlay = Button(this).apply {
            text = "ATIVAR JANELA FLUTUANTE"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                } else {
                    startService(Intent(this@MainActivity, OverlayService::class.java)
                        .putExtra("message", "IJ DAMAS PRONTO\\nAbra o Quick Checkers e toque em INICIAR ANÁLISE."))
                    status.text = "Janela flutuante ativada. Abra o Quick Checkers."
                }
            }
        }
        root.addView(title); root.addView(subtitle)
        root.addView(boardView, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(status); root.addView(analyze); root.addView(row); root.addView(overlay)
        setContentView(root)
    }

    companion object {
        private const val REQUEST_CAPTURE = 7104
        const val ACTION_START_CAPTURE = "br.com.ij.damasintelligence.START_CAPTURE_FROM_OVERLAY"
    }

    private inner class BoardView : View(this@MainActivity) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var selected: Pair<Int, Int>? = null
        private val light = Color.rgb(226, 216, 190)
        private val dark = Color.rgb(77, 101, 91)
        private val handler = Handler(Looper.getMainLooper())
        private var longPressRunnable: Runnable? = null

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cell = minOf(width, height) / 8f
            val left = (width - cell * 8) / 2f
            val top = (height - cell * 8) / 2f
            for (r in 0..7) for (c in 0..7) {
                val x = left + c * cell; val y = top + r * cell
                paint.color = if ((r + c) % 2 == 0) light else dark
                canvas.drawRect(x, y, x + cell, y + cell, paint)
                if (selected == (r to c)) {
                    paint.color = Color.YELLOW; paint.style = Paint.Style.STROKE; paint.strokeWidth = 4f
                    canvas.drawRect(x + 2, y + 2, x + cell - 2, y + cell - 2, paint); paint.style = Paint.Style.FILL
                }
            }
            recommendation?.let { move ->
                paint.color = Color.argb(180, 40, 220, 120); paint.style = Paint.Style.STROKE; paint.strokeWidth = 6f
                for (i in 0 until move.path.size - 1) {
                    val a = move.path[i]; val b = move.path[i + 1]
                    canvas.drawLine(left + (a.second + .5f) * cell, top + (a.first + .5f) * cell,
                        left + (b.second + .5f) * cell, top + (b.first + .5f) * cell, paint)
                }
                paint.style = Paint.Style.FILL
            }
            for (r in 0..7) for (c in 0..7) {
                val piece = board[r][c]
                if (piece == 0) continue
                val cx = left + (c + .5f) * cell; val cy = top + (r + .5f) * cell
                paint.color = if (piece > 0) Color.rgb(25, 155, 83) else Color.rgb(235, 132, 42)
                canvas.drawCircle(cx, cy, cell * .37f, paint)
                paint.color = if (piece > 0) Color.rgb(10, 90, 48) else Color.rgb(150, 70, 20)
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f
                canvas.drawCircle(cx, cy, cell * .30f, paint); paint.style = Paint.Style.FILL
                if (kotlin.math.abs(piece) == 2) {
                    paint.color = Color.WHITE; paint.textAlign = Paint.Align.CENTER; paint.textSize = cell * .42f
                    canvas.drawText("K", cx, cy + cell * .14f, paint)
                } else if (piece > 0) {
                    paint.color = Color.WHITE; paint.textAlign = Paint.Align.CENTER; paint.textSize = cell * .28f
                    canvas.drawText("BR", cx, cy + cell * .10f, paint)
                }
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            val cell = minOf(width, height) / 8f
            val left = (width - cell * 8) / 2f; val top = (height - cell * 8) / 2f
            val c = ((event.x - left) / cell).toInt(); val r = ((event.y - top) / cell).toInt()
            if (r !in 0..7 || c !in 0..7) return true
            if (editing && event.action == MotionEvent.ACTION_DOWN) {
                longPressRunnable = Runnable {
                    board[r][c] = when (board[r][c]) { 0 -> 1; 1 -> -1; -1 -> 2; 2 -> -2; else -> 0 }
                    recommendation = null; invalidate()
                }
                handler.postDelayed(longPressRunnable!!, 500)
                return true
            }
            if (editing && event.action == MotionEvent.ACTION_UP) {
                longPressRunnable?.let { handler.removeCallbacks(it) }
                return true
            }
            if (!editing && event.action == MotionEvent.ACTION_DOWN) {
                val piece = board[r][c]
                if (selected == null && piece > 0) selected = r to c
                else if (selected != null) {
                    val from = selected!!
                    val move = CheckersEngine.legalMoves(board, 1).firstOrNull { it.from == from && it.to == (r to c) }
                    if (move != null) { board = CheckersEngine.apply(board, move); recommendation = null }
                    selected = null
                }
                invalidate()
            }
            return true
        }
    }
}
