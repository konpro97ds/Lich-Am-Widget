package com.custom.liquidwidget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.view.View
import android.widget.RemoteViews

object TetFireworkRemoteViewsHelper {

    fun isTetWindowActive(): Boolean {
        return try {
            TetScheduleWindow.isTetActive()
        } catch (_: Throwable) {
            false
        }
    }

    fun bindFireworkProgressBar(
        views: RemoteViews,
        active: Boolean = isTetWindowActive(),
        progressBarId: Int = R.id.pb_weather_firework
    ): RemoteViews {
        if (active) {
            views.setViewVisibility(progressBarId, View.VISIBLE)
            views.setProgressBar(progressBarId, 0, 0, true)
        } else {
            views.setViewVisibility(progressBarId, View.GONE)
        }
        return views
    }

    fun buildBaseWidgetRemoteViews(
        context: Context,
        layoutResId: Int = R.layout.widget_liquid,
        configureViews: (RemoteViews) -> Unit = {}
    ): RemoteViews {
        val views = RemoteViews(context.packageName, layoutResId)
        configureViews(views)
        return bindFireworkProgressBar(views = views)
    }

    fun updateWidgetFirework(
        context: Context,
        appWidgetId: Int,
        layoutResId: Int = R.layout.widget_liquid,
        active: Boolean = isTetWindowActive()
    ) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val views = RemoteViews(context.packageName, layoutResId)
        bindFireworkProgressBar(views = views, active = active)
        AppWidgetManager.getInstance(context.applicationContext).updateAppWidget(appWidgetId, views)
    }
}
