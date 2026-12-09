package com.maylove.launcher.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Bundle

class LauncherWidgetHost(context: Context) : AppWidgetHost(context, HOST_ID) {
    companion object { private const val HOST_ID = 0x4D41594C }

    fun allocateWidgetId(): Int = allocateAppWidgetId()
    fun removeWidget(id: Int) = deleteAppWidgetId(id)

    fun bindIfAllowed(context: Context, id: Int, provider: ComponentName): Boolean {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 90)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 420)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 720)
        }
        return AppWidgetManager.getInstance(context).bindAppWidgetIdIfAllowed(id, provider, options)
    }
}
