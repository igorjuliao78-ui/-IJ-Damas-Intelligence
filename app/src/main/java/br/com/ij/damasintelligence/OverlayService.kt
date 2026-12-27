package br.com.ij.damasintelligence

import android.app.Service
import android.content.ComponentName
import android.os.Build
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var panel: LinearLayout? = null
    private var hintView: MoveHintView? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val message = intent?.getStringExtra("message") ?: "IJ Damas Intelligence"
        if (panel == null) showPanel(message) else {
            panel?.findViewWithTag<TextView>("result")?.text = message
        }
        val left = intent?.getIntExtra(EXTRA_LEFT, -1) ?: -1
        val top = intent?.getIntExtra(EXTRA_TOP, -1) ?: -1
        val side = intent?.getIntExtra(EXTRA_SIDE, -1) ?: -1
        val path = intent?.getIntArrayExtra(EXTRA_PATH)
        if (left >= 0 && top >= 0 && side > 0 && path != null && path.size >= 4) {
            showMoveHint(left, top, side, path)
        } else removeMoveHint()
        return START_NOT_STICKY
    }

    private fun showPanel(message: String) {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val resultView = TextView(this).apply {
            tag = "result"
            this.text = message
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(16, 12, 16, 12)
        }
        val startButton = Button(this).apply {
            this.text = "INICIAR ANÁLISE"
            isAllCaps = false
            setOnClickListener {
                val launch = packageManager.getLaunchIntentForPackage(packageName)
                    ?: Intent().setComponent(ComponentName(packageName, MainActivity::class.java.name))
                launch.action = MainActivity.ACTION_START_CAPTURE
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                startActivity(launch)
            }
        }
        val closeButton = Button(this).apply {
            this.text = "Fechar janela"
            setOnClickListener { stopSelf() }
        }
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(20, 35, 39))
            addView(resultView)
            addView(startButton)
            addView(closeButton)
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 12
            y = 140
        }
        windowManager?.addView(panel, params)
    }


    private fun showMoveHint(left: Int, top: Int, side: Int, path: IntArray) {
        if (windowManager == null) windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        if (hintView == null) {
            val overlay = MoveHintView()
            hintView = overlay
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply { gravity = Gravity.TOP or Gravity.START }
            windowManager?.addView(overlay, params)
        }
        hintView?.setMove(left, top, side, path)
    }

    private fun removeMoveHint() {
        hintView?.let { try { windowManager?.removeView(it) } catch (_: Exception) { } }
        hintView = null
    }

    private inner class MoveHintView : View(this@OverlayService) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var boardLeft = 0
        private var boardTop = 0
        private var boardSide = 0
        private var squares = IntArray(0)

        fun setMove(left: Int, top: Int, side: Int, path: IntArray) {
            boardLeft = left
            boardTop = top
            boardSide = side
            squares = path
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (boardSide <= 0 || squares.size < 4) return
            val cell = boardSide / 8f
            val points = squares.toList().chunked(2)
            paint.color = Color.rgb(45, 255, 130)
            paint.strokeWidth = (cell * .075f).coerceAtLeast(5f)
            paint.strokeCap = Paint.Cap.ROUND
            paint.style = Paint.Style.STROKE
            for (i in 0 until points.size - 1) {
                val a = points[i]
                val b = points[i + 1]
                val x1 = boardLeft + (a[1] + .5f) * cell
                val y1 = boardTop + (a[0] + .5f) * cell
                val x2 = boardLeft + (b[1] + .5f) * cell
                val y2 = boardTop + (b[0] + .5f) * cell
                canvas.drawLine(x1, y1, x2, y2, paint)
                val angle = atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
                val head = cell * .24f
                val a1 = angle + Math.PI * .82
                val a2 = angle - Math.PI * .82
                canvas.drawLine(x2, y2, x2 + cos(a1).toFloat() * head, y2 + sin(a1).toFloat() * head, paint)
                canvas.drawLine(x2, y2, x2 + cos(a2).toFloat() * head, y2 + sin(a2).toFloat() * head, paint)
            }
            val first = points.first()
            val last = points.last()
            paint.style = Paint.Style.FILL
            canvas.drawCircle(boardLeft + (first[1] + .5f) * cell, boardTop + (first[0] + .5f) * cell, cell * .13f, paint)
            paint.color = Color.YELLOW
            canvas.drawCircle(boardLeft + (last[1] + .5f) * cell, boardTop + (last[0] + .5f) * cell, cell * .15f, paint)
        }
    }

    override fun onDestroy() {
        removeMoveHint()
        panel?.let { try { windowManager?.removeView(it) } catch (_: Exception) { } }
        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_LEFT = "hint_left"
        const val EXTRA_TOP = "hint_top"
        const val EXTRA_SIDE = "hint_side"
        const val EXTRA_PATH = "hint_path"
    }
}
