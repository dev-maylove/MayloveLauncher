package com.maylove.launcher.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Bundle

class LauncherWidgetHost(context: Context) : AppWidgetHost(context, HOST_ID) {
    companion object { private const val HOST_ID = 0x4D41594C }

    // Activity onStart/onStop are paired, but OEM/system-server restarts can make the
    // underlying host throw. Keep our state truthful so repeated lifecycle callbacks
    // never issue duplicate start/stop requests.
    @Volatile private var listening = false

    @Synchronized
    fun startListeningSafely(): Boolean {
        if (listening) return true
        return try {
            startListening()
            listening = true
            true
        } catch (_: RuntimeException) {
            listening = false
            false
        }
    }

    @Synchronized
    fun stopListeningSafely() {
        if (!listening) return
        try {
            stopListening()
        } catch (_: RuntimeException) {
            // The system may already have torn down the host service.
        } finally {
            listening = false
        }
    }

    fun allocateWidgetId(): Int = allocateAppWidgetId()
    fun removeWidget(id: Int) = deleteAppWidgetId(id)

    fun bindIfAllowed(context: Context, id: Int, provider: ComponentName): Boolean {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 90)
        }
        return AppWidgetManager.getInstance(context).bindAppWidgetIdIfAllowed(id, provider, options)
    }
}
