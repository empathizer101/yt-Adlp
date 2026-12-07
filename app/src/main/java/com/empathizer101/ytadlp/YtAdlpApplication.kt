package com.empathizer101.ytadlp

import android.app.Application
import com.empathizer101.ytadlp.data.DownloadRepository
import com.empathizer101.ytadlp.service.DownloadForegroundService

class YtAdlpApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        DownloadForegroundService.ensureNotificationChannel(this)
        DownloadRepository.initialize(this)
    }
}
