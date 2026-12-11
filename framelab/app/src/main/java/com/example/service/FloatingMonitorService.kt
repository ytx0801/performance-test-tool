package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.FrameLabApp
import com.example.MainActivity
import com.example.R
import com.example.ui.components.FloatingHudCard
import com.example.ui.theme.FrameLabTheme
import kotlin.math.roundToInt

class FloatingMonitorService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    companion object {
        const val ACTION_SHOW_OVERLAY = "com.example.action.SHOW_OVERLAY"
        const val ACTION_HIDE_OVERLAY = "com.example.action.HIDE_OVERLAY"
        const val ACTION_TOGGLE_RECORDING = "com.example.action.TOGGLE_RECORDING"
        const val EXTRA_OPEN_REPORT_ID = "extra_open_report_id"

        private const val CHANNEL_ID = "framelab_monitor_channel"
        private const val NOTIFICATION_ID = 4096
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val mainHandler = Handler(Looper.getMainLooper())

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    private lateinit var sessionManager: TelemetrySessionManager
    private lateinit var windowManager: WindowManager
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        sessionManager = (application as FrameLabApp).sessionManager
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_HIDE_OVERLAY -> {
                removeOverlay()
                sessionManager.setOverlayRunningState(false)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_TOGGLE_RECORDING -> {
                if (sessionManager.isRecording.value) {
                    stopRecordingAndOpenReport()
                } else {
                    sessionManager.startRecording()
                }
            }

            else -> {
                startForegroundInternal()
                if (Settings.canDrawOverlays(this)) {
                    showOverlayIfNeeded()
                    sessionManager.setOverlayRunningState(true)
                } else {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
        }
        return START_STICKY
    }

    private fun startForegroundInternal() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopOverlayIntent = Intent(this, FloatingMonitorService::class.java).apply {
            action = ACTION_HIDE_OVERLAY
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopOverlayIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("FrameLab 性能悬浮窗运行中")
            .setContentText("正在实时监控帧率、温度、CPU 与 GPU 负载")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPendingIntent)
            .addAction(0, "关闭悬浮窗", stopPendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun showOverlayIfNeeded() {
        if (overlayView != null) return

        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 32
            y = 140
        }
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@FloatingMonitorService)
            setViewTreeViewModelStoreOwner(this@FloatingMonitorService)
            setViewTreeSavedStateRegistryOwner(this@FloatingMonitorService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val snapshot by sessionManager.liveSnapshot.collectAsStateWithLifecycle()
                val fpsHistory by sessionManager.recentFpsHistory.collectAsStateWithLifecycle()
                val config by sessionManager.overlayConfig.collectAsStateWithLifecycle()
                val isRecording by sessionManager.isRecording.collectAsStateWithLifecycle()
                val elapsedMs by sessionManager.recordingElapsedMs.collectAsStateWithLifecycle()
                val gameName by sessionManager.selectedGameName.collectAsStateWithLifecycle()

                FrameLabTheme(darkTheme = true) {
                    FloatingHudCard(
                        snapshot = snapshot,
                        fpsHistory = fpsHistory,
                        config = config,
                        isRecording = isRecording,
                        elapsedMs = elapsedMs,
                        gameName = gameName,
                        onToggleRecording = {
                            if (sessionManager.isRecording.value) {
                                stopRecordingAndOpenReport()
                            } else {
                                sessionManager.startRecording()
                            }
                        },
                        onCycleMode = { sessionManager.cycleOverlayMode() },
                        onOpenApp = { openMainApp(null) },
                        onCloseOverlay = {
                            val hideIntent = Intent(
                                this@FloatingMonitorService,
                                FloatingMonitorService::class.java,
                            ).apply { action = ACTION_HIDE_OVERLAY }
                            startService(hideIntent)
                        },
                        onDragDelta = { dx, dy ->
                            val lp = this@FloatingMonitorService.layoutParams ?: return@FloatingHudCard
                            lp.x += dx.roundToInt()
                            lp.y += dy.roundToInt()
                            runCatching {
                                windowManager.updateViewLayout(this@apply, lp)
                            }
                        },
                    )
                }
            }
        }

        overlayView = composeView
        runCatching {
            windowManager.addView(composeView, params)
        }.onFailure {
            overlayView = null
        }
    }

    private fun stopRecordingAndOpenReport() {
        sessionManager.stopRecordingAndGenerateReport { reportId ->
            mainHandler.post {
                Toast.makeText(
                    this@FloatingMonitorService,
                    "性能测试报告已生成，正在打开报告...",
                    Toast.LENGTH_SHORT,
                ).show()
                openMainApp(reportId)
            }
        }
    }

    private fun openMainApp(reportId: Long?) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (reportId != null) {
                putExtra(EXTRA_OPEN_REPORT_ID, reportId)
            }
        }
        startActivity(intent)
    }

    private fun removeOverlay() {
        overlayView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        overlayView = null
    }

    override fun onDestroy() {
        removeOverlay()
        sessionManager.setOverlayRunningState(false)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
