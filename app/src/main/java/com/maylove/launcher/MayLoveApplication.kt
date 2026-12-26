package com.maylove.launcher

import android.app.Application
import com.maylove.launcher.diagnostics.CrashDiagnostics

class MayLoveApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashDiagnostics.install(this)
    }
}
