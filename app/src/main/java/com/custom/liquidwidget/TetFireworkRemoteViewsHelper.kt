package com.custom.liquidwidget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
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

    fun bindFireworkViews(
        views: RemoteViews,
        active: Boolean = isTetWindowActive(),
        frameIndex: Long = 0L,
        bitmapWidth: Int = 360,
        bitmapHeight: Int = 120,
        progressBarId: Int = R.id.pb_weather_firework,
        overlayImageId: Int = R.id.iv_firework_overlay
    ): RemoteViews {
        if (active) {
            views.setViewVisibility(progressBarId, View.GONE)
            views.setViewVisibility(overlayImageId, View.VISIBLE)
            val bmp: Bitmap = TetSparkleOverlayRenderer.renderSparkleFrame(
                width = bitmapWidth,
                height = bitmapHeight,
                frameIndex = frameIndex
            )
            views.setImageViewBitmap(overlayImageId, bmp)
        } else {
            views.setViewVisibility(progressBarId, View.GONE)
            views.setViewVisibility(overlayImageId, View.GONE)
        }
        return views
    }
}
