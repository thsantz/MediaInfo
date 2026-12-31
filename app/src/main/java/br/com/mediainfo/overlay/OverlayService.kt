package br.com.mediainfo.overlay

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import br.com.mediainfo.playback.PlaybackSessionStore
import br.com.mediainfo.playback.PlaybackSnapshot

/**
 * User-started overlay. Android's "display over other apps" permission is required.
 * The overlay only renders metadata exposed by Android MediaSession.
 */
class OverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var root: View? = null
    private var expanded = false
    private val handler = Handler(Looper.getMainLooper())

    private val refresh = object : Runnable {
        override fun run() {
            renderContent()
            handler.postDelayed(this, REFRESH_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WindowManager::class.java)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        expanded = intent?.getBooleanExtra(EXTRA_EXPANDED, expanded) ?: expanded
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (root == null) attachOverlay() else updateWindowSize()
        handler.removeCallbacks(refresh)
        handler.post(refresh)
        return START_NOT_STICKY
    }

    private fun attachOverlay() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 14, 18, 14)
            setBackgroundColor(Color.rgb(24, 27, 34))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "MEDIA INFO"
            textSize = 14f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }
        val toggle = Button(this).apply {
            text = if (expanded) "Compacto" else "Detalhes"
            setOnClickListener {
                expanded = !expanded
                text = if (expanded) "Compacto" else "Detalhes"
                updateWindowSize()
                renderContent()
            }
        }
        val close = Button(this).apply {
            text = "×"
            setOnClickListener { stopSelf() }
        }
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(toggle)
        header.addView(close)
        container.addView(header)

        val body = TextView(this).apply {
            tag = BODY_TAG
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(0, 10, 0, 0)
        }
        container.addView(body)
        root = container

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            dp(if (expanded) 360 else 280),
            if (expanded) WindowManager.LayoutParams.MATCH_PARENT
                else WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(12)
            y = dp(100)
        }
        windowManager.addView(container, params)
    }

    private fun updateWindowSize() {
        val view = root ?: return
        val params = view.layoutParams as? WindowManager.LayoutParams ?: return
        params.width = dp(if (expanded) 360 else 280)
        params.height = if (expanded) WindowManager.LayoutParams.MATCH_PARENT
            else WindowManager.LayoutParams.WRAP_CONTENT
        windowManager.updateViewLayout(view, params)
    }

    private fun renderContent() {
        val body = root?.findViewWithTag<TextView>(BODY_TAG) ?: return
        val sessions = PlaybackSessionStore.sessions.value
        body.text = if (sessions.isEmpty()) {
            "Nenhuma sessão de mídia publicada pelo Android."
        } else {
            sessions.joinToString("\n\n") { it.toOverlayText(expanded) }
        }
    }

    private fun PlaybackSnapshot.toOverlayText(details: Boolean): String = buildString {
        append(appLabel)
        append("\n")
        append(title.value ?: "Título indisponível")
        append("\n")
        append(playbackState)
        if (details) {
            append("\nArtista: ").append(artist.value ?: "Indisponível")
            append("\nÁlbum: ").append(album.value ?: "Indisponível")
            append("\nDuração: ").append(durationMs.value?.let(::formatTime) ?: "Indisponível")
            append("\nPosição: ").append(positionMs.value?.let(::formatTime) ?: "Indisponível")
            append("\nPacote: ").append(packageName)
        }
    }

    private fun formatTime(ms: Long): String {
        val total = ms / 1000
        return "%d:%02d".format(total / 60, total % 60)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        handler.removeCallbacks(refresh)
        root?.let { view ->
            try { windowManager.removeView(view) } catch (_: Exception) { }
        }
        root = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_EXPANDED = "overlay_expanded"
        private const val BODY_TAG = "media_info_overlay_body"
        private const val REFRESH_MS = 1_000L
    }
}
