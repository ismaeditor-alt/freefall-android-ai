package com.freefall.android.voice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.freefall.android.FreefallApp
import com.freefall.android.MainActivity
import com.freefall.android.R
import com.freefall.android.data.model.AiRuntimeState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Foreground Service providing:
 * 1. Persistent AI control notification with Emergency Stop action.
 * 2. Floating Jarvis AI Assistant pill (draggable) with live status indicator
 *    ("AI Sedang Melihat Skrin" / "AI Sedang Mengawal Skrin") + 1-tap Emergency STOP.
 */
class FloatingJarvisService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var statusTextView: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_EMERGENCY_STOP -> {
                (application as? FreefallApp)?.triggerEmergencyStop()
                updateNotification("Dihentikan (Emergency Stop)")
                return START_NOT_STICKY
            }
            ACTION_STOP_SERVICE -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }

        ensureNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification("Jarvis AI Sedia"))
        _isRunning.value = true

        if (Settings.canDrawOverlays(this) && overlayView == null) {
            attachFloatingOverlay()
        }

        val app = application as? FreefallApp
        if (app != null) {
            serviceScope.launch {
                app.automationEngine.runtimeState.collect { state ->
                    statusTextView?.text = "JARVIS • ${state.labelMs}"
                    updateNotification(state.labelMs)
                }
            }
        }

        return START_STICKY
    }

    private fun attachFloatingOverlay() {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 24
            y = 220
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(24, 14, 18, 14)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E60A1628"))
                cornerRadius = 64f
                setStroke(3, Color.parseColor("#00E5FF"))
            }
        }

        val micBtn = TextView(this).apply {
            text = "JARVIS • Sedia"
            setTextColor(Color.parseColor("#00E5FF"))
            textSize = 12f
            setPadding(8, 4, 16, 4)
            setOnClickListener {
                val launch = Intent(this@FloatingJarvisService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(EXTRA_OPEN_VOICE, true)
                }
                startActivity(launch)
            }
        }
        statusTextView = micBtn

        val stopBtn = TextView(this).apply {
            text = "STOP"
            setTextColor(Color.WHITE)
            textSize = 11f
            setPadding(18, 8, 18, 8)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E53935"))
                cornerRadius = 32f
            }
            setOnClickListener {
                (application as? FreefallApp)?.triggerEmergencyStop()
            }
        }

        container.addView(micBtn)
        container.addView(stopBtn)

        // Allow dragging the floating pill
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX - (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    runCatching { windowManager?.updateViewLayout(container, params) }
                    true
                }
                else -> false
            }
        }

        overlayView = container
        runCatching { windowManager?.addView(container, params) }
    }

    override fun onDestroy() {
        super.onDestroy()
        _isRunning.value = false
        serviceScope.cancel()
        overlayView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        overlayView = null
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_jarvis),
            NotificationManager.IMPORTANCE_LOW
        )
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(statusText: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingJarvisService::class.java).apply { action = ACTION_EMERGENCY_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val closeIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, FloatingJarvisService::class.java).apply { action = ACTION_STOP_SERVICE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Freefall Android AI (Jarvis)")
            .setContentText("Status: $statusText")
            .setSmallIcon(R.drawable.ic_jarvis_tile)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(0, "EMERGENCY STOP", stopIntent)
            .addAction(0, "Tutup Overlay", closeIntent)
            .build()
    }

    private fun updateNotification(statusText: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(statusText))
    }

    companion object {
        const val CHANNEL_ID = "freefall_jarvis_overlay"
        const val NOTIFICATION_ID = 4001
        const val ACTION_EMERGENCY_STOP = "com.freefall.android.ACTION_EMERGENCY_STOP"
        const val ACTION_STOP_SERVICE = "com.freefall.android.ACTION_STOP_SERVICE"
        const val EXTRA_OPEN_VOICE = "extra_open_voice"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()
    }
}
