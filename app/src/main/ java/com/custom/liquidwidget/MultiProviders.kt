package com.custom.liquidwidget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle

abstract class BaseWidgetProvider(private val type: WType) : AppWidgetProvider() {

    companion object {
        const val ACTION_MONTH_PREV = "com.custom.liquidwidget.MONTH_PREV"
        const val ACTION_MONTH_NEXT = "com.custom.liquidwidget.MONTH_NEXT"
        const val ACTION_MONTH_TODAY = "com.custom.liquidwidget.MONTH_TODAY"
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) WidgetKit.update(context, appWidgetManager, id, type)
        WidgetUpdater.scheduleMidnight(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle
    ) {
        WidgetKit.update(context, appWidgetManager, appWidgetId, type)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdater.scheduleMidnight(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val e = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE).edit()
        for (id in appWidgetIds) e.remove("month_offset_$id")
        e.apply()
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_MONTH_PREV, ACTION_MONTH_NEXT, ACTION_MONTH_TODAY -> {
                val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
                    val cur = prefs.getInt("month_offset_$id", 0)
                    val next = when (intent.action) {
                        ACTION_MONTH_PREV -> cur - 1
                        ACTION_MONTH_NEXT -> cur + 1
                        else -> 0
                    }.coerceIn(-240, 240)
                    prefs.edit().putInt("month_offset_$id", next).apply()
                    WidgetKit.update(context, AppWidgetManager.getInstance(context), id, type)
                }
            }
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_BOOT_COMPLETED -> {
                val mgr = AppWidgetManager.getInstance(context)
                for (id in mgr.getAppWidgetIds(ComponentName(context, this::class.java))) WidgetKit.update(context, mgr, id, type)
            }
        }
    }
}

class FlipWidgetProvider : BaseWidgetProvider(WType.FLIP)
class DualWidgetProvider : BaseWidgetProvider(WType.DUAL)
class SecondsWidgetProvider : BaseWidgetProvider(WType.SECONDS)
class StatsWidgetProvider : BaseWidgetProvider(WType.STATS)
class LunarWidgetProvider : BaseWidgetProvider(WType.LUNAR)
class BarWidgetProvider : BaseWidgetProvider(WType.BAR)
class MonthWidgetProvider : BaseWidgetProvider(WType.MONTH)
class FlipForecastWidgetProvider : BaseWidgetProvider(WType.FLIPFC)
class IClockWidgetProvider : BaseWidgetProvider(WType.ICLOCK)
class ICalWidgetProvider : BaseWidgetProvider(WType.ICAL)
class SwipeWidgetProvider : BaseWidgetProvider(WType.SWIPE)

/** Báo thức mỗi nửa đêm để đổi ngày trên tất cả widget. */
class MidnightReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        WidgetUpdater.updateAll(context)
        WidgetUpdater.scheduleMidnight(context)
    }
}

/** Nút ⟳ trên widget: cập nhật thời tiết ngay. */
class RefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        android.widget.Toast.makeText(context, "Đang cập nhật thời tiết...", android.widget.Toast.LENGTH_SHORT).show()
        androidx.work.WorkManager.getInstance(context).enqueue(androidx.work.OneTimeWorkRequestBuilder<WeatherWorker>().build())
    }
}
