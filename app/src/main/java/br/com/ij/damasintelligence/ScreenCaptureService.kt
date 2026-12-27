package br.com.ij.damasintelligence

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.app.Service
import android.util.DisplayMetrics
import android.view.WindowManager
import android.widget.Toast
import kotlin.math.max

class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var worker: HandlerThread? = null
    private var handler: Handler? = null
    private var lastUpdate = 0L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopCapture()
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(NOTIFICATION_ID, notification())
        val resultCode = intent?.getIntExtra(EXTRA_RESULT, Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        val data = readProjectionData(intent)
        if (resultCode != Activity.RESULT_OK || data == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = manager.getMediaProjection(resultCode, data)
            projection?.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() { stopCapture(); stopSelf() }
            }, Handler(mainLooper))
            startCapture()
        } catch (e: Exception) {
            updateOverlay("Falha ao iniciar captura: ${e.message}")
            stopSelf()
        }
        return START_NOT_STICKY
    }

    @Suppress("DEPRECATION")
    private fun readProjectionData(intent: Intent?): Intent? =
        if (Build.VERSION.SDK_INT >= 33) intent?.getParcelableExtra(EXTRA_DATA, Intent::class.java)
        else intent?.getParcelableExtra(EXTRA_DATA)

    private fun startCapture() {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        val width = max(1, metrics.widthPixels)
        val height = max(1, metrics.heightPixels)
        val density = metrics.densityDpi
        worker = HandlerThread("IJScreenAnalysis").also { it.start() }
        handler = Handler(worker!!.looper)
        reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        reader?.setOnImageAvailableListener({ source ->
            val frame = source.acquireLatestImage() ?: return@setOnImageAvailableListener
            try { analyze(frame) } finally { frame.close() }
        }, handler)
        virtualDisplay = projection?.createVirtualDisplay(
            "IJ Damas Intelligence", width, height, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader?.surface, null, handler
        )
        updateOverlay("Captura ativa. Posicione o tabuleiro inteiro na tela.")
    }

    private fun analyze(image: Image) {
        val now = System.currentTimeMillis()
        if (now - lastUpdate < 900) return
        lastUpdate = now
        val plane = image.planes[0]
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val rowPadding = rowStride - pixelStride * image.width
        val paddedWidth = image.width + rowPadding / pixelStride
        val bitmap = android.graphics.Bitmap.createBitmap(paddedWidth, image.height, android.graphics.Bitmap.Config.ARGB_8888)
        bitmap.copyPixelsFromBuffer(buffer)
        val cropped = android.graphics.Bitmap.createBitmap(bitmap, 0, 0, image.width, image.height)
        bitmap.recycle()
        val found = ScreenBoardRecognizer.recognize(cropped)
        cropped.recycle()
        if (found == null) {
            updateOverlay("PROCURANDO TABULEIRO\nNão consegui validar a grade 8x8 e as peças. Deixe o tabuleiro inteiro visível.")
            return
        }
        if (found.confidence < 0.30f) {
            updateOverlay("LEITURA INSEGURA\nNão vou sugerir uma jogada com baixa confiança. Ajuste o zoom e deixe o tabuleiro visível.")
            return
        }
        val legal = CheckersEngine.legalMoves(found.board, 1)
        if (legal.isEmpty()) {
            updateOverlay("LEITURA NÃO VALIDADA\nDetectei ${found.green} verdes e ${found.orange} laranjas, mas não encontrei jogada legal para o verde. Reposicione o tabuleiro.")
            return
        }
        // Calcula até três alternativas legais, respeitando a captura obrigatória
        // e a regra da maioria implementadas no motor brasileiro.
        val alternatives = CheckersEngine.rankedMoves(found.board, 1, 6, 3)
        val message = if (alternatives.isEmpty()) {
            "Não foi possível calcular uma jogada."
        } else {
            val details = alternatives.mapIndexed { index, move ->
                val reply = CheckersEngine.bestMove(
                    CheckersEngine.apply(found.board, move), -1, 3
                )
                val label = when (index) {
                    0 -> "MELHOR"
                    1 -> "ALTERNATIVA 2"
                    else -> "ALTERNATIVA 3"
                }
                val capture = if (move.captures > 0) " • captura de ${move.captures}" else ""
                val response = if (reply != null) " • resposta provável: ${reply}" else " • adversário sem jogada"
                "${label}: ${move}${capture}${response}"
            }
            val best = alternatives.first()
            "IJ • ANÁLISE DO QUICK CHECKERS\n" +
                details.joinToString("\n") +
                "\nPeças: ${found.green} verdes / ${found.orange} adversárias" +
                "\nConfiança da leitura: ${(found.confidence * 100).toInt()}%" +
                if (best.captures > 0) "\nALERTA: captura obrigatória." else ""
        }
        updateOverlay(message, found, alternatives.first())
    }

    private fun updateOverlay(
        message: String,
        board: ScreenBoardRecognizer.Result? = null,
        move: CheckersEngine.Move? = null
    ) {
        val intent = Intent(this, OverlayService::class.java).putExtra("message", message)
        if (board != null && move != null) {
            intent.putExtra(OverlayService.EXTRA_LEFT, board.left)
            intent.putExtra(OverlayService.EXTRA_TOP, board.top)
            intent.putExtra(OverlayService.EXTRA_SIDE, board.side)
            intent.putExtra(
                OverlayService.EXTRA_PATH,
                move.path.flatMap { listOf(it.first, it.second) }.toIntArray()
            )
        }
        try { startService(intent) } catch (_: Exception) { }
    }

    private fun notification(): Notification {
        val channelId = "ij_screen_capture"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "Análise do tabuleiro", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val stop = Intent(this, ScreenCaptureService::class.java).setAction(ACTION_STOP)
        val pending = PendingIntent.getService(this, 41, stop, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, channelId)
            .setContentTitle("IJ Damas Intelligence")
            .setContentText("Captura de tela e análise em execução")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Parar", pending).build())
            .build()
    }

    private fun stopCapture() {
        virtualDisplay?.release(); virtualDisplay = null
        reader?.close(); reader = null
        projection?.stop(); projection = null
        worker?.quitSafely(); worker = null; handler = null
    }

    override fun onDestroy() { stopCapture(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_RESULT = "capture_result"
        const val EXTRA_DATA = "capture_data"
        const val ACTION_STOP = "br.com.ij.damasintelligence.STOP_CAPTURE"
        private const val NOTIFICATION_ID = 6102
    }
}
