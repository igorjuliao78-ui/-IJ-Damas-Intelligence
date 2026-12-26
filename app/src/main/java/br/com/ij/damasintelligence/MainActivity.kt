package br.com.ij.damasintelligence

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import android.net.Uri
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.Gravity

class MainActivity : Activity() {
    private val captureRequest = 4101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val title = TextView(this).apply {
            text = "IJ DAMAS INTELLIGENCE"
            textSize = 24f
            gravity = Gravity.CENTER
            setPadding(20, 36, 20, 20)
        }
        val status = TextView(this).apply {
            text = "Quick Checkers • Tabuleiro 8×8\nSuas peças: verdes com bandeira do Brasil (parte inferior).\nAdversário: peças laranjas (parte superior)."
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(24, 20, 24, 28)
        }
        val overlay = Button(this).apply {
            text = "Autorizar janela flutuante"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")))
                }
            }
        }
        val capture = Button(this).apply {
            text = "Ativar captura de tela"
            setOnClickListener {
                val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                startActivityForResult(manager.createScreenCaptureIntent(), captureRequest)
            }
        }
        val note = TextView(this).apply {
            text = "A captura depende da sua autorização. O reconhecimento automático do tabuleiro e o motor de jogadas ainda precisam ser implementados e testados."
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(20, 20, 20, 20)
            setBackgroundColor(0xFFF2F5F1.toInt())
            addView(title); addView(status); addView(overlay); addView(capture); addView(note)
        })
    }

    @Deprecated("Deprecated in Android API; retained for initial MediaProjection consent flow")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == captureRequest && resultCode == RESULT_OK && data != null) {
            // Next implementation step: start a foreground MediaProjection service.
        }
    }
}
