package br.com.ij.damasintelligence

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var panel: LinearLayout? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val message = intent?.getStringExtra("message") ?: "IJ Damas Intelligence"
        if (panel == null) showPanel(message) else {
            panel?.findViewWithTag<TextView>("result")?.text = message
        }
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
        val closeButton = Button(this).apply {
            this.text = "Fechar"
            setOnClickListener { stopSelf() }
        }
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(20, 35, 39))
            addView(resultView)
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

    override fun onDestroy() {
        panel?.let { windowManager?.removeView(it) }
        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
