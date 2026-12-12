package com.custom.liquidwidget

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.os.BatteryManager
import android.os.PowerManager

/**
 * Tiết kiệm pin: quyết định có cho các hiệu ứng chuyển động chạy hay không.
 *  - ALWAYS_ON : luôn chạy
 *  - SAVER     : không chạy hiệu ứng động (chỉ hiện hình tĩnh)
 *  - AUTO      : tắt khi màn hình tắt / đang khoá, khi bật Tiết kiệm pin của hệ thống,
 *                hoặc khi pin <= 15% và không sạc
 */
object PowerPolicy {

    fun animationsAllowed(context: Context, prefs: SharedPreferences): Boolean =
        allowedFor(context, prefs.getString("power_mode", "AUTO") ?: "AUTO")

    fun allowedFor(context: Context, mode: String): Boolean {
        when (mode) {
            "ALWAYS_ON" -> return true
            "SAVER" -> return false
        }
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isInteractive || pm.isPowerSaveMode) return false
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (km.isKeyguardLocked) return false
        val info = batteryInfo(context)
        if (!info.charging && info.percent in 0..15) return false
        return true
    }

    data class Battery(val percent: Int, val charging: Boolean, val tempC: Float, val voltage: Float)

    fun batteryInfo(context: Context): Battery {
        val i = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val temp = (i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        val mv = (i?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0) / 1000f
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        return Battery(pct, charging, temp, mv)
    }
}
