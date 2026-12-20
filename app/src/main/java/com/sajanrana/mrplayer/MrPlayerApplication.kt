package com.sajanrana.mrplayer

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class MrPlayerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        com.sajanrana.mrplayer.diagnostics.Diagnostics.init(this)
        com.sajanrana.mrplayer.diagnostics.Diagnostics.log(
            com.sajanrana.mrplayer.diagnostics.DiagCategory.SYSTEM,
            com.sajanrana.mrplayer.diagnostics.DiagSeverity.INFO,
            "APP STARTED", "Diagnostics monitoring initialized", "MrPlayerApplication.kt:onCreate"
        )
    }
}
