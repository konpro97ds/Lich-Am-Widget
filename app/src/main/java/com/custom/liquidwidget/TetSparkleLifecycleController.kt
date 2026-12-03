package com.custom.liquidwidget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import android.widget.RemoteViews

class TetSparkleLifecycleController(
    context: Context,
    private val appWidgetId: Int,
    private val buildRemoteViews: (phase: Float) -> RemoteViews,
    private val frameIntervalMs: Long = 260L,
    private val phaseStep: Float = 0.015f
) {
    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private val appWidgetManager = AppWidgetManager.getInstance(appContext)

    private var phase: Float = 0.0f
    private var isRunning: Boolean = false
    private var isDestroyed: Boolean = false
    private var isScreenInteractive: Boolean = isDeviceInteractive()
    private var isAppPausedOrOpened: Boolean = false
    private var receiverRegistered: Boolean = false

    private val tickRunnable = object : Runnable {
        override fun run() {
            isRunning = false
            if (isDestroyed || !canAnimate()) {
                Log.d(TAG, "Stop tick: destroyed=$isDestroyed, canAnimate=${canAnimate()}")
                return
            }

            phase = (phase + phaseStep).coerceAtMost(1_000_000f)
            try {
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val views = buildRemoteViews(phase)
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Error updating widget frame", t)
            }

            if (!isDestroyed && canAnimate()) {
                isRunning = true
                handler.postDelayed(this, frameIntervalMs)
            }
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                    stopLoop("ACTION_SCREEN_OFF")
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    isScreenInteractive = true
                    ensureRunning()
                }
            }
        }
    }

    fun start() {
        if (isDestroyed) return
        registerScreenReceiverIfNeeded()
        isScreenInteractive = isDeviceInteractive()
        ensureRunning()
    }

    fun ensureRunning() {
        if (isDestroyed) return
        isScreenInteractive = isDeviceInteractive()
        if (!canAnimate()) {
            stopLoop("canAnimate=false")
            return
        }
        if (!isRunning) {
            isRunning = true
            handler.removeCallbacks(tickRunnable)
            handler.post(tickRunnable)
        }
    }

    fun destroy() {
        isDestroyed = true
        stopLoop("destroy()")
        unregisterScreenReceiverIfNeeded()
    }

    fun onScreenLocked() {
        isScreenInteractive = false
        stopLoop("onScreenLocked()")
    }

    fun onAppOpened() {
        isAppPausedOrOpened = true
        stopLoop("onAppOpened()")
    }

    fun onAppClosedOrReturned() {
        isAppPausedOrOpened = false
        ensureRunning()
    }

    fun refreshScheduleState() {
        ensureRunning()
    }

    private fun canAnimate(): Boolean {
        return TetScheduleWindow.isTetActive() &&
            isScreenInteractive &&
            !isAppPausedOrOpened &&
            isDeviceInteractive()
    }

    private fun stopLoop(reason: String) {
        Log.d(TAG, "stopLoop: $reason")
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            appContext.registerReceiver(screenReceiver, filter)
        }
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
        private const val TAG = "TetSparkleCtrl"
    }
}
