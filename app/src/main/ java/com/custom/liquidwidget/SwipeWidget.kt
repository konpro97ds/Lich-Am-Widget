package com.custom.liquidwidget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService

/** Widget vuốt (StackView): vuốt lên/xuống để đổi giữa đồng hồ, nhạc (khi đang phát) và lịch tháng. */
class SwipeService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        SwipeFactory(applicationContext, intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID))
}

class SwipeFactory(private val context: Context, private val widgetId: Int) : RemoteViewsService.RemoteViewsFactory {

    private companion object {
        const val PAGE_CLOCK = 0
        const val PAGE_MUSIC = 1
        const val PAGE_MONTH = 2
    }

    private var pages: List<Int> = listOf(PAGE_CLOCK, PAGE_MONTH)

    override fun onCreate() {}

    override fun onDataSetChanged() {
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val hasMusic = prefs.getBoolean("show_music", true) && MusicState.hasAccess(context) &&
            !prefs.getString("music_title", "").isNullOrBlank()
        // Đang phát nhạc: vuốt xuống lần đầu sẽ ra bộ điều khiển nhạc
        pages = if (hasMusic) listOf(PAGE_CLOCK, PAGE_MUSIC, PAGE_MONTH) else listOf(PAGE_CLOCK, PAGE_MONTH)
    }

    override fun onDestroy() {}

    override fun getCount(): Int = pages.size

    override fun getViewAt(position: Int): RemoteViews {
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val mgr = AppWidgetManager.getInstance(context)
        val o = mgr.getAppWidgetOptions(widgetId)
        val w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
        val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 180)
        val opts = WidgetKit.optsFromPrefs(prefs)
        return when (pages.getOrElse(position) { PAGE_CLOCK }) {
            PAGE_MUSIC -> WidgetKit.buildMusic(context, w, h, opts, widgetId, true)
            PAGE_MONTH -> WidgetKit.build(context, WType.MONTH, w, h, opts, widgetId, prefs.getInt("month_offset_$widgetId", 0), true)
            else -> WidgetKit.build(context, WType.FLIP, w, h, opts, widgetId, 0, true)
        }
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 3
    override fun getItemId(position: Int): Long = pages.getOrElse(position) { 0 }.toLong()
    override fun hasStableIds(): Boolean = true
}
