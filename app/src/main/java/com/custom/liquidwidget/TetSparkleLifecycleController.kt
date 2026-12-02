package com.custom.liquidwidget

import android.app.ActivityManager
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.widget.RemoteViews

class TetSparkleLifecycleController(
    private val context: Context,
    private val appWidgetId: Int,
    private val buildRemoteViews: (phase: Float) -> RemoteViews,
    private val frameIntervalMs: Long = 90L,
    private val phaseStep: Float = 0.022f
) {
    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private val appWidgetManager = AppWidgetManager.getInstance(appContext)

    private var phase: Float = 0.0f
    private var isRunning: Boolean = false
    private var isScreenInteractive: Boolean = isDeviceInteractive()
    private var isExternalAppActive: Boolean = false
    private var receiverRegistered: Boolean = false

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!canAnimate()) {
                stopLoopOnly()
                return
            }
            phase = (phase + phaseStep) % 100000f
            val views = buildRemoteViews(phase)
            appWidgetManager.updateAppWidget(appWidgetId, views)
            handler.postDelayed(this, frameIntervalMs)
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                    pause("SCREEN_OFF")
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    isScreenInteractive = true
                    resumeIfAllowed()
                }
            }
        }
    }

    fun start() {
        registerScreenReceiverIfNeeded()
        isScreenInteractive = isDeviceInteractive()
        resumeIfAllowed()
    }

    fun destroy() {
        pause("DESTROY")
        unregisterScreenReceiverIfNeeded()
    }

    /** Gọi khi khóa màn hình hoặc tạm dừng */
    fun onScreenLocked() {
        isScreenInteractive = false
        pause("LOCKED")
    }

    /** Gọi khi người dùng mở một ứng dụng khác (ví dụ trong Activity.onStop() / onUserLeaveHint()) */
    fun onAppOpened() {
        isExternalAppActive = true
        pause("APP_OPENED")
    }

    /** Gọi khi thoát ứng dụng / quay lại launcher */
    fun onAppClosedOrReturned() {
        isExternalAppActive = false
        resumeIfAllowed()
    }

    private fun canAnimate(): Boolean {
        return isScreenInteractive && !isExternalAppActive && isDeviceInteractive()
    }

    private fun resumeIfAllowed() {
        if (!canAnimate() || isRunning) return
        isRunning = true
        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
    }

    private fun pause(reason: String) {
        stopLoopOnly()
    }

    private fun stopLoopOnly() {
        isRunning = false
        handler.removeCallbacks(tickRunnable)
    }

    private fun isDeviceInteractive(): Boolean {
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return pm?.isInteractive ?: true
    }

    private fun registerScreenReceiverIfNeeded() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        appContext.registerReceiver(screenReceiver, filter)
        receiverRegistered = true
    }

    private fun unregisterScreenReceiverIfNeeded() {
        if (!receiverRegistered) return
        try {
            appContext.unregisterReceiver(screenReceiver)
        } catch (_: IllegalArgumentException) {
        }
        receiverRegistered = false
    }

    companion object {
        fun isAnyOtherAppInForeground(context: Context): Boolean {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
            val tasks = am.appTasks ?: return false
            return tasks.none { it.taskInfo.topActivity != null }
        }
    }
}
