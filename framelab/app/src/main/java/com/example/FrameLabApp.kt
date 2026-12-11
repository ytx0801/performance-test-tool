package com.example

import android.app.Application
import com.example.service.TelemetrySessionManager

class FrameLabApp : Application() {
    lateinit var sessionManager: TelemetrySessionManager
        private set

    override fun onCreate() {
        super.onCreate()
        sessionManager = TelemetrySessionManager(this)
    }
}
