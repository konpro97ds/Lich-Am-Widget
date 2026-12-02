package com.custom.liquidwidget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews

object TetWidgetUpdateHelper {

    fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        views: RemoteViews,
        bgViewId: Int,
        fgViewId: Int,
        sparkleOverlayViewId: Int,
        aspectRatio: Float = 2.15f,
        weatherEffect: String = "NONE",
        phase: Float = 0.0f
    ) {
        val bgBitmap = TetReunionRenderer.renderBackground(context, aspectRatio, weatherEffect)
        val fgBitmap = TetReunionRenderer.renderForeground(context, aspectRatio)
        val sparkleBitmap = TetSparkleOverlayRenderer.renderSparkleFrame(context, aspectRatio, phase)

        views.setImageViewBitmap(bgViewId, bgBitmap)
        views.setImageViewBitmap(fgViewId, fgBitmap)
        views.setImageViewBitmap(sparkleOverlayViewId, sparkleBitmap)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
