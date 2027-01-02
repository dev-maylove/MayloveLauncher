package com.maylove.launcher.notifications

import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.maylove.launcher.MainActivity

/** Foreground service yang menampilkan popup notifikasi di atas aplikasi/launcher mana pun. */
class PopupOverlayService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var popup: View? = null
    private val hideRunnable = Runnable { hide() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "MaYlove Popup", NotificationManager.IMPORTANCE_LOW)
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val ongoing = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("MaYlove Popup")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIFICATION_ID, ongoing, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else startForeground(NOTIFICATION_ID, ongoing)
        } catch (_: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        instance = this
        return START_STICKY
    }

    private fun show(title: String, message: String, target: PendingIntent?) {
        hide()
        if (!Settings.canDrawOverlays(this)) return
        val dp = resources.displayMetrics.density
        fun line(value: String, size: Float, lines: Int) = TextView(this).apply {
            text = value
            textSize = size
            maxLines = lines
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(Color.WHITE)
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (16 * dp).toInt()
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                setColor(0xF21A1230.toInt())
                cornerRadius = 20 * dp
            }
            addView(line(title, 15f, 1))
            if (message.isNotBlank()) addView(line(message, 13f, 3))
            setOnClickListener {
                // Kirim selagi jendela masih terlihat agar Android mengizinkan activity dibuka.
                try {
                    if (Build.VERSION.SDK_INT >= 34) {
                        val options = ActivityOptions.makeBasic()
                            .setPendingIntentBackgroundActivityStartMode(
                                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                            )
                        target?.send(this@PopupOverlayService, 0, null, null, null, null, options.toBundle())
                    } else target?.send()
                } catch (_: Exception) { }
                hide()
            }
        }
        val params = WindowManager.LayoutParams(
            resources.displayMetrics.widthPixels - (24 * dp).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (48 * dp).toInt()
        }
        try {
            getSystemService(WindowManager::class.java).addView(card, params)
            popup = card
            handler.postDelayed(hideRunnable, POPUP_MS)
        } catch (_: Exception) { }
    }

    private fun hide() {
        handler.removeCallbacks(hideRunnable)
        popup?.let {
            try { getSystemService(WindowManager::class.java).removeView(it) } catch (_: Exception) { }
        }
        popup = null
    }

    override fun onDestroy() {
        hide()
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "maylove_popup"
        private const val NOTIFICATION_ID = 7101
        private const val POPUP_MS = 5_000L
        @Volatile private var instance: PopupOverlayService? = null

        /** Jalankan/hentikan sesuai pengaturan. Panggil hanya saat aplikasi terlihat. */
        fun sync(context: Context, enabled: Boolean) {
            val intent = Intent(context, PopupOverlayService::class.java)
            try {
                if (enabled && Settings.canDrawOverlays(context)) {
                    ContextCompat.startForegroundService(context, intent)
                } else context.stopService(intent)
            } catch (_: Exception) { }
        }

        /** Dipanggil di main thread oleh notification listener. */
        fun post(title: String, message: String, target: PendingIntent?) {
            instance?.show(title, message, target)
        }
    }
}
