package com.custom.liquidwidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import java.util.Calendar

/** Cập nhật mọi widget (widget chính + 8 kiểu mới) và hẹn giờ đổi ngày lúc nửa đêm. */
object WidgetUpdater {

    fun updateAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        for (id in mgr.getAppWidgetIds(ComponentName(context, LiquidWidgetProvider::class.java))) {
            LiquidWidgetProvider.updateAppWidget(context, mgr, id)
        }
        for (t in WType.values()) {
            for (id in mgr.getAppWidgetIds(ComponentName(context, t.providerClass))) {
                WidgetKit.update(context, mgr, id, t)
            }
        }
    }

    fun scheduleMidnight(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 5)
            set(Calendar.MILLISECOND, 0)
        }
        val pi = PendingIntent.getBroadcast(
            context, 7001, Intent(context, MidnightReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.setAndAllowWhileIdle(AlarmManager.RTC, cal.timeInMillis, pi)
    }
}
