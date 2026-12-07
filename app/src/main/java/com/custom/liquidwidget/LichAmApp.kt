package com.custom.liquidwidget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat

/**
 * Theo dõi tắt/bật màn hình, mở khoá, tiết kiệm pin, pin yếu và cắm/rút sạc để widget tự dừng
 * hiệu ứng chuyển động khi không cần (giữ nguyên hình tĩnh) và chạy lại khi cần.
 */
class LichAmApp : Application() {

    private val handler = Handler(Looper.getMainLooper())

    private val refresh = Runnable {
        val prefs = getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        if (prefs.getString("power_mode", "AUTO") == "ALWAYS_ON") return@Runnable
        val mgr = AppWidgetManager.getInstance(this)
        val ids = mgr.getAppWidgetIds(ComponentName(this, LiquidWidgetProvider::class.java))
        for (id in ids) LiquidWidgetProvider.updateAppWidget(this, mgr, id)
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction("android.os.action.POWER_SAVE_MODE_CHANGED")
            addAction(Intent.ACTION_BATTERY_LOW)
            addAction(Intent.ACTION_BATTERY_OKAY)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        ContextCompat.registerReceiver(this, object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                handler.removeCallbacks(refresh)
                handler.postDelayed(refresh, 600)
            }
        }, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }
}
